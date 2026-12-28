package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CoachApiKeyMissingException
import com.example.data.CoachNetworkUnavailableException
import com.example.data.GoalCoachRepository
import com.example.data.MeeqatDatabase
import com.example.domain.DateUtils
import com.example.domain.GoalsCalculator
import com.example.model.GoalChatMessage
import com.example.model.GoalChatSession
import com.example.model.GoalCreationStage
import com.example.model.GoalProgressEntry
import com.example.model.GoalStatus
import com.example.model.GoalWithDetails
import com.example.model.ManualGoalInput
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import java.util.Calendar

private const val TAG = "GoalsViewModel"

sealed interface GoalsDestination {
    data object Home : GoalsDestination
    data class CoachChat(val goalId: String, val sessionId: String) : GoalsDestination
    data class ManualEditor(val existingGoalId: String? = null) : GoalsDestination
    data class GoalDetail(val goalId: String) : GoalsDestination
}

data class GoalsUiState(
    val todayIso: String = DateUtils.todayIso(),
    val allGoals: List<GoalWithDetails> = emptyList(),
    val primaryGoal: GoalWithDetails? = null,
    val activeSecondaryGoals: List<GoalWithDetails> = emptyList(),
    val draftGoals: List<GoalWithDetails> = emptyList(),
    val postponedGoals: List<GoalWithDetails> = emptyList(),
    val completedGoals: List<GoalWithDetails> = emptyList(),
    val destination: GoalsDestination = GoalsDestination.Home,
    val activeSessionId: String? = null,
    val chatMessages: List<GoalChatMessage> = emptyList(),
    val draftInputText: String = "",
    val isSending: Boolean = false,
    val activeModelName: String? = null,
    val chatErrorMessage: String? = null,
    val readyForApproval: Boolean = false,
    val hasApiKey: Boolean = false
)

class GoalsViewModel(
    application: Application,
    private val repository: GoalCoachRepository
) : AndroidViewModel(application) {

    private val todayIsoFlow = MutableStateFlow(DateUtils.todayIso())
    private val destinationFlow = MutableStateFlow<GoalsDestination>(GoalsDestination.Home)
    private val activeSessionIdFlow = MutableStateFlow<String?>(null)
    private val draftInputFlow = MutableStateFlow("")
    private val isSendingFlow = MutableStateFlow(false)
    private val activeModelNameFlow = MutableStateFlow<String?>(null)
    private val chatErrorFlow = MutableStateFlow<String?>(null)
    private val readyForApprovalFlow = MutableStateFlow(false)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    private var sendJob: Job? = null
    private var draftSaveJob: Job? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val activeMessagesFlow = activeSessionIdFlow.flatMapLatest { sessionId ->
        if (sessionId == null) flowOf(emptyList())
        else repository.observeMessagesForSession(sessionId)
    }

    private data class ChatMeta(
        val destination: GoalsDestination,
        val activeSessionId: String?,
        val draft: String,
        val isSending: Boolean,
        val modelName: String?,
        val error: String?,
        val readyForApproval: Boolean
    )

    private val chatMetaFlow = combine(
        combine(destinationFlow, activeSessionIdFlow, draftInputFlow) { d, s, dr -> Triple(d, s, dr) },
        combine(isSendingFlow, activeModelNameFlow, chatErrorFlow, readyForApprovalFlow) { send, mod, err, ready ->
            listOf(send, mod, err, ready)
        }
    ) { (dest, sessId, draft), rest ->
        ChatMeta(
            destination = dest,
            activeSessionId = sessId,
            draft = draft,
            isSending = rest[0] as Boolean,
            modelName = rest[1] as String?,
            error = rest[2] as String?,
            readyForApproval = rest[3] as Boolean
        )
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val goalsListFlow = todayIsoFlow.flatMapLatest { today ->
        repository.observeGoalsWithDetails(today)
    }

    val uiState: StateFlow<GoalsUiState> = combine(
        todayIsoFlow,
        goalsListFlow,
        activeMessagesFlow,
        chatMetaFlow,
        repository.hasApiKeyFlow
    ) { today, goals, messages, meta, hasKey ->
        val primary = goals.firstOrNull { it.goal.isPrimary && it.goal.status == GoalStatus.ACTIVE }
            ?: goals.firstOrNull { it.goal.isPrimary }
        val activeSecondary = goals.filter { it.goal.status == GoalStatus.ACTIVE && it.goal.id != primary?.goal?.id }
        val drafts = goals.filter { it.goal.status == GoalStatus.DRAFT && it.goal.id != primary?.goal?.id }
        val postponed = goals.filter {
            (it.goal.status == GoalStatus.POSTPONED || it.goal.status == GoalStatus.PAUSED) &&
                it.goal.id != primary?.goal?.id
        }
        val completed = goals.filter { it.goal.status == GoalStatus.COMPLETED && it.goal.id != primary?.goal?.id }

        GoalsUiState(
            todayIso = today,
            allGoals = goals,
            primaryGoal = primary,
            activeSecondaryGoals = activeSecondary,
            draftGoals = drafts,
            postponedGoals = postponed,
            completedGoals = completed,
            destination = meta.destination,
            activeSessionId = meta.activeSessionId,
            chatMessages = messages,
            draftInputText = meta.draft,
            isSending = meta.isSending,
            activeModelName = meta.modelName,
            chatErrorMessage = meta.error,
            readyForApproval = meta.readyForApproval,
            hasApiKey = hasKey
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = GoalsUiState(hasApiKey = repository.hasApiKey())
    )

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun refreshToday() {
        val latest = DateUtils.todayIso()
        if (todayIsoFlow.value != latest) {
            todayIsoFlow.value = latest
        }
    }

    fun navigateHome() {
        flushDraftNow()
        chatErrorFlow.value = null
        destinationFlow.value = GoalsDestination.Home
    }

    fun openGoalDetail(goalId: String) {
        flushDraftNow()
        chatErrorFlow.value = null
        destinationFlow.value = GoalsDestination.GoalDetail(goalId)
    }

    fun openManualEditor(existingGoalId: String? = null) {
        flushDraftNow()
        chatErrorFlow.value = null
        destinationFlow.value = GoalsDestination.ManualEditor(existingGoalId)
    }

    fun startNewAiCoachSession(targetYear: Int, dailyMinutes: Int, isArabic: Boolean) {
        viewModelScope.launch {
            val (goal, session) = repository.createDraftCoachGoalAndSession(
                targetYear = targetYear,
                dailyMinutes = dailyMinutes.coerceIn(5, 720),
                isArabic = isArabic
            )
            activeSessionIdFlow.value = session.id
            draftInputFlow.value = session.draftMessage
            chatErrorFlow.value = null
            readyForApprovalFlow.value = false
            destinationFlow.value = GoalsDestination.CoachChat(goal.id, session.id)
        }
    }

    fun resumeGoalChat(goalDetails: GoalWithDetails, isArabic: Boolean) {
        viewModelScope.launch {
            val session = goalDetails.latestSession ?: repository.getOrCreateSessionForGoal(
                goalId = goalDetails.goal.id,
                targetYear = goalDetails.goal.targetYear,
                dailyMinutes = goalDetails.goal.dailyMinutesAvailable
            )
            activeSessionIdFlow.value = session.id
            draftInputFlow.value = session.draftMessage.ifEmpty {
                if (goalDetails.goal.status == GoalStatus.DRAFT && goalDetails.creationProgressPercent == 0) {
                    GoalsCalculator.buildStarterCoachPrompt(
                        year = session.targetYear,
                        dailyMinutes = session.dailyMinutesAvailable,
                        isArabic = isArabic
                    )
                } else {
                    ""
                }
            }
            chatErrorFlow.value = null
            readyForApprovalFlow.value = goalDetails.creationProgressPercent >= 90
            destinationFlow.value = GoalsDestination.CoachChat(goalDetails.goal.id, session.id)
        }
    }

    fun updateDraftText(text: String) {
        draftInputFlow.value = text
        val sessionId = activeSessionIdFlow.value ?: return
        draftSaveJob?.cancel()
        draftSaveJob = viewModelScope.launch {
            delay(350L)
            repository.saveSessionDraft(sessionId, text)
        }
    }

    fun applyStarterTemplate(targetYear: Int, dailyMinutes: Int, isArabic: Boolean) {
        val sessionId = activeSessionIdFlow.value ?: return
        val prompt = GoalsCalculator.buildStarterCoachPrompt(targetYear, dailyMinutes, isArabic)
        draftInputFlow.value = prompt
        viewModelScope.launch {
            repository.updateSessionConfig(sessionId, targetYear, dailyMinutes)
            repository.saveSessionDraft(sessionId, prompt)
        }
    }

    fun updateSessionConfig(targetYear: Int, dailyMinutes: Int) {
        val sessionId = activeSessionIdFlow.value ?: return
        viewModelScope.launch {
            repository.updateSessionConfig(sessionId, targetYear, dailyMinutes)
        }
    }

    fun sendCoachMessage(isArabic: Boolean) {
        if (isSendingFlow.value) return // Prevent double-tap duplicate sends
        val sessionId = activeSessionIdFlow.value ?: return
        val message = draftInputFlow.value.trim()
        if (message.isEmpty()) return

        draftSaveJob?.cancel()
        chatErrorFlow.value = null
        isSendingFlow.value = true
        draftInputFlow.value = ""

        sendJob = viewModelScope.launch {
            try {
                val result = repository.sendCoachTurn(
                    sessionId = sessionId,
                    userText = message,
                    isArabic = isArabic,
                    onPartialStatus = { modelName ->
                        activeModelNameFlow.value = modelName
                    }
                )
                readyForApprovalFlow.value = result.readyForApproval ||
                    result.nextStage == GoalCreationStage.REVIEW_AND_APPROVE
            } catch (e: CoachApiKeyMissingException) {
                Log.w(TAG, "Coach turn missing API key")
                chatErrorFlow.value = e.message
            } catch (e: CoachNetworkUnavailableException) {
                Log.w(TAG, "Coach turn offline", e)
                chatErrorFlow.value = e.message
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Coach turn timed out", e)
                chatErrorFlow.value = if (isArabic) {
                    "انتهت مهلة الاتصال بالمدرب. تم حفظ رسالتك محلياً، يمكنك المحاولة مجدداً."
                } else {
                    "Coach request timed out. Your message was saved locally — please retry."
                }
            } catch (e: CancellationException) {
                Log.d(TAG, "Coach turn canceled by user")
                chatErrorFlow.value = if (isArabic) {
                    "تم إيقاف الطلب. رسالتك محفوظة محلياً."
                } else {
                    "Request stopped. Your message is safely saved."
                }
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Coach turn failed", e)
                chatErrorFlow.value = repository.formatCoachError(e, isArabic)
            } finally {
                isSendingFlow.value = false
                activeModelNameFlow.value = null
                sendJob = null
            }
        }
    }

    fun retryLastUserMessage(isArabic: Boolean) {
        val lastUser = uiState.value.chatMessages.lastOrNull {
            it.role == com.example.model.ChatMessageRole.USER
        } ?: return
        if (isSendingFlow.value) return
        val sessionId = activeSessionIdFlow.value ?: return
        chatErrorFlow.value = null
        isSendingFlow.value = true
        sendJob = viewModelScope.launch {
            try {
                val result = repository.sendCoachTurn(
                    sessionId = sessionId,
                    userText = lastUser.content,
                    isArabic = isArabic,
                    reuseLastUserMessage = true,
                    onPartialStatus = { activeModelNameFlow.value = it }
                )
                readyForApprovalFlow.value = result.readyForApproval ||
                    result.nextStage == GoalCreationStage.REVIEW_AND_APPROVE
            } catch (e: CoachApiKeyMissingException) {
                Log.w(TAG, "Retry missing API key")
                chatErrorFlow.value = e.message
            } catch (e: CoachNetworkUnavailableException) {
                Log.w(TAG, "Retry offline", e)
                chatErrorFlow.value = e.message
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Retry timed out", e)
                chatErrorFlow.value = if (isArabic) {
                    "انتهت مهلة الاتصال بالمدرب. تم حفظ رسالتك محلياً، يمكنك المحاولة مجدداً."
                } else {
                    "Coach request timed out. Your message was saved locally — please retry."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Retry failed", e)
                chatErrorFlow.value = repository.formatCoachError(e, isArabic)
            } finally {
                isSendingFlow.value = false
                activeModelNameFlow.value = null
                sendJob = null
            }
        }
    }

    fun stopGeneration() {
        sendJob?.cancel()
        sendJob = null
        isSendingFlow.value = false
        activeModelNameFlow.value = null
    }

    fun clearChatError() {
        chatErrorFlow.value = null
    }

    fun jumpToStage(stage: GoalCreationStage, isArabic: Boolean) {
        val sessionId = activeSessionIdFlow.value ?: return
        viewModelScope.launch {
            repository.jumpToStageForRevision(sessionId, stage)
            val promptHint = if (isArabic) {
                "أريد تعديل مرحلة «${stage.titleAr}»: "
            } else {
                "I'd like to revise stage '${stage.titleEn}': "
            }
            if (draftInputFlow.value.isBlank()) {
                draftInputFlow.value = promptHint
                repository.saveSessionDraft(sessionId, promptHint)
            }
        }
    }

    fun approveGoal(
        goalId: String,
        setAsPrimary: Boolean,
        saveCollectedAsSecondary: Boolean,
        isArabic: Boolean
    ) {
        viewModelScope.launch {
            val sessionId = activeSessionIdFlow.value
            repository.approveGoal(goalId, setAsPrimary)
            var extraSaved = 0
            if (saveCollectedAsSecondary && sessionId != null) {
                extraSaved = repository.saveSecondaryGoalsFromCollected(sessionId)
            }
            readyForApprovalFlow.value = false
            destinationFlow.value = GoalsDestination.GoalDetail(goalId)
            val msg = if (isArabic) {
                if (extraSaved > 0) "تم اعتماد الهدف وحفظ $extraSaved أهداف ثانوية!" else "تم اعتماد الهدف بنجاح!"
            } else {
                if (extraSaved > 0) "Goal approved and $extraSaved secondary goals saved!" else "Goal approved!"
            }
            _events.tryEmit(msg)
        }
    }

    fun saveManualGoal(input: ManualGoalInput, isArabic: Boolean): Boolean {
        if (input.title.trim().isEmpty()) {
            _events.tryEmit(
                if (isArabic) "يرجى إدخال اسم الهدف أولاً." else "Please enter a goal title first."
            )
            return false
        }
        viewModelScope.launch {
            val savedId = repository.saveManualGoal(input)
            destinationFlow.value = GoalsDestination.GoalDetail(savedId)
            _events.tryEmit(
                if (isArabic) "تم حفظ الهدف والخطة محلياً!" else "Goal and plan saved locally!"
            )
        }
        return true
    }

    fun setPrimaryGoal(goalId: String, isArabic: Boolean) {
        viewModelScope.launch {
            repository.setPrimaryGoal(goalId)
            _events.tryEmit(
                if (isArabic) "تم تعيينه كهدف رئيسي حالي." else "Set as your current primary goal."
            )
        }
    }

    fun updateGoalStatus(goalId: String, status: GoalStatus, isArabic: Boolean) {
        viewModelScope.launch {
            repository.updateGoalStatus(goalId, status)
            val msg = when (status) {
                GoalStatus.COMPLETED -> if (isArabic) "مبارك! تم تحديد الهدف كمكتمل." else "Goal marked completed."
                GoalStatus.POSTPONED -> if (isArabic) "تم تأجيل الهدف وحفظه." else "Goal postponed."
                GoalStatus.PAUSED -> if (isArabic) "تم إيقاف الهدف مؤقتاً." else "Goal paused."
                GoalStatus.ACTIVE -> if (isArabic) "تم تفعيل الهدف." else "Goal activated."
                GoalStatus.DRAFT -> if (isArabic) "تم نقل الهدف إلى المسودات." else "Moved to drafts."
            }
            _events.tryEmit(msg)
        }
    }

    fun deleteGoal(goalId: String, isArabic: Boolean) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            if (destinationFlow.value is GoalsDestination.GoalDetail &&
                (destinationFlow.value as GoalsDestination.GoalDetail).goalId == goalId
            ) {
                destinationFlow.value = GoalsDestination.Home
            }
            _events.tryEmit(if (isArabic) "تم حذف الهدف." else "Goal deleted.")
        }
    }

    fun logDailyProgress(
        goalId: String,
        dateIso: String,
        completed: Boolean,
        minutesSpent: Int,
        missedReason: String,
        note: String,
        isArabic: Boolean
    ) {
        viewModelScope.launch {
            repository.logDailyProgress(
                GoalProgressEntry(
                    goalId = goalId,
                    dateIso = dateIso,
                    completed = completed,
                    minutesSpent = minutesSpent.coerceAtLeast(0),
                    missedReason = missedReason.trim(),
                    note = note.trim()
                )
            )
            _events.tryEmit(
                if (isArabic) {
                    if (completed) "تم تسجيل إنجاز اليوم! استمر." else "تم تسجيل الملاحظة وسبب عدم الالتزام."
                } else {
                    if (completed) "Daily progress logged!" else "Missed day & reason recorded."
                }
            )
        }
    }

    fun deleteDailyProgress(goalId: String, dateIso: String) {
        viewModelScope.launch {
            repository.deleteDailyProgress(goalId, dateIso)
        }
    }

    private fun flushDraftNow() {
        draftSaveJob?.cancel()
        val sessionId = activeSessionIdFlow.value ?: return
        val draft = draftInputFlow.value
        viewModelScope.launch {
            repository.saveSessionDraft(sessionId, draft)
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = MeeqatDatabase.getInstance(application)
            val repo = GoalCoachRepository(application, db.goalVisionDao())
            return GoalsViewModel(application, repo) as T
        }
    }
}
