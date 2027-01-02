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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mosque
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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import com.example.ui.theme.JetBrainsMonoFontFamily

/**
 * Dual-track Timeline built on ONE shared geometric time axis:
 * - Track 1: Prayer-linked tasks (`PRAYER_LINKED`) — solid opaque emerald.
 * - Track 2: Fixed-time tasks (`FIXED`) — solid opaque purple.
 * - Untimed tasks (`UNTIMED`) never enter either track.
 * - Independent PrayerMarkerLayer places gold teardrop pin heads at the TOP/START
 *   with calm name+time labels above/beside and dashed gold lines spanning BOTH tracks.
 * - Real Normal Mode vs Edit Mode separation wired end-to-end.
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
    isEditMode: Boolean,
    fitMode: Boolean,
    zoomPercent: Int,
    snapMinutes: Int,
    startHour: Int,
    endHour: Int,
    canUndo: Boolean,
    onToggleOrientation: (TimelineOrientation) -> Unit,
    onToggleEditMode: (Boolean) -> Unit,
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
    val palette = rememberTimelinePalette()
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
            palette = palette,
            orientation = orientation,
            isEditMode = isEditMode,
            fitMode = fitMode,
            zoomPercent = zoomPercent,
            snapMinutes = snapMinutes,
            startHour = startHour,
            endHour = endHour,
            canUndo = canUndo,
            onToggleOrientation = onToggleOrientation,
            onToggleEditMode = onToggleEditMode,
            onToggleFitMode = onToggleFitMode,
            onChangeZoomPercent = onChangeZoomPercent,
            onToggleSnapMinutes = onToggleSnapMinutes,
            onChangeTimeRange = onChangeTimeRange,
            onUndo = onUndo
        )

        // Subtle live mode hint
        if (isEditMode) {
            Surface(
                color = palette.editModeBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.editModeBorder.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
                    .testTag("timeline_edit_mode_banner")
            ) {
                Text(
                    text = if (strings.isArabic) {
                        "وضع التعديل نشط • اضغط لفتح التفاصيل • اضغط مطولاً لتحريك المهمة • اسحب الحواف الذهبية لتغيير المدة"
                    } else {
                        "Edit Mode active • Tap for details • Hold to move • Drag gold handles to resize"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.toolbarActiveText,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }

        // Main Opaque Dual-Track Timeline Card
        Surface(
            color = palette.cardBackground,
            shape = RoundedCornerShape(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, palette.cardBorder, RoundedCornerShape(18.dp))
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isHorizontal) {
                    HorizontalDualTrackCanvas(
                        strings = strings,
                        palette = palette,
                        prayerTimes = prayerTimes,
                        timedTasks = timedTasks,
                        completedPrayers = completedPrayers,
                        nextPrayerKey = nextPrayerKey,
                        currentMinuteOfDay = currentMinuteOfDay,
                        use12HourFormat = use12HourFormat,
                        isEditMode = isEditMode,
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
                        palette = palette,
                        prayerTimes = prayerTimes,
                        timedTasks = timedTasks,
                        completedPrayers = completedPrayers,
                        nextPrayerKey = nextPrayerKey,
                        currentMinuteOfDay = currentMinuteOfDay,
                        use12HourFormat = use12HourFormat,
                        isEditMode = isEditMode,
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

                // Subtle Bottom Info & Legend Strip (matching mockup)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(palette.infoStripBackground)
                        .border(
                            width = 0.7.dp,
                            color = palette.cardBorder
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = palette.mutedText,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (strings.isArabic) {
                                "محور زمني موحد • خطوط الصلاة تمتد عبر المسارين"
                            } else {
                                "Unified axis • Prayer lines span both tracks"
                            },
                            fontSize = 10.sp,
                            color = palette.mutedText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.prayerTrackDot)
                            )
                            Text(
                                text = if (strings.isArabic) "بالصلاة" else "Prayer",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (palette.isDark) palette.secondaryText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(9.dp)
                                    .clip(CircleShape)
                                    .background(palette.fixedTrackDot)
                            )
                            Text(
                                text = if (strings.isArabic) "ثابتة" else "Fixed",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (palette.isDark) palette.secondaryText else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }

        // Quiet normal-mode tip
        if (!isEditMode) {
            Text(
                text = if (strings.isArabic) {
                    "اضغط على المهمة لإنجازها • اضغط مطولاً للتفاصيل • فعّل «وضع التعديل» للتحريك وتغيير المدة"
                } else {
                    "Tap task to complete • Hold for details • Enable Edit Mode to move or resize"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }

    // Prayer Info Dialog (never accidentally toggles completion)
    infoPrayerKey?.let { key ->
        val minute = prayerTimes.timeFor(key)
        val timeText = DateUtils.formatDisplayTime(minute, use12HourFormat, strings.isArabic, false)
        val isCompleted = key in completedPrayers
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
                        tint = palette.prayerPinGold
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
                        color = palette.prayerPinGold
                    )
                    Text(
                        text = if (!key.isObligatory) {
                            if (strings.isArabic) "وقت مرجعي فقط (غير واجب التسجيل)" else "Reference time marker only"
                        } else if (isCompleted) {
                            if (strings.isArabic) "مسجّلة كمصلّاة في المسجد" else "Marked completed in Mosque"
                        } else {
                            if (strings.isArabic) "اضغط على دبوس الصلاة الذهبي لتسجيل الإنجاز" else "Tap the gold prayer pin head to mark complete"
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
    palette: TimelinePalette,
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    currentMinuteOfDay: Int?,
    use12HourFormat: Boolean,
    isEditMode: Boolean,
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
    val railWidthDp = 62.dp
    val trackHeightDp = (104f * (0.90f + 0.14f * zoomScale)).coerceIn(94f, 156f).dp
    val axisBandDp = 34.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_horizontal_view")
    ) {
        // Subtract pinned side track rail width so Fit Timeline fits startHour..endHour with zero scroll!
        val gridViewportWidthDp = (maxWidth - railWidthDp).coerceAtLeast(200.dp)
        val viewportPx = with(density) { gridViewportWidthDp.toPx() }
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

        val labelSpanPx = with(density) { 46.dp.toPx() }
        val labelGapPx = with(density) { 3.dp.toPx() }
        val (visiblePrayers, labelLayouts) = remember(
            prayerTimes,
            axis,
            labelSpanPx,
            labelGapPx
        ) {
            computePrayerLabelPlan(
                prayerTimes = prayerTimes,
                axis = axis,
                labelSpanPx = labelSpanPx,
                labelGapPx = labelGapPx,
                maxTiers = 2
            )
        }

        val hasSecondTier = remember(labelLayouts) {
            labelLayouts.values.any { it.tier > 0 }
        }
        val headerHeightDp = if (hasSecondTier) 98.dp else 68.dp
        val totalHeightDp = headerHeightDp + trackHeightDp + axisBandDp + trackHeightDp

        val axisWidthDp = with(density) { axis.totalPixels.toDp() }
        val headerHeightPx = with(density) { headerHeightDp.toPx() }
        val trackHeightPx = with(density) { trackHeightDp.toPx() }
        val axisBandPx = with(density) { axisBandDp.toPx() }
        val totalHeightPx = with(density) { totalHeightDp.toPx() }
        val track1TopPx = headerHeightPx
        val axisTopPx = headerHeightPx + trackHeightPx
        val track2TopPx = headerHeightPx + trackHeightPx + axisBandPx

        // Deterministic LTR coordinate frame for the time axis while keeping labels RTL-friendly
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Row(modifier = Modifier.fillMaxWidth()) {
                // Pinned Side Track Label Rails (emerald Track 1 + purple Track 2)
                Column(
                    modifier = Modifier
                        .width(railWidthDp)
                        .height(totalHeightDp)
                ) {
                    // Header spacer aligned with Prayer Header Band
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(headerHeightDp)
                            .background(palette.cardBackground)
                    )

                    // Track 1 Side Rail: Prayer-linked (Opaque Emerald)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackHeightDp)
                            .background(palette.prayerRailFill)
                            .border(
                                width = 1.dp,
                                color = palette.prayerRailBorder
                            )
                            .padding(horizontal = 4.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = palette.prayerTrackDot,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (strings.isArabic) "مرتبط\nبالصلاة" else "Prayer\nLinked",
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.prayerRailText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    // Shared Central Axis Spacer
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(axisBandDp)
                            .background(palette.axisBackground)
                    )

                    // Track 2 Side Rail: Fixed-time (Opaque Purple)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(trackHeightDp)
                            .background(palette.fixedRailFill)
                            .border(
                                width = 1.dp,
                                color = palette.fixedRailBorder
                            )
                            .padding(horizontal = 4.dp)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = palette.fixedTrackDot,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = if (strings.isArabic) "أوقات\nثابتة" else "Fixed\nTimes",
                                fontSize = 10.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.fixedRailText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }

                // Scrollable (or fitted) Unified Time Grid
                val scrollMod = if (fitMode) Modifier else Modifier.horizontalScroll(rememberScrollState())
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .then(scrollMod)
                ) {
                    Box(
                        modifier = Modifier
                            .width(axisWidthDp)
                            .height(totalHeightDp)
                    ) {
                        // Backgrounds, grid lines, axis ticks & current-time line
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            // Track 1 band
                            drawRect(
                                color = palette.gridBandBackground,
                                topLeft = Offset(0f, track1TopPx),
                                size = Size(size.width, trackHeightPx)
                            )
                            // Central axis band
                            drawRect(
                                color = palette.axisBackground,
                                topLeft = Offset(0f, axisTopPx),
                                size = Size(size.width, axisBandPx)
                            )
                            // Track 2 band
                            drawRect(
                                color = palette.gridBandBackground,
                                topLeft = Offset(0f, track2TopPx),
                                size = Size(size.width, trackHeightPx)
                            )

                            // Crisp track borders
                            drawLine(
                                color = palette.trackDivider,
                                start = Offset(0f, axisTopPx),
                                end = Offset(size.width, axisTopPx),
                                strokeWidth = 1.2f
                            )
                            drawLine(
                                color = palette.trackDivider,
                                start = Offset(0f, track2TopPx),
                                end = Offset(size.width, track2TopPx),
                                strokeWidth = 1.2f
                            )

                            // Hour grid lines & small ruler ticks across BOTH tracks
                            val hourStep = when {
                                axis.pixelsPerMinute * 60f < 22f -> 4
                                axis.pixelsPerMinute * 60f < 40f -> 2
                                else -> 1
                            }
                            for (h in startHour..endHour) {
                                val x = axis.minuteToOffset(h * 60)
                                val isMajor = (h - startHour) % hourStep == 0 || h == endHour
                                drawLine(
                                    color = if (isMajor) palette.gridLineMajor else palette.gridLine,
                                    start = Offset(x, track1TopPx),
                                    end = Offset(x, totalHeightPx),
                                    strokeWidth = if (isMajor) 1.1f else 0.7f
                                )
                                // Small ruler tick along top of central axis band
                                drawLine(
                                    color = if (isMajor) palette.secondaryText.copy(alpha = 0.65f) else palette.mutedText.copy(alpha = 0.45f),
                                    start = Offset(x, axisTopPx),
                                    end = Offset(x, axisTopPx + if (isMajor) 8f else 4f),
                                    strokeWidth = if (isMajor) 1.3f else 0.9f
                                )
                            }

                            // Current time indicator line
                            if (currentMinuteOfDay != null && currentMinuteOfDay in axis.safeStartMinute..axis.safeEndMinute) {
                                val nowX = axis.minuteToOffset(currentMinuteOfDay)
                                drawLine(
                                    color = palette.nowLine,
                                    start = Offset(nowX, track1TopPx),
                                    end = Offset(nowX, totalHeightPx),
                                    strokeWidth = 2.2f
                                )
                                drawCircle(
                                    color = palette.nowLine,
                                    radius = 4.5f,
                                    center = Offset(nowX, axisTopPx + 4f)
                                )
                            }
                        }

                        // Hour labels along the shared central axis band
                        val labelStep = when {
                            axis.pixelsPerMinute * 60f < 20f -> 4
                            axis.pixelsPerMinute * 60f < 38f -> 2
                            else -> 1
                        }
                        for (h in startHour..endHour) {
                            if ((h - startHour) % labelStep != 0 && h != endHour) continue
                            val xPx = axis.minuteToOffset(h * 60)
                            val labelText = String.format("%02d:00", h)
                            val labelHalfPx = with(density) { 17.dp.toPx() }
                            val safeLeftPx = (xPx - labelHalfPx)
                                .coerceIn(2f, (axis.totalPixels - labelHalfPx * 2f).coerceAtLeast(2f))
                            Text(
                                text = labelText,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.secondaryText.copy(alpha = if (palette.isDark) 0.85f else 0.95f),
                                maxLines = 1,
                                modifier = Modifier.padding(
                                    start = with(density) { safeLeftPx.toDp() },
                                    top = headerHeightDp + trackHeightDp + 10.dp
                                )
                            )
                        }

                        // Prayer Markers Layer: top header pins + dashed gold lines drawn behind task boxes
                        HorizontalPrayerMarkerLayer(
                            strings = strings,
                            palette = palette,
                            visiblePrayers = visiblePrayers,
                            labelLayouts = labelLayouts,
                            completedPrayers = completedPrayers,
                            nextPrayerKey = nextPrayerKey,
                            use12HourFormat = use12HourFormat,
                            axis = axis,
                            headerHeightPx = headerHeightPx,
                            totalHeightPx = totalHeightPx,
                            onTogglePrayer = onTogglePrayer,
                            onShowPrayerInfo = onShowPrayerInfo
                        )

                        // Track 1: Prayer-linked Tasks (Opaque Emerald)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = headerHeightDp)
                                .height(trackHeightDp)
                                .padding(vertical = 6.dp)
                                .testTag("timeline_track_prayer_linked")
                        ) {
                            val usableTrackPx = with(density) { (trackHeightDp - 12.dp).toPx() }
                            if (layout.prayerTrackSegments.isEmpty()) {
                                Text(
                                    text = if (strings.isArabic) "لا توجد مهام مرتبطة بالصلاة" else "No prayer-linked tasks",
                                    fontSize = 11.sp,
                                    color = palette.mutedText,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                layout.prayerTrackSegments.forEach { seg ->
                                    TimelineTaskBox(
                                        segment = seg,
                                        strings = strings,
                                        palette = palette,
                                        prayerTimes = prayerTimes,
                                        use12HourFormat = use12HourFormat,
                                        axis = axis,
                                        isHorizontal = true,
                                        isEditMode = isEditMode,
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

                        // Track 2: Fixed-time Tasks (Opaque Purple)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = headerHeightDp + trackHeightDp + axisBandDp)
                                .height(trackHeightDp)
                                .padding(vertical = 6.dp)
                                .testTag("timeline_track_fixed")
                        ) {
                            val usableTrackPx = with(density) { (trackHeightDp - 12.dp).toPx() }
                            if (layout.fixedTrackSegments.isEmpty()) {
                                Text(
                                    text = if (strings.isArabic) "لا توجد مهام بأوقات ثابتة" else "No fixed-time tasks",
                                    fontSize = 11.sp,
                                    color = palette.mutedText,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                layout.fixedTrackSegments.forEach { seg ->
                                    TimelineTaskBox(
                                        segment = seg,
                                        strings = strings,
                                        palette = palette,
                                        prayerTimes = prayerTimes,
                                        use12HourFormat = use12HourFormat,
                                        axis = axis,
                                        isHorizontal = true,
                                        isEditMode = isEditMode,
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
                    }
                }
            }
        }
    }
}

@Composable
private fun VerticalDualTrackCanvas(
    strings: AppStrings,
    palette: TimelinePalette,
    prayerTimes: DayPrayerTimes,
    timedTasks: List<ResolvedTask>,
    completedPrayers: Set<PrayerKey>,
    nextPrayerKey: PrayerKey?,
    currentMinuteOfDay: Int?,
    use12HourFormat: Boolean,
    isEditMode: Boolean,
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
    val prayerGutterDp = 64.dp
    val axisRailWidthDp = 44.dp
    val fitViewportHeightDp = 560.dp

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("timeline_vertical_view")
    ) {
        val totalWidthDp = maxWidth
        val trackWidthDp = ((totalWidthDp - prayerGutterDp - axisRailWidthDp) / 2f).coerceAtLeast(100.dp)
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

        val labelSpanPx = with(density) { 26.dp.toPx() }
        val labelGapPx = with(density) { 3.dp.toPx() }
        val (visiblePrayers, labelLayouts) = remember(
            prayerTimes,
            axis,
            labelSpanPx,
            labelGapPx
        ) {
            computePrayerLabelPlan(
                prayerTimes = prayerTimes,
                axis = axis,
                labelSpanPx = labelSpanPx,
                labelGapPx = labelGapPx,
                maxTiers = 1
            )
        }

        val axisHeightDp = with(density) { axis.totalPixels.toDp() }
        val totalWidthPx = with(density) { totalWidthDp.toPx() }
        val gutterWidthPx = with(density) { prayerGutterDp.toPx() }
        val trackWidthPx = with(density) { trackWidthDp.toPx() }
        val axisRailWidthPx = with(density) { axisRailWidthDp.toPx() }
        val axisLeftPx = gutterWidthPx + trackWidthPx
        val track2LeftPx = axisLeftPx + axisRailWidthPx

        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Aligned track headers above gutter + Track 1 + Time axis + Track 2
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(prayerGutterDp)
                            .height(34.dp)
                            .background(palette.cardBackground)
                    ) {
                        Text(
                            text = if (strings.isArabic) "الصلاة" else "Prayer",
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.prayerPinGold
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(trackWidthDp)
                            .height(34.dp)
                            .background(palette.prayerRailFill)
                            .border(0.8.dp, palette.prayerRailBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Mosque,
                                contentDescription = null,
                                tint = palette.prayerTrackDot,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (strings.isArabic) "مرتبط بالصلاة" else "Prayer-linked",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.prayerRailText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(axisRailWidthDp)
                            .height(34.dp)
                            .background(palette.axisBackground)
                    ) {
                        Text(
                            text = if (strings.isArabic) "الوقت" else "Time",
                            fontSize = 9.5.sp,
                            color = palette.mutedText
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .width(trackWidthDp)
                            .height(34.dp)
                            .background(palette.fixedRailFill)
                            .border(0.8.dp, palette.fixedRailBorder)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = null,
                                tint = palette.fixedTrackDot,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = if (strings.isArabic) "أوقات ثابتة" else "Fixed",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.fixedRailText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Scrollable only when NOT in Fit mode (in Fit mode full range fits cleanly!)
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
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(axisHeightDp)
                    ) {
                        // Backgrounds, grid lines, and current-time line
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            drawRect(
                                color = palette.gridBandBackground,
                                topLeft = Offset(gutterWidthPx, 0f),
                                size = Size(trackWidthPx, size.height)
                            )
                            drawRect(
                                color = palette.axisBackground,
                                topLeft = Offset(axisLeftPx, 0f),
                                size = Size(axisRailWidthPx, size.height)
                            )
                            drawRect(
                                color = palette.gridBandBackground,
                                topLeft = Offset(track2LeftPx, 0f),
                                size = Size(trackWidthPx, size.height)
                            )
                            drawLine(
                                color = palette.trackDivider,
                                start = Offset(axisLeftPx, 0f),
                                end = Offset(axisLeftPx, size.height),
                                strokeWidth = 1.1f
                            )
                            drawLine(
                                color = palette.trackDivider,
                                start = Offset(track2LeftPx, 0f),
                                end = Offset(track2LeftPx, size.height),
                                strokeWidth = 1.1f
                            )

                            val hourStep = if (axis.pixelsPerMinute * 60f < 26f) 2 else 1
                            for (h in startHour..endHour) {
                                val y = axis.minuteToOffset(h * 60)
                                val isMajor = (h - startHour) % hourStep == 0 || h == endHour
                                drawLine(
                                    color = if (isMajor) palette.gridLineMajor else palette.gridLine,
                                    start = Offset(gutterWidthPx, y),
                                    end = Offset(totalWidthPx, y),
                                    strokeWidth = if (isMajor) 1.1f else 0.7f
                                )
                            }

                            if (currentMinuteOfDay != null && currentMinuteOfDay in axis.safeStartMinute..axis.safeEndMinute) {
                                val nowY = axis.minuteToOffset(currentMinuteOfDay)
                                drawLine(
                                    color = palette.nowLine,
                                    start = Offset(gutterWidthPx, nowY),
                                    end = Offset(totalWidthPx, nowY),
                                    strokeWidth = 2.2f
                                )
                                drawCircle(
                                    color = palette.nowLine,
                                    radius = 4.5f,
                                    center = Offset(axisLeftPx + axisRailWidthPx / 2f, nowY)
                                )
                            }
                        }

                        // Hour labels along center time rail
                        val hourStep = if (axis.pixelsPerMinute * 60f < 26f) 2 else 1
                        for (h in startHour..endHour) {
                            if ((h - startHour) % hourStep != 0 && h != endHour) continue
                            val yPx = axis.minuteToOffset(h * 60)
                            Text(
                                text = String.format("%02d:00", h),
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 8.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.secondaryText.copy(alpha = 0.85f),
                                modifier = Modifier.padding(
                                    start = prayerGutterDp + trackWidthDp + 4.dp,
                                    top = with(density) { (yPx + 2f).coerceIn(0f, (axis.totalPixels - 14f).coerceAtLeast(0f)).toDp() }
                                )
                            )
                        }

                        // Prayer Markers Layer: start gutter pins + dashed horizontal lines behind task boxes
                        VerticalPrayerMarkerLayer(
                            strings = strings,
                            palette = palette,
                            visiblePrayers = visiblePrayers,
                            labelLayouts = labelLayouts,
                            completedPrayers = completedPrayers,
                            nextPrayerKey = nextPrayerKey,
                            use12HourFormat = use12HourFormat,
                            axis = axis,
                            gutterWidthPx = gutterWidthPx,
                            totalWidthPx = totalWidthPx,
                            onTogglePrayer = onTogglePrayer,
                            onShowPrayerInfo = onShowPrayerInfo
                        )

                        // Track 1: Prayer-linked Tasks (LEFT column beside prayer gutter)
                        Box(
                            modifier = Modifier
                                .padding(start = prayerGutterDp)
                                .width(trackWidthDp)
                                .fillMaxHeight()
                                .padding(horizontal = 4.dp)
                                .testTag("timeline_track_prayer_linked")
                        ) {
                            val usableTrackPx = with(density) { (trackWidthDp - 8.dp).toPx() }
                            if (layout.prayerTrackSegments.isEmpty()) {
                                Text(
                                    text = if (strings.isArabic) "فارغ" else "Empty",
                                    fontSize = 10.sp,
                                    color = palette.mutedText,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                layout.prayerTrackSegments.forEach { seg ->
                                    TimelineTaskBox(
                                        segment = seg,
                                        strings = strings,
                                        palette = palette,
                                        prayerTimes = prayerTimes,
                                        use12HourFormat = use12HourFormat,
                                        axis = axis,
                                        isHorizontal = false,
                                        isEditMode = isEditMode,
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
                                .padding(start = prayerGutterDp + trackWidthDp + axisRailWidthDp)
                                .width(trackWidthDp)
                                .fillMaxHeight()
                                .padding(horizontal = 4.dp)
                                .testTag("timeline_track_fixed")
                        ) {
                            val usableTrackPx = with(density) { (trackWidthDp - 8.dp).toPx() }
                            if (layout.fixedTrackSegments.isEmpty()) {
                                Text(
                                    text = if (strings.isArabic) "فارغ" else "Empty",
                                    fontSize = 10.sp,
                                    color = palette.mutedText,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else {
                                layout.fixedTrackSegments.forEach { seg ->
                                    TimelineTaskBox(
                                        segment = seg,
                                        strings = strings,
                                        palette = palette,
                                        prayerTimes = prayerTimes,
                                        use12HourFormat = use12HourFormat,
                                        axis = axis,
                                        isHorizontal = false,
                                        isEditMode = isEditMode,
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
                    }
                }
            }
        }
    }
}
