package com.example.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.GoalPlanParser
import com.example.domain.ParsedGoalPlan
import com.example.model.ManualGoalInput

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GoalImportPlanScreen(
    defaultYear: Int,
    defaultDailyMinutes: Int,
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onProceedToEditor: (ManualGoalInput) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var rawText by remember { mutableStateOf("") }
    var parsedPreview by remember { mutableStateOf<ParsedGoalPlan?>(null) }

    fun analyzeCurrentText() {
        val clean = rawText.trim()
        if (clean.isEmpty()) {
            onShowMessage(
                if (isArabic) "الصق رد الذكاء الاصطناعي أو نص الخطة أولاً"
                else "Paste the AI response or plan text first"
            )
            return
        }
        parsedPreview = GoalPlanParser.parse(
            rawText = clean,
            defaultYear = defaultYear,
            defaultDailyMinutes = defaultDailyMinutes,
            isArabic = isArabic
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("import_plan_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back"
                    )
                }
            },
            title = {
                Text(
                    text = if (isArabic) "استيراد الخطة النهائية" else "Import Final Plan",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            actions = {
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("import_plan_guide_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = if (isArabic) "دليل التعليمات" else "Planning guide",
                        tint = MaterialTheme.colorScheme.primary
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
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isArabic) {
                        "الصق رد الذكاء الاصطناعي النهائي (يفضّل أن يحتوي على قالب «خطة ميقات النهائية»). سيقرأ التطبيق الحقول تلقائياً ويفتحها لك للمراجعة والتعديل قبل الحفظ."
                    } else {
                        "Paste the external AI's final reply (ideally containing \"=== MEEQAT FINAL PLAN ===\"). Meeqat will auto-fill the fields so you can review and save."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(14.dp)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val pasted = readFromClipboard(context)
                        if (pasted.isBlank()) {
                            onShowMessage(
                                if (isArabic) "الحافظة فارغة حالياً"
                                else "Clipboard is empty"
                            )
                        } else {
                            rawText = pasted
                            parsedPreview = GoalPlanParser.parse(
                                rawText = pasted,
                                defaultYear = defaultYear,
                                defaultDailyMinutes = defaultDailyMinutes,
                                isArabic = isArabic
                            )
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("import_paste_clipboard_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "لصق وتحليل" else "Paste & Analyze", maxLines = 1)
                }

                if (rawText.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            rawText = ""
                            parsedPreview = null
                        },
                        modifier = Modifier.testTag("import_clear_button")
                    ) {
                        Icon(Icons.Rounded.Clear, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isArabic) "مسح" else "Clear")
                    }
                }
            }

            OutlinedTextField(
                value = rawText,
                onValueChange = {
                    rawText = it
                    parsedPreview = null
                },
                label = {
                    Text(if (isArabic) "رد الذكاء الاصطناعي أو نص الخطة" else "AI response or plan text")
                },
                placeholder = {
                    Text(
                        if (isArabic) "=== خطة ميقات النهائية ===\nعنوان الهدف: ..."
                        else "=== MEEQAT FINAL PLAN ===\nGoal Title: ..."
                    )
                },
                minLines = 8,
                maxLines = 16,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_raw_text_input")
            )

            Button(
                onClick = { analyzeCurrentText() },
                enabled = rawText.isNotBlank(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("import_analyze_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isArabic) "تحليل وتعبئة الحقول تلقائياً" else "Analyze & Auto-Fill Fields")
            }

            AnimatedVisibility(visible = parsedPreview != null) {
                parsedPreview?.let { preview ->
                    val input = preview.input
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(
                            1.dp,
                            if (preview.matchedFieldsCount > 0) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("import_preview_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (isArabic) {
                                        "تم التعرّف على ${preview.matchedFieldsCount} من 12 حقلاً"
                                    } else {
                                        "Detected ${preview.matchedFieldsCount} of 12 fields"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            if (preview.matchedFields.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    preview.matchedFields.forEach { label ->
                                        Surface(
                                            color = MaterialTheme.colorScheme.primaryContainer,
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = "✓ $label",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            if (input.title.isNotBlank()) {
                                PreviewLine(
                                    label = if (isArabic) "العنوان:" else "Title:",
                                    value = input.title
                                )
                            }
                            if (input.desiredOutcome.isNotBlank()) {
                                PreviewLine(
                                    label = if (isArabic) "النتيجة:" else "Outcome:",
                                    value = input.desiredOutcome
                                )
                            }
                            if (input.ifThenRules.isNotEmpty()) {
                                PreviewLine(
                                    label = if (isArabic) "قواعد إذا... فإن:" else "If-Then Rules:",
                                    value = if (isArabic) "${input.ifThenRules.size} قواعد" else "${input.ifThenRules.size} rules"
                                )
                            }
                            if (input.firstStep20Min.isNotBlank()) {
                                PreviewLine(
                                    label = if (isArabic) "الخطوة الأولى:" else "First 20-min Step:",
                                    value = input.firstStep20Min
                                )
                            }

                            if (preview.matchedFieldsCount == 0) {
                                Text(
                                    text = if (isArabic) {
                                        "لم تُطابق العناوين القالب الموحّد؛ سيُحفظ النص الكامل في حقل المرجع لتكمل العنوان والحقول بسهولة داخل المحرر."
                                    } else {
                                        "No template labels matched; your full text will be kept in the reference field so you can complete the title in the editor."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else if (preview.missingFields.isNotEmpty()) {
                                Text(
                                    text = if (isArabic) {
                                        "يمكنك إكمال الحقول الناقصة داخل النموذج: ${preview.missingFields.take(4).joinToString("، ")}"
                                    } else {
                                        "You can complete missing fields in the editor: ${preview.missingFields.take(4).joinToString(", ")}"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Button(
                                onClick = { onProceedToEditor(input) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("import_proceed_to_editor_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Rounded.EditNote, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    if (isArabic) "فتح نموذج المراجعة والحفظ"
                                    else "Open Editor to Review & Save"
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun PreviewLine(label: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
