package com.example.data

import android.content.Context
import com.example.domain.GoalsCalculator
import com.example.model.GoalCreationStage
import com.example.model.GoalIfThenRule
import com.example.model.GoalPlan
import com.example.model.GoalProgressEntry
import com.example.model.GoalStatus
import com.example.model.GoalWithDetails
import com.example.model.ManualGoalInput
import com.example.model.VisionGoal
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.util.UUID

/**
 * Pure offline-first Room repository for Goals & Vision.
 * Preserves Room v4 schema and all existing user goals, plans, rules, and progress logs.
 */
class GoalCoachRepository(
    @Suppress("unused") private val context: Context,
    private val dao: GoalVisionDao
) {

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

    /**
     * Saves a manually authored, imported, or edited goal + plan + If-Then rules completely offline.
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
}
