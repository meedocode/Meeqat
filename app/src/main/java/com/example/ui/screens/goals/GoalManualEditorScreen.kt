package com.example.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.GoalWithDetails
import com.example.model.ManualGoalInput
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalManualEditorScreen(
    existingGoal: GoalWithDetails?,
    prefill: ManualGoalInput? = null,
    defaultYear: Int,
    isArabic: Boolean,
    onBack: () -> Unit,
    onSave: (ManualGoalInput) -> Boolean
) {
    BackHandler(onBack = onBack)

    var title by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.title ?: prefill?.title.orEmpty())
    }
    var description by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.description ?: prefill?.description.orEmpty())
    }
    var motivation by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.motivation ?: prefill?.motivation.orEmpty())
    }
    var desiredOutcome by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.desiredOutcome ?: prefill?.desiredOutcome.orEmpty())
    }
    var targetDateIso by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.targetDateIso ?: prefill?.targetDateIso.orEmpty())
    }
    var targetYear by remember(existingGoal, prefill) {
        mutableIntStateOf(existingGoal?.goal?.targetYear ?: prefill?.targetYear ?: defaultYear)
    }
    var dailyMinutes by remember(existingGoal, prefill) {
        mutableIntStateOf(existingGoal?.goal?.dailyMinutesAvailable ?: prefill?.dailyMinutesAvailable ?: 60)
    }
    var executionSteps by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.plan?.dailyPlan ?: prefill?.executionSteps.orEmpty())
    }
    var weeklyPlan by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.plan?.weeklyPlan ?: prefill?.weeklyPlan.orEmpty())
    }
    var obstacles by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.plan?.obstaclesAndSolutions ?: prefill?.obstaclesAndSolutions.orEmpty())
    }
    var firstStep20Min by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.plan?.firstStep20Min ?: prefill?.firstStep20Min.orEmpty())
    }
    var additionalNotes by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.plan?.additionalNotes ?: prefill?.additionalNotes.orEmpty())
    }
    var rawPlanText by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.rawPlanText ?: prefill?.rawPlanText.orEmpty())
    }
    var setAsPrimary by remember(existingGoal, prefill) {
        mutableStateOf(existingGoal?.goal?.isPrimary ?: prefill?.setAsPrimary ?: true)
    }
    var fullTextMode by remember { mutableStateOf(false) }

    val ifThenRules = remember(existingGoal, prefill) {
        val list = mutableStateListOf<Pair<String, String>>()
        val loaded = existingGoal?.rules?.map { it.triggerCondition to it.actionBehavior }
            ?: prefill?.ifThenRules.orEmpty()
        if (loaded.isEmpty()) list.add("" to "") else list.addAll(loaded)
        list
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            title = {
                Text(
                    text = when {
                        existingGoal != null -> if (isArabic) "تعديل الهدف والخطة" else "Edit Goal & Plan"
                        prefill != null -> if (isArabic) "مراجعة وحفظ الخطة المستوردة" else "Review Imported Plan"
                        else -> if (isArabic) "إضافة خطة جاهزة" else "Add Ready Plan"
                    },
                    fontWeight = FontWeight.Bold
                )
            },
            navigationIcon = {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back"
                    )
                }
            }
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.CenterHorizontally)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Mode Switch: Structured Fields vs Full Text Plan
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !fullTextMode,
                    onClick = { fullTextMode = false },
                    label = { Text(if (isArabic) "حقول منظّمة" else "Structured Fields") }
                )
                FilterChip(
                    selected = fullTextMode,
                    onClick = { fullTextMode = true },
                    label = { Text(if (isArabic) "نص كامل للخطة" else "Full Plan Text") }
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text(if (isArabic) "اسم الهدف *" else "Goal Title *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("manual_goal_title_input")
            )

            // Year & Daily Time
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isArabic) "الوقت اليومي:" else "Daily Time:",
                    style = MaterialTheme.typography.labelMedium
                )
                listOf(30, 45, 60, 90, 120).forEach { m ->
                    FilterChip(
                        selected = dailyMinutes == m,
                        onClick = { dailyMinutes = m },
                        label = { Text(if (isArabic) "${m}د" else "${m}m", fontFamily = JetBrainsMonoFontFamily) }
                    )
                }
            }

            if (fullTextMode) {
                OutlinedTextField(
                    value = rawPlanText,
                    onValueChange = { rawPlanText = it },
                    label = {
                        Text(if (isArabic) "الصق أو اكتب نص الخطة الكامل" else "Paste or write your full plan text")
                    },
                    minLines = 8,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isArabic) "وصف الهدف" else "Description") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = motivation,
                    onValueChange = { motivation = it },
                    label = { Text(if (isArabic) "لماذا أريد تحقيقه؟" else "Why do I want this?") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = desiredOutcome,
                    onValueChange = { desiredOutcome = it },
                    label = { Text(if (isArabic) "النتيجة النهائية المطلوبة" else "Desired Outcome") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetDateIso,
                    onValueChange = { targetDateIso = it },
                    label = { Text(if (isArabic) "الموعد النهائي (YYYY-MM-DD)" else "Target Deadline (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = executionSteps,
                    onValueChange = { executionSteps = it },
                    label = { Text(if (isArabic) "خطوات التنفيذ اليومية" else "Daily Execution Steps") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = weeklyPlan,
                    onValueChange = { weeklyPlan = it },
                    label = { Text(if (isArabic) "الخطة الأسبوعية (اختياري)" else "Weekly Plan (optional)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = obstacles,
                    onValueChange = { obstacles = it },
                    label = { Text(if (isArabic) "العقبات والحلول" else "Obstacles & Solutions") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // If-Then Rules Builder
                Text(
                    text = if (isArabic) "قواعد: إذا حدث... فإنني أفعل..." else "If-Then Rules",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                ifThenRules.forEachIndexed { index, (trigger, action) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) "قاعدة #${index + 1}" else "Rule #${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (ifThenRules.size > 1) {
                                    IconButton(onClick = { ifThenRules.removeAt(index) }) {
                                        Icon(
                                            imageVector = Icons.Rounded.DeleteOutline,
                                            contentDescription = if (isArabic) "حذف القاعدة" else "Remove rule",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = trigger,
                                onValueChange = { ifThenRules[index] = it to action },
                                label = { Text(if (isArabic) "إذا حدث..." else "If...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = action,
                                onValueChange = { ifThenRules[index] = trigger to it },
                                label = { Text(if (isArabic) "فإنني أفعل..." else "Then I will...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
                OutlinedButton(
                    onClick = { ifThenRules.add("" to "") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "إضافة قاعدة جديدة" else "Add If-Then Rule")
                }

                OutlinedTextField(
                    value = firstStep20Min,
                    onValueChange = { firstStep20Min = it },
                    label = {
                        Text(if (isArabic) "أول خطوة عملية (20 دقيقة)" else "First 20-Min Actionable Step")
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = additionalNotes,
                    onValueChange = { additionalNotes = it },
                    label = { Text(if (isArabic) "ملاحظات إضافية" else "Additional Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "تعيين كهدف رئيسي حالي" else "Set as Primary Goal",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = if (isArabic) {
                                "يُحفظ هدف رئيسي واحد فقط وتبقى البقية كأهداف ثانوية."
                            } else {
                                "Only one primary goal is active; others stay safely saved."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = setAsPrimary,
                        onCheckedChange = { setAsPrimary = it }
                    )
                }
            }

            Button(
                onClick = {
                    onSave(
                        ManualGoalInput(
                            existingGoalId = existingGoal?.goal?.id,
                            title = title,
                            description = description,
                            motivation = motivation,
                            desiredOutcome = desiredOutcome,
                            targetDateIso = targetDateIso.ifBlank { null },
                            dailyMinutesAvailable = dailyMinutes,
                            targetYear = targetYear,
                            executionSteps = executionSteps,
                            weeklyPlan = weeklyPlan,
                            obstaclesAndSolutions = obstacles,
                            ifThenRules = ifThenRules.toList(),
                            firstStep20Min = firstStep20Min,
                            additionalNotes = additionalNotes,
                            rawPlanText = rawPlanText,
                            setAsPrimary = setAsPrimary
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("save_manual_goal_button"),
                shape = RoundedCornerShape(16.dp),
                contentPadding = PaddingValues(vertical = 14.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isArabic) "حفظ الهدف والخطة" else "Save Goal & Plan")
            }

            Spacer(Modifier.height(20.dp))
        }
    }
}
