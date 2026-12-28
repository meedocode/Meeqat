package com.example.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Input
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.domain.GoalPromptBuilder
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalPlanningGuideScreen(
    defaultYear: Int,
    isArabic: Boolean,
    onBack: () -> Unit,
    onOpenPromptBuilder: () -> Unit,
    onOpenImport: () -> Unit,
    onShowMessage: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val blankTemplate = remember(defaultYear, isArabic) {
        GoalPromptBuilder.buildBlankOutputTemplate(defaultYear, 60, isArabic)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("guide_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back"
                    )
                }
            },
            title = {
                Text(
                    text = if (isArabic) "دليل التخطيط والتعليمات" else "Planning Guide",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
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
            Text(
                text = if (isArabic) {
                    "أربع خطوات بسيطة لتحويل أفكارك إلى هدف واقعي واحد تلتزم به فعلاً داخل ميقات."
                } else {
                    "Four calm steps to turn your ideas into one realistic goal you actually stick with in Meeqat."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            GuideStepCard(
                stepNumber = 1,
                title = if (isArabic) "اكتب أهدافك بصراحة وبوضوح" else "Write your goals honestly",
                body = if (isArabic) {
                    "افتح «منشئ برومبت الأهداف» وأضف كل الأهداف التي تفكر فيها الآن، ثم حدد السنة والوقت اليومي المتاح فعلياً (بدون مبالغة) والتزاماتك الحالية."
                } else {
                    "Open the Goal Prompt Builder, list every goal on your mind, and enter your target year, realistic daily minutes, and current commitments."
                }
            )

            // Vague vs Clear comparison
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isArabic) "الفرق بين الصياغة الغامضة والواضحة" else "Vague vs. Clear phrasing",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    ExampleRow(
                        isGood = false,
                        text = if (isArabic) "أريد أن أتعلم الإنجليزية وأصبح مبدعاً." else "I want to learn English and get fit."
                    )
                    ExampleRow(
                        isGood = true,
                        text = if (isArabic) "الوصول لمستوى B1 في الإنجليزية خلال 8 أشهر بـ 45 دقيقة يومياً." else "Reach B1 English in 8 months with 45 min/day."
                    )
                    ExampleRow(
                        isGood = false,
                        text = if (isArabic) "أريد أن أحفظ القرآن كله قريباً." else "I want to read way more books."
                    )
                    ExampleRow(
                        isGood = true,
                        text = if (isArabic) "حفظ 3 أجزاء مع تثبيت المراجعة اليومية قبل الفجر." else "Finish 12 focused books (15 pages every night)."
                    )
                }
            }

            GuideStepCard(
                stepNumber = 2,
                title = if (isArabic) "انسخ البرومبت إلى أي ذكاء اصطناعي" else "Send the prompt to any AI",
                body = if (isArabic) {
                    "اضغط «نسخ البرومبت» أو «مشاركة»، والصقه في ChatGPT أو Gemini أو Claude أو أي أداة تفضّلها. البرومبت يتضمن أهدافك وقواعد الحوار الصارمة تلقائياً."
                } else {
                    "Tap Copy Prompt or Share and send it to ChatGPT, Gemini, Claude, or any assistant you trust. Your goals and strict coaching rules are included automatically."
                }
            )

            GuideStepCard(
                stepNumber = 3,
                title = if (isArabic) "ناقش سؤالاً واحداً في كل مرة" else "Answer one question at a time",
                body = if (isArabic) {
                    "اقبل اعتراض الذكاء الاصطناعي إذا أخبرك أن الهدف أكبر من وقتك. اختر هدفاً رئيسياً واحداً فقط، وحدد العقبات الحقيقية، واكتب قواعد «إذا حدث كذا، فإنني أفعل كذا» وأول خطوة خلال 20 دقيقة."
                } else {
                    "Let the AI push back if a goal exceeds your daily time. Narrow down to ONE primary goal, identify real obstacles, define If-Then rules, and lock in a 20-minute first step."
                }
            )

            GuideStepCard(
                stepNumber = 4,
                title = if (isArabic) "ارجع والصق الخطة النهائية في ميقات" else "Paste the final plan back in Meeqat",
                body = if (isArabic) {
                    "عندما توافق على الخطة، سيطبعها الذكاء الاصطناعي داخل قالب منسّق يبدأ بـ «=== خطة ميقات النهائية ===». انسخه وافتح «استيراد الخطة النهائية» ليُعبّئ التطبيق جميع الحقول تلقائياً ويحفظها للتتبع اليومي."
                } else {
                    "Once approved, the AI will output a block starting with \"=== MEEQAT FINAL PLAN ===\". Copy it into Import Final Plan to auto-fill every field and track daily commitment."
                }
            )

            // Standardized template preview + copy
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = if (isArabic) "القالب الموحّد للخطة النهائية" else "Standardized Final Plan Template",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = blankTemplate,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            copyToClipboard(context, blankTemplate, "Meeqat Plan Template")
                            onShowMessage(
                                if (isArabic) "تم نسخ القالب الفارغ"
                                else "Blank template copied"
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("guide_copy_template_button"),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isArabic) "نسخ القالب الفارغ" else "Copy Blank Template")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onOpenPromptBuilder,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guide_open_prompt_builder_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "منشئ البرومبت" else "Prompt Builder", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onOpenImport,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("guide_open_import_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.Input, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isArabic) "استيراد خطة" else "Import Plan", maxLines = 1)
                }
            }

            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun GuideStepCard(
    stepNumber: Int,
    title: String,
    body: String
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.Top
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = CircleShape,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = stepNumber.toString(),
                        style = MaterialTheme.typography.titleSmall,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = body,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun ExampleRow(
    isGood: Boolean,
    text: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = if (isGood) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
            contentDescription = null,
            tint = if (isGood) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(18.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
