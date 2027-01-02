package com.example.ui

import android.app.Application
import android.location.Location
import android.location.LocationManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.MeeqatDatabase
import com.example.data.MeeqatRepository
import com.example.domain.AchievementEngine
import com.example.domain.AchievementsSnapshot
import com.example.domain.CityPreset
import com.example.domain.DateUtils
import com.example.domain.NextPrayerInfo
import com.example.domain.PeriodAnalyticsSummary
import com.example.domain.PrayerCalculator
import com.example.domain.StatisticsCalculator
import com.example.domain.StatisticsSummary
import com.example.domain.TaskScheduler
import com.example.i18n.AppStrings
import com.example.model.AppSettings
import com.example.model.AsrMethod
import com.example.model.CalculationMethod
import com.example.model.DayPrayerTimes
import com.example.model.GoalMetricType
import com.example.model.LanguageMode
import com.example.model.OneTimeTaskPreset
import com.example.model.PrayerKey
import com.example.model.PrayerMode
import com.example.model.PrayerOffsetDirection
import com.example.model.PrayerSettings
import com.example.model.RecurrenceType
import com.example.model.RecurringEditScope
import com.example.model.ResolvedTask
import com.example.model.ScheduleViewMode
import com.example.model.ScheduledTask
import com.example.model.StatsTimeframe
import com.example.model.TaskCategory
import com.example.model.TaskTimeType
import com.example.model.ThemeMode
import com.example.model.TimelineOrientation
import com.example.model.UserGoal
import com.example.model.WeekSnapshot
import com.example.model.WeekStartDay
import com.example.notifications.ReminderScheduler
import com.example.widget.WidgetUpdater
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.math.roundToInt

enum class MainTab {
    SCHEDULE,
    GOALS,
    STATS,
    SETTINGS
}

data class MeeqatUiState(
    val settings: AppSettings = AppSettings(),
    val strings: AppStrings = AppStrings.resolve(LanguageMode.SYSTEM),
    val todayIso: String = DateUtils.todayIso(),
    val viewWeekStartIso: String = DateUtils.weekStartIso(DateUtils.todayIso(), WeekStartDay.SATURDAY),
    val selectedDateIso: String = DateUtils.todayIso(),
    val weekDays: List<String> = DateUtils.daysOfWeek(
        DateUtils.weekStartIso(DateUtils.todayIso(), WeekStartDay.SATURDAY)
    ),
    val isPastWeek: Boolean = false,
    val hasPastSnapshot: Boolean = false,
    val displayedPrayerTimes: DayPrayerTimes = PrayerCalculator.resolvePrayerTimes(
        DateUtils.todayIso(),
        PrayerSettings()
    ),
    val nextPrayerInfo: NextPrayerInfo = NextPrayerInfo(PrayerKey.FAJR, 300, 3600, false),
    val currentMinuteOfDay: Int = DateUtils.currentMinutesOfDay(),
    val allTasks: List<ScheduledTask> = emptyList(),
    val completionRecords: Map<String, Set<String>> = emptyMap(),
    val weekSnapshots: Map<String, WeekSnapshot> = emptyMap(),
    val timedTasks: List<ResolvedTask> = emptyList(),
    val untimedTasks: List<ResolvedTask> = emptyList(),
    val selectedDateCompletedPrayers: Set<PrayerKey> = emptySet(),
    val todayCompletedPrayers: Set<PrayerKey> = emptySet(),
    val todayPrayerTimes: DayPrayerTimes = PrayerCalculator.resolvePrayerTimes(
        DateUtils.todayIso(),
        PrayerSettings()
    ),
    val statistics: StatisticsSummary = StatisticsCalculator.compute(
        DateUtils.todayIso(),
        emptyList(),
        emptyMap(),
        AppStrings.resolve(LanguageMode.SYSTEM).locale()
    ),
    val statsTimeframe: StatsTimeframe = StatsTimeframe.MONTH,
    val statsWeekStartIso: String = DateUtils.weekStartIso(DateUtils.todayIso(), WeekStartDay.SATURDAY),
    val statsYear: Int = DateUtils.yearMonthOf(DateUtils.todayIso()).first,
    val statsMonth: Int = DateUtils.yearMonthOf(DateUtils.todayIso()).second,
    val periodAnalytics: PeriodAnalyticsSummary = StatisticsCalculator.computePeriodAnalytics(
        timeframe = StatsTimeframe.MONTH,
        todayIso = DateUtils.todayIso(),
        selectedWeekStartIso = DateUtils.weekStartIso(DateUtils.todayIso(), WeekStartDay.SATURDAY),
        selectedYear = DateUtils.yearMonthOf(DateUtils.todayIso()).first,
        selectedMonth = DateUtils.yearMonthOf(DateUtils.todayIso()).second,
        allTasks = emptyList(),
        completionRecords = emptyMap(),
        weekSnapshots = emptyMap(),
        locale = AppStrings.resolve(LanguageMode.SYSTEM).locale()
    ),
    val achievements: AchievementsSnapshot = AchievementEngine.evaluate(
        todayIso = DateUtils.todayIso(),
        weekStart = WeekStartDay.SATURDAY,
        allTasks = emptyList(),
        completionRecords = emptyMap(),
        summary = StatisticsCalculator.compute(
            DateUtils.todayIso(),
            emptyList(),
            emptyMap(),
            AppStrings.resolve(LanguageMode.SYSTEM).locale()
        ),
        customGoals = emptyList(),
        celebratedIds = emptySet()
    )
)

private data class NavSelectionState(
    val selectedDateIso: String,
    val viewWeekStartIso: String?
)

private data class StatsSelectionState(
    val timeframe: StatsTimeframe,
    val weekStartIso: String?,
    val year: Int,
    val month: Int
)

class MainViewModel(
    application: Application,
    private val repository: MeeqatRepository,
    private val reminderScheduler: ReminderScheduler
) : AndroidViewModel(application) {

    private val initialToday = DateUtils.todayIso()
    private val initialYearMonth = DateUtils.yearMonthOf(initialToday)
    private val navState = MutableStateFlow(
        NavSelectionState(
            selectedDateIso = initialToday,
            viewWeekStartIso = null
        )
    )
    private val statsState = MutableStateFlow(
        StatsSelectionState(
            timeframe = StatsTimeframe.MONTH,
            weekStartIso = null,
            year = initialYearMonth.first,
            month = initialYearMonth.second
        )
    )
    private val nowSecondsFlow = MutableStateFlow(DateUtils.currentSecondsOfDay())
    private val todayIsoFlow = MutableStateFlow(initialToday)

    data class UndoEvent(val message: String, val undoLabel: String)

    private data class UndoSnapshot(
        val previousTasks: List<ScheduledTask>,
        val label: String
    )

    private val _snackbarFlow = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarFlow: SharedFlow<String> = _snackbarFlow.asSharedFlow()

    private val _undoEventFlow = MutableSharedFlow<UndoEvent>(extraBufferCapacity = 4)
    val undoEventFlow: SharedFlow<UndoEvent> = _undoEventFlow.asSharedFlow()

    private val _undoSnapshot = MutableStateFlow<UndoSnapshot?>(null)
    val canUndo: StateFlow<Boolean> = MutableStateFlow(false).also { flow ->
        viewModelScope.launch {
            _undoSnapshot.collect { flow.value = it != null }
        }
    }

    var pendingBackupJson: String? = null
        private set

    private var currentAllTasksCache: List<ScheduledTask> = emptyList()
    private var currentRecordsCache: Map<String, Set<String>> = emptyMap()

    private data class CoreDataBundle(
        val settings: AppSettings,
        val tasks: List<ScheduledTask>,
        val records: Map<String, Set<String>>,
        val snapshots: Map<String, WeekSnapshot>
    )

    private val coreDataFlow = combine(
        repository.settingsFlow,
        repository.tasksFlow,
        repository.completionRecordsFlow,
        repository.weekSnapshotsFlow
    ) { settings, tasks, records, snapshots ->
        CoreDataBundle(settings, tasks, records, snapshots)
    }

    val uiState: StateFlow<MeeqatUiState> = combine(
        coreDataFlow,
        navState,
        statsState,
        nowSecondsFlow,
        todayIsoFlow
    ) { data, nav, statsSel, nowSeconds, todayIso ->
        val strings = AppStrings.resolve(data.settings.languageMode)
        val weekStartDay = data.settings.weekStart
        val resolvedWeekStart = nav.viewWeekStartIso
            ?: DateUtils.weekStartIso(nav.selectedDateIso, weekStartDay)
        val weekDays = DateUtils.daysOfWeek(resolvedWeekStart)
        val isPastWeek = DateUtils.isPastWeek(resolvedWeekStart, weekStartDay, todayIso)
        val pastSnapshot = if (isPastWeek) data.snapshots[resolvedWeekStart] else null

        val displayedPrayerTimes = if (isPastWeek && pastSnapshot != null) {
            pastSnapshot.prayerTimesByDate[nav.selectedDateIso]
                ?: PrayerCalculator.resolvePrayerTimes(nav.selectedDateIso, pastSnapshot.settings)
        } else {
            PrayerCalculator.resolvePrayerTimes(nav.selectedDateIso, data.settings.prayerSettings)
        }

        val sourceTasks = if (isPastWeek && pastSnapshot != null && pastSnapshot.tasks.isNotEmpty()) {
            val snapIds = pastSnapshot.tasks.mapTo(mutableSetOf()) { it.id }
            val extraTasks = data.tasks.filter {
                it.id !in snapIds && (
                    (it.timeType == TaskTimeType.UNTIMED && it.recurrenceType == RecurrenceType.WEEKDAYS) ||
                        (it.recurrenceType == RecurrenceType.ONE_TIME && it.specificDateIso == nav.selectedDateIso)
                    )
            }
            pastSnapshot.tasks + extraTasks
        } else {
            data.tasks
        }

        val selectedRecordIds = data.records[nav.selectedDateIso]
            ?: pastSnapshot?.completionRecords?.get(nav.selectedDateIso)?.toSet()
            ?: emptySet()

        val breakdown = TaskScheduler.resolveAndSortDay(
            allTasks = sourceTasks,
            dateIso = nav.selectedDateIso,
            prayerTimes = displayedPrayerTimes,
            completedRecordIds = selectedRecordIds
        )

        val selectedPrayers = StatisticsCalculator.extractCompletedPrayers(selectedRecordIds)

        val todayPrayers = PrayerCalculator.resolvePrayerTimes(todayIso, data.settings.prayerSettings)
        val tomorrowPrayers = PrayerCalculator.resolvePrayerTimes(
            DateUtils.addDays(todayIso, 1),
            data.settings.prayerSettings
        )
        val nextPrayer = PrayerCalculator.computeNextPrayer(
            nowSecondsOfDay = nowSeconds,
            todayPrayers = todayPrayers,
            tomorrowPrayers = tomorrowPrayers
        )

        val stats = StatisticsCalculator.compute(
            todayIso = todayIso,
            allTasks = data.tasks,
            completionRecords = data.records,
            locale = strings.locale()
        )

        val resolvedStatsWeekStart = statsSel.weekStartIso
            ?: DateUtils.weekStartIso(todayIso, weekStartDay)

        val periodAnalytics = StatisticsCalculator.computePeriodAnalytics(
            timeframe = statsSel.timeframe,
            todayIso = todayIso,
            selectedWeekStartIso = resolvedStatsWeekStart,
            selectedYear = statsSel.year,
            selectedMonth = statsSel.month,
            allTasks = data.tasks,
            completionRecords = data.records,
            weekSnapshots = data.snapshots,
            locale = strings.locale()
        )

        val achievements = AchievementEngine.evaluate(
            todayIso = todayIso,
            weekStart = weekStartDay,
            allTasks = data.tasks,
            completionRecords = data.records,
            summary = stats,
            customGoals = data.settings.customGoals,
            celebratedIds = data.settings.celebratedAchievementIds
        )

        MeeqatUiState(
            settings = data.settings,
            strings = strings,
            todayIso = todayIso,
            viewWeekStartIso = resolvedWeekStart,
            selectedDateIso = nav.selectedDateIso,
            weekDays = weekDays,
            isPastWeek = isPastWeek,
            hasPastSnapshot = pastSnapshot != null,
            displayedPrayerTimes = displayedPrayerTimes,
            nextPrayerInfo = nextPrayer,
            currentMinuteOfDay = nowSeconds / 60,
            allTasks = data.tasks,
            completionRecords = data.records,
            weekSnapshots = data.snapshots,
            timedTasks = breakdown.timedTasks,
            untimedTasks = breakdown.untimedTasks,
            selectedDateCompletedPrayers = selectedPrayers,
            todayCompletedPrayers = StatisticsCalculator.extractCompletedPrayers(
                data.records[todayIso].orEmpty()
            ),
            todayPrayerTimes = todayPrayers,
            statistics = stats,
            statsTimeframe = statsSel.timeframe,
            statsWeekStartIso = resolvedStatsWeekStart,
            statsYear = statsSel.year,
            statsMonth = statsSel.month,
            periodAnalytics = periodAnalytics,
            achievements = achievements
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MeeqatUiState()
    )

    init {
        viewModelScope.launch {
            while (isActive) {
                nowSecondsFlow.value = DateUtils.currentSecondsOfDay()
                val latestToday = DateUtils.todayIso()
                if (todayIsoFlow.value != latestToday) {
                    todayIsoFlow.value = latestToday
                }
                delay(1000L)
            }
        }
        viewModelScope.launch {
            repository.tasksFlow.collect { tasks ->
                currentAllTasksCache = tasks
            }
        }
        viewModelScope.launch {
            repository.completionRecordsFlow.collect { records ->
                currentRecordsCache = records
            }
        }
        viewModelScope.launch {
            val currentSettings = repository.settingsFlow.first()
            val strings = AppStrings.resolve(currentSettings.languageMode)
            var updatedSettings = currentSettings
            var changed = false

            if (!currentSettings.goalsInitialized) {
                val seededGoals = if (currentSettings.customGoals.isEmpty()) {
                    AchievementEngine.defaultStarterGoals(strings.isArabic)
                } else {
                    currentSettings.customGoals
                }
                updatedSettings = updatedSettings.copy(
                    goalsInitialized = true,
                    customGoals = seededGoals
                )
                changed = true
            }

            if (!currentSettings.oneTimePresetsInitialized) {
                val seededPresets = if (currentSettings.oneTimePresets.isEmpty()) {
                    strings.defaultOneTimePresets()
                } else {
                    currentSettings.oneTimePresets
                }
                updatedSettings = updatedSettings.copy(
                    oneTimePresetsInitialized = true,
                    oneTimePresets = seededPresets
                )
                changed = true
            }

            if (changed) {
                repository.saveSettings(updatedSettings)
                refreshWidgets()
            }
        }
    }

    private fun refreshWidgets() {
        WidgetUpdater.refreshAll(getApplication())
    }

    private fun emitMessage(message: String) {
        _snackbarFlow.tryEmit(message)
    }

    fun selectDate(dateIso: String) {
        val weekStart = DateUtils.weekStartIso(dateIso, uiState.value.settings.weekStart)
        navState.value = navState.value.copy(
            selectedDateIso = dateIso,
            viewWeekStartIso = weekStart
        )
    }

    fun shiftWeek(deltaWeeks: Int) {
        val currentWeekStart = uiState.value.viewWeekStartIso
        val newWeekStart = DateUtils.addDays(currentWeekStart, deltaWeeks * 7)
        val newSelected = DateUtils.addDays(navState.value.selectedDateIso, deltaWeeks * 7)
        navState.value = navState.value.copy(
            viewWeekStartIso = newWeekStart,
            selectedDateIso = newSelected
        )
    }

    fun jumpToToday() {
        val today = DateUtils.todayIso()
        navState.value = navState.value.copy(
            selectedDateIso = today,
            viewWeekStartIso = DateUtils.weekStartIso(today, uiState.value.settings.weekStart)
        )
    }

    fun setStatsTimeframe(timeframe: StatsTimeframe) {
        statsState.value = statsState.value.copy(timeframe = timeframe)
    }

    fun shiftStatsPeriod(delta: Int) {
        val current = statsState.value
        val today = uiState.value.todayIso
        val weekStartDay = uiState.value.settings.weekStart
        when (current.timeframe) {
            StatsTimeframe.WEEK -> {
                val baseWeek = current.weekStartIso ?: DateUtils.weekStartIso(today, weekStartDay)
                statsState.value = current.copy(weekStartIso = DateUtils.addDays(baseWeek, delta * 7))
            }
            StatsTimeframe.MONTH -> {
                val (ny, nm) = DateUtils.shiftMonth(current.year, current.month, delta)
                statsState.value = current.copy(year = ny, month = nm)
            }
            StatsTimeframe.YEAR -> {
                statsState.value = current.copy(year = (current.year + delta).coerceIn(2000, 2100))
            }
            StatsTimeframe.ALL_TIME -> Unit
        }
    }

    fun selectStatsYearMonth(year: Int, month: Int) {
        statsState.value = statsState.value.copy(
            year = year.coerceIn(2000, 2100),
            month = month.coerceIn(1, 12)
        )
    }

    fun saveTask(
        existingId: String?,
        title: String,
        notes: String,
        days: Set<Int>,
        recurrenceType: RecurrenceType = RecurrenceType.WEEKDAYS,
        intervalDays: Int = 2,
        startDateIso: String? = null,
        endDateIso: String? = null,
        timeType: TaskTimeType,
        startMinutes: Int,
        durationMinutes: Int,
        linkedPrayer: PrayerKey,
        offsetDirection: PrayerOffsetDirection,
        offsetMinutes: Int,
        category: TaskCategory,
        colorHex: String
    ): Boolean {
        val strings = uiState.value.strings
        val cleanTitle = title.trim()
        val normalizedDays = days.filter { it in 0..6 }.toSet()
        if (cleanTitle.isEmpty()) {
            emitMessage(strings.toastTaskValidation)
            return false
        }

        val existingTask = existingId?.let { id -> currentAllTasksCache.firstOrNull { it.id == id } }
        val resolvedStart = startDateIso?.trim()?.takeIf { DateUtils.isValidIsoDate(it) }
        val resolvedEnd = endDateIso?.trim()?.takeIf { DateUtils.isValidIsoDate(it) }

        when (recurrenceType) {
            RecurrenceType.WEEKDAYS -> {
                if (normalizedDays.isEmpty()) {
                    emitMessage(strings.toastTaskValidation)
                    return false
                }
            }
            RecurrenceType.EVERY_N_DAYS -> {
                if (resolvedStart == null) {
                    emitMessage(strings.toastInvalidDateRange)
                    return false
                }
                if (resolvedEnd != null && resolvedEnd < resolvedStart) {
                    emitMessage(strings.toastInvalidDateRange)
                    return false
                }
            }
            RecurrenceType.DATE_RANGE -> {
                if (resolvedStart == null || resolvedEnd == null || resolvedEnd < resolvedStart) {
                    emitMessage(strings.toastInvalidDateRange)
                    return false
                }
            }
            RecurrenceType.ONE_TIME -> Unit
        }

        val nextSortOrder = existingTask?.sortOrder
            ?: ((currentAllTasksCache.maxOfOrNull { it.sortOrder } ?: -1) + 1)

        val task = ScheduledTask(
            id = existingId ?: UUID.randomUUID().toString(),
            title = cleanTitle,
            notes = notes.trim(),
            days = when (recurrenceType) {
                RecurrenceType.DATE_RANGE -> normalizedDays
                RecurrenceType.WEEKDAYS -> normalizedDays
                else -> emptySet()
            },
            recurrenceType = recurrenceType,
            intervalDays = intervalDays.coerceIn(2, 365),
            startDateIso = if (recurrenceType == RecurrenceType.EVERY_N_DAYS || recurrenceType == RecurrenceType.DATE_RANGE) {
                resolvedStart
            } else if (recurrenceType == RecurrenceType.WEEKDAYS) {
                existingTask?.startDateIso
            } else {
                null
            },
            endDateIso = if (recurrenceType == RecurrenceType.EVERY_N_DAYS || recurrenceType == RecurrenceType.DATE_RANGE) {
                resolvedEnd
            } else if (recurrenceType == RecurrenceType.WEEKDAYS) {
                existingTask?.endDateIso
            } else {
                null
            },
            specificDateIso = if (recurrenceType == RecurrenceType.ONE_TIME) {
                existingTask?.specificDateIso ?: uiState.value.selectedDateIso
            } else {
                null
            },
            sourcePresetId = if (recurrenceType == RecurrenceType.ONE_TIME) {
                existingTask?.sourcePresetId
            } else {
                null
            },
            excludedDatesIso = existingTask?.excludedDatesIso ?: emptySet(),
            timeType = timeType,
            startMinutes = startMinutes.coerceIn(0, 1435),
            durationMinutes = durationMinutes.coerceIn(5, 720),
            linkedPrayer = linkedPrayer,
            offsetDirection = offsetDirection,
            offsetMinutes = offsetMinutes.coerceIn(0, 180),
            category = category,
            colorHex = colorHex,
            sortOrder = nextSortOrder,
            createdAt = existingTask?.createdAt ?: System.currentTimeMillis()
        )

        viewModelScope.launch {
            repository.upsertTask(task)
            val settings = uiState.value.settings
            val activeWeek = DateUtils.weekStartIso(DateUtils.todayIso(), settings.weekStart)
            repository.saveWeekSnapshot(activeWeek, settings)
            val updatedTasks = currentAllTasksCache.filterNot { it.id == task.id } + task
            reminderScheduler.rescheduleReminders(
                settings = settings,
                tasks = updatedTasks,
                completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                strings = strings
            )
            refreshWidgets()
            emitMessage(strings.toastTaskSaved)
        }
        return true
    }

    fun toggleOneTimePresetForDate(preset: OneTimeTaskPreset, dateIso: String) {
        val strings = uiState.value.strings
        val existingForDay = currentAllTasksCache.firstOrNull { task ->
            task.recurrenceType == RecurrenceType.ONE_TIME &&
                task.specificDateIso == dateIso &&
                (task.sourcePresetId == preset.id || task.title.equals(preset.title, ignoreCase = true))
        }

        viewModelScope.launch {
            val settings = uiState.value.settings
            val targetWeek = DateUtils.weekStartIso(dateIso, settings.weekStart)
            if (existingForDay != null) {
                repository.deleteTask(existingForDay.id)
                val updatedTasks = currentAllTasksCache.filterNot { it.id == existingForDay.id }
                if (!DateUtils.isPastWeek(targetWeek, settings.weekStart, DateUtils.todayIso())) {
                    repository.saveWeekSnapshot(targetWeek, settings)
                }
                reminderScheduler.rescheduleReminders(
                    settings = settings,
                    tasks = updatedTasks,
                    completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                    strings = strings
                )
                refreshWidgets()
                emitMessage(strings.toastOneTimeDetached)
            } else {
                val nextSortOrder = (currentAllTasksCache.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val newTask = ScheduledTask(
                    id = UUID.randomUUID().toString(),
                    title = preset.title,
                    days = emptySet(),
                    recurrenceType = RecurrenceType.ONE_TIME,
                    specificDateIso = dateIso,
                    sourcePresetId = preset.id,
                    timeType = if (preset.hasFixedTime) TaskTimeType.FIXED else TaskTimeType.UNTIMED,
                    startMinutes = preset.startMinutes.coerceIn(0, 1435),
                    durationMinutes = preset.durationMinutes.coerceIn(5, 720),
                    category = preset.category,
                    colorHex = preset.colorHex,
                    sortOrder = nextSortOrder,
                    createdAt = System.currentTimeMillis()
                )
                repository.upsertTask(newTask)
                val updatedTasks = currentAllTasksCache + newTask
                if (!DateUtils.isPastWeek(targetWeek, settings.weekStart, DateUtils.todayIso())) {
                    repository.saveWeekSnapshot(targetWeek, settings)
                }
                reminderScheduler.rescheduleReminders(
                    settings = settings,
                    tasks = updatedTasks,
                    completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                    strings = strings
                )
                refreshWidgets()
                emitMessage(strings.toastOneTimeAttached)
            }
        }
    }

    fun addOneTimePreset(
        title: String,
        category: TaskCategory,
        colorHex: String,
        hasFixedTime: Boolean,
        startMinutes: Int,
        durationMinutes: Int,
        attachToDateIso: String?
    ): Boolean {
        val strings = uiState.value.strings
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) {
            emitMessage(strings.toastOneTimePresetValidation)
            return false
        }
        val preset = OneTimeTaskPreset(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            category = category,
            colorHex = colorHex,
            hasFixedTime = hasFixedTime,
            startMinutes = startMinutes.coerceIn(0, 1435),
            durationMinutes = durationMinutes.coerceIn(5, 720)
        )
        val currentSettings = uiState.value.settings
        val updatedSettings = currentSettings.copy(
            oneTimePresetsInitialized = true,
            oneTimePresets = currentSettings.oneTimePresets + preset
        )
        viewModelScope.launch {
            repository.saveSettings(updatedSettings)
            if (attachToDateIso != null) {
                val nextSortOrder = (currentAllTasksCache.maxOfOrNull { it.sortOrder } ?: -1) + 1
                val dayTask = ScheduledTask(
                    id = UUID.randomUUID().toString(),
                    title = preset.title,
                    days = emptySet(),
                    recurrenceType = RecurrenceType.ONE_TIME,
                    specificDateIso = attachToDateIso,
                    sourcePresetId = preset.id,
                    timeType = if (preset.hasFixedTime) TaskTimeType.FIXED else TaskTimeType.UNTIMED,
                    startMinutes = preset.startMinutes,
                    durationMinutes = preset.durationMinutes,
                    category = preset.category,
                    colorHex = preset.colorHex,
                    sortOrder = nextSortOrder,
                    createdAt = System.currentTimeMillis()
                )
                repository.upsertTask(dayTask)
                val targetWeek = DateUtils.weekStartIso(attachToDateIso, updatedSettings.weekStart)
                if (!DateUtils.isPastWeek(targetWeek, updatedSettings.weekStart, DateUtils.todayIso())) {
                    repository.saveWeekSnapshot(targetWeek, updatedSettings)
                }
                reminderScheduler.rescheduleReminders(
                    settings = updatedSettings,
                    tasks = currentAllTasksCache + dayTask,
                    completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                    strings = strings
                )
                refreshWidgets()
                emitMessage(strings.toastOneTimeAttached)
            } else {
                refreshWidgets()
                emitMessage(strings.toastOneTimePresetAdded)
            }
        }
        return true
    }

    fun deleteOneTimePreset(presetId: String) {
        val strings = uiState.value.strings
        val currentSettings = uiState.value.settings
        updateSettings(
            currentSettings.copy(
                oneTimePresetsInitialized = true,
                oneTimePresets = currentSettings.oneTimePresets.filterNot { it.id == presetId }
            )
        )
        emitMessage(strings.toastOneTimePresetDeleted)
    }

    /**
     * Legacy convenience drag updater for FIXED tasks. Preserves [TaskTimeType.FIXED].
     */
    fun updateTaskTimeFromDrag(taskId: String, newStartMinutes: Int, newDurationMinutes: Int) {
        val existing = currentAllTasksCache.firstOrNull { it.id == taskId } ?: return
        if (existing.timeType == TaskTimeType.PRAYER_LINKED) return
        val clampedStart = newStartMinutes.coerceIn(0, 1435)
        val maxDuration = (1440 - clampedStart).coerceAtLeast(5)
        val clampedDuration = newDurationMinutes.coerceIn(5, maxDuration)
        val updated = existing.copy(
            timeType = TaskTimeType.FIXED,
            startMinutes = clampedStart,
            durationMinutes = clampedDuration
        )
        commitTaskEditWithScope(
            taskId = taskId,
            scope = RecurringEditScope.ALL,
            dateIso = uiState.value.selectedDateIso,
            transform = { updated }
        )
    }

    /**
     * Commits a drag/resize edit for a FIXED task with full recurring-scope handling and Undo snapshot.
     */
    fun commitFixedTaskDrag(
        taskId: String,
        dateIso: String,
        scope: RecurringEditScope,
        newStartMinutes: Int,
        newDurationMinutes: Int
    ) {
        val clampedStart = newStartMinutes.coerceIn(0, 1435)
        val maxDuration = (1440 - clampedStart).coerceAtLeast(5)
        val clampedDuration = newDurationMinutes.coerceIn(5, maxDuration)
        commitTaskEditWithScope(
            taskId = taskId,
            scope = scope,
            dateIso = dateIso,
            transform = { original ->
                original.copy(
                    timeType = TaskTimeType.FIXED,
                    startMinutes = clampedStart,
                    durationMinutes = clampedDuration
                )
            }
        )
    }

    /**
     * Commits a drag/resize edit for a PRAYER_LINKED task while ALWAYS keeping
     * [TaskTimeType.PRAYER_LINKED] intact (never converting to FIXED).
     */
    fun commitPrayerLinkedTaskDrag(
        taskId: String,
        dateIso: String,
        scope: RecurringEditScope,
        newDirection: PrayerOffsetDirection,
        newOffsetMinutes: Int,
        newDurationMinutes: Int
    ) {
        val clampedOffset = newOffsetMinutes.coerceIn(0, 180)
        val clampedDuration = newDurationMinutes.coerceIn(5, 720)
        commitTaskEditWithScope(
            taskId = taskId,
            scope = scope,
            dateIso = dateIso,
            transform = { original ->
                original.copy(
                    timeType = TaskTimeType.PRAYER_LINKED,
                    offsetDirection = newDirection,
                    offsetMinutes = clampedOffset,
                    durationMinutes = clampedDuration
                )
            }
        )
    }

    private fun commitTaskEditWithScope(
        taskId: String,
        scope: RecurringEditScope,
        dateIso: String,
        transform: (ScheduledTask) -> ScheduledTask
    ) {
        val existing = currentAllTasksCache.firstOrNull { it.id == taskId } ?: return
        val strings = uiState.value.strings
        val snapshotTasks = currentAllTasksCache.toList()
        val effectiveScope = if (existing.recurrenceType == RecurrenceType.ONE_TIME) {
            RecurringEditScope.ALL
        } else {
            scope
        }

        val tasksToUpsert = mutableListOf<ScheduledTask>()
        when (effectiveScope) {
            RecurringEditScope.ALL -> {
                tasksToUpsert.add(transform(existing))
            }

            RecurringEditScope.THIS_ONLY -> {
                val excluded = existing.copy(
                    excludedDatesIso = existing.excludedDatesIso + dateIso
                )
                val overrideTask = transform(existing).copy(
                    id = UUID.randomUUID().toString(),
                    recurrenceType = RecurrenceType.ONE_TIME,
                    specificDateIso = dateIso,
                    days = emptySet(),
                    startDateIso = null,
                    endDateIso = null,
                    excludedDatesIso = emptySet(),
                    createdAt = System.currentTimeMillis()
                )
                tasksToUpsert.add(excluded)
                tasksToUpsert.add(overrideTask)
            }

            RecurringEditScope.THIS_AND_FUTURE -> {
                val yesterdayIso = DateUtils.addDays(dateIso, -1)
                val hasStartedBefore = existing.startDateIso == null || existing.startDateIso < dateIso
                if (hasStartedBefore) {
                    val trimmedOriginal = existing.copy(
                        endDateIso = yesterdayIso
                    )
                    val newSeries = transform(existing).copy(
                        id = UUID.randomUUID().toString(),
                        startDateIso = dateIso,
                        endDateIso = existing.endDateIso,
                        excludedDatesIso = existing.excludedDatesIso.filter { it >= dateIso }.toSet(),
                        createdAt = System.currentTimeMillis()
                    )
                    tasksToUpsert.add(trimmedOriginal)
                    tasksToUpsert.add(newSeries)
                } else {
                    tasksToUpsert.add(transform(existing))
                }
            }
        }

        _undoSnapshot.value = UndoSnapshot(
            previousTasks = snapshotTasks,
            label = if (strings.isArabic) "تراجع" else "Undo"
        )

        viewModelScope.launch {
            repository.upsertTasks(tasksToUpsert)
            val settings = uiState.value.settings
            val activeWeek = DateUtils.weekStartIso(DateUtils.todayIso(), settings.weekStart)
            repository.saveWeekSnapshot(activeWeek, settings)
            val mergedIds = tasksToUpsert.mapTo(mutableSetOf()) { it.id }
            val nextAllTasks = currentAllTasksCache.filterNot { it.id in mergedIds } + tasksToUpsert
            reminderScheduler.rescheduleReminders(
                settings = settings,
                tasks = nextAllTasks,
                completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                strings = strings
            )
            refreshWidgets()
            _undoEventFlow.tryEmit(
                UndoEvent(
                    message = if (strings.isArabic) "تم تحديث وقت المهمة" else "Task time updated",
                    undoLabel = if (strings.isArabic) "تراجع" else "Undo"
                )
            )
        }
    }

    fun undoLastTaskChange() {
        val snapshot = _undoSnapshot.value ?: return
        _undoSnapshot.value = null
        val strings = uiState.value.strings
        viewModelScope.launch {
            repository.replaceAllTasks(snapshot.previousTasks)
            val settings = uiState.value.settings
            val activeWeek = DateUtils.weekStartIso(DateUtils.todayIso(), settings.weekStart)
            repository.saveWeekSnapshot(activeWeek, settings)
            reminderScheduler.rescheduleReminders(
                settings = settings,
                tasks = snapshot.previousTasks,
                completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                strings = strings
            )
            refreshWidgets()
            emitMessage(if (strings.isArabic) "تم التراجع عن آخر تعديل" else "Reverted last change")
        }
    }

    fun toggleTaskCompletion(taskId: String, dateIso: String = uiState.value.selectedDateIso) {
        viewModelScope.launch {
            repository.toggleCompletion(dateIso, taskId)
            val settings = uiState.value.settings
            val targetWeek = DateUtils.weekStartIso(dateIso, settings.weekStart)
            if (DateUtils.isPastWeek(targetWeek, settings.weekStart, DateUtils.todayIso())) {
                repository.syncSnapshotCompletionsIfPresent(targetWeek)
            } else {
                repository.saveWeekSnapshot(targetWeek, settings)
            }
            refreshWidgets()
        }
    }

    fun togglePrayerCompleted(dateIso: String, prayerKey: PrayerKey) {
        if (!prayerKey.isObligatory) return
        val weekStart = DateUtils.weekStartIso(dateIso, uiState.value.settings.weekStart)
        viewModelScope.launch {
            repository.toggleCompletion(dateIso, StatisticsCalculator.prayerRecordId(prayerKey))
            if (DateUtils.isPastWeek(weekStart, uiState.value.settings.weekStart, DateUtils.todayIso())) {
                repository.syncSnapshotCompletionsIfPresent(weekStart)
            } else {
                repository.saveWeekSnapshot(weekStart, uiState.value.settings)
            }
            refreshWidgets()
        }
    }

    fun duplicateTask(taskId: String) {
        val existing = currentAllTasksCache.firstOrNull { it.id == taskId } ?: return
        val strings = uiState.value.strings
        val maxSort = currentAllTasksCache.maxOfOrNull { it.sortOrder } ?: 0
        val copy = existing.copy(
            id = UUID.randomUUID().toString(),
            title = if (strings.isArabic) "${existing.title} (نسخة)" else "${existing.title} (Copy)",
            startMinutes = if (existing.timeType == TaskTimeType.FIXED) {
                (existing.startMinutes + 30).coerceIn(0, 1425)
            } else {
                existing.startMinutes
            },
            sortOrder = maxSort + 1,
            createdAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.upsertTask(copy)
            val settings = uiState.value.settings
            repository.saveWeekSnapshot(DateUtils.weekStartIso(DateUtils.todayIso(), settings.weekStart), settings)
            refreshWidgets()
            emitMessage(strings.toastTaskDuplicated)
        }
    }

    fun deleteTask(taskId: String) {
        val snapshotTasks = currentAllTasksCache.toList()
        val strings = uiState.value.strings
        _undoSnapshot.value = UndoSnapshot(
            previousTasks = snapshotTasks,
            label = if (strings.isArabic) "تراجع" else "Undo"
        )
        viewModelScope.launch {
            repository.deleteTask(taskId)
            val settings = uiState.value.settings
            repository.saveWeekSnapshot(DateUtils.weekStartIso(DateUtils.todayIso(), settings.weekStart), settings)
            reminderScheduler.rescheduleReminders(
                settings = settings,
                tasks = currentAllTasksCache.filterNot { it.id == taskId },
                completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                strings = strings
            )
            refreshWidgets()
            _undoEventFlow.tryEmit(
                UndoEvent(
                    message = strings.toastTaskDeleted,
                    undoLabel = if (strings.isArabic) "تراجع" else "Undo"
                )
            )
        }
    }

    fun moveUntimedTask(taskId: String, direction: Int) {
        val untimed = uiState.value.untimedTasks.map { it.task }.toMutableList()
        val index = untimed.indexOfFirst { it.id == taskId }
        val targetIndex = index + direction
        if (index == -1 || targetIndex !in untimed.indices) return

        val item = untimed.removeAt(index)
        untimed.add(targetIndex, item)
        val reordered = untimed.mapIndexed { idx, t -> t.copy(sortOrder = idx) }
        viewModelScope.launch {
            repository.upsertTasks(reordered)
            val settings = uiState.value.settings
            repository.saveWeekSnapshot(
                DateUtils.weekStartIso(DateUtils.todayIso(), settings.weekStart),
                settings
            )
            refreshWidgets()
        }
    }

    fun saveGoal(
        existingId: String?,
        title: String,
        metricType: GoalMetricType,
        targetValue: Int,
        targetTaskId: String?
    ): Boolean {
        val strings = uiState.value.strings
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty() || targetValue <= 0) {
            emitMessage(strings.toastGoalValidation)
            return false
        }
        val maxTarget = when (metricType) {
            GoalMetricType.DAILY_MOSQUE_PRAYERS -> 5
            GoalMetricType.WEEKLY_MOSQUE_PRAYERS -> 35
            GoalMetricType.DAILY_COMPLETION_PERCENT -> 100
            GoalMetricType.STREAK_DAYS -> 365
            GoalMetricType.SPECIFIC_TASK_WEEKLY -> 7
        }
        val clampedTarget = targetValue.coerceIn(1, maxTarget)
        val resolvedTaskId = if (metricType == GoalMetricType.SPECIFIC_TASK_WEEKLY) {
            targetTaskId ?: currentAllTasksCache.firstOrNull()?.id
        } else {
            null
        }
        val currentSettings = uiState.value.settings
        val existingGoal = existingId?.let { id -> currentSettings.customGoals.firstOrNull { it.id == id } }
        val newGoal = UserGoal(
            id = existingId ?: UUID.randomUUID().toString(),
            title = cleanTitle,
            metricType = metricType,
            targetValue = clampedTarget,
            targetTaskId = resolvedTaskId,
            createdAt = existingGoal?.createdAt ?: System.currentTimeMillis()
        )
        val updatedGoals = if (existingGoal != null) {
            currentSettings.customGoals.map { if (it.id == existingId) newGoal else it }
        } else {
            currentSettings.customGoals + newGoal
        }
        val updatedCelebrated = if (existingId != null) {
            currentSettings.celebratedAchievementIds - "goal:$existingId"
        } else {
            currentSettings.celebratedAchievementIds
        }
        updateSettings(
            currentSettings.copy(
                goalsInitialized = true,
                customGoals = updatedGoals,
                celebratedAchievementIds = updatedCelebrated
            )
        )
        emitMessage(strings.toastGoalSaved)
        return true
    }

    fun deleteGoal(goalId: String) {
        val strings = uiState.value.strings
        val currentSettings = uiState.value.settings
        updateSettings(
            currentSettings.copy(
                goalsInitialized = true,
                customGoals = currentSettings.customGoals.filterNot { it.id == goalId },
                celebratedAchievementIds = currentSettings.celebratedAchievementIds - "goal:$goalId"
            )
        )
        emitMessage(strings.toastGoalDeleted)
    }

    fun acknowledgeAchievement(id: String) {
        val currentSettings = uiState.value.settings
        if (id in currentSettings.celebratedAchievementIds) return
        updateSettings(
            currentSettings.copy(
                celebratedAchievementIds = currentSettings.celebratedAchievementIds + id
            )
        )
    }

    fun acknowledgeAllNewlyUnlocked() {
        val currentSettings = uiState.value.settings
        val newIds = uiState.value.achievements.newlyUnlocked.map { it.id }.toSet()
        if (newIds.isEmpty()) return
        updateSettings(
            currentSettings.copy(
                celebratedAchievementIds = currentSettings.celebratedAchievementIds + newIds
            )
        )
    }

    fun updateLanguage(mode: LanguageMode) {
        updateSettings(uiState.value.settings.copy(languageMode = mode))
    }

    fun updateTheme(mode: ThemeMode) {
        updateSettings(uiState.value.settings.copy(themeMode = mode))
    }

    fun updateAccentColor(hex: String) {
        updateSettings(uiState.value.settings.copy(accentColorHex = hex))
    }

    fun updateWeekStart(weekStart: WeekStartDay) {
        val newWeekStartIso = DateUtils.weekStartIso(navState.value.selectedDateIso, weekStart)
        navState.value = navState.value.copy(viewWeekStartIso = newWeekStartIso)
        updateSettings(uiState.value.settings.copy(weekStart = weekStart))
    }

    fun updateTimeFormat(use12Hour: Boolean) {
        updateSettings(uiState.value.settings.copy(use12HourFormat = use12Hour))
    }

    fun updateScheduleViewMode(mode: ScheduleViewMode) {
        updateSettings(uiState.value.settings.copy(defaultViewMode = mode))
    }

    fun updateTimelineOrientation(orientation: TimelineOrientation) {
        updateSettings(uiState.value.settings.copy(timelineOrientation = orientation))
    }

    fun updateTimelineFitMode(fitMode: Boolean) {
        updateSettings(uiState.value.settings.copy(timelineFitMode = fitMode))
    }

    fun updateTimelineZoomPercent(zoomPercent: Int) {
        updateSettings(
            uiState.value.settings.copy(
                timelineFitMode = false,
                timelineZoomPercent = zoomPercent.coerceIn(50, 400)
            )
        )
    }

    fun updateTimelineSnapMinutes(snapMinutes: Int) {
        val safeSnap = if (snapMinutes <= 1) 1 else 5
        updateSettings(uiState.value.settings.copy(timelineSnapMinutes = safeSnap))
    }

    fun updateTimelineRange(startHour: Int, endHour: Int) {
        val safeStart = startHour.coerceIn(0, 22)
        val safeEnd = endHour.coerceIn(safeStart + 1, 24)
        updateSettings(
            uiState.value.settings.copy(
                timelineStartHour = safeStart,
                timelineEndHour = safeEnd
            )
        )
    }

    fun updatePrayerMode(mode: PrayerMode) {
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(prayerMode = mode)
            )
        )
    }

    fun updateManualPrayerTime(key: PrayerKey, hhmm: String) {
        val parsed = DateUtils.parseHhMmToMinutes(hhmm) ?: return
        val normalized = DateUtils.minutesToTime(parsed, allow2400 = false)
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(
                    manualPrayerTimes = currentPrayer.manualPrayerTimes.withTime(key, normalized)
                )
            )
        )
    }

    fun updateCalculationMethod(method: CalculationMethod) {
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(method = method)
            )
        )
    }

    fun updateAsrMethod(asrMethod: AsrMethod) {
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(asrMethod = asrMethod)
            )
        )
    }

    fun updateCustomAngles(fajrAngle: Double, ishaAngle: Double) {
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(
                    customFajrAngle = fajrAngle.coerceIn(10.0, 24.0),
                    customIshaAngle = ishaAngle.coerceIn(10.0, 24.0)
                )
            )
        )
    }

    fun applyCityPreset(preset: CityPreset) {
        val isArabic = uiState.value.strings.isArabic
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(
                    prayerMode = PrayerMode.AUTO,
                    latitude = preset.latitude,
                    longitude = preset.longitude,
                    timezoneOffsetHours = preset.timezoneOffsetHours,
                    locationName = if (isArabic) preset.nameAr else preset.nameEn,
                    method = preset.recommendedMethod
                )
            )
        )
        emitMessage(uiState.value.strings.toastLocationUpdated)
    }

    fun applyManualCoordinates(latStr: String, lngStr: String, tzStr: String) {
        val lat = latStr.trim().toDoubleOrNull()
        val lng = lngStr.trim().toDoubleOrNull()
        val tz = tzStr.trim().toDoubleOrNull()
        if (lat == null || lng == null || tz == null || lat < -90.0 || lat > 90.0 || lng < -180.0 || lng > 180.0 || tz < -12.0 || tz > 14.0) {
            emitMessage(uiState.value.strings.toastInvalidCoords)
            return
        }
        val clampedLat = PrayerCalculator.clampLatitude(lat)
        val normLng = PrayerCalculator.normalizeLongitude(lng)
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(
                    latitude = clampedLat,
                    longitude = normLng,
                    timezoneOffsetHours = tz,
                    locationName = "${(clampedLat * 100).roundToInt() / 100.0}, ${(normLng * 100).roundToInt() / 100.0}"
                )
            )
        )
        emitMessage(uiState.value.strings.toastLocationUpdated)
    }

    @Suppress("MissingPermission")
    fun detectDeviceLocation() {
        val ctx = getApplication<Application>()
        val strings = uiState.value.strings
        val locationManager = ctx.getSystemService(Application.LOCATION_SERVICE) as? LocationManager
        if (locationManager == null) {
            emitMessage(strings.toastLocationUnavailable)
            return
        }

        val providers = listOf(
            LocationManager.NETWORK_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        var best: Location? = null
        for (provider in providers) {
            val loc = runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (best == null || loc.accuracy < best.accuracy)) {
                best = loc
            }
        }

        if (best == null) {
            emitMessage(strings.toastLocationUnavailable)
            return
        }

        val clampedLat = PrayerCalculator.clampLatitude(best.latitude)
        val normLng = PrayerCalculator.normalizeLongitude(best.longitude)
        val tz = DateUtils.defaultTimezoneOffsetHours()
        val label = if (strings.isArabic) {
            "الموقع الحالي (${String.format("%.2f", clampedLat)}، ${String.format("%.2f", normLng)})"
        } else {
            "GPS (${String.format("%.2f", clampedLat)}, ${String.format("%.2f", normLng)})"
        }
        val currentPrayer = uiState.value.settings.prayerSettings
        updateSettings(
            uiState.value.settings.copy(
                prayerSettings = currentPrayer.copy(
                    prayerMode = PrayerMode.AUTO,
                    latitude = clampedLat,
                    longitude = normLng,
                    timezoneOffsetHours = tz,
                    locationName = label
                )
            )
        )
        emitMessage(strings.toastLocationUpdated)
    }

    fun onLocationPermissionDenied() {
        emitMessage(uiState.value.strings.toastLocationDenied)
    }

    fun onNotificationPermissionDenied() {
        emitMessage(uiState.value.strings.toastReminderPermissionDenied)
    }

    fun updatePrayerReminder(enabled: Boolean, leadMinutes: Int = uiState.value.settings.prayerReminderLeadMinutes) {
        updateSettings(
            uiState.value.settings.copy(
                prayerReminderEnabled = enabled,
                prayerReminderLeadMinutes = leadMinutes
            )
        )
    }

    fun updateTaskReminder(enabled: Boolean, leadMinutes: Int = uiState.value.settings.taskReminderLeadMinutes) {
        updateSettings(
            uiState.value.settings.copy(
                taskReminderEnabled = enabled,
                taskReminderLeadMinutes = leadMinutes
            )
        )
    }

    private fun updateSettings(newSettings: AppSettings) {
        viewModelScope.launch {
            repository.saveSettings(newSettings)
            val activeWeek = DateUtils.weekStartIso(DateUtils.todayIso(), newSettings.weekStart)
            repository.saveWeekSnapshot(activeWeek, newSettings)
            reminderScheduler.rescheduleReminders(
                settings = newSettings,
                tasks = currentAllTasksCache,
                completedRecordIdsToday = currentRecordsCache[DateUtils.todayIso()].orEmpty(),
                strings = AppStrings.resolve(newSettings.languageMode)
            )
            refreshWidgets()
        }
    }

    suspend fun prepareBackupJson(): String {
        val json = repository.exportBackupJson()
        pendingBackupJson = json
        return json
    }

    fun clearPendingBackup(canceled: Boolean) {
        pendingBackupJson = null
        if (canceled) {
            emitMessage(uiState.value.strings.toastExportCanceled)
        } else {
            emitMessage(uiState.value.strings.toastExportSuccess)
        }
    }

    fun importBackupJson(json: String?) {
        val strings = uiState.value.strings
        if (json == null) {
            emitMessage(strings.toastImportCanceled)
            return
        }
        viewModelScope.launch {
            val ok = repository.importBackupJson(json)
            if (ok) {
                navState.value = NavSelectionState(
                    selectedDateIso = DateUtils.todayIso(),
                    viewWeekStartIso = null
                )
                refreshWidgets()
                emitMessage(strings.toastImportSuccess)
            } else {
                emitMessage(strings.toastImportFailed)
            }
        }
    }

    fun resetAllData() {
        viewModelScope.launch {
            val fresh = repository.resetAllData()
            val strings = AppStrings.resolve(fresh.languageMode)
            val seeded = fresh.copy(
                goalsInitialized = true,
                customGoals = AchievementEngine.defaultStarterGoals(strings.isArabic),
                oneTimePresetsInitialized = true,
                oneTimePresets = strings.defaultOneTimePresets()
            )
            repository.saveSettings(seeded)
            navState.value = NavSelectionState(
                selectedDateIso = DateUtils.todayIso(),
                viewWeekStartIso = DateUtils.weekStartIso(DateUtils.todayIso(), seeded.weekStart)
            )
            reminderScheduler.rescheduleReminders(seeded, emptyList(), emptySet(), strings)
            refreshWidgets()
            emitMessage(strings.toastResetDone)
        }
    }

    class Factory(private val application: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            val db = MeeqatDatabase.getInstance(application)
            val repo = MeeqatRepository(db.meeqatDao())
            val scheduler = ReminderScheduler(application)
            return MainViewModel(application, repo, scheduler) as T
        }
    }
}
