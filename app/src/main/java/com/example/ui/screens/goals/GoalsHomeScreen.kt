package com.example.ui.screens.goals

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PauseCircleOutline
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.GoalsCalculator
import com.example.model.GoalStatus
import com.example.model.GoalWithDetails
import com.example.ui.GoalsUiState
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun GoalsHomeScreen(
    state: GoalsUiState,
    isArabic: Boolean,
    currentYear: Int,
    onStartCoach: (targetYear: Int, dailyMinutes: Int) -> Unit,
    onOpenManualEditor: () -> Unit,
    onOpenGoalDetail: (String) -> Unit,
    onResumeDraft: (GoalWithDetails) -> Unit,
    onSetPrimary: (String) -> Unit,
    onQuickLogToday: (goalId: String, completed: Boolean, minutes: Int, reason: String) -> Unit
) {
    var showCoachSetupDialog by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Welcoming Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = if (isArabic) "أهدافي" else "My Goals & Vision",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isArabic) {
                            "اختر أولوية واحدة تستحق وقتك، ابنِ خطة واقعية، وتابع التزامك بهدوء طوال العام."
                        } else {
                            "Choose one priority worth your time, build a realistic plan, and track real commitment."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Primary Goal Spotlight or Empty Prompt
            item {
                val primary = state.primaryGoal
                if (primary != null) {
                    PrimaryGoalSpotlightCard(
                        details = primary,
                        todayIso = state.todayIso,
                        isArabic = isArabic,
                        onOpenDetail = { onOpenGoalDetail(primary.goal.id) },
                        onQuickComplete = {
                            onQuickLogToday(
                                primary.goal.id,
                                true,
                                primary.goal.dailyMinutesAvailable,
                                ""
                            )
                        }
                    )
                } else {
                    EmptyPrimaryGoalCard(
                        isArabic = isArabic,
                        onStartCoach = { showCoachSetupDialog = true }
                    )
                }
            }

            // Two Creation Action Buttons
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showCoachSetupDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("start_ai_coach_button"),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "مدرب أهدافي الذكي" else "AI Goal Coach",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenManualEditor,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("add_manual_goal_button"),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EditNote,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "إضافة خطة جاهزة" else "Manual Plan",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }

            // Draft Goals (In Creation)
            if (state.draftGoals.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = if (isArabic) "قيد الإنشاء" else "In Progress (Drafts)",
                        count = state.draftGoals.size
                    )
                }
                items(state.draftGoals, key = { it.goal.id }) { details ->
                    GoalSummaryCard(
                        details = details,
                        isArabic = isArabic,
                        badgeLabel = if (isArabic) {
                            "بناء الهدف: ${details.creationProgressPercent}%"
                        } else {
                            "Setup: ${details.creationProgressPercent}%"
                        },
                        badgeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        progressFraction = details.creationProgressPercent / 100f,
                        onClick = { onResumeDraft(details) },
                        actionText = if (isArabic) "متابعة المحادثة" else "Continue Chat",
                        onActionClick = { onResumeDraft(details) }
                    )
                }
            }

            // Other Active Saved Goals
            if (state.activeSecondaryGoals.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = if (isArabic) "أهداف نشطة أخرى" else "Other Active Goals",
                        count = state.activeSecondaryGoals.size
                    )
                }
                items(state.activeSecondaryGoals, key = { it.goal.id }) { details ->
                    val pct = details.executionStats.overallCommitmentPercent
                    GoalSummaryCard(
                        details = details,
                        isArabic = isArabic,
                        badgeLabel = if (pct != null) {
                            if (isArabic) "التزام $pct%" else "$pct% committed"
                        } else {
                            if (isArabic) "دون سجل بعد" else "No logs yet"
                        },
                        badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        progressFraction = pct?.let { it / 100f },
                        onClick = { onOpenGoalDetail(details.goal.id) },
                        actionText = if (isArabic) "تعيين كرئيسي" else "Set Primary",
                        onActionClick = { onSetPrimary(details.goal.id) }
                    )
                }
            }

            // Postponed & Paused Goals
            if (state.postponedGoals.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = if (isArabic) "مؤجلة ومتوقفة" else "Postponed & Paused",
                        count = state.postponedGoals.size
                    )
                }
                items(state.postponedGoals, key = { it.goal.id }) { details ->
                    val statusLabel = when (details.goal.status) {
                        GoalStatus.PAUSED -> if (isArabic) "متوقف" else "Paused"
                        else -> if (isArabic) "مؤجل" else "Postponed"
                    }
                    GoalSummaryCard(
                        details = details,
                        isArabic = isArabic,
                        badgeLabel = statusLabel,
                        badgeContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        badgeContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        progressFraction = null,
                        onClick = { onOpenGoalDetail(details.goal.id) },
                        actionText = if (isArabic) "تعيين كرئيسي" else "Make Primary",
                        onActionClick = { onSetPrimary(details.goal.id) }
                    )
                }
            }

            // Completed Goals
            if (state.completedGoals.isNotEmpty()) {
                item {
                    SectionLabel(
                        title = if (isArabic) "الأهداف المكتملة" else "Completed Goals",
                        count = state.completedGoals.size
                    )
                }
                items(state.completedGoals, key = { it.goal.id }) { details ->
                    GoalSummaryCard(
                        details = details,
                        isArabic = isArabic,
                        badgeLabel = if (isArabic) "مكتمل" else "Completed",
                        badgeContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        badgeContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        progressFraction = 1f,
                        onClick = { onOpenGoalDetail(details.goal.id) },
                        actionText = null,
                        onActionClick = null
                    )
                }
            }

            // Gentle onboarding hint when completely empty
            if (state.allGoals.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isArabic) "كيف تعمل ميزة الأهداف والرؤية؟" else "How Goals & Vision Works",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (isArabic) {
                                    "1. ناقش أهدافك مع المدرب الذكي (سؤال واحد في كل مرة).\n2. اختبر واقعية الهدف مقابل وقتك اليومي.\n3. ابنِ خطة «إذا حدث... فإنني أفعل...» وأول خطوة في 20 دقيقة.\n4. تابع التزامك اليومي ببيانات حقيقية طوال السنة."
                                } else {
                                    "1. Discuss your goals with the AI Coach (one question at a time).\n2. Stress-test realism against your real daily time.\n3. Build concrete If-Then rules and a 20-minute first step.\n4. Log real daily commitment all year long."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(16.dp)) }
        }
    }

    if (showCoachSetupDialog) {
        CoachSessionSetupDialog(
            initialYear = currentYear,
            isArabic = isArabic,
            onDismiss = { showCoachSetupDialog = false },
            onConfirm = { year, minutes ->
                showCoachSetupDialog = false
                onStartCoach(year, minutes)
            }
        )
    }
}

@Composable
private fun PrimaryGoalSpotlightCard(
    details: GoalWithDetails,
    todayIso: String,
    isArabic: Boolean,
    onOpenDetail: () -> Unit,
    onQuickComplete: () -> Unit
) {
    val stats = details.executionStats
    val loggedToday = details.progressEntries.firstOrNull { it.dateIso == todayIso }
    val primaryColor = MaterialTheme.colorScheme.primary
    val goldColor = MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onOpenDetail)
            .testTag("primary_goal_card")
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.linearGradient(
                        listOf(
                            primaryColor.copy(alpha = 0.94f),
                            primaryColor.copy(alpha = 0.80f)
                        )
                    )
                )
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = goldColor.copy(alpha = 0.25f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = Color(0xFFFBE7C6),
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (isArabic) "الهدف الرئيسي • ${details.goal.targetYear}" else "Primary Goal • ${details.goal.targetYear}",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFFBE7C6),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Text(
                    text = if (isArabic) {
                        "${details.goal.dailyMinutesAvailable} د/يوم"
                    } else {
                        "${details.goal.dailyMinutesAvailable}m/day"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.88f),
                    fontFamily = JetBrainsMonoFontFamily
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = details.goal.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (details.goal.desiredOutcome.isNotBlank()) {
                    Text(
                        text = details.goal.desiredOutcome,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            // Real execution metrics (never fabricated)
            val commitmentPct = stats.overallCommitmentPercent
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (commitmentPct != null) {
                            if (isArabic) "نسبة الالتزام الفعلي: $commitmentPct%" else "Actual commitment: $commitmentPct%"
                        } else {
                            if (isArabic) "لم يبدأ سجل الالتزام بعد" else "No execution logs yet"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.92f)
                    )
                    if (stats.currentStreakDays > 0) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalFireDepartment,
                                contentDescription = null,
                                tint = Color(0xFFF0BC5E),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isArabic) "${stats.currentStreakDays} يوم" else "${stats.currentStreakDays}d",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0xFFF0BC5E),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                if (commitmentPct != null) {
                    LinearProgressIndicator(
                        progress = { (commitmentPct / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(7.dp)
                            .clip(RoundedCornerShape(99.dp)),
                        color = Color(0xFFF0BC5E),
                        trackColor = Color.White.copy(alpha = 0.22f)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (loggedToday?.completed == true) {
                        Color(0xFFF0BC5E)
                    } else {
                        Color.White.copy(alpha = 0.18f)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = loggedToday?.completed != true, onClick = onQuickComplete)
                        .testTag("quick_log_primary_goal")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = if (loggedToday?.completed == true) Color(0xFF341E00) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = when {
                                loggedToday?.completed == true -> if (isArabic) "تم إنجاز اليوم" else "Done Today"
                                else -> if (isArabic) "تسجيل إنجاز اليوم" else "Log Today"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = if (loggedToday?.completed == true) Color(0xFF341E00) else Color.White,
                            maxLines = 1
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    modifier = Modifier.clickable(onClick = onOpenDetail)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) "التفاصيل" else "Details",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Icon(
                            imageVector = if (isArabic) Icons.Rounded.ChevronLeft else Icons.Rounded.ChevronRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPrimaryGoalCard(
    isArabic: Boolean,
    onStartCoach: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onStartCoach)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Text(
                text = if (isArabic) "لا يوجد هدف رئيسي بعد" else "No Primary Goal Selected Yet",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = if (isArabic) {
                    "ابدأ جلسة مركّزة مع «مدرب أهدافي الذكي» لتختار أولوية واحدة واضحة، أو أضف خطتك الجاهزة يدوياً."
                } else {
                    "Start a focused session with your AI Goal Coach to pick one clear priority, or add your own ready plan."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
private fun GoalSummaryCard(
    details: GoalWithDetails,
    isArabic: Boolean,
    badgeLabel: String,
    badgeContainerColor: Color,
    badgeContentColor: Color,
    progressFraction: Float?,
    onClick: () -> Unit,
    actionText: String?,
    onActionClick: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = details.goal.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = badgeContainerColor
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = badgeContentColor,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            if (details.goal.desiredOutcome.isNotBlank()) {
                Text(
                    text = details.goal.desiredOutcome,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (progressFraction != null) {
                LinearProgressIndicator(
                    progress = { progressFraction.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(99.dp)),
                    color = if (details.goal.status == GoalStatus.DRAFT) {
                        MaterialTheme.colorScheme.secondary
                    } else {
                        MaterialTheme.colorScheme.primary
                    },
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (details.goal.status == GoalStatus.PAUSED) {
                            Icons.Rounded.PauseCircleOutline
                        } else {
                            Icons.Rounded.Schedule
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${details.goal.targetYear} • ${details.goal.dailyMinutesAvailable} ${if (isArabic) "د/يوم" else "m/day"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = JetBrainsMonoFontFamily
                    )
                }

                if (actionText != null && onActionClick != null) {
                    TextButton(
                        onClick = onActionClick,
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = actionText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(title: String, count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontFamily = JetBrainsMonoFontFamily
        )
    }
}

@Composable
private fun CoachSessionSetupDialog(
    initialYear: Int,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (year: Int, dailyMinutes: Int) -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }
    var selectedMinutes by remember { mutableIntStateOf(60) }
    val yearOptions = listOf(initialYear, initialYear + 1, initialYear + 2)
    val minuteOptions = listOf(30, 45, 60, 90, 120)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "إعداد جلسة مدرب أهدافي الذكي" else "Start AI Goal Coach Session",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isArabic) "السنة المستهدفة" else "Target Year",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    yearOptions.forEach { yr ->
                        FilterChip(
                            selected = selectedYear == yr,
                            onClick = { selectedYear = yr },
                            label = { Text(yr.toString(), fontFamily = JetBrainsMonoFontFamily) }
                        )
                    }
                }

                Text(
                    text = if (isArabic) "الوقت اليومي المتاح" else "Daily Available Time",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    minuteOptions.forEach { min ->
                        FilterChip(
                            selected = selectedMinutes == min,
                            onClick = { selectedMinutes = min },
                            label = {
                                Text(
                                    text = if (isArabic) "${min}د" else "${min}m",
                                    fontFamily = JetBrainsMonoFontFamily
                                )
                            }
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Text(
                        text = GoalsCalculator.buildStarterCoachPrompt(selectedYear, selectedMinutes, isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedYear, selectedMinutes) },
                modifier = Modifier.testTag("confirm_start_coach_dialog")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isArabic) "بدء الجلسة" else "Start Session")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    )
}
