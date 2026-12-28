package com.example.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.GoalsCalculator
import com.example.model.GoalIfThenRule
import com.example.model.GoalProgressEntry
import com.example.model.GoalStatus
import com.example.model.GoalWithDetails
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale

private data class LogDialogState(
    val dateIso: String,
    val initialCompleted: Boolean,
    val existing: GoalProgressEntry?
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalDetailScreen(
    goalDetails: GoalWithDetails?,
    todayIso: String,
    isArabic: Boolean,
    onBack: () -> Unit,
    onEditPlan: () -> Unit,
    onOpenPromptBuilder: () -> Unit,
    onSetPrimary: () -> Unit,
    onChangeStatus: (GoalStatus) -> Unit,
    onDeleteGoal: () -> Unit,
    onLogProgress: (dateIso: String, completed: Boolean, minutes: Int, reason: String, note: String) -> Unit,
    onDeleteProgress: (dateIso: String) -> Unit
) {
    BackHandler(onBack = onBack)

    var showDeleteConfirm by remember { mutableStateOf(false) }
    var logDialogState by remember { mutableStateOf<LogDialogState?>(null) }
    val locale = remember(isArabic) { if (isArabic) Locale("ar") else Locale.US }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("goal_detail_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back"
                    )
                }
            },
            title = {
                Text(
                    text = goalDetails?.goal?.title
                        ?: if (isArabic) "تفاصيل الهدف" else "Goal Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            actions = {
                if (goalDetails != null) {
                    IconButton(
                        onClick = onOpenPromptBuilder,
                        modifier = Modifier.testTag("goal_detail_prompt_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = if (isArabic) "منشئ برومبت الأهداف" else "Goal Prompt Builder",
                            tint = MaterialTheme.colorScheme.secondary
                        )
                    }
                    IconButton(
                        onClick = onEditPlan,
                        modifier = Modifier.testTag("goal_detail_edit_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = if (isArabic) "تعديل الخطة" else "Edit plan"
                        )
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.testTag("goal_detail_delete_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = if (isArabic) "حذف الهدف" else "Delete goal",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        )

        if (goalDetails == null) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Text(
                        text = if (isArabic) "تعذر العثور على هذا الهدف." else "This goal could not be found.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onBack) {
                        Text(if (isArabic) "العودة لأهدافي" else "Back to My Goals")
                    }
                }
            }
            return@Column
        }

        val goal = goalDetails.goal
        val plan = goalDetails.plan
        val stats = goalDetails.executionStats
        val entriesByDate = remember(goalDetails.progressEntries) {
            goalDetails.progressEntries.associateBy { it.dateIso }
        }
        val sortedEntries = remember(goalDetails.progressEntries) {
            goalDetails.progressEntries.sortedByDescending { it.dateIso }
        }
        val last14Days = remember(todayIso) {
            (-13..0).map { DateUtils.addDays(todayIso, it) }
        }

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
                // Hero Goal Summary Card
                item {
                    HeroSummaryCard(
                        details = goalDetails,
                        isArabic = isArabic,
                        onSetPrimary = onSetPrimary
                    )
                }

                // Status Selector Row
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "حالة الهدف" else "Goal Status",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                GoalStatus.ACTIVE to (if (isArabic) "نشط" else "Active"),
                                GoalStatus.COMPLETED to (if (isArabic) "مكتمل" else "Completed"),
                                GoalStatus.POSTPONED to (if (isArabic) "مؤجل" else "Postponed"),
                                GoalStatus.PAUSED to (if (isArabic) "متوقف مؤقتاً" else "Paused")
                            ).forEach { (status, label) ->
                                FilterChip(
                                    selected = goal.status == status,
                                    onClick = { onChangeStatus(status) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("goal_status_chip_${status.name.lowercase()}")
                                )
                            }
                        }
                    }
                }

                // Prominent First 20-Minute Step Card
                val firstStep = plan?.firstStep20Min.orEmpty().trim()
                if (firstStep.isNotEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Bolt,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = if (isArabic) "أول خطوة عملية (20 دقيقة)" else "First Practical Step (20 min)",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                                Text(
                                    text = firstStep,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                        }
                    }
                }

                // Real Execution Tracking Section (STRICTLY separate from setup progress)
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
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
                                        imageVector = Icons.Rounded.TrackChanges,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isArabic) "تتبع الالتزام الفعلي" else "Real Execution Tracking",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            if (stats.totalLoggedDays == 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = if (isArabic) {
                                            "لا توجد بيانات تنفيذ مسجلة بعد. ابدأ بتسجيل التزامك اليوم لحساب النسبة الفعلية دون أي أرقام تقديرية."
                                        } else {
                                            "No execution data logged yet. Log today to calculate your real commitment percentage."
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(12.dp)
                                    )
                                }
                            }

                            // Metric Tiles Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MetricTile(
                                    label = if (isArabic) "الأسبوع" else "Weekly",
                                    value = stats.weeklyCommitmentPercent?.let { "$it%" } ?: "—",
                                    icon = Icons.Rounded.CalendarMonth,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = if (isArabic) "السلسلة" else "Streak",
                                    value = if (isArabic) "${stats.currentStreakDays}ي" else "${stats.currentStreakDays}d",
                                    icon = Icons.Rounded.LocalFireDepartment,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = if (isArabic) "الإجمالي" else "Overall",
                                    value = stats.overallCommitmentPercent?.let { "$it%" } ?: "—",
                                    icon = Icons.Rounded.CheckCircle,
                                    modifier = Modifier.weight(1f)
                                )
                                MetricTile(
                                    label = if (isArabic) "الدقائق" else "Minutes",
                                    value = "${stats.totalMinutesSpent}",
                                    icon = Icons.Rounded.Schedule,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            // Quick Log Today Buttons
                            val todayEntry = entriesByDate[todayIso]
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        logDialogState = LogDialogState(
                                            dateIso = todayIso,
                                            initialCompleted = true,
                                            existing = todayEntry
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("goal_detail_log_done_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "سجّل إنجاز اليوم" else "Log Done Today",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                OutlinedButton(
                                    onClick = {
                                        logDialogState = LogDialogState(
                                            dateIso = todayIso,
                                            initialCompleted = false,
                                            existing = todayEntry
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("goal_detail_log_missed_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Cancel,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (isArabic) "لم ألتزم اليوم" else "Missed Today",
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // 14-Day Interactive Commitment Grid
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = if (isArabic) "آخر 14 يوماً (اضغط لتسجيل أو تعديل أي يوم)" else "Last 14 Days (tap any day to log/edit)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val firstRow = last14Days.take(7)
                                val secondRow = last14Days.drop(7)
                                DayGridRow(
                                    dates = firstRow,
                                    entriesByDate = entriesByDate,
                                    todayIso = todayIso,
                                    locale = locale,
                                    onDayClick = { dateIso, entry ->
                                        logDialogState = LogDialogState(
                                            dateIso = dateIso,
                                            initialCompleted = entry?.completed ?: true,
                                            existing = entry
                                        )
                                    }
                                )
                                DayGridRow(
                                    dates = secondRow,
                                    entriesByDate = entriesByDate,
                                    todayIso = todayIso,
                                    locale = locale,
                                    onDayClick = { dateIso, entry ->
                                        logDialogState = LogDialogState(
                                            dateIso = dateIso,
                                            initialCompleted = entry?.completed ?: true,
                                            existing = entry
                                        )
                                    }
                                )
                            }

                            // Simple Weekly Review Card
                            if (stats.totalLoggedDays > 0) {
                                Surface(
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = if (isArabic) "المراجعة الأسبوعية المختصرة" else "Quick Weekly Review",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (isArabic) {
                                                "التزمت في ${stats.weeklyCommittedDays} من أصل ${stats.weeklyLoggedDays} أيام مسجّلة خلال آخر 7 أيام."
                                            } else {
                                                "Committed ${stats.weeklyCommittedDays} out of ${stats.weeklyLoggedDays} logged days in the last 7 days."
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (stats.topMissedReasons.isNotEmpty()) {
                                            Text(
                                                text = if (isArabic) "أكثر أسباب التعثر:" else "Top missed reasons:",
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.error
                                            )
                                            stats.topMissedReasons.forEach { (reason, count) ->
                                                Text(
                                                    text = "• $reason (${count}×)",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Structured Plan Cards
                if (goal.description.isNotBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "وصف الهدف" else "Description",
                            body = goal.description,
                            icon = Icons.Rounded.Flag
                        )
                    }
                }
                if (goal.motivation.isNotBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "لماذا أريد تحقيقه؟" else "Why This Matters",
                            body = goal.motivation,
                            icon = Icons.Rounded.Star
                        )
                    }
                }
                if (goal.desiredOutcome.isNotBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "النتيجة المطلوبة" else "Desired Outcome",
                            body = goal.desiredOutcome,
                            icon = Icons.Rounded.TrackChanges
                        )
                    }
                }
                if (!plan?.dailyPlan.isNullOrBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "خطوات التنفيذ اليومية" else "Execution Steps",
                            body = plan?.dailyPlan.orEmpty(),
                            icon = Icons.Rounded.CheckCircle
                        )
                    }
                }
                if (!plan?.weeklyPlan.isNullOrBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "الخطة الأسبوعية" else "Weekly Plan",
                            body = plan?.weeklyPlan.orEmpty(),
                            icon = Icons.Rounded.CalendarMonth
                        )
                    }
                }

                // If-Then Rules Section
                if (goalDetails.rules.isNotEmpty()) {
                    item {
                        IfThenRulesCard(
                            rules = goalDetails.rules,
                            isArabic = isArabic
                        )
                    }
                }

                if (!plan?.obstaclesAndSolutions.isNullOrBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "العقبات المتوقعة والحلول" else "Obstacles & Solutions",
                            body = plan?.obstaclesAndSolutions.orEmpty(),
                            icon = Icons.Rounded.WarningAmber
                        )
                    }
                }
                if (!plan?.additionalNotes.isNullOrBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "ملاحظات إضافية" else "Additional Notes",
                            body = plan?.additionalNotes.orEmpty(),
                            icon = Icons.Rounded.Notes
                        )
                    }
                }
                if (goal.rawPlanText.isNotBlank()) {
                    item {
                        PlanInfoCard(
                            title = if (isArabic) "النص الكامل للخطة" else "Full Plan Text",
                            body = goal.rawPlanText,
                            icon = Icons.Rounded.Notes
                        )
                    }
                }

                // Achievement / Progress History List
                if (sortedEntries.isNotEmpty()) {
                    item {
                        Text(
                            text = if (isArabic) {
                                "سجل الإنجاز والتعثر (${sortedEntries.size})"
                            } else {
                                "Progress History (${sortedEntries.size})"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    items(items = sortedEntries, key = { it.dateIso }) { entry ->
                        ProgressHistoryRow(
                            entry = entry,
                            locale = locale,
                            isArabic = isArabic,
                            onEdit = {
                                logDialogState = LogDialogState(
                                    dateIso = entry.dateIso,
                                    initialCompleted = entry.completed,
                                    existing = entry
                                )
                            },
                            onDelete = { onDeleteProgress(entry.dateIso) }
                        )
                    }
                }
            }
        }
    }

    // Delete Goal Confirmation Dialog
    if (showDeleteConfirm && goalDetails != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = {
                Text(
                    text = if (isArabic) "حذف الهدف؟" else "Delete Goal?",
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (isArabic) {
                        "سيتم حذف «${goalDetails.goal.title}» مع خطته وجلساته وسجل تتبعه نهائياً."
                    } else {
                        "This will permanently delete \"${goalDetails.goal.title}\" along with its plan, chat sessions, and logs."
                    }
                )
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteGoal()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("goal_detail_confirm_delete_button")
                ) {
                    Text(if (isArabic) "حذف" else "Delete")
                }
            }
        )
    }

    // Log Daily Progress Dialog
    logDialogState?.let { dialog ->
        LogDailyProgressDialog(
            dateIso = dialog.dateIso,
            initialCompleted = dialog.initialCompleted,
            existing = dialog.existing,
            defaultMinutes = goalDetails?.goal?.dailyMinutesAvailable ?: 30,
            locale = locale,
            isArabic = isArabic,
            onDismiss = { logDialogState = null },
            onDelete = if (dialog.existing != null) {
                {
                    onDeleteProgress(dialog.dateIso)
                    logDialogState = null
                }
            } else null,
            onSave = { completed, minutes, reason, note ->
                onLogProgress(dialog.dateIso, completed, minutes, reason, note)
                logDialogState = null
            }
        )
    }
}

@Composable
private fun HeroSummaryCard(
    details: GoalWithDetails,
    isArabic: Boolean,
    onSetPrimary: () -> Unit
) {
    val goal = details.goal
    val primaryColor = MaterialTheme.colorScheme.primary
    val gradient = Brush.linearGradient(
        colors = listOf(
            primaryColor,
            primaryColor.copy(alpha = 0.86f)
        )
    )
    val timeLabel = if (isArabic) {
        GoalsCalculator.formatDailyTimeAr(goal.dailyMinutesAvailable)
    } else {
        GoalsCalculator.formatDailyTimeEn(goal.dailyMinutesAvailable)
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(gradient)
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = if (goal.isPrimary) Color(0xFFF2C97D) else Color.White.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (goal.isPrimary) Icons.Rounded.Star else Icons.Rounded.Flag,
                            contentDescription = null,
                            tint = if (goal.isPrimary) Color(0xFF3E2700) else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (goal.isPrimary) {
                                if (isArabic) "الهدف الرئيسي" else "Primary Goal"
                            } else {
                                statusLabel(goal.status, isArabic)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (goal.isPrimary) Color(0xFF3E2700) else Color.White
                        )
                    }
                }

                if (!goal.isPrimary && goal.status != GoalStatus.DRAFT) {
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .testTag("goal_detail_set_primary_button")
                            .clickable(onClick = onSetPrimary)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.StarOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (isArabic) "تعيين كهدف رئيسي" else "Set Primary",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Text(
                text = goal.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "عام ${goal.targetYear}" else "Year ${goal.targetYear}",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                Text(
                    text = "• $timeLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f)
                )
                if (!goal.targetDateIso.isNullOrBlank()) {
                    Text(
                        text = "• ${goal.targetDateIso}",
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            // Show setup completeness clearly separated from execution commitment
            if (details.creationProgressPercent in 1..99) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isArabic) "تقدم إعداد الخطة" else "Plan Setup Progress",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Text(
                            text = "${details.creationProgressPercent}%",
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    LinearProgressIndicator(
                        progress = { details.creationProgressPercent / 100f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFFF2C97D),
                        trackColor = Color.White.copy(alpha = 0.25f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MetricTile(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DayGridRow(
    dates: List<String>,
    entriesByDate: Map<String, GoalProgressEntry>,
    todayIso: String,
    locale: Locale,
    onDayClick: (String, GoalProgressEntry?) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        dates.forEach { dateIso ->
            val entry = entriesByDate[dateIso]
            val isToday = dateIso == todayIso
            val bgColor = when {
                entry?.completed == true -> MaterialTheme.colorScheme.primary
                entry != null && !entry.completed -> MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
            }
            val fgColor = when {
                entry?.completed == true -> MaterialTheme.colorScheme.onPrimary
                entry != null && !entry.completed -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Surface(
                color = bgColor,
                shape = RoundedCornerShape(10.dp),
                border = if (isToday) {
                    BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
                } else null,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clickable { onDayClick(dateIso, entry) }
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = DateUtils.formatShortDayName(dateIso, locale).take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = fgColor.copy(alpha = 0.85f),
                        maxLines = 1
                    )
                    Text(
                        text = DateUtils.formatDayNumber(dateIso),
                        style = MaterialTheme.typography.labelMedium,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = fgColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun PlanInfoCard(
    title: String,
    body: String,
    icon: ImageVector
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun IfThenRulesCard(
    rules: List<GoalIfThenRule>,
    isArabic: Boolean
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isArabic) "قواعد إذا حدث كذا... فإنني أفعل كذا" else "If-Then Execution Rules",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            rules.forEachIndexed { idx, rule ->
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isArabic) {
                                "${idx + 1}. إذا حدث: ${rule.triggerCondition}"
                            } else {
                                "${idx + 1}. If: ${rule.triggerCondition}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (isArabic) {
                                "فإنني أفعل: ${rule.actionBehavior}"
                            } else {
                                "Then I will: ${rule.actionBehavior}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressHistoryRow(
    entry: GoalProgressEntry,
    locale: Locale,
    isArabic: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEdit)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (entry.completed) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (entry.completed) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                    contentDescription = null,
                    tint = if (entry.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = DateUtils.formatCompactDate(entry.dateIso, locale),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
                val detailText = when {
                    entry.completed && entry.minutesSpent > 0 ->
                        if (isArabic) "إنجاز • ${entry.minutesSpent} دقيقة" else "Completed • ${entry.minutesSpent} min"
                    entry.completed ->
                        if (isArabic) "إنجاز" else "Completed"
                    entry.missedReason.isNotBlank() ->
                        if (isArabic) "تعثر: ${entry.missedReason}" else "Missed: ${entry.missedReason}"
                    else ->
                        if (isArabic) "لم يلتزم" else "Missed"
                }
                Text(
                    text = detailText,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = if (isArabic) "حذف السجل" else "Delete entry",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LogDailyProgressDialog(
    dateIso: String,
    initialCompleted: Boolean,
    existing: GoalProgressEntry?,
    defaultMinutes: Int,
    locale: Locale,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onDelete: (() -> Unit)?,
    onSave: (completed: Boolean, minutes: Int, reason: String, note: String) -> Unit
) {
    var completed by remember { mutableStateOf(initialCompleted) }
    var minutesText by remember {
        mutableStateOf(
            if (existing != null && existing.minutesSpent > 0) existing.minutesSpent.toString()
            else defaultMinutes.coerceAtMost(60).toString()
        )
    }
    var reasonText by remember { mutableStateOf(existing?.missedReason.orEmpty()) }
    var noteText by remember { mutableStateOf(existing?.note.orEmpty()) }

    val quickReasons = remember(isArabic) {
        if (isArabic) listOf("ضيق الوقت", "إرهاق", "ظرف طارئ", "تسويف", "نسيان")
        else listOf("No time", "Tired", "Emergency", "Procrastination", "Forgot")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(
                    text = if (isArabic) "تسجيل المتابعة اليومية" else "Log Daily Progress",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = DateUtils.formatCompactDate(dateIso, locale),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = completed,
                        onClick = { completed = true },
                        label = {
                            Text(
                                text = if (isArabic) "أنجزت اليوم" else "Completed",
                                textAlign = TextAlign.Center
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !completed,
                        onClick = { completed = false },
                        label = {
                            Text(
                                text = if (isArabic) "لم ألتزم" else "Missed",
                                textAlign = TextAlign.Center
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (completed) {
                    OutlinedTextField(
                        value = minutesText,
                        onValueChange = { minutesText = it.filter { ch -> ch.isDigit() }.take(4) },
                        label = { Text(if (isArabic) "عدد الدقائق الفعلية" else "Actual minutes spent") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isArabic) "سبب عدم الالتزام" else "Reason for missing",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            quickReasons.forEach { r ->
                                FilterChip(
                                    selected = reasonText == r,
                                    onClick = { reasonText = r },
                                    label = { Text(r) }
                                )
                            }
                        }
                        OutlinedTextField(
                            value = reasonText,
                            onValueChange = { reasonText = it },
                            placeholder = {
                                Text(if (isArabic) "أو اكتب السبب هنا..." else "Or write a reason...")
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text(if (isArabic) "ملاحظة اختيارية" else "Optional note") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (onDelete != null) {
                    TextButton(onClick = onDelete) {
                        Text(
                            text = if (isArabic) "حذف" else "Delete",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val mins = if (completed) minutesText.toIntOrNull()?.coerceAtLeast(0) ?: 0 else 0
                    val reason = if (!completed) reasonText.trim() else ""
                    onSave(completed, mins, reason, noteText.trim())
                },
                modifier = Modifier.testTag("goal_detail_save_log_button")
            ) {
                Text(if (isArabic) "حفظ" else "Save")
            }
        }
    )
}

private fun statusLabel(status: GoalStatus, isArabic: Boolean): String = when (status) {
    GoalStatus.DRAFT -> if (isArabic) "قيد الإنشاء" else "Draft"
    GoalStatus.ACTIVE -> if (isArabic) "نشط" else "Active"
    GoalStatus.COMPLETED -> if (isArabic) "مكتمل" else "Completed"
    GoalStatus.POSTPONED -> if (isArabic) "مؤجل" else "Postponed"
    GoalStatus.PAUSED -> if (isArabic) "متوقف مؤقتاً" else "Paused"
}
