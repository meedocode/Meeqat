package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.EventAvailable
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AchievementMilestone
import com.example.domain.DailyCompletionStat
import com.example.domain.DateUtils
import com.example.domain.GoalProgress
import com.example.domain.MilestoneCategory
import com.example.domain.PeriodBucket
import com.example.domain.TaskConsistencyStat
import com.example.model.GoalMetricType
import com.example.model.PrayerKey
import com.example.model.StatsTimeframe
import com.example.model.TaskCategory
import com.example.model.UserGoal
import com.example.ui.MeeqatUiState
import com.example.ui.components.DayDetailSheet
import com.example.ui.components.GoalEditorSheet
import com.example.ui.components.MonthCalendarGrid
import com.example.ui.components.categoryColor
import com.example.ui.components.categoryIcon
import com.example.ui.components.prayerColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
fun StatsScreen(
    state: MeeqatUiState,
    onSetTimeframe: (StatsTimeframe) -> Unit,
    onShiftPeriod: (Int) -> Unit,
    onSelectYearMonth: (Int, Int) -> Unit,
    onToggleTaskForDate: (taskId: String, dateIso: String) -> Unit,
    onTogglePrayerForDate: (dateIso: String, prayerKey: PrayerKey) -> Unit,
    onOpenDateInSchedule: (String) -> Unit,
    onSaveGoal: (
        existingId: String?,
        title: String,
        metricType: GoalMetricType,
        targetValue: Int,
        targetTaskId: String?
    ) -> Boolean,
    onDeleteGoal: (String) -> Unit,
    onAcknowledgeAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = state.strings
    val isArabic = strings.isArabic
    val stats = state.statistics
    val todayStat = stats.todayStat
    val analytics = state.periodAnalytics
    val achievements = state.achievements

    var inspectedDateIso by remember { mutableStateOf<String?>(null) }
    var isGoalEditorOpen by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<UserGoal?>(null) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Minimal Header + Today Summary Pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = strings.statsOverviewTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = DateUtils.formatHijriDate(state.todayIso, isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { inspectedDateIso = state.todayIso }
                        .testTag("stats_daily_summary_card")
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = strings.statsTodaySummaryTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "${(todayStat.combinedRatio * 100).roundToInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }

            // 2. Dynamic Contextual Encouragement Banner
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("encouragement_banner")
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.padding(14.dp)
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = achievements.encouragement.headline(isArabic),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = achievements.encouragement.body(isArabic),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            // 3. New Goal / Badge Achieved Celebration Banner
            AnimatedVisibility(visible = achievements.newlyUnlocked.isNotEmpty()) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f),
                            RoundedCornerShape(20.dp)
                        )
                        .testTag("new_goal_achieved_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(26.dp)
                            )
                            Text(
                                text = strings.newGoalAchievedTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            achievements.newlyUnlocked.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = item.title(isArabic),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = onAcknowledgeAll,
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("acknowledge_achievements_button")
                        ) {
                            Text(strings.acknowledgeGreat)
                        }
                    }
                }
            }

            // 4. Customizable Personal Goals ("أهدافي")
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("my_goals_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.myGoalsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                editingGoal = null
                                isGoalEditorOpen = true
                            },
                            modifier = Modifier.testTag("add_goal_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(17.dp)
                            )
                            Spacer(modifier = Modifier.size(4.dp))
                            Text(strings.addGoal)
                        }
                    }

                    if (achievements.customGoalProgress.isEmpty()) {
                        Text(
                            text = strings.noGoalsHint,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        achievements.customGoalProgress.forEach { gp ->
                            CustomGoalRow(
                                progress = gp,
                                strings = strings,
                                onEdit = {
                                    editingGoal = gp.goal
                                    isGoalEditorOpen = true
                                },
                                onDelete = { onDeleteGoal(gp.goal.id) }
                            )
                        }
                    }
                }
            }

            // 5. Automatic Milestones & Badges
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("milestones_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.WorkspacePremium,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.milestonesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "${achievements.totalUnlockedMilestones}/${achievements.milestones.size}",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    achievements.milestones.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            pair.forEach { milestone ->
                                MilestoneBadgeTile(
                                    milestone = milestone,
                                    isArabic = isArabic,
                                    unlockedLabel = strings.unlockedLabel,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // 6. 4-Way Multi-Range Switcher: Week | Month | Year | All
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("stats_timeframe_selector")
            ) {
                val options = listOf(
                    StatsTimeframe.WEEK to strings.statsTimeframeWeek,
                    StatsTimeframe.MONTH to strings.statsTimeframeMonth,
                    StatsTimeframe.YEAR to strings.statsTimeframeYear,
                    StatsTimeframe.ALL_TIME to strings.statsTimeframeAll
                )
                options.forEachIndexed { idx, (tf, label) ->
                    SegmentedButton(
                        selected = state.statsTimeframe == tf,
                        onClick = { onSetTimeframe(tf) },
                        shape = SegmentedButtonDefaults.itemShape(idx, options.size),
                        label = { Text(label, maxLines = 1) },
                        modifier = Modifier.testTag("stats_timeframe_${tf.name.lowercase()}")
                    )
                }
            }

            // 7. Period Navigator Row
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (state.statsTimeframe != StatsTimeframe.ALL_TIME) {
                        IconButton(
                            onClick = { onShiftPeriod(-1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stats_prev_period")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = strings.prevWeekDesc
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }

                    Text(
                        text = analytics.periodTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("stats_period_title")
                    )

                    if (state.statsTimeframe != StatsTimeframe.ALL_TIME) {
                        IconButton(
                            onClick = { onShiftPeriod(1) },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("stats_next_period")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = strings.nextWeekDesc
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }
            }

            // 8. 2-Up Primary Period KPIs (Unified Completed + Mosque Prayers)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PeriodKpiCard(
                    title = strings.unifiedCompletedLabel,
                    value = "${analytics.unifiedCompleted}/${analytics.unifiedTotal}",
                    rateText = "${(analytics.combinedRate * 100).roundToInt()}%",
                    icon = Icons.Rounded.TaskAlt,
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_kpi_tasks")
                )
                PeriodKpiCard(
                    title = strings.statsPrayersDone,
                    value = "${analytics.prayersCompleted}/${analytics.prayersTotal}",
                    rateText = "${(analytics.prayerRate * 100).roundToInt()}%",
                    icon = Icons.Rounded.Mosque,
                    accent = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_kpi_prayers")
                )
            }

            // 9. 3-Stat Consistency Summary Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CompactSummaryChip(
                    label = strings.statsPerfectDays,
                    value = "${analytics.perfectDays}",
                    icon = Icons.Rounded.CheckCircle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                CompactSummaryChip(
                    label = strings.statsActiveDays,
                    value = "${analytics.activeDays}/${analytics.evaluatedDays}",
                    icon = Icons.Rounded.EventAvailable,
                    tint = MaterialTheme.colorScheme.tertiary,
                    modifier = Modifier.weight(1f)
                )
                CompactSummaryChip(
                    label = strings.statsBestStreak,
                    value = "${analytics.bestStreak} ${strings.daysUnit}",
                    icon = Icons.Rounded.LocalFireDepartment,
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stat_kpi_streak")
                )
            }

            // 10. MONTH View: Full Interactive Calendar Grid
            if (state.statsTimeframe == StatsTimeframe.MONTH) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                            RoundedCornerShape(20.dp)
                        )
                        .testTag("stats_month_calendar_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.statsCalendarTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        MonthCalendarGrid(
                            strings = strings,
                            year = state.statsYear,
                            month = state.statsMonth,
                            weekStart = state.settings.weekStart,
                            todayIso = state.todayIso,
                            selectedDateIso = inspectedDateIso,
                            daySummaries = analytics.daySummariesByDate,
                            onSelectDate = { dateIso -> inspectedDateIso = dateIso },
                            onPrevMonth = { onShiftPeriod(-1) },
                            onNextMonth = { onShiftPeriod(1) },
                            onSelectYearMonth = onSelectYearMonth,
                            onJumpToday = {
                                val (ty, tm) = DateUtils.yearMonthOf(state.todayIso)
                                onSelectYearMonth(ty, tm)
                                inspectedDateIso = state.todayIso
                            }
                        )
                        Text(
                            text = strings.calendarTapDayHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // 11. YEAR View: Scrollable 53x7 Year Activity Heatmap
            if (state.statsTimeframe == StatsTimeframe.YEAR && analytics.yearHeatmapDays.isNotEmpty()) {
                YearHeatmapCard(
                    title = strings.statsYearHeatmapTitle,
                    lessLabel = strings.statsHeatmapLess,
                    moreLabel = strings.statsHeatmapMore,
                    hintLabel = strings.calendarTapDayHint,
                    days = analytics.yearHeatmapDays,
                    onSelectDay = { dateIso -> inspectedDateIso = dateIso }
                )
            }

            // 12. Period Breakdown Bar Chart
            val chartTitle = when (state.statsTimeframe) {
                StatsTimeframe.WEEK -> strings.statsWeeklyChartTitle
                StatsTimeframe.MONTH -> strings.statsWeeklyChartTitle
                StatsTimeframe.YEAR -> strings.statsMonthlyTrendTitle
                StatsTimeframe.ALL_TIME -> strings.statsYearlyTrendTitle
            }
            PeriodBreakdownChartCard(
                title = chartTitle,
                buckets = analytics.buckets,
                clickableKeysAsDates = state.statsTimeframe == StatsTimeframe.WEEK,
                onSelectDate = { dateIso -> inspectedDateIso = dateIso }
            )

            // 13. Per-Task Consistency Results
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(20.dp)
                    )
                    .testTag("stats_task_consistency_card")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = strings.statsTaskConsistencyTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (analytics.taskConsistency.isEmpty()) {
                        Text(
                            text = strings.statsNoTasksYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        analytics.taskConsistency.forEach { item ->
                            TaskConsistencyRow(item = item)
                        }
                    }
                }
            }

            // 14. Today's Mosque Prayers Quick Check-in
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.prayersSectionTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${state.todayCompletedPrayers.size}/5 ${strings.mosquePrayersCountLabel}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerKey.obligatory.forEach { key ->
                            val isDone = key in state.todayCompletedPrayers
                            val accent = prayerColor(key)
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(3.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .defaultMinSize(minHeight = 52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isDone) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surface
                                    )
                                    .border(
                                        1.dp,
                                        if (isDone) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                        RoundedCornerShape(14.dp)
                                    )
                                    .clickable { onTogglePrayerForDate(state.todayIso, key) }
                                    .padding(vertical = 8.dp, horizontal = 3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mosque,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = strings.prayerName(key),
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(if (isDone) accent else Color.Transparent)
                                        .border(1.dp, accent, CircleShape)
                                ) {
                                    if (isDone) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(10.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 15. Category Distribution
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.statsCategoriesTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TaskCategory.entries.forEach { cat ->
                        val count = stats.categoryTotals[cat] ?: 0
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = categoryIcon(cat),
                                    contentDescription = null,
                                    tint = categoryColor(cat),
                                    modifier = Modifier.size(17.dp)
                                )
                                Text(
                                    text = strings.categoryName(cat),
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }
                            Text(
                                text = count.toString(),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = categoryColor(cat)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    inspectedDateIso?.let { targetDate ->
        DayDetailSheet(
            dateIso = targetDate,
            todayIso = state.todayIso,
            strings = strings,
            settings = state.settings,
            allTasks = state.allTasks,
            completionRecords = state.completionRecords,
            weekSnapshots = state.weekSnapshots,
            onToggleTask = { taskId -> onToggleTaskForDate(taskId, targetDate) },
            onTogglePrayer = { prayerKey -> onTogglePrayerForDate(targetDate, prayerKey) },
            onOpenInSchedule = onOpenDateInSchedule,
            onDismiss = { inspectedDateIso = null }
        )
    }

    if (isGoalEditorOpen) {
        GoalEditorSheet(
            strings = strings,
            existingGoal = editingGoal,
            allTasks = state.allTasks,
            onDismiss = { isGoalEditorOpen = false },
            onSave = onSaveGoal,
            onDelete = onDeleteGoal
        )
    }
}

@Composable
private fun CustomGoalRow(
    progress: GoalProgress,
    strings: com.example.i18n.AppStrings,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val suffix = if (progress.goal.metricType == GoalMetricType.DAILY_COMPLETION_PERCENT) "%" else ""
    val accent = if (progress.isAchieved) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onEdit)
            .testTag("custom_goal_${progress.goal.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = progress.goal.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(strings.goalMetricName(progress.goal.metricType))
                            progress.taskTitle?.let { append(" · $it") }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (progress.isAchieved) {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = strings.goalReachedBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editGoal,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteGoal,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { progress.ratio },
                    color = accent,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
                Text(
                    text = "${progress.currentValue}$suffix / ${progress.targetValue}$suffix",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
        }
    }
}

@Composable
private fun MilestoneBadgeTile(
    milestone: AchievementMilestone,
    isArabic: Boolean,
    unlockedLabel: String,
    modifier: Modifier = Modifier
) {
    val unlocked = milestone.isUnlocked
    val accent = when (milestone.category) {
        MilestoneCategory.MOSQUE -> MaterialTheme.colorScheme.primary
        MilestoneCategory.STREAK -> MaterialTheme.colorScheme.secondary
        MilestoneCategory.TASKS -> MaterialTheme.colorScheme.tertiary
    }
    val icon = when (milestone.category) {
        MilestoneCategory.MOSQUE -> Icons.Rounded.Mosque
        MilestoneCategory.STREAK -> Icons.Rounded.LocalFireDepartment
        MilestoneCategory.TASKS -> Icons.Rounded.TaskAlt
    }

    Surface(
        color = if (unlocked) accent.copy(alpha = 0.12f) else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
            .border(
                1.dp,
                if (unlocked) accent.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.16f),
                RoundedCornerShape(16.dp)
            )
            .testTag("milestone_${milestone.id}")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
                if (unlocked) {
                    Surface(
                        color = accent,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = unlockedLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                } else {
                    Text(
                        text = "${milestone.currentValue}/${milestone.targetValue}",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = milestone.title(isArabic),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = milestone.description(isArabic),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            LinearProgressIndicator(
                progress = { milestone.progressRatio },
                color = if (unlocked) accent else MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun PeriodKpiCard(
    title: String,
    value: String,
    rateText: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
            RoundedCornerShape(18.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = rateText,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactSummaryChip(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier.border(
            1.dp,
            MaterialTheme.colorScheme.outline.copy(alpha = 0.20f),
            RoundedCornerShape(16.dp)
        )
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = value,
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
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
private fun YearHeatmapCard(
    title: String,
    lessLabel: String,
    moreLabel: String,
    hintLabel: String,
    days: List<DailyCompletionStat>,
    onSelectDay: (String) -> Unit
) {
    val weekColumns = remember(days) { days.chunked(7) }
    val primaryColor = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                RoundedCornerShape(20.dp)
            )
            .testTag("stats_year_heatmap_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = lessLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(0f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(
                                    if (level == 0f) emptyColor else primaryColor.copy(alpha = 0.18f + level * 0.72f)
                                )
                        )
                    }
                    Text(
                        text = moreLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                weekColumns.forEach { colDays ->
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        colDays.forEach { day ->
                            val ratio = day.combinedRatio
                            val cellColor = when {
                                !day.hasAnyActivity -> emptyColor
                                ratio >= 0.85f -> primaryColor
                                ratio >= 0.55f -> primaryColor.copy(alpha = 0.68f)
                                ratio >= 0.25f -> primaryColor.copy(alpha = 0.40f)
                                else -> primaryColor.copy(alpha = 0.20f)
                            }
                            Box(
                                modifier = Modifier
                                    .size(11.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(cellColor)
                                    .clickable { onSelectDay(day.dateIso) }
                            )
                        }
                    }
                }
            }

            Text(
                text = hintLabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun PeriodBreakdownChartCard(
    title: String,
    buckets: List<PeriodBucket>,
    clickableKeysAsDates: Boolean,
    onSelectDate: (String) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            val primaryColor = MaterialTheme.colorScheme.primary
            val secondaryColor = MaterialTheme.colorScheme.secondary
            val trackColor = MaterialTheme.colorScheme.surfaceVariant

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(136.dp)
                    .testTag("stats_period_bar_chart")
            ) {
                if (buckets.isEmpty()) return@Canvas
                val slotWidth = size.width / buckets.size
                val barWidth = (slotWidth * 0.26f).coerceIn(5f, 18f)
                val maxBarHeight = size.height - 8f

                buckets.forEachIndexed { idx, bucket ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val pRatio = bucket.prayerRatio.coerceIn(0f, 1f)
                    val tRatio = bucket.taskRatio.coerceIn(0f, 1f)

                    val pLeft = centerX - barWidth - 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(pLeft, 4f),
                        size = Size(barWidth, maxBarHeight),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    val pH = (maxBarHeight * pRatio).coerceAtLeast(if (pRatio > 0f) 6f else 0f)
                    if (pH > 0f) {
                        drawRoundRect(
                            color = secondaryColor,
                            topLeft = Offset(pLeft, 4f + (maxBarHeight - pH)),
                            size = Size(barWidth, pH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }

                    val tLeft = centerX + 2f
                    drawRoundRect(
                        color = trackColor,
                        topLeft = Offset(tLeft, 4f),
                        size = Size(barWidth, maxBarHeight),
                        cornerRadius = CornerRadius(6f, 6f)
                    )
                    val tH = (maxBarHeight * tRatio).coerceAtLeast(if (tRatio > 0f) 6f else 0f)
                    if (tH > 0f) {
                        drawRoundRect(
                            color = primaryColor,
                            topLeft = Offset(tLeft, 4f + (maxBarHeight - tH)),
                            size = Size(barWidth, tH),
                            cornerRadius = CornerRadius(6f, 6f)
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                buckets.forEach { bucket ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .then(
                                if (clickableKeysAsDates) {
                                    Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onSelectDate(bucket.key) }
                                        .padding(vertical = 4.dp)
                                } else {
                                    Modifier.padding(vertical = 2.dp)
                                }
                            )
                    ) {
                        Text(
                            text = bucket.shortLabel,
                            fontSize = if (buckets.size > 8) 9.5.sp else 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "${(bucket.combinedRatio * 100).roundToInt()}%",
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = if (buckets.size > 8) 9.sp else 10.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TaskConsistencyRow(item: TaskConsistencyStat) {
    val taskColor = parseHexColor(item.task.colorHex, categoryColor(item.task.category))
    val pct = (item.rate * 100).roundToInt()

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(taskColor)
                )
                Text(
                    text = item.task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${item.completedDays}/${item.scheduledDays} · $pct%",
                fontFamily = JetBrainsMonoFontFamily,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        LinearProgressIndicator(
            progress = { item.rate.coerceIn(0f, 1f) },
            color = taskColor,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}
