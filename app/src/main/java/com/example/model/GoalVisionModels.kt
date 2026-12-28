package com.example.model

enum class GoalStatus {
    DRAFT,
    ACTIVE,
    COMPLETED,
    POSTPONED,
    PAUSED
}

enum class ChatMessageRole {
    USER,
    MODEL
}

/**
 * The 8 structured stages for building a realistic goal with the AI coach.
 * Progress percentages match the exact creation milestones (separate from execution tracking).
 */
enum class GoalCreationStage(
    val stepNumber: Int,
    val progressPercent: Int,
    val titleAr: String,
    val titleEn: String,
    val shortTitleAr: String,
    val shortTitleEn: String
) {
    COLLECT_GOALS(
        stepNumber = 1,
        progressPercent = 10,
        titleAr = "جمع الأهداف",
        titleEn = "Collect Goals",
        shortTitleAr = "الجمع",
        shortTitleEn = "Collect"
    ),
    DISCOVER_PRIORITY(
        stepNumber = 2,
        progressPercent = 20,
        titleAr = "تحديد الأولوية والدافع",
        titleEn = "Priority & Motivation",
        shortTitleAr = "الأولوية",
        shortTitleEn = "Priority"
    ),
    DEFINE_OUTCOME(
        stepNumber = 3,
        progressPercent = 35,
        titleAr = "صياغة النتيجة الواضحة",
        titleEn = "Clear Outcome",
        shortTitleAr = "النتيجة",
        shortTitleEn = "Outcome"
    ),
    TEST_REALISM(
        stepNumber = 4,
        progressPercent = 50,
        titleAr = "اختبار واقعية الهدف",
        titleEn = "Test Realism",
        shortTitleAr = "الواقعية",
        shortTitleEn = "Realism"
    ),
    IDENTIFY_OBSTACLES(
        stepNumber = 5,
        progressPercent = 65,
        titleAr = "تحديد العقبات الحقيقية",
        titleEn = "Identify Obstacles",
        shortTitleAr = "العقبات",
        shortTitleEn = "Obstacles"
    ),
    BUILD_IF_THEN_PLAN(
        stepNumber = 6,
        progressPercent = 80,
        titleAr = "إنشاء خطة إذا... فإن",
        titleEn = "If-Then Plan",
        shortTitleAr = "الخطة",
        shortTitleEn = "If-Then"
    ),
    FIRST_STEP_20_MIN(
        stepNumber = 7,
        progressPercent = 90,
        titleAr = "تحديد الخطوة الأولى (20 دقيقة)",
        titleEn = "First 20-Min Step",
        shortTitleAr = "الخطوة الأولى",
        shortTitleEn = "First Step"
    ),
    REVIEW_AND_APPROVE(
        stepNumber = 8,
        progressPercent = 100,
        titleAr = "المراجعة والاعتماد",
        titleEn = "Review & Approve",
        shortTitleAr = "الاعتماد",
        shortTitleEn = "Approve"
    );

    fun title(isArabic: Boolean): String = if (isArabic) titleAr else titleEn
    fun shortTitle(isArabic: Boolean): String = if (isArabic) shortTitleAr else shortTitleEn

    fun progressBannerText(isArabic: Boolean): String {
        return if (isArabic) {
            "المرحلة $stepNumber من ${entries.size} — $titleAr"
        } else {
            "Stage $stepNumber of ${entries.size} — $titleEn"
        }
    }

    companion object {
        fun fromName(raw: String?): GoalCreationStage {
            return entries.firstOrNull { it.name == raw } ?: COLLECT_GOALS
        }
    }
}

data class VisionGoal(
    val id: String,
    val title: String,
    val description: String = "",
    val motivation: String = "",
    val desiredOutcome: String = "",
    val targetDateIso: String? = null,
    val dailyMinutesAvailable: Int = 60,
    val targetYear: Int = 2026,
    val status: GoalStatus = GoalStatus.DRAFT,
    val isPrimary: Boolean = false,
    val rawPlanText: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class GoalPlan(
    val goalId: String,
    val dailyPlan: String = "",
    val weeklyPlan: String = "",
    val obstaclesAndSolutions: String = "",
    val firstStep20Min: String = "",
    val additionalNotes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class GoalIfThenRule(
    val id: String,
    val goalId: String,
    val triggerCondition: String,
    val actionBehavior: String,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class GoalChatSession(
    val id: String,
    val goalId: String,
    val targetYear: Int,
    val dailyMinutesAvailable: Int,
    val currentStage: GoalCreationStage = GoalCreationStage.COLLECT_GOALS,
    val draftMessage: String = "",
    val collectedGoals: List<String> = emptyList(),
    val isCompleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class GoalChatMessage(
    val id: String,
    val sessionId: String,
    val role: ChatMessageRole,
    val content: String,
    val stage: GoalCreationStage,
    val createdAt: Long = System.currentTimeMillis()
)

data class GoalProgressEntry(
    val goalId: String,
    val dateIso: String,
    val completed: Boolean,
    val minutesSpent: Int = 0,
    val missedReason: String = "",
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

data class GoalCreationStageRecord(
    val goalId: String,
    val stage: GoalCreationStage,
    val isCompleted: Boolean = false,
    val summary: String = "",
    val completedAt: Long? = null
)

data class GoalExecutionStats(
    val totalLoggedDays: Int = 0,
    val completedDays: Int = 0,
    val missedDays: Int = 0,
    val currentStreakDays: Int = 0,
    val weeklyCommittedDays: Int = 0,
    val weeklyLoggedDays: Int = 0,
    val weeklyCommitmentPercent: Int? = null,
    val overallCommitmentPercent: Int? = null,
    val totalMinutesSpent: Int = 0,
    val recentCompletedDates: Set<String> = emptySet(),
    val topMissedReasons: List<Pair<String, Int>> = emptyList()
)

data class GoalWithDetails(
    val goal: VisionGoal,
    val plan: GoalPlan?,
    val rules: List<GoalIfThenRule>,
    val stages: List<GoalCreationStageRecord>,
    val progressEntries: List<GoalProgressEntry>,
    val latestSession: GoalChatSession?,
    val executionStats: GoalExecutionStats,
    val creationProgressPercent: Int
)

/**
 * Structured payload returned by the Gemini Goal Coach after each turn.
 */
data class CoachDraftUpdate(
    val title: String? = null,
    val description: String? = null,
    val motivation: String? = null,
    val desiredOutcome: String? = null,
    val targetDateIso: String? = null,
    val dailyPlan: String? = null,
    val weeklyPlan: String? = null,
    val obstaclesAndSolutions: String? = null,
    val firstStep20Min: String? = null,
    val additionalNotes: String? = null,
    val collectedGoals: List<String> = emptyList(),
    val ifThenRules: List<Pair<String, String>> = emptyList()
)

data class CoachTurnResult(
    val replyMessage: String,
    val nextStage: GoalCreationStage,
    val completedStages: List<GoalCreationStage>,
    val stageSummaries: Map<GoalCreationStage, String>,
    val draftUpdate: CoachDraftUpdate,
    val readyForApproval: Boolean,
    val modelUsed: String
)

data class ManualGoalInput(
    val existingGoalId: String? = null,
    val title: String,
    val description: String,
    val motivation: String,
    val desiredOutcome: String,
    val targetDateIso: String?,
    val dailyMinutesAvailable: Int,
    val targetYear: Int,
    val executionSteps: String,
    val weeklyPlan: String,
    val obstaclesAndSolutions: String,
    val ifThenRules: List<Pair<String, String>>,
    val firstStep20Min: String,
    val additionalNotes: String,
    val rawPlanText: String,
    val setAsPrimary: Boolean
)
