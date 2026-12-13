package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.model.OneTimeTaskPreset
import com.example.model.PrayerKey
import com.example.model.PrayerOffsetDirection
import com.example.model.RecurrenceType
import com.example.model.ScheduledTask
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.ui.MeeqatUiState
import com.example.ui.components.AddTaskChoiceSheet
import com.example.ui.components.ManageTemplatesSheet
import com.example.ui.components.MinimalScheduleHeader
import com.example.ui.components.MonthCalendarSheet
import com.example.ui.components.OneTimeTasksSheet
import com.example.ui.components.TaskEditorSheet
import com.example.ui.components.VerticalScheduleView
import com.example.ui.components.WeekStrip
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

@Composable
fun ScheduleScreen(
    state: MeeqatUiState,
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
    var isEditMode by rememberSaveable { mutableStateOf(false) }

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
        AlertDialog(
            onDismissRequest = { quickActionTask = null },
            title = { Text(task.title, maxLines = 2) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
                            .padding(horizontal = 8.dp, vertical = 12.dp)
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
                            .padding(horizontal = 8.dp, vertical = 12.dp)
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
                            .padding(horizontal = 8.dp, vertical = 12.dp)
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
}
