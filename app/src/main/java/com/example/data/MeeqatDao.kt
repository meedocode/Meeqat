package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface MeeqatDao {

    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAllTasksOnce(): List<TaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTask(task: TaskEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("DELETE FROM tasks WHERE id = :id")
    suspend fun deleteTaskById(id: String)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()

    @Transaction
    suspend fun replaceAllTasks(tasks: List<TaskEntity>) {
        deleteAllTasks()
        upsertTasks(tasks)
    }

    @Query("SELECT * FROM completion_records")
    fun observeCompletionRecords(): Flow<List<CompletionRecordEntity>>

    @Query("SELECT * FROM completion_records")
    suspend fun getCompletionRecordsOnce(): List<CompletionRecordEntity>

    @Query("SELECT COUNT(*) FROM completion_records WHERE dateIso = :dateIso AND itemId = :itemId")
    suspend fun isRecordCompleted(dateIso: String, itemId: String): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletionRecord(record: CompletionRecordEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertCompletionRecords(records: List<CompletionRecordEntity>)

    @Query("DELETE FROM completion_records WHERE dateIso = :dateIso AND itemId = :itemId")
    suspend fun deleteCompletionRecord(dateIso: String, itemId: String)

    @Query("DELETE FROM completion_records")
    suspend fun deleteAllCompletionRecords()

    @Query("SELECT * FROM week_snapshots ORDER BY weekStartIso DESC")
    fun observeWeekSnapshots(): Flow<List<WeekSnapshotEntity>>

    @Query("SELECT * FROM week_snapshots ORDER BY weekStartIso DESC")
    suspend fun getWeekSnapshotsOnce(): List<WeekSnapshotEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeekSnapshot(snapshot: WeekSnapshotEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWeekSnapshots(snapshots: List<WeekSnapshotEntity>)

    @Query("DELETE FROM week_snapshots")
    suspend fun deleteAllWeekSnapshots()

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun observeSettings(): Flow<AppSettingsEntity?>

    @Query("SELECT * FROM app_settings WHERE id = 1")
    suspend fun getSettingsOnce(): AppSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSettings(settings: AppSettingsEntity)

    @Transaction
    suspend fun toggleCompletionRecord(dateIso: String, itemId: String): Boolean {
        val exists = isRecordCompleted(dateIso, itemId) > 0
        if (exists) {
            deleteCompletionRecord(dateIso, itemId)
        } else {
            insertCompletionRecord(CompletionRecordEntity(dateIso, itemId))
        }
        return !exists
    }

    @Transaction
    suspend fun replaceAllData(
        tasks: List<TaskEntity>,
        records: List<CompletionRecordEntity>,
        snapshots: List<WeekSnapshotEntity>,
        settings: AppSettingsEntity
    ) {
        deleteAllTasks()
        deleteAllCompletionRecords()
        deleteAllWeekSnapshots()
        upsertTasks(tasks)
        insertCompletionRecords(records)
        upsertWeekSnapshots(snapshots)
        upsertSettings(settings)
    }

    @Transaction
    suspend fun clearAllData(defaultSettings: AppSettingsEntity) {
        deleteAllTasks()
        deleteAllCompletionRecords()
        deleteAllWeekSnapshots()
        upsertSettings(defaultSettings)
    }
}
