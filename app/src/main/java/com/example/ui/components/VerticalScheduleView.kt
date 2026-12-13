package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.model.RecurrenceType
import com.example.model.ResolvedTask
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor

private sealed interface VerticalTimelineItem {
    val sortMinute: Int

    data class PrayerMarker(
        val key: PrayerKey,
        override val sortMinute: Int
    ) : VerticalTimelineItem

    data class TaskEntry(
        val resolved: ResolvedTask,
        override val sortMinute: Int
    ) : VerticalTimelineItem
}

@Composable
fun VerticalScheduleView(
    strings: AppStrings,
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>,
    untimedTasks: List<ResolvedTask>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    use12HourFormat: Boolean,
    isEditMode: Boolean,
    onTogglePrayer: (PrayerKey) -> Unit,
    onToggleComplete: (String) -> Unit,
    onEditTask: (ScheduledTask) -> Unit,
    onTaskLongPress: (ScheduledTask) -> Unit,
    onDeleteTask: (String) -> Unit,
    onMoveUntimed: (taskId: String, direction: Int) -> Unit,
    onRequestAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val chronologicalItems = rememberChronologicalItems(prayerTimes, timedTasks)
    val completedUntimedCount = untimedTasks.count { it.isCompleted }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("vertical_schedule_list"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Chronological Mosque Prayers + Timed Tasks divided between prayers
        chronologicalItems.forEach { item ->
            when (item) {
                is VerticalTimelineItem.PrayerMarker -> {
                    if (item.key.isObligatory) {
                        MosquePrayerTaskCard(
                            strings = strings,
                            key = item.key,
                            minuteOfDay = item.sortMinute,
                            use12HourFormat = use12HourFormat,
                            isCompleted = item.key in completedPrayers,
                            isNext = nextPrayerKey == item.key,
                            onToggle = { onTogglePrayer(item.key) }
                        )
                    } else {
                        SunriseDividerRow(
                            strings = strings,
                            minuteOfDay = item.sortMinute,
                            use12HourFormat = use12HourFormat
                        )
                    }
                }

                is VerticalTimelineItem.TaskEntry -> {
                    VerticalTaskCard(
                        strings = strings,
                        resolved = item.resolved,
                        use12HourFormat = use12HourFormat,
                        editable = isEditMode,
                        canMoveUp = false,
                        canMoveDown = false,
                        showReorder = false,
                        onToggleComplete = { onToggleComplete(item.resolved.task.id) },
                        onEdit = { onEditTask(item.resolved.task) },
                        onLongPress = { onTaskLongPress(item.resolved.task) },
                        onDelete = { onDeleteTask(item.resolved.task.id) },
                        onMoveUp = {},
                        onMoveDown = {}
                    )
                }
            }
        }

        // Unified Untimed Tasks section at the bottom of the vertical list
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = strings.untimedSectionTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (untimedTasks.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape
                    ) {
                        Text(
                            text = "$completedUntimedCount/${untimedTasks.size}",
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }

        if (untimedTasks.isEmpty()) {
            if (timedTasks.isEmpty()) {
                EmptyScheduleCard(
                    title = strings.emptyDayTitle,
                    subtitle = strings.emptyDaySubtitle
                )
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onRequestAdd)
                ) {
                    Text(
                        text = strings.emptyDailyTasksHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("untimed_tasks_group"),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                untimedTasks.forEachIndexed { idx, resolved ->
                    VerticalTaskCard(
                        strings = strings,
                        resolved = resolved,
                        use12HourFormat = use12HourFormat,
                        editable = isEditMode,
                        canMoveUp = idx > 0,
                        canMoveDown = idx < untimedTasks.lastIndex,
                        showReorder = isEditMode,
                        onToggleComplete = { onToggleComplete(resolved.task.id) },
                        onEdit = { onEditTask(resolved.task) },
                        onLongPress = { onTaskLongPress(resolved.task) },
                        onDelete = { onDeleteTask(resolved.task.id) },
                        onMoveUp = { onMoveUntimed(resolved.task.id, -1) },
                        onMoveDown = { onMoveUntimed(resolved.task.id, 1) }
                    )
                }
            }
        }
    }
}

@Composable
private fun rememberChronologicalItems(
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>
): List<VerticalTimelineItem> {
    return androidx.compose.runtime.remember(prayerTimes, timedTasks) {
        val markers = PrayerKey.entries.map { key ->
            VerticalTimelineItem.PrayerMarker(key, prayerTimes.timeFor(key))
        }
        val tasks = timedTasks.map { resolved ->
            VerticalTimelineItem.TaskEntry(resolved, resolved.resolvedStartMinutes ?: 0)
        }
        (markers + tasks).sortedWith(
            compareBy<VerticalTimelineItem> { it.sortMinute }
                .thenBy { if (it is VerticalTimelineItem.PrayerMarker) 0 else 1 }
        )
    }
}

@Composable
private fun MosquePrayerTaskCard(
    strings: AppStrings,
    key: PrayerKey,
    minuteOfDay: Int,
    use12HourFormat: Boolean,
    isCompleted: Boolean,
    isNext: Boolean,
    onToggle: () -> Unit
) {
    val accent = prayerColor(key)
    val bgColor by animateColorAsState(
        targetValue = when {
            isCompleted -> accent.copy(alpha = 0.14f)
            isNext -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            else -> accent.copy(alpha = 0.07f)
        },
        animationSpec = spring(stiffness = 500f),
        label = "mosquePrayerBg"
    )
    val borderColor = when {
        isCompleted -> accent.copy(alpha = 0.72f)
        isNext -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
        else -> accent.copy(alpha = 0.25f)
    }
    val timeLabel = DateUtils.formatDisplayTime(
        minuteOfDay,
        use12HourFormat,
        strings.isArabic,
        allow2400 = false
    )

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 56.dp)
            .clip(RoundedCornerShape(16.dp))
            .border(1.dp, borderColor, RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle)
            .testTag("prayer_chip_${key.name.lowercase()}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Checkbox(
                checked = isCompleted,
                onCheckedChange = { onToggle() }
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.prayerName(key),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                    Surface(
                        color = if (isCompleted) accent.copy(alpha = 0.18f) else MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = strings.inMosqueLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = if (isCompleted) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = if (isCompleted) {
                        "${strings.inMosqueLabel} · $timeLabel"
                    } else {
                        "${strings.prayerInMosqueSubtitle} · $timeLabel"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = timeLabel,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = accent,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

@Composable
private fun SunriseDividerRow(
    strings: AppStrings,
    minuteOfDay: Int,
    use12HourFormat: Boolean
) {
    val accent = prayerColor(PrayerKey.SUNRISE)
    val timeLabel = DateUtils.formatDisplayTime(
        minuteOfDay,
        use12HourFormat,
        strings.isArabic,
        allow2400 = false
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.WbSunny,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp)
            )
            Text(
                text = strings.prayerName(PrayerKey.SUNRISE),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = timeLabel,
            fontFamily = JetBrainsMonoFontFamily,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = accent
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VerticalTaskCard(
    strings: AppStrings,
    resolved: ResolvedTask,
    use12HourFormat: Boolean,
    editable: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    showReorder: Boolean,
    onToggleComplete: () -> Unit,
    onEdit: () -> Unit,
    onLongPress: () -> Unit,
    onDelete: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    val task = resolved.task
    val accent = parseHexColor(task.colorHex, categoryColor(task.category))

    val subtitleText = if (resolved.resolvedStartMinutes != null && resolved.resolvedEndMinutes != null) {
        val startText = DateUtils.formatDisplayTime(
            resolved.resolvedStartMinutes,
            use12HourFormat,
            strings.isArabic,
            allow2400 = false
        )
        val endText = DateUtils.formatDisplayTime(
            resolved.resolvedEndMinutes,
            use12HourFormat,
            strings.isArabic,
            allow2400 = true
        )
        if (task.timeType == TaskTimeType.PRAYER_LINKED) {
            "$startText – $endText · ${strings.prayerName(task.linkedPrayer)}"
        } else {
            "$startText – $endText"
        }
    } else {
        strings.untimedLabel
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (editable) {
                    Modifier.border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.45f),
                        RoundedCornerShape(16.dp)
                    )
                } else {
                    Modifier
                }
            )
            .combinedClickable(
                onClick = {
                    if (editable) onEdit() else onToggleComplete()
                },
                onLongClick = onLongPress
            )
            .testTag("vertical_task_${task.id}")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Checkbox(
                checked = resolved.isCompleted,
                onCheckedChange = { onToggleComplete() }
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        textDecoration = if (resolved.isCompleted) TextDecoration.LineThrough else null,
                        color = if (resolved.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (task.recurrenceType == RecurrenceType.ONE_TIME) {
                        Surface(
                            color = accent.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = strings.oneTimeBadge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Text(
                    text = subtitleText,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (editable) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (showReorder) {
                        IconButton(onClick = onMoveUp, enabled = canMoveUp) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowUpward,
                                contentDescription = strings.moveUpDesc,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onMoveDown, enabled = canMoveDown) {
                            Icon(
                                imageVector = Icons.Rounded.ArrowDownward,
                                contentDescription = strings.moveDownDesc,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    IconButton(onClick = onEdit) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = strings.editTask,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteTask,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyScheduleCard(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Schedule,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
