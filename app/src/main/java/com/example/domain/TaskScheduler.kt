package com.example.domain

import com.example.model.DayPrayerTimes
import com.example.model.PrayerOffsetDirection
import com.example.model.RecurrenceType
import com.example.model.ResolvedTask
import com.example.model.ScheduledTask
import com.example.model.TaskTimeType

data class DayScheduleBreakdown(
    val timedTasks: List<ResolvedTask>,
    val untimedTasks: List<ResolvedTask>
)

object TaskScheduler {

    /**
     * Checks whether [task] applies on [dateIso] (YYYY-MM-DD), handling weekday repeats,
     * every-N-days intervals, bounded date ranges, and one-time tasks.
     */
    fun matchesDate(task: ScheduledTask, dateIso: String): Boolean {
        if (dateIso in task.excludedDatesIso) return false
        return when (task.recurrenceType) {
            RecurrenceType.ONE_TIME -> task.specificDateIso == dateIso

            RecurrenceType.WEEKDAYS -> {
                if (task.startDateIso != null && dateIso < task.startDateIso) return false
                if (task.endDateIso != null && dateIso > task.endDateIso) return false
                val jsDay = DateUtils.jsDayIndex(dateIso)
                if (task.timeType == TaskTimeType.UNTIMED && task.days.isEmpty()) {
                    true
                } else {
                    jsDay in task.days
                }
            }

            RecurrenceType.EVERY_N_DAYS -> {
                val start = task.startDateIso ?: return false
                if (dateIso < start) return false
                if (task.endDateIso != null && dateIso > task.endDateIso) return false
                val diff = DateUtils.daysBetween(start, dateIso)
                val interval = task.intervalDays.coerceIn(2, 365)
                diff >= 0 && diff % interval == 0
            }

            RecurrenceType.DATE_RANGE -> {
                val start = task.startDateIso ?: return false
                if (dateIso < start) return false
                if (task.endDateIso != null && dateIso > task.endDateIso) return false
                val jsDay = DateUtils.jsDayIndex(dateIso)
                task.days.isEmpty() || jsDay in task.days
            }
        }
    }

    /**
     * Checks whether [task] applies on [jsDayIndex] (0=Sun..6=Sat) for weekday-based tasks.
     */
    fun matchesDay(task: ScheduledTask, jsDayIndex: Int): Boolean {
        return when {
            task.recurrenceType == RecurrenceType.ONE_TIME -> false
            task.timeType == TaskTimeType.UNTIMED && task.days.isEmpty() -> true
            else -> jsDayIndex in task.days
        }
    }

    fun resolveTask(
        task: ScheduledTask,
        prayerTimes: DayPrayerTimes,
        isCompleted: Boolean = false
    ): ResolvedTask {
        return when (task.timeType) {
            TaskTimeType.UNTIMED -> ResolvedTask(
                task = task,
                resolvedStartMinutes = null,
                resolvedEndMinutes = null,
                isMidnightClamped = false,
                isCompleted = isCompleted
            )

            TaskTimeType.FIXED -> {
                val safeDuration = task.durationMinutes.coerceIn(5, 720)
                val safeStart = task.startMinutes.coerceIn(0, 1435)
                val rawEnd = safeStart + safeDuration
                val clampedEnd = rawEnd.coerceIn(safeStart + 5, 1440)
                ResolvedTask(
                    task = task,
                    resolvedStartMinutes = safeStart,
                    resolvedEndMinutes = clampedEnd,
                    isMidnightClamped = rawEnd > 1440,
                    isCompleted = isCompleted
                )
            }

            TaskTimeType.PRAYER_LINKED -> {
                val anchor = prayerTimes.timeFor(task.linkedPrayer)
                val signedOffset = when (task.offsetDirection) {
                    PrayerOffsetDirection.BEFORE -> -task.offsetMinutes.coerceAtLeast(0)
                    PrayerOffsetDirection.AFTER -> task.offsetMinutes.coerceAtLeast(0)
                }
                val rawStart = anchor + signedOffset
                val safeDuration = task.durationMinutes.coerceIn(5, 720)
                val clampedStart = rawStart.coerceIn(0, 1435)
                val rawEnd = clampedStart + safeDuration
                val clampedEnd = rawEnd.coerceIn(clampedStart + 5, 1440)
                val midnightAdjusted = rawStart < 0 || rawStart > 1435 || rawEnd > 1440
                ResolvedTask(
                    task = task,
                    resolvedStartMinutes = clampedStart,
                    resolvedEndMinutes = clampedEnd,
                    isMidnightClamped = midnightAdjusted,
                    isCompleted = isCompleted
                )
            }
        }
    }

    /**
     * Filters unified tasks (timed + untimed, recurring + one-time) matching [dateIso],
     * resolves times against [prayerTimes], attaches per-date completion, and splits timed vs untimed cleanly.
     */
    fun resolveAndSortDay(
        allTasks: List<ScheduledTask>,
        dateIso: String,
        prayerTimes: DayPrayerTimes,
        completedRecordIds: Set<String>
    ): DayScheduleBreakdown {
        val dayTasks = allTasks.filter { matchesDate(it, dateIso) }
        val resolved = dayTasks.map { task ->
            resolveTask(task, prayerTimes, isCompleted = task.id in completedRecordIds)
        }
        val timed = resolved
            .filter { it.resolvedStartMinutes != null }
            .sortedWith(
                compareBy<ResolvedTask>(
                    { it.resolvedStartMinutes ?: 0 },
                    { it.resolvedEndMinutes ?: 0 },
                    { it.task.sortOrder },
                    { it.task.createdAt }
                )
            )
        val untimed = resolved
            .filter { it.resolvedStartMinutes == null }
            .sortedWith(
                compareBy<ResolvedTask>(
                    { it.task.sortOrder },
                    { it.task.createdAt }
                )
            )
        return DayScheduleBreakdown(timedTasks = timed, untimedTasks = untimed)
    }
}
