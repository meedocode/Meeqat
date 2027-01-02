package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.model.OneTimeTaskPreset
import com.example.model.PrayerKey
import com.example.model.PrayerOffsetDirection
import com.example.model.RecurrenceType
import com.example.model.RecurringEditScope
import com.example.model.ScheduleViewMode
import com.example.model.ScheduledTask
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.model.TimelineOrientation
import com.example.ui.MeeqatUiState
import com.example.ui.components.AddTaskChoiceSheet
import com.example.ui.components.ManageTemplatesSheet
import com.example.ui.components.MinimalScheduleHeader
import com.example.ui.components.MonthCalendarSheet
import com.example.ui.components.OneTimeTasksSheet
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.VerticalScheduleView
import com.example.ui.components.WeekStrip
import com.example.ui.components.categoryColor
import com.example.ui.components.timeline.DualTrackTimelineView
import com.example.ui.components.timeline.TimelineDragCommit
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    state: MeeqatUiState,
    canUndo: Boolean,
    onSelectDate: (String) -> Unit,
    onPrevWeek: () -> Unit,
    onNextWeek: () -> Unit,
    onJumpToday: () -> Unit,
    onTogglePrayer: (PrayerKey) -> Unit,
    onToggleTaskComplete: (String) -> Unit,
    onSaveTask: (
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
    onCommitFixedDrag: (taskId: String, dateIso: String, scope: RecurringEditScope, startMinutes: Int, durationMinutes: Int) -> Unit,
    onCommitPrayerDrag: (taskId: String, dateIso: String, scope: RecurringEditScope, direction: PrayerOffsetDirection, offsetMinutes: Int, durationMinutes: Int) -> Unit,
    onUndoLastChange: () -> Unit,
    onSetScheduleViewMode: (ScheduleViewMode) -> Unit,
    onSetTimelineOrientation: (TimelineOrientation) -> Unit,
    onSetTimelineFitMode: (Boolean) -> Unit,
    onSetTimelineZoomPercent: (Int) -> Unit,
    onSetTimelineSnapMinutes: (Int) -> Unit,
    onSetTimelineRange: (Int, Int) -> Unit,
    onDuplicateTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit,
    onMoveUntimed: (taskId: String, direction: Int) -> Unit,
    onToggleOneTimePreset: (OneTimeTaskPreset, String) -> Unit,
    onAddOneTimePreset: (
        title: String,
        category: TaskCategory,
        colorHex: String,
        hasFixedTime: Boolean,
        startMinutes: Int,
        durationMinutes: Int,
        attachToDateIso: String?
    ) -> Boolean,
    onDeleteOneTimePreset: (String) -> Unit,
    onOpenLocationSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var editingTask by remember { mutableStateOf<ScheduledTask?>(null) }
    var prefilledTimeType by remember { mutableStateOf<TaskTimeType?>(null) }
    var isAddChooserOpen by remember { mutableStateOf(false) }
    var isOneTimeSheetOpen by remember { mutableStateOf(false) }
    var isEditorOpen by remember { mutableStateOf(false) }
    var isTemplatesOpen by remember { mutableStateOf(false) }
    var isCalendarOpen by remember { mutableStateOf(false) }
    var quickActionTask by remember { mutableStateOf<ScheduledTask?>(null) }
    var pendingDragCommit by remember { mutableStateOf<TimelineDragCommit?>(null) }
    var isEditMode by rememberSaveable { mutableStateOf(false) }
    var isUntimedExpanded by rememberSaveable { mutableStateOf(false) }

    val prayersDone = state.selectedDateCompletedPrayers.size
    val totalPrayers = PrayerKey.obligatory.size
    val tasksDone = state.timedTasks.count { it.isCompleted } +
        state.untimedTasks.count { it.isCompleted }
    val totalTasks = state.timedTasks.size + state.untimedTasks.size

    val completedUnified = tasksDone + prayersDone
    val totalUnified = totalTasks + totalPrayers
    val rawRatio = if (totalUnified == 0) 0f else completedUnified.toFloat() / totalUnified.toFloat()
    val animatedProgress by animateFloatAsState(
        targetValue = rawRatio.coerceIn(0f, 1f),
        animationSpec = spring(),
        label = "dailyProgress"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MinimalScheduleHeader(
                    strings = state.strings,
                    locationName = state.settings.prayerSettings.locationName,
                    prayerMode = state.settings.prayerSettings.prayerMode,
                    selectedDateIso = state.selectedDateIso,
                    nextPrayerInfo = state.nextPrayerInfo,
                    onLocationClick = onOpenLocationSettings,
                    onOpenCalendar = { isCalendarOpen = true }
                )

                WeekStrip(
                    strings = state.strings,
                    todayIso = state.todayIso,
                    viewWeekStartIso = state.viewWeekStartIso,
                    selectedDateIso = state.selectedDateIso,
                    weekDays = state.weekDays,
                    isPastWeek = state.isPastWeek,
                    onSelectDate = onSelectDate,
                    onPrevWeek = onPrevWeek,
                    onNextWeek = onNextWeek,
                    onJumpToday = onJumpToday,
                    onOpenCalendar = { isCalendarOpen = true }
                )

                // Consolidated Unified Daily Progress (Mosque Prayers + Tasks) & Quick Controls
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                            RoundedCornerShape(18.dp)
                        )
                        .testTag("daily_progress_card")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.strings.dailyProgressTitle,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$completedUnified/$totalUnified  ·  ${(rawRatio * 100).roundToInt()}%",
                                fontFamily = JetBrainsMonoFontFamily,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        LinearProgressIndicator(
                            progress = { animatedProgress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )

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
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Mosque,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "$prayersDone/$totalPrayers ${state.strings.mosquePrayersCountLabel}",
                                            fontFamily = JetBrainsMonoFontFamily,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Text(
                                    text = if (isEditMode) state.strings.modeHintEditing else state.strings.modeHintNormal,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconToggleButton(
                                    checked = isEditMode,
                                    onCheckedChange = { isEditMode = it },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("edit_mode_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (isEditMode) Icons.Rounded.Check else Icons.Rounded.Edit,
                                        contentDescription = if (isEditMode) {
                                            state.strings.doneEditingMode
                                        } else {
                                            state.strings.editScheduleMode
                                        },
                                        modifier = Modifier.size(20.dp)
                                    )
                                }

                                FilledTonalIconButton(
                                    onClick = { isTemplatesOpen = true },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("manage_templates_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Checklist,
                                        contentDescription = state.strings.manageWeeklyTasks,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // View mode switch: Dual-Track Timeline vs Vertical List (persisted)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("schedule_view_mode_row")
                ) {
                    SegmentedButton(
                        selected = state.settings.defaultViewMode == ScheduleViewMode.TIMELINE,
                        onClick = { onSetScheduleViewMode(ScheduleViewMode.TIMELINE) },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.ViewTimeline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = state.strings.viewTimeline,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("view_mode_timeline_button")
                    )
                    SegmentedButton(
                        selected = state.settings.defaultViewMode == ScheduleViewMode.VERTICAL,
                        onClick = { onSetScheduleViewMode(ScheduleViewMode.VERTICAL) },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        icon = {
                            Icon(
                                imageVector = Icons.Rounded.ViewAgenda,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        },
                        label = {
                            Text(
                                text = state.strings.viewVertical,
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.testTag("view_mode_vertical_button")
                    )
                }

                if (state.settings.defaultViewMode == ScheduleViewMode.TIMELINE) {
                    DualTrackTimelineView(
                        strings = state.strings,
                        prayerTimes = state.displayedPrayerTimes,
                        timedTasks = state.timedTasks,
                        untimedCount = state.untimedTasks.size,
                        completedPrayers = state.selectedDateCompletedPrayers,
                        nextPrayerKey = if (state.selectedDateIso == state.todayIso) {
                            state.nextPrayerInfo.prayer
                        } else {
                            null
                        },
                        currentMinuteOfDay = if (state.selectedDateIso == state.todayIso) {
                            state.currentMinuteOfDay
                        } else {
                            null
                        },
                        use12HourFormat = state.settings.use12HourFormat,
                        orientation = state.settings.timelineOrientation,
                        isEditMode = isEditMode,
                        fitMode = state.settings.timelineFitMode,
                        zoomPercent = state.settings.timelineZoomPercent,
                        snapMinutes = state.settings.timelineSnapMinutes,
                        startHour = state.settings.timelineStartHour,
                        endHour = state.settings.timelineEndHour,
                        canUndo = canUndo,
                        onToggleOrientation = onSetTimelineOrientation,
                        onToggleEditMode = { isEditMode = it },
                        onToggleFitMode = onSetTimelineFitMode,
                        onChangeZoomPercent = onSetTimelineZoomPercent,
                        onToggleSnapMinutes = onSetTimelineSnapMinutes,
                        onChangeTimeRange = onSetTimelineRange,
                        onUndo = onUndoLastChange,
                        onTogglePrayer = onTogglePrayer,
                        onToggleComplete = onToggleTaskComplete,
                        onTapTask = { task -> quickActionTask = task },
                        onCommitDrag = { commit ->
                            if (commit.task.recurrenceType == RecurrenceType.ONE_TIME) {
                                when (commit) {
                                    is TimelineDragCommit.Fixed -> onCommitFixedDrag(
                                        commit.task.id,
                                        state.selectedDateIso,
                                        RecurringEditScope.ALL,
                                        commit.newStartMinutes,
                                        commit.newDurationMinutes
                                    )
                                    is TimelineDragCommit.PrayerLinked -> onCommitPrayerDrag(
                                        commit.task.id,
                                        state.selectedDateIso,
                                        RecurringEditScope.ALL,
                                        commit.newDirection,
                                        commit.newOffsetMinutes,
                                        commit.newDurationMinutes
                                    )
                                }
                            } else {
                                pendingDragCommit = commit
                            }
                        }
                    )

                    // Collapsible Separate Untimed Tasks Section (NEVER placed inside either timeline track)
                    if (state.untimedTasks.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(6.dp))
                        val untimedCountLabel = if (state.strings.isArabic) {
                            "${state.untimedTasks.size} مهام"
                        } else {
                            "${state.untimedTasks.size} tasks"
                        }
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .border(
                                    1.dp,
                                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                                    RoundedCornerShape(16.dp)
                                )
                                .testTag("timeline_separate_untimed_section")
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { isUntimedExpanded = !isUntimedExpanded }
                                        .padding(horizontal = 14.dp, vertical = 12.dp)
                                        .testTag("timeline_untimed_header_toggle"),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = state.strings.untimedSectionTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = untimedCountLabel,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }

                                    Icon(
                                        imageVector = if (isUntimedExpanded) {
                                            Icons.Rounded.ExpandLess
                                        } else {
                                            Icons.Rounded.ExpandMore
                                        },
                                        contentDescription = state.strings.untimedSectionTitle,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                AnimatedVisibility(visible = isUntimedExpanded) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 10.dp, end = 10.dp, bottom = 10.dp)
                                    ) {
                                        state.untimedTasks.forEach { resolved ->
                                            val task = resolved.task
                                            val accent = parseHexColor(task.colorHex, categoryColor(task.category))
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                                shape = RoundedCornerShape(12.dp),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .border(
                                                        1.dp,
                                                        accent.copy(alpha = 0.35f),
                                                        RoundedCornerShape(12.dp)
                                                    )
                                                    .clickable { quickActionTask = task }
                                                    .testTag("timeline_untimed_item_${task.id}")
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                ) {
                                                    Checkbox(
                                                        checked = resolved.isCompleted,
                                                        onCheckedChange = { onToggleTaskComplete(task.id) }
                                                    )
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
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isEditMode) {
                                                        TextButton(
                                                            onClick = {
                                                                editingTask = task
                                                                prefilledTimeType = null
                                                                isEditorOpen = true
                                                            }
                                                        ) {
                                                            Text(state.strings.editTask)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    VerticalScheduleView(
                        strings = state.strings,
                        prayerTimes = state.displayedPrayerTimes,
                        timedTasks = state.timedTasks,
                        untimedTasks = state.untimedTasks,
                        completedPrayers = state.selectedDateCompletedPrayers,
                        nextPrayerKey = if (state.selectedDateIso == state.todayIso) {
                            state.nextPrayerInfo.prayer
                        } else {
                            null
                        },
                        use12HourFormat = state.settings.use12HourFormat,
                        isEditMode = isEditMode,
                        onTogglePrayer = onTogglePrayer,
                        onToggleComplete = onToggleTaskComplete,
                        onEditTask = { task ->
                            editingTask = task
                            prefilledTimeType = null
                            isEditorOpen = true
                        },
                        onTaskLongPress = { task ->
                            quickActionTask = task
                        },
                        onDeleteTask = onDeleteTask,
                        onMoveUntimed = onMoveUntimed,
                        onRequestAdd = {
                            isAddChooserOpen = true
                        }
                    )
                }

                Spacer(modifier = Modifier.height(84.dp))
            }
        }

        FloatingActionButton(
            onClick = {
                isAddChooserOpen = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_task_fab")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = state.strings.addTask)
                Text(state.strings.addTask, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (isCalendarOpen) {
        MonthCalendarSheet(
            strings = state.strings,
            settings = state.settings,
            todayIso = state.todayIso,
            selectedDateIso = state.selectedDateIso,
            allTasks = state.allTasks,
            completionRecords = state.completionRecords,
            weekSnapshots = state.weekSnapshots,
            onSelectDate = onSelectDate,
            onDismiss = { isCalendarOpen = false }
        )
    }

    if (isAddChooserOpen) {
        AddTaskChoiceSheet(
            strings = state.strings,
            selectedDateIso = state.selectedDateIso,
            onSelectRecurring = {
                editingTask = null
                prefilledTimeType = null
                isEditorOpen = true
            },
            onSelectOneTime = {
                isOneTimeSheetOpen = true
            },
            onDismiss = { isAddChooserOpen = false }
        )
    }

    if (isOneTimeSheetOpen) {
        OneTimeTasksSheet(
            strings = state.strings,
            selectedDateIso = state.selectedDateIso,
            presets = state.settings.oneTimePresets,
            allTasks = state.allTasks,
            use12HourFormat = state.settings.use12HourFormat,
            onTogglePresetForDay = onToggleOneTimePreset,
            onAddPreset = onAddOneTimePreset,
            onDeletePreset = onDeleteOneTimePreset,
            onDismiss = { isOneTimeSheetOpen = false }
        )
    }

    if (isEditorOpen) {
        TaskEditorSheet(
            strings = state.strings,
            existingTask = editingTask,
            selectedDateIso = state.selectedDateIso,
            prefilledStartMinutes = null,
            prefilledTimeType = prefilledTimeType,
            defaultDayJsIndex = DateUtils.jsDayIndex(state.selectedDateIso),
            weekStart = state.settings.weekStart,
            use12HourFormat = state.settings.use12HourFormat,
            prayerTimes = state.displayedPrayerTimes,
            isReadOnly = false,
            onDismiss = {
                isEditorOpen = false
                prefilledTimeType = null
            },
            onSave = onSaveTask,
            onDuplicate = onDuplicateTask,
            onDelete = onDeleteTask
        )
    }

    if (isTemplatesOpen) {
        ManageTemplatesSheet(
            strings = state.strings,
            allTasks = state.allTasks.filter { it.recurrenceType != RecurrenceType.ONE_TIME },
            weekStart = state.settings.weekStart,
            use12HourFormat = state.settings.use12HourFormat,
            isReadOnly = false,
            onDismiss = { isTemplatesOpen = false },
            onEditTask = { task ->
                editingTask = task
                prefilledTimeType = null
                isEditorOpen = true
            },
            onDuplicateTask = onDuplicateTask,
            onDeleteTask = onDeleteTask
        )
    }

    quickActionTask?.let { task ->
        val resolvedInfo = (state.timedTasks + state.untimedTasks).firstOrNull { it.task.id == task.id }
        val isCompleted = resolvedInfo?.isCompleted == true
        val timeSummary = when {
            resolvedInfo?.resolvedStartMinutes != null && resolvedInfo.resolvedEndMinutes != null -> {
                val s = DateUtils.formatDisplayTime(resolvedInfo.resolvedStartMinutes, state.settings.use12HourFormat, state.strings.isArabic, false)
                val e = DateUtils.formatDisplayTime(resolvedInfo.resolvedEndMinutes, state.settings.use12HourFormat, state.strings.isArabic, true)
                val dur = DateUtils.formatDuration(task.durationMinutes, state.strings.isArabic)
                if (task.timeType == TaskTimeType.PRAYER_LINKED) {
                    val dir = if (task.offsetDirection == PrayerOffsetDirection.BEFORE) state.strings.beforePrayer else state.strings.afterPrayer
                    "$s – $e ($dur)\n$dir ${state.strings.prayerName(task.linkedPrayer)} · ${task.offsetMinutes}${state.strings.minutesShort}"
                } else {
                    "$s – $e ($dur)"
                }
            }
            else -> state.strings.untimedLabel
        }

        AlertDialog(
            onDismissRequest = { quickActionTask = null },
            title = { Text(task.title, maxLines = 3) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(10.dp)
                        ) {
                            Icon(
                                imageVector = if (task.timeType == TaskTimeType.PRAYER_LINKED) Icons.Rounded.Mosque else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = parseHexColor(task.colorHex, categoryColor(task.category)),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = timeSummary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (task.notes.isNotBlank()) {
                        Text(
                            text = task.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                quickActionTask = null
                                onToggleTaskComplete(task.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("quick_action_toggle_complete")
                    ) {
                        Icon(Icons.Rounded.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text(
                            text = if (isCompleted) {
                                if (state.strings.isArabic) "إلغاء الإنجاز" else "Mark Incomplete"
                            } else {
                                if (state.strings.isArabic) "تحديد كمكتملة" else "Mark Complete"
                            },
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                quickActionTask = null
                                editingTask = task
                                prefilledTimeType = null
                                isEditorOpen = true
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("quick_action_edit")
                    ) {
                        Icon(Icons.Rounded.Edit, contentDescription = null)
                        Text(state.strings.editTask, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                quickActionTask = null
                                onDuplicateTask(task.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("quick_action_duplicate")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null)
                        Text(state.strings.duplicateTask, style = MaterialTheme.typography.bodyLarge)
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                quickActionTask = null
                                onDeleteTask(task.id)
                            }
                            .padding(horizontal = 8.dp, vertical = 10.dp)
                            .testTag("quick_action_delete")
                    ) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error
                        )
                        Text(
                            state.strings.deleteTask,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { quickActionTask = null }) {
                    Text(state.strings.close)
                }
            }
        )
    }

    // Recurring Edit Scope Dialog after dragging/resizing a repeating task
    pendingDragCommit?.let { commit ->
        fun applyScope(scope: RecurringEditScope) {
            pendingDragCommit = null
            when (commit) {
                is TimelineDragCommit.Fixed -> onCommitFixedDrag(
                    commit.task.id,
                    state.selectedDateIso,
                    scope,
                    commit.newStartMinutes,
                    commit.newDurationMinutes
                )
                is TimelineDragCommit.PrayerLinked -> onCommitPrayerDrag(
                    commit.task.id,
                    state.selectedDateIso,
                    scope,
                    commit.newDirection,
                    commit.newOffsetMinutes,
                    commit.newDurationMinutes
                )
            }
        }

        AlertDialog(
            onDismissRequest = { pendingDragCommit = null },
            title = {
                Text(
                    if (state.strings.isArabic) "تعديل مهمة متكررة" else "Edit Recurring Task"
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (state.strings.isArabic) {
                            "كيف تريد تطبيق تغيير الوقت على «${commit.task.title}»؟"
                        } else {
                            "How would you like to apply this time change to \"${commit.task.title}\"?"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { applyScope(RecurringEditScope.THIS_ONLY) }
                            .testTag("recurring_scope_this_only")
                    ) {
                        Text(
                            text = if (state.strings.isArabic) "هذه المرة فقط (${state.selectedDateIso})" else "This instance only (${state.selectedDateIso})",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { applyScope(RecurringEditScope.THIS_AND_FUTURE) }
                            .testTag("recurring_scope_this_and_future")
                    ) {
                        Text(
                            text = if (state.strings.isArabic) "هذه المرة والقادمة" else "This and future instances",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { applyScope(RecurringEditScope.ALL) }
                            .testTag("recurring_scope_all")
                    ) {
                        Text(
                            text = if (state.strings.isArabic) "جميع المرات" else "All instances",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pendingDragCommit = null }) {
                    Text(state.strings.cancel)
                }
            }
        )
    }
}
