package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        TaskEntity::class,
        CompletionRecordEntity::class,
        WeekSnapshotEntity::class,
        AppSettingsEntity::class,
        VisionGoalEntity::class,
        GoalPlanEntity::class,
        GoalIfThenRuleEntity::class,
        GoalChatSessionEntity::class,
        GoalChatMessageEntity::class,
        GoalProgressEntryEntity::class,
        GoalCreationStageEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class MeeqatDatabase : RoomDatabase() {
    abstract fun meeqatDao(): MeeqatDao
    abstract fun goalVisionDao(): GoalVisionDao

    companion object {
        @Volatile
        private var INSTANCE: MeeqatDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS completion_records (
                        dateIso TEXT NOT NULL,
                        itemId TEXT NOT NULL,
                        PRIMARY KEY(dateIso, itemId)
                    )
                    """.trimIndent()
                )

                // Preserve completed tasks from v1
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO completion_records (dateIso, itemId)
                    SELECT dateIso, id FROM tasks WHERE isCompleted = 1
                    """.trimIndent()
                )

                // Preserve logged obligatory prayers from v1 prayer_logs
                listOf("FAJR", "DHUHR", "ASR", "MAGHRIB", "ISHA").forEach { prayer ->
                    db.execSQL(
                        """
                        INSERT OR IGNORE INTO completion_records (dateIso, itemId)
                        SELECT dateIso, 'prayer:$prayer'
                        FROM prayer_logs
                        WHERE completedPrayersCsv LIKE '%$prayer%'
                        """.trimIndent()
                    )
                }

                // Migrate tasks table non-destructively to repeating weekday schema
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS tasks_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        notes TEXT NOT NULL,
                        daysCsv TEXT NOT NULL,
                        timeType TEXT NOT NULL,
                        startMinutes INTEGER NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        linkedPrayer TEXT NOT NULL,
                        offsetDirection TEXT NOT NULL,
                        offsetMinutes INTEGER NOT NULL,
                        category TEXT NOT NULL,
                        colorHex TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    INSERT INTO tasks_new (
                        id, title, notes, daysCsv, timeType, startMinutes, durationMinutes,
                        linkedPrayer, offsetDirection, offsetMinutes, category, colorHex, sortOrder, createdAt
                    )
                    SELECT
                        id, title, notes,
                        COALESCE(CAST(strftime('%w', dateIso) AS TEXT), '0'),
                        timeType, startMinutes, durationMinutes,
                        linkedPrayer, offsetDirection, offsetMinutes, category,
                        CASE category
                            WHEN 'WORSHIP' THEN '#0F5E4B'
                            WHEN 'WORK' THEN '#2B6CB0'
                            WHEN 'STUDY' THEN '#7B4BAF'
                            WHEN 'HEALTH' THEN '#2F855A'
                            WHEN 'FAMILY' THEN '#C05621'
                            ELSE '#4A5568'
                        END,
                        sortOrder, createdAt
                    FROM tasks
                    """.trimIndent()
                )

                db.execSQL("DROP TABLE tasks")
                db.execSQL("ALTER TABLE tasks_new RENAME TO tasks")
                db.execSQL("DROP TABLE IF EXISTS prayer_logs")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN recurrenceType TEXT NOT NULL DEFAULT 'WEEKDAYS'")
                db.execSQL("ALTER TABLE tasks ADD COLUMN intervalDays INTEGER NOT NULL DEFAULT 2")
                db.execSQL("ALTER TABLE tasks ADD COLUMN startDateIso TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN endDateIso TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN specificDateIso TEXT")
                db.execSQL("ALTER TABLE tasks ADD COLUMN sourcePresetId TEXT")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS vision_goals (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        description TEXT NOT NULL,
                        motivation TEXT NOT NULL,
                        desiredOutcome TEXT NOT NULL,
                        targetDateIso TEXT,
                        dailyMinutesAvailable INTEGER NOT NULL,
                        targetYear INTEGER NOT NULL,
                        status TEXT NOT NULL,
                        isPrimary INTEGER NOT NULL,
                        rawPlanText TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_plans (
                        goalId TEXT NOT NULL PRIMARY KEY,
                        dailyPlan TEXT NOT NULL,
                        weeklyPlan TEXT NOT NULL,
                        obstaclesAndSolutions TEXT NOT NULL,
                        firstStep20Min TEXT NOT NULL,
                        additionalNotes TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(goalId) REFERENCES vision_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_if_then_rules (
                        id TEXT NOT NULL PRIMARY KEY,
                        goalId TEXT NOT NULL,
                        triggerCondition TEXT NOT NULL,
                        actionBehavior TEXT NOT NULL,
                        sortOrder INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(goalId) REFERENCES vision_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_goal_if_then_rules_goalId ON goal_if_then_rules(goalId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_chat_sessions (
                        id TEXT NOT NULL PRIMARY KEY,
                        goalId TEXT NOT NULL,
                        targetYear INTEGER NOT NULL,
                        dailyMinutesAvailable INTEGER NOT NULL,
                        currentStageKey TEXT NOT NULL,
                        draftMessage TEXT NOT NULL,
                        collectedGoalsJson TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        FOREIGN KEY(goalId) REFERENCES vision_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_goal_chat_sessions_goalId ON goal_chat_sessions(goalId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_chat_messages (
                        id TEXT NOT NULL PRIMARY KEY,
                        sessionId TEXT NOT NULL,
                        role TEXT NOT NULL,
                        content TEXT NOT NULL,
                        stageKey TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES goal_chat_sessions(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_goal_chat_messages_sessionId ON goal_chat_messages(sessionId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_progress_entries (
                        goalId TEXT NOT NULL,
                        dateIso TEXT NOT NULL,
                        completed INTEGER NOT NULL,
                        minutesSpent INTEGER NOT NULL,
                        missedReason TEXT NOT NULL,
                        note TEXT NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(goalId, dateIso),
                        FOREIGN KEY(goalId) REFERENCES vision_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_goal_progress_entries_goalId ON goal_progress_entries(goalId)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS goal_creation_stages (
                        goalId TEXT NOT NULL,
                        stageKey TEXT NOT NULL,
                        isCompleted INTEGER NOT NULL,
                        summary TEXT NOT NULL,
                        completedAt INTEGER,
                        PRIMARY KEY(goalId, stageKey),
                        FOREIGN KEY(goalId) REFERENCES vision_goals(id) ON UPDATE NO ACTION ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_goal_creation_stages_goalId ON goal_creation_stages(goalId)")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE tasks ADD COLUMN excludedDatesCsv TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): MeeqatDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MeeqatDatabase::class.java,
                    "meeqat_db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
