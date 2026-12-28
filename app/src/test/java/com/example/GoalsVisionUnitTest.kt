package com.example

import com.example.domain.GoalPlanParser
import com.example.domain.GoalPromptBuilder
import com.example.domain.GoalsCalculator
import com.example.model.GoalCreationStage
import com.example.model.GoalCreationStageRecord
import com.example.model.GoalProgressEntry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GoalsVisionUnitTest {

    @Test
    fun stagePercentagesMatchRequiredMilestones() {
        val expected = listOf(10, 20, 35, 50, 65, 80, 90, 100)
        assertEquals(expected, GoalCreationStage.entries.map { it.progressPercent })
    }

    @Test
    fun creationProgressIsZeroWhenNoStagesCompleted() {
        val pct = GoalsCalculator.computeCreationProgressPercent(emptyList())
        assertEquals(0, pct)
        val stage = GoalsCalculator.computeCurrentStage(emptyList())
        assertEquals(GoalCreationStage.COLLECT_GOALS, stage)
    }

    @Test
    fun creationProgressAdvancesOnlyFromCompletedStages() {
        val records = listOf(
            GoalCreationStageRecord("g1", GoalCreationStage.COLLECT_GOALS, isCompleted = true),
            GoalCreationStageRecord("g1", GoalCreationStage.DISCOVER_PRIORITY, isCompleted = true),
            GoalCreationStageRecord("g1", GoalCreationStage.DEFINE_OUTCOME, isCompleted = false)
        )
        assertEquals(20, GoalsCalculator.computeCreationProgressPercent(records))
        assertEquals(GoalCreationStage.DEFINE_OUTCOME, GoalsCalculator.computeCurrentStage(records))
    }

    @Test
    fun creationProgressIs100WhenReviewApproved() {
        val records = listOf(
            GoalCreationStageRecord("g1", GoalCreationStage.REVIEW_AND_APPROVE, isCompleted = true)
        )
        assertEquals(100, GoalsCalculator.computeCreationProgressPercent(records))
        assertEquals(GoalCreationStage.REVIEW_AND_APPROVE, GoalsCalculator.computeCurrentStage(records))
    }

    @Test
    fun executionStatsReturnNullPercentagesWhenNoLogsExist() {
        val stats = GoalsCalculator.computeExecutionStats(emptyList(), todayIso = "2026-12-28")
        assertEquals(0, stats.totalLoggedDays)
        assertEquals(0, stats.currentStreakDays)
        assertNull(stats.weeklyCommitmentPercent)
        assertNull(stats.overallCommitmentPercent)
        assertTrue(stats.topMissedReasons.isEmpty())
    }

    @Test
    fun executionStatsComputeAccurateStreakWeeklyPercentAndMissedReasons() {
        val entries = listOf(
            GoalProgressEntry("g1", "2026-12-28", completed = true, minutesSpent = 45),
            GoalProgressEntry("g1", "2026-12-27", completed = true, minutesSpent = 30),
            GoalProgressEntry("g1", "2026-12-26", completed = true, minutesSpent = 60),
            GoalProgressEntry("g1", "2026-12-25", completed = false, missedReason = "ضيق الوقت"),
            GoalProgressEntry("g1", "2026-12-24", completed = false, missedReason = "ضيق الوقت"),
            GoalProgressEntry("g1", "2026-12-10", completed = false, missedReason = "إرهاق")
        )
        val stats = GoalsCalculator.computeExecutionStats(entries, todayIso = "2026-12-28")
        assertEquals(6, stats.totalLoggedDays)
        assertEquals(3, stats.completedDays)
        assertEquals(3, stats.missedDays)
        assertEquals(3, stats.currentStreakDays)
        assertEquals(5, stats.weeklyLoggedDays)
        assertEquals(3, stats.weeklyCommittedDays)
        assertEquals(60, stats.weeklyCommitmentPercent)
        assertEquals(50, stats.overallCommitmentPercent)
        assertEquals(135, stats.totalMinutesSpent)
        assertEquals("ضيق الوقت" to 2, stats.topMissedReasons.first())
    }

    @Test
    fun streakContinuesFromYesterdayWhenTodayNotLoggedYet() {
        val entries = listOf(
            GoalProgressEntry("g1", "2026-12-27", completed = true, minutesSpent = 20),
            GoalProgressEntry("g1", "2026-12-26", completed = true, minutesSpent = 25)
        )
        val stats = GoalsCalculator.computeExecutionStats(entries, todayIso = "2026-12-28")
        assertEquals(2, stats.currentStreakDays)
    }

    @Test
    fun promptBuilderEmbedsUserGoalsContextConstraintsAndTemplate() {
        val arPrompt = GoalPromptBuilder.buildExternalCoachPrompt(
            goals = listOf("حفظ جزء عمّ", "الوصول لمستوى B1 في الإنجليزية", "   "),
            targetYear = 2027,
            dailyMinutes = 45,
            constraintsNote = "دوام 8 ساعات يومياً",
            isArabic = true
        )
        assertTrue(arPrompt.contains("2027"))
        assertTrue(arPrompt.contains("45 دقيقة يومياً"))
        assertTrue(arPrompt.contains("دوام 8 ساعات يومياً"))
        assertTrue(arPrompt.contains("1. حفظ جزء عمّ"))
        assertTrue(arPrompt.contains("2. الوصول لمستوى B1 في الإنجليزية"))
        assertTrue(arPrompt.contains("سؤالاً واحداً فقط في كل رسالة"))
        assertTrue(arPrompt.contains(GoalPromptBuilder.AR_START_MARKER))
        assertTrue(arPrompt.contains(GoalPromptBuilder.AR_END_MARKER))

        val enPrompt = GoalPromptBuilder.buildExternalCoachPrompt(
            goals = listOf("Read 12 books"),
            targetYear = 2027,
            dailyMinutes = 60,
            constraintsNote = "Full-time job",
            isArabic = false
        )
        assertTrue(enPrompt.contains("1. Read 12 books"))
        assertTrue(enPrompt.contains("1 hour/day"))
        assertTrue(enPrompt.contains("Full-time job"))
        assertTrue(enPrompt.contains(GoalPromptBuilder.EN_START_MARKER))
    }

    @Test
    fun planParserExtractsArabicStructuredTemplateWithMarkdownNoise() {
        val raw = """
            ممتاز! إليك خطتك النهائية المعتمدة:
            === خطة ميقات النهائية ===
            **عنوان الهدف:** إتمام حفظ جزء عمّ
            وصف الهدف: حفظ ومراجعة جزء عمّ بإتقان
            الدافع (لماذا): الثبات في الصلاة وزيادة الخشوع
            النتيجة المطلوبة: تسميع الجزء كاملاً غيباً دون أخطاء
            الموعد النهائي: 2027-06-30
            الوقت اليومي: ساعة ونصف يومياً
            خطوات التنفيذ اليومية:
            - حفظ 5 آيات بعد صلاة الفجر
            - مراجعة ما سبق قبل النوم
            الخطة الأسبوعية: مراجعة شاملة كل يوم جمعة
            العقبات والحلول: النعاس صباحاً -> النوم قبل الساعة 11
            قواعد إذا... فإن:
            - إذا فاتني وقت الفجر، فإنني أفعل المراجعة بعد العصر مباشرة
            - إذا شعرت بالتعب الشديد، فإنني أكتفي بقراءة 3 آيات فقط
            الخطوة الأولى (20 دقيقة): تجهيز مصحف الحفظ وتحديد أول سورة اليوم
            ملاحظات إضافية: تأجيل هدف الإنجليزية للربع الثالث
            === نهاية الخطة ===
        """.trimIndent()

        val parsed = GoalPlanParser.parse(raw, defaultYear = 2027, isArabic = true)
        assertEquals(12, parsed.matchedFieldsCount)
        assertEquals("إتمام حفظ جزء عمّ", parsed.input.title)
        assertEquals("حفظ ومراجعة جزء عمّ بإتقان", parsed.input.description)
        assertEquals("الثبات في الصلاة وزيادة الخشوع", parsed.input.motivation)
        assertEquals("تسميع الجزء كاملاً غيباً دون أخطاء", parsed.input.desiredOutcome)
        assertEquals("2027-06-30", parsed.input.targetDateIso)
        assertEquals(2027, parsed.input.targetYear)
        assertEquals(90, parsed.input.dailyMinutesAvailable)
        assertTrue(parsed.input.executionSteps.contains("حفظ 5 آيات"))
        assertEquals("مراجعة شاملة كل يوم جمعة", parsed.input.weeklyPlan)
        assertTrue(parsed.input.obstaclesAndSolutions.contains("النعاس صباحاً"))
        assertEquals(2, parsed.input.ifThenRules.size)
        assertEquals("تجهيز مصحف الحفظ وتحديد أول سورة اليوم", parsed.input.firstStep20Min)
        assertEquals("تأجيل هدف الإنجليزية للربع الثالث", parsed.input.additionalNotes)
        assertEquals(raw, parsed.input.rawPlanText)
    }

    @Test
    fun planParserExtractsEnglishTemplateAndIfThenRules() {
        val raw = """
            === MEEQAT FINAL PLAN ===
            Goal Title: Reach B1 English
            Description: Build daily speaking and reading consistency
            Motivation (Why): Better career opportunities
            Desired Outcome: Pass a B1 mock test with 75%+
            Deadline: 2027-09-01
            Daily Time: 45 minutes
            Daily Execution Steps:
            - 20 min listening
            - 25 min shadowing
            Weekly Plan: Record one 3-minute voice memo every Saturday
            Obstacles & Solutions: Late evenings -> move study before work
            If-Then Rules:
            - If I miss my morning slot, then I will do 15 minutes during lunch.
            First Step (20 min): Download one B1 podcast episode and take a quick placement quiz.
            Additional Notes: Keep fitness goal paused until Q3.
            === END PLAN ===
        """.trimIndent()

        val parsed = GoalPlanParser.parse(raw, defaultYear = 2027, isArabic = false)
        assertEquals(12, parsed.matchedFieldsCount)
        assertEquals("Reach B1 English", parsed.input.title)
        assertEquals(45, parsed.input.dailyMinutesAvailable)
        assertEquals("2027-09-01", parsed.input.targetDateIso)
        assertEquals(1, parsed.input.ifThenRules.size)
        assertEquals("If I miss my morning slot", parsed.input.ifThenRules[0].first)
        assertEquals("Then I will do 15 minutes during lunch", parsed.input.ifThenRules[0].second)
    }

    @Test
    fun planParserPreservesFullRawTextWhenNoLabelsMatch() {
        val raw = "Just a free-form goal note without any labels."
        val parsed = GoalPlanParser.parse(raw, defaultYear = 2027, defaultDailyMinutes = 30, isArabic = false)
        assertEquals(0, parsed.matchedFieldsCount)
        assertEquals("", parsed.input.title)
        assertEquals(30, parsed.input.dailyMinutesAvailable)
        assertEquals(raw, parsed.input.rawPlanText)
    }
}
