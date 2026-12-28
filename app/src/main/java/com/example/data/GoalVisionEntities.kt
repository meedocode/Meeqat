package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.ChatMessageRole
import com.example.model.GoalChatMessage
import com.example.model.GoalChatSession
import com.example.model.GoalCreationStage
import com.example.model.GoalCreationStageRecord
import com.example.model.GoalIfThenRule
import com.example.model.GoalPlan
import com.example.model.GoalProgressEntry
import com.example.model.GoalStatus
import com.example.model.VisionGoal
import org.json.JSONArray

@Entity(tableName = "vision_goals")
data class VisionGoalEntity(
    @PrimaryKey val id: String,
    val title: String,
    val description: String,
    val motivation: String,
    val desiredOutcome: String,
    val targetDateIso: String?,
    val dailyMinutesAvailable: Int,
    val targetYear: Int,
    val status: String,
    val isPrimary: Boolean,
    val rawPlanText: String,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): VisionGoal = VisionGoal(
        id = id,
        title = title,
        description = description,
        motivation = motivation,
        desiredOutcome = desiredOutcome,
        targetDateIso = targetDateIso,
        dailyMinutesAvailable = dailyMinutesAvailable.coerceIn(5, 720),
        targetYear = targetYear,
        status = runCatching { GoalStatus.valueOf(status) }.getOrDefault(GoalStatus.DRAFT),
        isPrimary = isPrimary,
        rawPlanText = rawPlanText,
        createdAt = createdAt,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(goal: VisionGoal): VisionGoalEntity = VisionGoalEntity(
            id = goal.id,
            title = goal.title,
            description = goal.description,
            motivation = goal.motivation,
            desiredOutcome = goal.desiredOutcome,
            targetDateIso = goal.targetDateIso,
            dailyMinutesAvailable = goal.dailyMinutesAvailable.coerceIn(5, 720),
            targetYear = goal.targetYear,
            status = goal.status.name,
            isPrimary = goal.isPrimary,
            rawPlanText = goal.rawPlanText,
            createdAt = goal.createdAt,
            updatedAt = goal.updatedAt
        )
    }
}

@Entity(
    tableName = "goal_plans",
    foreignKeys = [
        ForeignKey(
            entity = VisionGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GoalPlanEntity(
    @PrimaryKey val goalId: String,
    val dailyPlan: String,
    val weeklyPlan: String,
    val obstaclesAndSolutions: String,
    val firstStep20Min: String,
    val additionalNotes: String,
    val updatedAt: Long
) {
    fun toDomain(): GoalPlan = GoalPlan(
        goalId = goalId,
        dailyPlan = dailyPlan,
        weeklyPlan = weeklyPlan,
        obstaclesAndSolutions = obstaclesAndSolutions,
        firstStep20Min = firstStep20Min,
        additionalNotes = additionalNotes,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(plan: GoalPlan): GoalPlanEntity = GoalPlanEntity(
            goalId = plan.goalId,
            dailyPlan = plan.dailyPlan,
            weeklyPlan = plan.weeklyPlan,
            obstaclesAndSolutions = plan.obstaclesAndSolutions,
            firstStep20Min = plan.firstStep20Min,
            additionalNotes = plan.additionalNotes,
            updatedAt = plan.updatedAt
        )
    }
}

@Entity(
    tableName = "goal_if_then_rules",
    indices = [Index("goalId")],
    foreignKeys = [
        ForeignKey(
            entity = VisionGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GoalIfThenRuleEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val triggerCondition: String,
    val actionBehavior: String,
    val sortOrder: Int,
    val createdAt: Long
) {
    fun toDomain(): GoalIfThenRule = GoalIfThenRule(
        id = id,
        goalId = goalId,
        triggerCondition = triggerCondition,
        actionBehavior = actionBehavior,
        sortOrder = sortOrder,
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(rule: GoalIfThenRule): GoalIfThenRuleEntity = GoalIfThenRuleEntity(
            id = rule.id,
            goalId = rule.goalId,
            triggerCondition = rule.triggerCondition,
            actionBehavior = rule.actionBehavior,
            sortOrder = rule.sortOrder,
            createdAt = rule.createdAt
        )
    }
}

@Entity(
    tableName = "goal_chat_sessions",
    indices = [Index("goalId")],
    foreignKeys = [
        ForeignKey(
            entity = VisionGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GoalChatSessionEntity(
    @PrimaryKey val id: String,
    val goalId: String,
    val targetYear: Int,
    val dailyMinutesAvailable: Int,
    val currentStageKey: String,
    val draftMessage: String,
    val collectedGoalsJson: String,
    val isCompleted: Boolean,
    val createdAt: Long,
    val updatedAt: Long
) {
    fun toDomain(): GoalChatSession {
        val collected = runCatching {
            val arr = JSONArray(collectedGoalsJson)
            (0 until arr.length()).mapNotNull { i -> arr.optString(i).takeIf { it.isNotBlank() } }
        }.getOrDefault(emptyList())

        return GoalChatSession(
            id = id,
            goalId = goalId,
            targetYear = targetYear,
            dailyMinutesAvailable = dailyMinutesAvailable.coerceIn(5, 720),
            currentStage = GoalCreationStage.fromName(currentStageKey),
            draftMessage = draftMessage,
            collectedGoals = collected,
            isCompleted = isCompleted,
            createdAt = createdAt,
            updatedAt = updatedAt
        )
    }

    companion object {
        fun fromDomain(session: GoalChatSession): GoalChatSessionEntity {
            val arr = JSONArray()
            session.collectedGoals.forEach { arr.put(it) }
            return GoalChatSessionEntity(
                id = session.id,
                goalId = session.goalId,
                targetYear = session.targetYear,
                dailyMinutesAvailable = session.dailyMinutesAvailable.coerceIn(5, 720),
                currentStageKey = session.currentStage.name,
                draftMessage = session.draftMessage,
                collectedGoalsJson = arr.toString(),
                isCompleted = session.isCompleted,
                createdAt = session.createdAt,
                updatedAt = session.updatedAt
            )
        }
    }
}

@Entity(
    tableName = "goal_chat_messages",
    indices = [Index("sessionId")],
    foreignKeys = [
        ForeignKey(
            entity = GoalChatSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GoalChatMessageEntity(
    @PrimaryKey val id: String,
    val sessionId: String,
    val role: String,
    val content: String,
    val stageKey: String,
    val createdAt: Long
) {
    fun toDomain(): GoalChatMessage = GoalChatMessage(
        id = id,
        sessionId = sessionId,
        role = runCatching { ChatMessageRole.valueOf(role) }.getOrDefault(ChatMessageRole.USER),
        content = content,
        stage = GoalCreationStage.fromName(stageKey),
        createdAt = createdAt
    )

    companion object {
        fun fromDomain(message: GoalChatMessage): GoalChatMessageEntity = GoalChatMessageEntity(
            id = message.id,
            sessionId = message.sessionId,
            role = message.role.name,
            content = message.content,
            stageKey = message.stage.name,
            createdAt = message.createdAt
        )
    }
}

@Entity(
    tableName = "goal_progress_entries",
    primaryKeys = ["goalId", "dateIso"],
    indices = [Index("goalId")],
    foreignKeys = [
        ForeignKey(
            entity = VisionGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GoalProgressEntryEntity(
    val goalId: String,
    val dateIso: String,
    val completed: Boolean,
    val minutesSpent: Int,
    val missedReason: String,
    val note: String,
    val updatedAt: Long
) {
    fun toDomain(): GoalProgressEntry = GoalProgressEntry(
        goalId = goalId,
        dateIso = dateIso,
        completed = completed,
        minutesSpent = minutesSpent,
        missedReason = missedReason,
        note = note,
        updatedAt = updatedAt
    )

    companion object {
        fun fromDomain(entry: GoalProgressEntry): GoalProgressEntryEntity = GoalProgressEntryEntity(
            goalId = entry.goalId,
            dateIso = entry.dateIso,
            completed = entry.completed,
            minutesSpent = entry.minutesSpent,
            missedReason = entry.missedReason,
            note = entry.note,
            updatedAt = entry.updatedAt
        )
    }
}

@Entity(
    tableName = "goal_creation_stages",
    primaryKeys = ["goalId", "stageKey"],
    indices = [Index("goalId")],
    foreignKeys = [
        ForeignKey(
            entity = VisionGoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class GoalCreationStageEntity(
    val goalId: String,
    val stageKey: String,
    val isCompleted: Boolean,
    val summary: String,
    val completedAt: Long?
) {
    fun toDomain(): GoalCreationStageRecord = GoalCreationStageRecord(
        goalId = goalId,
        stage = GoalCreationStage.fromName(stageKey),
        isCompleted = isCompleted,
        summary = summary,
        completedAt = completedAt
    )

    companion object {
        fun fromDomain(record: GoalCreationStageRecord): GoalCreationStageEntity = GoalCreationStageEntity(
            goalId = record.goalId,
            stageKey = record.stage.name,
            isCompleted = record.isCompleted,
            summary = record.summary,
            completedAt = record.completedAt
        )
    }
}
