package com.example.ui.screens.goals

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.GoalsDestination
import com.example.ui.GoalsViewModel

@Composable
fun GoalsScreen(
    viewModel: GoalsViewModel,
    isArabic: Boolean,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.refreshToday()
        viewModel.events.collect { msg ->
            onShowMessage(msg)
        }
    }

    AnimatedContent(
        targetState = state.destination,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "goals_destination",
        modifier = modifier.fillMaxSize()
    ) { dest ->
        when (dest) {
            is GoalsDestination.Home -> {
                GoalsHomeScreen(
                    state = state,
                    isArabic = isArabic,
                    onOpenPromptBuilder = {
                        viewModel.openPromptBuilder(
                            initialYear = viewModel.currentYear(),
                            initialDailyMinutes = 60
                        )
                    },
                    onOpenGuide = { viewModel.openPlanningGuide() },
                    onOpenImportPlan = {
                        viewModel.openImportPlan(
                            defaultYear = viewModel.currentYear(),
                            defaultDailyMinutes = 60
                        )
                    },
                    onOpenManualEditor = { viewModel.openManualEditor(null) },
                    onOpenGoalDetail = { viewModel.openGoalDetail(it) },
                    onResumeDraft = { details -> viewModel.openManualEditor(details.goal.id) },
                    onSetPrimary = { viewModel.setPrimaryGoal(it, isArabic) },
                    onQuickLogToday = { goalId, completed, minutes, reason ->
                        viewModel.logDailyProgress(
                            goalId = goalId,
                            dateIso = state.todayIso,
                            completed = completed,
                            minutesSpent = minutes,
                            missedReason = reason,
                            note = "",
                            isArabic = isArabic
                        )
                    }
                )
            }

            is GoalsDestination.PromptBuilder -> {
                GoalPromptBuilderScreen(
                    initialYear = dest.initialYear,
                    initialDailyMinutes = dest.initialDailyMinutes,
                    isArabic = isArabic,
                    onBack = { viewModel.navigateHome() },
                    onOpenGuide = { viewModel.openPlanningGuide() },
                    onOpenImport = { year, minutes ->
                        viewModel.openImportPlan(defaultYear = year, defaultDailyMinutes = minutes)
                    },
                    onShowMessage = onShowMessage
                )
            }

            is GoalsDestination.PlanningGuide -> {
                GoalPlanningGuideScreen(
                    defaultYear = viewModel.currentYear(),
                    isArabic = isArabic,
                    onBack = { viewModel.navigateHome() },
                    onOpenPromptBuilder = { viewModel.openPromptBuilder() },
                    onOpenImport = { viewModel.openImportPlan() },
                    onShowMessage = onShowMessage
                )
            }

            is GoalsDestination.ImportPlan -> {
                GoalImportPlanScreen(
                    defaultYear = dest.defaultYear,
                    defaultDailyMinutes = dest.defaultDailyMinutes,
                    isArabic = isArabic,
                    onBack = { viewModel.navigateHome() },
                    onOpenGuide = { viewModel.openPlanningGuide() },
                    onProceedToEditor = { parsedInput ->
                        viewModel.openManualEditor(existingGoalId = null, prefill = parsedInput)
                    },
                    onShowMessage = onShowMessage
                )
            }

            is GoalsDestination.ManualEditor -> {
                val existing = dest.existingGoalId?.let { id ->
                    state.allGoals.firstOrNull { it.goal.id == id }
                }
                GoalManualEditorScreen(
                    existingGoal = existing,
                    prefill = dest.prefill,
                    defaultYear = viewModel.currentYear(),
                    isArabic = isArabic,
                    onBack = {
                        if (existing != null) viewModel.openGoalDetail(existing.goal.id)
                        else viewModel.navigateHome()
                    },
                    onSave = { input -> viewModel.saveManualGoal(input, isArabic) }
                )
            }

            is GoalsDestination.GoalDetail -> {
                val goalDetails = state.allGoals.firstOrNull { it.goal.id == dest.goalId }
                GoalDetailScreen(
                    goalDetails = goalDetails,
                    todayIso = state.todayIso,
                    isArabic = isArabic,
                    onBack = { viewModel.navigateHome() },
                    onEditPlan = { viewModel.openManualEditor(dest.goalId) },
                    onOpenPromptBuilder = {
                        viewModel.openPromptBuilder(
                            initialYear = goalDetails?.goal?.targetYear ?: viewModel.currentYear(),
                            initialDailyMinutes = goalDetails?.goal?.dailyMinutesAvailable ?: 60
                        )
                    },
                    onSetPrimary = { viewModel.setPrimaryGoal(dest.goalId, isArabic) },
                    onChangeStatus = { status -> viewModel.updateGoalStatus(dest.goalId, status, isArabic) },
                    onDeleteGoal = { viewModel.deleteGoal(dest.goalId, isArabic) },
                    onLogProgress = { dateIso, completed, minutes, reason, note ->
                        viewModel.logDailyProgress(
                            goalId = dest.goalId,
                            dateIso = dateIso,
                            completed = completed,
                            minutesSpent = minutes,
                            missedReason = reason,
                            note = note,
                            isArabic = isArabic
                        )
                    },
                    onDeleteProgress = { dateIso ->
                        viewModel.deleteDailyProgress(dest.goalId, dateIso)
                    }
                )
            }
        }
    }
}
