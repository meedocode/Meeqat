package com.example.domain

import com.example.model.CalculationMethod
import com.example.model.DayPrayerTimes
import com.example.model.PrayerKey
import com.example.model.PrayerMode
import com.example.model.PrayerSettings
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tan

data class CityPreset(
    val nameEn: String,
    val nameAr: String,
    val latitude: Double,
    val longitude: Double,
    val timezoneOffsetHours: Double,
    val recommendedMethod: CalculationMethod
)

data class NextPrayerInfo(
    val prayer: PrayerKey,
    val timeMinutes: Int,
    val remainingSeconds: Int,
    val isTomorrow: Boolean
)

object PrayerCalculator {

    val cityPresets: List<CityPreset> = listOf(
        CityPreset("Makkah", "مكة المكرمة", 21.4225, 39.8262, 3.0, CalculationMethod.MAKKAH),
        CityPreset("Madinah", "المدينة المنورة", 24.4672, 39.6112, 3.0, CalculationMethod.MAKKAH),
        CityPreset("Riyadh", "الرياض", 24.7136, 46.6753, 3.0, CalculationMethod.MAKKAH),
        CityPreset("Cairo", "القاهرة", 30.0444, 31.2357, 2.0, CalculationMethod.EGYPT),
        CityPreset("Dubai", "دبي", 25.2048, 55.2708, 4.0, CalculationMethod.MAKKAH),
        CityPreset("Istanbul", "إسطنبول", 41.0082, 28.9784, 3.0, CalculationMethod.MWL),
        CityPreset("Tehran", "طهران", 35.6892, 51.3890, 3.5, CalculationMethod.TEHRAN),
        CityPreset("Kuala Lumpur", "كوالالمبور", 3.1390, 101.6869, 8.0, CalculationMethod.MWL),
        CityPreset("Jakarta", "جاكرتا", -6.2088, 106.8456, 7.0, CalculationMethod.MWL),
        CityPreset("London", "لندن", 51.5074, -0.1278, 0.0, CalculationMethod.MWL),
        CityPreset("New York", "نيويورك", 40.7128, -74.0060, -5.0, CalculationMethod.ISNA)
    )

    private fun deg2rad(deg: Double): Double = deg * PI / 180.0
    private fun rad2deg(rad: Double): Double = rad * 180.0 / PI

    private fun normalizeAngle(deg: Double): Double {
        val res = deg % 360.0
        return if (res < 0.0) res + 360.0 else res
    }

    private fun normalizeHours(hours: Double): Double {
        val res = hours % 24.0
        return if (res < 0.0) res + 24.0 else res
    }

    fun normalizeLongitude(lng: Double): Double {
        if (lng.isNaN() || lng.isInfinite()) return 0.0
        var n = ((lng + 180.0) % 360.0 + 360.0) % 360.0 - 180.0
        if (n == -180.0 && lng > 0) n = 180.0
        return n
    }

    fun clampLatitude(lat: Double): Double {
        if (lat.isNaN() || lat.isInfinite()) return 0.0
        return lat.coerceIn(-65.0, 65.0)
    }

    private fun julianDay(year: Int, month: Int, day: Int): Double {
        var y = year
        var m = month
        if (m <= 2) {
            y -= 1
            m += 12
        }
        val a = floor(y / 100.0)
        val b = 2.0 - a + floor(a / 4.0)
        return floor(365.25 * (y + 4716.0)) + floor(30.6001 * (m + 1.0)) + day + b - 1524.5
    }

    private data class SolarPosition(
        val declinationRad: Double,
        val equationOfTimeHours: Double
    )

    private fun solarPosition(jd: Double): SolarPosition {
        val d = jd - 2451545.0
        val g = deg2rad(normalizeAngle(357.529 + 0.98560028 * d))
        val q = normalizeAngle(280.459 + 0.98564736 * d)
        val l = deg2rad(normalizeAngle(q + 1.915 * sin(g) + 0.020 * sin(2.0 * g)))
        val e = deg2rad(23.439 - 0.00000036 * d)

        val raRad = atan2(cos(e) * sin(l), cos(l))
        val raHours = normalizeHours(rad2deg(raRad) / 15.0)
        val decl = asin(sin(e) * sin(l))
        val eqt = q / 15.0 - raHours
        return SolarPosition(declinationRad = decl, equationOfTimeHours = eqt)
    }

    private fun hourAngleForAltitude(latRad: Double, declRad: Double, altitudeDeg: Double): Double? {
        val num = sin(deg2rad(altitudeDeg)) - sin(latRad) * sin(declRad)
        val den = cos(latRad) * cos(declRad)
        if (abs(den) < 1e-9) return null
        val cosHa = num / den
        if (cosHa.isNaN() || cosHa < -1.0 || cosHa > 1.0) return null
        return rad2deg(acos(cosHa)) / 15.0
    }

    /**
     * Resolves prayer times for [dateIso] respecting [PrayerSettings.prayerMode] (AUTO vs MANUAL).
     */
    fun resolvePrayerTimes(dateIso: String, settings: PrayerSettings): DayPrayerTimes {
        val autoTimes = calculatePrayerTimes(dateIso, settings)
        if (settings.prayerMode == PrayerMode.AUTO) {
            return autoTimes
        }
        val m = settings.manualPrayerTimes
        val fajr = DateUtils.parseHhMmToMinutes(m.fajr)?.coerceIn(0, 1439) ?: autoTimes.fajr
        val sunrise = DateUtils.parseHhMmToMinutes(m.sunrise)?.coerceIn(0, 1439)
            ?: (fajr + 75).coerceAtMost(1439)
        val dhuhr = DateUtils.parseHhMmToMinutes(m.dhuhr)?.coerceIn(0, 1439) ?: autoTimes.dhuhr
        val asr = DateUtils.parseHhMmToMinutes(m.asr)?.coerceIn(0, 1439) ?: autoTimes.asr
        val maghrib = DateUtils.parseHhMmToMinutes(m.maghrib)?.coerceIn(0, 1439) ?: autoTimes.maghrib
        val isha = DateUtils.parseHhMmToMinutes(m.isha)?.coerceIn(0, 1439) ?: autoTimes.isha

        return DayPrayerTimes(
            dateIso = dateIso,
            fajr = fajr,
            sunrise = sunrise,
            dhuhr = dhuhr,
            asr = asr,
            maghrib = maghrib,
            isha = isha
        )
    }

    /**
     * Pure astronomical prayer time calculation for [dateIso] and explicit [settings].
     * Includes Umm al-Qura (+90m after Maghrib), Tehran (17.7/14), Hanafi/Shafi Asr,
     * custom Fajr/Isha angles, coordinate clamping, and high-latitude fallback.
     */
    fun calculatePrayerTimes(dateIso: String, settings: PrayerSettings): DayPrayerTimes {
        val (year, month, day) = DateUtils.yearMonthDay(dateIso)
        val lat = clampLatitude(settings.latitude)
        val lng = normalizeLongitude(settings.longitude)
        val tz = settings.timezoneOffsetHours.coerceIn(-12.0, 14.0)
        val latRad = deg2rad(lat)

        val jd = julianDay(year, month, day) + 0.5 - tz / 24.0
        val solar = solarPosition(jd)

        val dhuhrHours = normalizeHours(12.0 + tz - lng / 15.0 - solar.equationOfTimeHours)

        val sunHa = hourAngleForAltitude(latRad, solar.declinationRad, -0.833) ?: 6.0
        val sunriseHours = dhuhrHours - sunHa
        val maghribHours = dhuhrHours + sunHa

        val shadowFactor = settings.asrMethod.shadowFactor
        val asrAltitudeDeg = rad2deg(atan(1.0 / (shadowFactor + tan(abs(latRad - solar.declinationRad)))))
        val asrHa = hourAngleForAltitude(latRad, solar.declinationRad, asrAltitudeDeg) ?: (sunHa * 0.55)
        val asrHours = dhuhrHours + asrHa

        val nightDurationHours = ((sunriseHours + 24.0) - maghribHours).coerceIn(1.0, 23.0)

        val fajrAngle = if (settings.method == CalculationMethod.CUSTOM) {
            settings.customFajrAngle.coerceIn(10.0, 24.0)
        } else {
            settings.method.fajrAngle
        }
        val fajrHa = hourAngleForAltitude(latRad, solar.declinationRad, -fajrAngle)
        val fajrHours = if (fajrHa != null) {
            val raw = dhuhrHours - fajrHa
            if (sunriseHours - raw > nightDurationHours * 0.65) {
                sunriseHours - nightDurationHours * (fajrAngle / 60.0)
            } else {
                raw
            }
        } else {
            sunriseHours - nightDurationHours * (fajrAngle / 60.0)
        }

        val ishaHours = if (settings.method == CalculationMethod.MAKKAH) {
            maghribHours + (settings.method.ishaMinutesAfterMaghrib ?: 90) / 60.0
        } else {
            val ishaAngle = if (settings.method == CalculationMethod.CUSTOM) {
                settings.customIshaAngle.coerceIn(10.0, 24.0)
            } else {
                settings.method.ishaAngle ?: 17.0
            }
            val ishaHa = hourAngleForAltitude(latRad, solar.declinationRad, -ishaAngle)
            if (ishaHa != null) {
                val raw = dhuhrHours + ishaHa
                if (raw - maghribHours > nightDurationHours * 0.65) {
                    maghribHours + nightDurationHours * (ishaAngle / 60.0)
                } else {
                    raw
                }
            } else {
                maghribHours + nightDurationHours * (ishaAngle / 60.0)
            }
        }

        fun toMinute(hours: Double): Int {
            val norm = normalizeHours(hours)
            return (norm * 60.0).roundToInt().coerceIn(0, 1439)
        }

        val fajrMin = toMinute(fajrHours)
        val sunriseMin = toMinute(sunriseHours).coerceAtLeast((fajrMin + 1).coerceAtMost(1439))
        val dhuhrMin = toMinute(dhuhrHours).coerceAtLeast((sunriseMin + 1).coerceAtMost(1439))
        val asrMin = toMinute(asrHours).coerceAtLeast((dhuhrMin + 1).coerceAtMost(1439))
        val maghribMin = toMinute(maghribHours).coerceAtLeast((asrMin + 1).coerceAtMost(1439))
        val ishaMin = if (settings.method == CalculationMethod.MAKKAH) {
            (maghribMin + 90).coerceIn(maghribMin + 1, 1439)
        } else {
            toMinute(ishaHours).coerceAtLeast((maghribMin + 1).coerceAtMost(1439))
        }

        return DayPrayerTimes(
            dateIso = dateIso,
            fajr = fajrMin,
            sunrise = sunriseMin,
            dhuhr = dhuhrMin,
            asr = asrMin,
            maghrib = maghribMin,
            isha = ishaMin
        )
    }

    fun computeNextPrayer(
        nowSecondsOfDay: Int,
        todayPrayers: DayPrayerTimes,
        tomorrowPrayers: DayPrayerTimes
    ): NextPrayerInfo {
        val ordered = listOf(
            PrayerKey.FAJR to todayPrayers.fajr,
            PrayerKey.SUNRISE to todayPrayers.sunrise,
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
}
