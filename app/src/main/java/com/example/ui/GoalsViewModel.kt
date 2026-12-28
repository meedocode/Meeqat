package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.GoalCoachRepository
import com.example.data.MeeqatDatabase
import com.example.domain.DateUtils
import com.example.model.GoalProgressEntry
import com.example.model.GoalStatus
import com.example.model.GoalWithDetails
import com.example.model.ManualGoalInput
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Calendar

sealed interface GoalsDestination {
    data object Home : GoalsDestination
    data class PromptBuilder(val initialYear: Int, val initialDailyMinutes: Int = 60) : GoalsDestination
    data object PlanningGuide : GoalsDestination
    data class ImportPlan(val defaultYear: Int, val defaultDailyMinutes: Int = 60) : GoalsDestination
    data class ManualEditor(
        val existingGoalId: String? = null,
        val prefill: ManualGoalInput? = null
    ) : GoalsDestination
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
    val destination: GoalsDestination = GoalsDestination.Home
)

class GoalsViewModel(
    application: Application,
    private val repository: GoalCoachRepository
) : AndroidViewModel(application) {

    private val todayIsoFlow = MutableStateFlow(DateUtils.todayIso())
    private val destinationFlow = MutableStateFlow<GoalsDestination>(GoalsDestination.Home)

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val events: SharedFlow<String> = _events.asSharedFlow()

    val uiState: StateFlow<GoalsUiState> = combine(
        todayIsoFlow,
        repository.observeGoalsWithDetails(todayIsoFlow.value),
        destinationFlow
    ) { todayIso, goals, destination ->
        val primary = goals.firstOrNull { it.goal.isPrimary && it.goal.status == GoalStatus.ACTIVE }
        val activeSecondary = goals.filter {
            it.goal.status == GoalStatus.ACTIVE && it.goal.id != primary?.goal?.id
        }
        val drafts = goals.filter { it.goal.status == GoalStatus.DRAFT }
        val postponed = goals.filter {
            it.goal.status == GoalStatus.POSTPONED || it.goal.status == GoalStatus.PAUSED
        }
        val completed = goals.filter { it.goal.status == GoalStatus.COMPLETED }

        GoalsUiState(
            todayIso = todayIso,
            allGoals = goals,
            primaryGoal = primary,
            activeSecondaryGoals = activeSecondary,
            draftGoals = drafts,
            postponedGoals = postponed,
            completedGoals = completed,
            destination = destination
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = GoalsUiState()
    )

    fun refreshToday() {
        todayIsoFlow.value = DateUtils.todayIso()
    }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun navigateHome() {
        destinationFlow.value = GoalsDestination.Home
    }

    fun openPromptBuilder(initialYear: Int = currentYear(), initialDailyMinutes: Int = 60) {
        destinationFlow.value = GoalsDestination.PromptBuilder(
            initialYear = initialYear,
            initialDailyMinutes = initialDailyMinutes
        )
    }

    fun openPlanningGuide() {
        destinationFlow.value = GoalsDestination.PlanningGuide
    }

    fun openImportPlan(defaultYear: Int = currentYear(), defaultDailyMinutes: Int = 60) {
        destinationFlow.value = GoalsDestination.ImportPlan(
            defaultYear = defaultYear,
            defaultDailyMinutes = defaultDailyMinutes
        )
    }

    fun openManualEditor(existingGoalId: String? = null, prefill: ManualGoalInput? = null) {
        destinationFlow.value = GoalsDestination.ManualEditor(
            existingGoalId = existingGoalId,
            prefill = prefill
        )
    }

    fun openGoalDetail(goalId: String) {
        destinationFlow.value = GoalsDestination.GoalDetail(goalId)
    }

    fun saveManualGoal(input: ManualGoalInput, isArabic: Boolean): Boolean {
        if (input.title.isBlank()) {
            _events.tryEmit(if (isArabic) "يرجى إدخال اسم الهدف" else "Please enter a goal title")
            return false
        }
        viewModelScope.launch {
            val savedId = repository.saveManualGoal(input)
            destinationFlow.value = GoalsDestination.GoalDetail(savedId)
            _events.tryEmit(
                if (isArabic) "تم حفظ الهدف والخطة بنجاح" else "Goal & plan saved offline"
            )
        }
        return true
    }

    fun setPrimaryGoal(goalId: String, isArabic: Boolean) {
        viewModelScope.launch {
            repository.setPrimaryGoal(goalId)
            _events.tryEmit(
                if (isArabic) "تم تعيين الهدف الرئيسي الحالي" else "Primary goal updated"
            )
        }
    }

    fun updateGoalStatus(goalId: String, status: GoalStatus, isArabic: Boolean) {
        viewModelScope.launch {
            repository.updateGoalStatus(goalId, status)
            val msg = when (status) {
                GoalStatus.ACTIVE -> if (isArabic) "تم تفعيل الهدف" else "Goal activated"
                GoalStatus.COMPLETED -> if (isArabic) "مبارك! تم تحديد الهدف كمكتمل" else "Goal marked completed"
                GoalStatus.POSTPONED -> if (isArabic) "تم تأجيل الهدف وحفظه بأمان" else "Goal postponed"
                GoalStatus.PAUSED -> if (isArabic) "تم إيقاف الهدف مؤقتاً" else "Goal paused"
                GoalStatus.DRAFT -> if (isArabic) "تم نقل الهدف إلى المسودات" else "Moved to drafts"
            }
            _events.tryEmit(msg)
        }
    }

    fun deleteGoal(goalId: String, isArabic: Boolean) {
        viewModelScope.launch {
            repository.deleteGoal(goalId)
            destinationFlow.value = GoalsDestination.Home
            _events.tryEmit(if (isArabic) "تم حذف الهدف" else "Goal deleted")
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
                    minutesSpent = if (completed) minutesSpent.coerceAtLeast(0) else 0,
                    missedReason = if (!completed) missedReason.trim() else "",
                    note = note.trim()
                )
            )
            _events.tryEmit(
                if (completed) {
                    if (isArabic) "تم تسجيل إنجاز اليوم" else "Daily commitment logged"
                } else {
                    if (isArabic) "تم حفظ سبب التعثر" else "Missed day logged"
                }
            )
        }
    }

    fun deleteDailyProgress(goalId: String, dateIso: String) {
        viewModelScope.launch {
            repository.deleteDailyProgress(goalId, dateIso)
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
