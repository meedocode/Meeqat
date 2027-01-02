package com.example

import com.example.domain.BoxDisplayLevel
import com.example.domain.TaskScheduler
import com.example.domain.TimelineAxisScale
import com.example.domain.TimelineEngine
import com.example.domain.TimelineTrackType
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.model.PrayerOffsetDirection
import com.example.model.RecurrenceType
import com.example.model.ResolvedTask
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TimelineEngineUnitTest {

    private val samplePrayers = DayPrayerTimes(
        dateIso = "2026-12-01",
        fajr = 5 * 60,        // 05:00 (300)
        sunrise = 6 * 60 + 20,// 06:20 (380)
        dhuhr = 12 * 60,      // 12:00 (720)
        asr = 15 * 60 + 30,   // 15:30 (930)
        maghrib = 17 * 60 + 45,// 17:45 (1065)
        isha = 19 * 60 + 15   // 19:15 (1155)
    )

    private fun fixedResolved(
        id: String,
        start: Int,
        end: Int,
        title: String = id,
        completed: Boolean = false
    ): ResolvedTask {
        val task = ScheduledTask(
            id = id,
            title = title,
            timeType = TaskTimeType.FIXED,
            startMinutes = start,
            durationMinutes = (end - start).coerceAtLeast(5)
        )
        return ResolvedTask(
            task = task,
            resolvedStartMinutes = start,
            resolvedEndMinutes = end,
            isCompleted = completed
        )
    }

    private fun prayerResolved(
        id: String,
        prayer: PrayerKey,
        direction: PrayerOffsetDirection,
        offset: Int,
        duration: Int,
        title: String = id
    ): ResolvedTask {
        val task = ScheduledTask(
            id = id,
            title = title,
            timeType = TaskTimeType.PRAYER_LINKED,
            linkedPrayer = prayer,
            offsetDirection = direction,
            offsetMinutes = offset,
            durationMinutes = duration
        )
        return TaskScheduler.resolveTask(task, samplePrayers)
    }

    @Test
    fun sharedAxis_mapsIdenticalTimeToExactSameOffsetAcrossTracks() {
        val axis = TimelineAxisScale(startMinute = 4 * 60, endMinute = 24 * 60, totalPixels = 1200f)
        val pTask = prayerResolved("p1", PrayerKey.FAJR, PrayerOffsetDirection.AFTER, offset = 180, duration = 60) // 08:00-09:00
        val fTask = fixedResolved("f1", start = 8 * 60, end = 9 * 60) // 08:00-09:00

        val layout = TimelineEngine.buildDualTrackLayout(listOf(pTask, fTask), axis)
        val pSeg = layout.prayerTrackSegments.single()
        val fSeg = layout.fixedTrackSegments.single()

        assertEquals(8 * 60, pSeg.segmentStartMinute)
        assertEquals(8 * 60, fSeg.segmentStartMinute)
        assertEquals(
            axis.minuteToOffset(pSeg.segmentStartMinute),
            axis.minuteToOffset(fSeg.segmentStartMinute),
            0.0001f
        )
        assertEquals(240f, axis.minuteToOffset(8 * 60), 0.001f)
    }

    @Test
    fun fitMode_fitsRangeStrictlyToViewport_andManualZoomScalesProportionally() {
        val fitAxis = TimelineEngine.createAxisScale(
            startHour = 4,
            endHour = 24,
            viewportPixels = 400f,
            fitMode = true,
            zoomPercent = 250
        )
        assertEquals(400f, fitAxis.totalPixels, 0.001f)
        assertEquals(0f, fitAxis.minuteToOffset(4 * 60), 0.001f)
        assertEquals(400f, fitAxis.minuteToOffset(24 * 60), 0.001f)

        val zoom100 = TimelineEngine.createAxisScale(
            startHour = 4,
            endHour = 24,
            viewportPixels = 400f,
            fitMode = false,
            zoomPercent = 100
        )
        val zoom200 = TimelineEngine.createAxisScale(
            startHour = 4,
            endHour = 24,
            viewportPixels = 400f,
            fitMode = false,
            zoomPercent = 200
        )
        assertEquals(zoom100.totalPixels * 2f, zoom200.totalPixels, 0.001f)
        assertEquals(zoom100.pixelsPerMinute * 2f, zoom200.pixelsPerMinute, 0.001f)
    }

    @Test
    fun dualTrackSeparation_excludesUntimedTasksWithoutMutatingThem() {
        val axis = TimelineAxisScale(0, 1440, 1000f)
        val prayerTask = prayerResolved("p1", PrayerKey.DHUHR, PrayerOffsetDirection.AFTER, 15, 30)
        val fixedTask = fixedResolved("f1", 540, 600)
        val untimed = ResolvedTask(
            task = ScheduledTask(id = "u1", title = "Read", timeType = TaskTimeType.UNTIMED),
            resolvedStartMinutes = null,
            resolvedEndMinutes = null
        )

        val layout = TimelineEngine.buildDualTrackLayout(listOf(prayerTask, fixedTask, untimed), axis)
        assertEquals(1, layout.prayerTrackSegments.size)
        assertEquals(TimelineTrackType.PRAYER_LINKED, layout.prayerTrackSegments.first().track)
        assertEquals(1, layout.fixedTrackSegments.size)
        assertEquals(TimelineTrackType.FIXED, layout.fixedTrackSegments.first().track)
        assertEquals(1, layout.excludedUntimedCount)
        assertEquals(TaskTimeType.UNTIMED, untimed.task.timeType)
    }

    @Test
    fun fullContainment_splitsOuterTaskVisuallyKeepingSingleTaskId() {
        val axis = TimelineAxisScale(6 * 60, 18 * 60, 1200f)
        val uni = fixedResolved("uni", 8 * 60, 16 * 60, title = "University", completed = true)
        val quiz = fixedResolved("quiz", 10 * 60, 10 * 60 + 30, title = "Quiz")

        val segs = TimelineEngine.layoutSingleTrack(listOf(uni, quiz), TimelineTrackType.FIXED, axis)
        val uniSegs = segs.filter { it.taskId == "uni" }
        val quizSegs = segs.filter { it.taskId == "quiz" }

        assertEquals(2, uniSegs.size)
        assertEquals(8 * 60, uniSegs[0].segmentStartMinute)
        assertEquals(10 * 60, uniSegs[0].segmentEndMinute)
        assertEquals(10 * 60 + 30, uniSegs[1].segmentStartMinute)
        assertEquals(16 * 60, uniSegs[1].segmentEndMinute)
        assertTrue(uniSegs.all { it.isSplitOuter && it.segmentCount == 2 && it.totalLanes == 1 && it.resolved.isCompleted })

        assertEquals(1, quizSegs.size)
        assertTrue(quizSegs.single().isNestedInner)
        assertEquals(1, quizSegs.single().totalLanes)
    }

    @Test
    fun multipleNestedTasks_createThreeSegmentsAndRecomputeWhenMovedOrDeleted() {
        val axis = TimelineAxisScale(6 * 60, 18 * 60, 1200f)
        val uni = fixedResolved("uni", 8 * 60, 16 * 60)
        val break1 = fixedResolved("b1", 9 * 60, 9 * 60 + 30)
        val break2 = fixedResolved("b2", 12 * 60, 13 * 60)

        val segs3 = TimelineEngine.layoutSingleTrack(listOf(uni, break1, break2), TimelineTrackType.FIXED, axis)
        val uni3 = segs3.filter { it.taskId == "uni" }
        assertEquals(3, uni3.size)
        assertEquals(8 * 60 to 9 * 60, uni3[0].segmentStartMinute to uni3[0].segmentEndMinute)
        assertEquals((9 * 60 + 30) to 12 * 60, uni3[1].segmentStartMinute to uni3[1].segmentEndMinute)
        assertEquals(13 * 60 to 16 * 60, uni3[2].segmentStartMinute to uni3[2].segmentEndMinute)

        // Move break1 -> splits recalculate automatically
        val movedBreak1 = fixedResolved("b1", 10 * 60, 10 * 60 + 30)
        val segsMoved = TimelineEngine.layoutSingleTrack(listOf(uni, movedBreak1, break2), TimelineTrackType.FIXED, axis)
        assertEquals(10 * 60, segsMoved.filter { it.taskId == "uni" }[0].segmentEndMinute)

        // Delete both inner tasks -> single continuous segment restored
        val segsAlone = TimelineEngine.layoutSingleTrack(listOf(uni), TimelineTrackType.FIXED, axis)
        assertEquals(1, segsAlone.size)
        assertFalse(segsAlone.single().isSplitOuter)
        assertEquals(8 * 60, segsAlone.single().segmentStartMinute)
        assertEquals(16 * 60, segsAlone.single().segmentEndMinute)
    }

    @Test
    fun partialOverlapsAndThreePlusCluster_distributeSubLanesWithoutHidingTasks() {
        val axis = TimelineAxisScale(0, 1440, 1440f)
        // Pure 3-way partial overlap (no task strictly contains another)
        val t1 = fixedResolved("t1", 9 * 60, 10 * 60 + 30)
        val t2 = fixedResolved("t2", 10 * 60, 11 * 60 + 30)
        val t3 = fixedResolved("t3", 10 * 60 + 15, 12 * 60)

        val segs = TimelineEngine.layoutSingleTrack(listOf(t1, t2, t3), TimelineTrackType.FIXED, axis)
        assertEquals(3, segs.size)
        assertTrue(segs.all { it.totalLanes == 3 })
        assertEquals(setOf(0, 1, 2), segs.map { it.laneIndex }.toSet())

        // Mixed containment + partial overlap (m3 is strictly inside m2, while m1 overlaps m2 & m3)
        val m1 = fixedResolved("m1", 9 * 60, 11 * 60)
        val m2 = fixedResolved("m2", 10 * 60, 12 * 60)
        val m3 = fixedResolved("m3", 10 * 60 + 15, 11 * 60 + 30)
        val mixedSegs = TimelineEngine.layoutSingleTrack(listOf(m1, m2, m3), TimelineTrackType.FIXED, axis)
        assertEquals(4, mixedSegs.size)
        assertEquals(2, mixedSegs.count { it.taskId == "m2" && it.isSplitOuter })
        assertEquals(setOf("m1", "m2", "m3"), mixedSegs.map { it.taskId }.toSet())
    }

    @Test
    fun identicalStartEndTasks_andTouchingEdges_handledCleanly() {
        val axis = TimelineAxisScale(0, 1440, 1440f)
        val same1 = fixedResolved("s1", 10 * 60, 11 * 60)
        val same2 = fixedResolved("s2", 10 * 60, 11 * 60)
        val sameSegs = TimelineEngine.layoutSingleTrack(listOf(same1, same2), TimelineTrackType.FIXED, axis)
        assertEquals(2, sameSegs.size)
        assertTrue(sameSegs.none { it.isSplitOuter })
        assertEquals(setOf(0, 1), sameSegs.map { it.laneIndex }.toSet())

        val touch1 = fixedResolved("a", 8 * 60, 9 * 60)
        val touch2 = fixedResolved("b", 9 * 60, 10 * 60)
        val touchSegs = TimelineEngine.layoutSingleTrack(listOf(touch1, touch2), TimelineTrackType.FIXED, axis)
        assertEquals(2, touchSegs.size)
        assertTrue(touchSegs.all { it.totalLanes == 1 && it.laneIndex == 0 })
    }

    @Test
    fun veryShortTask_andMidnightBoundary_stayValid() {
        val axis = TimelineAxisScale(0, 1440, 1440f)
        val shortTask = fixedResolved("short", 8 * 60, 8 * 60 + 5)
        val seg = TimelineEngine.layoutSingleTrack(listOf(shortTask), TimelineTrackType.FIXED, axis).single()
        assertEquals(5, seg.segmentDurationMinutes)

        val clampedMove = TimelineEngine.computeFixedMove(
            origStartMinutes = 23 * 60,
            origDurationMinutes = 90,
            deltaMinutes = 60f,
            snapStep = 5
        )
        assertEquals(22 * 60 + 30, clampedMove.startMinutes)
        assertEquals(90, clampedMove.durationMinutes)
    }

    @Test
    fun fixedMoveAndResize_respectSnapAndMinimumDuration() {
        val moved5 = TimelineEngine.computeFixedMove(480, 60, deltaMinutes = 13f, snapStep = 5)
        assertEquals(495, moved5.startMinutes)
        assertEquals(60, moved5.durationMinutes)

        val moved1 = TimelineEngine.computeFixedMove(480, 60, deltaMinutes = 13f, snapStep = 1)
        assertEquals(493, moved1.startMinutes)

        val resizedStart = TimelineEngine.computeFixedResizeStart(480, 540, deltaMinutes = 20f, snapStep = 5)
        assertEquals(500, resizedStart.startMinutes)
        assertEquals(40, resizedStart.durationMinutes)

        val clampedStart = TimelineEngine.computeFixedResizeStart(480, 540, deltaMinutes = 100f, snapStep = 5)
        assertEquals(535, clampedStart.startMinutes)
        assertEquals(5, clampedStart.durationMinutes)

        val resizedEnd = TimelineEngine.computeFixedResizeEnd(480, 60, deltaMinutes = 27f, snapStep = 5)
        assertEquals(480, resizedEnd.startMinutes)
        assertEquals(85, resizedEnd.durationMinutes)
    }

    @Test
    fun prayerLinkedAfter_moveResizeNearAndFar_matchTaskScheduler() {
        val task = ScheduledTask(
            id = "p_after",
            title = "Quran",
            timeType = TaskTimeType.PRAYER_LINKED,
            linkedPrayer = PrayerKey.FAJR,
            offsetDirection = PrayerOffsetDirection.AFTER,
            offsetMinutes = 15,
            durationMinutes = 30
        )
        val anchor = samplePrayers.fajr // 300

        // Move +20m -> offset 35, duration 30
        val moved = TimelineEngine.computePrayerLinkedMove(task, anchor, 20f, snapStep = 5)
        assertEquals(PrayerOffsetDirection.AFTER, moved.offsetDirection)
        assertEquals(35, moved.offsetMinutes)
        assertEquals(30, moved.durationMinutes)
        val resolvedMoved = TaskScheduler.resolveTask(
            task.copy(offsetDirection = moved.offsetDirection, offsetMinutes = moved.offsetMinutes, durationMinutes = moved.durationMinutes),
            samplePrayers
        )
        assertEquals(moved.previewStartMinutes, resolvedMoved.resolvedStartMinutes)
        assertEquals(moved.previewEndMinutes, resolvedMoved.resolvedEndMinutes)

        // Near edge (START) +10m -> offset 25, duration stays 30
        val near = TimelineEngine.computePrayerLinkedResizeStart(task, anchor, 10f, snapStep = 5)
        assertEquals(25, near.offsetMinutes)
        assertEquals(30, near.durationMinutes)

        // Far edge (END) +20m -> offset stays 15, duration 50
        val far = TimelineEngine.computePrayerLinkedResizeEnd(task, anchor, 20f, snapStep = 5)
        assertEquals(15, far.offsetMinutes)
        assertEquals(50, far.durationMinutes)
    }

    @Test
    fun prayerLinkedBefore_moveResizeNearAndFar_andCrossPrayerFlip() {
        val task = ScheduledTask(
            id = "p_before",
            title = "Prep",
            timeType = TaskTimeType.PRAYER_LINKED,
            linkedPrayer = PrayerKey.DHUHR,
            offsetDirection = PrayerOffsetDirection.BEFORE,
            offsetMinutes = 60,
            durationMinutes = 30
        )
        val anchor = samplePrayers.dhuhr // 720 -> currently 660..690

        // Near edge (END) +15m -> closer to prayer: offset 45, duration preserved 30 (675..705)
        val near = TimelineEngine.computePrayerLinkedResizeEnd(task, anchor, 15f, snapStep = 5)
        assertEquals(PrayerOffsetDirection.BEFORE, near.offsetDirection)
        assertEquals(45, near.offsetMinutes)
        assertEquals(30, near.durationMinutes)
        assertEquals(675, near.previewStartMinutes)
        assertEquals(705, near.previewEndMinutes)

        // Far edge (START) -15m -> extends duration away from prayer: offset 75, duration 45 (645..690)
        val far = TimelineEngine.computePrayerLinkedResizeStart(task, anchor, -15f, snapStep = 5)
        assertEquals(PrayerOffsetDirection.BEFORE, far.offsetDirection)
        assertEquals(75, far.offsetMinutes)
        assertEquals(45, far.durationMinutes)
        assertEquals(645, far.previewStartMinutes)
        assertEquals(690, far.previewEndMinutes)

        // Move across prayer anchor (+80m from 660 -> 740 = 20m AFTER Dhuhr)
        val flipped = TimelineEngine.computePrayerLinkedMove(task, anchor, 80f, snapStep = 5)
        assertEquals(PrayerOffsetDirection.AFTER, flipped.offsetDirection)
        assertEquals(20, flipped.offsetMinutes)
        assertEquals(30, flipped.durationMinutes)
    }

    @Test
    fun taskScheduler_respectsExcludedDatesIsoForRecurringOverrides() {
        val recurring = ScheduledTask(
            id = "rec",
            title = "Standup",
            days = (0..6).toSet(),
            recurrenceType = RecurrenceType.WEEKDAYS,
            excludedDatesIso = setOf("2026-12-02"),
            timeType = TaskTimeType.FIXED
        )
        assertTrue(TaskScheduler.matchesDate(recurring, "2026-12-01"))
        assertFalse(TaskScheduler.matchesDate(recurring, "2026-12-02"))
        assertTrue(TaskScheduler.matchesDate(recurring, "2026-12-03"))
    }

    @Test
    fun responsiveBoxMetrics_scaleDensityAndTypographyAcrossSizes() {
        val iconOnly = TimelineEngine.computeBoxContentMetrics(18f, 60f, 1.0f, isHorizontalAxis = true)
        assertEquals(BoxDisplayLevel.ICON_ONLY, iconOnly.level)
        assertFalse(iconOnly.showTitle)

        val minimal = TimelineEngine.computeBoxContentMetrics(50f, 60f, 1.0f, isHorizontalAxis = true)
        assertEquals(BoxDisplayLevel.MINIMAL, minimal.level)
        assertTrue(minimal.showTitle)
        assertFalse(minimal.showTimeRange)

        val compact = TimelineEngine.computeBoxContentMetrics(100f, 65f, 1.0f, isHorizontalAxis = true)
        assertEquals(BoxDisplayLevel.COMPACT, compact.level)
        assertTrue(compact.showTimeRange)

        val full = TimelineEngine.computeBoxContentMetrics(180f, 96f, 1.4f, isHorizontalAxis = true)
        assertEquals(BoxDisplayLevel.FULL, full.level)
        assertTrue(full.showTimeRange)
        assertTrue(full.showDurationOrOffset)
        assertTrue(full.showCheckbox)
        assertTrue(full.titleFontSizeSp >= minimal.titleFontSizeSp)
        assertEquals("محاضرة", TimelineEngine.shortLabel("محاضرة الرياضيات المتقدمة", maxChars = 10))
    }

    @Test
    fun prayerLabelLayout_staggersClosePrayersWithoutMovingTruePinOffsets() {
        // Fajr (100px) & Sunrise (112px) are way closer than labelSpanPx (46px)
        val layouts = TimelineEngine.layoutPrayerLabels(
            items = listOf(
                "FAJR" to 100f,
                "SUNRISE" to 112f,
                "DHUHR" to 210f,
                "ASR" to 290f,
                "MAGHRIB" to 330f,
                "ISHA" to 344f
            ),
            totalSpanPx = 360f,
            labelSpanPx = 46f,
            labelGapPx = 4f,
            maxTiers = 2
        )
        val byKey = layouts.associateBy { it.key }
        // True pin offsets MUST NEVER drift from exact prayer time positions
        assertEquals(100f, byKey.getValue("FAJR").trueOffsetPx, 0.001f)
        assertEquals(112f, byKey.getValue("SUNRISE").trueOffsetPx, 0.001f)
        assertEquals(330f, byKey.getValue("MAGHRIB").trueOffsetPx, 0.001f)
        assertEquals(344f, byKey.getValue("ISHA").trueOffsetPx, 0.001f)

        // Nearby pairs MUST be placed on different tiers so labels never collide on the same row
        assertTrue(byKey.getValue("FAJR").tier != byKey.getValue("SUNRISE").tier)
        assertTrue(byKey.getValue("MAGHRIB").tier != byKey.getValue("ISHA").tier)

        // Within every single tier, no two labels overlap
        for (tier in 0..1) {
            val onTier = layouts.filter { it.tier == tier }.sortedBy { it.labelCenterPx }
            for (i in 1 until onTier.size) {
                val prevEnd = onTier[i - 1].labelCenterPx + 23f
                val currStart = onTier[i].labelCenterPx - 23f
                assertTrue(
                    "Labels overlap on tier $tier: ${onTier[i - 1].key} ($prevEnd) vs ${onTier[i].key} ($currStart)",
                    currStart >= prevEnd - 0.1f
                )
            }
        }
    }

    @Test
    fun verticalAndZoomMetrics_scaleTextMeaningfullyAndStayCompactWhenSmall() {
        val smallVert = TimelineEngine.computeBoxContentMetrics(
            lengthDp = 24f,
            thicknessDp = 120f,
            zoomScale = 0.8f,
            isHorizontalAxis = false
        )
        assertEquals(BoxDisplayLevel.MINIMAL, smallVert.level)
        assertFalse(smallVert.showTimeRange)

        val zoomLow = TimelineEngine.computeBoxContentMetrics(
            lengthDp = 96f,
            thicknessDp = 140f,
            zoomScale = 0.75f,
            isHorizontalAxis = false
        )
        val zoomHigh = TimelineEngine.computeBoxContentMetrics(
            lengthDp = 160f,
            thicknessDp = 140f,
            zoomScale = 1.6f,
            isHorizontalAxis = false
        )
        assertTrue(zoomHigh.titleFontSizeSp > zoomLow.titleFontSizeSp + 2.0f)
        assertTrue(zoomHigh.paddingDp >= zoomLow.paddingDp)
    }
}
