package com.example

import com.example.domain.AchievementEngine
import com.example.domain.DateUtils
import com.example.domain.PrayerCalculator
import com.example.domain.StatisticsCalculator
import com.example.domain.TaskScheduler
import com.example.model.AsrMethod
import java.util.Locale
import com.example.model.CalculationMethod
import com.example.model.GoalMetricType
import com.example.model.ManualPrayerTimes
import com.example.model.PrayerKey
import com.example.model.PrayerMode
import com.example.model.PrayerOffsetDirection
import com.example.model.PrayerSettings
import com.example.model.RecurrenceType
import com.example.model.ScheduledTask
import com.example.model.StatsTimeframe
import com.example.model.TaskTimeType
import com.example.model.UserGoal
import com.example.model.WeekStartDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {

    @Test
    fun minutesToTime_preserves2400WithoutWrapping() {
        assertEquals("24:00", DateUtils.minutesToTime(1440, allow2400 = true))
        assertEquals("23:59", DateUtils.minutesToTime(1440, allow2400 = false))
        assertEquals("00:00", DateUtils.minutesToTime(-30, allow2400 = true))
    }

    @Test
    fun formatDisplayTime_supports12HourAnd24HourFormats() {
        assertEquals("00:00", DateUtils.formatDisplayTime(0, use12Hour = false, isArabic = false))
        assertEquals("13:05", DateUtils.formatDisplayTime(13 * 60 + 5, use12Hour = false, isArabic = false))
        assertEquals("12:00 AM", DateUtils.formatDisplayTime(0, use12Hour = true, isArabic = false))
        assertEquals("1:05 PM", DateUtils.formatDisplayTime(13 * 60 + 5, use12Hour = true, isArabic = false))
        assertEquals("12:00 AM", DateUtils.formatDisplayTime(1440, use12Hour = true, isArabic = false))
        assertEquals("1:05 م", DateUtils.formatDisplayTime(13 * 60 + 5, use12Hour = true, isArabic = true))
    }

    @Test
    fun weekStartIso_respectsSaturdaySundayMonday() {
        // 2026-06-17 is Wednesday (jsDayIndex = 3)
        assertEquals(3, DateUtils.jsDayIndex("2026-06-17"))
        assertEquals("2026-06-13", DateUtils.weekStartIso("2026-06-17", WeekStartDay.SATURDAY))
        assertEquals("2026-06-14", DateUtils.weekStartIso("2026-06-17", WeekStartDay.SUNDAY))
        assertEquals("2026-06-15", DateUtils.weekStartIso("2026-06-17", WeekStartDay.MONDAY))
    }

    @Test
    fun prayerCalculator_makkahIshaIs90MinutesAfterMaghrib_andHanafiAsrIsLater() {
        val shafiSettings = PrayerSettings(
            latitude = 21.4225,
            longitude = 39.8262,
            timezoneOffsetHours = 3.0,
            method = CalculationMethod.MAKKAH,
            asrMethod = AsrMethod.SHAFI
        )
        val hanafiSettings = shafiSettings.copy(asrMethod = AsrMethod.HANAFI)

        val shafiTimes = PrayerCalculator.calculatePrayerTimes("2026-06-15", shafiSettings)
        val hanafiTimes = PrayerCalculator.calculatePrayerTimes("2026-06-15", hanafiSettings)

        assertEquals(shafiTimes.maghrib + 90, shafiTimes.isha)
        assertTrue(hanafiTimes.asr > shafiTimes.asr)
    }

    @Test
    fun prayerCalculator_tehranAndManualModeResolveAccurately() {
        val tehranSettings = PrayerSettings(
            prayerMode = PrayerMode.AUTO,
            latitude = 35.6892,
            longitude = 51.3890,
            timezoneOffsetHours = 3.5,
            method = CalculationMethod.TEHRAN
        )
        val tehranTimes = PrayerCalculator.resolvePrayerTimes("2026-05-01", tehranSettings)
        assertTrue(tehranTimes.fajr in 0..tehranTimes.sunrise)
        assertTrue(tehranTimes.isha > tehranTimes.maghrib)

        val manualSettings = tehranSettings.copy(
            prayerMode = PrayerMode.MANUAL,
            manualPrayerTimes = ManualPrayerTimes(
                fajr = "04:10",
                sunrise = "05:45",
                dhuhr = "12:15",
                asr = "15:50",
                maghrib = "18:45",
                isha = "20:05"
            )
        )
        val manualTimes = PrayerCalculator.resolvePrayerTimes("2026-05-01", manualSettings)
        assertEquals(250, manualTimes.fajr)
        assertEquals(345, manualTimes.sunrise)
        assertEquals(735, manualTimes.dhuhr)
        assertEquals(950, manualTimes.asr)
        assertEquals(1125, manualTimes.maghrib)
        assertEquals(1205, manualTimes.isha)
    }

    @Test
    fun prayerCalculator_highLatitudeFallbackProducesValidOrderedTimes() {
        val highLat = PrayerSettings(
            latitude = 64.5,
            longitude = 20.0,
            timezoneOffsetHours = 2.0,
            method = CalculationMethod.MWL
        )
        val times = PrayerCalculator.calculatePrayerTimes("2026-06-21", highLat)
        assertTrue(times.fajr in 0..1439)
        assertTrue(times.sunrise > times.fajr)
        assertTrue(times.dhuhr > times.sunrise)
        assertTrue(times.asr > times.dhuhr)
        assertTrue(times.maghrib > times.asr)
        assertTrue(times.isha > times.maghrib)
    }

    @Test
    fun taskScheduler_filtersWeekdaysClampsMidnightAndTracksPerDateCompletion() {
        val prayers = PrayerCalculator.calculatePrayerTimes(
            "2026-05-01",
            PrayerSettings(latitude = 21.4225, longitude = 39.8262, timezoneOffsetHours = 3.0)
        )
        // 2026-05-01 is Friday (jsDayIndex = 5)
        val friJsDay = DateUtils.jsDayIndex("2026-05-01")
        assertEquals(5, friJsDay)

        val earlyFajrOffset = ScheduledTask(
            id = "t1",
            title = "Pre-Fajr",
            days = setOf(friJsDay),
            timeType = TaskTimeType.PRAYER_LINKED,
            linkedPrayer = PrayerKey.FAJR,
            offsetDirection = PrayerOffsetDirection.BEFORE,
            offsetMinutes = 400,
            durationMinutes = 30
        )
        val untimedFriday = ScheduledTask(
            id = "t2",
            title = "Flexible",
            days = setOf(friJsDay),
            timeType = TaskTimeType.UNTIMED
        )
        val sundayOnly = ScheduledTask(
            id = "t3",
            title = "Sunday Only",
            days = setOf(0),
            timeType = TaskTimeType.FIXED,
            startMinutes = 600,
            durationMinutes = 45
        )

        val breakdown = TaskScheduler.resolveAndSortDay(
            allTasks = listOf(untimedFriday, earlyFajrOffset, sundayOnly),
            dateIso = "2026-05-01",
            prayerTimes = prayers,
            completedRecordIds = setOf("t2")
        )

        assertEquals(1, breakdown.timedTasks.size)
        assertEquals(0, breakdown.timedTasks.first().resolvedStartMinutes)
        assertTrue(breakdown.timedTasks.first().isMidnightClamped)
        assertFalse(breakdown.timedTasks.first().isCompleted)

        assertEquals(1, breakdown.untimedTasks.size)
        assertNull(breakdown.untimedTasks.first().resolvedStartMinutes)
        assertTrue(breakdown.untimedTasks.first().isCompleted)
    }

    @Test
    fun hijriDateConversion_producesDeterministicValidDatesInArabicAndEnglish() {
        val (hYear, hMonth, hDay) = DateUtils.gregorianToHijri(2026, 11, 28)
        assertEquals(1448, hYear)
        assertTrue(hMonth in 1..12)
        assertTrue(hDay in 1..30)

        val enText = DateUtils.formatHijriDate("2026-11-28", isArabic = false)
        val arText = DateUtils.formatHijriDate("2026-11-28", isArabic = true)
        assertTrue(enText.contains("1448 AH"))
        assertTrue(arText.contains("1448 هـ"))
    }

    @Test
    fun statisticsCalculator_populatesTodayStatAndTotalsAccurately() {
        val today = "2026-11-28"
        val todayJsDay = DateUtils.jsDayIndex(today)
        val tasks = listOf(
            ScheduledTask(id = "t1", title = "Read", days = setOf(todayJsDay)),
            ScheduledTask(id = "t2", title = "Study", days = setOf(todayJsDay))
        )
        val completions = mapOf(
            today to setOf("t1", StatisticsCalculator.prayerRecordId(PrayerKey.FAJR), StatisticsCalculator.prayerRecordId(PrayerKey.DHUHR))
        )
        val summary = StatisticsCalculator.compute(
            todayIso = today,
            allTasks = tasks,
            completionRecords = completions,
            locale = Locale.US
        )
        assertEquals(today, summary.todayStat.dateIso)
        assertEquals(1, summary.todayStat.tasksCompleted)
        assertEquals(2, summary.todayStat.tasksTotal)
        assertEquals(2, summary.todayStat.prayersCompleted)
        assertEquals(5, summary.todayStat.prayersTotal)
        assertEquals(3, summary.todayStat.unifiedCompleted)
        assertEquals(7, summary.todayStat.unifiedTotal)
        assertEquals(3f / 7f, summary.todayStat.combinedRatio, 0.001f)
    }

    @Test
    fun dailyTasksAppearEveryDay_whileCommitmentsAppearOnlyOnAssignedDays() {
        val prayers = PrayerCalculator.calculatePrayerTimes(
            "2026-11-29",
            PrayerSettings(latitude = 21.4225, longitude = 39.8262, timezoneOffsetHours = 3.0)
        )
        val dailyTaskNoDays = ScheduledTask(
            id = "daily_1",
            title = "Morning Adhkar",
            days = emptySet(),
            timeType = TaskTimeType.UNTIMED
        )
        val mondayCommitment = ScheduledTask(
            id = "commit_mon",
            title = "Team Standup",
            days = setOf(1),
            timeType = TaskTimeType.FIXED,
            startMinutes = 540,
            durationMinutes = 30
        )

        // 2026-11-29 is Sunday (jsDayIndex = 0), 2026-11-30 is Monday (jsDayIndex = 1)
        val sundayBreakdown = TaskScheduler.resolveAndSortDay(
            allTasks = listOf(dailyTaskNoDays, mondayCommitment),
            dateIso = "2026-11-29",
            prayerTimes = prayers,
            completedRecordIds = emptySet()
        )
        assertEquals(0, sundayBreakdown.timedTasks.size)
        assertEquals(1, sundayBreakdown.untimedTasks.size)
        assertEquals("daily_1", sundayBreakdown.untimedTasks.first().task.id)

        val mondayBreakdown = TaskScheduler.resolveAndSortDay(
            allTasks = listOf(dailyTaskNoDays, mondayCommitment),
            dateIso = "2026-11-30",
            prayerTimes = prayers,
            completedRecordIds = setOf("daily_1")
        )
        assertEquals(1, mondayBreakdown.timedTasks.size)
        assertEquals("commit_mon", mondayBreakdown.timedTasks.first().task.id)
        assertEquals(1, mondayBreakdown.untimedTasks.size)
        assertTrue(mondayBreakdown.untimedTasks.first().isCompleted)
    }

    @Test
    fun monthGridCells_respectsWeekStartAlignmentAndMonthDays() {
        // 2026-11-01 is Sunday (jsDayIndex = 0)
        assertEquals(0, DateUtils.jsDayIndex("2026-11-01"))
        val satCells = DateUtils.monthGridCells(2026, 11, WeekStartDay.SATURDAY)
        assertNull(satCells[0]) // Saturday padding
        assertEquals("2026-11-01", satCells[1])
        assertEquals(0, satCells.size % 7)

        val sunCells = DateUtils.monthGridCells(2026, 11, WeekStartDay.SUNDAY)
        assertEquals("2026-11-01", sunCells[0])

        val monCells = DateUtils.monthGridCells(2026, 11, WeekStartDay.MONDAY)
        assertEquals(6, monCells.indexOf("2026-11-01"))
    }

    @Test
    fun periodAnalytics_computesMonthYearAllTimeAndTaskConsistency() {
        val today = "2026-11-10"
        val dailyTask = ScheduledTask(
            id = "daily_dhikr",
            title = "Adhkar",
            days = emptySet(),
            timeType = TaskTimeType.UNTIMED
        )
        val commitments = ScheduledTask(
            id = "tue_class",
            title = "Tuesday Class",
            days = setOf(2), // Tuesday
            timeType = TaskTimeType.FIXED,
            startMinutes = 600,
            durationMinutes = 60
        )
        val records = mapOf(
            "2026-11-03" to setOf("daily_dhikr", "tue_class", StatisticsCalculator.prayerRecordId(PrayerKey.FAJR)),
            "2026-11-04" to setOf("daily_dhikr"),
            "2026-11-10" to setOf("daily_dhikr", "tue_class")
        )

        val monthSummary = StatisticsCalculator.computePeriodAnalytics(
            timeframe = com.example.model.StatsTimeframe.MONTH,
            todayIso = today,
            selectedWeekStartIso = DateUtils.weekStartIso(today, WeekStartDay.SATURDAY),
            selectedYear = 2026,
            selectedMonth = 11,
            allTasks = listOf(dailyTask, commitments),
            completionRecords = records,
            weekSnapshots = emptyMap(),
            locale = Locale.US
        )
        // Nov 1..10 is 10 evaluated days (future days Nov 11..30 must not count in denominator)
        assertEquals(10, monthSummary.evaluatedDays)
        assertEquals(5, monthSummary.tasksCompleted) // 3 daily + 2 Tuesday commitments
        assertEquals(12, monthSummary.tasksTotal) // 10 daily + 2 Tuesdays (Nov 3, Nov 10)
        assertEquals(3, monthSummary.activeDays)
        assertEquals(2, monthSummary.bestStreak) // Nov 3 & Nov 4
        assertEquals("daily_dhikr", monthSummary.taskConsistency.first().task.id)
        assertEquals(3, monthSummary.taskConsistency.first().completedDays)
        assertEquals(10, monthSummary.taskConsistency.first().scheduledDays)

        val yearSummary = StatisticsCalculator.computePeriodAnalytics(
            timeframe = com.example.model.StatsTimeframe.YEAR,
            todayIso = today,
            selectedWeekStartIso = DateUtils.weekStartIso(today, WeekStartDay.SATURDAY),
            selectedYear = 2026,
            selectedMonth = 11,
            allTasks = listOf(dailyTask, commitments),
            completionRecords = records,
            weekSnapshots = emptyMap(),
            locale = Locale.US
        )
        assertEquals(12, yearSummary.buckets.size)
        assertTrue(yearSummary.yearHeatmapDays.size >= 365)

        val allTimeSummary = StatisticsCalculator.computePeriodAnalytics(
            timeframe = com.example.model.StatsTimeframe.ALL_TIME,
            todayIso = today,
            selectedWeekStartIso = DateUtils.weekStartIso(today, WeekStartDay.SATURDAY),
            selectedYear = 2026,
            selectedMonth = 11,
            allTasks = listOf(dailyTask, commitments),
            completionRecords = records,
            weekSnapshots = emptyMap(),
            locale = Locale.US
        )
        assertTrue(allTimeSummary.buckets.isNotEmpty())
        assertEquals(3, allTimeSummary.activeDays)
        assertEquals(6, monthSummary.unifiedCompleted)
        assertEquals(62, monthSummary.unifiedTotal)
    }

    @Test
    fun untimedTasks_respectSpecificWeekdaysWhileSupportingLegacyEmptyDays() {
        val prayers = PrayerCalculator.calculatePrayerTimes(
            "2026-11-29",
            PrayerSettings(latitude = 21.4225, longitude = 39.8262, timezoneOffsetHours = 3.0)
        )
        val wednesdayOnlyUntimed = ScheduledTask(
            id = "untimed_wed",
            title = "Wednesday Flexible Task",
            days = setOf(3),
            timeType = TaskTimeType.UNTIMED
        )
        val legacyUntimed = ScheduledTask(
            id = "untimed_legacy",
            title = "Legacy Every Day",
            days = emptySet(),
            timeType = TaskTimeType.UNTIMED
        )

        // 2026-11-29 is Sunday (0), 2026-12-02 is Wednesday (3)
        val sunday = TaskScheduler.resolveAndSortDay(
            allTasks = listOf(wednesdayOnlyUntimed, legacyUntimed),
            dateIso = "2026-11-29",
            prayerTimes = prayers,
            completedRecordIds = emptySet()
        )
        assertEquals(listOf("untimed_legacy"), sunday.untimedTasks.map { it.task.id })

        val wednesday = TaskScheduler.resolveAndSortDay(
            allTasks = listOf(wednesdayOnlyUntimed, legacyUntimed),
            dateIso = "2026-12-02",
            prayerTimes = prayers,
            completedRecordIds = emptySet()
        )
        assertEquals(listOf("untimed_wed", "untimed_legacy"), wednesday.untimedTasks.map { it.task.id })
    }

    @Test
    fun achievementEngine_evaluatesGoalsMilestonesCelebrationsAndEncouragements() {
        val today = "2026-11-11" // Wednesday (jsDayIndex = 3)
        val jsDay = DateUtils.jsDayIndex(today)
        val tasks = listOf(
            ScheduledTask(id = "quran", title = "Quran", days = setOf(jsDay), timeType = TaskTimeType.UNTIMED)
        )
        val allFivePrayers = PrayerKey.obligatory.map { StatisticsCalculator.prayerRecordId(it) }.toSet()
        val records = mapOf(
            today to (allFivePrayers + "quran")
        )
        val summary = StatisticsCalculator.compute(
            todayIso = today,
            allTasks = tasks,
            completionRecords = records,
            locale = Locale.US
        )
        val goals = listOf(
            UserGoal(
                id = "g_mosque_5",
                title = "5 Prayers in Mosque",
                metricType = GoalMetricType.DAILY_MOSQUE_PRAYERS,
                targetValue = 5
            ),
            UserGoal(
                id = "g_quran",
                title = "Quran 3x Weekly",
                metricType = GoalMetricType.SPECIFIC_TASK_WEEKLY,
                targetValue = 3,
                targetTaskId = "quran"
            )
        )

        val initialSnapshot = AchievementEngine.evaluate(
            todayIso = today,
            weekStart = WeekStartDay.SATURDAY,
            allTasks = tasks,
            completionRecords = records,
            summary = summary,
            customGoals = goals,
            celebratedIds = emptySet()
        )

        assertEquals(5, initialSnapshot.todayMosqueCount)
        assertTrue(initialSnapshot.customGoalProgress[0].isAchieved)
        assertEquals(1, initialSnapshot.customGoalProgress[1].currentValue)
        assertFalse(initialSnapshot.customGoalProgress[1].isAchieved)
        assertTrue(initialSnapshot.milestones.first { it.id == "badge_mosque_5_day" }.isUnlocked)
        assertTrue(initialSnapshot.milestones.first { it.id == "badge_perfect_day" }.isUnlocked)
        assertTrue(initialSnapshot.newlyUnlocked.any { it.id == "goal:g_mosque_5" })
        assertTrue(initialSnapshot.newlyUnlocked.any { it.id == "badge_mosque_5_day" })
        assertTrue(initialSnapshot.encouragement.headlineEn.contains("100%"))

        // Acknowledging removes items from newlyUnlocked
        val acknowledgedIds = initialSnapshot.newlyUnlocked.map { it.id }.toSet()
        val afterAck = AchievementEngine.evaluate(
            todayIso = today,
            weekStart = WeekStartDay.SATURDAY,
            allTasks = tasks,
            completionRecords = records,
            summary = summary,
            customGoals = goals,
            celebratedIds = acknowledgedIds
        )
        assertTrue(afterAck.newlyUnlocked.isEmpty())
    }

    @Test
    fun dateUtilsDaysBetween_handlesMonthAndYearBoundariesAccurately() {
        assertEquals(0, DateUtils.daysBetween("2026-12-13", "2026-12-13"))
        assertEquals(3, DateUtils.daysBetween("2026-11-29", "2026-12-02"))
        assertEquals(20, DateUtils.daysBetween("2026-12-20", "2027-01-09"))
        assertEquals(-2, DateUtils.daysBetween("2026-12-15", "2026-12-13"))
    }

    @Test
    fun taskScheduler_supportsOneTimeEveryNDaysAndDateRangeTasks() {
        val oneTimeFasting = ScheduledTask(
            id = "ot_fast",
            title = "Fasting",
            days = emptySet(),
            recurrenceType = RecurrenceType.ONE_TIME,
            specificDateIso = "2026-12-14",
            timeType = TaskTimeType.UNTIMED
        )
        assertFalse(TaskScheduler.matchesDate(oneTimeFasting, "2026-12-13"))
        assertTrue(TaskScheduler.matchesDate(oneTimeFasting, "2026-12-14"))
        assertFalse(TaskScheduler.matchesDate(oneTimeFasting, "2026-12-15"))

        val everyThreeDays = ScheduledTask(
            id = "int_3",
            title = "Review Every 3 Days",
            days = emptySet(),
            recurrenceType = RecurrenceType.EVERY_N_DAYS,
            intervalDays = 3,
            startDateIso = "2026-12-01",
            endDateIso = "2026-12-07",
            timeType = TaskTimeType.FIXED
        )
        assertFalse(TaskScheduler.matchesDate(everyThreeDays, "2026-11-30"))
        assertTrue(TaskScheduler.matchesDate(everyThreeDays, "2026-12-01"))
        assertFalse(TaskScheduler.matchesDate(everyThreeDays, "2026-12-02"))
        assertFalse(TaskScheduler.matchesDate(everyThreeDays, "2026-12-03"))
        assertTrue(TaskScheduler.matchesDate(everyThreeDays, "2026-12-04"))
        assertTrue(TaskScheduler.matchesDate(everyThreeDays, "2026-12-07"))
        assertFalse(TaskScheduler.matchesDate(everyThreeDays, "2026-12-10")) // past endDateIso

        // Bounded work sprint only on Sun (0) and Tue (2) between Dec 6 and Dec 10, 2026
        // 2026-12-06 = Sun (0), 2026-12-07 = Mon (1), 2026-12-08 = Tue (2)
        val rangeFiltered = ScheduledTask(
            id = "sprint",
            title = "Work Sprint",
            days = setOf(0, 2),
            recurrenceType = RecurrenceType.DATE_RANGE,
            startDateIso = "2026-12-06",
            endDateIso = "2026-12-10",
            timeType = TaskTimeType.FIXED
        )
        assertFalse(TaskScheduler.matchesDate(rangeFiltered, "2026-11-29")) // Sun before start
        assertTrue(TaskScheduler.matchesDate(rangeFiltered, "2026-12-06")) // Sun inside
        assertFalse(TaskScheduler.matchesDate(rangeFiltered, "2026-12-07")) // Mon filtered out
        assertTrue(TaskScheduler.matchesDate(rangeFiltered, "2026-12-08")) // Tue inside
        assertFalse(TaskScheduler.matchesDate(rangeFiltered, "2026-12-13")) // Sun after end
    }

    @Test
    fun statisticsCalculator_countsOneTimeTasksOnlyOnTargetDayAndExcludesFromRecurringConsistency() {
        val recurring = ScheduledTask(
            id = "rec_1",
            title = "Daily Task",
            days = (0..6).toSet(),
            recurrenceType = RecurrenceType.WEEKDAYS,
            timeType = TaskTimeType.UNTIMED
        )
        val oneTime = ScheduledTask(
            id = "ot_1",
            title = "Fasting",
            days = emptySet(),
            recurrenceType = RecurrenceType.ONE_TIME,
            specificDateIso = "2026-12-02",
            timeType = TaskTimeType.UNTIMED
        )
        val records = mapOf(
            "2026-12-02" to setOf("rec_1", "ot_1"),
            "2026-12-03" to setOf("rec_1")
        )

        val day2 = StatisticsCalculator.computeDaySummary(
            dateIso = "2026-12-02",
            allTasks = listOf(recurring, oneTime),
            completionRecords = records,
            locale = Locale.US
        )
        assertEquals(2, day2.tasksTotal)
        assertEquals(2, day2.tasksCompleted)

        val day3 = StatisticsCalculator.computeDaySummary(
            dateIso = "2026-12-03",
            allTasks = listOf(recurring, oneTime),
            completionRecords = records,
            locale = Locale.US
        )
        assertEquals(1, day3.tasksTotal)
        assertEquals(1, day3.tasksCompleted)

        val period = StatisticsCalculator.computePeriodAnalytics(
            timeframe = StatsTimeframe.MONTH,
            todayIso = "2026-12-03",
            selectedWeekStartIso = DateUtils.weekStartIso("2026-12-03", WeekStartDay.SATURDAY),
            selectedYear = 2026,
            selectedMonth = 12,
            allTasks = listOf(recurring, oneTime),
            completionRecords = records,
            weekSnapshots = emptyMap(),
            locale = Locale.US
        )
        assertEquals(1, period.taskConsistency.size)
        assertEquals("rec_1", period.taskConsistency.first().task.id)
    }
}
