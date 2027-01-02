package com.example.model

import com.squareup.moshi.JsonClass
import java.util.Calendar

enum class PrayerKey(val isObligatory: Boolean) {
    FAJR(true),
    SUNRISE(false),
    DHUHR(true),
    ASR(true),
    MAGHRIB(true),
    ISHA(true);

    companion object {
        val obligatory: List<PrayerKey> = entries.filter { it.isObligatory }
    }
}

enum class PrayerMode {
    AUTO,
    MANUAL
}

enum class CalculationMethod(
    val fajrAngle: Double,
    val ishaAngle: Double?,
    val ishaMinutesAfterMaghrib: Int?
) {
    MAKKAH(fajrAngle = 18.5, ishaAngle = null, ishaMinutesAfterMaghrib = 90),
    MWL(fajrAngle = 18.0, ishaAngle = 17.0, ishaMinutesAfterMaghrib = null),
    EGYPT(fajrAngle = 19.5, ishaAngle = 17.5, ishaMinutesAfterMaghrib = null),
    KARACHI(fajrAngle = 18.0, ishaAngle = 18.0, ishaMinutesAfterMaghrib = null),
    TEHRAN(fajrAngle = 17.7, ishaAngle = 14.0, ishaMinutesAfterMaghrib = null),
    ISNA(fajrAngle = 15.0, ishaAngle = 15.0, ishaMinutesAfterMaghrib = null),
    CUSTOM(fajrAngle = 18.0, ishaAngle = 17.0, ishaMinutesAfterMaghrib = null)
}

enum class AsrMethod(val shadowFactor: Double) {
    SHAFI(1.0),
    HANAFI(2.0)
}

enum class WeekStartDay(val calendarDay: Int, val jsDayIndex: Int) {
    SATURDAY(Calendar.SATURDAY, 6),
    SUNDAY(Calendar.SUNDAY, 0),
    MONDAY(Calendar.MONDAY, 1)
}

enum class LanguageMode {
    SYSTEM,
    ARABIC,
    ENGLISH
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

enum class ScheduleViewMode {
    TIMELINE,
    VERTICAL
}

enum class TimelineOrientation {
    HORIZONTAL,
    VERTICAL
}

enum class RecurringEditScope {
    THIS_ONLY,
    THIS_AND_FUTURE,
    ALL
}

enum class StatsTimeframe {
    WEEK,
    MONTH,
    YEAR,
    ALL_TIME
}

enum class TaskCategory(val defaultColorHex: String) {
    WORSHIP("#0F5E4B"),
    WORK("#2B6CB0"),
    STUDY("#7B4BAF"),
    HEALTH("#2F855A"),
    FAMILY("#C05621"),
    PERSONAL("#4A5568")
}

enum class TaskTimeType {
    FIXED,
    PRAYER_LINKED,
    UNTIMED
}

enum class PrayerOffsetDirection {
    BEFORE,
    AFTER
}

enum class PrayerPeriodPreset {
    FAJR_DHUHR,
    DHUHR_ASR,
    ASR_MAGHRIB,
    MAGHRIB_ISHA,
    ISHA_MIDNIGHT
}

enum class RecurrenceType {
    WEEKDAYS,
    EVERY_N_DAYS,
    DATE_RANGE,
    ONE_TIME
}

enum class GoalMetricType {
    DAILY_MOSQUE_PRAYERS,
    WEEKLY_MOSQUE_PRAYERS,
    DAILY_COMPLETION_PERCENT,
    STREAK_DAYS,
    SPECIFIC_TASK_WEEKLY
}

@JsonClass(generateAdapter = true)
data class OneTimeTaskPreset(
    val id: String,
    val title: String,
    val category: TaskCategory = TaskCategory.WORSHIP,
    val colorHex: String = TaskCategory.WORSHIP.defaultColorHex,
    val hasFixedTime: Boolean = false,
    val startMinutes: Int = 480,
    val durationMinutes: Int = 60,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class UserGoal(
    val id: String,
    val title: String,
    val metricType: GoalMetricType,
    val targetValue: Int,
    val targetTaskId: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class DayPrayerTimes(
    val dateIso: String,
    val fajr: Int,
    val sunrise: Int,
    val dhuhr: Int,
    val asr: Int,
    val maghrib: Int,
    val isha: Int
) {
    fun timeFor(key: PrayerKey): Int = when (key) {
        PrayerKey.FAJR -> fajr
        PrayerKey.SUNRISE -> sunrise
        PrayerKey.DHUHR -> dhuhr
        PrayerKey.ASR -> asr
        PrayerKey.MAGHRIB -> maghrib
        PrayerKey.ISHA -> isha
    }
}

@JsonClass(generateAdapter = true)
data class ManualPrayerTimes(
    val fajr: String = "05:00",
    val sunrise: String = "06:15",
    val dhuhr: String = "12:00",
    val asr: String = "15:30",
    val maghrib: String = "18:00",
    val isha: String = "19:30"
) {
    fun timeStringFor(key: PrayerKey): String = when (key) {
        PrayerKey.FAJR -> fajr
        PrayerKey.SUNRISE -> sunrise
        PrayerKey.DHUHR -> dhuhr
        PrayerKey.ASR -> asr
        PrayerKey.MAGHRIB -> maghrib
        PrayerKey.ISHA -> isha
    }

    fun withTime(key: PrayerKey, hhmm: String): ManualPrayerTimes = when (key) {
        PrayerKey.FAJR -> copy(fajr = hhmm)
        PrayerKey.SUNRISE -> copy(sunrise = hhmm)
        PrayerKey.DHUHR -> copy(dhuhr = hhmm)
        PrayerKey.ASR -> copy(asr = hhmm)
        PrayerKey.MAGHRIB -> copy(maghrib = hhmm)
        PrayerKey.ISHA -> copy(isha = hhmm)
    }
}

@JsonClass(generateAdapter = true)
data class PrayerSettings(
    val prayerMode: PrayerMode = PrayerMode.AUTO,
    val latitude: Double = 21.4225,
    val longitude: Double = 39.8262,
    val locationName: String = "Makkah",
    val timezoneOffsetHours: Double = 3.0,
    val method: CalculationMethod = CalculationMethod.MAKKAH,
    val asrMethod: AsrMethod = AsrMethod.SHAFI,
    val customFajrAngle: Double = 18.5,
    val customIshaAngle: Double = 17.0,
    val manualPrayerTimes: ManualPrayerTimes = ManualPrayerTimes()
)

@JsonClass(generateAdapter = true)
data class AppSettings(
    val languageMode: LanguageMode = LanguageMode.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val accentColorHex: String = "#0F5E4B",
    val weekStart: WeekStartDay = WeekStartDay.SATURDAY,
    val use12HourFormat: Boolean = false,
    val defaultViewMode: ScheduleViewMode = ScheduleViewMode.TIMELINE,
    val timelineOrientation: TimelineOrientation = TimelineOrientation.HORIZONTAL,
    val timelineFitMode: Boolean = true,
    val timelineSnapMinutes: Int = 5,
    val timelineStartHour: Int = 4,
    val timelineEndHour: Int = 24,
    val timelineHeightDp: Int = 240,
    val timelineZoomPercent: Int = 100,
    val prayerReminderEnabled: Boolean = true,
    val prayerReminderLeadMinutes: Int = 10,
    val taskReminderEnabled: Boolean = true,
    val taskReminderLeadMinutes: Int = 10,
    val prayerSettings: PrayerSettings = PrayerSettings(),
    val customGoals: List<UserGoal> = emptyList(),
    val goalsInitialized: Boolean = false,
    val celebratedAchievementIds: Set<String> = emptySet(),
    val oneTimePresets: List<OneTimeTaskPreset> = emptyList(),
    val oneTimePresetsInitialized: Boolean = false
)

@JsonClass(generateAdapter = true)
data class ScheduledTask(
    val id: String,
    val title: String,
    val notes: String = "",
    val days: Set<Int> = setOf(0), // 0=Sun..6=Sat (matches JS Date.getDay() & v3 backups)
    val recurrenceType: RecurrenceType = RecurrenceType.WEEKDAYS,
    val intervalDays: Int = 2,
    val startDateIso: String? = null,
    val endDateIso: String? = null,
    val specificDateIso: String? = null,
    val sourcePresetId: String? = null,
    val excludedDatesIso: Set<String> = emptySet(),
    val timeType: TaskTimeType = TaskTimeType.FIXED,
    val startMinutes: Int = 480,
    val durationMinutes: Int = 60,
    val linkedPrayer: PrayerKey = PrayerKey.FAJR,
    val offsetDirection: PrayerOffsetDirection = PrayerOffsetDirection.AFTER,
    val offsetMinutes: Int = 15,
    val category: TaskCategory = TaskCategory.WORK,
    val colorHex: String = TaskCategory.WORK.defaultColorHex,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

data class ResolvedTask(
    val task: ScheduledTask,
    val resolvedStartMinutes: Int?,
    val resolvedEndMinutes: Int?,
    val isMidnightClamped: Boolean = false,
    val isCompleted: Boolean = false
)

@JsonClass(generateAdapter = true)
data class WeekSnapshot(
    val weekStartIso: String,
    val prayerTimesByDate: Map<String, DayPrayerTimes>,
    val settings: PrayerSettings,
    val tasks: List<ScheduledTask>,
    val completionRecords: Map<String, List<String>>,
    val capturedAt: Long
)

@JsonClass(generateAdapter = true)
data class MeeqatBackup(
    val version: Int = 4,
    val exportedAt: Long,
    val settings: AppSettings,
    val tasks: List<ScheduledTask>,
    val records: Map<String, List<String>>,
    val weekSnapshots: List<WeekSnapshot>
)
