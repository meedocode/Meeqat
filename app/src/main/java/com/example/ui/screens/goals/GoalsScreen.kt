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
    onOpenAiSettings: () -> Unit,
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
                    currentYear = viewModel.currentYear(),
                    onStartCoach = { year, minutes ->
                        viewModel.startNewAiCoachSession(year, minutes, isArabic)
                    },
                    onOpenManualEditor = { viewModel.openManualEditor(null) },
                    onOpenGoalDetail = { viewModel.openGoalDetail(it) },
                    onResumeDraft = { details -> viewModel.resumeGoalChat(details, isArabic) },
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

            is GoalsDestination.CoachChat -> {
                val goalDetails = state.allGoals.firstOrNull { it.goal.id == dest.goalId }
                GoalCoachChatScreen(
                    goalDetails = goalDetails,
                    messages = state.chatMessages,
                    draftText = state.draftInputText,
                    isSending = state.isSending,
                    activeModelName = state.activeModelName,
                    errorMessage = state.chatErrorMessage,
                    readyForApproval = state.readyForApproval,
                    hasApiKey = state.hasApiKey,
                    isArabic = isArabic,
                    onBack = { viewModel.navigateHome() },
                    onDraftChange = { viewModel.updateDraftText(it) },
                    onSend = { viewModel.sendCoachMessage(isArabic) },
                    onStop = { viewModel.stopGeneration() },
                    onRetry = { viewModel.retryLastUserMessage(isArabic) },
                    onDismissError = { viewModel.clearChatError() },
                    onOpenAiSettings = onOpenAiSettings,
                    onUpdateConfig = { year, minutes ->
                        viewModel.updateSessionConfig(year, minutes)
                    },
                    onApplyStarterPrompt = { year, minutes ->
                        viewModel.applyStarterTemplate(year, minutes, isArabic)
                    },
                    onJumpToStage = { stage -> viewModel.jumpToStage(stage, isArabic) },
                    onApprove = { setAsPrimary, saveOthers ->
                        viewModel.approveGoal(dest.goalId, setAsPrimary, saveOthers, isArabic)
                    },
                    onEditManually = { viewModel.openManualEditor(dest.goalId) }
                )
            }

            is GoalsDestination.ManualEditor -> {
                val existing = dest.existingGoalId?.let { id ->
                    state.allGoals.firstOrNull { it.goal.id == id }
                }
                GoalManualEditorScreen(
                    existingGoal = existing,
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
                    onResumeCoach = {
                        if (goalDetails != null) viewModel.resumeGoalChat(goalDetails, isArabic)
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
