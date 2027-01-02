package com.example.ui.components.timeline

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.domain.DateUtils
import com.example.domain.TimelineAxisScale
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.ui.components.prayerColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.roundToInt

/**
 * Independent Prayer Markers layer spanning across BOTH tracks.
 * - Obligatory prayers (Fajr, Dhuhr, Asr, Maghrib, Isha): pin head IS the completion Checkbox
 *   with a full 48.dp touch target for phones; tapping the line/label opens info without toggling.
 * - Sunrise: non-obligatory reference marker only (cannot be checked).
 * - Never draggable.
 */
@Composable
fun PrayerMarkerLayer(
    strings: AppStrings,
    prayerTimes: DayPrayerTimes,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    use12HourFormat: Boolean,
    axis: TimelineAxisScale,
    isHorizontal: Boolean,
    crossAxisSpanPx: Float,
    axisCenterPx: Float,
    onTogglePrayer: (PrayerKey) -> Unit,
    onShowPrayerInfo: (PrayerKey) -> Unit,
    modifier: Modifier = Modifier
) {
    val visiblePrayers = remember(prayerTimes, axis.safeStartMinute, axis.safeEndMinute) {
        PrayerKey.entries.mapNotNull { key ->
            val min = prayerTimes.timeFor(key)
            if (min in axis.safeStartMinute..axis.safeEndMinute) key to min else null
        }
    }

    // 1. Spanning guide lines (drawn behind pin heads)
    Canvas(modifier = modifier.fillMaxSize()) {
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
        visiblePrayers.forEach { (key, min) ->
            val pos = axis.minuteToOffset(min)
            val color = prayerColor(key)
            val isCompleted = key in completedPrayers
            val isNext = key == nextPrayerKey
            val lineAlpha = when {
                isNext -> 0.90f
                isCompleted -> 0.72f
                !key.isObligatory -> 0.45f
                else -> 0.55f
            }
            val strokeWidth = when {
                isNext -> 3.2f
                isCompleted -> 2.8f
                else -> 2.0f
            }
            if (isHorizontal) {
                drawLine(
                    color = color.copy(alpha = lineAlpha),
                    start = Offset(pos, 0f),
                    end = Offset(pos, crossAxisSpanPx),
                    strokeWidth = strokeWidth,
                    pathEffect = if (key.isObligatory) null else dashEffect
                )
            } else {
                drawLine(
                    color = color.copy(alpha = lineAlpha),
                    start = Offset(0f, pos),
                    end = Offset(crossAxisSpanPx, pos),
                    strokeWidth = strokeWidth,
                    pathEffect = if (key.isObligatory) null else dashEffect
                )
            }
        }
    }

    // 2. Interactive line info strips (non-toggling!) & Pin Head Checkbox badges
    visiblePrayers.forEach { (key, min) ->
        val posPx = axis.minuteToOffset(min)
        val color = prayerColor(key)
        val isCompleted = key in completedPrayers
        val isNext = key == nextPrayerKey
        val timeLabel = DateUtils.formatDisplayTime(
            min,
            use12HourFormat,
            strings.isArabic,
            allow2400 = false
        )
        val pinBg by animateColorAsState(
            targetValue = when {
                !key.isObligatory -> MaterialTheme.colorScheme.surfaceContainerHigh
                isCompleted -> color
                isNext -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
            },
            animationSpec = spring(stiffness = 500f),
            label = "prayerPinBg"
        )
        val iconTint = when {
            !key.isObligatory -> color
            isCompleted -> Color.White
            else -> color
        }

        // Info tap zone along the marker line (separated from pin head checkbox!)
        val infoLabel = "${strings.prayerName(key)} $timeLabel"
        if (isHorizontal) {
            // Subtle clickable strip along lower portion of marker line for info
            Box(
                modifier = Modifier
                    .offset {
                        IntOffset(
                            x = (posPx - 14f).roundToInt(),
                            y = (axisCenterPx + 24f).roundToInt()
                        )
                    }
                    .width(12.dp)
                    .height(28.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onShowPrayerInfo(key) }
                    )
                    .semantics {
                        contentDescription = infoLabel
                    }
            )

            // Time/Name mini tag positioned right below the pin head on the axis line
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .zIndex(2f)
                    .offset {
                        IntOffset(
                            x = (posPx - 30f).roundToInt(),
                            y = (axisCenterPx + 20f).roundToInt()
                        )
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                        width = 0.8.dp,
                        color = color.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onShowPrayerInfo(key) }
                    .testTag("prayer_marker_info_${key.name.lowercase()}")
            ) {
                Text(
                    text = "${strings.prayerName(key)} $timeLabel",
                    fontSize = 8.5.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isNext || isCompleted) FontWeight.Bold else FontWeight.Medium,
                    color = color,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        } else {
            // Vertical orientation: clickable info chip sitting slightly beside the pin
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier
                    .zIndex(2f)
                    .offset {
                        IntOffset(
                            x = (axisCenterPx + 26f).roundToInt(),
                            y = (posPx - 12f).roundToInt()
                        )
                    }
                    .clip(RoundedCornerShape(6.dp))
                    .border(
                        width = 0.8.dp,
                        color = color.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(6.dp)
                    )
                    .clickable { onShowPrayerInfo(key) }
                    .testTag("prayer_marker_info_${key.name.lowercase()}")
            ) {
                Text(
                    text = "${strings.prayerName(key)} $timeLabel",
                    fontSize = 8.5.sp,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = if (isNext || isCompleted) FontWeight.Bold else FontWeight.Medium,
                    color = color,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                )
            }
        }

        // Pin Head Checkbox (48.dp x 48.dp touch target centered directly on time axis)
        val pinCenterOffset = if (isHorizontal) {
            IntOffset(
                x = posPx.roundToInt(),
                y = axisCenterPx.roundToInt()
            )
        } else {
            IntOffset(
                x = axisCenterPx.roundToInt(),
                y = posPx.roundToInt()
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .zIndex(4f)
                .offset {
                    IntOffset(
                        x = pinCenterOffset.x - 24.dp.roundToPx(),
                        y = pinCenterOffset.y - 24.dp.roundToPx()
                    )
                }
                .minimumInteractiveComponentSize()
                .size(48.dp)
                .clip(CircleShape)
                .clickable(
                    role = if (key.isObligatory) Role.Checkbox else Role.Button,
                    onClick = {
                        if (key.isObligatory) {
                            onTogglePrayer(key)
                        } else {
                            onShowPrayerInfo(key)
                        }
                    }
                )
                .semantics {
                    contentDescription = if (key.isObligatory) {
                        val stateWord = if (isCompleted) {
                            if (strings.isArabic) "مكتملة" else "completed"
                        } else {
                            if (strings.isArabic) "غير مكتملة" else "not completed"
                        }
                        "${strings.prayerName(key)} $timeLabel — $stateWord"
                    } else {
                        "${strings.prayerName(key)} $timeLabel"
                    }
                }
                .testTag("prayer_pin_${key.name.lowercase()}")
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(if (isNext) 30.dp else 26.dp)
                    .clip(CircleShape)
                    .background(pinBg)
                    .border(
                        width = if (isNext || isCompleted) 2.2.dp else 1.6.dp,
                        color = if (isCompleted) color.copy(alpha = 0.95f) else color,
                        shape = CircleShape
                    )
            ) {
                Icon(
                    imageVector = when {
                        !key.isObligatory -> Icons.Rounded.WbSunny
                        isCompleted -> Icons.Rounded.Check
                        else -> Icons.Rounded.Mosque
                    },
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(14.dp)
                )
            }
        }
    }
}
