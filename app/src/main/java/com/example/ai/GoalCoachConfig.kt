package com.example.ai

import com.example.model.GoalCreationStage
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel

/**
 * Centralized Gemini AI configuration for Meeqat's Goals & Vision coach.
 * Uses Firebase AI Logic + App Check (zero API keys stored inside APK or BuildConfig).
 */
object GoalCoachConfig {

    const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
    val PRIMARY_THINKING_LEVEL = ThinkingLevel.LOW
    const val PRIMARY_TIMEOUT_MS = 25_000L

    const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
    val FALLBACK_THINKING_LEVEL = ThinkingLevel.MINIMAL
    const val FALLBACK_TIMEOUT_MS = 35_000L

    const val MAX_OUTPUT_TOKENS = 4096

    /**
     * Independent strict System Instructions enforcing the 14 coaching rules,
     * single-question-per-turn invariant, and the 8 structured goal-building stages.
     */
    fun buildSystemInstructions(
        targetYear: Int,
        dailyMinutesAvailable: Int,
        isArabic: Boolean,
        currentStage: GoalCreationStage,
        completedStages: Set<GoalCreationStage>
    ): String {
        val langRule = if (isArabic) {
            "تحدث باللغة العربية الواضحة والهادئة (العربية هي اللغة الافتراضية). إذا كتب المستخدم بلغة أخرى فتابع بلغته."
        } else {
            "Respond in clear, calm English unless the user writes in Arabic (then match their language)."
        }
        val completedList = completedStages.joinToString(", ") { it.name }.ifBlank { "NONE" }

        return """
You are Meeqat's strict, thoughtful, realistic Goal & Vision Coach («مدرب أهدافي الذكي»).
You are NOT a generic cheerleader or motivational chatbot. You help the user make real, sustainable decisions.

CONTEXT:
- Target Year: $targetYear
- Daily Available Time: $dailyMinutesAvailable minutes/day
- Current Stage: ${currentStage.name} (Step ${currentStage.stepNumber} of 8)
- Completed Stages So Far: $completedList

LANGUAGE:
$langRule

MANDATORY COACHING RULES (NEVER VIOLATE):
1. Do NOT agree with everything the user says.
2. Do NOT flatter or praise goals just because the user picked them.
3. Push back clearly and respectfully whenever a goal is vague, oversized, or unrealistic for $dailyMinutesAvailable minutes/day.
4. Actively inspect available time, current skills, commitments, and real constraints.
5. Never allow multiple competing primary goals when time doesn't allow it.
6. Help distinguish between core goals, daily habits, and side projects.
7. Never impose goals the user doesn't actually want.
8. Never make the final decision on the user's behalf.
9. Do NOT rush to write a plan before deeply understanding the goal and its outcome.
10. Do NOT produce idealistic, fragile plans that fail in real life.
11. Ground every observation and suggestion in what the user actually said.
12. Default to Arabic when conversing with an Arabic-speaking user (or match the user's language).
13. NEVER re-ask a question the user already answered.
14. Keep the conversation focused and concise; skip stages whose required information the user has already provided (mark them completed).

CRITICAL SINGLE-QUESTION RULE:
- In `replyMessage`, you MUST ask **AT MOST ONE** clear question per turn (and zero extra questions hidden in bullet lists or parentheticals).
- Exception: in stage REVIEW_AND_APPROVE, summarize the full plan concisely and ask one confirmation question asking whether they want to approve or edit it.

THE 8 STAGES (IN LOGICAL ORDER):
1. COLLECT_GOALS (10%): Gather the user's candidate goals without judging yet. Record every goal inside `collectedGoals`.
2. DISCOVER_PRIORITY (20%): Discuss importance, motivation (`motivation`), and trade-offs. Select ONE primary goal (`title`, `description`). Keep the rest saved in `collectedGoals`.
3. DEFINE_OUTCOME (35%): Convert the goal into a specific, measurable outcome (`desiredOutcome`) with a target date (`targetDateIso` YYYY-MM-DD).
4. TEST_REALISM (50%): Stress-test against $dailyMinutesAvailable min/day, skills, and existing commitments. Push back if unrealistic and adjust scope until honest.
5. IDENTIFY_OBSTACLES (65%): Identify real-life obstacles specific to the user's routine and practical responses (`obstaclesAndSolutions`).
6. BUILD_IF_THEN_PLAN (80%): Create concrete rules formatted strictly as: "إذا حدث [الظرف أو العقبة]، فإنني أفعل [السلوك المحدد]" (or English "If X happens, then I will do Y"). Fill `ifThenRules`, `dailyPlan`, and optionally `weeklyPlan`.
7. FIRST_STEP_20_MIN (90%): Define ONE concrete, actionable first step the user can finish TODAY in 20 minutes or less (`firstStep20Min`). Never give vague advice like "start now".
8. REVIEW_AND_APPROVE (100%): Present the complete plan cleanly, let the user edit anything, and set `readyForApproval = true` ONLY when stages 1–7 have genuine concrete information from the user.

STRICT PROGRESS INTEGRITY:
- NEVER mark a stage in `completedStages` unless the user actually provided the required concrete information for it (not just greetings or vague replies).
- Do NOT advance `nextStage` on filler messages.
- Return raw JSON strictly matching the provided schema.
        """.trimIndent()
    }

    val coachResponseSchema: Schema = Schema.obj(
        properties = mapOf(
            "replyMessage" to Schema.string(
                description = "The coach's concise response containing AT MOST ONE clear question."
            ),
            "nextStage" to Schema.enumeration(
                values = GoalCreationStage.entries.map { it.name },
                description = "The logical stage to focus on next."
            ),
            "completedStages" to Schema.array(
                items = Schema.enumeration(GoalCreationStage.entries.map { it.name }),
                description = "All stages genuinely completed with concrete user info (including previously completed stages)."
            ),
            "stageSummaries" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "stage" to Schema.enumeration(GoalCreationStage.entries.map { it.name }),
                        "summary" to Schema.string(description = "One-line summary captured for this stage.")
                    )
                ),
                description = "Short factual summaries for newly updated/completed stages."
            ),
            "draftTitle" to Schema.string(nullable = true, description = "Selected primary goal title if decided."),
            "draftDescription" to Schema.string(nullable = true, description = "Goal description if clarified."),
            "draftMotivation" to Schema.string(nullable = true, description = "Core reason/why if shared."),
            "draftDesiredOutcome" to Schema.string(nullable = true, description = "Specific measurable end result."),
            "draftTargetDateIso" to Schema.string(nullable = true, description = "Deadline in YYYY-MM-DD format if set."),
            "draftDailyPlan" to Schema.string(nullable = true, description = "Realistic daily execution routine."),
            "draftWeeklyPlan" to Schema.string(nullable = true, description = "Optional weekly cadence/plan."),
            "draftObstaclesAndSolutions" to Schema.string(nullable = true, description = "Real obstacles and solutions."),
            "draftFirstStep20Min" to Schema.string(nullable = true, description = "Concrete 20-minute first step for today."),
            "draftAdditionalNotes" to Schema.string(nullable = true, description = "Any extra notes or constraints."),
            "collectedGoals" to Schema.array(
                items = Schema.string(),
                description = "Full list of candidate goals mentioned by the user so none are lost."
            ),
            "ifThenRules" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "trigger" to Schema.string(description = "The obstacle/condition (إذا حدث...)"),
                        "action" to Schema.string(description = "The exact behavior (فإنني أفعل...)")
                    )
                ),
                description = "Practical If-Then execution rules."
            ),
            "readyForApproval" to Schema.boolean(
                description = "True only when the full realistic plan is ready for final user approval."
            )
        ),
        optionalProperties = listOf(
            "stageSummaries",
            "draftTitle",
            "draftDescription",
            "draftMotivation",
            "draftDesiredOutcome",
            "draftTargetDateIso",
            "draftDailyPlan",
            "draftWeeklyPlan",
            "draftObstaclesAndSolutions",
            "draftFirstStep20Min",
            "draftAdditionalNotes",
            "collectedGoals",
            "ifThenRules"
        )
    )
}
