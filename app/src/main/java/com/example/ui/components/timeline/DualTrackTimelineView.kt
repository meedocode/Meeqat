package com.example.ui.components.timeline

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.DateUtils
import com.example.domain.TimelineEngine
import com.example.i18n.AppStrings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.model.ResolvedTask
import com.example.model.ScheduledTask
import com.example.model.TimelineOrientation
import com.example.ui.components.prayerColor
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Dual-track Timeline built on ONE shared geometric time axis:
 * - Track 1: Prayer-linked tasks (`PRAYER_LINKED`) — top in Horizontal, start side in Vertical.
 * - Track 2: Fixed-time tasks (`FIXED`) — bottom in Horizontal, end side in Vertical.
 * - Untimed tasks (`UNTIMED`) never enter either track.
 * - Independent PrayerMarkerLayer spans across BOTH tracks with pin-head Checkboxes.
 */
@Composable
fun DualTrackTimelineView(
    strings: AppStrings,
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>,
    untimedCount: Int,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    currentMinuteOfDay: Int?,
    use12HourFormat: Boolean,
    orientation: TimelineOrientation,
    fitMode: Boolean,
    zoomPercent: Int,
    snapMinutes: Int,
    startHour: Int,
    endHour: Int,
    canUndo: Boolean,
    onToggleOrientation: (TimelineOrientation) -> Unit,
    onToggleFitMode: (Boolean) -> Unit,
    onChangeZoomPercent: (Int) -> Unit,
    onToggleSnapMinutes: (Int) -> Unit,
    onChangeTimeRange: (Int, Int) -> Unit,
    onUndo: () -> Unit,
    onTogglePrayer: (PrayerKey) -> Unit,
    onToggleComplete: (String) -> Unit,
    onTapTask: (ScheduledTask) -> Unit,
    onCommitDrag: (TimelineDragCommit) -> Unit,
    modifier: Modifier = Modifier
) {
    var infoPrayerKey by remember { mutableStateOf<PrayerKey?>(null) }
    val isHorizontal = orientation == TimelineOrientation.HORIZONTAL
    val zoomScale = if (fitMode) 1f else (zoomPercent / 100f)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("dual_track_timeline_container"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        TimelineToolbar(
            isArabic = strings.isArabic,
            orientation = orientation,
            fitMode = fitMode,
            zoomPercent = zoomPercent,
            snapMinutes = snapMinutes,
            startHour = startHour,
            endHour = endHour,
            canUndo = canUndo,
            onToggleOrientation = onToggleOrientation,
            onToggleFitMode = onToggleFitMode,
            onChangeZoomPercent = onChangeZoomPercent,
            onToggleSnapMinutes = onToggleSnapMinutes,
            onChangeTimeRange = onChangeTimeRange,
            onUndo = onUndo
        )

        // Subtle track legend + excluded untimed indicator
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (strings.isArabic) "مرتبطة بالصلاة" else "Prayer-linked",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = if (strings.isArabic) "أوقات ثابتة" else "Fixed-time",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (untimedCount > 0) {
                Text(
                    text = if (strings.isArabic) "$untimedCount غير محددة بالأسفل" else "$untimedCount untimed below",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Main Dual-Track Timeline Surface
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.25f),
                    RoundedCornerShape(18.dp)
                )
        ) {
            if (isHorizontal) {
                HorizontalDualTrackCanvas(
                    strings = strings,
                    prayerTimes = prayerTimes,
                    timedTasks = timedTasks,
                    completedPrayers = completedPrayers,
                    nextPrayerKey = nextPrayerKey,
                    currentMinuteOfDay = currentMinuteOfDay,
                    use12HourFormat = use12HourFormat,
                    fitMode = fitMode,
                    zoomPercent = zoomPercent,
                    zoomScale = zoomScale,
                    snapMinutes = snapMinutes,
                    startHour = startHour,
                    endHour = endHour,
                    onTogglePrayer = onTogglePrayer,
                    onShowPrayerInfo = { infoPrayerKey = it },
                    onToggleComplete = onToggleComplete,
                    onTapTask = onTapTask,
                    onCommitDrag = onCommitDrag
                )
            } else {
                VerticalDualTrackCanvas(
                    strings = strings,
                    prayerTimes = prayerTimes,
                    timedTasks = timedTasks,
                    completedPrayers = completedPrayers,
                    nextPrayerKey = nextPrayerKey,
                    currentMinuteOfDay = currentMinuteOfDay,
                    use12HourFormat = use12HourFormat,
                    fitMode = fitMode,
                    zoomPercent = zoomPercent,
                    zoomScale = zoomScale,
                    snapMinutes = snapMinutes,
                    startHour = startHour,
                    endHour = endHour,
                    onTogglePrayer = onTogglePrayer,
                    onShowPrayerInfo = { infoPrayerKey = it },
                    onToggleComplete = onToggleComplete,
                    onTapTask = onTapTask,
                    onCommitDrag = onCommitDrag
                )
            }
        }

        // Concise gesture tip
        Text(
            text = if (strings.isArabic) {
                "اضغط طويلاً لتحريك المهمة • اسحب الحواف لتغيير المدة • اضغط على دبوس الصلاة لإنجازها"
            } else {
                "Hold to move task • Drag edges to resize • Tap prayer pin to check off"
            },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
            modifier = Modifier.padding(horizontal = 6.dp)
        )
    }

    // Prayer Info Dialog (never accidentally toggles completion)
    infoPrayerKey?.let { key ->
        val minute = prayerTimes.timeFor(key)
        val timeText = DateUtils.formatDisplayTime(minute, use12HourFormat, strings.isArabic, false)
        val isCompleted = key in completedPrayers
        val accent = prayerColor(key)
        AlertDialog(
            onDismissRequest = { infoPrayerKey = null },
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Mosque,
                        contentDescription = null,
                        tint = accent
                    )
                    Text(strings.prayerName(key))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = timeText,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent
                    )
                    Text(
                        text = if (!key.isObligatory) {
                            if (strings.isArabic) "وقت مرجعي فقط (غير واجب التسجيل)" else "Reference time marker only"
                        } else if (isCompleted) {
                            if (strings.isArabic) "مسجّلة كمصلّاة في المسجد" else "Marked completed in Mosque"
                        } else {
                            if (strings.isArabic) "اضغط على دبوس الصلاة لتسجيل الإنجاز" else "Tap the prayer pin head to mark complete"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                if (key.isObligatory) {
                    TextButton(
                        onClick = {
                            onTogglePrayer(key)
                            infoPrayerKey = null
                        }
                    ) {
                        Text(
                            if (isCompleted) {
                                if (strings.isArabic) "إلغاء الإنجاز" else "Mark Undone"
                            } else {
                                if (strings.isArabic) "تسجيل الإنجاز" else "Mark Done"
                            }
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { infoPrayerKey = null }) {
                    Text(strings.close)
                }
            }
        )
    }
}

@Composable
private fun HorizontalDualTrackCanvas(
    strings: AppStrings,
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    currentMinuteOfDay: Int?,
    use12HourFormat: Boolean,
    fitMode: Boolean,
    zoomPercent: Int,
    zoomScale: Float,
    snapMinutes: Int,
    startHour: Int,
    endHour: Int,
    onTogglePrayer: (PrayerKey) -> Unit,
    onShowPrayerInfo: (PrayerKey) -> Unit,
    onToggleComplete: (String) -> Unit,
    onTapTask: (ScheduledTask) -> Unit,
    onCommitDrag: (TimelineDragCommit) -> Unit
) {
    val density = LocalDensity.current
    val trackHeightDp = (108f * (0.9f + 0.12f * zoomScale)).coerceIn(96f, 150f).dp
    val axisBandDp = 52.dp
    val totalHeightDp = trackHeightDp + axisBandDp + trackHeightDp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("timeline_horizontal_view")
    ) {
        val viewportPx = with(density) { (maxWidth - 16.dp).coerceAtLeast(220.dp).toPx() }
        val axis = remember(startHour, endHour, viewportPx, fitMode, zoomPercent) {
            TimelineEngine.createAxisScale(
                startHour = startHour,
                endHour = endHour,
                viewportPixels = viewportPx,
                fitMode = fitMode,
                zoomPercent = zoomPercent
            )
        }
        val layout = remember(timedTasks, axis) {
            TimelineEngine.buildDualTrackLayout(timedTasks, axis)
        }

        val axisWidthDp = with(density) { axis.totalPixels.toDp() }
        val trackHeightPx = with(density) { trackHeightDp.toPx() }
        val axisBandPx = with(density) { axisBandDp.toPx() }
        val totalHeightPx = with(density) { totalHeightDp.toPx() }
        val axisCenterPx = trackHeightPx + axisBandPx / 2f

        val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        val axisBgColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        val nowColor = MaterialTheme.colorScheme.error

        // Use deterministic LTR coordinate space for the time grid while keeping text content RTL-aware
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val scrollMod = if (fitMode) Modifier else Modifier.horizontalScroll(rememberScrollState())
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp)
                    .then(scrollMod)
            ) {
                Box(
                    modifier = Modifier
                        .width(axisWidthDp)
                        .height(totalHeightDp)
                ) {
                    // Shared axis background band + hour grid lines + Now line
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            color = axisBgColor,
                            topLeft = Offset(0f, trackHeightPx),
                            size = androidx.compose.ui.geometry.Size(size.width, axisBandPx)
                        )
                        // Horizontal track dividers
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, trackHeightPx),
                            end = Offset(size.width, trackHeightPx),
                            strokeWidth = 1.2f
                        )
                        drawLine(
                            color = gridLineColor,
                            start = Offset(0f, trackHeightPx + axisBandPx),
                            end = Offset(size.width, trackHeightPx + axisBandPx),
                            strokeWidth = 1.2f
                        )

                        // Unified Hour Ticks across BOTH tracks
                        val hourStep = if (axis.pixelsPerMinute * 60f < 34f) 2 else 1
                        for (h in startHour..endHour) {
                            if ((h - startHour) % hourStep != 0 && h != endHour) continue
                            val x = axis.minuteToOffset(h * 60)
                            drawLine(
                                color = gridLineColor,
                                start = Offset(x, 0f),
                                end = Offset(x, totalHeightPx),
                                strokeWidth = if (h % 2 == 0) 1.3f else 0.9f
                            )
                        }

                        // Current time line
                        if (currentMinuteOfDay != null && currentMinuteOfDay in axis.safeStartMinute..axis.safeEndMinute) {
                            val nowX = axis.minuteToOffset(currentMinuteOfDay)
                            drawLine(
                                color = nowColor,
                                start = Offset(nowX, 0f),
                                end = Offset(nowX, totalHeightPx),
                                strokeWidth = 2.6f
                            )
                            drawCircle(
                                color = nowColor,
                                radius = 5.5f,
                                center = Offset(nowX, axisCenterPx)
                            )
                        }
                    }

                    // Hour labels positioned on the shared axis band
                    val hourStep = if (axis.pixelsPerMinute * 60f < 38f) 2 else 1
                    for (h in startHour..endHour) {
                        if ((h - startHour) % hourStep != 0 && h != endHour) continue
                        val xPx = axis.minuteToOffset(h * 60)
                        val label = String.format("%02d", h)
                        Text(
                            text = label,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(
                                    start = with(density) { (xPx - 8f).coerceAtLeast(0f).toDp() },
                                    top = trackHeightDp + 3.dp
                                )
                        )
                    }

                    // Track 1: Prayer-linked Tasks (TOP)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackHeightDp)
                            .padding(vertical = 4.dp)
                            .testTag("timeline_track_prayer_linked")
                    ) {
                        val usableTrackPx = with(density) { (trackHeightDp - 8.dp).toPx() }
                        if (layout.prayerTrackSegments.isEmpty()) {
                            Text(
                                text = if (strings.isArabic) "لا توجد مهام مرتبطة بالصلاة" else "No prayer-linked tasks",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 8.dp)
                            )
                        } else {
                            layout.prayerTrackSegments.forEach { seg ->
                                TimelineTaskBox(
                                    segment = seg,
                                    strings = strings,
                                    prayerTimes = prayerTimes,
                                    use12HourFormat = use12HourFormat,
                                    axis = axis,
                                    isHorizontal = true,
                                    trackThicknessPx = usableTrackPx,
                                    zoomScale = zoomScale,
                                    snapMinutes = snapMinutes,
                                    onTapTask = onTapTask,
                                    onToggleComplete = onToggleComplete,
                                    onCommitDrag = onCommitDrag
                                )
                            }
                        }
                    }

                    // Track 2: Fixed-time Tasks (BOTTOM)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = trackHeightDp + axisBandDp)
                            .height(trackHeightDp)
                            .padding(vertical = 4.dp)
                            .testTag("timeline_track_fixed")
                    ) {
                        val usableTrackPx = with(density) { (trackHeightDp - 8.dp).toPx() }
                        if (layout.fixedTrackSegments.isEmpty()) {
                            Text(
                                text = if (strings.isArabic) "لا توجد مهام بأوقات ثابتة" else "No fixed-time tasks",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .padding(horizontal = 8.dp)
                            )
                        } else {
                            layout.fixedTrackSegments.forEach { seg ->
                                TimelineTaskBox(
                                    segment = seg,
                                    strings = strings,
                                    prayerTimes = prayerTimes,
                                    use12HourFormat = use12HourFormat,
                                    axis = axis,
                                    isHorizontal = true,
                                    trackThicknessPx = usableTrackPx,
                                    zoomScale = zoomScale,
                                    snapMinutes = snapMinutes,
                                    onTapTask = onTapTask,
                                    onToggleComplete = onToggleComplete,
                                    onCommitDrag = onCommitDrag
                                )
                            }
                        }
                    }

                    // Independent Prayer Markers Layer spanning BOTH tracks
                    PrayerMarkerLayer(
                        strings = strings,
                        prayerTimes = prayerTimes,
                        completedPrayers = completedPrayers,
                        nextPrayerKey = nextPrayerKey,
                        use12HourFormat = use12HourFormat,
                        axis = axis,
                        isHorizontal = true,
                        crossAxisSpanPx = totalHeightPx,
                        axisCenterPx = axisCenterPx,
                        onTogglePrayer = onTogglePrayer,
                        onShowPrayerInfo = onShowPrayerInfo
                    )
                }
            }
        }
    }
}

@Composable
private fun VerticalDualTrackCanvas(
    strings: AppStrings,
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    currentMinuteOfDay: Int?,
    use12HourFormat: Boolean,
    fitMode: Boolean,
    zoomPercent: Int,
    zoomScale: Float,
    snapMinutes: Int,
    startHour: Int,
    endHour: Int,
    onTogglePrayer: (PrayerKey) -> Unit,
    onShowPrayerInfo: (PrayerKey) -> Unit,
    onToggleComplete: (String) -> Unit,
    onTapTask: (ScheduledTask) -> Unit,
    onCommitDrag: (TimelineDragCommit) -> Unit
) {
    val density = LocalDensity.current
    val axisRailWidthDp = 56.dp
    // Fit vertical timeline into a comfortable phone viewport height (~540dp) so start & end are visible without scrolling
    val fitViewportHeightDp = 540.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp)
            .testTag("timeline_vertical_view")
    ) {
        val totalWidthDp = maxWidth
        val trackWidthDp = ((totalWidthDp - axisRailWidthDp) / 2f).coerceAtLeast(110.dp)
        val viewportPx = with(density) { fitViewportHeightDp.toPx() }
        val axis = remember(startHour, endHour, viewportPx, fitMode, zoomPercent) {
            TimelineEngine.createAxisScale(
                startHour = startHour,
                endHour = endHour,
                viewportPixels = viewportPx,
                fitMode = fitMode,
                zoomPercent = zoomPercent
            )
        }
        val layout = remember(timedTasks, axis) {
            TimelineEngine.buildDualTrackLayout(timedTasks, axis)
        }

        val axisHeightDp = with(density) { axis.totalPixels.toDp() }
        val totalWidthPx = with(density) { totalWidthDp.toPx() }
        val trackWidthPx = with(density) { trackWidthDp.toPx() }
        val axisRailWidthPx = with(density) { axisRailWidthDp.toPx() }
        val axisCenterPx = trackWidthPx + axisRailWidthPx / 2f

        val gridLineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
        val axisBgColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.65f)
        val nowColor = MaterialTheme.colorScheme.error

        Column(modifier = Modifier.fillMaxWidth()) {
            // Track Headers aligned identically over their columns
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (strings.isArabic) "مرتبطة بالصلاة" else "Prayer-linked",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .width(trackWidthDp)
                            .padding(horizontal = 4.dp)
                    )
                    Text(
                        text = if (strings.isArabic) "الوقت" else "Time",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        modifier = Modifier.width(axisRailWidthDp)
                    )
                    Text(
                        text = if (strings.isArabic) "أوقات ثابتة" else "Fixed-time",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.tertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .width(trackWidthDp)
                            .padding(horizontal = 4.dp)
                    )
                }

                // Scrollable only when NOT in Fit mode (in Fit mode full range fits fitViewportHeightDp!)
                val scrollMod = if (fitMode) {
                    Modifier.height(axisHeightDp)
                } else {
                    Modifier
                        .height(fitViewportHeightDp)
                        .verticalScroll(rememberScrollState())
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .then(scrollMod)
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(axisHeightDp)
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                color = axisBgColor,
                                topLeft = Offset(trackWidthPx, 0f),
                                size = androidx.compose.ui.geometry.Size(axisRailWidthPx, size.height)
                            )
                            drawLine(
                                color = gridLineColor,
                                start = Offset(trackWidthPx, 0f),
                                end = Offset(trackWidthPx, size.height),
                                strokeWidth = 1.2f
                            )
                            drawLine(
                                color = gridLineColor,
                                start = Offset(trackWidthPx + axisRailWidthPx, 0f),
                                end = Offset(trackWidthPx + axisRailWidthPx, size.height),
                                strokeWidth = 1.2f
                            )

                            val hourStep = if (axis.pixelsPerMinute * 60f < 26f) 2 else 1
                            for (h in startHour..endHour) {
                                if ((h - startHour) % hourStep != 0 && h != endHour) continue
                                val y = axis.minuteToOffset(h * 60)
                                drawLine(
                                    color = gridLineColor,
                                    start = Offset(0f, y),
                                    end = Offset(totalWidthPx, y),
                                    strokeWidth = if (h % 2 == 0) 1.3f else 0.9f
                                )
                            }

                            if (currentMinuteOfDay != null && currentMinuteOfDay in axis.safeStartMinute..axis.safeEndMinute) {
                                val nowY = axis.minuteToOffset(currentMinuteOfDay)
                                drawLine(
                                    color = nowColor,
                                    start = Offset(0f, nowY),
                                    end = Offset(totalWidthPx, nowY),
                                    strokeWidth = 2.6f
                                )
                                drawCircle(
                                    color = nowColor,
                                    radius = 5.5f,
                                    center = Offset(axisCenterPx, nowY)
                                )
                            }
                        }

                        // Hour Labels on shared center rail
                        val hourStep = if (axis.pixelsPerMinute * 60f < 26f) 2 else 1
                        for (h in startHour..endHour) {
                            if ((h - startHour) % hourStep != 0 && h != endHour) continue
                            val yPx = axis.minuteToOffset(h * 60)
                            Text(
                                text = String.format("%02d:00", h),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(
                                    start = trackWidthDp + 4.dp,
                                    top = with(density) { (yPx + 2f).coerceAtLeast(0f).toDp() }
                                )
                            )
                        }

                        // Track 1: Prayer-linked Tasks (LEFT column)
                        Box(
                            modifier = Modifier
                                .width(trackWidthDp)
                                .fillMaxHeight()
                                .padding(horizontal = 3.dp)
                                .testTag("timeline_track_prayer_linked")
                        ) {
                            val usableTrackPx = with(density) { (trackWidthDp - 6.dp).toPx() }
                            if (layout.prayerTrackSegments.isEmpty()) {
                                Text(
                                    text = if (strings.isArabic) "فارغ" else "Empty",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                layout.prayerTrackSegments.forEach { seg ->
                                    TimelineTaskBox(
                                        segment = seg,
                                        strings = strings,
                                        prayerTimes = prayerTimes,
                                        use12HourFormat = use12HourFormat,
                                        axis = axis,
                                        isHorizontal = false,
                                        trackThicknessPx = usableTrackPx,
                                        zoomScale = zoomScale,
                                        snapMinutes = snapMinutes,
                                        onTapTask = onTapTask,
                                        onToggleComplete = onToggleComplete,
                                        onCommitDrag = onCommitDrag
                                    )
                                }
                            }
                        }

                        // Track 2: Fixed-time Tasks (RIGHT column)
                        Box(
                            modifier = Modifier
                                .padding(start = trackWidthDp + axisRailWidthDp)
                                .width(trackWidthDp)
                                .fillMaxHeight()
                                .padding(horizontal = 3.dp)
                                .testTag("timeline_track_fixed")
                        ) {
                            val usableTrackPx = with(density) { (trackWidthDp - 6.dp).toPx() }
                            if (layout.fixedTrackSegments.isEmpty()) {
                                Text(
                                    text = if (strings.isArabic) "فارغ" else "Empty",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                layout.fixedTrackSegments.forEach { seg ->
                                    TimelineTaskBox(
                                        segment = seg,
                                        strings = strings,
                                        prayerTimes = prayerTimes,
                                        use12HourFormat = use12HourFormat,
                                        axis = axis,
                                        isHorizontal = false,
                                        trackThicknessPx = usableTrackPx,
                                        zoomScale = zoomScale,
                                        snapMinutes = snapMinutes,
                                        onTapTask = onTapTask,
                                        onToggleComplete = onToggleComplete,
                                        onCommitDrag = onCommitDrag
                                    )
                                }
                            }
                        }

                        // Independent Prayer Markers Layer spanning BOTH tracks
                        PrayerMarkerLayer(
                            strings = strings,
                            prayerTimes = prayerTimes,
                            completedPrayers = completedPrayers,
                            nextPrayerKey = nextPrayerKey,
                            use12HourFormat = use12HourFormat,
                            axis = axis,
                            isHorizontal = false,
                            crossAxisSpanPx = totalWidthPx,
                            axisCenterPx = axisCenterPx,
                            onTogglePrayer = onTogglePrayer,
                            onShowPrayerInfo = onShowPrayerInfo
                        )
                    }
                }
            }
        }
    }
}
