package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface GoalVisionDao {

    // Goals
    @Query("SELECT * FROM vision_goals ORDER BY isPrimary DESC, updatedAt DESC")
    fun observeAllGoals(): Flow<List<VisionGoalEntity>>

    @Query("SELECT * FROM vision_goals WHERE id = :goalId LIMIT 1")
    suspend fun getGoalById(goalId: String): VisionGoalEntity?

    @Query("SELECT * FROM vision_goals ORDER BY isPrimary DESC, updatedAt DESC")
    suspend fun getAllGoalsOnce(): List<VisionGoalEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertGoal(goal: VisionGoalEntity)

    @Query("DELETE FROM vision_goals WHERE id = :goalId")
    suspend fun deleteGoalById(goalId: String)

    @Query("UPDATE vision_goals SET isPrimary = 0, updatedAt = :now WHERE isPrimary = 1")
    suspend fun clearPrimaryFlags(now: Long)

    @Query("UPDATE vision_goals SET isPrimary = 1, status = 'ACTIVE', updatedAt = :now WHERE id = :goalId")
    suspend fun markGoalAsPrimary(goalId: String, now: Long)

    @Query("UPDATE vision_goals SET status = :status, isPrimary = CASE WHEN :status IN ('COMPLETED', 'POSTPONED', 'PAUSED') THEN 0 ELSE isPrimary END, updatedAt = :now WHERE id = :goalId")
    suspend fun updateGoalStatus(goalId: String, status: String, now: Long)

    // Plans
    @Query("SELECT * FROM goal_plans")
    fun observeAllPlans(): Flow<List<GoalPlanEntity>>

    @Query("SELECT * FROM goal_plans WHERE goalId = :goalId LIMIT 1")
    suspend fun getPlanByGoalId(goalId: String): GoalPlanEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlan(plan: GoalPlanEntity)

    // If-Then Rules
    @Query("SELECT * FROM goal_if_then_rules ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllRules(): Flow<List<GoalIfThenRuleEntity>>

    @Query("SELECT * FROM goal_if_then_rules WHERE goalId = :goalId ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getRulesForGoal(goalId: String): List<GoalIfThenRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRules(rules: List<GoalIfThenRuleEntity>)

    @Query("DELETE FROM goal_if_then_rules WHERE goalId = :goalId")
    suspend fun deleteRulesForGoal(goalId: String)

    // Chat Sessions
    @Query("SELECT * FROM goal_chat_sessions ORDER BY updatedAt DESC")
    fun observeAllSessions(): Flow<List<GoalChatSessionEntity>>

    @Query("SELECT * FROM goal_chat_sessions WHERE id = :sessionId LIMIT 1")
    suspend fun getSessionById(sessionId: String): GoalChatSessionEntity?

    @Query("SELECT * FROM goal_chat_sessions WHERE goalId = :goalId ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestSessionForGoal(goalId: String): GoalChatSessionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSession(session: GoalChatSessionEntity)

    @Query("UPDATE goal_chat_sessions SET draftMessage = :draft, updatedAt = :now WHERE id = :sessionId")
    suspend fun updateSessionDraft(sessionId: String, draft: String, now: Long)

    // Chat Messages
    @Query("SELECT * FROM goal_chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    fun observeMessagesForSession(sessionId: String): Flow<List<GoalChatMessageEntity>>

    @Query("SELECT * FROM goal_chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    suspend fun getMessagesForSessionOnce(sessionId: String): List<GoalChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: GoalChatMessageEntity)

    // Progress Entries
    @Query("SELECT * FROM goal_progress_entries ORDER BY dateIso DESC")
    fun observeAllProgressEntries(): Flow<List<GoalProgressEntryEntity>>

    @Query("SELECT * FROM goal_progress_entries WHERE goalId = :goalId ORDER BY dateIso DESC")
    suspend fun getProgressEntriesForGoal(goalId: String): List<GoalProgressEntryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgressEntry(entry: GoalProgressEntryEntity)

    @Query("DELETE FROM goal_progress_entries WHERE goalId = :goalId AND dateIso = :dateIso")
    suspend fun deleteProgressEntry(goalId: String, dateIso: String)

    // Creation Stages
    @Query("SELECT * FROM goal_creation_stages")
    fun observeAllStages(): Flow<List<GoalCreationStageEntity>>

    @Query("SELECT * FROM goal_creation_stages WHERE goalId = :goalId")
    suspend fun getStagesForGoal(goalId: String): List<GoalCreationStageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStages(stages: List<GoalCreationStageEntity>)

    // Transactions enforcing invariants
    @Transaction
    suspend fun setPrimaryGoal(goalId: String, now: Long = System.currentTimeMillis()) {
        val target = getGoalById(goalId) ?: return
        clearPrimaryFlags(now)
        markGoalAsPrimary(target.id, now)
    }

    @Transaction
    suspend fun saveGoalWithPlanAndRules(
        goal: VisionGoalEntity,
        plan: GoalPlanEntity,
        rules: List<GoalIfThenRuleEntity>,
        stages: List<GoalCreationStageEntity>? = null,
        session: GoalChatSessionEntity? = null
    ) {
        if (goal.isPrimary) {
            clearPrimaryFlags(goal.updatedAt)
        }
        upsertGoal(goal)
        upsertPlan(plan)
        deleteRulesForGoal(goal.id)
        if (rules.isNotEmpty()) {
            upsertRules(rules)
        }
        if (!stages.isNullOrEmpty()) {
            upsertStages(stages)
        }
        if (session != null) {
            upsertSession(session)
        }
    }

    @Transaction
    suspend fun approveGoalTransaction(
        goalId: String,
        setAsPrimary: Boolean,
        allStagesCompleted: List<GoalCreationStageEntity>,
        now: Long = System.currentTimeMillis()
    ) {
        val existing = getGoalById(goalId) ?: return
        if (setAsPrimary) {
            clearPrimaryFlags(now)
        }
        upsertGoal(
            existing.copy(
                status = "ACTIVE",
                isPrimary = if (setAsPrimary) true else existing.isPrimary,
                updatedAt = now
            )
        )
        upsertStages(allStagesCompleted)
        val latestSession = getLatestSessionForGoal(goalId)
        if (latestSession != null) {
            upsertSession(latestSession.copy(isCompleted = true, currentStageKey = "REVIEW_AND_APPROVE", updatedAt = now))
        }
    }
}
