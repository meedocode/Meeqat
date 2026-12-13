package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.AppStrings
import com.example.model.GoalMetricType
import com.example.model.ScheduledTask
import com.example.model.UserGoal
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalEditorSheet(
    strings: AppStrings,
    existingGoal: UserGoal?,
    allTasks: List<ScheduledTask>,
    onDismiss: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        metricType: GoalMetricType,
        targetValue: Int,
        targetTaskId: String?
    ) -> Boolean,
    onDelete: (String) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var title by remember(existingGoal) { mutableStateOf(existingGoal?.title.orEmpty()) }
    var metricType by remember(existingGoal) {
        mutableStateOf(existingGoal?.metricType ?: GoalMetricType.DAILY_MOSQUE_PRAYERS)
    }
    var targetValue by remember(existingGoal) {
        mutableIntStateOf(existingGoal?.targetValue ?: 5)
    }
    var selectedTaskId by remember(existingGoal, allTasks) {
        mutableStateOf(existingGoal?.targetTaskId ?: allTasks.firstOrNull()?.id)
    }

    val availableMetrics = remember(allTasks) {
        if (allTasks.isNotEmpty()) {
            GoalMetricType.entries
        } else {
            GoalMetricType.entries.filter { it != GoalMetricType.SPECIFIC_TASK_WEEKLY }
        }
    }

    fun maxFor(type: GoalMetricType): Int = when (type) {
        GoalMetricType.DAILY_MOSQUE_PRAYERS -> 5
        GoalMetricType.WEEKLY_MOSQUE_PRAYERS -> 35
        GoalMetricType.DAILY_COMPLETION_PERCENT -> 100
        GoalMetricType.STREAK_DAYS -> 365
        GoalMetricType.SPECIFIC_TASK_WEEKLY -> 7
    }

    fun stepFor(type: GoalMetricType): Int = when (type) {
        GoalMetricType.DAILY_COMPLETION_PERCENT -> 10
        GoalMetricType.WEEKLY_MOSQUE_PRAYERS -> 5
        else -> 1
    }

    fun presetsFor(type: GoalMetricType): List<Int> = when (type) {
        GoalMetricType.DAILY_MOSQUE_PRAYERS -> listOf(3, 4, 5)
        GoalMetricType.WEEKLY_MOSQUE_PRAYERS -> listOf(15, 25, 30, 35)
        GoalMetricType.DAILY_COMPLETION_PERCENT -> listOf(50, 75, 80, 100)
        GoalMetricType.STREAK_DAYS -> listOf(3, 7, 14, 30)
        GoalMetricType.SPECIFIC_TASK_WEEKLY -> listOf(3, 5, 7)
    }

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
                    text = if (existingGoal == null) strings.addGoal else strings.editGoal,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                if (existingGoal != null) {
                    IconButton(
                        onClick = {
                            onDelete(existingGoal.id)
                            onDismiss()
                        },
                        modifier = Modifier.testTag("delete_goal_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = strings.deleteGoal,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }

            if (existingGoal == null) {
                Text(
                    text = strings.goalTemplatesLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val templates = listOf(
                        Triple(
                            if (strings.isArabic) "5 صلوات في المسجد يومياً" else "5 Mosque Prayers Daily",
                            GoalMetricType.DAILY_MOSQUE_PRAYERS,
                            5
                        ),
                        Triple(
                            if (strings.isArabic) "30 صلاة مسجد أسبوعياً" else "30 Mosque Prayers / Week",
                            GoalMetricType.WEEKLY_MOSQUE_PRAYERS,
                            30
                        ),
                        Triple(
                            if (strings.isArabic) "إنجاز 80% يومياً" else "80% Daily Completion",
                            GoalMetricType.DAILY_COMPLETION_PERCENT,
                            80
                        ),
                        Triple(
                            if (strings.isArabic) "سلسلة 14 يوماً" else "14-Day Streak",
                            GoalMetricType.STREAK_DAYS,
                            14
                        )
                    )
                    templates.forEach { (tplTitle, tplMetric, tplTarget) ->
                        FilterChip(
                            selected = title == tplTitle && metricType == tplMetric && targetValue == tplTarget,
                            onClick = {
                                title = tplTitle
                                metricType = tplMetric
                                targetValue = tplTarget
                            },
                            label = { Text(tplTitle) }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(strings.goalTitleLabel) },
                placeholder = { Text(strings.goalTitlePlaceholder) },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("goal_title_input")
            )

            Text(
                text = strings.goalTypeLabel,
                style = MaterialTheme.typography.labelLarge
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                availableMetrics.forEach { type ->
                    FilterChip(
                        selected = metricType == type,
                        onClick = {
                            metricType = type
                            targetValue = when (type) {
                                GoalMetricType.DAILY_MOSQUE_PRAYERS -> 5
                                GoalMetricType.WEEKLY_MOSQUE_PRAYERS -> 25
                                GoalMetricType.DAILY_COMPLETION_PERCENT -> 80
                                GoalMetricType.STREAK_DAYS -> 7
                                GoalMetricType.SPECIFIC_TASK_WEEKLY -> 5
                            }
                        },
                        label = { Text(strings.goalMetricName(type)) },
                        modifier = Modifier.testTag("goal_metric_${type.name.lowercase()}")
                    )
                }
            }

            if (metricType == GoalMetricType.SPECIFIC_TASK_WEEKLY && allTasks.isNotEmpty()) {
                Text(
                    text = strings.goalSelectTaskLabel,
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    allTasks.forEach { task ->
                        FilterChip(
                            selected = selectedTaskId == task.id,
                            onClick = {
                                selectedTaskId = task.id
                                if (title.isBlank()) {
                                    title = task.title
                                }
                            },
                            label = { Text(task.title) }
                        )
                    }
                }
            }

            Text(
                text = strings.goalTargetLabel,
                style = MaterialTheme.typography.labelLarge
            )

            val maxTarget = maxFor(metricType)
            val step = stepFor(metricType)
            val suffix = if (metricType == GoalMetricType.DAILY_COMPLETION_PERCENT) "%" else ""

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(
                        onClick = { targetValue = (targetValue - step).coerceAtLeast(1) },
                        enabled = targetValue > 1
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "-")
                    }
                    Text(
                        text = "$targetValue$suffix",
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(
                        onClick = { targetValue = (targetValue + step).coerceAtMost(maxTarget) },
                        enabled = targetValue < maxTarget
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "+")
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                presetsFor(metricType).forEach { preset ->
                    FilterChip(
                        selected = targetValue == preset,
                        onClick = { targetValue = preset },
                        label = { Text("$preset$suffix") }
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
                Button(
                    onClick = {
                        val ok = onSave(
                            existingGoal?.id,
                            title,
                            metricType,
                            targetValue,
                            selectedTaskId
                        )
                        if (ok) onDismiss()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("save_goal_button")
                ) {
                    Text(strings.save)
                }
            }
        }
    }
}
