package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.PrayerKey
import com.example.model.PrayerOffsetDirection
import com.example.model.RecurrenceType
import com.example.model.ScheduledTask
import com.example.model.TaskCategory
import com.example.model.TaskTimeType

@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val notes: String,
    val daysCsv: String,
    val timeType: String,
    val startMinutes: Int,
    val durationMinutes: Int,
    val linkedPrayer: String,
    val offsetDirection: String,
    val offsetMinutes: Int,
    val category: String,
    val colorHex: String,
    val sortOrder: Int,
    val createdAt: Long,
    val recurrenceType: String = RecurrenceType.WEEKDAYS.name,
    val intervalDays: Int = 2,
    val startDateIso: String? = null,
    val endDateIso: String? = null,
    val specificDateIso: String? = null,
    val sourcePresetId: String? = null,
    val excludedDatesCsv: String = ""
) {
    fun toDomain(): ScheduledTask {
        val parsedDays = daysCsv.split(",")
            .mapNotNull { it.trim().toIntOrNull() }
            .filter { it in 0..6 }
            .toSet()
        val parsedExcluded = excludedDatesCsv.split(",")
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
        return ScheduledTask(
            id = id,
            title = title,
            notes = notes,
            days = parsedDays,
            recurrenceType = runCatching { RecurrenceType.valueOf(recurrenceType) }
                .getOrDefault(RecurrenceType.WEEKDAYS),
            intervalDays = intervalDays.coerceAtLeast(2),
            startDateIso = startDateIso,
            endDateIso = endDateIso,
            specificDateIso = specificDateIso,
            sourcePresetId = sourcePresetId,
            excludedDatesIso = parsedExcluded,
            timeType = runCatching { TaskTimeType.valueOf(timeType) }.getOrDefault(TaskTimeType.FIXED),
            startMinutes = startMinutes,
            durationMinutes = durationMinutes,
            linkedPrayer = runCatching { PrayerKey.valueOf(linkedPrayer) }.getOrDefault(PrayerKey.FAJR),
            offsetDirection = runCatching { PrayerOffsetDirection.valueOf(offsetDirection) }
                .getOrDefault(PrayerOffsetDirection.AFTER),
            offsetMinutes = offsetMinutes,
            category = runCatching { TaskCategory.valueOf(category) }.getOrDefault(TaskCategory.WORK),
            colorHex = colorHex.ifBlank { TaskCategory.WORK.defaultColorHex },
            sortOrder = sortOrder,
            createdAt = createdAt
        )
    }

    companion object {
        fun fromDomain(task: ScheduledTask): TaskEntity = TaskEntity(
            id = task.id,
            title = task.title,
            notes = task.notes,
            daysCsv = task.days.sorted().joinToString(","),
            timeType = task.timeType.name,
            startMinutes = task.startMinutes,
            durationMinutes = task.durationMinutes,
            linkedPrayer = task.linkedPrayer.name,
            offsetDirection = task.offsetDirection.name,
            offsetMinutes = task.offsetMinutes,
            category = task.category.name,
            colorHex = task.colorHex,
            sortOrder = task.sortOrder,
            createdAt = task.createdAt,
            recurrenceType = task.recurrenceType.name,
            intervalDays = task.intervalDays.coerceAtLeast(2),
            startDateIso = task.startDateIso,
            endDateIso = task.endDateIso,
            specificDateIso = task.specificDateIso,
            sourcePresetId = task.sourcePresetId,
            excludedDatesCsv = task.excludedDatesIso.sorted().joinToString(",")
        )
    }
}

@Entity(
    tableName = "completion_records",
    primaryKeys = ["dateIso", "itemId"]
)
data class CompletionRecordEntity(
    val dateIso: String,
    val itemId: String
)

@Entity(tableName = "week_snapshots")
data class WeekSnapshotEntity(
    @PrimaryKey val weekStartIso: String,
    val snapshotJson: String,
    val capturedAt: Long
)

@Entity(tableName = "app_settings")
data class AppSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val settingsJson: String
)
