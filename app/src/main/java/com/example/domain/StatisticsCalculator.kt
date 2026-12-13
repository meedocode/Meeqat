package com.example.domain

import com.example.model.PrayerKey
import com.example.model.RecurrenceType
import com.example.model.ScheduledTask
import com.example.model.StatsTimeframe
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.model.WeekSnapshot
import java.util.Locale

data class DailyCompletionStat(
    val dateIso: String,
    val shortLabel: String,
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val prayersCompleted: Int,
    val prayersTotal: Int
) {
    val unifiedCompleted: Int
        get() = tasksCompleted + prayersCompleted

    val unifiedTotal: Int
        get() = tasksTotal + prayersTotal

    val combinedRatio: Float
        get() {
            val total = unifiedTotal
            return if (total == 0) 0f else unifiedCompleted.toFloat() / total.toFloat()
        }

    val isPerfect: Boolean
        get() {
            val total = unifiedTotal
            return total > 0 && unifiedCompleted >= total
        }

    val hasAnyActivity: Boolean
        get() = tasksCompleted > 0 || prayersCompleted > 0
}

data class PeriodBucket(
    val key: String,
    val shortLabel: String,
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val prayersCompleted: Int,
    val prayersTotal: Int
) {
    val unifiedCompleted: Int
        get() = tasksCompleted + prayersCompleted

    val unifiedTotal: Int
        get() = tasksTotal + prayersTotal

    val taskRatio: Float
        get() = if (tasksTotal == 0) 0f else tasksCompleted.toFloat() / tasksTotal.toFloat()

    val prayerRatio: Float
        get() = if (prayersTotal == 0) 0f else prayersCompleted.toFloat() / prayersTotal.toFloat()

    val combinedRatio: Float
        get() {
            val total = unifiedTotal
            return if (total == 0) 0f else unifiedCompleted.toFloat() / total.toFloat()
        }
}

data class TaskConsistencyStat(
    val task: ScheduledTask,
    val completedDays: Int,
    val scheduledDays: Int
) {
    val rate: Float
        get() = if (scheduledDays == 0) 0f else completedDays.toFloat() / scheduledDays.toFloat()
}

data class PeriodAnalyticsSummary(
    val timeframe: StatsTimeframe,
    val periodTitle: String,
    val tasksCompleted: Int,
    val tasksTotal: Int,
    val prayersCompleted: Int,
    val prayersTotal: Int,
    val perfectDays: Int,
    val activeDays: Int,
    val evaluatedDays: Int,
    val bestStreak: Int,
    val buckets: List<PeriodBucket>,
    val daySummariesByDate: Map<String, DailyCompletionStat>,
    val yearHeatmapDays: List<DailyCompletionStat>,
    val taskConsistency: List<TaskConsistencyStat>
) {
    val unifiedCompleted: Int
        get() = tasksCompleted + prayersCompleted

    val unifiedTotal: Int
        get() = tasksTotal + prayersTotal

    val taskRate: Float
        get() = if (tasksTotal == 0) 0f else tasksCompleted.toFloat() / tasksTotal.toFloat()

    val prayerRate: Float
        get() = if (prayersTotal == 0) 0f else prayersCompleted.toFloat() / prayersTotal.toFloat()

    val combinedRate: Float
        get() {
            val total = unifiedTotal
            return if (total == 0) 0f else unifiedCompleted.toFloat() / total.toFloat()
        }
}

data class StatisticsSummary(
    val tasksCompleted7d: Int,
    val tasksTotal7d: Int,
    val prayersCompleted7d: Int,
    val prayersTotal7d: Int,
    val activeStreakDays: Int,
    val todayStat: DailyCompletionStat,
    val dailyStats7d: List<DailyCompletionStat>,
    val categoryTotals: Map<TaskCategory, Int>
) {
    val unifiedCompleted7d: Int
        get() = tasksCompleted7d + prayersCompleted7d

    val unifiedTotal7d: Int
        get() = tasksTotal7d + prayersTotal7d

    val unifiedCompletionRate: Float
        get() = if (unifiedTotal7d == 0) 0f else unifiedCompleted7d.toFloat() / unifiedTotal7d.toFloat()

    val taskCompletionRate: Float
        get() = if (tasksTotal7d == 0) 0f else tasksCompleted7d.toFloat() / tasksTotal7d.toFloat()

    val prayerCompletionRate: Float
        get() = if (prayersTotal7d == 0) 0f else prayersCompleted7d.toFloat() / prayersTotal7d.toFloat()
}

object StatisticsCalculator {

    fun prayerRecordId(key: PrayerKey): String = "prayer:${key.name}"

    fun extractCompletedPrayers(recordIds: Set<String>): Set<PrayerKey> {
        return PrayerKey.obligatory.filterTo(mutableSetOf()) { key ->
            prayerRecordId(key) in recordIds || "prayer:${key.name.lowercase()}" in recordIds
        }
    }

    fun computeDaySummary(
        dateIso: String,
        allTasks: List<ScheduledTask>,
        completionRecords: Map<String, Set<String>>,
        locale: Locale,
        weekSnapshots: Map<String, WeekSnapshot> = emptyMap()
    ): DailyCompletionStat {
        val effectiveTasks = tasksForDate(dateIso, allTasks, weekSnapshots)
        val dayTasks = effectiveTasks.filter { TaskScheduler.matchesDate(it, dateIso) }
        val recordSet = completionRecords[dateIso].orEmpty()
        val doneTasks = dayTasks.count { it.id in recordSet }
        val donePrayers = extractCompletedPrayers(recordSet).size
        return DailyCompletionStat(
            dateIso = dateIso,
            shortLabel = DateUtils.formatShortDayName(dateIso, locale),
            tasksCompleted = doneTasks,
            tasksTotal = dayTasks.size,
            prayersCompleted = donePrayers,
            prayersTotal = PrayerKey.obligatory.size
        )
    }

    fun compute(
        todayIso: String,
        allTasks: List<ScheduledTask>,
        completionRecords: Map<String, Set<String>>,
        locale: Locale
    ): StatisticsSummary {
        val last7Days = (-6..0).map { DateUtils.addDays(todayIso, it) }

        val dailyStats = last7Days.map { dateIso ->
            computeDaySummary(dateIso, allTasks, completionRecords, locale)
        }

        val tasksCompleted7d = dailyStats.sumOf { it.tasksCompleted }
        val tasksTotal7d = dailyStats.sumOf { it.tasksTotal }
        val prayersCompleted7d = dailyStats.sumOf { it.prayersCompleted }
        val prayersTotal7d = dailyStats.sumOf { it.prayersTotal }

        // Active streak: consecutive days ending today (or yesterday if today has 0 yet)
        var streak = 0
        var checkDate = todayIso
        var allowedSkipToday = true
        for (i in 0 until 365) {
            val summary = computeDaySummary(checkDate, allTasks, completionRecords, locale)
            if (summary.hasAnyActivity) {
                streak++
                allowedSkipToday = false
                checkDate = DateUtils.addDays(checkDate, -1)
            } else if (i == 0 && allowedSkipToday) {
                allowedSkipToday = false
                checkDate = DateUtils.addDays(checkDate, -1)
            } else {
                break
            }
        }

        val categoryTotals = allTasks
            .groupingBy { it.category }
            .eachCount()

        return StatisticsSummary(
            tasksCompleted7d = tasksCompleted7d,
            tasksTotal7d = tasksTotal7d,
            prayersCompleted7d = prayersCompleted7d,
            prayersTotal7d = prayersTotal7d,
            activeStreakDays = streak,
            todayStat = dailyStats.last(),
            dailyStats7d = dailyStats,
            categoryTotals = categoryTotals
        )
    }

    fun computePeriodAnalytics(
        timeframe: StatsTimeframe,
        todayIso: String,
        selectedWeekStartIso: String,
        selectedYear: Int,
        selectedMonth: Int,
        allTasks: List<ScheduledTask>,
        completionRecords: Map<String, Set<String>>,
        weekSnapshots: Map<String, WeekSnapshot>,
        locale: Locale
    ): PeriodAnalyticsSummary {
        val (todayYear, _, _) = DateUtils.yearMonthDay(todayIso)

        val dateRange: List<String>
        val periodTitle: String
        val yearHeatmapDays: List<DailyCompletionStat>
        val buckets: List<PeriodBucket>

        when (timeframe) {
            StatsTimeframe.WEEK -> {
                val weekDates = DateUtils.daysOfWeek(selectedWeekStartIso)
                dateRange = weekDates.filter { it <= todayIso }.ifEmpty { weekDates }
                periodTitle = DateUtils.formatWeekRange(selectedWeekStartIso, locale)
                yearHeatmapDays = emptyList()
                val weekDaySummaries = weekDates.map { d ->
                    if (d <= todayIso) {
                        computeDaySummary(d, allTasks, completionRecords, locale, weekSnapshots)
                    } else {
                        DailyCompletionStat(d, DateUtils.formatShortDayName(d, locale), 0, 0, 0, 0)
                    }
                }
                buckets = weekDaySummaries.map { s ->
                    PeriodBucket(
                        key = s.dateIso,
                        shortLabel = s.shortLabel,
                        tasksCompleted = s.tasksCompleted,
                        tasksTotal = s.tasksTotal,
                        prayersCompleted = s.prayersCompleted,
                        prayersTotal = s.prayersTotal
                    )
                }
                val daySummariesMap = weekDaySummaries.associateBy { it.dateIso }
                return finalizeSummary(
                    timeframe = timeframe,
                    periodTitle = periodTitle,
                    evaluatedDates = dateRange,
                    allTasks = allTasks,
                    completionRecords = completionRecords,
                    weekSnapshots = weekSnapshots,
                    daySummariesMap = daySummariesMap,
                    yearHeatmapDays = yearHeatmapDays,
                    buckets = buckets
                )
            }

            StatsTimeframe.MONTH -> {
                val allMonthDates = DateUtils.monthDays(selectedYear, selectedMonth)
                dateRange = allMonthDates.filter { it <= todayIso }
                periodTitle = DateUtils.formatMonthYear(selectedYear, selectedMonth, locale)
                yearHeatmapDays = emptyList()
                val monthSummaries = allMonthDates.map { d ->
                    if (d <= todayIso) {
                        computeDaySummary(d, allTasks, completionRecords, locale, weekSnapshots)
                    } else {
                        DailyCompletionStat(d, DateUtils.formatDayNumber(d), 0, 0, 0, 0)
                    }
                }
                val daySummariesMap = monthSummaries.associateBy { it.dateIso }
                buckets = monthSummaries.chunked(7).mapIndexed { idx, chunk ->
                    val label = "W${idx + 1}"
                    PeriodBucket(
                        key = label,
                        shortLabel = label,
                        tasksCompleted = chunk.sumOf { it.tasksCompleted },
                        tasksTotal = chunk.sumOf { it.tasksTotal },
                        prayersCompleted = chunk.sumOf { it.prayersCompleted },
                        prayersTotal = chunk.sumOf { it.prayersTotal }
                    )
                }
                return finalizeSummary(
                    timeframe = timeframe,
                    periodTitle = periodTitle,
                    evaluatedDates = dateRange,
                    allTasks = allTasks,
                    completionRecords = completionRecords,
                    weekSnapshots = weekSnapshots,
                    daySummariesMap = daySummariesMap,
                    yearHeatmapDays = yearHeatmapDays,
                    buckets = buckets
                )
            }

            StatsTimeframe.YEAR -> {
                val allYearDates = DateUtils.yearDays(selectedYear)
                dateRange = allYearDates.filter { it <= todayIso }
                periodTitle = selectedYear.toString()
                val daySummaries = allYearDates.map { d ->
                    if (d <= todayIso) {
                        computeDaySummary(d, allTasks, completionRecords, locale, weekSnapshots)
                    } else {
                        DailyCompletionStat(d, DateUtils.formatDayNumber(d), 0, 0, 0, 0)
                    }
                }
                val daySummariesMap = daySummaries.associateBy { it.dateIso }
                yearHeatmapDays = daySummaries
                buckets = (1..12).map { month ->
                    val mDays = DateUtils.monthDays(selectedYear, month).filter { it <= todayIso }
                    val mStats = mDays.mapNotNull { daySummariesMap[it] }
                    PeriodBucket(
                        key = "$selectedYear-$month",
                        shortLabel = DateUtils.formatShortMonth(month, locale),
                        tasksCompleted = mStats.sumOf { it.tasksCompleted },
                        tasksTotal = mStats.sumOf { it.tasksTotal },
                        prayersCompleted = mStats.sumOf { it.prayersCompleted },
                        prayersTotal = mStats.sumOf { it.prayersTotal }
                    )
                }
                return finalizeSummary(
                    timeframe = timeframe,
                    periodTitle = periodTitle,
                    evaluatedDates = dateRange,
                    allTasks = allTasks,
                    completionRecords = completionRecords,
                    weekSnapshots = weekSnapshots,
                    daySummariesMap = daySummariesMap,
                    yearHeatmapDays = yearHeatmapDays,
                    buckets = buckets
                )
            }

            StatsTimeframe.ALL_TIME -> {
                val recordYears = completionRecords.keys
                    .mapNotNull { it.take(4).toIntOrNull() }
                val snapshotYears = weekSnapshots.keys
                    .mapNotNull { it.take(4).toIntOrNull() }
                val minYear = (recordYears + snapshotYears + listOf(todayYear)).minOrNull() ?: todayYear
                val maxYear = maxOf(todayYear, (recordYears + listOf(todayYear)).maxOrNull() ?: todayYear)
                val years = (minYear..maxYear).toList()

                val earliestDate = (completionRecords.keys + weekSnapshots.keys)
                    .filter { it <= todayIso }
                    .minOrNull()
                    ?: DateUtils.monthStartIso(todayYear, 1)

                val allEvaluated = mutableListOf<String>()
                var cursor = earliestDate
                var guard = 0
                while (cursor <= todayIso && guard < 3650) {
                    allEvaluated.add(cursor)
                    cursor = DateUtils.addDays(cursor, 1)
                    guard++
                }
                if (allEvaluated.isEmpty()) allEvaluated.add(todayIso)

                val daySummariesMap = allEvaluated.associateWith { d ->
                    computeDaySummary(d, allTasks, completionRecords, locale, weekSnapshots)
                }

                buckets = years.map { yr ->
                    val yrPrefix = String.format(Locale.US, "%04d-", yr)
                    val yrStats = daySummariesMap.values.filter { it.dateIso.startsWith(yrPrefix) }
                    PeriodBucket(
                        key = yr.toString(),
                        shortLabel = yr.toString(),
                        tasksCompleted = yrStats.sumOf { it.tasksCompleted },
                        tasksTotal = yrStats.sumOf { it.tasksTotal },
                        prayersCompleted = yrStats.sumOf { it.prayersCompleted },
                        prayersTotal = yrStats.sumOf { it.prayersTotal }
                    )
                }
                periodTitle = if (years.size > 1) "${years.first()} – ${years.last()}" else todayYear.toString()

                return finalizeSummary(
                    timeframe = timeframe,
                    periodTitle = periodTitle,
                    evaluatedDates = allEvaluated,
                    allTasks = allTasks,
                    completionRecords = completionRecords,
                    weekSnapshots = weekSnapshots,
                    daySummariesMap = daySummariesMap,
                    yearHeatmapDays = emptyList(),
                    buckets = buckets
                )
            }
        }
    }

    private fun finalizeSummary(
        timeframe: StatsTimeframe,
        periodTitle: String,
        evaluatedDates: List<String>,
        allTasks: List<ScheduledTask>,
        completionRecords: Map<String, Set<String>>,
        weekSnapshots: Map<String, WeekSnapshot>,
        daySummariesMap: Map<String, DailyCompletionStat>,
        yearHeatmapDays: List<DailyCompletionStat>,
        buckets: List<PeriodBucket>
    ): PeriodAnalyticsSummary {
        val evaluatedStats = evaluatedDates.mapNotNull { daySummariesMap[it] }
        val tasksCompleted = evaluatedStats.sumOf { it.tasksCompleted }
        val tasksTotal = evaluatedStats.sumOf { it.tasksTotal }
        val prayersCompleted = evaluatedStats.sumOf { it.prayersCompleted }
        val prayersTotal = evaluatedStats.sumOf { it.prayersTotal }
        val perfectDays = evaluatedStats.count { it.isPerfect }
        val activeDays = evaluatedStats.count { it.hasAnyActivity }

        var bestStreak = 0
        var running = 0
        for (stat in evaluatedStats) {
            if (stat.hasAnyActivity) {
                running++
                if (running > bestStreak) bestStreak = running
            } else {
                running = 0
            }
        }

        val scheduledCounts = mutableMapOf<String, Int>()
        val completedCounts = mutableMapOf<String, Int>()
        for (dateIso in evaluatedDates) {
            val recordSet = completionRecords[dateIso].orEmpty()
            val effective = tasksForDate(dateIso, allTasks, weekSnapshots)
            for (t in effective) {
                if (TaskScheduler.matchesDate(t, dateIso)) {
                    scheduledCounts[t.id] = (scheduledCounts[t.id] ?: 0) + 1
                    if (t.id in recordSet) {
                        completedCounts[t.id] = (completedCounts[t.id] ?: 0) + 1
                    }
                }
            }
        }

        val consistency = allTasks
            .filter { it.recurrenceType != RecurrenceType.ONE_TIME }
            .map { task ->
                TaskConsistencyStat(
                    task = task,
                    completedDays = completedCounts[task.id] ?: 0,
                    scheduledDays = scheduledCounts[task.id] ?: 0
                )
            }.sortedWith(
                compareByDescending<TaskConsistencyStat> { it.completedDays }
                    .thenByDescending { it.rate }
                    .thenBy { it.task.sortOrder }
            )

        return PeriodAnalyticsSummary(
            timeframe = timeframe,
            periodTitle = periodTitle,
            tasksCompleted = tasksCompleted,
            tasksTotal = tasksTotal,
            prayersCompleted = prayersCompleted,
            prayersTotal = prayersTotal,
            perfectDays = perfectDays,
            activeDays = activeDays,
            evaluatedDays = evaluatedDates.size,
            bestStreak = bestStreak,
            buckets = buckets,
            daySummariesByDate = daySummariesMap,
            yearHeatmapDays = yearHeatmapDays,
            taskConsistency = consistency
        )
    }

    private fun tasksForDate(
        dateIso: String,
        currentTasks: List<ScheduledTask>,
        weekSnapshots: Map<String, WeekSnapshot>
    ): List<ScheduledTask> {
        if (weekSnapshots.isEmpty()) return currentTasks
        val matchingSnap = weekSnapshots.values.firstOrNull { snap ->
            dateIso >= snap.weekStartIso && dateIso <= DateUtils.addDays(snap.weekStartIso, 6)
        } ?: return currentTasks
        if (matchingSnap.tasks.isEmpty()) return currentTasks
        val existingIds = matchingSnap.tasks.mapTo(mutableSetOf()) { it.id }
        val extraTasks = currentTasks.filter {
            it.id !in existingIds && (
                (it.timeType == TaskTimeType.UNTIMED && it.days.isEmpty() && it.recurrenceType == RecurrenceType.WEEKDAYS) ||
                    (it.recurrenceType == RecurrenceType.ONE_TIME && it.specificDateIso == dateIso)
                )
        }
        return matchingSnap.tasks + extraTasks
    }
}
