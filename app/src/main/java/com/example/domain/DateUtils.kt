package com.example.domain

import com.example.model.WeekStartDay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

object DateUtils {

    private fun isoFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            isLenient = false
        }

    fun todayIso(): String = isoFormatter().format(Date())

    fun parseIsoToCalendar(dateIso: String): Calendar {
        val cal = Calendar.getInstance()
        val parsed = runCatching { isoFormatter().parse(dateIso) }.getOrNull()
        if (parsed != null) {
            cal.time = parsed
        }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    fun calendarToIso(cal: Calendar): String = isoFormatter().format(cal.time)

    fun addDays(dateIso: String, deltaDays: Int): String {
        val cal = parseIsoToCalendar(dateIso)
        cal.add(Calendar.DAY_OF_MONTH, deltaDays)
        return calendarToIso(cal)
    }

    fun isValidIsoDate(dateIso: String): Boolean {
        return Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(dateIso) &&
            runCatching { isoFormatter().parse(dateIso) != null }.getOrDefault(false)
    }

    private fun toJulianDayNumber(dateIso: String): Int {
        val parts = dateIso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val d = parts.getOrNull(2)?.toIntOrNull() ?: 1
        val a = (14 - m) / 12
        val yy = y + 4800 - a
        val mm = m + 12 * a - 3
        return d + (153 * mm + 2) / 5 + 365 * yy + yy / 4 - yy / 100 + yy / 400 - 32045
    }

    fun daysBetween(startIso: String, endIso: String): Int {
        return toJulianDayNumber(endIso) - toJulianDayNumber(startIso)
    }

    /**
     * Returns 0=Sunday..6=Saturday matching JavaScript Date.getDay() and legacy v3 backups.
     */
    fun jsDayIndex(dateIso: String): Int {
        val cal = parseIsoToCalendar(dateIso)
        return cal.get(Calendar.DAY_OF_WEEK) - 1
    }

    fun orderedJsDays(weekStart: WeekStartDay): List<Int> {
        val start = weekStart.jsDayIndex
        return (0 until 7).map { (start + it) % 7 }
    }

    fun weekStartIso(dateIso: String, weekStart: WeekStartDay = WeekStartDay.SATURDAY): String {
        val cal = parseIsoToCalendar(dateIso)
        val currentJsDay = cal.get(Calendar.DAY_OF_WEEK) - 1
        val diff = (currentJsDay - weekStart.jsDayIndex + 7) % 7
        cal.add(Calendar.DAY_OF_MONTH, -diff)
        return calendarToIso(cal)
    }

    fun daysOfWeek(weekStartIso: String): List<String> {
        return (0 until 7).map { addDays(weekStartIso, it) }
    }

    fun isPastWeek(
        weekStartIso: String,
        weekStart: WeekStartDay = WeekStartDay.SATURDAY,
        referenceTodayIso: String = todayIso()
    ): Boolean {
        val currentWeekStart = weekStartIso(referenceTodayIso, weekStart)
        return weekStartIso < currentWeekStart
    }

    fun yearMonthDay(dateIso: String): Triple<Int, Int, Int> {
        val cal = parseIsoToCalendar(dateIso)
        return Triple(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun formatShortDayName(dateIso: String, locale: Locale): String {
        val cal = parseIsoToCalendar(dateIso)
        return SimpleDateFormat("EEE", locale).format(cal.time)
    }

    fun formatDayNumber(dateIso: String): String {
        val cal = parseIsoToCalendar(dateIso)
        return cal.get(Calendar.DAY_OF_MONTH).toString()
    }

    fun formatFullDate(dateIso: String, locale: Locale): String {
        val cal = parseIsoToCalendar(dateIso)
        return SimpleDateFormat("EEEE, d MMM yyyy", locale).format(cal.time)
    }

    fun formatCompactDate(dateIso: String, locale: Locale): String {
        val cal = parseIsoToCalendar(dateIso)
        return SimpleDateFormat("EEE, d MMM", locale).format(cal.time)
    }

    fun yearMonthOf(dateIso: String): Pair<Int, Int> {
        val (y, m, _) = yearMonthDay(dateIso)
        return y to m
    }

    fun monthStartIso(year: Int, month: Int): String {
        val safeMonth = month.coerceIn(1, 12)
        return String.format(Locale.US, "%04d-%02d-01", year, safeMonth)
    }

    fun daysInMonth(year: Int, month: Int): Int {
        val cal = parseIsoToCalendar(monthStartIso(year, month))
        return cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun monthDays(year: Int, month: Int): List<String> {
        val count = daysInMonth(year, month)
        val safeMonth = month.coerceIn(1, 12)
        return (1..count).map { day ->
            String.format(Locale.US, "%04d-%02d-%02d", year, safeMonth, day)
        }
    }

    fun shiftMonth(year: Int, month: Int, deltaMonths: Int): Pair<Int, Int> {
        val cal = parseIsoToCalendar(monthStartIso(year, month))
        cal.add(Calendar.MONTH, deltaMonths)
        return cal.get(Calendar.YEAR) to (cal.get(Calendar.MONTH) + 1)
    }

    /**
     * Returns a 7-column aligned list of ISO date strings (or null for leading/trailing padding cells)
     * ordered according to [weekStart].
     */
    fun monthGridCells(year: Int, month: Int, weekStart: WeekStartDay): List<String?> {
        val days = monthDays(year, month)
        if (days.isEmpty()) return emptyList()
        val firstJsDay = jsDayIndex(days.first())
        val leadingEmpty = (firstJsDay - weekStart.jsDayIndex + 7) % 7
        val cells = MutableList<String?>(leadingEmpty) { null }
        cells.addAll(days)
        val remainder = cells.size % 7
        if (remainder != 0) {
            repeat(7 - remainder) { cells.add(null) }
        }
        return cells
    }

    fun yearDays(year: Int): List<String> {
        val cal = parseIsoToCalendar(String.format(Locale.US, "%04d-01-01", year))
        val daysInYr = cal.getActualMaximum(Calendar.DAY_OF_YEAR)
        return (0 until daysInYr).map { offset ->
            val c = cal.clone() as Calendar
            c.add(Calendar.DAY_OF_YEAR, offset)
            calendarToIso(c)
        }
    }

    fun formatMonthYear(year: Int, month: Int, locale: Locale): String {
        val cal = parseIsoToCalendar(monthStartIso(year, month))
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }

    fun formatShortMonth(month: Int, locale: Locale): String {
        val cal = parseIsoToCalendar(monthStartIso(2026, month))
        return SimpleDateFormat("MMM", locale).format(cal.time)
    }

    private val hijriMonthsEn = listOf(
        "Muharram", "Safar", "Rabi' I", "Rabi' II",
        "Jumada I", "Jumada II", "Rajab", "Sha'ban",
        "Ramadan", "Shawwal", "Dhul Qi'dah", "Dhul Hijjah"
    )

    private val hijriMonthsAr = listOf(
        "محرم", "صفر", "ربيع الأول", "ربيع الآخر",
        "جمادى الأولى", "جمادى الآخرة", "رجب", "شعبان",
        "رمضان", "شوال", "ذو القعدة", "ذو الحجة"
    )

    /**
     * Converts a Gregorian date (year, month 1..12, day 1..31) to Hijri (year, month 1..12, day 1..30)
     * using the standard Kuwaiti / tabular Islamic calendar arithmetic (deterministic & offline).
     */
    fun gregorianToHijri(year: Int, month: Int, day: Int): Triple<Int, Int, Int> {
        val a = (14 - month) / 12
        val y = year + 4800 - a
        val m = month + 12 * a - 3
        val jd = day + (153 * m + 2) / 5 + 365 * y + y / 4 - y / 100 + y / 400 - 32045
        var l = jd - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val hMonth = ((24 * l) / 709).coerceIn(1, 12)
        val hDay = (l - (709 * hMonth) / 24).coerceIn(1, 30)
        val hYear = 30 * n + j - 30
        return Triple(hYear, hMonth, hDay)
    }

    fun formatHijriDate(dateIso: String, isArabic: Boolean): String {
        val (gy, gm, gd) = yearMonthDay(dateIso)
        val (hy, hm, hd) = gregorianToHijri(gy, gm, gd)
        val monthName = if (isArabic) hijriMonthsAr[hm - 1] else hijriMonthsEn[hm - 1]
        return if (isArabic) "$hd $monthName $hy هـ" else "$hd $monthName $hy AH"
    }

    fun formatWeekRange(weekStartIso: String, locale: Locale): String {
        val startCal = parseIsoToCalendar(weekStartIso)
        val endCal = parseIsoToCalendar(addDays(weekStartIso, 6))
        val fmt = SimpleDateFormat("d MMM", locale)
        return "${fmt.format(startCal.time)} – ${fmt.format(endCal.time)}"
    }

    /**
     * Clamps [minutes] into [0, 1440]. Preserves 1440 as "24:00" instead of wrapping via % 1440 to "00:00".
     */
    fun minutesToTime(minutes: Int, allow2400: Boolean = true): String {
        val maxVal = if (allow2400) 1440 else 1439
        val clamped = minutes.coerceIn(0, maxVal)
        val h = clamped / 60
        val m = clamped % 60
        return String.format(Locale.US, "%02d:%02d", h, m)
    }

    fun formatDisplayTime(
        minutes: Int,
        use12Hour: Boolean,
        isArabic: Boolean,
        allow2400: Boolean = true
    ): String {
        val maxVal = if (allow2400) 1440 else 1439
        val clamped = minutes.coerceIn(0, maxVal)
        if (!use12Hour) {
            return minutesToTime(clamped, allow2400)
        }
        if (clamped == 1440) {
            return if (isArabic) "12:00 ص" else "12:00 AM"
        }
        val h24 = clamped / 60
        val m = clamped % 60
        val h12 = if (h24 % 12 == 0) 12 else h24 % 12
        val suffix = if (h24 >= 12) {
            if (isArabic) "م" else "PM"
        } else {
            if (isArabic) "ص" else "AM"
        }
        return String.format(Locale.US, "%d:%02d %s", h12, m, suffix)
    }

    fun parseHhMmToMinutes(hhmm: String?): Int? {
        if (hhmm == null) return null
        val trimmed = hhmm.trim()
        val match = Regex("^(\\d{1,2}):(\\d{2})$").matchEntire(trimmed) ?: return null
        val h = match.groupValues[1].toIntOrNull() ?: return null
        val m = match.groupValues[2].toIntOrNull() ?: return null
        if (h == 24 && m == 0) return 1440
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    fun formatCountdown(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val h = safe / 3600
        val m = (safe % 3600) / 60
        val s = safe % 60
        return String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    fun currentMinutesOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }

    fun currentSecondsOfDay(): Int {
        val cal = Calendar.getInstance()
        return cal.get(Calendar.HOUR_OF_DAY) * 3600 +
            cal.get(Calendar.MINUTE) * 60 +
            cal.get(Calendar.SECOND)
    }

    fun defaultTimezoneOffsetHours(): Double {
        val tz = TimeZone.getDefault()
        return tz.getOffset(System.currentTimeMillis()) / 3_600_000.0
    }

    fun formatDuration(minutes: Int, isArabic: Boolean): String {
        val safe = abs(minutes)
        val h = safe / 60
        val m = safe % 60
        return if (isArabic) {
            when {
                h > 0 && m > 0 -> "${h}س ${m}د"
                h > 0 -> "${h}س"
                else -> "${m}د"
            }
        } else {
            when {
                h > 0 && m > 0 -> "${h}h ${m}m"
                h > 0 -> "${h}h"
                else -> "${m}m"
            }
        }
    }
}
