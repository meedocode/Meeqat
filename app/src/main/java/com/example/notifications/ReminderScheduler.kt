package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.DateUtils
import com.example.domain.PrayerCalculator
import com.example.domain.TaskScheduler
import com.example.i18n.AppStrings
import com.example.model.AppSettings
import com.example.model.PrayerKey
import com.example.model.ScheduledTask
import java.util.Calendar

class ReminderScheduler(private val context: Context) {

    private val alarmManager: AlarmManager? =
        context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager

    fun rescheduleReminders(
        settings: AppSettings,
        tasks: List<ScheduledTask>,
        completedRecordIdsToday: Set<String>,
        strings: AppStrings
    ) {
        ReminderReceiver.ensureChannels(context)
        val manager = alarmManager ?: return

        cancelPreviousAlarms(manager)

        val nowMs = System.currentTimeMillis()
        val todayIso = DateUtils.todayIso()
        val tomorrowIso = DateUtils.addDays(todayIso, 1)
        val requestIds = mutableListOf<Int>()

        if (settings.prayerReminderEnabled) {
            val lead = settings.prayerReminderLeadMinutes.coerceIn(0, 60)
            listOf(todayIso, tomorrowIso).forEachIndexed { dayOffset, dateIso ->
                val prayers = PrayerCalculator.resolvePrayerTimes(dateIso, settings.prayerSettings)
                PrayerKey.obligatory.forEachIndexed { prayerIndex, key ->
                    val targetMinutes = (prayers.timeFor(key) - lead).coerceAtLeast(0)
                    val triggerMs = triggerMillisFor(dateIso, targetMinutes)
                    if (triggerMs > nowMs + 5_000L) {
                        val reqCode = 1000 + dayOffset * 10 + prayerIndex
                        val pName = strings.prayerName(key)
                        val timeStr = DateUtils.formatDisplayTime(
                            prayers.timeFor(key),
                            settings.use12HourFormat,
                            strings.isArabic,
                            allow2400 = false
                        )
                        val title = if (strings.isArabic) {
                            if (lead == 0) "حان الآن وقت صلاة $pName" else "تذكير صلاة $pName"
                        } else {
                            if (lead == 0) "$pName Prayer Time" else "Upcoming $pName Prayer"
                        }
                        val body = if (strings.isArabic) {
                            if (lead == 0) "موعد الأذان: $timeStr" else "متبقي $lead دقيقة ($timeStr)"
                        } else {
                            if (lead == 0) "Prayer time is now ($timeStr)" else "In $lead minutes ($timeStr)"
                        }
                        scheduleAlarm(manager, reqCode, triggerMs, title, body, ReminderReceiver.CHANNEL_PRAYER)
                        requestIds.add(reqCode)
                    }
                }
            }
        }

        if (settings.taskReminderEnabled) {
            val lead = settings.taskReminderLeadMinutes.coerceIn(0, 60)
            val todayPrayers = PrayerCalculator.resolvePrayerTimes(todayIso, settings.prayerSettings)
            val todayTasks = tasks.filter { TaskScheduler.matchesDate(it, todayIso) && it.id !in completedRecordIdsToday }
            todayTasks.forEachIndexed { idx, task ->
                val resolved = TaskScheduler.resolveTask(task, todayPrayers)
                val startMin = resolved.resolvedStartMinutes ?: return@forEachIndexed
                val remindMin = (startMin - lead).coerceAtLeast(0)
                val triggerMs = triggerMillisFor(todayIso, remindMin)
                if (triggerMs > nowMs + 5_000L && idx < 40) {
                    val reqCode = 2000 + idx
                    val timeStr = DateUtils.formatDisplayTime(
                        startMin,
                        settings.use12HourFormat,
                        strings.isArabic,
                        allow2400 = false
                    )
                    val title = task.title
                    val body = if (strings.isArabic) {
                        if (lead == 0) "تبدأ المهمة الآن ($timeStr)" else "تبدأ خلال $lead دقيقة ($timeStr)"
                    } else {
                        if (lead == 0) "Starts now ($timeStr)" else "Starts in $lead minutes ($timeStr)"
                    }
                    scheduleAlarm(manager, reqCode, triggerMs, title, body, ReminderReceiver.CHANNEL_TASK)
                    requestIds.add(reqCode)
                }
            }
        }

        saveScheduledIds(requestIds)
    }

    private fun triggerMillisFor(dateIso: String, minuteOfDay: Int): Long {
        val cal = DateUtils.parseIsoToCalendar(dateIso)
        cal.set(Calendar.HOUR_OF_DAY, (minuteOfDay / 60).coerceIn(0, 23))
        cal.set(Calendar.MINUTE, (minuteOfDay % 60).coerceIn(0, 59))
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun scheduleAlarm(
        manager: AlarmManager,
        requestCode: Int,
        triggerAtMillis: Long,
        title: String,
        body: String,
        channelId: String
    ) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_TITLE, title)
            putExtra(ReminderReceiver.EXTRA_BODY, body)
            putExtra(ReminderReceiver.EXTRA_CHANNEL_ID, channelId)
            putExtra(ReminderReceiver.EXTRA_NOTIFICATION_ID, requestCode)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
        } else {
            runCatching {
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }.onFailure {
                manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
            }
        }
    }

    private fun cancelPreviousAlarms(manager: AlarmManager) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val csv = prefs.getString(KEY_SCHEDULED_IDS, "").orEmpty()
        if (csv.isBlank()) return
        csv.split(",").mapNotNull { it.toIntOrNull() }.forEach { code ->
            val intent = Intent(context, ReminderReceiver::class.java)
            val pi = PendingIntent.getBroadcast(
                context,
                code,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                manager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun saveScheduledIds(ids: List<Int>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SCHEDULED_IDS, ids.joinToString(",")).apply()
    }

    companion object {
        private const val PREFS_NAME = "meeqat_alarms"
        private const val KEY_SCHEDULED_IDS = "scheduled_ids"
    }
}
