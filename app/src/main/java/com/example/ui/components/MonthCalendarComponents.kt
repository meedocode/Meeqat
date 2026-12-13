package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DailyCompletionStat
import com.example.domain.DateUtils
import com.example.domain.PrayerCalculator
import com.example.domain.StatisticsCalculator
import com.example.domain.TaskScheduler
import com.example.i18n.AppStrings
import com.example.model.AppSettings
import com.example.model.PrayerKey
import com.example.model.RecurrenceType
import com.example.model.ResolvedTask
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType
import com.example.model.WeekSnapshot
import com.example.model.WeekStartDay
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

@Composable
fun MonthCalendarGrid(
    strings: AppStrings,
    year: Int,
    month: Int,
    weekStart: WeekStartDay,
    todayIso: String,
    selectedDateIso: String?,
    daySummaries: Map<String, DailyCompletionStat>,
    onSelectDate: (String) -> Unit,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectYearMonth: (Int, Int) -> Unit,
    onJumpToday: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var showMonthYearPicker by remember { mutableStateOf(false) }
    var pickerYear by remember(year) { mutableIntStateOf(year) }
    val orderedWeekdays = remember(weekStart) { DateUtils.orderedJsDays(weekStart) }
    val gridCells = remember(year, month, weekStart) {
        DateUtils.monthGridCells(year, month, weekStart)
    }
    val locale = strings.locale()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onPrevMonth,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("calendar_prev_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                        contentDescription = strings.prevWeekDesc
                    )
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            pickerYear = year
                            showMonthYearPicker = !showMonthYearPicker
                        }
                        .testTag("calendar_month_year_toggle")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = DateUtils.formatMonthYear(year, month, locale),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = if (showMonthYearPicker) {
                                Icons.Rounded.KeyboardArrowUp
                            } else {
                                Icons.Rounded.KeyboardArrowDown
                            },
                            contentDescription = strings.calendarPickMonthYear,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onNextMonth,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("calendar_next_month")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = strings.nextWeekDesc
                    )
                }
            }

            if (onJumpToday != null) {
                TextButton(
                    onClick = {
                        showMonthYearPicker = false
                        onJumpToday()
                    },
                    modifier = Modifier.testTag("calendar_jump_today")
                ) {
                    Text(strings.todayButton)
                }
            }
        }

        // Fast 2-tap Month & Year Picker
        AnimatedVisibility(visible = showMonthYearPicker) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(onClick = { pickerYear = (pickerYear - 1).coerceAtLeast(2000) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
                        }
                        Text(
                            text = pickerYear.toString(),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = { pickerYear = (pickerYear + 1).coerceAtMost(2100) }) {
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                        }
                    }

                    (1..12).chunked(4).forEach { rowMonths ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            rowMonths.forEach { m ->
                                val isCurrent = pickerYear == year && m == month
                                Surface(
                                    color = if (isCurrent) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            onSelectYearMonth(pickerYear, m)
                                            showMonthYearPicker = false
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 8.dp)) {
                                        Text(
                                            text = DateUtils.formatShortMonth(m, locale),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isCurrent) {
                                                MaterialTheme.colorScheme.onPrimary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Weekday headers aligned with WeekStartDay
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            orderedWeekdays.forEach { jsDay ->
                Text(
                    text = strings.shortWeekdayName(jsDay),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-column calendar cells
        gridCells.chunked(7).forEach { weekRow ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekRow.forEach { dateIso ->
                    if (dateIso == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    } else {
                        val isToday = dateIso == todayIso
                        val isSelected = dateIso == selectedDateIso
                        val isFuture = dateIso > todayIso
                        val stat = daySummaries[dateIso]
                        val ratio = stat?.combinedRatio ?: 0f
                        val hasActivity = stat?.hasAnyActivity == true

                        val cellBg = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            isFuture -> MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.65f)
                            ratio >= 0.85f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)
                            ratio >= 0.50f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                            ratio > 0f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
                            else -> MaterialTheme.colorScheme.surfaceContainerLow
                        }

                        val textColor = when {
                            isSelected -> MaterialTheme.colorScheme.onPrimary
                            isFuture -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.onSurface
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(cellBg)
                                .then(
                                    if (isToday && !isSelected) {
                                        Modifier.border(
                                            1.5.dp,
                                            MaterialTheme.colorScheme.primary,
                                            RoundedCornerShape(12.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { onSelectDate(dateIso) }
                                .testTag("calendar_day_$dateIso")
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = DateUtils.formatDayNumber(dateIso),
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor
                                )
                                if (hasActivity) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.primary
                                                }
                                            )
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonthCalendarSheet(
    strings: AppStrings,
    settings: AppSettings,
    todayIso: String,
    selectedDateIso: String,
    allTasks: List<ScheduledTask>,
    completionRecords: Map<String, Set<String>>,
    weekSnapshots: Map<String, WeekSnapshot>,
    onSelectDate: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val initialYm = remember(selectedDateIso) { DateUtils.yearMonthOf(selectedDateIso) }
    var displayYear by remember(selectedDateIso) { mutableIntStateOf(initialYm.first) }
    var displayMonth by remember(selectedDateIso) { mutableIntStateOf(initialYm.second) }

    val locale = strings.locale()
    val monthSummaries = remember(displayYear, displayMonth, allTasks, completionRecords, weekSnapshots, todayIso, locale) {
        DateUtils.monthDays(displayYear, displayMonth)
            .filter { it <= todayIso }
            .associateWith { d ->
                StatisticsCalculator.computeDaySummary(d, allTasks, completionRecords, locale, weekSnapshots)
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = strings.statsCalendarTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            MonthCalendarGrid(
                strings = strings,
                year = displayYear,
                month = displayMonth,
                weekStart = settings.weekStart,
                todayIso = todayIso,
                selectedDateIso = selectedDateIso,
                daySummaries = monthSummaries,
                onSelectDate = { dateIso ->
                    onSelectDate(dateIso)
                    onDismiss()
                },
                onPrevMonth = {
                    val (ny, nm) = DateUtils.shiftMonth(displayYear, displayMonth, -1)
                    displayYear = ny
                    displayMonth = nm
                },
                onNextMonth = {
                    val (ny, nm) = DateUtils.shiftMonth(displayYear, displayMonth, 1)
                    displayYear = ny
                    displayMonth = nm
                },
                onSelectYearMonth = { y, m ->
                    displayYear = y
                    displayMonth = m
                },
                onJumpToday = {
                    onSelectDate(todayIso)
                    onDismiss()
                }
            )

            Text(
                text = strings.calendarTapDayHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DayDetailSheet(
    dateIso: String,
    todayIso: String,
    strings: AppStrings,
    settings: AppSettings,
    allTasks: List<ScheduledTask>,
    completionRecords: Map<String, Set<String>>,
    weekSnapshots: Map<String, WeekSnapshot>,
    onToggleTask: (taskId: String) -> Unit,
    onTogglePrayer: (PrayerKey) -> Unit,
    onOpenInSchedule: (String) -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val locale = strings.locale()

    val matchingSnapshot = remember(dateIso, weekSnapshots) {
        weekSnapshots.values.firstOrNull { snap ->
            dateIso >= snap.weekStartIso && dateIso <= DateUtils.addDays(snap.weekStartIso, 6)
        }
    }
    val prayerTimes = remember(dateIso, matchingSnapshot, settings.prayerSettings) {
        matchingSnapshot?.prayerTimesByDate?.get(dateIso)
            ?: PrayerCalculator.resolvePrayerTimes(
                dateIso,
                matchingSnapshot?.settings ?: settings.prayerSettings
            )
    }
    val effectiveTasks = remember(dateIso, matchingSnapshot, allTasks) {
        if (matchingSnapshot != null && matchingSnapshot.tasks.isNotEmpty()) {
            val snapIds = matchingSnapshot.tasks.mapTo(mutableSetOf()) { it.id }
            val extraTasks = allTasks.filter {
                it.id !in snapIds && (
                    (it.timeType == TaskTimeType.UNTIMED && it.days.isEmpty() && it.recurrenceType == RecurrenceType.WEEKDAYS) ||
                        (it.recurrenceType == RecurrenceType.ONE_TIME && it.specificDateIso == dateIso)
                    )
            }
            matchingSnapshot.tasks + extraTasks
        } else {
            allTasks
        }
    }
    val recordSet = completionRecords[dateIso]
        ?: matchingSnapshot?.completionRecords?.get(dateIso)?.toSet()
        ?: emptySet()

    val breakdown = remember(dateIso, effectiveTasks, prayerTimes, recordSet) {
        TaskScheduler.resolveAndSortDay(
            allTasks = effectiveTasks,
            dateIso = dateIso,
            prayerTimes = prayerTimes,
            completedRecordIds = recordSet
        )
    }
    val completedPrayers = remember(recordSet) {
        StatisticsCalculator.extractCompletedPrayers(recordSet)
    }

    val totalItems = breakdown.timedTasks.size + breakdown.untimedTasks.size + PrayerKey.obligatory.size
    val completedItems = breakdown.timedTasks.count { it.isCompleted } +
        breakdown.untimedTasks.count { it.isCompleted } +
        completedPrayers.size
    val scoreRatio = if (totalItems == 0) 0f else completedItems.toFloat() / totalItems.toFloat()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Gregorian + Hijri + Combined Score
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = DateUtils.formatFullDate(dateIso, locale),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = DateUtils.formatHijriDate(dateIso, strings.isArabic),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (dateIso < todayIso) {
                        Text(
                            text = strings.pastDayBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = "${(scoreRatio * 100).roundToInt()}%",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { scoreRatio.coerceIn(0f, 1f) },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            // Obligatory Mosque Prayers quick toggles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.prayersSectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${completedPrayers.size}/5 ${strings.mosquePrayersCountLabel}",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PrayerKey.obligatory.forEach { key ->
                    val done = key in completedPrayers
                    val accent = prayerColor(key)
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (done) accent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceContainer)
                            .border(
                                1.dp,
                                if (done) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.28f),
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onTogglePrayer(key) }
                            .padding(vertical = 8.dp, horizontal = 3.dp)
                            .testTag("day_detail_prayer_${key.name.lowercase()}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(if (done) accent else Color.Transparent)
                                .border(1.2.dp, accent, CircleShape)
                        ) {
                            if (done) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(10.dp)
                                )
                            }
                        }
                        Text(
                            text = strings.prayerName(key),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Commitments for that weekday
            if (breakdown.timedTasks.isNotEmpty()) {
                Text(
                    text = strings.scheduledSectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    breakdown.timedTasks.forEach { resolved ->
                        DayDetailTaskRow(
                            resolved = resolved,
                            strings = strings,
                            use12HourFormat = settings.use12HourFormat,
                            onToggle = { onToggleTask(resolved.task.id) }
                        )
                    }
                }
            }

            // Daily Tasks
            if (breakdown.untimedTasks.isNotEmpty()) {
                Text(
                    text = strings.untimedSectionTitle,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    breakdown.untimedTasks.forEach { resolved ->
                        DayDetailTaskRow(
                            resolved = resolved,
                            strings = strings,
                            use12HourFormat = settings.use12HourFormat,
                            onToggle = { onToggleTask(resolved.task.id) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.close)
                }
                Button(
                    onClick = {
                        onOpenInSchedule(dateIso)
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.4f)
                        .testTag("day_detail_open_schedule")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarToday,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.dayDetailOpenInSchedule, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DayDetailTaskRow(
    resolved: ResolvedTask,
    strings: AppStrings,
    use12HourFormat: Boolean,
    onToggle: () -> Unit
) {
    val task = resolved.task
    val accent = parseHexColor(task.colorHex, categoryColor(task.category))
    val baseTimeSubtitle = if (resolved.resolvedStartMinutes != null && resolved.resolvedEndMinutes != null) {
        val start = DateUtils.formatDisplayTime(resolved.resolvedStartMinutes, use12HourFormat, strings.isArabic, false)
        val end = DateUtils.formatDisplayTime(resolved.resolvedEndMinutes, use12HourFormat, strings.isArabic, true)
        "$start – $end"
    } else {
        strings.untimedLabel
    }
    val timeSubtitle = if (task.recurrenceType == RecurrenceType.ONE_TIME) {
        "$baseTimeSubtitle · ${strings.oneTimeBadge}"
    } else {
        baseTimeSubtitle
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle)
            .testTag("day_detail_task_${task.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(26.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Checkbox(
                checked = resolved.isCompleted,
                onCheckedChange = { onToggle() }
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    textDecoration = if (resolved.isCompleted) TextDecoration.LineThrough else null,
                    color = if (resolved.isCompleted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = timeSubtitle,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
