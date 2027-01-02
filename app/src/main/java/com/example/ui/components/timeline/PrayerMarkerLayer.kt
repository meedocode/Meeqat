package com.example.ui.components.timeline

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.DateUtils
import com.example.domain.PrayerLabelLayout
import com.example.domain.TimelineAxisScale
import com.example.domain.TimelineEngine
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Shared layout helper so DualTrackTimelineView's pinned track header rail
 * and PrayerMarkerLayer agree on exact header band height & staggered tiers.
 */
fun computePrayerLabelPlan(
    prayerTimes: DayPrayerTimes,
    axis: TimelineAxisScale,
    labelSpanPx: Float,
    labelGapPx: Float,
    maxTiers: Int = 2
): Pair<List<Pair<PrayerKey, Int>>, Map<String, PrayerLabelLayout>> {
    val visible = PrayerKey.entries.mapNotNull { key ->
        val min = prayerTimes.timeFor(key)
        if (min in axis.safeStartMinute..axis.safeEndMinute) key to min else null
    }
    val rawItems = visible.map { (key, min) -> key.name to axis.minuteToOffset(min) }
    val layoutMap = TimelineEngine.layoutPrayerLabels(
        items = rawItems,
        totalSpanPx = axis.totalPixels,
        labelSpanPx = labelSpanPx,
        labelGapPx = labelGapPx,
        maxTiers = maxTiers
    ).associateBy { it.key }
    return visible to layoutMap
}

/**
 * Independent Prayer Markers Layer (Horizontal orientation):
 * - Calm borderless gold **name + time** above each pin head (NO card clutter!).
 * - When prayers are close in time, labels stagger smoothly across 2 vertical tiers
 *   while every pin head & dashed line stay locked strictly to the EXACT true prayer time.
 * - Gold teardrop **pin head** sits directly BELOW the label at the TOP (START) of the
 *   dashed vertical line — NOT in the middle of the tracks.
 * - Thin subtle dashed gold line spans across Track 1, central axis, and Track 2.
 * - Obligatory pin head IS the completion Checkbox (48.dp touch target).
 * - Tapping the name/time label or dashed line opens info WITHOUT toggling completion.
 */
@Composable
fun HorizontalPrayerMarkerLayer(
    strings: AppStrings,
    palette: TimelinePalette,
    visiblePrayers: List<Pair<PrayerKey, Int>>,
    labelLayouts: Map<String, PrayerLabelLayout>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    use12HourFormat: Boolean,
    axis: TimelineAxisScale,
    headerHeightPx: Float,
    totalHeightPx: Float,
    onTogglePrayer: (PrayerKey) -> Unit,
    onShowPrayerInfo: (PrayerKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pinWidthPx = with(density) { 22.dp.toPx() }
    val pinHeightPx = with(density) { 28.dp.toPx() }
    val pinTipY = headerHeightPx
    val pinTopY = pinTipY - pinHeightPx
    val labelWidthDp = 46.dp
    val labelWidthPx = with(density) { labelWidthDp.toPx() }
    val tierStepPx = with(density) { 30.dp.toPx() }
    val labelBottomBaseY = pinTopY - with(density) { 3.dp.toPx() }

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Gold baseline + subtle connector ticks + dashed vertical lines across both tracks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
            val subtleDash = PathEffect.dashPathEffect(floatArrayOf(5f, 6f), 0f)

            // Crisp horizontal gold rail line connecting pin tips above Track 1
            drawLine(
                color = palette.prayerPinGold.copy(alpha = 0.72f),
                start = Offset(0f, pinTipY),
                end = Offset(size.width, pinTipY),
                strokeWidth = with(density) { 1.2.dp.toPx() }
            )

            visiblePrayers.forEach { (key, min) ->
                val x = axis.minuteToOffset(min)
                val isCompleted = key in completedPrayers
                val isNext = key == nextPrayerKey
                val lineAlpha = when {
                    isNext -> 0.85f
                    isCompleted -> 0.62f
                    !key.isObligatory -> 0.42f
                    else -> 0.50f
                }
                val strokeWidth = with(density) {
                    when {
                        isNext -> 1.8.dp.toPx()
                        !key.isObligatory -> 1.1.dp.toPx()
                        else -> 1.3.dp.toPx()
                    }
                }

                // Dashed vertical line starting strictly from pin tip and spanning BOTH tracks
                drawLine(
                    color = palette.prayerPinLine.copy(alpha = lineAlpha),
                    start = Offset(x, pinTipY),
                    end = Offset(x, totalHeightPx),
                    strokeWidth = strokeWidth,
                    pathEffect = if (key.isObligatory) dashEffect else subtleDash
                )

                // If this prayer's label was staggered (tier > 0 or nudged sideways), draw a quiet hairline leader
                val layout = labelLayouts[key.name]
                if (layout != null && (layout.tier > 0 || abs(layout.labelCenterPx - x) > 3f)) {
                    val targetY = labelBottomBaseY - layout.tier * tierStepPx
                    drawLine(
                        color = palette.prayerPinGold.copy(alpha = 0.35f),
                        start = Offset(x, pinTopY),
                        end = Offset(layout.labelCenterPx, targetY),
                        strokeWidth = with(density) { 0.8.dp.toPx() }
                    )
                }
            }
        }

        // 2. Labels, clickable line strips, and gold teardrop Pin Head Checkboxes
        visiblePrayers.forEach { (key, min) ->
            val trueX = axis.minuteToOffset(min)
            val layout = labelLayouts[key.name]
            val labelCenterX = layout?.labelCenterPx ?: trueX
            val tier = layout?.tier ?: 0
            val isCompleted = key in completedPrayers
            val isNext = key == nextPrayerKey
            val timeLabel = DateUtils.formatDisplayTime(
                min,
                use12HourFormat,
                strings.isArabic,
                allow2400 = false
            )
            val infoDesc = "${strings.prayerName(key)} $timeLabel"

            // Quiet borderless name + time label stacked above the pin head (click opens info, NEVER toggles!)
            val labelHeightPx = with(density) { 29.dp.toPx() }
            val labelTopY = (labelBottomBaseY - tier * tierStepPx - labelHeightPx).coerceAtLeast(2f)

            Box(
                contentAlignment = Alignment.BottomCenter,
                modifier = Modifier
                    .zIndex(3f)
                    .offset {
                        IntOffset(
                            x = (labelCenterX - labelWidthPx / 2f).roundToInt(),
                            y = labelTopY.roundToInt()
                        )
                    }
                    .width(labelWidthDp)
                    .height(29.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onShowPrayerInfo(key) }
                    )
                    .semantics { contentDescription = infoDesc }
                    .testTag("prayer_marker_info_${key.name.lowercase()}")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = strings.prayerName(key),
                        fontSize = 10.sp,
                        lineHeight = 11.5.sp,
                        fontWeight = if (isNext || isCompleted) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (isNext) {
                            palette.prayerPinGold
                        } else {
                            palette.prayerPinGold.copy(alpha = 0.92f)
                        },
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = timeLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 8.5.sp,
                        lineHeight = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (palette.isDark) palette.secondaryText else palette.prayerPinGoldDark,
                        maxLines = 1,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Subtle non-toggling tap strip along the dashed line inside the central axis gap
            Box(
                modifier = Modifier
                    .zIndex(1f)
                    .offset {
                        IntOffset(
                            x = (trueX - with(density) { 8.dp.toPx() }).roundToInt(),
                            y = (pinTipY + with(density) { 6.dp.toPx() }).roundToInt()
                        )
                    }
                    .width(16.dp)
                    .height(24.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onShowPrayerInfo(key) }
                    )
            )

            // Gold Teardrop Pin Head Checkbox (48.dp touch target centered on pin head)
            val pinCenterY = pinTopY + pinHeightPx * 0.42f
            PrayerTeardropPin(
                key = key,
                palette = palette,
                isCompleted = isCompleted,
                isNext = isNext,
                pointRight = false,
                pinWidthPx = pinWidthPx,
                pinHeightPx = pinHeightPx,
                accessibilityLabel = if (key.isObligatory) {
                    val stateWord = if (isCompleted) {
                        if (strings.isArabic) "مكتملة" else "completed"
                    } else {
                        if (strings.isArabic) "غير مكتملة" else "not completed"
                    }
                    "$infoDesc — $stateWord"
                } else {
                    infoDesc
                },
                onClick = {
                    if (key.isObligatory) {
                        onTogglePrayer(key)
                    } else {
                        onShowPrayerInfo(key)
                    }
                },
                modifier = Modifier
                    .zIndex(5f)
                    .offset {
                        IntOffset(
                            x = (trueX - 24.dp.roundToPx()).roundToInt(),
                            y = (pinCenterY - 24.dp.roundToPx()).roundToInt()
                        )
                    }
                    .testTag("prayer_pin_${key.name.lowercase()}")
            )
        }
    }
}

/**
 * Independent Prayer Markers Layer (Vertical orientation):
 * - Placed along the START gutter edge (outside Track 1) so prayer labels NEVER cover task boxes.
 * - Right-pointing gold teardrop pin head sits at the START edge of each dashed horizontal line.
 * - Dashed horizontal gold line spans across Track 1, central axis rail, and Track 2.
 */
@Composable
fun VerticalPrayerMarkerLayer(
    strings: AppStrings,
    palette: TimelinePalette,
    visiblePrayers: List<Pair<PrayerKey, Int>>,
    labelLayouts: Map<String, PrayerLabelLayout>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    use12HourFormat: Boolean,
    axis: TimelineAxisScale,
    gutterWidthPx: Float,
    totalWidthPx: Float,
    onTogglePrayer: (PrayerKey) -> Unit,
    onShowPrayerInfo: (PrayerKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pinWidthPx = with(density) { 26.dp.toPx() }
    val pinHeightPx = with(density) { 20.dp.toPx() }
    val pinTipX = gutterWidthPx
    val pinLeftX = pinTipX - pinWidthPx
    val labelWidthDp = 36.dp
    val labelWidthPx = with(density) { labelWidthDp.toPx() }
    val labelHeightDp = 24.dp
    val labelHeightPx = with(density) { labelHeightDp.toPx() }
    val labelRightBaseX = (pinLeftX - with(density) { 1.dp.toPx() }).coerceAtLeast(labelWidthPx)

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Vertical gold rail + dashed horizontal lines spanning both tracks
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(9f, 7f), 0f)
            val subtleDash = PathEffect.dashPathEffect(floatArrayOf(5f, 6f), 0f)

            drawLine(
                color = palette.prayerPinGold.copy(alpha = 0.72f),
                start = Offset(pinTipX, 0f),
                end = Offset(pinTipX, size.height),
                strokeWidth = with(density) { 1.2.dp.toPx() }
            )

            visiblePrayers.forEach { (key, min) ->
                val y = axis.minuteToOffset(min)
                val isCompleted = key in completedPrayers
                val isNext = key == nextPrayerKey
                val lineAlpha = when {
                    isNext -> 0.85f
                    isCompleted -> 0.62f
                    !key.isObligatory -> 0.42f
                    else -> 0.50f
                }
                val strokeWidth = with(density) {
                    when {
                        isNext -> 1.8.dp.toPx()
                        !key.isObligatory -> 1.1.dp.toPx()
                        else -> 1.3.dp.toPx()
                    }
                }
                drawLine(
                    color = palette.prayerPinLine.copy(alpha = lineAlpha),
                    start = Offset(pinTipX, y),
                    end = Offset(totalWidthPx, y),
                    strokeWidth = strokeWidth,
                    pathEffect = if (key.isObligatory) dashEffect else subtleDash
                )

                val layout = labelLayouts[key.name]
                if (layout != null && abs(layout.labelCenterPx - y) > 3f) {
                    drawLine(
                        color = palette.prayerPinGold.copy(alpha = 0.35f),
                        start = Offset(pinLeftX, y),
                        end = Offset(labelRightBaseX, layout.labelCenterPx),
                        strokeWidth = with(density) { 0.8.dp.toPx() }
                    )
                }
            }
        }

        // 2. Labels & Right-pointing Teardrop Pin Head Checkboxes
        visiblePrayers.forEach { (key, min) ->
            val trueY = axis.minuteToOffset(min)
            val layout = labelLayouts[key.name]
            val labelCenterY = layout?.labelCenterPx ?: trueY
            val isCompleted = key in completedPrayers
            val isNext = key == nextPrayerKey
            val timeLabel = DateUtils.formatDisplayTime(
                min,
                use12HourFormat,
                strings.isArabic,
                allow2400 = false
            )
            val infoDesc = "${strings.prayerName(key)} $timeLabel"

            Box(
                contentAlignment = Alignment.CenterEnd,
                modifier = Modifier
                    .zIndex(3f)
                    .offset {
                        IntOffset(
                            x = (labelRightBaseX - labelWidthPx).coerceAtLeast(0f).roundToInt(),
                            y = (labelCenterY - labelHeightPx / 2f).coerceAtLeast(0f).roundToInt()
                        )
                    }
                    .width(labelWidthDp)
                    .height(labelHeightDp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onShowPrayerInfo(key) }
                    )
                    .semantics { contentDescription = infoDesc }
                    .testTag("prayer_marker_info_${key.name.lowercase()}")
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = strings.prayerName(key),
                        fontSize = 9.sp,
                        lineHeight = 10.sp,
                        fontWeight = if (isNext || isCompleted) FontWeight.Bold else FontWeight.SemiBold,
                        color = palette.prayerPinGold.copy(alpha = if (isNext) 1f else 0.92f),
                        maxLines = 1
                    )
                    Text(
                        text = timeLabel,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 7.5.sp,
                        lineHeight = 9.sp,
                        color = if (palette.isDark) palette.secondaryText else palette.prayerPinGoldDark,
                        maxLines = 1
                    )
                }
            }

            val pinCenterX = pinLeftX + pinWidthPx * 0.42f
            PrayerTeardropPin(
                key = key,
                palette = palette,
                isCompleted = isCompleted,
                isNext = isNext,
                pointRight = true,
                pinWidthPx = pinWidthPx,
                pinHeightPx = pinHeightPx,
                accessibilityLabel = if (key.isObligatory) {
                    val stateWord = if (isCompleted) {
                        if (strings.isArabic) "مكتملة" else "completed"
                    } else {
                        if (strings.isArabic) "غير مكتملة" else "not completed"
                    }
                    "$infoDesc — $stateWord"
                } else {
                    infoDesc
                },
                onClick = {
                    if (key.isObligatory) {
                        onTogglePrayer(key)
                    } else {
                        onShowPrayerInfo(key)
                    }
                },
                modifier = Modifier
                    .zIndex(5f)
                    .offset {
                        IntOffset(
                            x = (pinCenterX - 24.dp.roundToPx()).roundToInt(),
                            y = (trueY - 24.dp.roundToPx()).roundToInt()
                        )
                    }
                    .testTag("prayer_pin_${key.name.lowercase()}")
            )
        }
    }
}

@Composable
private fun PrayerTeardropPin(
    key: PrayerKey,
    palette: TimelinePalette,
    isCompleted: Boolean,
    isNext: Boolean,
    pointRight: Boolean,
    pinWidthPx: Float,
    pinHeightPx: Float,
    accessibilityLabel: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val pinFill by animateColorAsState(
        targetValue = when {
            !key.isObligatory -> palette.prayerPinGold.copy(alpha = 0.85f)
            isCompleted -> palette.prayerPinGold
            isNext -> palette.prayerPinGold
            else -> palette.prayerPinGold.copy(alpha = 0.90f)
        },
        animationSpec = spring(stiffness = 500f),
        label = "prayerPinFill"
    )
    val pinW = with(density) { pinWidthPx.toDp() }
    val pinH = with(density) { pinHeightPx.toDp() }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .size(48.dp)
            .clip(CircleShape)
            .clickable(
                role = if (key.isObligatory) Role.Checkbox else Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = accessibilityLabel }
    ) {
        Box(
            modifier = Modifier.size(width = pinW, height = pinH)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val path = Path()
                if (!pointRight) {
                    // Downward-pointing teardrop pin
                    val r = w / 2f
                    val cy = r
                    path.moveTo(w / 2f, h)
                    path.cubicTo(w * 0.22f, h * 0.72f, 0f, cy + r * 0.35f, 0f, cy)
                    path.cubicTo(0f, 0f, w, 0f, w, cy)
                    path.cubicTo(w, cy + r * 0.35f, w * 0.78f, h * 0.72f, w / 2f, h)
                    path.close()
                    drawPath(path = path, color = pinFill)
                    if (isNext) {
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.65f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                    drawCircle(
                        color = palette.prayerPinInnerBg,
                        radius = r * 0.66f,
                        center = Offset(w / 2f, cy)
                    )
                } else {
                    // Right-pointing teardrop pin
                    val r = h / 2f
                    val cx = r
                    path.moveTo(w, h / 2f)
                    path.cubicTo(w * 0.72f, h * 0.78f, cx + r * 0.35f, h, cx, h)
                    path.cubicTo(0f, h, 0f, 0f, cx, 0f)
                    path.cubicTo(cx + r * 0.35f, 0f, w * 0.72f, h * 0.22f, w, h / 2f)
                    path.close()
                    drawPath(path = path, color = pinFill)
                    if (isNext) {
                        drawPath(
                            path = path,
                            color = Color.White.copy(alpha = 0.65f),
                            style = Stroke(width = 1.6f)
                        )
                    }
                    drawCircle(
                        color = palette.prayerPinInnerBg,
                        radius = r * 0.66f,
                        center = Offset(cx, h / 2f)
                    )
                }
            }

            // Icon centered strictly inside the teardrop circle head
            val iconOffsetModifier = if (!pointRight) {
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (pinW / 2f) - 5.5.dp)
            } else {
                Modifier
                    .align(Alignment.CenterStart)
                    .offset(x = (pinH / 2f) - 5.5.dp)
            }
            if (!key.isObligatory) {
                Icon(
                    imageVector = Icons.Rounded.WbSunny,
                    contentDescription = null,
                    tint = palette.prayerPinGold,
                    modifier = iconOffsetModifier.size(11.dp)
                )
            } else if (isCompleted) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = if (palette.isDark) Color(0xFFFFFFFF) else palette.prayerPinGoldDark,
                    modifier = iconOffsetModifier.size(11.dp)
                )
            }
        }
    }
}
