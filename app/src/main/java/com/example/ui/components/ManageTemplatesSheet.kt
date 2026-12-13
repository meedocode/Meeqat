package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.DateUtils
import com.example.i18n.AppStrings
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType
import com.example.model.WeekStartDay
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageTemplatesSheet(
    strings: AppStrings,
    allTasks: List<ScheduledTask>,
    weekStart: WeekStartDay,
    use12HourFormat: Boolean,
    isReadOnly: Boolean,
    onDismiss: () -> Unit,
    onEditTask: (ScheduledTask) -> Unit,
    onDuplicateTask: (String) -> Unit,
    onDeleteTask: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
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
            Text(
                text = strings.manageWeeklyTasks,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            if (allTasks.isEmpty()) {
                Text(
                    text = strings.emptyTemplatesTitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            } else {
                val commitments = allTasks.filter { it.timeType != TaskTimeType.UNTIMED }
                val dailyTasks = allTasks.filter { it.timeType == TaskTimeType.UNTIMED }

                if (commitments.isNotEmpty()) {
                    Text(
                        text = strings.commitmentsGroupTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    commitments.forEach { task ->
                        TemplateItemRow(
                            task = task,
                            subtitle = run {
                                val timeLabel = when (task.timeType) {
                                    TaskTimeType.PRAYER_LINKED -> strings.offsetText(
                                        task.linkedPrayer,
                                        task.offsetDirection,
                                        task.offsetMinutes
                                    )
                                    else -> {
                                        val start = DateUtils.formatDisplayTime(
                                            task.startMinutes,
                                            use12HourFormat,
                                            strings.isArabic,
                                            allow2400 = false
                                        )
                                        val end = DateUtils.formatDisplayTime(
                                            task.startMinutes + task.durationMinutes,
                                            use12HourFormat,
                                            strings.isArabic,
                                            allow2400 = true
                                        )
                                        "$start – $end"
                                    }
                                }
                                val recLabel = strings.recurrenceSummary(task, orderedWeekDays)
                                "$timeLabel · $recLabel"
                            },
                            strings = strings,
                            isReadOnly = isReadOnly,
                            onEdit = {
                                onDismiss()
                                onEditTask(task)
                            },
                            onDuplicate = { onDuplicateTask(task.id) },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }

                if (dailyTasks.isNotEmpty()) {
                    Text(
                        text = strings.untimedSectionTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    dailyTasks.forEach { task ->
                        val recLabel = strings.recurrenceSummary(task, orderedWeekDays)
                        TemplateItemRow(
                            task = task,
                            subtitle = "${strings.untimedLabel} · $recLabel",
                            strings = strings,
                            isReadOnly = isReadOnly,
                            onEdit = {
                                onDismiss()
                                onEditTask(task)
                            },
                            onDuplicate = { onDuplicateTask(task.id) },
                            onDelete = { onDeleteTask(task.id) }
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("close_templates_button")
            ) {
                Text(strings.close)
            }
        }
    }
}

@Composable
private fun TemplateItemRow(
    task: ScheduledTask,
    subtitle: String,
    strings: AppStrings,
    isReadOnly: Boolean,
    onEdit: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit
) {
    val taskColor = parseHexColor(task.colorHex, categoryColor(task.category))
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(taskColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    fontFamily = JetBrainsMonoFontFamily,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (!isReadOnly) {
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Rounded.Edit, contentDescription = strings.editTask)
                    }
                    IconButton(onClick = onDuplicate) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = strings.duplicateTask)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteTask,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}
