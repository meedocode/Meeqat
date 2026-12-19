package com.example.widget

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import com.example.data.MeeqatDatabase
import com.example.domain.DateUtils
import com.example.domain.NextPrayerInfo
import com.example.domain.PrayerCalculator
import com.example.domain.StatisticsCalculator
import com.example.domain.StatisticsSummary
import com.example.domain.TaskScheduler
import com.example.i18n.AppStrings
import com.example.model.AppSettings
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.model.ResolvedTask
import com.example.model.ThemeMode
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

data class WidgetPalette(
    val isDark: Boolean,
    val primary: Int,
    val primaryContainer: Int,
    val onPrimaryContainer: Int,
    val gold: Int,
    val goldContainer: Int,
    val onSurface: Int,
    val onSurfaceVariant: Int,
    val surfaceHigh: Int
)

data class WidgetSnapshot(
    val settings: AppSettings,
    val strings: AppStrings,
    val palette: WidgetPalette,
    val todayIso: String,
    val gregorianDateLabel: String,
    val hijriDateLabel: String,
    val todayPrayers: DayPrayerTimes,
    val nextObligatoryPrayer: NextPrayerInfo,
    val completedPrayers: Set<PrayerKey>,
    val orderedDayTasks: List<ResolvedTask>,
    val stats: StatisticsSummary
)

enum class WidgetKind {
    COMBINED,
    PRAYERS,
    CHECKLIST,
    PROGRESS
}

object WidgetDataLoader {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val settingsAdapter by lazy {
        moshi.adapter(AppSettings::class.java)
    }

    suspend fun load(context: Context): WidgetSnapshot {
        val appContext = context.applicationContext
        val dao = MeeqatDatabase.getInstance(appContext).meeqatDao()

        val settingsEntity = dao.getSettingsOnce()
        val settings = settingsEntity?.let {
            runCatching { settingsAdapter.fromJson(it.settingsJson) }.getOrNull()
        } ?: AppSettings(
            prayerSettings = com.example.model.PrayerSettings(
                timezoneOffsetHours = DateUtils.defaultTimezoneOffsetHours()
            )
        )

        val allTasks = dao.getAllTasksOnce().map { it.toDomain() }
        val completionRecords = dao.getCompletionRecordsOnce()
            .groupBy({ it.dateIso }, { it.itemId })
            .mapValues { (_, items) -> items.toSet() }

        val strings = AppStrings.resolve(settings.languageMode)
        val locale = strings.locale()
        val todayIso = DateUtils.todayIso()
        val nowSeconds = DateUtils.currentSecondsOfDay()

        val todayPrayers = PrayerCalculator.resolvePrayerTimes(todayIso, settings.prayerSettings)
        val tomorrowPrayers = PrayerCalculator.resolvePrayerTimes(
            DateUtils.addDays(todayIso, 1),
            settings.prayerSettings
        )
        val nextObligatory = computeNextObligatoryPrayer(nowSeconds, todayPrayers, tomorrowPrayers)

        val todayRecordIds = completionRecords[todayIso].orEmpty()
        val completedPrayers = StatisticsCalculator.extractCompletedPrayers(todayRecordIds)
        val breakdown = TaskScheduler.resolveAndSortDay(
            allTasks = allTasks,
            dateIso = todayIso,
            prayerTimes = todayPrayers,
            completedRecordIds = todayRecordIds
        )
        val orderedTasks = breakdown.timedTasks + breakdown.untimedTasks

        val stats = StatisticsCalculator.compute(
            todayIso = todayIso,
            allTasks = allTasks,
            completionRecords = completionRecords,
            locale = locale
        )

        val palette = resolvePalette(appContext, settings)

        return WidgetSnapshot(
            settings = settings,
            strings = strings,
            palette = palette,
            todayIso = todayIso,
            gregorianDateLabel = DateUtils.formatCompactDate(todayIso, locale),
            hijriDateLabel = DateUtils.formatHijriDate(todayIso, strings.isArabic),
            todayPrayers = todayPrayers,
            nextObligatoryPrayer = nextObligatory,
            completedPrayers = completedPrayers,
            orderedDayTasks = orderedTasks,
            stats = stats
        )
    }

    /**
     * Computes the next obligatory prayer (skipping Sunrise) for widget countdowns and alarm scheduling.
     */
    fun computeNextObligatoryPrayer(
        nowSecondsOfDay: Int,
        todayPrayers: DayPrayerTimes,
        tomorrowPrayers: DayPrayerTimes
    ): NextPrayerInfo {
        val ordered = listOf(
            PrayerKey.FAJR to todayPrayers.fajr,
            PrayerKey.DHUHR to todayPrayers.dhuhr,
            PrayerKey.ASR to todayPrayers.asr,
            PrayerKey.MAGHRIB to todayPrayers.maghrib,
            PrayerKey.ISHA to todayPrayers.isha
        )

        for ((key, min) in ordered) {
            val targetSec = min * 60
            if (targetSec > nowSecondsOfDay) {
                return NextPrayerInfo(
                    prayer = key,
                    timeMinutes = min,
                    remainingSeconds = targetSec - nowSecondsOfDay,
                    isTomorrow = false
                )
            }
        }

        val tomorrowFajrSec = tomorrowPrayers.fajr * 60
        val remaining = (86400 - nowSecondsOfDay) + tomorrowFajrSec
        return NextPrayerInfo(
            prayer = PrayerKey.FAJR,
            timeMinutes = tomorrowPrayers.fajr,
            remainingSeconds = remaining.coerceAtLeast(0),
            isTomorrow = true
        )
    }

    private fun resolvePalette(context: Context, settings: AppSettings): WidgetPalette {
        val systemDark = (context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val isDark = when (settings.themeMode) {
            ThemeMode.SYSTEM -> systemDark
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
        val baseAccent = parseColorSafe(settings.accentColorHex, 0xFF0F5E4B.toInt())

        return if (isDark) {
            WidgetPalette(
                isDark = true,
                primary = blendColors(baseAccent, Color.WHITE, 0.35f),
                primaryContainer = blendColors(baseAccent, Color.BLACK, 0.45f),
                onPrimaryContainer = 0xFFEAF7F2.toInt(),
                gold = 0xFFF0BC5E.toInt(),
                goldContainer = 0xFF5D3C00.toInt(),
                onSurface = 0xFFECF2EE.toInt(),
                onSurfaceVariant = 0xFFAEBCB5.toInt(),
                surfaceHigh = 0xFF1A2A26.toInt()
            )
        } else {
            WidgetPalette(
                isDark = false,
                primary = baseAccent,
                primaryContainer = blendColors(baseAccent, Color.WHITE, 0.84f),
                onPrimaryContainer = blendColors(baseAccent, Color.BLACK, 0.55f),
                gold = 0xFFB37618.toInt(),
                goldContainer = 0xFFFBE7C6.toInt(),
                onSurface = 0xFF181D1A.toInt(),
                onSurfaceVariant = 0xFF49534D.toInt(),
                surfaceHigh = 0xFFEDE8DC.toInt()
            )
        }
    }

    fun parseColorSafe(hex: String, fallback: Int): Int {
        return runCatching {
            val cleaned = hex.trim().removePrefix("#")
            val value = cleaned.toLong(16)
            when (cleaned.length) {
                6 -> (0xFF000000L or value).toInt()
                8 -> value.toInt()
                else -> fallback
            }
        }.getOrDefault(fallback)
    }

    private fun blendColors(startColor: Int, endColor: Int, fraction: Float): Int {
        val f = fraction.coerceIn(0f, 1f)
        val a = (Color.alpha(startColor) + (Color.alpha(endColor) - Color.alpha(startColor)) * f).toInt()
        val r = (Color.red(startColor) + (Color.red(endColor) - Color.red(startColor)) * f).toInt()
        val g = (Color.green(startColor) + (Color.green(endColor) - Color.green(startColor)) * f).toInt()
        val b = (Color.blue(startColor) + (Color.blue(endColor) - Color.blue(startColor)) * f).toInt()
        return Color.argb(a, r, g, b)
    }
}
