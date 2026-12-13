package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.domain.TaskScheduler
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.model.PrayerOffsetDirection
import com.example.model.PrayerPeriodPreset
import com.example.model.RecurrenceType
import com.example.model.ScheduledTask
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.model.WeekStartDay
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.TaskColorSwatchesHexes
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskEditorSheet(
    strings: AppStrings,
    existingTask: ScheduledTask?,
    selectedDateIso: String = DateUtils.todayIso(),
    prefilledStartMinutes: Int? = null,
    prefilledTimeType: TaskTimeType? = null,
    defaultDayJsIndex: Int,
    weekStart: WeekStartDay,
    use12HourFormat: Boolean,
    prayerTimes: DayPrayerTimes,
    isReadOnly: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        notes: String,
        days: Set<Int>,
        recurrenceType: RecurrenceType,
        intervalDays: Int,
        startDateIso: String?,
        endDateIso: String?,
        timeType: TaskTimeType,
        startMinutes: Int,
        durationMinutes: Int,
        linkedPrayer: PrayerKey,
        offsetDirection: PrayerOffsetDirection,
        offsetMinutes: Int,
        category: TaskCategory,
        colorHex: String
    ) -> Boolean,
    onDuplicate: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingTask) { mutableStateOf(existingTask?.title.orEmpty()) }
    var notes by remember(existingTask) { mutableStateOf(existingTask?.notes.orEmpty()) }
    var recurrenceType by remember(existingTask) {
        mutableStateOf(existingTask?.recurrenceType ?: RecurrenceType.WEEKDAYS)
    }
    var intervalDays by remember(existingTask) {
        mutableIntStateOf((existingTask?.intervalDays ?: 2).coerceIn(2, 30))
    }
    var startDateIso by remember(existingTask, selectedDateIso) {
        mutableStateOf(existingTask?.startDateIso ?: selectedDateIso)
    }
    var hasEndDate by remember(existingTask) {
        mutableStateOf(
            existingTask?.endDateIso != null || existingTask?.recurrenceType == RecurrenceType.DATE_RANGE
        )
    }
    var endDateIso by remember(existingTask, selectedDateIso) {
        mutableStateOf(existingTask?.endDateIso ?: DateUtils.addDays(selectedDateIso, 14))
    }
    var selectedDays by remember(existingTask, defaultDayJsIndex) {
        mutableStateOf(
            when {
                existingTask == null -> setOf(defaultDayJsIndex)
                existingTask.days.isNotEmpty() -> existingTask.days
                existingTask.recurrenceType == RecurrenceType.DATE_RANGE -> emptySet()
                existingTask.timeType == TaskTimeType.UNTIMED -> (0..6).toSet()
                else -> setOf(defaultDayJsIndex)
            }
        )
    }
    var category by remember(existingTask) { mutableStateOf(existingTask?.category ?: TaskCategory.WORK) }
    var colorHex by remember(existingTask) {
        mutableStateOf(existingTask?.colorHex ?: TaskCategory.WORK.defaultColorHex)
    }
    var timeType by remember(existingTask, prefilledTimeType) {
        mutableStateOf(existingTask?.timeType ?: prefilledTimeType ?: TaskTimeType.FIXED)
    }
    var startMinutes by remember(existingTask, prefilledStartMinutes) {
        mutableIntStateOf(existingTask?.startMinutes ?: prefilledStartMinutes ?: 480)
    }
    var durationMinutes by remember(existingTask) { mutableIntStateOf(existingTask?.durationMinutes ?: 60) }
    var linkedPrayer by remember(existingTask) { mutableStateOf(existingTask?.linkedPrayer ?: PrayerKey.FAJR) }
    var offsetDirection by remember(existingTask) {
        mutableStateOf(existingTask?.offsetDirection ?: PrayerOffsetDirection.AFTER)
    }
    var offsetMinutes by remember(existingTask) { mutableIntStateOf(existingTask?.offsetMinutes ?: 15) }
    var showMoreDetails by remember(existingTask) { mutableStateOf(false) }

    val previewTask = ScheduledTask(
        id = existingTask?.id ?: "preview",
        title = title,
        notes = notes,
        days = selectedDays,
        recurrenceType = recurrenceType,
        intervalDays = intervalDays,
        startDateIso = startDateIso,
        endDateIso = if (recurrenceType == RecurrenceType.DATE_RANGE || hasEndDate) endDateIso else null,
        specificDateIso = existingTask?.specificDateIso,
        timeType = timeType,
        startMinutes = startMinutes,
        durationMinutes = durationMinutes,
        linkedPrayer = linkedPrayer,
        offsetDirection = offsetDirection,
        offsetMinutes = offsetMinutes,
        category = category,
        colorHex = colorHex
    )
    val resolvedPreview = TaskScheduler.resolveTask(previewTask, prayerTimes)
    val orderedWeekDays = DateUtils.orderedJsDays(weekStart)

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingTask == null) strings.addTask else strings.editTask,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (existingTask != null && !isReadOnly) {
                    Row {
                        IconButton(
                            onClick = {
                                onDuplicate(existingTask.id)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("sheet_duplicate_button")
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateTask)
                        }
                        IconButton(
                            onClick = {
                                onDelete(existingTask.id)
                                onDismiss()
                            },
                            modifier = Modifier.testTag("sheet_delete_button")
                        ) {
                            Icon(
                                Icons.Rounded.DeleteOutline,
                                contentDescription = strings.deleteTask,
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            // 1. Core: Title
            OutlinedTextField(
                value = title,
                onValueChange = { if (!isReadOnly) title = it },
                label = { Text(strings.taskTitleLabel) },
                placeholder = { Text(strings.taskTitlePlaceholder) },
                singleLine = true,
                enabled = !isReadOnly,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("task_title_input")
            )

            // 2. Core: Type (Timed Commitment / Prayer Commitment / Daily Task)
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                val modes = listOf(
                    TaskTimeType.FIXED to strings.modeFixed,
                    TaskTimeType.PRAYER_LINKED to strings.modePrayerLinked,
                    TaskTimeType.UNTIMED to strings.modeUntimed
                )
                modes.forEachIndexed { idx, (mode, label) ->
                    SegmentedButton(
                        selected = timeType == mode,
                        onClick = {
                            if (!isReadOnly) {
                                timeType = mode
                                if (selectedDays.isEmpty()) {
                                    selectedDays = setOf(defaultDayJsIndex)
                                }
                            }
                        },
                        shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }

            // 3. Recurrence pattern selection (Weekdays / Every N Days / Date Range)
            if (recurrenceType == RecurrenceType.ONE_TIME) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${strings.oneTimeBadge} · ${existingTask?.specificDateIso ?: selectedDateIso}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            } else {
                Text(
                    text = strings.recurrenceLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val recModes = listOf(
                        RecurrenceType.WEEKDAYS to strings.recurrenceWeekdays,
                        RecurrenceType.EVERY_N_DAYS to strings.recurrenceEveryNDays,
                        RecurrenceType.DATE_RANGE to strings.recurrenceDateRange
                    )
                    recModes.forEachIndexed { idx, (rMode, label) ->
                        SegmentedButton(
                            selected = recurrenceType == rMode,
                            onClick = {
                                if (!isReadOnly) {
                                    recurrenceType = rMode
                                    if (rMode == RecurrenceType.DATE_RANGE) {
                                        hasEndDate = true
                                        if (endDateIso < startDateIso) {
                                            endDateIso = DateUtils.addDays(startDateIso, 14)
                                        }
                                    } else if (rMode == RecurrenceType.WEEKDAYS && selectedDays.isEmpty()) {
                                        selectedDays = setOf(defaultDayJsIndex)
                                    }
                                }
                            },
                            shape = SegmentedButtonDefaults.itemShape(idx, recModes.size),
                            label = { Text(label, maxLines = 1) },
                            modifier = Modifier.testTag("recurrence_mode_${rMode.name.lowercase()}")
                        )
                    }
                }

                when (recurrenceType) {
                    RecurrenceType.WEEKDAYS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.repeatDaysLabel,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (!isReadOnly) {
                                    TextButton(
                                        onClick = {
                                            selectedDays = if (selectedDays.size == 7) {
                                                setOf(defaultDayJsIndex)
                                            } else {
                                                (0..6).toSet()
                                            }
                                        }
                                    ) {
                                        Text(strings.selectAllDays)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                orderedWeekDays.forEach { dayJs ->
                                    val checked = dayJs in selectedDays
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            if (!isReadOnly) {
                                                selectedDays = if (checked && selectedDays.size > 1) {
                                                    selectedDays - dayJs
                                                } else {
                                                    selectedDays + dayJs
                                                }
                                            }
                                        },
                                        label = { Text(strings.shortWeekdayName(dayJs)) },
                                        modifier = Modifier.testTag("weekday_chip_$dayJs")
                                    )
                                }
                            }
                        }
                    }

                    RecurrenceType.EVERY_N_DAYS -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "${strings.everyNDaysLabel} $intervalDays ${strings.everyNDaysUnit}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            TimeStepperBox(
                                label = strings.everyNDaysUnit,
                                valueText = intervalDays.toString(),
                                enabled = !isReadOnly,
                                onDecrement = { if (intervalDays > 2) intervalDays-- },
                                onIncrement = { if (intervalDays < 30) intervalDays++ },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(2, 3, 4, 5, 7, 10, 14).forEach { n ->
                                    FilterChip(
                                        selected = intervalDays == n,
                                        onClick = { if (!isReadOnly) intervalDays = n },
                                        label = { Text("$n ${strings.everyNDaysUnit}") }
                                    )
                                }
                            }
                            DateStepperRow(
                                label = strings.startDateLabel,
                                dateIso = startDateIso,
                                locale = strings.locale(),
                                enabled = !isReadOnly,
                                onShiftDays = { delta ->
                                    val next = DateUtils.addDays(startDateIso, delta)
                                    startDateIso = next
                                    if (endDateIso < next) endDateIso = DateUtils.addDays(next, 14)
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.hasEndDateLabel,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                androidx.compose.material3.Switch(
                                    checked = hasEndDate,
                                    onCheckedChange = {
                                        if (!isReadOnly) {
                                            hasEndDate = it
                                            if (it && endDateIso < startDateIso) {
                                                endDateIso = DateUtils.addDays(startDateIso, 14)
                                            }
                                        }
                                    }
                                )
                            }
                            if (hasEndDate) {
                                DateStepperRow(
                                    label = strings.endDateLabel,
                                    dateIso = endDateIso,
                                    locale = strings.locale(),
                                    enabled = !isReadOnly,
                                    onShiftDays = { delta ->
                                        val candidate = DateUtils.addDays(endDateIso, delta)
                                        if (candidate >= startDateIso) {
                                            endDateIso = candidate
                                        }
                                    }
                                )
                            }
                        }
                    }

                    RecurrenceType.DATE_RANGE -> {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            DateStepperRow(
                                label = strings.startDateLabel,
                                dateIso = startDateIso,
                                locale = strings.locale(),
                                enabled = !isReadOnly,
                                onShiftDays = { delta ->
                                    val next = DateUtils.addDays(startDateIso, delta)
                                    startDateIso = next
                                    if (endDateIso < next) endDateIso = next
                                }
                            )
                            DateStepperRow(
                                label = strings.endDateLabel,
                                dateIso = endDateIso,
                                locale = strings.locale(),
                                enabled = !isReadOnly,
                                onShiftDays = { delta ->
                                    val candidate = DateUtils.addDays(endDateIso, delta)
                                    if (candidate >= startDateIso) {
                                        endDateIso = candidate
                                    }
                                }
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.dateRangeWeekdaysFilter,
                                    style = MaterialTheme.typography.labelLarge
                                )
                                if (!isReadOnly) {
                                    TextButton(
                                        onClick = { selectedDays = emptySet() }
                                    ) {
                                        Text(strings.allDaysInRange)
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                orderedWeekDays.forEach { dayJs ->
                                    val checked = selectedDays.isEmpty() || dayJs in selectedDays
                                    FilterChip(
                                        selected = checked,
                                        onClick = {
                                            if (!isReadOnly) {
                                                val base = if (selectedDays.isEmpty()) (0..6).toSet() else selectedDays
                                                selectedDays = if (dayJs in base) base - dayJs else base + dayJs
                                            }
                                        },
                                        label = { Text(strings.shortWeekdayName(dayJs)) }
                                    )
                                }
                            }
                        }
                    }

                    RecurrenceType.ONE_TIME -> Unit
                }
            }

            if (timeType == TaskTimeType.UNTIMED) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = strings.dailyTaskHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            if (timeType == TaskTimeType.FIXED) {
                val hour = startMinutes / 60
                val minute = startMinutes % 60
                Text(
                    text = "${strings.startTimeLabel}: ${DateUtils.formatDisplayTime(startMinutes, use12HourFormat, strings.isArabic, false)}",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TimeStepperBox(
                        label = strings.hoursShort,
                        valueText = String.format("%02d", hour),
                        enabled = !isReadOnly,
                        onDecrement = {
                            val newHour = if (hour == 0) 23 else hour - 1
                            startMinutes = newHour * 60 + minute
                        },
                        onIncrement = {
                            val newHour = (hour + 1) % 24
                            startMinutes = newHour * 60 + minute
                        },
                        modifier = Modifier.weight(1f)
                    )
                    TimeStepperBox(
                        label = strings.minutesShort,
                        valueText = String.format("%02d", minute),
                        enabled = !isReadOnly,
                        onDecrement = {
                            val newMin = if (minute < 5) 55 else minute - 5
                            startMinutes = hour * 60 + newMin
                        },
                        onIncrement = {
                            val newMin = (minute + 5) % 60
                            startMinutes = hour * 60 + newMin
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (timeType == TaskTimeType.PRAYER_LINKED) {
                Text(
                    text = strings.linkedPrayerLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerKey.entries.forEach { p ->
                        FilterChip(
                            selected = linkedPrayer == p,
                            onClick = { if (!isReadOnly) linkedPrayer = p },
                            label = {
                                val tStr = DateUtils.formatDisplayTime(
                                    prayerTimes.timeFor(p),
                                    use12HourFormat,
                                    strings.isArabic,
                                    allow2400 = false
                                )
                                Text("${strings.prayerName(p)} ($tStr)")
                            }
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = offsetDirection == PrayerOffsetDirection.BEFORE,
                        onClick = { if (!isReadOnly) offsetDirection = PrayerOffsetDirection.BEFORE },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        label = { Text(strings.beforePrayer) }
                    )
                    SegmentedButton(
                        selected = offsetDirection == PrayerOffsetDirection.AFTER,
                        onClick = { if (!isReadOnly) offsetDirection = PrayerOffsetDirection.AFTER },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        label = { Text(strings.afterPrayer) }
                    )
                }

                Text(
                    text = "${strings.offsetMinutesLabel}: $offsetMinutes ${strings.minutesShort}",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(0, 10, 15, 20, 30, 45, 60, 90).forEach { preset ->
                        FilterChip(
                            selected = offsetMinutes == preset,
                            onClick = { if (!isReadOnly) offsetMinutes = preset },
                            label = { Text("$preset${strings.minutesShort}") }
                        )
                    }
                }

                if (resolvedPreview.resolvedStartMinutes != null && resolvedPreview.resolvedEndMinutes != null) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = strings.resolvedTimePreview,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = "${DateUtils.formatDisplayTime(resolvedPreview.resolvedStartMinutes, use12HourFormat, strings.isArabic, false)} – ${DateUtils.formatDisplayTime(resolvedPreview.resolvedEndMinutes, use12HourFormat, strings.isArabic, true)}",
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.testTag("prayer_preview_time")
                                )
                            }
                            if (resolvedPreview.isMidnightClamped) {
                                Text(
                                    text = strings.midnightClampedNote,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            if (timeType != TaskTimeType.UNTIMED) {
                Text(
                    text = "${strings.durationLabel}: ${DateUtils.formatDuration(durationMinutes, strings.isArabic)}",
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 30, 45, 60, 90, 120, 180).forEach { preset ->
                        FilterChip(
                            selected = durationMinutes == preset,
                            onClick = { if (!isReadOnly) durationMinutes = preset },
                            label = { Text(DateUtils.formatDuration(preset, strings.isArabic)) }
                        )
                    }
                }
            }

            // 4. Core: Color Swatches
            Text(
                text = strings.taskColorLabel,
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TaskColorSwatchesHexes.forEach { hex ->
                    val selected = colorHex.equals(hex, ignoreCase = true)
                    val swatch = parseHexColor(hex)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(enabled = !isReadOnly) { colorHex = hex }
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else {
                                        Modifier
                                    }
                                )
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Expandable "More details" (Notes, Category, Prayer Period Presets)
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showMoreDetails = !showMoreDetails }
                    .testTag("more_details_toggle")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showMoreDetails) strings.lessDetails else strings.moreDetails,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Icon(
                        imageVector = if (showMoreDetails) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            AnimatedVisibility(visible = showMoreDetails) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (timeType == TaskTimeType.FIXED) {
                        Text(
                            text = strings.prayerPeriodLabel,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            PrayerPeriodPreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = false,
                                    onClick = {
                                        if (!isReadOnly) {
                                            val (pStart, pEnd) = when (preset) {
                                                PrayerPeriodPreset.FAJR_DHUHR -> prayerTimes.fajr to prayerTimes.dhuhr
                                                PrayerPeriodPreset.DHUHR_ASR -> prayerTimes.dhuhr to prayerTimes.asr
                                                PrayerPeriodPreset.ASR_MAGHRIB -> prayerTimes.asr to prayerTimes.maghrib
                                                PrayerPeriodPreset.MAGHRIB_ISHA -> prayerTimes.maghrib to prayerTimes.isha
                                                PrayerPeriodPreset.ISHA_MIDNIGHT -> prayerTimes.isha to 1440
                                            }
                                            startMinutes = pStart.coerceIn(0, 1425)
                                            durationMinutes = (pEnd - startMinutes).coerceIn(15, 720)
                                        }
                                    },
                                    label = { Text(strings.prayerPeriodName(preset)) }
                                )
                            }
                        }
                    }

                    Text(
                        text = strings.categoryLabel,
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskCategory.entries.forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = {
                                    if (!isReadOnly) {
                                        category = cat
                                        colorHex = cat.defaultColorHex
                                    }
                                },
                                label = { Text(strings.categoryName(cat)) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = categoryIcon(cat),
                                        contentDescription = null,
                                        tint = categoryColor(cat),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }

                    OutlinedTextField(
                        value = notes,
                        onValueChange = { if (!isReadOnly) notes = it },
                        label = { Text(strings.taskNotesLabel) },
                        placeholder = { Text(strings.taskNotesPlaceholder) },
                        minLines = 2,
                        maxLines = 4,
                        enabled = !isReadOnly,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("task_notes_input")
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(strings.cancel)
                }
                if (!isReadOnly) {
                    Button(
                        onClick = {
                            val ok = onSave(
                                existingTask?.id,
                                title,
                                notes,
                                selectedDays,
                                recurrenceType,
                                intervalDays,
                                if (recurrenceType == RecurrenceType.EVERY_N_DAYS || recurrenceType == RecurrenceType.DATE_RANGE) startDateIso else null,
                                if (recurrenceType == RecurrenceType.DATE_RANGE || (recurrenceType == RecurrenceType.EVERY_N_DAYS && hasEndDate)) endDateIso else null,
                                timeType,
                                startMinutes,
                                durationMinutes,
                                linkedPrayer,
                                offsetDirection,
                                offsetMinutes,
                                category,
                                colorHex
                            )
                            if (ok) onDismiss()
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("save_task_button")
                    ) {
                        Text(strings.save)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimeStepperBox(
    label: String,
    valueText: String,
    enabled: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDecrement, enabled = enabled) {
                Icon(Icons.Rounded.Remove, contentDescription = null)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = valueText,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(onClick = onIncrement, enabled = enabled) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
    }
}

@Composable
private fun DateStepperRow(
    label: String,
    dateIso: String,
    locale: java.util.Locale,
    enabled: Boolean,
    onShiftDays: (Int) -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = { onShiftDays(-1) }, enabled = enabled) {
                Icon(Icons.Rounded.Remove, contentDescription = null)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${DateUtils.formatCompactDate(dateIso, locale)} ($dateIso)",
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            IconButton(onClick = { onShiftDays(1) }, enabled = enabled) {
                Icon(Icons.Rounded.Add, contentDescription = null)
            }
        }
    }
}
