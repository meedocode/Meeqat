package com.example.ui.screens.goals

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.GoalPromptBuilder
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalPromptBuilderScreen(
    initialYear: Int,
    initialDailyMinutes: Int,
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenImport: (targetYear: Int, dailyMinutes: Int) -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var promptInArabic by remember(isArabic) { mutableStateOf(isArabic) }
    var targetYear by remember(initialYear) { mutableIntStateOf(initialYear) }
    var dailyMinutes by remember(initialDailyMinutes) { mutableIntStateOf(initialDailyMinutes.coerceIn(5, 720)) }
    var customMinutesText by remember(initialDailyMinutes) { mutableStateOf(initialDailyMinutes.toString()) }
    var constraintsNote by remember { mutableStateOf("") }
    val candidateGoals = remember { mutableStateListOf("", "") }

    val nonEmptyGoalsCount = candidateGoals.count { it.isNotBlank() }
    val generatedPrompt = remember(
        candidateGoals.toList(),
        targetYear,
        dailyMinutes,
        constraintsNote,
        promptInArabic
    ) {
        GoalPromptBuilder.buildExternalCoachPrompt(
            goals = candidateGoals,
            targetYear = targetYear,
            dailyMinutes = dailyMinutes,
            constraintsNote = constraintsNote,
            isArabic = promptInArabic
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
                    modifier = Modifier.testTag("prompt_builder_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back"
                    )
                }
            },
            title = {
                Text(
                    text = if (isArabic) "منشئ برومبت الأهداف" else "Goal Prompt Builder",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            },
            actions = {
                IconButton(
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("prompt_builder_open_guide_button")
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
            // Calm intro banner linking to full guide
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = if (isArabic) {
                            "اكتب أهدافك بنفسك، ثم انسخ البرومبت لأي ذكاء اصطناعي خارجي"
                        } else {
                            "Write your own goals, then copy the prompt to any external AI"
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = if (isArabic) {
                            "يعمل دون إنترنت ودون أي مفتاح API. أرسل البرومبت إلى ChatGPT أو Gemini أو Claude، وبعد الاتفاق على خطتك ارجع والصق الرد النهائي ليُحفظ كهدف داخل ميقات."
                        } else {
                            "Works fully offline with zero API keys. Paste the prompt into ChatGPT, Gemini, or Claude, then bring the final plan back here to auto-fill and save it."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    TextButton(
                        onClick = onOpenGuide,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.testTag("prompt_builder_guide_link")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (isArabic) "اقرأ دليل كتابة الأهداف والتعامل مع الذكاء الاصطناعي"
                            else "Read the goal-writing & AI workflow guide"
                        )
                    }
                }
            }

            // Context: Year, Daily Time & Constraints
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = if (isArabic) "1. وقتك وظروفك الحالية" else "1. Time & Context",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Target year stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isArabic) "السنة المستهدفة" else "Target Year",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (targetYear > 2024) targetYear-- },
                                modifier = Modifier.testTag("prompt_year_minus")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = if (isArabic) "إنقاص السنة" else "Decrease year"
                                )
                            }
                            Text(
                                text = targetYear.toString(),
                                style = MaterialTheme.typography.titleMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(
                                onClick = { if (targetYear < 2040) targetYear++ },
                                modifier = Modifier.testTag("prompt_year_plus")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = if (isArabic) "زيادة السنة" else "Increase year"
                                )
                            }
                        }
                    }

                    // Daily time chips + custom minutes
                    Text(
                        text = if (isArabic) "الوقت اليومي المتاح فعلياً" else "Realistic Daily Time",
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(20, 30, 45, 60, 90, 120).forEach { mins ->
                            FilterChip(
                                selected = dailyMinutes == mins,
                                onClick = {
                                    dailyMinutes = mins
                                    customMinutesText = mins.toString()
                                },
                                label = {
                                    Text(if (isArabic) "$mins د" else "${mins}m")
                                },
                                modifier = Modifier.testTag("prompt_minutes_chip_$mins")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = customMinutesText,
                        onValueChange = { raw ->
                            customMinutesText = raw.filter { it.isDigit() }.take(3)
                            customMinutesText.toIntOrNull()?.let { parsed ->
                                dailyMinutes = parsed.coerceIn(5, 720)
                            }
                        },
                        label = { Text(if (isArabic) "دقائق مخصصة يومياً" else "Custom minutes/day") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_custom_minutes_input")
                    )

                    OutlinedTextField(
                        value = constraintsNote,
                        onValueChange = { constraintsNote = it },
                        label = {
                            Text(
                                if (isArabic) "الالتزامات أو القيود (اختياري)"
                                else "Current commitments / constraints (optional)"
                            )
                        },
                        placeholder = {
                            Text(
                                if (isArabic) "مثال: دوام 8 ساعات، أذاكر مساءً، لدي التزامات عائلية..."
                                else "e.g., 8h job, evening classes, family duties..."
                            )
                        },
                        minLines = 2,
                        maxLines = 4,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_constraints_input")
                    )
                }
            }

            // Dynamic candidate goals list
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = if (isArabic) "2. اكتب أهدافك التي تريد مناقشتها" else "2. Write Your Candidate Goals",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$nonEmptyGoalsCount",
                                style = MaterialTheme.typography.labelMedium,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isArabic) {
                            "اكتب كل ما يدور في بالك الآن ولو بصيغة مبدئية؛ سيساعدك الذكاء الاصطناعي لاحقاً على تصفيتها واختيار هدف واحد واقعي."
                        } else {
                            "List what you're considering, even roughly — the external AI will challenge and narrow them down to one realistic priority."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    candidateGoals.forEachIndexed { idx, value ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedTextField(
                                value = value,
                                onValueChange = { candidateGoals[idx] = it },
                                label = {
                                    Text(if (isArabic) "الهدف ${idx + 1}" else "Goal ${idx + 1}")
                                },
                                placeholder = {
                                    Text(
                                        when (idx) {
                                            0 -> if (isArabic) "مثال: إتمام حفظ جزء عمّ بمراجعة ثابتة" else "e.g., Read 12 non-fiction books"
                                            1 -> if (isArabic) "مثال: الوصول لمستوى B1 في الإنجليزية" else "e.g., Build a 30-min walking habit"
                                            else -> if (isArabic) "اكتب هدفاً آخر..." else "Write another goal..."
                                        }
                                    )
                                },
                                singleLine = false,
                                maxLines = 3,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("prompt_goal_input_$idx")
                            )
                            if (candidateGoals.size > 1) {
                                IconButton(
                                    onClick = { candidateGoals.removeAt(idx) },
                                    modifier = Modifier.testTag("prompt_goal_remove_$idx")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = if (isArabic) "حذف الهدف ${idx + 1}" else "Remove goal ${idx + 1}",
                                        tint = MaterialTheme.colorScheme.error
                                    )
                                }
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { candidateGoals.add("") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_add_goal_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "إضافة هدف آخر" else "Add Another Goal")
                    }
                }
            }

            // Generated Prompt Preview & Actions
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = if (isArabic) "3. البرومبت الجاهز للنسخ" else "3. Ready-to-Copy Prompt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = promptInArabic,
                            onClick = { promptInArabic = true },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("العربية") }
                        )
                        SegmentedButton(
                            selected = !promptInArabic,
                            onClick = { promptInArabic = false },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("English") }
                        )
                    }

                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = generatedPrompt,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("generated_prompt_preview")
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                copyToClipboard(context, generatedPrompt, "Meeqat Goal Prompt")
                                onShowMessage(
                                    if (isArabic) "تم نسخ البرومبت — الصقه الآن في أي ذكاء اصطناعي"
                                    else "Prompt copied — paste it into any AI app"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("copy_prompt_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "نسخ البرومبت" else "Copy Prompt", maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                shareText(
                                    context = context,
                                    text = generatedPrompt,
                                    chooserTitle = if (isArabic) "مشاركة البرومبت مع ذكاء اصطناعي" else "Share prompt to AI app"
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("share_prompt_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isArabic) "مشاركة" else "Share", maxLines = 1)
                        }
                    }

                    OutlinedButton(
                        onClick = { onOpenImport(targetYear, dailyMinutes) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prompt_go_to_import_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.Input, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isArabic) "لديّ الخطة النهائية — استيراد وتعبئة تلقائية"
                            else "I have my final plan — Import & Auto-Fill"
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

internal fun copyToClipboard(context: Context, text: String, label: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
}

internal fun readFromClipboard(context: Context): String {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    val item = clipboard.primaryClip?.getItemAt(0) ?: return ""
    return item.coerceToText(context)?.toString().orEmpty()
}

internal fun shareText(context: Context, text: String, chooserTitle: String) {
    runCatching {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            action = Intent.ACTION_SEND
            putExtra(Intent.EXTRA_TEXT, text)
            type = "text/plain"
        }
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }
}
