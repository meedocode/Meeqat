package com.example.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.domain.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

object WidgetUpdater {

    const val ACTION_REFRESH_WIDGETS = "com.example.widget.ACTION_REFRESH_WIDGETS"
    private const val ALARM_REQUEST_CODE = 8841

    private val updaterScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun refreshAll(context: Context) {
        val appContext = context.applicationContext
        updaterScope.launch {
            runCatching {
                refreshAllSuspend(appContext)
            }
        }
    }

    fun refreshAllAsync(
        context: Context,
        pendingResult: BroadcastReceiver.PendingResult?
    ) {
        val appContext = context.applicationContext
        updaterScope.launch {
            try {
                runCatching {
                    refreshAllSuspend(appContext)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    fun refreshProvider(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray,
        kind: WidgetKind,
        pendingResult: BroadcastReceiver.PendingResult?
    ) {
        if (appWidgetIds.isEmpty()) {
            pendingResult?.finish()
            return
        }
        val appContext = context.applicationContext
        updaterScope.launch {
            try {
                runCatching {
                    val snapshot = WidgetDataLoader.load(appContext)
                    appWidgetIds.forEach { widgetId ->
                        val options = appWidgetManager.getAppWidgetOptions(widgetId)
                        val views = WidgetUiBinder.buildResponsive(appContext, snapshot, kind, options)
                        appWidgetManager.updateAppWidget(widgetId, views)
                    }
                    scheduleNextBoundaryRefresh(appContext, snapshot)
                }
            } finally {
                pendingResult?.finish()
            }
        }
    }

    private suspend fun refreshAllSuspend(context: Context) {
        val manager = AppWidgetManager.getInstance(context)
        val combinedIds = manager.getAppWidgetIds(ComponentName(context, CombinedWidgetProvider::class.java))
        val prayerIds = manager.getAppWidgetIds(ComponentName(context, PrayerTimesWidgetProvider::class.java))
        val checklistIds = manager.getAppWidgetIds(ComponentName(context, ChecklistWidgetProvider::class.java))
        val progressIds = manager.getAppWidgetIds(ComponentName(context, ProgressWidgetProvider::class.java))

        if (combinedIds.isEmpty() && prayerIds.isEmpty() && checklistIds.isEmpty() && progressIds.isEmpty()) {
            cancelBoundaryRefresh(context)
            return
        }

        val snapshot = WidgetDataLoader.load(context)

        updateIds(context, manager, combinedIds, WidgetKind.COMBINED, snapshot)
        updateIds(context, manager, prayerIds, WidgetKind.PRAYERS, snapshot)
        updateIds(context, manager, checklistIds, WidgetKind.CHECKLIST, snapshot)
        updateIds(context, manager, progressIds, WidgetKind.PROGRESS, snapshot)

        scheduleNextBoundaryRefresh(context, snapshot)
    }

    private fun updateIds(
        context: Context,
        manager: AppWidgetManager,
        ids: IntArray,
        kind: WidgetKind,
        snapshot: WidgetSnapshot
    ) {
        ids.forEach { widgetId ->
            val options = manager.getAppWidgetOptions(widgetId)
            val views = WidgetUiBinder.buildResponsive(context, snapshot, kind, options)
            manager.updateAppWidget(widgetId, views)
        }
    }

    /**
     * Schedules an inexact wake-friendly alarm at the next obligatory prayer transition or midnight rollover.
     * Requires no SCHEDULE_EXACT_ALARM permission.
     */
    private fun scheduleNextBoundaryRefresh(context: Context, snapshot: WidgetSnapshot) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val nowSeconds = DateUtils.currentSecondsOfDay()
        val secondsUntilMidnight = (86400 - nowSeconds).coerceAtLeast(60)
        val secondsUntilNextPrayer = snapshot.nextObligatoryPrayer.remainingSeconds.coerceAtLeast(60)
        val delaySeconds = minOf(secondsUntilMidnight, secondsUntilNextPrayer) + 5
        val triggerAtMillis = System.currentTimeMillis() + delaySeconds * 1000L

        val pendingIntent = buildRefreshPendingIntent(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, triggerAtMillis, pendingIntent)
        } else {
            alarmManager.set(AlarmManager.RTC, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancelBoundaryRefresh(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarmManager.cancel(buildRefreshPendingIntent(context))
    }

    private fun buildRefreshPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, WidgetRefreshReceiver::class.java).apply {
            action = ACTION_REFRESH_WIDGETS
        }
        return PendingIntent.getBroadcast(
            context,
            ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
