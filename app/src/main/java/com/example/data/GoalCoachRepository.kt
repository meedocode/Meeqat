package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.example.ai.GeminiApiException
import com.example.ai.GeminiKeyStore
import com.example.ai.GeminiRestClient
import com.example.ai.GoalCoachConfig
import com.example.domain.GoalsCalculator
import com.example.model.ChatMessageRole
import com.example.model.CoachDraftUpdate
import com.example.model.CoachTurnResult
import com.example.model.GoalChatMessage
import com.example.model.GoalChatSession
import com.example.model.GoalCreationStage
import com.example.model.GoalIfThenRule
import com.example.model.GoalPlan
import com.example.model.GoalProgressEntry
import com.example.model.GoalStatus
import com.example.model.GoalWithDetails
import com.example.model.ManualGoalInput
import com.example.model.VisionGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

private const val TAG = "GoalCoachRepo"

class CoachNetworkUnavailableException(message: String) : IOException(message)
class CoachApiKeyMissingException(message: String) : IOException(message)

class GoalCoachRepository(
    private val context: Context,
    private val dao: GoalVisionDao,
    private val keyStore: GeminiKeyStore = GeminiKeyStore.getInstance(context)
) {

    val hasApiKeyFlow: StateFlow<Boolean> = keyStore.hasKeyFlow

    fun hasApiKey(): Boolean = keyStore.hasApiKey()

    fun getApiKeyMaskedHint(): String = keyStore.getMaskedHint()

    fun observeGoalsWithDetails(todayIso: String): Flow<List<GoalWithDetails>> = combine(
        dao.observeAllGoals(),
        dao.observeAllPlans(),
        dao.observeAllRules(),
        dao.observeAllStages(),
        combine(dao.observeAllProgressEntries(), dao.observeAllSessions()) { progress, sessions ->
            progress to sessions
        }
    ) { goals, plans, rules, stages, (progress, sessions) ->
        val plansByGoal = plans.associateBy { it.goalId }
        val rulesByGoal = rules.groupBy { it.goalId }
        val stagesByGoal = stages.groupBy { it.goalId }
        val progressByGoal = progress.groupBy { it.goalId }
        val latestSessionByGoal = sessions.groupBy { it.goalId }
            .mapValues { (_, list) -> list.maxByOrNull { it.updatedAt } }

        goals.map { goalEntity ->
            val domainGoal = goalEntity.toDomain()
            val domainStages = stagesByGoal[domainGoal.id].orEmpty().map { it.toDomain() }
            val domainEntries = progressByGoal[domainGoal.id].orEmpty().map { it.toDomain() }
            val domainRules = rulesByGoal[domainGoal.id].orEmpty().map { it.toDomain() }
            val domainPlan = plansByGoal[domainGoal.id]?.toDomain()
            val domainSession = latestSessionByGoal[domainGoal.id]?.toDomain()
            GoalWithDetails(
                goal = domainGoal,
                plan = domainPlan,
                rules = domainRules,
                stages = domainStages,
                progressEntries = domainEntries,
                latestSession = domainSession,
                executionStats = GoalsCalculator.computeExecutionStats(domainEntries, todayIso),
                creationProgressPercent = if (domainGoal.status == GoalStatus.DRAFT) {
                    GoalsCalculator.computeCreationProgressPercent(domainStages)
                } else {
                    100
                }
            )
        }
    }

    fun observeMessagesForSession(sessionId: String): Flow<List<GoalChatMessage>> =
        dao.observeMessagesForSession(sessionId).map { list -> list.map { it.toDomain() } }

    suspend fun getSession(sessionId: String): GoalChatSession? =
        dao.getSessionById(sessionId)?.toDomain()

    suspend fun getOrCreateSessionForGoal(
        goalId: String,
        targetYear: Int,
        dailyMinutes: Int
    ): GoalChatSession {
        val existing = dao.getLatestSessionForGoal(goalId)?.toDomain()
        if (existing != null) return existing

        val now = System.currentTimeMillis()
        val session = GoalChatSession(
            id = UUID.randomUUID().toString(),
            goalId = goalId,
            targetYear = targetYear,
            dailyMinutesAvailable = dailyMinutes,
            currentStage = GoalCreationStage.COLLECT_GOALS,
            draftMessage = "",
            collectedGoals = emptyList(),
            isCompleted = false,
            createdAt = now,
            updatedAt = now
        )
        dao.upsertSession(GoalChatSessionEntity.fromDomain(session))
        return session
    }

    suspend fun createDraftCoachGoalAndSession(
        targetYear: Int,
        dailyMinutes: Int,
        isArabic: Boolean
    ): Pair<VisionGoal, GoalChatSession> {
        val now = System.currentTimeMillis()
        val goalId = UUID.randomUUID().toString()
        val sessionId = UUID.randomUUID().toString()
        val defaultTitle = if (isArabic) "هدف جديد لعام $targetYear" else "New Goal for $targetYear"
        val starterDraft = GoalsCalculator.buildStarterCoachPrompt(targetYear, dailyMinutes, isArabic)

        val goal = VisionGoal(
            id = goalId,
            title = defaultTitle,
            dailyMinutesAvailable = dailyMinutes,
            targetYear = targetYear,
            status = GoalStatus.DRAFT,
            isPrimary = false,
            createdAt = now,
            updatedAt = now
        )
        val plan = GoalPlan(goalId = goalId, updatedAt = now)
        val session = GoalChatSession(
            id = sessionId,
            goalId = goalId,
            targetYear = targetYear,
            dailyMinutesAvailable = dailyMinutes,
            currentStage = GoalCreationStage.COLLECT_GOALS,
            draftMessage = starterDraft,
            collectedGoals = emptyList(),
            isCompleted = false,
            createdAt = now,
            updatedAt = now
        )
        val stages = GoalCreationStage.entries.map { stage ->
            GoalCreationStageEntity(
                goalId = goalId,
                stageKey = stage.name,
                isCompleted = false,
                summary = "",
                completedAt = null
            )
        }
        dao.saveGoalWithPlanAndRules(
            goal = VisionGoalEntity.fromDomain(goal),
            plan = GoalPlanEntity.fromDomain(plan),
            rules = emptyList(),
            stages = stages,
            session = GoalChatSessionEntity.fromDomain(session)
        )
        return goal to session
    }

    suspend fun saveSessionDraft(sessionId: String, draft: String) {
        dao.updateSessionDraft(sessionId, draft, System.currentTimeMillis())
    }

    suspend fun updateSessionConfig(sessionId: String, targetYear: Int, dailyMinutes: Int) {
        val existing = dao.getSessionById(sessionId) ?: return
        val now = System.currentTimeMillis()
        dao.upsertSession(
            existing.copy(
                targetYear = targetYear,
                dailyMinutesAvailable = dailyMinutes.coerceIn(5, 720),
                updatedAt = now
            )
        )
        val goal = dao.getGoalById(existing.goalId)
        if (goal != null) {
            dao.upsertGoal(
                goal.copy(
                    targetYear = targetYear,
                    dailyMinutesAvailable = dailyMinutes.coerceIn(5, 720),
                    updatedAt = now
                )
            )
        }
    }

    suspend fun sendCoachTurn(
        sessionId: String,
        userText: String,
        isArabic: Boolean,
        reuseLastUserMessage: Boolean = false,
        onPartialStatus: ((String) -> Unit)? = null
    ): CoachTurnResult {
        val cleanText = userText.trim()
        require(cleanText.isNotEmpty()) { "Message cannot be empty" }

        val sessionEntity = dao.getSessionById(sessionId)
            ?: throw IllegalStateException("Chat session not found")
        val session = sessionEntity.toDomain()
        val goalId = session.goalId
        val now = System.currentTimeMillis()

        val existingMessages = dao.getMessagesForSessionOnce(sessionId).map { it.toDomain() }
        val shouldReuseLast = reuseLastUserMessage &&
            existingMessages.lastOrNull()?.role == ChatMessageRole.USER &&
            existingMessages.lastOrNull()?.content?.trim() == cleanText

        if (!shouldReuseLast) {
            // Always persist user's message locally FIRST so nothing is ever lost offline.
            val userMsg = GoalChatMessage(
                id = UUID.randomUUID().toString(),
                sessionId = sessionId,
                role = ChatMessageRole.USER,
                content = cleanText,
                stage = session.currentStage,
                createdAt = now
            )
            dao.upsertMessage(GoalChatMessageEntity.fromDomain(userMsg))
            dao.updateSessionDraft(sessionId, "", now)
        }

        val apiKey = keyStore.getApiKey()
        if (apiKey.isBlank()) {
            throw CoachApiKeyMissingException(
                if (isArabic) {
                    "لم يتم إضافة مفتاح Gemini API بعد. أضف مفتاحك الخاص من الإعدادات لتشغيل المدرب الذكي على أي جهاز."
                } else {
                    "No Gemini API key configured yet. Add your personal key in Settings to use the AI Coach on any device."
                }
            )
        }

        if (!isNetworkAvailable()) {
            throw CoachNetworkUnavailableException(
                if (isArabic) {
                    "لا يوجد اتصال بالإنترنت حالياً. تم حفظ رسالتك ومسودتك محلياً ويمكنك إعادة المحاولة عند عودة الاتصال."
                } else {
                    "No internet connection right now. Your message and draft were saved locally; retry when you're back online."
                }
            )
        }

        val allMessages = dao.getMessagesForSessionOnce(sessionId).map { it.toDomain() }
        // Build clean strictly-alternating history ending on a MODEL turn before sending the new USER turn.
        val dedupedPrior = buildList<GoalChatMessage> {
            allMessages.dropLast(1).forEach { msg ->
                val prev = lastOrNull()
                if (prev != null && prev.role == msg.role) {
                    set(lastIndex, msg)
                } else {
                    add(msg)
                }
            }
        }.let { list ->
            val trimmed = list.dropWhile { it.role != ChatMessageRole.USER }.toMutableList()
            while (trimmed.lastOrNull()?.role == ChatMessageRole.USER) {
                trimmed.removeAt(trimmed.lastIndex)
            }
            trimmed
        }
        val priorHistory = dedupedPrior.map { msg ->
            GeminiRestClient.RestMessage(
                role = if (msg.role == ChatMessageRole.USER) "user" else "model",
                text = msg.content
            )
        }
        val currentStages = dao.getStagesForGoal(goalId).map { it.toDomain() }
        val completedSet = currentStages.filter { it.isCompleted }.map { it.stage }.toSet()

        val systemInstructionText = GoalCoachConfig.buildSystemInstructions(
            targetYear = session.targetYear,
            dailyMinutesAvailable = session.dailyMinutesAvailable,
            isArabic = isArabic,
            currentStage = session.currentStage,
            completedStages = completedSet
        )

        val restResult = GeminiRestClient.generateCoachTurn(
            apiKey = apiKey,
            systemInstruction = systemInstructionText,
            history = priorHistory,
            userMessage = cleanText,
            onModelActive = onPartialStatus
        )

        if (restResult.rawText.isBlank()) {
            throw IOException(
                if (isArabic) "أعاد النموذج استجابة فارغة. يرجى المحاولة مجدداً."
                else "Model returned an empty response. Please try again."
            )
        }

        val parsed = parseCoachTurnJson(
            rawJson = restResult.rawText,
            previousStage = session.currentStage,
            previouslyCompleted = completedSet,
            modelUsed = restResult.modelUsed
        )

        applyCoachTurnToDatabase(
            session = session,
            result = parsed,
            now = System.currentTimeMillis()
        )
        return parsed
    }

    /**
     * Allows jumping back to revise an earlier stage while preserving all saved messages.
     */
    suspend fun jumpToStageForRevision(sessionId: String, stage: GoalCreationStage) {
        val existing = dao.getSessionById(sessionId) ?: return
        dao.upsertSession(
            existing.copy(
                currentStageKey = stage.name,
                isCompleted = false,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    /**
     * Saves a manually authored or edited goal + plan + If-Then rules completely offline.
     */
    suspend fun saveManualGoal(input: ManualGoalInput): String {
        val now = System.currentTimeMillis()
        val existingGoal = input.existingGoalId?.let { dao.getGoalById(it)?.toDomain() }
        val goalId = existingGoal?.id ?: UUID.randomUUID().toString()

        val status = when {
            existingGoal != null && existingGoal.status != GoalStatus.DRAFT -> existingGoal.status
            else -> GoalStatus.ACTIVE
        }

        val goal = VisionGoal(
            id = goalId,
            title = input.title.trim(),
            description = input.description.trim(),
            motivation = input.motivation.trim(),
            desiredOutcome = input.desiredOutcome.trim(),
            targetDateIso = input.targetDateIso?.trim()?.takeIf { it.isNotBlank() },
            dailyMinutesAvailable = input.dailyMinutesAvailable.coerceIn(5, 720),
            targetYear = input.targetYear,
            status = status,
            isPrimary = input.setAsPrimary || (existingGoal?.isPrimary == true),
            rawPlanText = input.rawPlanText.trim(),
            createdAt = existingGoal?.createdAt ?: now,
            updatedAt = now
        )

        val plan = GoalPlan(
            goalId = goalId,
            dailyPlan = input.executionSteps.trim(),
            weeklyPlan = input.weeklyPlan.trim(),
            obstaclesAndSolutions = input.obstaclesAndSolutions.trim(),
            firstStep20Min = input.firstStep20Min.trim(),
            additionalNotes = input.additionalNotes.trim(),
            updatedAt = now
        )

        val rules = input.ifThenRules
            .filter { it.first.isNotBlank() && it.second.isNotBlank() }
            .mapIndexed { idx, (trigger, action) ->
                GoalIfThenRule(
                    id = UUID.randomUUID().toString(),
                    goalId = goalId,
                    triggerCondition = trigger.trim(),
                    actionBehavior = action.trim(),
                    sortOrder = idx,
                    createdAt = now
                )
            }

        val stages = GoalCreationStage.entries.map { stage ->
            GoalCreationStageEntity(
                goalId = goalId,
                stageKey = stage.name,
                isCompleted = true,
                summary = when (stage) {
                    GoalCreationStage.COLLECT_GOALS -> goal.title
                    GoalCreationStage.DISCOVER_PRIORITY -> goal.motivation
                    GoalCreationStage.DEFINE_OUTCOME -> goal.desiredOutcome
                    GoalCreationStage.TEST_REALISM -> "${goal.dailyMinutesAvailable} min/day"
                    GoalCreationStage.IDENTIFY_OBSTACLES -> plan.obstaclesAndSolutions
                    GoalCreationStage.BUILD_IF_THEN_PLAN -> rules.size.toString()
                    GoalCreationStage.FIRST_STEP_20_MIN -> plan.firstStep20Min
                    GoalCreationStage.REVIEW_AND_APPROVE -> goal.title
                },
                completedAt = now
            )
        }

        dao.saveGoalWithPlanAndRules(
            goal = VisionGoalEntity.fromDomain(goal),
            plan = GoalPlanEntity.fromDomain(plan),
            rules = rules.map { GoalIfThenRuleEntity.fromDomain(it) },
            stages = stages
        )
        return goalId
    }

    suspend fun approveGoal(goalId: String, setAsPrimary: Boolean) {
        val now = System.currentTimeMillis()
        val existingStages = dao.getStagesForGoal(goalId).associateBy { it.stageKey }
        val completed = GoalCreationStage.entries.map { stage ->
            val prev = existingStages[stage.name]
            GoalCreationStageEntity(
                goalId = goalId,
                stageKey = stage.name,
                isCompleted = true,
                summary = prev?.summary.orEmpty(),
                completedAt = prev?.completedAt ?: now
            )
        }
        dao.approveGoalTransaction(goalId, setAsPrimary, completed, now)
    }

    suspend fun setPrimaryGoal(goalId: String) {
        dao.setPrimaryGoal(goalId, System.currentTimeMillis())
    }

    suspend fun updateGoalStatus(goalId: String, status: GoalStatus) {
        dao.updateGoalStatus(goalId, status.name, System.currentTimeMillis())
    }

    suspend fun deleteGoal(goalId: String) {
        dao.deleteGoalById(goalId)
    }

    suspend fun logDailyProgress(entry: GoalProgressEntry) {
        dao.upsertProgressEntry(GoalProgressEntryEntity.fromDomain(entry.copy(updatedAt = System.currentTimeMillis())))
    }

    suspend fun deleteDailyProgress(goalId: String, dateIso: String) {
        dao.deleteProgressEntry(goalId, dateIso)
    }

    suspend fun saveSecondaryGoalsFromCollected(sessionId: String): Int {
        val session = dao.getSessionById(sessionId)?.toDomain() ?: return 0
        val primaryGoal = dao.getGoalById(session.goalId)?.toDomain() ?: return 0
        val existingTitles = dao.getAllGoalsOnce().map { it.title.trim().lowercase() }.toMutableSet()
        var savedCount = 0
        val now = System.currentTimeMillis()
        session.collectedGoals.forEach { raw ->
            val clean = raw.trim()
            if (clean.isNotEmpty() &&
                !clean.equals(primaryGoal.title.trim(), ignoreCase = true) &&
                clean.lowercase() !in existingTitles
            ) {
                val id = UUID.randomUUID().toString()
                dao.saveGoalWithPlanAndRules(
                    goal = VisionGoalEntity.fromDomain(
                        VisionGoal(
                            id = id,
                            title = clean,
                            targetYear = session.targetYear,
                            dailyMinutesAvailable = session.dailyMinutesAvailable,
                            status = GoalStatus.POSTPONED,
                            isPrimary = false,
                            createdAt = now,
                            updatedAt = now
                        )
                    ),
                    plan = GoalPlanEntity.fromDomain(GoalPlan(goalId = id, updatedAt = now)),
                    rules = emptyList()
                )
                existingTitles.add(clean.lowercase())
                savedCount++
            }
        }
        return savedCount
    }

    private suspend fun applyCoachTurnToDatabase(
        session: GoalChatSession,
        result: CoachTurnResult,
        now: Long
    ) {
        val modelMsg = GoalChatMessage(
            id = UUID.randomUUID().toString(),
            sessionId = session.id,
            role = ChatMessageRole.MODEL,
            content = result.replyMessage,
            stage = result.nextStage,
            createdAt = now
        )
        dao.upsertMessage(GoalChatMessageEntity.fromDomain(modelMsg))

        val mergedCollected = (session.collectedGoals + result.draftUpdate.collectedGoals)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

        dao.upsertSession(
            session.copy(
                currentStage = result.nextStage,
                collectedGoals = mergedCollected,
                updatedAt = now
            ).let { GoalChatSessionEntity.fromDomain(it) }
        )

        // Update stages without losing prior completions
        val existingStages = dao.getStagesForGoal(session.goalId).associateBy { it.stageKey }
        val updatedStages = GoalCreationStage.entries.map { stage ->
            val prev = existingStages[stage.name]
            val newlyDone = stage in result.completedStages
            val summary = result.stageSummaries[stage]?.takeIf { it.isNotBlank() } ?: prev?.summary.orEmpty()
            GoalCreationStageEntity(
                goalId = session.goalId,
                stageKey = stage.name,
                isCompleted = (prev?.isCompleted == true) || newlyDone,
                summary = summary,
                completedAt = prev?.completedAt ?: if (newlyDone) now else null
            )
        }
        dao.upsertStages(updatedStages)

        // Update goal draft fields non-destructively
        val currentGoal = dao.getGoalById(session.goalId)?.toDomain() ?: return
        val u = result.draftUpdate
        dao.upsertGoal(
            VisionGoalEntity.fromDomain(
                currentGoal.copy(
                    title = u.title?.takeIf { it.isNotBlank() } ?: currentGoal.title,
                    description = u.description?.takeIf { it.isNotBlank() } ?: currentGoal.description,
                    motivation = u.motivation?.takeIf { it.isNotBlank() } ?: currentGoal.motivation,
                    desiredOutcome = u.desiredOutcome?.takeIf { it.isNotBlank() } ?: currentGoal.desiredOutcome,
                    targetDateIso = u.targetDateIso?.takeIf { it.isNotBlank() } ?: currentGoal.targetDateIso,
                    updatedAt = now
                )
            )
        )

        // Update plan draft non-destructively
        val currentPlan = dao.getPlanByGoalId(session.goalId)?.toDomain() ?: GoalPlan(goalId = session.goalId)
        dao.upsertPlan(
            GoalPlanEntity.fromDomain(
                currentPlan.copy(
                    dailyPlan = u.dailyPlan?.takeIf { it.isNotBlank() } ?: currentPlan.dailyPlan,
                    weeklyPlan = u.weeklyPlan?.takeIf { it.isNotBlank() } ?: currentPlan.weeklyPlan,
                    obstaclesAndSolutions = u.obstaclesAndSolutions?.takeIf { it.isNotBlank() }
                        ?: currentPlan.obstaclesAndSolutions,
                    firstStep20Min = u.firstStep20Min?.takeIf { it.isNotBlank() } ?: currentPlan.firstStep20Min,
                    additionalNotes = u.additionalNotes?.takeIf { it.isNotBlank() } ?: currentPlan.additionalNotes,
                    updatedAt = now
                )
            )
        )

        // Update If-Then rules only when coach emitted non-empty concrete rules
        if (u.ifThenRules.isNotEmpty()) {
            dao.deleteRulesForGoal(session.goalId)
            val rules = u.ifThenRules.mapIndexed { idx, (trigger, action) ->
                GoalIfThenRuleEntity(
                    id = UUID.randomUUID().toString(),
                    goalId = session.goalId,
                    triggerCondition = trigger.trim(),
                    actionBehavior = action.trim(),
                    sortOrder = idx,
                    createdAt = now
                )
            }
            dao.upsertRules(rules)
        }
    }

    private fun parseCoachTurnJson(
        rawJson: String,
        previousStage: GoalCreationStage,
        previouslyCompleted: Set<GoalCreationStage>,
        modelUsed: String
    ): CoachTurnResult {
        val json = JSONObject(rawJson)
        val reply = json.getString("replyMessage").trim()
        val nextStage = GoalCreationStage.fromName(json.optString("nextStage", previousStage.name))

        val completedArr = json.optJSONArray("completedStages")
        val parsedCompleted = mutableSetOf<GoalCreationStage>()
        parsedCompleted.addAll(previouslyCompleted)
        if (completedArr != null) {
            for (i in 0 until completedArr.length()) {
                val rawStage = completedArr.optString(i)
                GoalCreationStage.entries.firstOrNull { it.name == rawStage }?.let {
                    parsedCompleted.add(it)
                }
            }
        }

        val summariesMap = mutableMapOf<GoalCreationStage, String>()
        val summariesArr = json.optJSONArray("stageSummaries")
        if (summariesArr != null) {
            for (i in 0 until summariesArr.length()) {
                val obj = summariesArr.optJSONObject(i) ?: continue
                val st = GoalCreationStage.entries.firstOrNull { it.name == obj.optString("stage") } ?: continue
                val sum = obj.optString("summary").trim()
                if (sum.isNotEmpty()) summariesMap[st] = sum
            }
        }

        val collectedList = mutableListOf<String>()
        val collectedArr = json.optJSONArray("collectedGoals")
        if (collectedArr != null) {
            for (i in 0 until collectedArr.length()) {
                val item = collectedArr.optString(i).trim()
                if (item.isNotEmpty()) collectedList.add(item)
            }
        }

        val rulesList = mutableListOf<Pair<String, String>>()
        val rulesArr = json.optJSONArray("ifThenRules")
        if (rulesArr != null) {
            for (i in 0 until rulesArr.length()) {
                val obj = rulesArr.optJSONObject(i) ?: continue
                val trigger = obj.optString("trigger").trim()
                val action = obj.optString("action").trim()
                if (trigger.isNotEmpty() && action.isNotEmpty()) {
                    rulesList.add(trigger to action)
                }
            }
        }

        fun optNonNullString(key: String): String? {
            if (!json.has(key) || json.isNull(key)) return null
            return json.optString(key).trim().takeIf { it.isNotEmpty() && it != "null" }
        }

        return CoachTurnResult(
            replyMessage = reply,
            nextStage = nextStage,
            completedStages = parsedCompleted.sortedBy { it.stepNumber },
            stageSummaries = summariesMap,
            draftUpdate = CoachDraftUpdate(
                title = optNonNullString("draftTitle"),
                description = optNonNullString("draftDescription"),
                motivation = optNonNullString("draftMotivation"),
                desiredOutcome = optNonNullString("draftDesiredOutcome"),
                targetDateIso = optNonNullString("draftTargetDateIso"),
                dailyPlan = optNonNullString("draftDailyPlan"),
                weeklyPlan = optNonNullString("draftWeeklyPlan"),
                obstaclesAndSolutions = optNonNullString("draftObstaclesAndSolutions"),
                firstStep20Min = optNonNullString("draftFirstStep20Min"),
                additionalNotes = optNonNullString("draftAdditionalNotes"),
                collectedGoals = collectedList,
                ifThenRules = rulesList
            ),
            readyForApproval = json.optBoolean("readyForApproval", false),
            modelUsed = modelUsed
        )
    }

    fun formatCoachError(e: Exception, isArabic: Boolean): String {
        if (e is CoachApiKeyMissingException) {
            return e.message ?: if (isArabic) {
                "يرجى إضافة مفتاح Gemini API من الإعدادات أولاً."
            } else {
                "Please add your Gemini API key in Settings first."
            }
        }
        val raw = e.message.orEmpty().trim()
        val lower = raw.lowercase()
        val shortDetail = raw.take(180).takeIf { it.isNotBlank() }?.let { "\n($it)" }.orEmpty()

        if (e is GeminiApiException) {
            return when (e.statusCode) {
                400, 401, 403 -> {
                    if ("api key" in lower || "api_key" in lower || "invalid" in lower || e.statusCode == 401 || e.statusCode == 403) {
                        if (isArabic) {
                            "مفتاح Gemini API غير صالح أو مقيّد الصلاحيات. تحقق منه في الإعدادات أو أنشئ مفتاحاً جديداً.$shortDetail"
                        } else {
                            "Your Gemini API key is invalid or restricted. Please verify it in Settings.$shortDetail"
                        }
                    } else {
                        if (isArabic) {
                            "تعذّر معالجة الطلب (${e.statusCode}).$shortDetail"
                        } else {
                            "Request failed (${e.statusCode}).$shortDetail"
                        }
                    }
                }
                429 -> {
                    if (isArabic) {
                        "تم تجاوز حد الطلبات المؤقت لمفتاح Gemini الخاص بك. انتظر قليلاً ثم أعد المحاولة.$shortDetail"
                    } else {
                        "Rate limit or quota reached for your Gemini API key. Wait a moment and retry.$shortDetail"
                    }
                }
                404 -> {
                    if (isArabic) {
                        "النموذج المطلوب غير متاح حالياً لهذا المفتاح.$shortDetail"
                    } else {
                        "The requested Gemini model is unavailable for this API key.$shortDetail"
                    }
                }
                else -> {
                    if (isArabic) {
                        "خطأ من خادم Gemini (${e.statusCode}). يرجى إعادة المحاولة.$shortDetail"
                    } else {
                        "Gemini server error (${e.statusCode}). Please retry.$shortDetail"
                    }
                }
            }
        }

        return e.localizedMessage?.takeIf { it.isNotBlank() } ?: if (isArabic) {
            "تعذّر الاتصال بخدمة المدرب الذكي. يرجى التحقق من الشبكة ومفتاح API في الإعدادات."
        } else {
            "Unable to reach the AI Coach right now. Check your network and API key in Settings."
        }
    }

    private fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return true
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }
}
