package com.example.domain

import com.example.model.GoalCreationStage
import com.example.model.GoalCreationStageRecord
import com.example.model.GoalExecutionStats
import com.example.model.GoalProgressEntry
import kotlin.math.roundToInt

object GoalsCalculator {

    /**
     * Computes creation progress (0..100%) strictly from completed GoalCreationStage records.
     * Never advances from arbitrary message counts.
     */
    fun computeCreationProgressPercent(stages: List<GoalCreationStageRecord>): Int {
        val completed = stages.filter { it.isCompleted }.map { it.stage }.toSet()
        if (completed.isEmpty()) return 0
        if (GoalCreationStage.REVIEW_AND_APPROVE in completed) return 100
        return completed.maxOf { it.progressPercent }
    }

    /**
     * Determines the next active creation stage based on completed records.
     */
    fun computeCurrentStage(
        stages: List<GoalCreationStageRecord>,
        fallback: GoalCreationStage = GoalCreationStage.COLLECT_GOALS
    ): GoalCreationStage {
        val completedSet = stages.filter { it.isCompleted }.map { it.stage }.toSet()
        if (completedSet.isEmpty()) return fallback
        if (GoalCreationStage.REVIEW_AND_APPROVE in completedSet) {
            return GoalCreationStage.REVIEW_AND_APPROVE
        }
        return GoalCreationStage.entries.firstOrNull { it !in completedSet }
            ?: GoalCreationStage.REVIEW_AND_APPROVE
    }

    /**
     * Computes genuine execution commitment metrics strictly from logged GoalProgressEntry records.
     * Returns null percentages when there is no logged data so the UI never fakes progress.
     */
    fun computeExecutionStats(
        entries: List<GoalProgressEntry>,
        todayIso: String = DateUtils.todayIso()
    ): GoalExecutionStats {
        if (entries.isEmpty()) {
            return GoalExecutionStats()
        }

        val byDate = entries.associateBy { it.dateIso }
        val completedEntries = entries.filter { it.completed }
        val missedEntries = entries.filter { !it.completed }

        // Current consecutive streak ending today (or yesterday if today not logged yet)
        var streak = 0
        var checkDate = todayIso
        for (i in 0 until 365) {
            val entry = byDate[checkDate]
            if (entry?.completed == true) {
                streak++
                checkDate = DateUtils.addDays(checkDate, -1)
            } else if (i == 0 && entry == null) {
                checkDate = DateUtils.addDays(checkDate, -1)
            } else {
                break
            }
        }

        // Last 7 days commitment ratio (strictly based on logged entries in the past 7 days)
        val last7Dates = (-6..0).map { DateUtils.addDays(todayIso, it) }
        val weeklyEntries = last7Dates.mapNotNull { byDate[it] }
        val weeklyCompleted = weeklyEntries.count { it.completed }
        val weeklyPercent = if (weeklyEntries.isNotEmpty()) {
            ((weeklyCompleted.toFloat() / weeklyEntries.size.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
        } else {
            null
        }

        val overallPercent = ((completedEntries.size.toFloat() / entries.size.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        val recentCompletedDates = completedEntries
            .map { it.dateIso }
            .toSet()

        val missedReasons = missedEntries
            .map { it.missedReason.trim() }
            .filter { it.isNotEmpty() }
            .groupingBy { it }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }

        return GoalExecutionStats(
            totalLoggedDays = entries.size,
            completedDays = completedEntries.size,
            missedDays = missedEntries.size,
            currentStreakDays = streak,
            weeklyCommittedDays = weeklyCompleted,
            weeklyLoggedDays = weeklyEntries.size,
            weeklyCommitmentPercent = weeklyPercent,
            overallCommitmentPercent = overallPercent,
            totalMinutesSpent = completedEntries.sumOf { it.minutesSpent.coerceAtLeast(0) },
            recentCompletedDates = recentCompletedDates,
            topMissedReasons = missedReasons
        )
    }

    /**
     * Builds the exact editable starter prompt for «مدرب أهدافي الذكي».
     */
    fun buildStarterCoachPrompt(
        year: Int,
        dailyMinutes: Int,
        isArabic: Boolean
    ): String {
        val timeTextAr = formatDailyTimeAr(dailyMinutes)
        val timeTextEn = formatDailyTimeEn(dailyMinutes)
        return if (isArabic) {
            "اكتب أهدافك لعام $year. لدي $timeTextAr فقط كل يوم. ناقشني حتى أختار هدفاً واحداً. اسألني سؤالاً واحداً في كل مرة. اعترض عليّ إن كان الهدف غامضاً أو لا يناسب وقتي. ثم ساعدني أن أكتب خطة بصيغة: إذا حدث كذا، فإنني أفعل كذا. وأخبرني بأول خطوة أستطيع إنهاءها اليوم في 20 دقيقة."
        } else {
            "Write your goals for $year. I only have $timeTextEn per day. Challenge and discuss with me until I choose one main goal. Ask me only one question at a time. Push back clearly if a goal is vague or doesn't fit my available time. Then help me write an If-Then plan (If X happens, then I will do Y), and give me the very first step I can finish today in 20 minutes."
        }
    }

    fun formatDailyTimeAr(minutes: Int): String = when (minutes) {
        30 -> "نصف ساعة"
        45 -> "45 دقيقة"
        60 -> "ساعة واحدة"
        90 -> "ساعة ونصف"
        120 -> "ساعتين"
        else -> "$minutes دقيقة"
    }

    fun formatDailyTimeEn(minutes: Int): String = when (minutes) {
        30 -> "30 minutes"
        60 -> "one hour"
        90 -> "90 minutes"
        120 -> "two hours"
        else -> "$minutes minutes"
    }
}
