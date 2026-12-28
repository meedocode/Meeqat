package com.example

import com.example.ai.GeminiRestClient
import com.example.domain.GoalsCalculator
import com.example.model.GoalCreationStage
import com.example.model.GoalCreationStageRecord
import com.example.model.GoalProgressEntry
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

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
    fun starterPromptReflectsCustomYearAndDailyTime() {
        val ar = GoalsCalculator.buildStarterCoachPrompt(2027, 90, isArabic = true)
        assertTrue(ar.contains("2027"))
        assertTrue(ar.contains("ساعة ونصف"))
        assertTrue(ar.contains("سؤالاً واحداً في كل مرة"))
        assertTrue(ar.contains("20 دقيقة"))

        val en = GoalsCalculator.buildStarterCoachPrompt(2027, 30, isArabic = false)
        assertTrue(en.contains("2027"))
        assertTrue(en.contains("30 minutes"))
        assertTrue(en.contains("one question at a time"))
        assertTrue(en.contains("20 minutes"))
    }

    @Test
    @Suppress("UNCHECKED_CAST")
    fun buildCoachRequestJsonIncludesStrictSchemaThinkingAndAlternatingContents() {
        val history = listOf(
            GeminiRestClient.RestMessage(role = "user", text = "أريد حفظ القرآن"),
            GeminiRestClient.RestMessage(role = "model", text = "كم دقيقة لديك يومياً؟")
        )
        val raw = GeminiRestClient.buildCoachRequestJson(
            systemInstruction = "STRICT RULES",
            history = history,
            userMessage = "لدي 60 دقيقة يومياً",
            thinkingLevel = "LOW",
            maxOutputTokens = 4096
        )
        val moshi = Moshi.Builder().build()
        val adapter = moshi.adapter<Map<String, Any?>>(
            Types.newParameterizedType(Map::class.java, String::class.java, Any::class.java)
        )
        val json = adapter.fromJson(raw)!!
        val sysParts = (json["system_instruction"] as Map<String, Any?>)["parts"] as List<Map<String, Any?>>
        assertEquals("STRICT RULES", sysParts[0]["text"])

        val contents = json["contents"] as List<Map<String, Any?>>
        assertEquals(3, contents.size)
        assertEquals("user", contents[0]["role"])
        assertEquals("model", contents[1]["role"])
        assertEquals("user", contents[2]["role"])
        val lastParts = contents[2]["parts"] as List<Map<String, Any?>>
        assertEquals("لدي 60 دقيقة يومياً", lastParts[0]["text"])

        val genConfig = json["generationConfig"] as Map<String, Any?>
        assertEquals("application/json", genConfig["responseMimeType"])
        assertEquals(4096.0, genConfig["maxOutputTokens"])
        val thinking = genConfig["thinkingConfig"] as Map<String, Any?>
        assertEquals("LOW", thinking["thinkingLevel"])

        val schema = genConfig["responseSchema"] as Map<String, Any?>
        val properties = schema["properties"] as Map<String, Any?>
        val nextStage = properties["nextStage"] as Map<String, Any?>
        val parsedStages = nextStage["enum"] as List<String>
        assertEquals(GoalCreationStage.entries.map { it.name }, parsedStages)
        assertFalse(raw.contains("key="))
    }

    @Test
    fun extractTextFromResponseJsonSkipsThoughtPartsAndConcatenatesText() {
        val response = """
            {
              "candidates": [
                {
                  "content": {
                    "parts": [
                      { "thought": true, "text": "internal reasoning" },
                      { "text": "{\"replyMessage\":" },
                      { "text": "\"أهلاً\"}" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        val extracted = GeminiRestClient.extractTextFromResponseJson(response)
        assertEquals("{\"replyMessage\":\"أهلاً\"}", extracted)
    }

    @Test(expected = IOException::class)
    fun extractTextFromResponseJsonThrowsWhenCandidatesMissing() {
        GeminiRestClient.extractTextFromResponseJson("{}")
    }

    @Test(expected = IOException::class)
    fun extractTextFromResponseJsonThrowsWhenOnlyThoughtPartsExist() {
        val response = """
            {
              "candidates": [
                {
                  "finishReason": "MAX_TOKENS",
                  "content": {
                    "parts": [
                      { "thought": true, "text": "thinking only" }
                    ]
                  }
                }
              ]
            }
        """.trimIndent()
        GeminiRestClient.extractTextFromResponseJson(response)
    }
}
