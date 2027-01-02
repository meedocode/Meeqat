package com.example.domain

import com.example.model.PrayerOffsetDirection
import com.example.model.ResolvedTask
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Pure-Kotlin Timeline layout, axis geometry, visual conflict resolution,
 * drag/resize calculation, and responsive density engine.
 *
 * Strictly separates:
 * 1) Task data model ([ScheduledTask]) — never mutated or split by layout logic.
 * 2) Shared geometric time axis ([TimelineAxisScale]) — single source of truth for both tracks.
 * 3) Visual segmentation ([VisualTaskSegment]) — full containment breaks outer tasks visually.
 * 4) Conflict lane distribution ([laneIndex], [totalLanes]) — partial overlaps stay in same track.
 * 5) Completion state — preserved from [ResolvedTask.isCompleted].
 */
data class TimelineAxisScale(
    val startMinute: Int,
    val endMinute: Int,
    val totalPixels: Float
) {
    val safeStartMinute: Int = startMinute.coerceIn(0, 1435)
    val safeEndMinute: Int = endMinute.coerceIn(safeStartMinute + 60, 1440)
    val totalMinutes: Int = (safeEndMinute - safeStartMinute).coerceAtLeast(60)
    val pixelsPerMinute: Float = if (totalPixels > 0f) totalPixels / totalMinutes.toFloat() else 1f

    fun minuteToOffset(minute: Int): Float {
        return (minute - safeStartMinute).toFloat() * pixelsPerMinute
    }

    fun minuteToOffsetFloat(minute: Float): Float {
        return (minute - safeStartMinute.toFloat()) * pixelsPerMinute
    }

    fun durationToPixels(durationMinutes: Int): Float {
        return durationMinutes.coerceAtLeast(0).toFloat() * pixelsPerMinute
    }

    fun offsetToMinute(offsetPx: Float): Float {
        if (pixelsPerMinute <= 0f) return safeStartMinute.toFloat()
        return safeStartMinute.toFloat() + (offsetPx / pixelsPerMinute)
    }

    fun deltaPixelsToMinutes(deltaPx: Float): Float {
        if (pixelsPerMinute <= 0f) return 0f
        return deltaPx / pixelsPerMinute
    }

    fun isVisible(startMin: Int, endMin: Int): Boolean {
        return endMin > safeStartMinute && startMin < safeEndMinute
    }

    fun clampVisibleStart(startMin: Int): Int = startMin.coerceIn(safeStartMinute, safeEndMinute)
    fun clampVisibleEnd(endMin: Int): Int = endMin.coerceIn(safeStartMinute, safeEndMinute)
}

enum class TimelineTrackType {
    PRAYER_LINKED,
    FIXED
}

data class VisualTaskSegment(
    val segmentKey: String,
    val taskId: String,
    val resolved: ResolvedTask,
    val track: TimelineTrackType,
    val originalStartMinute: Int,
    val originalEndMinute: Int,
    val segmentStartMinute: Int,
    val segmentEndMinute: Int,
    val segmentIndex: Int,
    val segmentCount: Int,
    val isSplitOuter: Boolean,
    val isNestedInner: Boolean,
    val laneIndex: Int,
    val totalLanes: Int,
    val clippedStart: Boolean,
    val clippedEnd: Boolean
) {
    val segmentDurationMinutes: Int
        get() = (segmentEndMinute - segmentStartMinute).coerceAtLeast(0)
}

data class DualTrackTimelineLayout(
    val prayerTrackSegments: List<VisualTaskSegment>,
    val fixedTrackSegments: List<VisualTaskSegment>,
    val excludedUntimedCount: Int
)

enum class BoxDisplayLevel {
    FULL,
    COMPACT,
    MINIMAL,
    ICON_ONLY
}

data class BoxContentMetrics(
    val level: BoxDisplayLevel,
    val titleFontSizeSp: Float,
    val metaFontSizeSp: Float,
    val paddingDp: Float,
    val iconSizeDp: Float,
    val showTimeRange: Boolean,
    val showDurationOrOffset: Boolean,
    val showCheckbox: Boolean,
    val showTitle: Boolean,
    val maxTitleLines: Int
)

data class FixedDragResult(
    val startMinutes: Int,
    val durationMinutes: Int
)

data class PrayerLinkedDragResult(
    val offsetDirection: PrayerOffsetDirection,
    val offsetMinutes: Int,
    val durationMinutes: Int,
    val previewStartMinutes: Int,
    val previewEndMinutes: Int
)

/**
 * Result of non-overlapping label placement along the timeline axis.
 * [trueOffsetPx] stays pinned strictly to the real prayer time so the pin head
 * and dashed marker line never drift, while [labelCenterPx] and [tier] stagger
 * nearby labels cleanly to prevent collisions.
 */
data class PrayerLabelLayout(
    val key: String,
    val trueOffsetPx: Float,
    val labelCenterPx: Float,
    val tier: Int,
    val isStaggered: Boolean
)

object TimelineEngine {

    const val MIN_DURATION_MINUTES = 5
    const val MAX_DURATION_MINUTES = 720
    const val MAX_PRAYER_OFFSET_MINUTES = 180
    const val MIN_ZOOM_PERCENT = 50
    const val MAX_ZOOM_PERCENT = 400

    /**
     * Computes axis total pixel length so that [startMinute]..[endMinute] fits
     * cleanly inside [viewportPixels] with zero scroll needed (Fit Timeline mode),
     * or scales proportionally in manual zoom mode.
     */
    fun computeAxisLengthPx(
        viewportPixels: Float,
        fitMode: Boolean,
        zoomPercent: Int,
        startHour: Int,
        endHour: Int
    ): Float {
        val safeViewport = viewportPixels.coerceAtLeast(1f)
        if (fitMode) return safeViewport
        val clampedZoom = zoomPercent.coerceIn(MIN_ZOOM_PERCENT, MAX_ZOOM_PERCENT)
        val hours = (endHour - startHour).coerceAtLeast(1)
        // Base manual scale: 100% fits ~8 hours in viewport or viewport size if larger,
        // scaling linearly with zoomPercent for crisp zooming across phones & tablets.
        val hoursScaleFactor = (hours / 8f).coerceAtLeast(1f)
        val baseLength = safeViewport * hoursScaleFactor
        return (baseLength * (clampedZoom / 100f)).coerceAtLeast(safeViewport * 0.5f)
    }

    fun createAxisScale(
        startHour: Int,
        endHour: Int,
        viewportPixels: Float,
        fitMode: Boolean,
        zoomPercent: Int
    ): TimelineAxisScale {
        val safeStartMin = startHour.coerceIn(0, 22) * 60
        val safeEndMin = endHour.coerceIn((safeStartMin / 60) + 1, 24) * 60
        val totalPx = computeAxisLengthPx(
            viewportPixels = viewportPixels,
            fitMode = fitMode,
            zoomPercent = zoomPercent,
            startHour = safeStartMin / 60,
            endHour = safeEndMin / 60
        )
        return TimelineAxisScale(
            startMinute = safeStartMin,
            endMinute = safeEndMin,
            totalPixels = totalPx
        )
    }

    fun snapMinute(rawMinutes: Float, snapStep: Int): Int {
        val step = if (snapStep <= 1) 1 else snapStep
        return (rawMinutes / step.toFloat()).roundToInt() * step
    }

    /**
     * Separates tasks into ONLY two primary tracks:
     * - Track 1: [TaskTimeType.PRAYER_LINKED]
     * - Track 2: [TaskTimeType.FIXED]
     * [TaskTimeType.UNTIMED] tasks are intentionally excluded (never converted or dropped from DB).
     */
    fun buildDualTrackLayout(
        resolvedTasks: List<ResolvedTask>,
        axis: TimelineAxisScale
    ): DualTrackTimelineLayout {
        val untimedCount = resolvedTasks.count { it.task.timeType == TaskTimeType.UNTIMED }

        val prayerTasks = resolvedTasks.filter {
            it.task.timeType == TaskTimeType.PRAYER_LINKED &&
                it.resolvedStartMinutes != null &&
                it.resolvedEndMinutes != null
        }
        val fixedTasks = resolvedTasks.filter {
            it.task.timeType == TaskTimeType.FIXED &&
                it.resolvedStartMinutes != null &&
                it.resolvedEndMinutes != null
        }

        return DualTrackTimelineLayout(
            prayerTrackSegments = layoutSingleTrack(prayerTasks, TimelineTrackType.PRAYER_LINKED, axis),
            fixedTrackSegments = layoutSingleTrack(fixedTasks, TimelineTrackType.FIXED, axis),
            excludedUntimedCount = untimedCount
        )
    }

    private data class IntervalEntry(
        val resolved: ResolvedTask,
        val start: Int,
        val end: Int
    )

    private data class RawSegment(
        val entry: IntervalEntry,
        val segStart: Int,
        val segEnd: Int,
        val segIndex: Int,
        val segCount: Int,
        val isSplitOuter: Boolean,
        val isNestedInner: Boolean
    )

    /**
     * Resolves overlaps INSIDE a single primary track without adding primary tracks:
     * 1. Full containment: strictly nested tasks (`outer.start < inner.start && inner.end < outer.end`)
     *    visually carve gaps out of `outer`, splitting `outer` into multiple [VisualTaskSegment]s
     *    that share the exact same `taskId`. Multiple nested tasks are supported!
     *    If two nested tasks overlap each other, their union carves the outer task and the inner tasks
     *    share sub-lanes cleanly.
     * 2. Partial overlaps / identical start-end clusters: connected overlap components are assigned
     *    sub-lanes (`laneIndex` / `totalLanes`) via greedy interval graph coloring inside the track.
     */
    fun layoutSingleTrack(
        trackTasks: List<ResolvedTask>,
        track: TimelineTrackType,
        axis: TimelineAxisScale
    ): List<VisualTaskSegment> {
        val visibleEntries = trackTasks.mapNotNull { resolved ->
            val s = resolved.resolvedStartMinutes ?: return@mapNotNull null
            val e = resolved.resolvedEndMinutes ?: return@mapNotNull null
            if (e <= s) return@mapNotNull null
            if (!axis.isVisible(s, e)) return@mapNotNull null
            IntervalEntry(resolved = resolved, start = s, end = e)
        }.sortedWith(
            compareBy<IntervalEntry>(
                { it.start },
                { -(it.end - it.start) }, // longer outer tasks first
                { it.resolved.task.sortOrder },
                { it.resolved.task.createdAt },
                { it.resolved.task.id }
            )
        )

        if (visibleEntries.isEmpty()) return emptyList()

        // Step 1: Identify strict containment relationships.
        // An entry `inner` is strictly contained in `outer` when outer.start < inner.start && inner.end < outer.end.
        // Identical start/end or touching edges are NOT split (handled as sub-lanes if overlapping).
        val nestedCarversByOuter = mutableMapOf<Int, MutableList<Pair<Int, Int>>>()
        val isStrictlyContained = BooleanArray(visibleEntries.size)

        for (i in visibleEntries.indices) {
            val outer = visibleEntries[i]
            for (j in visibleEntries.indices) {
                if (i == j) continue
                val inner = visibleEntries[j]
                if (outer.start < inner.start && inner.end < outer.end) {
                    nestedCarversByOuter.getOrPut(i) { mutableListOf() }.add(inner.start to inner.end)
                    isStrictlyContained[j] = true
                }
            }
        }

        // Step 2: Emit raw visual segments (outer split by merged union of strictly contained intervals).
        val rawSegments = mutableListOf<RawSegment>()
        for (i in visibleEntries.indices) {
            val entry = visibleEntries[i]
            val carvers = nestedCarversByOuter[i]
            if (carvers.isNullOrEmpty()) {
                rawSegments.add(
                    RawSegment(
                        entry = entry,
                        segStart = entry.start,
                        segEnd = entry.end,
                        segIndex = 0,
                        segCount = 1,
                        isSplitOuter = false,
                        isNestedInner = isStrictlyContained[i]
                    )
                )
            } else {
                val mergedCarvers = mergeIntervals(carvers)
                val pieces = subtractIntervals(entry.start, entry.end, mergedCarvers)
                if (pieces.isEmpty()) {
                    rawSegments.add(
                        RawSegment(
                            entry = entry,
                            segStart = entry.start,
                            segEnd = entry.end,
                            segIndex = 0,
                            segCount = 1,
                            isSplitOuter = false,
                            isNestedInner = isStrictlyContained[i]
                        )
                    )
                } else {
                    pieces.forEachIndexed { idx, (ps, pe) ->
                        rawSegments.add(
                            RawSegment(
                                entry = entry,
                                segStart = ps,
                                segEnd = pe,
                                segIndex = idx,
                                segCount = pieces.size,
                                isSplitOuter = pieces.size > 1,
                                isNestedInner = isStrictlyContained[i]
                            )
                        )
                    }
                }
            }
        }

        // Step 3: Assign sub-lanes ONLY to segments that actually overlap in time!
        // Because outer segments were carved around strictly inner tasks, a single nested task
        // inside a big task has ZERO overlap -> both stay full-width (lane 0 of 1)!
        val sortedSegments = rawSegments.sortedWith(
            compareBy<RawSegment>(
                { it.segStart },
                { -(it.segEnd - it.segStart) },
                { it.entry.resolved.task.sortOrder },
                { it.entry.resolved.task.id },
                { it.segIndex }
            )
        )

        val clusters = buildOverlapClusters(sortedSegments)
        val result = mutableListOf<VisualTaskSegment>()

        for (cluster in clusters) {
            val laneEnds = mutableListOf<Int>()
            val assignedLanes = IntArray(cluster.size)

            for (idx in cluster.indices) {
                val seg = cluster[idx]
                var placedLane = -1
                for (laneIdx in laneEnds.indices) {
                    if (laneEnds[laneIdx] <= seg.segStart) {
                        placedLane = laneIdx
                        break
                    }
                }
                if (placedLane == -1) {
                    laneEnds.add(seg.segEnd)
                    placedLane = laneEnds.lastIndex
                } else {
                    laneEnds[placedLane] = seg.segEnd
                }
                assignedLanes[idx] = placedLane
            }

            val totalLanes = laneEnds.size.coerceAtLeast(1)
            for (idx in cluster.indices) {
                val seg = cluster[idx]
                val visStart = axis.clampVisibleStart(seg.segStart)
                val visEnd = axis.clampVisibleEnd(seg.segEnd)
                if (visEnd <= visStart) continue
                result.add(
                    VisualTaskSegment(
                        segmentKey = "${seg.entry.resolved.task.id}#${seg.segIndex}",
                        taskId = seg.entry.resolved.task.id,
                        resolved = seg.entry.resolved,
                        track = track,
                        originalStartMinute = seg.entry.start,
                        originalEndMinute = seg.entry.end,
                        segmentStartMinute = visStart,
                        segmentEndMinute = visEnd,
                        segmentIndex = seg.segIndex,
                        segmentCount = seg.segCount,
                        isSplitOuter = seg.isSplitOuter,
                        isNestedInner = seg.isNestedInner,
                        laneIndex = assignedLanes[idx],
                        totalLanes = totalLanes,
                        clippedStart = seg.segStart < axis.safeStartMinute,
                        clippedEnd = seg.segEnd > axis.safeEndMinute
                    )
                )
            }
        }

        return result.sortedWith(
            compareBy<VisualTaskSegment>(
                { it.segmentStartMinute },
                { it.laneIndex },
                { it.taskId },
                { it.segmentIndex }
            )
        )
    }

    private fun mergeIntervals(intervals: List<Pair<Int, Int>>): List<Pair<Int, Int>> {
        if (intervals.isEmpty()) return emptyList()
        val sorted = intervals.sortedWith(compareBy({ it.first }, { it.second }))
        val merged = mutableListOf<Pair<Int, Int>>()
        var curStart = sorted[0].first
        var curEnd = sorted[0].second
        for (i in 1 until sorted.size) {
            val (s, e) = sorted[i]
            if (s <= curEnd) {
                curEnd = max(curEnd, e)
            } else {
                merged.add(curStart to curEnd)
                curStart = s
                curEnd = e
            }
        }
        merged.add(curStart to curEnd)
        return merged
    }

    private fun subtractIntervals(
        outerStart: Int,
        outerEnd: Int,
        carvers: List<Pair<Int, Int>>
    ): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        var cursor = outerStart
        for ((cs, ce) in carvers) {
            val clampedStart = max(cs, outerStart)
            val clampedEnd = min(ce, outerEnd)
            if (clampedStart > cursor) {
                result.add(cursor to clampedStart)
            }
            cursor = max(cursor, clampedEnd)
        }
        if (cursor < outerEnd) {
            result.add(cursor to outerEnd)
        }
        return result
    }

    private fun buildOverlapClusters(sortedSegments: List<RawSegment>): List<List<RawSegment>> {
        if (sortedSegments.isEmpty()) return emptyList()
        val clusters = mutableListOf<MutableList<RawSegment>>()
        var currentCluster = mutableListOf(sortedSegments[0])
        var clusterMaxEnd = sortedSegments[0].segEnd

        for (i in 1 until sortedSegments.size) {
            val seg = sortedSegments[i]
            if (seg.segStart < clusterMaxEnd) {
                currentCluster.add(seg)
                clusterMaxEnd = max(clusterMaxEnd, seg.segEnd)
            } else {
                clusters.add(currentCluster)
                currentCluster = mutableListOf(seg)
                clusterMaxEnd = seg.segEnd
            }
        }
        clusters.add(currentCluster)
        return clusters
    }

    // -------------------------------------------------------------------------
    // Drag & Resize Math (Fixed & Prayer-linked without type conversion)
    // -------------------------------------------------------------------------

    fun computeFixedMove(
        origStartMinutes: Int,
        origDurationMinutes: Int,
        deltaMinutes: Float,
        snapStep: Int
    ): FixedDragResult {
        val safeDur = origDurationMinutes.coerceIn(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES)
        val maxStart = (1440 - safeDur).coerceAtLeast(0)
        val snappedStart = snapMinute(origStartMinutes + deltaMinutes, snapStep)
            .coerceIn(0, maxStart)
        return FixedDragResult(startMinutes = snappedStart, durationMinutes = safeDur)
    }

    fun computeFixedResizeStart(
        origStartMinutes: Int,
        origEndMinutes: Int,
        deltaMinutes: Float,
        snapStep: Int,
        minDuration: Int = MIN_DURATION_MINUTES
    ): FixedDragResult {
        val safeEnd = origEndMinutes.coerceIn(minDuration, 1440)
        val maxStart = (safeEnd - minDuration).coerceAtLeast(0)
        val minStart = max(0, safeEnd - MAX_DURATION_MINUTES)
        val snappedStart = snapMinute(origStartMinutes + deltaMinutes, snapStep)
            .coerceIn(minStart, maxStart)
        return FixedDragResult(
            startMinutes = snappedStart,
            durationMinutes = (safeEnd - snappedStart).coerceIn(minDuration, MAX_DURATION_MINUTES)
        )
    }

    fun computeFixedResizeEnd(
        origStartMinutes: Int,
        origDurationMinutes: Int,
        deltaMinutes: Float,
        snapStep: Int,
        minDuration: Int = MIN_DURATION_MINUTES
    ): FixedDragResult {
        val safeStart = origStartMinutes.coerceIn(0, 1440 - minDuration)
        val maxEnd = min(1440, safeStart + MAX_DURATION_MINUTES)
        val snappedEnd = snapMinute(safeStart + origDurationMinutes + deltaMinutes, snapStep)
            .coerceIn(safeStart + minDuration, maxEnd)
        return FixedDragResult(
            startMinutes = safeStart,
            durationMinutes = (snappedEnd - safeStart).coerceIn(minDuration, MAX_DURATION_MINUTES)
        )
    }

    /**
     * Moves a [TaskTimeType.PRAYER_LINKED] task preserving duration and type.
     * Crossing the prayer anchor smoothly flips [PrayerOffsetDirection] without ever
     * converting the task into [TaskTimeType.FIXED].
     */
    fun computePrayerLinkedMove(
        task: ScheduledTask,
        prayerAnchorMinute: Int,
        deltaMinutes: Float,
        snapStep: Int
    ): PrayerLinkedDragResult {
        val safeDur = task.durationMinutes.coerceIn(MIN_DURATION_MINUTES, MAX_DURATION_MINUTES)
        val currentSignedOffset = when (task.offsetDirection) {
            PrayerOffsetDirection.BEFORE -> -task.offsetMinutes.coerceAtLeast(0)
            PrayerOffsetDirection.AFTER -> task.offsetMinutes.coerceAtLeast(0)
        }
        val origStart = prayerAnchorMinute + currentSignedOffset
        val maxStart = (1440 - safeDur).coerceAtLeast(0)
        val desiredStart = snapMinute(origStart + deltaMinutes, snapStep)
            .coerceIn(
                max(0, prayerAnchorMinute - MAX_PRAYER_OFFSET_MINUTES),
                min(maxStart, prayerAnchorMinute + MAX_PRAYER_OFFSET_MINUTES)
            )
        val signedOffset = (desiredStart - prayerAnchorMinute)
            .coerceIn(-MAX_PRAYER_OFFSET_MINUTES, MAX_PRAYER_OFFSET_MINUTES)
        val newDirection = if (signedOffset < 0) PrayerOffsetDirection.BEFORE else PrayerOffsetDirection.AFTER
        val newOffset = abs(signedOffset)
        val finalStart = (prayerAnchorMinute + signedOffset).coerceIn(0, maxStart)
        val finalEnd = (finalStart + safeDur).coerceIn(finalStart + MIN_DURATION_MINUTES, 1440)
        return PrayerLinkedDragResult(
            offsetDirection = newDirection,
            offsetMinutes = newOffset,
            durationMinutes = safeDur,
            previewStartMinutes = finalStart,
            previewEndMinutes = finalEnd
        )
    }

    /**
     * Resizes/slides the START edge of a [TaskTimeType.PRAYER_LINKED] task:
     * - For [PrayerOffsetDirection.AFTER]: START is the near edge to prayer -> changes `offsetMinutes`
     *   while preserving `durationMinutes`.
     * - For [PrayerOffsetDirection.BEFORE]: START is the far edge from prayer -> changes `durationMinutes`
     *   while keeping the end (near) edge anchored! (Compatible with `TaskScheduler.resolveTask`:
     *   `rawStart = anchor - offsetMinutes`, `rawEnd = rawStart + durationMinutes`.)
     */
    fun computePrayerLinkedResizeStart(
        task: ScheduledTask,
        prayerAnchorMinute: Int,
        deltaMinutes: Float,
        snapStep: Int,
        minDuration: Int = MIN_DURATION_MINUTES
    ): PrayerLinkedDragResult {
        val safeDur = task.durationMinutes.coerceIn(minDuration, MAX_DURATION_MINUTES)
        return when (task.offsetDirection) {
            PrayerOffsetDirection.AFTER -> {
                val origStart = prayerAnchorMinute + task.offsetMinutes.coerceAtLeast(0)
                val maxStart = min(1440 - safeDur, prayerAnchorMinute + MAX_PRAYER_OFFSET_MINUTES)
                val minStart = max(0, prayerAnchorMinute)
                val newStart = snapMinute(origStart + deltaMinutes, snapStep)
                    .coerceIn(minStart, maxStart.coerceAtLeast(minStart))
                val newOffset = (newStart - prayerAnchorMinute).coerceIn(0, MAX_PRAYER_OFFSET_MINUTES)
                val finalEnd = (newStart + safeDur).coerceIn(newStart + minDuration, 1440)
                PrayerLinkedDragResult(
                    offsetDirection = PrayerOffsetDirection.AFTER,
                    offsetMinutes = newOffset,
                    durationMinutes = safeDur,
                    previewStartMinutes = newStart,
                    previewEndMinutes = finalEnd
                )
            }

            PrayerOffsetDirection.BEFORE -> {
                val origStart = prayerAnchorMinute - task.offsetMinutes.coerceAtLeast(0)
                val origEnd = (origStart + safeDur).coerceIn(minDuration, 1440)
                val minStart = max(0, max(prayerAnchorMinute - MAX_PRAYER_OFFSET_MINUTES, origEnd - MAX_DURATION_MINUTES))
                val maxStart = (origEnd - minDuration).coerceAtLeast(minStart)
                val newStart = snapMinute(origStart + deltaMinutes, snapStep)
                    .coerceIn(minStart, maxStart)
                val newOffset = (prayerAnchorMinute - newStart).coerceIn(0, MAX_PRAYER_OFFSET_MINUTES)
                val newDuration = (origEnd - newStart).coerceIn(minDuration, MAX_DURATION_MINUTES)
                PrayerLinkedDragResult(
                    offsetDirection = PrayerOffsetDirection.BEFORE,
                    offsetMinutes = newOffset,
                    durationMinutes = newDuration,
                    previewStartMinutes = newStart,
                    previewEndMinutes = origEnd
                )
            }
        }
    }

    /**
     * Resizes/slides the END edge of a [TaskTimeType.PRAYER_LINKED] task:
     * - For [PrayerOffsetDirection.AFTER]: END is the far edge from prayer -> changes `durationMinutes`
     *   while keeping `offsetMinutes` (near/start edge) anchored!
     * - For [PrayerOffsetDirection.BEFORE]: END is the near edge to prayer -> changes `offsetMinutes`
     *   while preserving `durationMinutes`!
     */
    fun computePrayerLinkedResizeEnd(
        task: ScheduledTask,
        prayerAnchorMinute: Int,
        deltaMinutes: Float,
        snapStep: Int,
        minDuration: Int = MIN_DURATION_MINUTES
    ): PrayerLinkedDragResult {
        val safeDur = task.durationMinutes.coerceIn(minDuration, MAX_DURATION_MINUTES)
        return when (task.offsetDirection) {
            PrayerOffsetDirection.AFTER -> {
                val origStart = (prayerAnchorMinute + task.offsetMinutes.coerceAtLeast(0)).coerceIn(0, 1440 - minDuration)
                val origEnd = origStart + safeDur
                val maxEnd = min(1440, origStart + MAX_DURATION_MINUTES)
                val newEnd = snapMinute(origEnd + deltaMinutes, snapStep)
                    .coerceIn(origStart + minDuration, maxEnd)
                val newDuration = (newEnd - origStart).coerceIn(minDuration, MAX_DURATION_MINUTES)
                PrayerLinkedDragResult(
                    offsetDirection = PrayerOffsetDirection.AFTER,
                    offsetMinutes = task.offsetMinutes.coerceIn(0, MAX_PRAYER_OFFSET_MINUTES),
                    durationMinutes = newDuration,
                    previewStartMinutes = origStart,
                    previewEndMinutes = newEnd
                )
            }

            PrayerOffsetDirection.BEFORE -> {
                val origStart = prayerAnchorMinute - task.offsetMinutes.coerceAtLeast(0)
                val origEnd = origStart + safeDur
                val desiredEnd = snapMinute(origEnd + deltaMinutes, snapStep)
                val newStartRaw = desiredEnd - safeDur
                val minStart = max(0, prayerAnchorMinute - MAX_PRAYER_OFFSET_MINUTES)
                val maxStart = min(1440 - safeDur, prayerAnchorMinute)
                val clampedStart = newStartRaw.coerceIn(minStart, maxStart.coerceAtLeast(minStart))
                val newOffset = (prayerAnchorMinute - clampedStart).coerceIn(0, MAX_PRAYER_OFFSET_MINUTES)
                val finalEnd = (clampedStart + safeDur).coerceIn(clampedStart + minDuration, 1440)
                PrayerLinkedDragResult(
                    offsetDirection = PrayerOffsetDirection.BEFORE,
                    offsetMinutes = newOffset,
                    durationMinutes = safeDur,
                    previewStartMinutes = clampedStart,
                    previewEndMinutes = finalEnd
                )
            }
        }
    }

    // -------------------------------------------------------------------------
    // Prayer Marker Label Collision Avoidance
    // -------------------------------------------------------------------------

    /**
     * Distributes prayer marker labels across [maxTiers] staggered rows/columns (and subtle
     * edge clamping) so nearby prayer names/times NEVER overlap while leaving every pin head
     * and dashed guide line locked strictly to its true time position ([PrayerLabelLayout.trueOffsetPx]).
     */
    fun layoutPrayerLabels(
        items: List<Pair<String, Float>>,
        totalSpanPx: Float,
        labelSpanPx: Float,
        labelGapPx: Float = 4f,
        maxTiers: Int = 2
    ): List<PrayerLabelLayout> {
        if (items.isEmpty()) return emptyList()
        val sorted = items.sortedBy { it.second }
        val safeSpan = labelSpanPx.coerceAtLeast(16f)
        val halfSpan = safeSpan / 2f
        val safeTotal = totalSpanPx.coerceAtLeast(safeSpan)
        val safeTiers = maxTiers.coerceAtLeast(1)

        // Track the rightmost occupied edge for each tier
        val tierLastEnd = FloatArray(safeTiers) { Float.NEGATIVE_INFINITY }

        return sorted.map { (key, truePx) ->
            // Clamp label center only within the visible axis bounds so text doesn't clip off edges
            val clampedCenter = truePx.coerceIn(halfSpan, (safeTotal - halfSpan).coerceAtLeast(halfSpan))
            val desiredStart = clampedCenter - halfSpan

            // Pick lowest tier where this label fits without overlapping the previous label on that tier
            var chosenTier = -1
            for (tier in 0 until safeTiers) {
                if (desiredStart >= tierLastEnd[tier] + labelGapPx) {
                    chosenTier = tier
                    break
                }
            }

            val finalTier: Int
            val finalCenter: Float
            if (chosenTier >= 0) {
                finalTier = chosenTier
                finalCenter = clampedCenter
            } else {
                // All tiers crowded at desiredStart: pick the tier that frees earliest and nudge minimally
                var bestTier = 0
                var earliestEnd = tierLastEnd[0]
                for (tier in 1 until safeTiers) {
                    if (tierLastEnd[tier] < earliestEnd) {
                        earliestEnd = tierLastEnd[tier]
                        bestTier = tier
                    }
                }
                finalTier = bestTier
                val minStart = earliestEnd + labelGapPx
                finalCenter = (minStart + halfSpan).coerceIn(
                    halfSpan,
                    (safeTotal - halfSpan).coerceAtLeast(halfSpan)
                )
            }

            tierLastEnd[finalTier] = finalCenter + halfSpan
            val shifted = finalTier > 0 || abs(finalCenter - truePx) > 2f
            PrayerLabelLayout(
                key = key,
                trueOffsetPx = truePx,
                labelCenterPx = finalCenter,
                tier = finalTier,
                isStaggered = shifted
            )
        }
    }

    // -------------------------------------------------------------------------
    // Responsive Zoom & Density Scaling
    // -------------------------------------------------------------------------

    /**
     * Scales text size, padding, icons, and visible detail density harmoniously
     * with BOTH actual box dimensions (widthDp/heightDp) AND manual zoom factor.
     */
    fun computeBoxContentMetrics(
        lengthDp: Float,
        thicknessDp: Float,
        zoomScale: Float,
        isHorizontalAxis: Boolean
    ): BoxContentMetrics {
        val clampedZoom = zoomScale.coerceIn(0.65f, 1.85f)
        val widthDp = if (isHorizontalAxis) lengthDp else thicknessDp
        val heightDp = if (isHorizontalAxis) thicknessDp else lengthDp

        val level = when {
            widthDp < 32f || heightDp < 20f -> BoxDisplayLevel.ICON_ONLY
            widthDp < 64f || heightDp < 32f -> BoxDisplayLevel.MINIMAL
            widthDp < 108f || heightDp < 48f -> BoxDisplayLevel.COMPACT
            else -> BoxDisplayLevel.FULL
        }

        // Smooth noticeable scaling with both zoom level and box geometry
        val zoomFactor = (0.72f + 0.34f * clampedZoom).coerceIn(0.90f, 1.35f)
        val heightScale = when {
            heightDp < 26f -> 0.80f
            heightDp < 38f -> 0.88f
            heightDp < 54f -> 0.96f
            else -> 1.0f
        }
        val widthScale = when {
            widthDp < 48f -> 0.82f
            widthDp < 78f -> 0.92f
            else -> 1.0f
        }
        val sizeScale = zoomFactor * min(heightScale, widthScale)

        val baseTitleSp = when (level) {
            BoxDisplayLevel.FULL -> 13.5f
            BoxDisplayLevel.COMPACT -> 11.8f
            BoxDisplayLevel.MINIMAL -> 10.6f
            BoxDisplayLevel.ICON_ONLY -> 10f
        }
        val scaledTitleSp = (baseTitleSp * sizeScale).coerceIn(9.5f, 17f)
        val scaledMetaSp = (10.2f * zoomFactor * heightScale).coerceIn(9f, 13f)

        val paddingDp = when (level) {
            BoxDisplayLevel.FULL -> (9f * zoomFactor).coerceIn(6f, 13f)
            BoxDisplayLevel.COMPACT -> (6f * zoomFactor).coerceIn(4f, 9f)
            BoxDisplayLevel.MINIMAL -> 3.5f
            BoxDisplayLevel.ICON_ONLY -> 2f
        }
        val iconSizeDp = when (level) {
            BoxDisplayLevel.FULL -> (16f * zoomFactor).coerceIn(14f, 22f)
            BoxDisplayLevel.COMPACT -> (13.5f * zoomFactor).coerceIn(12f, 16f)
            BoxDisplayLevel.MINIMAL -> 12f
            BoxDisplayLevel.ICON_ONLY -> 13f
        }

        return BoxContentMetrics(
            level = level,
            titleFontSizeSp = scaledTitleSp,
            metaFontSizeSp = scaledMetaSp,
            paddingDp = paddingDp,
            iconSizeDp = iconSizeDp,
            showTimeRange = level == BoxDisplayLevel.FULL ||
                (level == BoxDisplayLevel.COMPACT && heightDp >= 38f && widthDp >= 64f),
            showDurationOrOffset = level == BoxDisplayLevel.FULL && heightDp >= 64f && widthDp >= 112f,
            showCheckbox = level == BoxDisplayLevel.FULL && heightDp >= 48f && widthDp >= 96f,
            showTitle = level != BoxDisplayLevel.ICON_ONLY,
            maxTitleLines = when {
                level == BoxDisplayLevel.FULL && heightDp >= 74f -> 2
                else -> 1
            }
        )
    }

    /**
     * Generates a concise short label for very tight timeline boxes so titles
     * stay readable rather than collapsing to just "...".
     */
    fun shortLabel(title: String, maxChars: Int = 8): String {
        val clean = title.trim()
        if (clean.length <= maxChars) return clean
        val firstWord = clean.split(Regex("\\s+")).firstOrNull().orEmpty()
        return if (firstWord.length in 2..maxChars) firstWord else clean.take(maxChars).trimEnd()
    }
}
