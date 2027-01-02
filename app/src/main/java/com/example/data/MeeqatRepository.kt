package com.example.data

import com.example.domain.DateUtils
import com.example.domain.PrayerCalculator
import com.example.domain.StatisticsCalculator
import com.example.model.AppSettings
import com.example.model.AsrMethod
import com.example.model.CalculationMethod
import com.example.model.DayPrayerTimes
import com.example.model.ManualPrayerTimes
import com.example.model.MeeqatBackup
import com.example.model.PrayerKey
import com.example.model.PrayerMode
import com.example.model.PrayerOffsetDirection
import com.example.model.PrayerSettings
import com.example.model.RecurrenceType
import com.example.model.ScheduleViewMode
import com.example.model.ScheduledTask
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.model.ThemeMode
import com.example.model.WeekSnapshot
import com.example.model.WeekStartDay
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.UUID

class MeeqatRepository(private val dao: MeeqatDao) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val settingsAdapter = moshi.adapter(AppSettings::class.java)
    private val snapshotAdapter = moshi.adapter(WeekSnapshot::class.java)
    private val backupAdapter = moshi.adapter(MeeqatBackup::class.java).indent("  ")

    val tasksFlow: Flow<List<ScheduledTask>> =
        dao.observeAllTasks().map { list -> list.map { it.toDomain() } }

    val completionRecordsFlow: Flow<Map<String, Set<String>>> =
        dao.observeCompletionRecords().map { rows ->
            rows.groupBy({ it.dateIso }, { it.itemId })
                .mapValues { (_, items) -> items.toSet() }
        }

    val weekSnapshotsFlow: Flow<Map<String, WeekSnapshot>> =
        dao.observeWeekSnapshots().map { rows ->
            rows.mapNotNull { entity ->
                runCatching { snapshotAdapter.fromJson(entity.snapshotJson) }
                    .getOrNull()
                    ?.let { entity.weekStartIso to it }
            }.toMap()
        }

    val settingsFlow: Flow<AppSettings> =
        dao.observeSettings().map { entity ->
            if (entity == null) {
                defaultAppSettings()
            } else {
                runCatching { settingsAdapter.fromJson(entity.settingsJson) }
                    .getOrNull() ?: defaultAppSettings()
            }
        }

    private fun defaultAppSettings(): AppSettings = AppSettings(
        prayerSettings = PrayerSettings(
            timezoneOffsetHours = DateUtils.defaultTimezoneOffsetHours()
        )
    )

    suspend fun saveSettings(settings: AppSettings) {
        val json = settingsAdapter.toJson(settings)
        dao.upsertSettings(AppSettingsEntity(id = 1, settingsJson = json))
    }

    suspend fun upsertTask(task: ScheduledTask) {
        dao.upsertTask(TaskEntity.fromDomain(task))
    }

    suspend fun upsertTasks(tasks: List<ScheduledTask>) {
        dao.upsertTasks(tasks.map { TaskEntity.fromDomain(it) })
    }

    suspend fun deleteTask(taskId: String) {
        dao.deleteTaskById(taskId)
    }

    suspend fun replaceAllTasks(tasks: List<ScheduledTask>) {
        dao.replaceAllTasks(tasks.map { TaskEntity.fromDomain(it) })
    }

    suspend fun toggleCompletion(dateIso: String, itemId: String) {
        dao.toggleCompletionRecord(dateIso, itemId)
    }

    /**
     * Captures a snapshot ONLY for the explicit [weekStartIso] (typically the active current week)
     * when user data exists or changes, preserving its exact prayer times and settings.
     * Never retroactively creates snapshots for unvisited past weeks during rendering.
     */
    suspend fun saveWeekSnapshot(weekStartIso: String, settings: AppSettings) {
        val weekDays = DateUtils.daysOfWeek(weekStartIso)
        val weekDaySet = weekDays.toSet()

        val allTasks = dao.getAllTasksOnce().map { it.toDomain() }
        val activeTasks = allTasks.filter {
            when (it.recurrenceType) {
                RecurrenceType.ONE_TIME -> it.specificDateIso != null && it.specificDateIso in weekDaySet
                RecurrenceType.EVERY_N_DAYS, RecurrenceType.DATE_RANGE -> true
                RecurrenceType.WEEKDAYS -> it.timeType == TaskTimeType.UNTIMED || it.days.isNotEmpty()
            }
        }

        val weekRecords = dao.getCompletionRecordsOnce()
            .filter { it.dateIso in weekDaySet }
            .groupBy({ it.dateIso }, { it.itemId })

        if (activeTasks.isEmpty() && weekRecords.isEmpty()) return

        val prayerMap = weekDays.associateWith { date ->
            PrayerCalculator.resolvePrayerTimes(date, settings.prayerSettings)
        }

        val snapshot = WeekSnapshot(
            weekStartIso = weekStartIso,
            prayerTimesByDate = prayerMap,
            settings = settings.prayerSettings,
            tasks = activeTasks,
            completionRecords = weekRecords,
            capturedAt = System.currentTimeMillis()
        )
        dao.upsertWeekSnapshot(
            WeekSnapshotEntity(
                weekStartIso = weekStartIso,
                snapshotJson = snapshotAdapter.toJson(snapshot),
                capturedAt = snapshot.capturedAt
            )
        )
    }

    suspend fun exportBackupJson(): String {
        val settingsEntity = dao.getSettingsOnce()
        val settings = settingsEntity?.let {
            runCatching { settingsAdapter.fromJson(it.settingsJson) }.getOrNull()
        } ?: defaultAppSettings()

        val tasks = dao.getAllTasksOnce().map { it.toDomain() }
        val records = dao.getCompletionRecordsOnce()
            .groupBy({ it.dateIso }, { it.itemId })
        val snapshots = dao.getWeekSnapshotsOnce().mapNotNull { entity ->
            runCatching { snapshotAdapter.fromJson(entity.snapshotJson) }.getOrNull()
        }

        val backup = MeeqatBackup(
            version = 4,
            exportedAt = System.currentTimeMillis(),
            settings = settings,
            tasks = tasks,
            records = records,
            weekSnapshots = snapshots
        )
        return backupAdapter.toJson(backup)
    }

    /**
     * Dual-schema JSON backup importer:
     * 1) Detects and migrates legacy v3 (`weekly-grid-data-v2`) JSON backups seamlessly.
     * 2) Restores native v4 `MeeqatBackup` JSON backups cleanly.
     */
    suspend fun importBackupJson(json: String): Boolean {
        val trimmed = json.trim()
        if (trimmed.isEmpty()) return false

        val root = runCatching { JSONObject(trimmed) }.getOrNull() ?: return false
        val isLegacyV3 = isLegacyV3Backup(root)

        val imported: MeeqatBackup = if (isLegacyV3) {
            parseLegacyV3Backup(root) ?: return false
        } else {
            runCatching { backupAdapter.fromJson(trimmed) }.getOrNull() ?: return false
        }

        val taskEntities = imported.tasks.map { TaskEntity.fromDomain(it) }
        val mergedRecords = imported.records.mapValues { (_, list) -> list.toMutableSet() }.toMutableMap()
        imported.weekSnapshots.forEach { snap ->
            snap.completionRecords.forEach { (dateIso, itemIds) ->
                val set = mergedRecords.getOrPut(dateIso) { mutableSetOf() }
                set.addAll(itemIds)
            }
        }
        val recordEntities = mergedRecords.flatMap { (dateIso, itemIds) ->
            itemIds.map { itemId ->
                CompletionRecordEntity(dateIso = dateIso, itemId = itemId)
            }
        }
        val snapshotEntities = imported.weekSnapshots.map { snap ->
            WeekSnapshotEntity(
                weekStartIso = snap.weekStartIso,
                snapshotJson = snapshotAdapter.toJson(snap),
                capturedAt = snap.capturedAt
            )
        }
        val settingsEntity = AppSettingsEntity(
            id = 1,
            settingsJson = settingsAdapter.toJson(imported.settings)
        )
        dao.replaceAllData(taskEntities, recordEntities, snapshotEntities, settingsEntity)
        return true
    }

    suspend fun syncSnapshotCompletionsIfPresent(weekStartIso: String) {
        val existingEntity = dao.getWeekSnapshotsOnce().firstOrNull { it.weekStartIso == weekStartIso } ?: return
        val existingSnap = runCatching { snapshotAdapter.fromJson(existingEntity.snapshotJson) }.getOrNull() ?: return
        val weekDaySet = DateUtils.daysOfWeek(weekStartIso).toSet()
        val weekRecords = dao.getCompletionRecordsOnce()
            .filter { it.dateIso in weekDaySet }
            .groupBy({ it.dateIso }, { it.itemId })
        val updated = existingSnap.copy(completionRecords = weekRecords)
        dao.upsertWeekSnapshot(
            WeekSnapshotEntity(
                weekStartIso = weekStartIso,
                snapshotJson = snapshotAdapter.toJson(updated),
                capturedAt = updated.capturedAt
            )
        )
    }

    private fun isLegacyV3Backup(root: JSONObject): Boolean {
        val version = root.optInt("version", -1)
        if (version in 1..3) return true
        val tasksArr = root.optJSONArray("tasks")
        if (tasksArr != null && tasksArr.length() > 0) {
            val first = tasksArr.optJSONObject(0)
            if (first != null && first.has("name")) return true
        }
        val settingsObj = root.optJSONObject("settings")
        if (settingsObj != null && (settingsObj.has("prayerMode") || settingsObj.has("scheduleMode"))) {
            return true
        }
        return false
    }

    private fun parseLegacyV3Backup(root: JSONObject): MeeqatBackup? {
        val defaults = defaultAppSettings()
        val settingsObj = root.optJSONObject("settings") ?: return null
        val prayerTimesObj = root.optJSONObject("prayerTimes")

        val settings = parseLegacySettings(settingsObj, prayerTimesObj, defaults)
        val tasksArr = root.optJSONArray("tasks") ?: JSONArray()
        val tasks = parseLegacyTasks(tasksArr, settings.accentColorHex)

        val recordsObj = root.optJSONObject("records") ?: JSONObject()
        val recordsMap = mutableMapOf<String, List<String>>()
        val dateKeys = recordsObj.keys()
        while (dateKeys.hasNext()) {
            val dateIso = dateKeys.next()
            val dayObj = recordsObj.optJSONObject(dateIso) ?: continue
            val doneList = mutableListOf<String>()
            val itemKeys = dayObj.keys()
            while (itemKeys.hasNext()) {
                val rawKey = itemKeys.next()
                if (dayObj.optBoolean(rawKey, false)) {
                    doneList.add(normalizeLegacyRecordKey(rawKey))
                }
            }
            if (doneList.isNotEmpty()) {
                recordsMap[dateIso] = doneList
            }
        }

        val snapshotsObj = root.optJSONObject("weekSnapshots")
        val snapshots = mutableListOf<WeekSnapshot>()
        if (snapshotsObj != null) {
            val weekKeys = snapshotsObj.keys()
            while (weekKeys.hasNext()) {
                val weekStartIso = weekKeys.next()
                val snapObj = snapshotsObj.optJSONObject(weekStartIso) ?: continue
                val snapSettingsObj = snapObj.optJSONObject("settings") ?: settingsObj
                val snapPrayerObj = snapObj.optJSONObject("prayerTimes") ?: prayerTimesObj
                val snapSettings = parseLegacySettings(snapSettingsObj, snapPrayerObj, settings)
                val snapTasks = parseLegacyTasks(
                    snapObj.optJSONArray("tasks") ?: JSONArray(),
                    snapSettings.accentColorHex
                )
                val weekDays = DateUtils.daysOfWeek(weekStartIso)
                val prayerByDate = weekDays.associateWith { d ->
                    PrayerCalculator.resolvePrayerTimes(d, snapSettings.prayerSettings)
                }
                val weekRecords = weekDays.mapNotNull { d ->
                    recordsMap[d]?.let { d to it }
                }.toMap()
                val capturedAt = snapObj.optString("createdAt", "").let { iso ->
                    parseIsoTimestamp(iso) ?: System.currentTimeMillis()
                }
                snapshots.add(
                    WeekSnapshot(
                        weekStartIso = weekStartIso,
                        prayerTimesByDate = prayerByDate,
                        settings = snapSettings.prayerSettings,
                        tasks = snapTasks,
                        completionRecords = weekRecords,
                        capturedAt = capturedAt
                    )
                )
            }
        }

        return MeeqatBackup(
            version = 4,
            exportedAt = System.currentTimeMillis(),
            settings = settings,
            tasks = tasks,
            records = recordsMap,
            weekSnapshots = snapshots
        )
    }

    private fun parseLegacySettings(
        obj: JSONObject,
        prayerTimesObj: JSONObject?,
        fallback: AppSettings
    ): AppSettings {
        val theme = when (obj.optString("theme", "light")) {
            "dark" -> ThemeMode.DARK
            "system" -> ThemeMode.SYSTEM
            else -> ThemeMode.LIGHT
        }
        val accent = obj.optString("accent", fallback.accentColorHex)
            .takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) }
            ?: fallback.accentColorHex

        val weekStart = when (obj.optInt("weekStart", 0)) {
            6 -> WeekStartDay.SATURDAY
            1 -> WeekStartDay.MONDAY
            else -> WeekStartDay.SUNDAY
        }
        val use12Hour = obj.optString("timeFormat", "24") == "12"
        val defaultView = if (obj.optString("scheduleMode", "horizontal") == "vertical") {
            ScheduleViewMode.VERTICAL
        } else {
            ScheduleViewMode.TIMELINE
        }
        val timelineStart = obj.optInt("timelineStart", 4).coerceIn(0, 12)
        val timelineEnd = obj.optInt("timelineEnd", 24).coerceIn(13, 24)
        val timelineHeight = obj.optInt("timelineHeight", 240).coerceIn(180, 420)
        val prayerMode = if (obj.optString("prayerMode", "auto") == "manual") {
            PrayerMode.MANUAL
        } else {
            PrayerMode.AUTO
        }
        val method = when (obj.optString("calculationMethod", "makkah")) {
            "egypt" -> CalculationMethod.EGYPT
            "karachi" -> CalculationMethod.KARACHI
            "muslim-world" -> CalculationMethod.MWL
            "tehran" -> CalculationMethod.TEHRAN
            "isna" -> CalculationMethod.ISNA
            "custom" -> CalculationMethod.CUSTOM
            else -> CalculationMethod.MAKKAH
        }
        val manualTimes = if (prayerTimesObj != null) {
            ManualPrayerTimes(
                fajr = prayerTimesObj.optString("fajr", "05:00").ifBlank { "05:00" },
                sunrise = prayerTimesObj.optString("sunrise", "06:15").ifBlank { "06:15" },
                dhuhr = prayerTimesObj.optString("dhuhr", "12:00").ifBlank { "12:00" },
                asr = prayerTimesObj.optString("asr", "15:30").ifBlank { "15:30" },
                maghrib = prayerTimesObj.optString("maghrib", "18:00").ifBlank { "18:00" },
                isha = prayerTimesObj.optString("isha", "19:30").ifBlank { "19:30" }
            )
        } else {
            fallback.prayerSettings.manualPrayerTimes
        }

        val lat = obj.optDouble("latitude", fallback.prayerSettings.latitude)
        val lng = obj.optDouble("longitude", fallback.prayerSettings.longitude)
        val fajrAngle = obj.optDouble("fajrAngle", 18.5)
        val ishaAngle = obj.optDouble("ishaAngle", 17.0)

        return fallback.copy(
            themeMode = theme,
            accentColorHex = accent,
            weekStart = weekStart,
            use12HourFormat = use12Hour,
            defaultViewMode = defaultView,
            timelineStartHour = timelineStart,
            timelineEndHour = timelineEnd,
            timelineHeightDp = timelineHeight,
            prayerSettings = fallback.prayerSettings.copy(
                prayerMode = prayerMode,
                latitude = if (lat.isFinite()) PrayerCalculator.clampLatitude(lat) else fallback.prayerSettings.latitude,
                longitude = if (lng.isFinite()) PrayerCalculator.normalizeLongitude(lng) else fallback.prayerSettings.longitude,
                method = method,
                customFajrAngle = if (fajrAngle.isFinite()) fajrAngle.coerceIn(10.0, 24.0) else 18.5,
                customIshaAngle = if (ishaAngle.isFinite()) ishaAngle.coerceIn(10.0, 24.0) else 17.0,
                manualPrayerTimes = manualTimes
            )
        )
    }

    private fun parseLegacyTasks(arr: JSONArray, fallbackAccent: String): List<ScheduledTask> {
        val result = mutableListOf<ScheduledTask>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val id = obj.optString("id", "").ifBlank { UUID.randomUUID().toString() }
            val title = obj.optString("name", "").trim()
            if (title.isEmpty()) continue

            val untimed = obj.optBoolean("untimed", false)
            val relationRaw = obj.optString("prayerRelation", "").trim()
            val startMin = DateUtils.parseHhMmToMinutes(obj.optString("start", "")) ?: 480
            val endMin = DateUtils.parseHhMmToMinutes(obj.optString("end", "")) ?: (startMin + 60)
            val duration = (endMin - startMin).coerceIn(15, 720)

            val daysArr = obj.optJSONArray("days")
            val daysSet = mutableSetOf<Int>()
            if (daysArr != null) {
                for (d in 0 until daysArr.length()) {
                    val dayVal = daysArr.optInt(d, -1)
                    if (dayVal in 0..6) daysSet.add(dayVal)
                }
            }
            if (!untimed && daysSet.isEmpty()) daysSet.add(0)

            var timeType = if (untimed) TaskTimeType.UNTIMED else TaskTimeType.FIXED
            var linkedPrayer = PrayerKey.FAJR
            var offsetDir = PrayerOffsetDirection.AFTER
            if (!untimed && relationRaw.contains(":")) {
                val parts = relationRaw.split(":")
                val dir = parts.getOrNull(0)
                val pId = parts.getOrNull(1)?.uppercase()
                val parsedPrayer = pId?.let { runCatching { PrayerKey.valueOf(it) }.getOrNull() }
                if (parsedPrayer != null) {
                    timeType = TaskTimeType.PRAYER_LINKED
                    linkedPrayer = parsedPrayer
                    offsetDir = if (dir == "before") PrayerOffsetDirection.BEFORE else PrayerOffsetDirection.AFTER
                }
            }

            val colorHex = obj.optString("color", fallbackAccent)
                .takeIf { it.startsWith("#") && (it.length == 7 || it.length == 9) }
                ?: fallbackAccent

            val createdAt = parseIsoTimestamp(obj.optString("createdAt", "")) ?: System.currentTimeMillis()

            result.add(
                ScheduledTask(
                    id = id,
                    title = title,
                    notes = obj.optString("note", ""),
                    days = daysSet,
                    timeType = timeType,
                    startMinutes = startMin.coerceIn(0, 1435),
                    durationMinutes = duration,
                    linkedPrayer = linkedPrayer,
                    offsetDirection = offsetDir,
                    offsetMinutes = obj.optInt("relationOffset", 15).coerceIn(0, 180),
                    category = TaskCategory.WORK,
                    colorHex = colorHex,
                    sortOrder = obj.optInt("order", i),
                    createdAt = createdAt
                )
            )
        }
        return result
    }

    private fun normalizeLegacyRecordKey(rawKey: String): String {
        if (!rawKey.startsWith("prayer:")) return rawKey
        val suffix = rawKey.removePrefix("prayer:").uppercase(Locale.US)
        val parsed = runCatching { PrayerKey.valueOf(suffix) }.getOrNull()
        return if (parsed != null) StatisticsCalculator.prayerRecordId(parsed) else rawKey
    }

    private fun parseIsoTimestamp(iso: String): Long? {
        if (iso.isBlank()) return null
        val patterns = listOf("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", "yyyy-MM-dd'T'HH:mm:ss'Z'")
        for (p in patterns) {
            val parsed = runCatching { SimpleDateFormat(p, Locale.US).parse(iso)?.time }.getOrNull()
            if (parsed != null) return parsed
        }
        return null
    }

    suspend fun resetAllData(): AppSettings {
        val fresh = defaultAppSettings()
        dao.clearAllData(AppSettingsEntity(id = 1, settingsJson = settingsAdapter.toJson(fresh)))
        return fresh
    }
}
