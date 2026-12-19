package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Paint
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.domain.DateUtils
import com.example.model.PrayerKey
import com.example.model.ResolvedTask
import kotlin.math.roundToInt

object WidgetUiBinder {

    private val obligatoryOrder = listOf(
        PrayerKey.FAJR,
        PrayerKey.DHUHR,
        PrayerKey.ASR,
        PrayerKey.MAGHRIB,
        PrayerKey.ISHA
    )

    private val prayerNameIds = intArrayOf(
        R.id.prayer_name_0,
        R.id.prayer_name_1,
        R.id.prayer_name_2,
        R.id.prayer_name_3,
        R.id.prayer_name_4
    )

    private val prayerTimeIds = intArrayOf(
        R.id.prayer_time_0,
        R.id.prayer_time_1,
        R.id.prayer_time_2,
        R.id.prayer_time_3,
        R.id.prayer_time_4
    )

    private val prayerDotIds = intArrayOf(
        R.id.prayer_dot_0,
        R.id.prayer_dot_1,
        R.id.prayer_dot_2,
        R.id.prayer_dot_3,
        R.id.prayer_dot_4
    )

    private val prayerCardIds = intArrayOf(
        R.id.prayer_card_0,
        R.id.prayer_card_1,
        R.id.prayer_card_2,
        R.id.prayer_card_3,
        R.id.prayer_card_4
    )

    private val taskRowIds = intArrayOf(
        R.id.task_row_0,
        R.id.task_row_1,
        R.id.task_row_2,
        R.id.task_row_3,
        R.id.task_row_4,
        R.id.task_row_5
    )

    private val taskDotIds = intArrayOf(
        R.id.task_dot_0,
        R.id.task_dot_1,
        R.id.task_dot_2,
        R.id.task_dot_3,
        R.id.task_dot_4,
        R.id.task_dot_5
    )

    private val taskTitleIds = intArrayOf(
        R.id.task_title_0,
        R.id.task_title_1,
        R.id.task_title_2,
        R.id.task_title_3,
        R.id.task_title_4,
        R.id.task_title_5
    )

    private val taskTimeIds = intArrayOf(
        R.id.task_time_0,
        R.id.task_time_1,
        R.id.task_time_2,
        R.id.task_time_3,
        R.id.task_time_4,
        R.id.task_time_5
    )

    private val taskCheckIds = intArrayOf(
        R.id.task_check_0,
        R.id.task_check_1,
        R.id.task_check_2,
        R.id.task_check_3,
        R.id.task_check_4,
        R.id.task_check_5
    )

    fun buildResponsive(
        context: Context,
        snapshot: WidgetSnapshot,
        kind: WidgetKind,
        options: Bundle?
    ): RemoteViews {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val viewMapping = when (kind) {
                WidgetKind.COMBINED -> mapOf(
                    SizeF(160f, 96f) to buildCombined(context, snapshot, compact = true, maxTasks = 2),
                    SizeF(250f, 160f) to buildCombined(context, snapshot, compact = false, maxTasks = 4),
                    SizeF(280f, 220f) to buildCombined(context, snapshot, compact = false, maxTasks = 5)
                )
                WidgetKind.PRAYERS -> mapOf(
                    SizeF(140f, 64f) to buildPrayers(context, snapshot, compact = true),
                    SizeF(250f, 110f) to buildPrayers(context, snapshot, compact = false)
                )
                WidgetKind.CHECKLIST -> mapOf(
                    SizeF(150f, 96f) to buildChecklist(context, snapshot, compact = true, maxTasks = 2),
                    SizeF(190f, 160f) to buildChecklist(context, snapshot, compact = false, maxTasks = 4),
                    SizeF(220f, 220f) to buildChecklist(context, snapshot, compact = false, maxTasks = 6)
                )
                WidgetKind.PROGRESS -> mapOf(
                    SizeF(110f, 64f) to buildProgress(context, snapshot, compact = true),
                    SizeF(140f, 120f) to buildProgress(context, snapshot, compact = false)
                )
            }
            return RemoteViews(viewMapping)
        }

        val minWidth = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) ?: 250
        val minHeight = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160) ?: 160

        return when (kind) {
            WidgetKind.COMBINED -> {
                val compact = minWidth < 230 || minHeight < 145
                val maxTasks = when {
                    compact -> 2
                    minHeight >= 210 -> 5
                    else -> 4
                }
                buildCombined(context, snapshot, compact, maxTasks)
            }
            WidgetKind.PRAYERS -> {
                val compact = minWidth < 230 || minHeight < 95
                buildPrayers(context, snapshot, compact)
            }
            WidgetKind.CHECKLIST -> {
                val compact = minWidth < 175 || minHeight < 135
                val maxTasks = when {
                    compact -> 2
                    minHeight >= 220 -> 6
                    else -> 4
                }
                buildChecklist(context, snapshot, compact, maxTasks)
            }
            WidgetKind.PROGRESS -> {
                val compact = minHeight < 105 || minWidth < 125
                buildProgress(context, snapshot, compact)
            }
        }
    }

    private fun buildCombined(
        context: Context,
        snapshot: WidgetSnapshot,
        compact: Boolean,
        maxTasks: Int
    ): RemoteViews {
        val layoutId = if (compact) R.layout.widget_combined_compact else R.layout.widget_combined
        val views = RemoteViews(context.packageName, layoutId)
        val p = snapshot.palette
        val s = snapshot.strings
        val isArabic = s.isArabic

        applyRootThemeAndClick(context, views, p, "SCHEDULE", requestCode = 1001)

        val nextName = s.prayerName(snapshot.nextObligatoryPrayer.prayer)
        val nextLabel = if (isArabic) "القادمة: $nextName" else "Next: $nextName"
        val nextTimeStr = DateUtils.formatDisplayTime(
            minutes = snapshot.nextObligatoryPrayer.timeMinutes,
            use12Hour = snapshot.settings.use12HourFormat,
            isArabic = isArabic,
            allow2400 = false
        )

        views.setTextViewText(R.id.next_prayer_title, nextLabel)
        views.setTextColor(R.id.next_prayer_title, p.onSurface)
        views.setInt(R.id.header_icon, "setColorFilter", p.primary)

        views.setTextViewText(R.id.next_prayer_time, nextTimeStr)
        bindChronometer(views, R.id.next_prayer_countdown, snapshot.nextObligatoryPrayer.remainingSeconds)

        val pct = (snapshot.stats.todayStat.combinedRatio * 100f).roundToInt().coerceIn(0, 100)

        if (compact) {
            views.setTextColor(R.id.next_prayer_time, p.primary)
            views.setTextColor(R.id.next_prayer_countdown, p.onSurfaceVariant)
            views.setTextViewText(R.id.progress_badge, "$pct%")
            views.setTextColor(R.id.progress_badge, p.onPrimaryContainer)
            tintBackground(views, R.id.progress_badge, p.primaryContainer)
        } else {
            views.setTextViewText(
                R.id.widget_date_label,
                "${snapshot.gregorianDateLabel}  •  ${snapshot.hijriDateLabel}"
            )
            views.setTextColor(R.id.widget_date_label, p.onSurfaceVariant)
            tintBackground(views, R.id.countdown_pill, p.primaryContainer)
            views.setTextColor(R.id.next_prayer_time, p.onPrimaryContainer)
            views.setTextColor(R.id.countdown_sep, p.onPrimaryContainer)
            views.setTextColor(R.id.next_prayer_countdown, p.onPrimaryContainer)

            views.setInt(
                R.id.prayers_strip,
                "setBackgroundResource",
                if (p.isDark) R.drawable.widget_bg_surface_inner_dark else R.drawable.widget_bg_surface_inner_light
            )

            obligatoryOrder.forEachIndexed { idx, prayerKey ->
                val isNext = prayerKey == snapshot.nextObligatoryPrayer.prayer &&
                    !snapshot.nextObligatoryPrayer.isTomorrow
                val isDone = prayerKey in snapshot.completedPrayers
                val pTime = DateUtils.formatDisplayTime(
                    minutes = snapshot.todayPrayers.timeFor(prayerKey),
                    use12Hour = snapshot.settings.use12HourFormat,
                    isArabic = isArabic,
                    allow2400 = false
                )
                views.setTextViewText(prayerNameIds[idx], s.prayerName(prayerKey))
                views.setTextColor(prayerNameIds[idx], if (isNext) p.primary else p.onSurfaceVariant)
                views.setTextViewText(prayerTimeIds[idx], pTime)
                views.setTextColor(prayerTimeIds[idx], if (isNext) p.primary else p.onSurface)
                bindStatusDot(views, prayerDotIds[idx], isDone, p)
            }

            val tasksLabel = if (isArabic) "مهام اليوم" else "Today's Tasks"
            views.setTextViewText(R.id.tasks_section_label, tasksLabel)
            views.setTextColor(R.id.tasks_section_label, p.onSurface)

            val doneTasks = snapshot.stats.todayStat.tasksCompleted
            val totalTasks = snapshot.stats.todayStat.tasksTotal
            views.setTextViewText(R.id.progress_badge, "$doneTasks/$totalTasks")
            views.setTextColor(R.id.progress_badge, p.gold)
            tintBackground(views, R.id.progress_badge, p.goldContainer)
        }

        bindTaskSlots(
            views = views,
            snapshot = snapshot,
            slotCount = if (compact) 2 else 5,
            maxVisible = maxTasks
        )
        return views
    }

    private fun buildPrayers(
        context: Context,
        snapshot: WidgetSnapshot,
        compact: Boolean
    ): RemoteViews {
        val layoutId = if (compact) R.layout.widget_prayers_compact else R.layout.widget_prayers
        val views = RemoteViews(context.packageName, layoutId)
        val p = snapshot.palette
        val s = snapshot.strings
        val isArabic = s.isArabic

        applyRootThemeAndClick(context, views, p, "SCHEDULE", requestCode = 1002)

        val nextName = s.prayerName(snapshot.nextObligatoryPrayer.prayer)
        val nextLabel = if (isArabic) "الصلاة القادمة: $nextName" else "Next: $nextName"
        val nextTimeStr = DateUtils.formatDisplayTime(
            minutes = snapshot.nextObligatoryPrayer.timeMinutes,
            use12Hour = snapshot.settings.use12HourFormat,
            isArabic = isArabic,
            allow2400 = false
        )

        views.setTextViewText(R.id.next_prayer_title, nextLabel)
        views.setTextColor(R.id.next_prayer_title, p.onSurface)
        views.setInt(R.id.header_icon, "setColorFilter", p.primary)
        views.setTextViewText(R.id.next_prayer_time, nextTimeStr)
        bindChronometer(views, R.id.next_prayer_countdown, snapshot.nextObligatoryPrayer.remainingSeconds)

        if (compact) {
            views.setTextViewText(
                R.id.mosque_count_pill,
                "${snapshot.completedPrayers.size}/5"
            )
            views.setTextColor(R.id.mosque_count_pill, p.onPrimaryContainer)
            tintBackground(views, R.id.mosque_count_pill, p.primaryContainer)
            views.setTextColor(R.id.next_prayer_time, p.primary)
            views.setTextColor(R.id.next_prayer_countdown, p.onSurfaceVariant)
        } else {
            val location = snapshot.settings.prayerSettings.locationName.ifBlank {
                if (isArabic) "مكة المكرمة" else "Makkah"
            }
            views.setTextViewText(R.id.location_label, "$location  •  ${snapshot.hijriDateLabel}")
            views.setTextColor(R.id.location_label, p.onSurfaceVariant)

            tintBackground(views, R.id.countdown_pill, p.primaryContainer)
            views.setTextColor(R.id.next_prayer_time, p.onPrimaryContainer)
            views.setTextColor(R.id.countdown_sep, p.onPrimaryContainer)
            views.setTextColor(R.id.next_prayer_countdown, p.onPrimaryContainer)

            val normalCardRes = if (p.isDark) {
                R.drawable.widget_bg_surface_inner_dark
            } else {
                R.drawable.widget_bg_surface_inner_light
            }

            obligatoryOrder.forEachIndexed { idx, prayerKey ->
                val isNext = prayerKey == snapshot.nextObligatoryPrayer.prayer &&
                    !snapshot.nextObligatoryPrayer.isTomorrow
                val isDone = prayerKey in snapshot.completedPrayers
                val pTime = DateUtils.formatDisplayTime(
                    minutes = snapshot.todayPrayers.timeFor(prayerKey),
                    use12Hour = snapshot.settings.use12HourFormat,
                    isArabic = isArabic,
                    allow2400 = false
                )

                if (isNext) {
                    views.setInt(prayerCardIds[idx], "setBackgroundResource", R.drawable.widget_bg_accent_pill)
                    tintBackground(views, prayerCardIds[idx], p.primaryContainer)
                } else {
                    views.setInt(prayerCardIds[idx], "setBackgroundResource", normalCardRes)
                }

                views.setTextViewText(prayerNameIds[idx], s.prayerName(prayerKey))
                views.setTextColor(
                    prayerNameIds[idx],
                    if (isNext) p.onPrimaryContainer else p.onSurfaceVariant
                )
                views.setTextViewText(prayerTimeIds[idx], pTime)
                views.setTextColor(
                    prayerTimeIds[idx],
                    if (isNext) p.onPrimaryContainer else p.onSurface
                )
                bindStatusDot(views, prayerDotIds[idx], isDone, p)
            }
        }

        return views
    }

    private fun buildChecklist(
        context: Context,
        snapshot: WidgetSnapshot,
        compact: Boolean,
        maxTasks: Int
    ): RemoteViews {
        val layoutId = if (compact) R.layout.widget_checklist_compact else R.layout.widget_checklist
        val views = RemoteViews(context.packageName, layoutId)
        val p = snapshot.palette
        val s = snapshot.strings
        val isArabic = s.isArabic

        applyRootThemeAndClick(context, views, p, "SCHEDULE", requestCode = 1003)

        val title = if (isArabic) "قائمة اليوم" else "Today's Checklist"
        views.setTextViewText(R.id.checklist_title, title)
        views.setTextColor(R.id.checklist_title, p.onSurface)
        views.setInt(R.id.mosque_icon, "setColorFilter", p.primary)

        val unifiedDone = snapshot.stats.todayStat.unifiedCompleted
        val unifiedTotal = snapshot.stats.todayStat.unifiedTotal
        views.setTextViewText(R.id.checklist_count_pill, "$unifiedDone/$unifiedTotal")
        views.setTextColor(R.id.checklist_count_pill, p.onPrimaryContainer)
        tintBackground(views, R.id.checklist_count_pill, p.primaryContainer)

        if (!compact) {
            views.setInt(
                R.id.prayers_pills_row,
                "setBackgroundResource",
                if (p.isDark) R.drawable.widget_bg_surface_inner_dark else R.drawable.widget_bg_surface_inner_light
            )
        }

        obligatoryOrder.forEachIndexed { idx, prayerKey ->
            val isDone = prayerKey in snapshot.completedPrayers
            bindStatusDot(views, prayerDotIds[idx], isDone, p)
            if (!compact) {
                val shortName = if (isArabic) {
                    s.prayerName(prayerKey).removePrefix("ال").take(2)
                } else {
                    s.prayerName(prayerKey).take(1)
                }
                views.setTextViewText(prayerNameIds[idx], shortName)
                views.setTextColor(prayerNameIds[idx], if (isDone) p.primary else p.onSurfaceVariant)
            }
        }

        bindTaskSlots(
            views = views,
            snapshot = snapshot,
            slotCount = if (compact) 2 else 6,
            maxVisible = maxTasks
        )
        return views
    }

    private fun buildProgress(
        context: Context,
        snapshot: WidgetSnapshot,
        compact: Boolean
    ): RemoteViews {
        val layoutId = if (compact) R.layout.widget_progress_compact else R.layout.widget_progress
        val views = RemoteViews(context.packageName, layoutId)
        val p = snapshot.palette
        val s = snapshot.strings
        val isArabic = s.isArabic

        applyRootThemeAndClick(context, views, p, "STATS", requestCode = 1004)

        val todayStat = snapshot.stats.todayStat
        val pct = (todayStat.combinedRatio * 100f).roundToInt().coerceIn(0, 100)
        val streak = snapshot.stats.activeStreakDays

        views.setTextViewText(R.id.progress_percent_text, "$pct%")
        views.setTextColor(R.id.progress_percent_text, p.primary)

        views.setProgressBar(R.id.daily_progress_bar, 100, pct, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                R.id.daily_progress_bar,
                "setProgressTintList",
                ColorStateList.valueOf(p.primary)
            )
            views.setColorStateList(
                R.id.daily_progress_bar,
                "setProgressBackgroundTintList",
                ColorStateList.valueOf(p.surfaceHigh)
            )
        }

        tintBackground(views, R.id.streak_pill, p.goldContainer)
        views.setInt(R.id.streak_icon, "setColorFilter", p.gold)
        views.setTextViewText(
            R.id.streak_value_text,
            if (compact) "$streak" else "$streak ${s.daysUnit}"
        )
        views.setTextColor(R.id.streak_value_text, p.gold)

        if (!compact) {
            val title = if (isArabic) "إنجاز اليوم" else "Daily Progress"
            views.setTextViewText(R.id.progress_title, title)
            views.setTextColor(R.id.progress_title, p.onSurface)

            val innerBg = if (p.isDark) {
                R.drawable.widget_bg_surface_inner_dark
            } else {
                R.drawable.widget_bg_surface_inner_light
            }
            views.setInt(R.id.stat_prayers_card, "setBackgroundResource", innerBg)
            views.setInt(R.id.stat_tasks_card, "setBackgroundResource", innerBg)

            views.setTextViewText(
                R.id.stat_prayers_value,
                "${todayStat.prayersCompleted}/${todayStat.prayersTotal}"
            )
            views.setTextColor(R.id.stat_prayers_value, p.onSurface)
            views.setTextViewText(
                R.id.stat_prayers_label,
                if (isArabic) "المسجد" else "Mosque"
            )
            views.setTextColor(R.id.stat_prayers_label, p.onSurfaceVariant)

            views.setTextViewText(
                R.id.stat_tasks_value,
                "${todayStat.tasksCompleted}/${todayStat.tasksTotal}"
            )
            views.setTextColor(R.id.stat_tasks_value, p.onSurface)
            views.setTextViewText(
                R.id.stat_tasks_label,
                if (isArabic) "المهام" else "Tasks"
            )
            views.setTextColor(R.id.stat_tasks_label, p.onSurfaceVariant)
        }

        return views
    }

    private fun bindTaskSlots(
        views: RemoteViews,
        snapshot: WidgetSnapshot,
        slotCount: Int,
        maxVisible: Int
    ) {
        val tasks = snapshot.orderedDayTasks
        val p = snapshot.palette
        val s = snapshot.strings
        val isArabic = s.isArabic

        if (tasks.isEmpty()) {
            views.setViewVisibility(R.id.empty_tasks_text, View.VISIBLE)
            views.setTextViewText(
                R.id.empty_tasks_text,
                if (isArabic) "لا توجد مهام اليوم" else "No tasks for today"
            )
            views.setTextColor(R.id.empty_tasks_text, p.onSurfaceVariant)
        } else {
            views.setViewVisibility(R.id.empty_tasks_text, View.GONE)
        }

        val cappedVisible = maxVisible.coerceIn(0, slotCount)
        for (i in 0 until slotCount) {
            if (i < cappedVisible && i < tasks.size) {
                val resolved: ResolvedTask = tasks[i]
                views.setViewVisibility(taskRowIds[i], View.VISIBLE)
                views.setTextViewText(taskTitleIds[i], resolved.task.title)
                views.setTextColor(
                    taskTitleIds[i],
                    if (resolved.isCompleted) p.onSurfaceVariant else p.onSurface
                )
                views.setInt(
                    taskTitleIds[i],
                    "setPaintFlags",
                    if (resolved.isCompleted) {
                        Paint.ANTI_ALIAS_FLAG or Paint.STRIKE_THRU_TEXT_FLAG
                    } else {
                        Paint.ANTI_ALIAS_FLAG
                    }
                )

                val timeLabel = resolved.resolvedStartMinutes?.let { startMin ->
                    DateUtils.formatDisplayTime(
                        minutes = startMin,
                        use12Hour = snapshot.settings.use12HourFormat,
                        isArabic = isArabic,
                        allow2400 = false
                    )
                } ?: s.untimedLabel
                views.setTextViewText(taskTimeIds[i], timeLabel)
                views.setTextColor(taskTimeIds[i], p.onSurfaceVariant)

                val taskColor = WidgetDataLoader.parseColorSafe(resolved.task.colorHex, p.primary)
                if (resolved.isCompleted) {
                    views.setImageViewResource(taskDotIds[i], R.drawable.widget_dot_done)
                    views.setInt(taskDotIds[i], "setColorFilter", taskColor)
                    views.setViewVisibility(taskCheckIds[i], View.VISIBLE)
                    views.setInt(taskCheckIds[i], "setColorFilter", p.primary)
                } else {
                    views.setImageViewResource(
                        taskDotIds[i],
                        if (p.isDark) R.drawable.widget_dot_pending_dark else R.drawable.widget_dot_pending_light
                    )
                    views.setInt(taskDotIds[i], "setColorFilter", taskColor)
                    views.setViewVisibility(taskCheckIds[i], View.GONE)
                }
            } else {
                views.setViewVisibility(taskRowIds[i], View.GONE)
            }
        }
    }

    private fun bindStatusDot(
        views: RemoteViews,
        dotId: Int,
        isDone: Boolean,
        palette: WidgetPalette
    ) {
        if (isDone) {
            views.setImageViewResource(dotId, R.drawable.widget_dot_done)
            views.setInt(dotId, "setColorFilter", palette.primary)
        } else {
            views.setImageViewResource(
                dotId,
                if (palette.isDark) R.drawable.widget_dot_pending_dark else R.drawable.widget_dot_pending_light
            )
            views.setInt(dotId, "setColorFilter", palette.onSurfaceVariant)
        }
    }

    private fun bindChronometer(views: RemoteViews, id: Int, remainingSeconds: Int) {
        val base = SystemClock.elapsedRealtime() + remainingSeconds.coerceAtLeast(0) * 1000L
        views.setChronometer(id, base, "%s", true)
        views.setChronometerCountDown(id, true)
    }

    private fun tintBackground(views: RemoteViews, viewId: Int, color: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            views.setColorStateList(
                viewId,
                "setBackgroundTintList",
                ColorStateList.valueOf(color)
            )
        }
    }

    private fun applyRootThemeAndClick(
        context: Context,
        views: RemoteViews,
        palette: WidgetPalette,
        targetTab: String,
        requestCode: Int
    ) {
        val rootBg = if (palette.isDark) {
            R.drawable.widget_bg_surface_dark
        } else {
            R.drawable.widget_bg_surface_light
        }
        views.setInt(android.R.id.background, "setBackgroundResource", rootBg)
        views.setOnClickPendingIntent(
            android.R.id.background,
            buildLaunchIntent(context, targetTab, requestCode)
        )
    }

    private fun buildLaunchIntent(
        context: Context,
        tabName: String,
        requestCode: Int
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_OPEN_TAB, tabName)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
