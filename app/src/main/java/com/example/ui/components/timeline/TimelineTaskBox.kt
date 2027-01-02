package com.example.ui.components.timeline

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.BoxDisplayLevel
import com.example.domain.DateUtils
import com.example.domain.TimelineAxisScale
import com.example.domain.TimelineEngine
import com.example.domain.VisualTaskSegment
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerOffsetDirection
import com.example.model.ScheduledTask
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

sealed interface TimelineDragCommit {
    val task: ScheduledTask

    data class Fixed(
        override val task: ScheduledTask,
        val newStartMinutes: Int,
        val newDurationMinutes: Int
    ) : TimelineDragCommit

    data class PrayerLinked(
        override val task: ScheduledTask,
        val newDirection: PrayerOffsetDirection,
        val newOffsetMinutes: Int,
        val newDurationMinutes: Int
    ) : TimelineDragCommit
}

private enum class ActiveDragMode {
    NONE,
    MOVE,
    RESIZE_START,
    RESIZE_END
}

private fun taskCategoryIcon(task: ScheduledTask): ImageVector {
    return when {
        task.timeType == TaskTimeType.PRAYER_LINKED && task.category == TaskCategory.WORSHIP -> Icons.Rounded.Mosque
        task.category == TaskCategory.WORSHIP -> Icons.Rounded.Mosque
        task.category == TaskCategory.STUDY -> Icons.Rounded.AutoStories
        task.category == TaskCategory.HEALTH -> Icons.Rounded.FitnessCenter
        task.category == TaskCategory.WORK -> Icons.Rounded.Work
        task.category == TaskCategory.FAMILY -> Icons.Rounded.Groups
        task.category == TaskCategory.PERSONAL -> Icons.Rounded.Person
        else -> Icons.Rounded.Schedule
    }
}

private fun computeDragCommit(
    mode: ActiveDragMode,
    task: ScheduledTask,
    segment: VisualTaskSegment,
    prayerAnchor: Int,
    axis: TimelineAxisScale,
    dragPx: Float,
    snapMinutes: Int
): TimelineDragCommit? {
    if (mode == ActiveDragMode.NONE) return null
    val deltaMinutes = axis.deltaPixelsToMinutes(dragPx)
    return if (task.timeType == TaskTimeType.FIXED) {
        val result = when (mode) {
            ActiveDragMode.MOVE -> TimelineEngine.computeFixedMove(
                segment.originalStartMinute,
                segment.originalEndMinute - segment.originalStartMinute,
                deltaMinutes,
                snapMinutes
            )
            ActiveDragMode.RESIZE_START -> TimelineEngine.computeFixedResizeStart(
                segment.originalStartMinute,
                segment.originalEndMinute,
                deltaMinutes,
                snapMinutes
            )
            ActiveDragMode.RESIZE_END -> TimelineEngine.computeFixedResizeEnd(
                segment.originalStartMinute,
                segment.originalEndMinute - segment.originalStartMinute,
                deltaMinutes,
                snapMinutes
            )
            ActiveDragMode.NONE -> return null
        }
        TimelineDragCommit.Fixed(
            task = task,
            newStartMinutes = result.startMinutes,
            newDurationMinutes = result.durationMinutes
        )
    } else if (task.timeType == TaskTimeType.PRAYER_LINKED) {
        val result = when (mode) {
            ActiveDragMode.MOVE -> TimelineEngine.computePrayerLinkedMove(
                task, prayerAnchor, deltaMinutes, snapMinutes
            )
            ActiveDragMode.RESIZE_START -> TimelineEngine.computePrayerLinkedResizeStart(
                task, prayerAnchor, deltaMinutes, snapMinutes
            )
            ActiveDragMode.RESIZE_END -> TimelineEngine.computePrayerLinkedResizeEnd(
                task, prayerAnchor, deltaMinutes, snapMinutes
            )
            ActiveDragMode.NONE -> return null
        }
        TimelineDragCommit.PrayerLinked(
            task = task,
            newDirection = result.offsetDirection,
            newOffsetMinutes = result.offsetMinutes,
            newDurationMinutes = result.durationMinutes
        )
    } else null
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TimelineTaskBox(
    segment: VisualTaskSegment,
    strings: AppStrings,
    palette: TimelinePalette,
    prayerTimes: DayPrayerTimes,
    use12HourFormat: Boolean,
    axis: TimelineAxisScale,
    isHorizontal: Boolean,
    isEditMode: Boolean,
    trackThicknessPx: Float,
    zoomScale: Float,
    snapMinutes: Int,
    onTapTask: (ScheduledTask) -> Unit,
    onToggleComplete: (String) -> Unit,
    onCommitDrag: (TimelineDragCommit) -> Unit,
    modifier: Modifier = Modifier
) {
    val task = segment.resolved.task
    val density = LocalDensity.current
    val haptics = LocalHapticFeedback.current

    // Always-fresh refs so pointerInput lambdas NEVER commit stale closures after zoom/orientation change
    val currentTask by rememberUpdatedState(task)
    val currentSegment by rememberUpdatedState(segment)
    val currentAxis by rememberUpdatedState(axis)
    val currentSnapMinutes by rememberUpdatedState(snapMinutes)
    val currentIsHorizontal by rememberUpdatedState(isHorizontal)
    val currentIsEditMode by rememberUpdatedState(isEditMode)
    val currentOnTapTask by rememberUpdatedState(onTapTask)
    val currentOnToggleComplete by rememberUpdatedState(onToggleComplete)
    val currentOnCommitDrag by rememberUpdatedState(onCommitDrag)

    val prayerAnchor = remember(task.linkedPrayer, prayerTimes) {
        prayerTimes.timeFor(task.linkedPrayer)
    }
    val currentPrayerAnchor by rememberUpdatedState(prayerAnchor)

    var dragMode by remember(segment.segmentKey, isEditMode) { mutableStateOf(ActiveDragMode.NONE) }
    var rawDragPx by remember(segment.segmentKey, isEditMode) { mutableFloatStateOf(0f) }

    // Live preview calculation
    val deltaMinutes = axis.deltaPixelsToMinutes(rawDragPx)
    val previewFixed = if (dragMode != ActiveDragMode.NONE && task.timeType == TaskTimeType.FIXED) {
        when (dragMode) {
            ActiveDragMode.MOVE -> TimelineEngine.computeFixedMove(
                segment.originalStartMinute,
                segment.originalEndMinute - segment.originalStartMinute,
                deltaMinutes,
                snapMinutes
            )
            ActiveDragMode.RESIZE_START -> TimelineEngine.computeFixedResizeStart(
                segment.originalStartMinute,
                segment.originalEndMinute,
                deltaMinutes,
                snapMinutes
            )
            ActiveDragMode.RESIZE_END -> TimelineEngine.computeFixedResizeEnd(
                segment.originalStartMinute,
                segment.originalEndMinute - segment.originalStartMinute,
                deltaMinutes,
                snapMinutes
            )
            ActiveDragMode.NONE -> null
        }
    } else null

    val previewPrayer = if (dragMode != ActiveDragMode.NONE && task.timeType == TaskTimeType.PRAYER_LINKED) {
        when (dragMode) {
            ActiveDragMode.MOVE -> TimelineEngine.computePrayerLinkedMove(
                task, prayerAnchor, deltaMinutes, snapMinutes
            )
            ActiveDragMode.RESIZE_START -> TimelineEngine.computePrayerLinkedResizeStart(
                task, prayerAnchor, deltaMinutes, snapMinutes
            )
            ActiveDragMode.RESIZE_END -> TimelineEngine.computePrayerLinkedResizeEnd(
                task, prayerAnchor, deltaMinutes, snapMinutes
            )
            ActiveDragMode.NONE -> null
        }
    } else null

    val displayStartMin = when {
        previewFixed != null -> previewFixed.startMinutes
        previewPrayer != null -> previewPrayer.previewStartMinutes
        else -> segment.segmentStartMinute
    }
    val displayEndMin = when {
        previewFixed != null -> previewFixed.startMinutes + previewFixed.durationMinutes
        previewPrayer != null -> previewPrayer.previewEndMinutes
        else -> segment.segmentEndMinute
    }

    val startPx = axis.minuteToOffset(displayStartMin.coerceIn(axis.safeStartMinute, axis.safeEndMinute))
    val endPx = axis.minuteToOffset(displayEndMin.coerceIn(axis.safeStartMinute, axis.safeEndMinute))
    val minBoxPx = with(density) { 12.dp.toPx() }
    val boxLengthPx = (endPx - startPx).coerceAtLeast(minBoxPx)

    val laneCount = segment.totalLanes.coerceAtLeast(1)
    val laneGapPx = with(density) { 3.dp.toPx() }
    val laneThicknessPx = ((trackThicknessPx - laneGapPx * (laneCount - 1)) / laneCount).coerceAtLeast(minBoxPx)
    val laneOffsetPx = segment.laneIndex * (laneThicknessPx + laneGapPx)

    val lengthDp = with(density) { boxLengthPx.toDp() }
    val thicknessDp = with(density) { laneThicknessPx.toDp() }

    val metrics = remember(lengthDp.value, thicknessDp.value, zoomScale, isHorizontal) {
        TimelineEngine.computeBoxContentMetrics(
            lengthDp = lengthDp.value,
            thicknessDp = thicknessDp.value,
            zoomScale = zoomScale,
            isHorizontalAxis = isHorizontal
        )
    }

    val isDragging = dragMode != ActiveDragMode.NONE
    val isPrayerLinked = task.timeType == TaskTimeType.PRAYER_LINKED
    val resolvedColors = remember(
        palette,
        isPrayerLinked,
        task.colorHex,
        segment.resolved.isCompleted,
        isDragging,
        segment.isSplitOuter
    ) {
        resolveOpaqueTaskColors(
            palette = palette,
            isPrayerLinked = isPrayerLinked,
            customHex = task.colorHex,
            isCompleted = segment.resolved.isCompleted,
            isDragging = isDragging,
            isSplitOuter = segment.isSplitOuter
        )
    }

    val animatedFill by animateColorAsState(
        targetValue = resolvedColors.fill,
        animationSpec = spring(stiffness = 500f),
        label = "opaqueTimelineBoxFill"
    )
    val animatedBorder by animateColorAsState(
        targetValue = if (isEditMode && !isDragging) {
            resolvedColors.border
        } else {
            resolvedColors.border
        },
        animationSpec = spring(stiffness = 500f),
        label = "opaqueTimelineBoxBorder"
    )

    val timeRangeText = remember(
        segment.originalStartMinute,
        segment.originalEndMinute,
        use12HourFormat,
        strings.isArabic
    ) {
        val s = DateUtils.formatDisplayTime(segment.originalStartMinute, use12HourFormat, strings.isArabic, false)
        val e = DateUtils.formatDisplayTime(segment.originalEndMinute, use12HourFormat, strings.isArabic, true)
        "$s – $e"
    }

    val subtitleText = remember(
        task.timeType,
        task.offsetDirection,
        task.linkedPrayer,
        task.offsetMinutes,
        timeRangeText,
        strings
    ) {
        if (task.timeType == TaskTimeType.PRAYER_LINKED) {
            val dir = if (task.offsetDirection == PrayerOffsetDirection.BEFORE) {
                strings.beforePrayer
            } else {
                strings.afterPrayer
            }
            if (task.offsetMinutes == 0) {
                "$dir ${strings.prayerName(task.linkedPrayer)}"
            } else {
                "$dir ${strings.prayerName(task.linkedPrayer)} · ${task.offsetMinutes}${strings.minutesShort}"
            }
        } else {
            timeRangeText
        }
    }

    val displayTitle = when (metrics.level) {
        BoxDisplayLevel.MINIMAL -> TimelineEngine.shortLabel(task.title, maxChars = 10)
        else -> task.title
    }

    // Resize handles are strictly VISIBLE & ACTIVE only in Edit Mode!
    // Lowered threshold (18.dp) so even 1h tasks in Vertical Fit mode can be resized cleanly.
    val canShowResizeHandles = isEditMode &&
        !segment.isSplitOuter &&
        (boxLengthPx >= with(density) { 18.dp.toPx() })

    val xOffsetPx = if (isHorizontal) startPx else laneOffsetPx
    val yOffsetPx = if (isHorizontal) laneOffsetPx else startPx
    val widthDp = if (isHorizontal) lengthDp else thicknessDp
    val heightDp = if (isHorizontal) thicknessDp else lengthDp
    val cornerRadius = if (heightDp < 28.dp || widthDp < 36.dp) 8.dp else 12.dp

    // Strict mode-dependent click & drag modifier
    val interactionModifier = if (isEditMode) {
        Modifier
            .clickable { currentOnTapTask(currentTask) }
            .pointerInput(segment.segmentKey, isEditMode, isHorizontal) {
                var accumPx = 0f
                var active = false
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        if (!currentIsEditMode) return@detectDragGesturesAfterLongPress
                        active = true
                        accumPx = 0f
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragMode = ActiveDragMode.MOVE
                        rawDragPx = 0f
                    },
                    onDrag = { change, dragAmount ->
                        if (!active) return@detectDragGesturesAfterLongPress
                        change.consume()
                        accumPx += if (currentIsHorizontal) dragAmount.x else dragAmount.y
                        rawDragPx = accumPx
                    },
                    onDragEnd = {
                        if (!active) return@detectDragGesturesAfterLongPress
                        val commit = computeDragCommit(
                            mode = ActiveDragMode.MOVE,
                            task = currentTask,
                            segment = currentSegment,
                            prayerAnchor = currentPrayerAnchor,
                            axis = currentAxis,
                            dragPx = accumPx,
                            snapMinutes = currentSnapMinutes
                        )
                        active = false
                        accumPx = 0f
                        dragMode = ActiveDragMode.NONE
                        rawDragPx = 0f
                        if (commit != null) currentOnCommitDrag(commit)
                    },
                    onDragCancel = {
                        active = false
                        accumPx = 0f
                        dragMode = ActiveDragMode.NONE
                        rawDragPx = 0f
                    }
                )
            }
    } else {
        // Normal Mode: single tap toggles completion, long press opens details, NO drag/resize!
        Modifier.combinedClickable(
            onClick = { currentOnToggleComplete(currentTask.id) },
            onLongClick = {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                currentOnTapTask(currentTask)
            }
        )
    }

    Box(
        modifier = modifier
            .zIndex(if (isDragging) 16f else if (segment.isNestedInner) 4f else 2f)
            .offset {
                IntOffset(x = xOffsetPx.roundToInt(), y = yOffsetPx.roundToInt())
            }
            .width(widthDp)
            .height(heightDp)
            .shadow(
                elevation = if (isDragging) 8.dp else 1.5.dp,
                shape = RoundedCornerShape(cornerRadius),
                ambientColor = Color.Black.copy(alpha = 0.45f),
                spotColor = Color.Black.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(cornerRadius))
            .background(animatedFill)
            .border(
                width = when {
                    isDragging -> 2.dp
                    isEditMode -> 1.5.dp
                    else -> 1.1.dp
                },
                color = if (isDragging) palette.editModeAccent else animatedBorder,
                shape = RoundedCornerShape(cornerRadius)
            )
            .then(interactionModifier)
            .semantics {
                contentDescription = "${task.title} $timeRangeText"
            }
            .testTag("timeline_segment_${segment.segmentKey}")
    ) {
        // Inner responsive content — scaled smoothly with zoom and box dimensions
        val padH = metrics.paddingDp.dp
        val padV = (metrics.paddingDp * 0.55f).coerceIn(2f, 8f).dp
        val catIcon = taskCategoryIcon(task)

        if (!metrics.showTitle) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = if (segment.resolved.isCompleted) Icons.Rounded.Check else catIcon,
                    contentDescription = task.title,
                    tint = resolvedColors.iconTint,
                    modifier = Modifier.size(metrics.iconSizeDp.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = padH, vertical = padV),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (metrics.level == BoxDisplayLevel.FULL || (!isHorizontal && metrics.level == BoxDisplayLevel.COMPACT)) {
                        Icon(
                            imageVector = if (segment.resolved.isCompleted) Icons.Rounded.Check else catIcon,
                            contentDescription = null,
                            tint = if (segment.resolved.isCompleted) {
                                palette.editModeAccent
                            } else {
                                resolvedColors.iconTint
                            },
                            modifier = Modifier.size(metrics.iconSizeDp.dp)
                        )
                    }

                    Text(
                        text = displayTitle,
                        fontSize = metrics.titleFontSizeSp.sp,
                        lineHeight = (metrics.titleFontSizeSp + 2f).sp,
                        fontWeight = FontWeight.Bold,
                        color = resolvedColors.textPrimary,
                        textDecoration = if (segment.resolved.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = metrics.maxTitleLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (segment.isSplitOuter && metrics.level == BoxDisplayLevel.FULL) {
                        Surface(
                            color = resolvedColors.badgeBg,
                            shape = RoundedCornerShape(5.dp)
                        ) {
                            Text(
                                text = "${segment.segmentIndex + 1}/${segment.segmentCount}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = resolvedColors.textPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                if (metrics.showTimeRange) {
                    Text(
                        text = subtitleText,
                        fontFamily = if (isPrayerLinked) null else JetBrainsMonoFontFamily,
                        fontSize = metrics.metaFontSizeSp.sp,
                        lineHeight = (metrics.metaFontSizeSp + 2f).sp,
                        color = resolvedColors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 1.dp)
                    )
                }

                if (metrics.showDurationOrOffset && isPrayerLinked) {
                    Text(
                        text = timeRangeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = (metrics.metaFontSizeSp - 0.8f).coerceAtLeast(8.5f).sp,
                        color = resolvedColors.textSecondary.copy(alpha = 0.82f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Start & End Resize Handles — strictly Edit Mode ONLY, aligned to the TRUE time axis!
        if (canShowResizeHandles) {
            val handleThickness = if (isHorizontal) {
                14.dp.coerceAtMost(widthDp * 0.34f)
            } else {
                12.dp.coerceAtMost(heightDp * 0.36f)
            }
            val handleColor = palette.editModeAccent

            if (isHorizontal) {
                // START (left edge in deterministic LTR time space)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(handleThickness)
                        .pointerInput(segment.segmentKey, isEditMode, isHorizontal) {
                            var accumPx = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accumPx = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_START
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumPx += dragAmount.x
                                    rawDragPx = accumPx
                                },
                                onDragEnd = {
                                    val commit = computeDragCommit(
                                        mode = ActiveDragMode.RESIZE_START,
                                        task = currentTask,
                                        segment = currentSegment,
                                        prayerAnchor = currentPrayerAnchor,
                                        axis = currentAxis,
                                        dragPx = accumPx,
                                        snapMinutes = currentSnapMinutes
                                    )
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                    if (commit != null) currentOnCommitDrag(commit)
                                },
                                onDragCancel = {
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_start_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(18.dp.coerceAtMost(heightDp * 0.52f))
                            .clip(CircleShape)
                            .background(handleColor)
                    )
                }

                // END (right edge in deterministic LTR time space)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(handleThickness)
                        .pointerInput(segment.segmentKey, isEditMode, isHorizontal) {
                            var accumPx = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accumPx = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_END
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumPx += dragAmount.x
                                    rawDragPx = accumPx
                                },
                                onDragEnd = {
                                    val commit = computeDragCommit(
                                        mode = ActiveDragMode.RESIZE_END,
                                        task = currentTask,
                                        segment = currentSegment,
                                        prayerAnchor = currentPrayerAnchor,
                                        axis = currentAxis,
                                        dragPx = accumPx,
                                        snapMinutes = currentSnapMinutes
                                    )
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                    if (commit != null) currentOnCommitDrag(commit)
                                },
                                onDragCancel = {
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_end_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.5.dp)
                            .height(18.dp.coerceAtMost(heightDp * 0.52f))
                            .clip(CircleShape)
                            .background(handleColor)
                    )
                }
            } else {
                // VERTICAL orientation: START = TOP edge, END = BOTTOM edge!
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(handleThickness)
                        .pointerInput(segment.segmentKey, isEditMode, isHorizontal) {
                            var accumPx = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accumPx = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_START
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumPx += dragAmount.y
                                    rawDragPx = accumPx
                                },
                                onDragEnd = {
                                    val commit = computeDragCommit(
                                        mode = ActiveDragMode.RESIZE_START,
                                        task = currentTask,
                                        segment = currentSegment,
                                        prayerAnchor = currentPrayerAnchor,
                                        axis = currentAxis,
                                        dragPx = accumPx,
                                        snapMinutes = currentSnapMinutes
                                    )
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                    if (commit != null) currentOnCommitDrag(commit)
                                },
                                onDragCancel = {
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_start_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .height(3.5.dp)
                            .width(22.dp.coerceAtMost(widthDp * 0.48f))
                            .clip(CircleShape)
                            .background(handleColor)
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(handleThickness)
                        .pointerInput(segment.segmentKey, isEditMode, isHorizontal) {
                            var accumPx = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accumPx = 0f
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_END
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumPx += dragAmount.y
                                    rawDragPx = accumPx
                                },
                                onDragEnd = {
                                    val commit = computeDragCommit(
                                        mode = ActiveDragMode.RESIZE_END,
                                        task = currentTask,
                                        segment = currentSegment,
                                        prayerAnchor = currentPrayerAnchor,
                                        axis = currentAxis,
                                        dragPx = accumPx,
                                        snapMinutes = currentSnapMinutes
                                    )
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                    if (commit != null) currentOnCommitDrag(commit)
                                },
                                onDragCancel = {
                                    accumPx = 0f
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_end_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .height(3.5.dp)
                            .width(22.dp.coerceAtMost(widthDp * 0.48f))
                            .clip(CircleShape)
                            .background(handleColor)
                    )
                }
            }
        }
    }

    // Live Drag Tooltip Badge floating cleanly above active drag
    if (isDragging) {
        val tooltipText = when {
            previewFixed != null -> {
                val s = DateUtils.formatDisplayTime(previewFixed.startMinutes, use12HourFormat, strings.isArabic, false)
                val e = DateUtils.formatDisplayTime(previewFixed.startMinutes + previewFixed.durationMinutes, use12HourFormat, strings.isArabic, true)
                "$s – $e · ${DateUtils.formatDuration(previewFixed.durationMinutes, strings.isArabic)}"
            }
            previewPrayer != null -> {
                val dir = if (previewPrayer.offsetDirection == PrayerOffsetDirection.BEFORE) {
                    strings.beforePrayer
                } else {
                    strings.afterPrayer
                }
                val s = DateUtils.formatDisplayTime(previewPrayer.previewStartMinutes, use12HourFormat, strings.isArabic, false)
                val e = DateUtils.formatDisplayTime(previewPrayer.previewEndMinutes, use12HourFormat, strings.isArabic, true)
                "$dir ${strings.prayerName(task.linkedPrayer)} ${previewPrayer.offsetMinutes}${strings.minutesShort} ($s–$e)"
            }
            else -> timeRangeText
        }

        Surface(
            color = palette.toolbarActiveBg,
            contentColor = palette.toolbarActiveText,
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 6.dp,
            modifier = Modifier
                .zIndex(24f)
                .border(1.dp, palette.editModeAccent, RoundedCornerShape(8.dp))
                .offset {
                    IntOffset(
                        x = if (isHorizontal) startPx.coerceAtLeast(0f).roundToInt() else xOffsetPx.roundToInt(),
                        y = (yOffsetPx.roundToInt() - 32.dp.roundToPx()).coerceAtLeast(0)
                    )
                }
                .testTag("timeline_drag_tooltip")
        ) {
            Text(
                text = tooltipText,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
            )
        }
    }
}
