package com.example.domain

import com.example.model.GoalMetricType
import com.example.model.PrayerKey
import com.example.model.ScheduledTask
import com.example.model.UserGoal
import com.example.model.WeekStartDay
import java.util.Locale
import kotlin.math.roundToInt

data class GoalProgress(
    val goal: UserGoal,
    val currentValue: Int,
    val targetValue: Int,
    val taskTitle: String? = null
) {
    val ratio: Float
        get() = if (targetValue <= 0) 0f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)

    val isAchieved: Boolean
        get() = targetValue > 0 && currentValue >= targetValue
}

enum class MilestoneCategory {
    MOSQUE,
    STREAK,
    TASKS
}

data class AchievementMilestone(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val descAr: String,
    val descEn: String,
    val category: MilestoneCategory,
    val currentValue: Int,
    val targetValue: Int
) {
    val isUnlocked: Boolean
        get() = currentValue >= targetValue

    val progressRatio: Float
        get() = if (targetValue <= 0) 0f else (currentValue.toFloat() / targetValue.toFloat()).coerceIn(0f, 1f)

    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun description(isArabic: Boolean): String = if (isArabic) descAr else descEn
}

data class UnlockedCelebrationItem(
    val id: String,
    val titleAr: String,
    val titleEn: String,
    val isCustomGoal: Boolean
) {
    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
}

data class EncouragementMessage(
    val headlineAr: String,
    val headlineEn: String,
    val bodyAr: String,
    val bodyEn: String
) {
    fun headline(isArabic: Boolean): String = if (isArabic) headlineAr else headlineEn
    fun body(isArabic: Boolean): String = if (isArabic) bodyAr else bodyEn
}

data class AchievementsSnapshot(
    val encouragement: EncouragementMessage,
    val customGoalProgress: List<GoalProgress>,
    val milestones: List<AchievementMilestone>,
    val newlyUnlocked: List<UnlockedCelebrationItem>,
    val totalUnlockedMilestones: Int,
    val lifetimeMosquePrayers: Int,
    val lifetimeTasksCompleted: Int,
    val todayMosqueCount: Int
)

object AchievementEngine {

    fun defaultStarterGoals(isArabic: Boolean): List<UserGoal> = listOf(
        UserGoal(
            id = "starter_daily_mosque_5",
            title = if (isArabic) "الصلوات الخمس في المسجد يومياً" else "5 Prayers in Mosque Daily",
            metricType = GoalMetricType.DAILY_MOSQUE_PRAYERS,
            targetValue = 5
        ),
        UserGoal(
            id = "starter_streak_7",
            title = if (isArabic) "سلسلة التزام لمدة 7 أيام" else "7-Day Consistency Streak",
            metricType = GoalMetricType.STREAK_DAYS,
            targetValue = 7
        )
    )

    fun evaluate(
        todayIso: String,
        weekStart: WeekStartDay,
        allTasks: List<ScheduledTask>,
        completionRecords: Map<String, Set<String>>,
        summary: StatisticsSummary,
        customGoals: List<UserGoal>,
        celebratedIds: Set<String>
    ): AchievementsSnapshot {
        val pastOrTodayRecords = completionRecords.filterKeys { it <= todayIso }
        val todayRecords = completionRecords[todayIso].orEmpty()
        val todayMosqueCount = StatisticsCalculator.extractCompletedPrayers(todayRecords).size
        val todayStat = summary.todayStat
        val todayPct = (todayStat.combinedRatio * 100f).roundToInt()

        // Current week bounds
        val currentWeekStart = DateUtils.weekStartIso(todayIso, weekStart)
        val currentWeekDays = DateUtils.daysOfWeek(currentWeekStart).filter { it <= todayIso }
        val weeklyMosquePrayers = currentWeekDays.sumOf { d ->
            StatisticsCalculator.extractCompletedPrayers(completionRecords[d].orEmpty()).size
        }

        val taskMap = allTasks.associateBy { it.id }

        // Evaluate custom goals
        val goalProgressList = customGoals.map { goal ->
            val current = when (goal.metricType) {
                GoalMetricType.DAILY_MOSQUE_PRAYERS -> todayMosqueCount
                GoalMetricType.WEEKLY_MOSQUE_PRAYERS -> weeklyMosquePrayers
                GoalMetricType.DAILY_COMPLETION_PERCENT -> todayPct
                GoalMetricType.STREAK_DAYS -> summary.activeStreakDays
                GoalMetricType.SPECIFIC_TASK_WEEKLY -> {
                    val tid = goal.targetTaskId
                    if (tid == null) 0 else currentWeekDays.count { d ->
                        tid in completionRecords[d].orEmpty()
                    }
                }
            }
            GoalProgress(
                goal = goal,
                currentValue = current,
                targetValue = goal.targetValue.coerceAtLeast(1),
                taskTitle = goal.targetTaskId?.let { taskMap[it]?.title }
            )
        }

        // Lifetime aggregates
        var lifetimeMosque = 0
        var lifetimeTasks = 0
        var bestSingleDayMosque = 0
        var bestWeekMosque = weeklyMosquePrayers
        var hasPerfectDay = todayStat.isPerfect

        val fajrRecordId = StatisticsCalculator.prayerRecordId(PrayerKey.FAJR)
        val taskIds = allTasks.mapTo(mutableSetOf()) { it.id }

        pastOrTodayRecords.forEach { (dateIso, items) ->
            val prayersCount = StatisticsCalculator.extractCompletedPrayers(items).size
            lifetimeMosque += prayersCount
            if (prayersCount > bestSingleDayMosque) bestSingleDayMosque = prayersCount
            lifetimeTasks += items.count { !it.startsWith("prayer:") && (taskIds.isEmpty() || it in taskIds) }
            if (!hasPerfectDay) {
                val stat = StatisticsCalculator.computeDaySummary(
                    dateIso = dateIso,
                    allTasks = allTasks,
                    completionRecords = completionRecords,
                    locale = Locale.US
                )
                if (stat.isPerfect) hasPerfectDay = true
            }
        }

        // 7-day rolling Fajr in Mosque streak
        var fajrStreak = 0
        var fDate = todayIso
        for (i in 0 until 365) {
            val items = completionRecords[fDate].orEmpty()
            val hasFajr = fajrRecordId in items || "prayer:fajr" in items
            if (hasFajr) {
                fajrStreak++
                fDate = DateUtils.addDays(fDate, -1)
            } else if (i == 0) {
                fDate = DateUtils.addDays(fDate, -1)
            } else {
                break
            }
        }

        // Check max mosque prayers across any recorded week
        if (pastOrTodayRecords.isNotEmpty()) {
            val weekSums = mutableMapOf<String, Int>()
            pastOrTodayRecords.forEach { (d, items) ->
                val ws = DateUtils.weekStartIso(d, weekStart)
                weekSums[ws] = (weekSums[ws] ?: 0) + StatisticsCalculator.extractCompletedPrayers(items).size
            }
            bestWeekMosque = maxOf(bestWeekMosque, weekSums.values.maxOrNull() ?: 0)
        }

        val milestones = listOf(
            AchievementMilestone(
                id = "badge_mosque_first",
                titleAr = "أول خطوة للمسجد",
                titleEn = "First Step to the Mosque",
                descAr = "تسجيل أول صلاة في المسجد",
                descEn = "Log your first prayer in the Mosque",
                category = MilestoneCategory.MOSQUE,
                currentValue = lifetimeMosque.coerceAtMost(1),
                targetValue = 1
            ),
            AchievementMilestone(
                id = "badge_mosque_5_day",
                titleAr = "يوم كامل في المسجد",
                titleEn = "Full Mosque Day",
                descAr = "إتمام الصلوات الخمس في المسجد في يوم واحد",
                descEn = "Pray all 5 daily prayers in the Mosque",
                category = MilestoneCategory.MOSQUE,
                currentValue = bestSingleDayMosque.coerceAtMost(5),
                targetValue = 5
            ),
            AchievementMilestone(
                id = "badge_fajr_7",
                titleAr = "فجر 7 أيام",
                titleEn = "7-Day Fajr Guardian",
                descAr = "المحافظة على صلاة الفجر في المسجد 7 أيام متتالية",
                descEn = "Pray Fajr in the Mosque for 7 days in a row",
                category = MilestoneCategory.MOSQUE,
                currentValue = fajrStreak.coerceAtMost(7),
                targetValue = 7
            ),
            AchievementMilestone(
                id = "badge_mosque_week_30",
                titleAr = "عمارة المسجد الأسبوعية",
                titleEn = "Weekly Mosque Keeper",
                descAr = "30 صلاة في المسجد خلال أسبوع واحد",
                descEn = "Reach 30 Mosque prayers in a single week",
                category = MilestoneCategory.MOSQUE,
                currentValue = bestWeekMosque.coerceAtMost(30),
                targetValue = 30
            ),
            AchievementMilestone(
                id = "badge_mosque_100",
                titleAr = "مئوية المسجد",
                titleEn = "100 Mosque Prayers",
                descAr = "الوصول إلى 100 صلاة مسجلة في المسجد",
                descEn = "Log 100 lifetime prayers in the Mosque",
                category = MilestoneCategory.MOSQUE,
                currentValue = lifetimeMosque.coerceAtMost(100),
                targetValue = 100
            ),
            AchievementMilestone(
                id = "badge_streak_3",
                titleAr = "بداية قوية",
                titleEn = "Momentum Builder",
                descAr = "الاستمرار لمدة 3 أيام متصلة",
                descEn = "Keep an active streak for 3 consecutive days",
                category = MilestoneCategory.STREAK,
                currentValue = summary.activeStreakDays.coerceAtMost(3),
                targetValue = 3
            ),
            AchievementMilestone(
                id = "badge_streak_7",
                titleAr = "ثبات أسبوعي",
                titleEn = "7-Day Streak",
                descAr = "الاستمرار لمدة 7 أيام متتالية",
                descEn = "Keep an active streak for 7 consecutive days",
                category = MilestoneCategory.STREAK,
                currentValue = summary.activeStreakDays.coerceAtMost(7),
                targetValue = 7
            ),
            AchievementMilestone(
                id = "badge_streak_30",
                titleAr = "همة الشهر",
                titleEn = "30-Day Dedication",
                descAr = "الاستمرار لمدة 30 يوماً متتالياً",
                descEn = "Keep an active streak for 30 consecutive days",
                category = MilestoneCategory.STREAK,
                currentValue = summary.activeStreakDays.coerceAtMost(30),
                targetValue = 30
            ),
            AchievementMilestone(
                id = "badge_perfect_day",
                titleAr = "يوم مثالي 100%",
                titleEn = "100% Perfect Day",
                descAr = "إنجاز جميع صلوات المسجد ومهام اليوم بالكامل",
                descEn = "Complete all 5 Mosque prayers and every task in a day",
                category = MilestoneCategory.TASKS,
                currentValue = if (hasPerfectDay) 1 else 0,
                targetValue = 1
            ),
            AchievementMilestone(
                id = "badge_tasks_50",
                titleAr = "خمسون إنجازاً",
                titleEn = "50 Tasks Completed",
                descAr = "إنجاز 50 مهمة زمنية أو غير زمنية",
                descEn = "Complete 50 timed or flexible tasks",
                category = MilestoneCategory.TASKS,
                currentValue = lifetimeTasks.coerceAtMost(50),
                targetValue = 50
            )
        )

        val newlyUnlocked = buildList {
            goalProgressList.filter { it.isAchieved }.forEach { gp ->
                val key = "goal:${gp.goal.id}"
                if (key !in celebratedIds) {
                    add(
                        UnlockedCelebrationItem(
                            id = key,
                            titleAr = gp.goal.title,
                            titleEn = gp.goal.title,
                            isCustomGoal = true
                        )
                    )
                }
            }
            milestones.filter { it.isUnlocked }.forEach { m ->
                if (m.id !in celebratedIds) {
                    add(
                        UnlockedCelebrationItem(
                            id = m.id,
                            titleAr = m.titleAr,
                            titleEn = m.titleEn,
                            isCustomGoal = false
                        )
                    )
                }
            }
        }

        val encouragement = buildEncouragement(
            todayMosqueCount = todayMosqueCount,
            todayUnifiedCompleted = todayStat.unifiedCompleted,
            todayUnifiedTotal = todayStat.unifiedTotal,
            todayPct = todayPct,
            streakDays = summary.activeStreakDays
        )

        return AchievementsSnapshot(
            encouragement = encouragement,
            customGoalProgress = goalProgressList,
            milestones = milestones,
            newlyUnlocked = newlyUnlocked,
            totalUnlockedMilestones = milestones.count { it.isUnlocked },
            lifetimeMosquePrayers = lifetimeMosque,
            lifetimeTasksCompleted = lifetimeTasks,
            todayMosqueCount = todayMosqueCount
        )
    }

    private fun buildEncouragement(
        todayMosqueCount: Int,
        todayUnifiedCompleted: Int,
        todayUnifiedTotal: Int,
        todayPct: Int,
        streakDays: Int
    ): EncouragementMessage {
        return when {
            todayUnifiedTotal > 0 && todayUnifiedCompleted >= todayUnifiedTotal -> EncouragementMessage(
                headlineAr = "ما شاء الله! أنجزت يومك بالكامل",
                headlineEn = "MashaAllah! 100% Day Completed",
                bodyAr = "حافظت على صلواتك الخمس في المسجد وأكملت جميع مهامك اليوم.",
                bodyEn = "All 5 Mosque prayers and every scheduled task finished today."
            )

            todayMosqueCount == 5 -> EncouragementMessage(
                headlineAr = "تقبّل الله! أتممت الصلوات الخمس في المسجد",
                headlineEn = "All 5 Prayers in the Mosque!",
                bodyAr = "أعظم إنجاز ليومك قد تم؛ تبقى فقط إتمام مهامك (${todayPct}% حتى الآن).",
                bodyEn = "Your core anchor is complete — keep going on your remaining tasks ($todayPct% today)."
            )

            todayMosqueCount == 4 -> EncouragementMessage(
                headlineAr = "أنت قريب جداً من إكمال صلوات المسجد",
                headlineEn = "One Prayer Away From 5/5 in Mosque",
                bodyAr = "سجلت 4 صلوات في المسجد اليوم — صلاة واحدة ويكتمل هدف المسجد!",
                bodyEn = "You've prayed 4 in the Mosque today. Just 1 more to complete the full five!"
            )

            streakDays >= 7 -> EncouragementMessage(
                headlineAr = "ثبات رائع! سلسلتك وصلت $streakDays أيام",
                headlineEn = "Strong Consistency: $streakDays-Day Streak!",
                bodyAr = "الاستمرار القليل الدائم يصنع فرقاً كبيراً؛ واصل تقدمك اليوم.",
                bodyEn = "Small daily discipline adds up fast. Keep your momentum alive today."
            )

            todayUnifiedCompleted > 0 -> EncouragementMessage(
                headlineAr = "بداية طيبة اليوم ($todayUnifiedCompleted من $todayUnifiedTotal)",
                headlineEn = "Great Start Today ($todayUnifiedCompleted of $todayUnifiedTotal)",
                bodyAr = "كل صلاة في المسجد ومهمة تنجزها تقرّبك من أهدافك وتبني سلسلتك.",
                bodyEn = "Every Mosque prayer and task checked off moves you closer to your goals."
            )

            else -> EncouragementMessage(
                headlineAr = "يوم جديد وفرصة جديدة للإنجاز",
                headlineEn = "A Fresh Day to Build Momentum",
                bodyAr = "ابدأ بأول صلاة في المسجد أو أقرب مهمة لتسجّل أول إنجاز اليوم.",
                bodyEn = "Start with your next prayer in the Mosque or one simple task right now."
            )
        }
    }
}
