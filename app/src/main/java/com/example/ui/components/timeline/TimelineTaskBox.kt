package com.example.ui.components.timeline

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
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
import com.example.domain.DateUtils
import com.example.domain.TimelineAxisScale
import com.example.domain.TimelineEngine
import com.example.domain.VisualTaskSegment
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerOffsetDirection
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType
import com.example.ui.components.categoryColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.parseHexColor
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

@Composable
fun TimelineTaskBox(
    segment: VisualTaskSegment,
    strings: AppStrings,
    prayerTimes: DayPrayerTimes,
    use12HourFormat: Boolean,
    axis: TimelineAxisScale,
    isHorizontal: Boolean,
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
    val accent = parseHexColor(task.colorHex, categoryColor(task.category))

    var dragMode by remember(segment.segmentKey) { mutableStateOf(ActiveDragMode.NONE) }
    var rawDragPx by remember(segment.segmentKey) { mutableFloatStateOf(0f) }

    val prayerAnchor = remember(task.linkedPrayer, prayerTimes) {
        prayerTimes.timeFor(task.linkedPrayer)
    }

    // Compute live preview interval while dragging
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
    val minBoxPx = with(density) { 10.dp.toPx() }
    val boxLengthPx = (endPx - startPx).coerceAtLeast(minBoxPx)

    val laneCount = segment.totalLanes.coerceAtLeast(1)
    val laneGapPx = with(density) { 2.dp.toPx() }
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
    val bgColor by animateColorAsState(
        targetValue = when {
            isDragging -> accent.copy(alpha = 0.28f)
            segment.resolved.isCompleted -> accent.copy(alpha = 0.12f)
            else -> accent.copy(alpha = 0.18f)
        },
        animationSpec = spring(stiffness = 500f),
        label = "timelineBoxBg"
    )
    val borderColor = when {
        isDragging -> accent
        segment.isSplitOuter -> accent.copy(alpha = 0.90f)
        segment.resolved.isCompleted -> accent.copy(alpha = 0.45f)
        else -> accent.copy(alpha = 0.72f)
    }

    val timeRangeText = remember(
        segment.originalStartMinute,
        segment.originalEndMinute,
        use12HourFormat,
        strings.isArabic
    ) {
        val s = DateUtils.formatDisplayTime(segment.originalStartMinute, use12HourFormat, strings.isArabic, false)
        val e = DateUtils.formatDisplayTime(segment.originalEndMinute, use12HourFormat, strings.isArabic, true)
        "$s–$e"
    }

    val displayTitle = if (metrics.level == com.example.domain.BoxDisplayLevel.MINIMAL) {
        TimelineEngine.shortLabel(task.title, maxChars = 10)
    } else {
        task.title
    }

    fun finishDrag() {
        val currentMode = dragMode
        if (currentMode == ActiveDragMode.NONE) return
        val commit: TimelineDragCommit? = when {
            previewFixed != null -> TimelineDragCommit.Fixed(
                task = task,
                newStartMinutes = previewFixed.startMinutes,
                newDurationMinutes = previewFixed.durationMinutes
            )
            previewPrayer != null -> TimelineDragCommit.PrayerLinked(
                task = task,
                newDirection = previewPrayer.offsetDirection,
                newOffsetMinutes = previewPrayer.offsetMinutes,
                newDurationMinutes = previewPrayer.durationMinutes
            )
            else -> null
        }
        dragMode = ActiveDragMode.NONE
        rawDragPx = 0f
        if (commit != null) {
            onCommitDrag(commit)
        }
    }

    val canShowResizeHandles = !segment.isSplitOuter &&
        (boxLengthPx >= with(density) { 36.dp.toPx() })

    val xOffsetPx = if (isHorizontal) startPx else laneOffsetPx
    val yOffsetPx = if (isHorizontal) laneOffsetPx else startPx
    val widthDp = if (isHorizontal) lengthDp else thicknessDp
    val heightDp = if (isHorizontal) thicknessDp else lengthDp

    // Main Task Box Container
    Box(
        modifier = modifier
            .zIndex(if (isDragging) 12f else if (segment.isNestedInner) 3f else 1f)
            .offset {
                IntOffset(x = xOffsetPx.roundToInt(), y = yOffsetPx.roundToInt())
            }
            .width(widthDp)
            .height(heightDp)
            .then(if (isDragging) Modifier.shadow(6.dp, RoundedCornerShape(10.dp)) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                width = if (isDragging) 2.dp else if (segment.isSplitOuter) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(10.dp)
            )
            .clickable { onTapTask(task) }
            .pointerInput(segment.segmentKey, snapMinutes, axis.pixelsPerMinute, isHorizontal) {
                detectDragGesturesAfterLongPress(
                    onDragStart = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        dragMode = ActiveDragMode.MOVE
                        rawDragPx = 0f
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        rawDragPx += if (isHorizontal) dragAmount.x else dragAmount.y
                    },
                    onDragEnd = { finishDrag() },
                    onDragCancel = {
                        dragMode = ActiveDragMode.NONE
                        rawDragPx = 0f
                    }
                )
            }
            .semantics {
                contentDescription = "${task.title} $timeRangeText"
            }
            .testTag("timeline_segment_${segment.segmentKey}")
    ) {
        // Accent edge bar
        if (isHorizontal) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .fillMaxWidth()
                    .height(3.dp)
                    .background(accent)
            )
        } else {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(3.5.dp)
                    .background(accent)
            )
        }

        // Inner responsive content
        val pad = metrics.paddingDp.dp
        if (!metrics.showTitle) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = if (task.timeType == TaskTimeType.PRAYER_LINKED) {
                        Icons.Rounded.Mosque
                    } else {
                        Icons.Rounded.Schedule
                    },
                    contentDescription = task.title,
                    tint = accent,
                    modifier = Modifier.size(metrics.iconSizeDp.dp)
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = pad, vertical = pad.coerceAtMost(6.dp)),
                verticalArrangement = Arrangement.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (metrics.showCheckbox) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(
                                    if (segment.resolved.isCompleted) accent else Color.Transparent
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = accent,
                                    shape = CircleShape
                                )
                                .clickable { onToggleComplete(task.id) }
                                .testTag("timeline_check_${segment.segmentKey}")
                        ) {
                            if (segment.resolved.isCompleted) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(11.dp)
                                )
                            }
                        }
                    } else if (task.timeType == TaskTimeType.PRAYER_LINKED) {
                        Icon(
                            imageVector = Icons.Rounded.Mosque,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(metrics.iconSizeDp.dp.coerceAtMost(13.dp))
                        )
                    }

                    Text(
                        text = displayTitle,
                        fontSize = metrics.titleFontSizeSp.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (segment.resolved.isCompleted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        textDecoration = if (segment.resolved.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = metrics.maxTitleLines,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )

                    if (segment.isSplitOuter && metrics.level == com.example.domain.BoxDisplayLevel.FULL) {
                        Surface(
                            color = accent.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "${segment.segmentIndex + 1}/${segment.segmentCount}",
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 3.dp, vertical = 1.dp)
                            )
                        }
                    }
                }

                if (metrics.showTimeRange) {
                    Text(
                        text = timeRangeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = metrics.metaFontSizeSp.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Clip
                    )
                }

                if (metrics.showDurationOrOffset) {
                    val detailLabel = if (task.timeType == TaskTimeType.PRAYER_LINKED) {
                        val dir = if (task.offsetDirection == PrayerOffsetDirection.BEFORE) {
                            strings.beforePrayer
                        } else {
                            strings.afterPrayer
                        }
                        "$dir ${strings.prayerName(task.linkedPrayer)} · ${task.offsetMinutes}${strings.minutesShort}"
                    } else {
                        DateUtils.formatDuration(task.durationMinutes, strings.isArabic)
                    }
                    Text(
                        text = detailLabel,
                        fontSize = (metrics.metaFontSizeSp - 0.5f).coerceAtLeast(9f).sp,
                        fontWeight = FontWeight.Medium,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Start & End Resize Handles (only when box is large enough & not split outer)
        if (canShowResizeHandles) {
            val handleThickness = 14.dp
            if (isHorizontal) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .fillMaxHeight()
                        .width(handleThickness)
                        .pointerInput(segment.segmentKey, snapMinutes, axis.pixelsPerMinute) {
                            detectDragGestures(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_START
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawDragPx += dragAmount.x
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = {
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_start_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.65f))
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .fillMaxHeight()
                        .width(handleThickness)
                        .pointerInput(segment.segmentKey, snapMinutes, axis.pixelsPerMinute) {
                            detectDragGestures(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_END
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawDragPx += dragAmount.x
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = {
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_end_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(16.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.65f))
                    )
                }
            } else {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .height(handleThickness)
                        .pointerInput(segment.segmentKey, snapMinutes, axis.pixelsPerMinute) {
                            detectDragGestures(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_START
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawDragPx += dragAmount.y
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = {
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_start_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(18.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.65f))
                    )
                }

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .height(handleThickness)
                        .pointerInput(segment.segmentKey, snapMinutes, axis.pixelsPerMinute) {
                            detectDragGestures(
                                onDragStart = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    dragMode = ActiveDragMode.RESIZE_END
                                    rawDragPx = 0f
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    rawDragPx += dragAmount.y
                                },
                                onDragEnd = { finishDrag() },
                                onDragCancel = {
                                    dragMode = ActiveDragMode.NONE
                                    rawDragPx = 0f
                                }
                            )
                        }
                        .testTag("timeline_resize_end_${segment.segmentKey}")
                ) {
                    Box(
                        modifier = Modifier
                            .height(3.dp)
                            .width(18.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.65f))
                    )
                }
            }
        }
    }

    // Live Drag Tooltip Badge (floating above active drag)
    if (isDragging) {
        val tooltipText = when {
            previewFixed != null -> {
                val s = DateUtils.formatDisplayTime(previewFixed.startMinutes, use12HourFormat, strings.isArabic, false)
                val e = DateUtils.formatDisplayTime(previewFixed.startMinutes + previewFixed.durationMinutes, use12HourFormat, strings.isArabic, true)
                "$s–$e · ${DateUtils.formatDuration(previewFixed.durationMinutes, strings.isArabic)}"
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
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shape = RoundedCornerShape(8.dp),
            shadowElevation = 4.dp,
            modifier = Modifier
                .zIndex(20f)
                .offset {
                    IntOffset(
                        x = if (isHorizontal) startPx.roundToInt() else (xOffsetPx + 8f).roundToInt(),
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
