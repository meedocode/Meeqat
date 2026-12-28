package com.example.ui.screens.goals

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.GoalsCalculator
import com.example.model.ChatMessageRole
import com.example.model.GoalChatMessage
import com.example.model.GoalCreationStage
import com.example.model.GoalWithDetails
import com.example.ui.theme.JetBrainsMonoFontFamily

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GoalCoachChatScreen(
    goalDetails: GoalWithDetails?,
    messages: List<GoalChatMessage>,
    draftText: String,
    isSending: Boolean,
    activeModelName: String?,
    errorMessage: String?,
    readyForApproval: Boolean,
    hasApiKey: Boolean,
    isArabic: Boolean,
    onBack: () -> Unit,
    onDraftChange: (String) -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onOpenAiSettings: () -> Unit,
    onUpdateConfig: (Int, Int) -> Unit,
    onApplyStarterPrompt: (Int, Int) -> Unit,
    onJumpToStage: (GoalCreationStage) -> Unit,
    onApprove: (Boolean, Boolean) -> Unit,
    onEditManually: () -> Unit
) {
    BackHandler(onBack = onBack)

    val session = goalDetails?.latestSession
    val currentStage = session?.currentStage ?: GoalCreationStage.COLLECT_GOALS
    val completedStagesSet = remember(goalDetails?.stages) {
        goalDetails?.stages?.filter { it.isCompleted }?.map { it.stage }?.toSet().orEmpty()
    }
    val creationPercent = goalDetails?.creationProgressPercent ?: currentStage.progressPercent
    val targetYear = session?.targetYear ?: goalDetails?.goal?.targetYear ?: 2026
    val dailyMinutes = session?.dailyMinutesAvailable ?: goalDetails?.goal?.dailyMinutesAvailable ?: 60
    val collectedGoals = session?.collectedGoals.orEmpty()

    var showConfigDialog by remember { mutableStateOf(false) }
    var showApprovalDialog by remember { mutableStateOf(false) }
    var showCollectedGoals by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()
    var lastMessageCount by remember { mutableIntStateOf(0) }

    LaunchedEffect(messages.size, isSending) {
        if (messages.size > lastMessageCount || isSending) {
            val targetIdx = (messages.size + if (isSending) 1 else 0) - 1
            if (targetIdx >= 0) {
                listState.animateScrollToItem(targetIdx)
            }
        }
        lastMessageCount = messages.size
    }

    val hasApprovableDraft = readyForApproval ||
        currentStage == GoalCreationStage.REVIEW_AND_APPROVE ||
        (goalDetails?.goal?.title?.isNotBlank() == true &&
            goalDetails.goal.title != "هدف جديد" &&
            goalDetails.goal.title != "New Goal" &&
            goalDetails.rules.isNotEmpty())

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding()
    ) {
        // Top App Bar (zero extra windowInsets because parent Scaffold already applies systemBars)
        TopAppBar(
            windowInsets = WindowInsets(0, 0, 0, 0),
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            navigationIcon = {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("coach_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back"
                    )
                }
            },
            title = {
                Column {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isArabic) "مدرب أهدافي الذكي" else "Smart Goal Coach",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val timeLabel = if (isArabic) {
                        GoalsCalculator.formatDailyTimeAr(dailyMinutes)
                    } else {
                        GoalsCalculator.formatDailyTimeEn(dailyMinutes)
                    }
                    val modelSuffix = if (!activeModelName.isNullOrBlank() && isSending) {
                        " • $activeModelName"
                    } else {
                        ""
                    }
                    Text(
                        text = if (isArabic) {
                            "عام $targetYear • $timeLabel يومياً$modelSuffix"
                        } else {
                            "Year $targetYear • $timeLabel/day$modelSuffix"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            actions = {
                IconButton(
                    onClick = { showConfigDialog = true },
                    modifier = Modifier.testTag("coach_config_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = if (isArabic) "تعديل السنة والوقت اليومي" else "Edit year & daily time"
                    )
                }
                IconButton(
                    onClick = onEditManually,
                    modifier = Modifier.testTag("coach_manual_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = if (isArabic) "تعديل الخطة يدوياً" else "Edit plan manually"
                    )
                }
            }
        )

        // 8-Stage Creation Progress Tracker
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 1.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = currentStage.progressBannerText(isArabic),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            text = "$creationPercent%",
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }

                LinearProgressIndicator(
                    progress = { (creationPercent / 100f).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                )

                // Tappable stage pills
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    GoalCreationStage.entries.forEach { stage ->
                        val isCompleted = stage in completedStagesSet
                        val isCurrent = stage == currentStage
                        val bgColor = when {
                            isCurrent -> MaterialTheme.colorScheme.secondaryContainer
                            isCompleted -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        }
                        val fgColor = when {
                            isCurrent -> MaterialTheme.colorScheme.onSecondaryContainer
                            isCompleted -> MaterialTheme.colorScheme.onPrimaryContainer
                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                        }
                        Surface(
                            color = bgColor,
                            shape = RoundedCornerShape(10.dp),
                            border = if (isCurrent) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                            } else null,
                            modifier = Modifier
                                .testTag("coach_stage_pill_${stage.stepNumber}")
                                .clickable(enabled = !isSending) { onJumpToStage(stage) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                } else {
                                    Text(
                                        text = "${stage.stepNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        color = fgColor
                                    )
                                }
                                Text(
                                    text = "${stage.shortTitle(isArabic)} (${stage.progressPercent}%)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                    color = fgColor,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // Expandable collected goals list when available
                if (collectedGoals.isNotEmpty()) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showCollectedGoals = !showCollectedGoals }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isArabic) {
                                        "الأهداف المجموعة (${collectedGoals.size})"
                                    } else {
                                        "Collected Goals (${collectedGoals.size})"
                                    },
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Icon(
                                    imageVector = if (showCollectedGoals) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            AnimatedVisibility(visible = showCollectedGoals) {
                                Column(
                                    modifier = Modifier.padding(top = 6.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    collectedGoals.forEachIndexed { idx, item ->
                                        Text(
                                            text = "${idx + 1}. $item",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

        // Missing Gemini API Key Banner
        AnimatedVisibility(
            visible = !hasApiKey,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "أضف مفتاح Gemini API لتشغيل المدرب" else "Add a Gemini API key to start coaching",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (isArabic) {
                                "يُحفظ المفتاح مشفّراً على هاتفك فقط ليعمل الـ APK مباشرة عند مشاركته."
                            } else {
                                "Stored encrypted on your device so shared APKs work directly."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = onOpenAiSettings,
                        modifier = Modifier.testTag("coach_open_key_settings_button")
                    ) {
                        Text(if (isArabic) "إعداد المفتاح" else "Set Key")
                    }
                }
            }
        }

        // Error / Offline Banner
        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                        )
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = onDismissError,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("coach_dismiss_error_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = if (isArabic) "إخفاء الخطأ" else "Dismiss error",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = onRetry,
                            modifier = Modifier.testTag("coach_retry_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(if (isArabic) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
            }
        }

        // Chat Messages Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.isEmpty()) {
                    item {
                        EmptyCoachCard(
                            targetYear = targetYear,
                            dailyMinutes = dailyMinutes,
                            isArabic = isArabic,
                            onApplyTemplate = { onApplyStarterPrompt(targetYear, dailyMinutes) }
                        )
                    }
                }

                items(items = messages, key = { it.id }) { msg ->
                    ChatMessageBubble(
                        message = msg,
                        isArabic = isArabic
                    )
                }

                if (isSending) {
                    item(key = "coach_loading_row") {
                        CoachThinkingRow(
                            isArabic = isArabic,
                            activeModelName = activeModelName,
                            onStop = onStop
                        )
                    }
                }
            }
        }

        // Ready for Approval Banner
        AnimatedVisibility(
            visible = hasApprovableDraft && !isSending,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isArabic) "مسودة خطتك جاهزة للاعتماد" else "Your plan draft is ready",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Text(
                            text = if (isArabic) {
                                "راجع تفاصيل الهدف وقواعد إذا... فإن والخطوة الأولى قبل الحفظ."
                            } else {
                                "Review your goal, If-Then rules, and first step before approving."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                        )
                    }
                    Button(
                        onClick = { showApprovalDialog = true },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier.testTag("coach_review_approve_button")
                    ) {
                        Text(if (isArabic) "اعتماد" else "Approve")
                    }
                }
            }
        }

        // Composer Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 2.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 680.dp)
                        .align(Alignment.CenterHorizontally)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = onDraftChange,
                        placeholder = {
                            Text(
                                text = if (isArabic) {
                                    "اكتب إجابتك هنا... (تُحفظ المسودة تلقائياً)"
                                } else {
                                    "Write your reply... (auto-saved)"
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        },
                        maxLines = 5,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences
                        ),
                        shape = RoundedCornerShape(22.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("coach_message_input")
                    )

                    if (isSending) {
                        IconButton(
                            onClick = onStop,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("coach_stop_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Stop,
                                contentDescription = if (isArabic) "إيقاف التوليد" else "Stop generation"
                            )
                        }
                    } else {
                        val canSend = draftText.isNotBlank()
                        IconButton(
                            onClick = onSend,
                            enabled = canSend,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                                disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("coach_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Send,
                                contentDescription = if (isArabic) "إرسال" else "Send"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showConfigDialog) {
        CoachConfigDialog(
            initialYear = targetYear,
            initialMinutes = dailyMinutes,
            isArabic = isArabic,
            onDismiss = { showConfigDialog = false },
            onSaveOnly = { year, mins ->
                onUpdateConfig(year, mins)
                showConfigDialog = false
            },
            onApplyStarter = { year, mins ->
                onApplyStarterPrompt(year, mins)
                showConfigDialog = false
            }
        )
    }

    if (showApprovalDialog && goalDetails != null) {
        ApproveGoalDialog(
            details = goalDetails,
            collectedGoals = collectedGoals,
            isArabic = isArabic,
            onDismiss = { showApprovalDialog = false },
            onEditManually = {
                showApprovalDialog = false
                onEditManually()
            },
            onApprove = { setAsPrimary, saveOthers ->
                showApprovalDialog = false
                onApprove(setAsPrimary, saveOthers)
            }
        )
    }
}

@Composable
private fun EmptyCoachCard(
    targetYear: Int,
    dailyMinutes: Int,
    isArabic: Boolean,
    onApplyTemplate: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text(
                    text = if (isArabic) "ابدأ جلستك الواقعية" else "Start your realistic session",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = GoalsCalculator.buildStarterCoachPrompt(targetYear, dailyMinutes, isArabic),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onApplyTemplate,
                modifier = Modifier.testTag("coach_apply_starter_button")
            ) {
                Text(if (isArabic) "استخدام النص الافتراضي في مربع الكتابة" else "Fill starter prompt")
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: GoalChatMessage,
    isArabic: Boolean
) {
    val isUser = message.role == ChatMessageRole.USER
    val rowArrangement = if (isUser) Arrangement.End else Arrangement.Start
    val bubbleColor = if (isUser) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.surface
    }
    val textColor = if (isUser) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val border = if (isUser) {
        null
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.22f))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = rowArrangement
    ) {
        Surface(
            color = bubbleColor,
            border = border,
            shape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 18.dp,
                bottomStart = if (isUser) 18.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 18.dp
            ),
            shadowElevation = if (isUser) 1.dp else 0.dp,
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (!isUser) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isArabic) {
                                "المدرب • ${message.stage.shortTitle(true)}"
                            } else {
                                "Coach • ${message.stage.shortTitle(false)}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor
                )
            }
        }
    }
}

@Composable
private fun CoachThinkingRow(
    isArabic: Boolean,
    activeModelName: String?,
    onStop: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = if (isArabic) "المدرب يراجع إجابتك..." else "Coach is reviewing your reply...",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (!activeModelName.isNullOrBlank()) {
                        Text(
                            text = activeModelName,
                            style = MaterialTheme.typography.labelSmall,
                            fontFamily = JetBrainsMonoFontFamily,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                TextButton(
                    onClick = onStop,
                    modifier = Modifier.testTag("coach_thinking_stop_button")
                ) {
                    Text(if (isArabic) "إيقاف" else "Stop")
                }
            }
        }
    }
}

@Composable
private fun CoachConfigDialog(
    initialYear: Int,
    initialMinutes: Int,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onSaveOnly: (Int, Int) -> Unit,
    onApplyStarter: (Int, Int) -> Unit
) {
    var year by remember { mutableIntStateOf(initialYear) }
    var minutes by remember { mutableIntStateOf(initialMinutes) }
    val minuteChoices = listOf(30, 45, 60, 90, 120)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "إعدادات الجلسة" else "Session Settings",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Year selector
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isArabic) "السنة المستهدفة" else "Target Year",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(onClick = { year = (year - 1).coerceAtLeast(2024) }) {
                            Text("-")
                        }
                        Text(
                            text = "$year",
                            style = MaterialTheme.typography.titleLarge,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        OutlinedButton(onClick = { year = (year + 1).coerceAtMost(2050) }) {
                            Text("+")
                        }
                    }
                }

                // Daily available time
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = if (isArabic) "الوقت المتاح يومياً" else "Daily available time",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        minuteChoices.forEach { m ->
                            FilterChip(
                                selected = minutes == m,
                                onClick = { minutes = m },
                                label = {
                                    Text(
                                        text = if (isArabic) {
                                            GoalsCalculator.formatDailyTimeAr(m)
                                        } else {
                                            GoalsCalculator.formatDailyTimeEn(m)
                                        }
                                    )
                                }
                            )
                        }
                    }
                }

                OutlinedButton(
                    onClick = { onApplyStarter(year, minutes) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isArabic) {
                            "استخدام النص الافتراضي بهذه الإعدادات"
                        } else {
                            "Apply default starter prompt"
                        }
                    )
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        },
        confirmButton = {
            Button(onClick = { onSaveOnly(year, minutes) }) {
                Text(if (isArabic) "حفظ الإعدادات" else "Save")
            }
        }
    )
}

@Composable
private fun ApproveGoalDialog(
    details: GoalWithDetails,
    collectedGoals: List<String>,
    isArabic: Boolean,
    onDismiss: () -> Unit,
    onEditManually: () -> Unit,
    onApprove: (Boolean, Boolean) -> Unit
) {
    var setAsPrimary by remember { mutableStateOf(true) }
    val secondaryCount = remember(collectedGoals, details.goal.title) {
        collectedGoals.count {
            it.isNotBlank() && !it.equals(details.goal.title, ignoreCase = true)
        }
    }
    var saveOthers by remember { mutableStateOf(secondaryCount > 0) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (isArabic) "مراجعة واعتماد الهدف" else "Review & Approve Goal",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = details.goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                if (details.goal.desiredOutcome.isNotBlank()) {
                    SummaryItem(
                        label = if (isArabic) "النتيجة المطلوبة" else "Desired Outcome",
                        value = details.goal.desiredOutcome
                    )
                }
                if (!details.goal.targetDateIso.isNullOrBlank()) {
                    SummaryItem(
                        label = if (isArabic) "الموعد المستهدف" else "Target Date",
                        value = details.goal.targetDateIso
                    )
                }
                val firstStep = details.plan?.firstStep20Min.orEmpty()
                if (firstStep.isNotBlank()) {
                    SummaryItem(
                        label = if (isArabic) "أول خطوة (20 دقيقة)" else "First Step (20 min)",
                        value = firstStep
                    )
                }
                if (details.rules.isNotEmpty()) {
                    SummaryItem(
                        label = if (isArabic) {
                            "قواعد إذا... فإن (${details.rules.size})"
                        } else {
                            "If-Then Rules (${details.rules.size})"
                        },
                        value = details.rules.joinToString("\n") {
                            if (isArabic) "• إذا ${it.triggerCondition} ← ${it.actionBehavior}"
                            else "• If ${it.triggerCondition} → ${it.actionBehavior}"
                        }
                    )
                }

                HorizontalDivider()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isArabic) "تعيين كهدف رئيسي حالي" else "Set as primary goal",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = setAsPrimary,
                        onCheckedChange = { setAsPrimary = it }
                    )
                }

                if (secondaryCount > 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isArabic) {
                                "حفظ بقية الأهداف ($secondaryCount) كمؤجلة/ثانوية"
                            } else {
                                "Save other goals ($secondaryCount) as secondary"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = saveOthers,
                            onCheckedChange = { saveOthers = it }
                        )
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onEditManually) {
                    Text(if (isArabic) "تعديل يدوياً" else "Edit")
                }
                TextButton(onClick = onDismiss) {
                    Text(if (isArabic) "إلغاء" else "Cancel")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApprove(setAsPrimary, saveOthers && secondaryCount > 0) },
                modifier = Modifier.testTag("coach_confirm_approve_button")
            ) {
                Text(if (isArabic) "اعتماد وحفظ" else "Approve & Save")
            }
        }
    )
}

@Composable
private fun SummaryItem(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.secondary
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
