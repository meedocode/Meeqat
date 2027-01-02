package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.ThemeMode
import com.example.ui.GoalsDestination
import com.example.ui.GoalsViewModel
import com.example.ui.MainTab
import com.example.ui.MainViewModel
import com.example.ui.screens.ScheduleScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.goals.GoalsScreen
import com.example.ui.theme.MeeqatTheme
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    companion object {
        const val EXTRA_OPEN_TAB = "com.example.EXTRA_OPEN_TAB"
    }

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    private val goalsViewModel: GoalsViewModel by viewModels {
        GoalsViewModel.Factory(application)
    }

    private val requestedTabFlow = MutableStateFlow<MainTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedTabFlow.value = parseRequestedTab(intent)
        enableEdgeToEdge()
        setContent {
            val requestedTab by requestedTabFlow.collectAsStateWithLifecycle()
            MeeqatAppRoot(
                viewModel = viewModel,
                goalsViewModel = goalsViewModel,
                requestedTab = requestedTab,
                onConsumeRequestedTab = { requestedTabFlow.value = null },
                onSyncSystemBars = { isDark ->
                    enableEdgeToEdge(
                        statusBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        },
                        navigationBarStyle = if (isDark) {
                            SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                        } else {
                            SystemBarStyle.light(
                                android.graphics.Color.TRANSPARENT,
                                android.graphics.Color.TRANSPARENT
                            )
                        }
                    )
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        parseRequestedTab(intent)?.let { tab ->
            requestedTabFlow.value = tab
        }
    }

    private fun parseRequestedTab(intent: Intent?): MainTab? {
        val raw = intent?.getStringExtra(EXTRA_OPEN_TAB) ?: return null
        return MainTab.entries.firstOrNull { it.name == raw }
    }
}

@Composable
private fun MeeqatAppRoot(
    viewModel: MainViewModel,
    goalsViewModel: GoalsViewModel,
    requestedTab: MainTab?,
    onConsumeRequestedTab: () -> Unit,
    onSyncSystemBars: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val goalsState by goalsViewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    var activeTab by rememberSaveable { mutableStateOf(MainTab.SCHEDULE) }
    val hideNavChrome = activeTab == MainTab.GOALS &&
        goalsState.destination !is GoalsDestination.Home

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            activeTab = requestedTab
            onConsumeRequestedTab()
        }
    }

    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (state.settings.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    LaunchedEffect(effectiveDark) {
        onSyncSystemBars(effectiveDark)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarFlow.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val canUndo by viewModel.canUndo.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        viewModel.undoEventFlow.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = event.undoLabel
            )
            if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                viewModel.undoLastTaskChange()
            }
        }
    }

    // Back button returns from sub-tabs to Schedule screen
    BackHandler(enabled = activeTab != MainTab.SCHEDULE) {
        activeTab = MainTab.SCHEDULE
    }

    // Runtime permission launcher for Location
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            viewModel.detectDeviceLocation()
        } else {
            viewModel.onLocationPermissionDenied()
        }
    }

    // Runtime permission launcher for Post Notifications (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.onNotificationPermissionDenied()
        }
    }

    // SAF JSON Backup Export Launcher
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        val json = viewModel.pendingBackupJson
        if (uri != null && json != null) {
            val wrote = runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(json.toByteArray(Charsets.UTF_8))
                }
                true
            }.getOrDefault(false)
            viewModel.clearPendingBackup(canceled = !wrote)
        } else {
            viewModel.clearPendingBackup(canceled = true)
        }
    }

    // SAF JSON Backup Import Launcher
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) {
            viewModel.importBackupJson(null)
        } else {
            val json = runCatching {
                context.contentResolver.openInputStream(uri)?.use { input ->
                    input.bufferedReader(Charsets.UTF_8).readText()
                }
            }.getOrNull()
            viewModel.importBackupJson(json ?: "")
        }
    }

    fun requestLocationOrDetect() {
        val hasCoarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasCoarse) {
            viewModel.detectDeviceLocation()
        } else {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
        }
    }

    fun ensureNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    MeeqatTheme(
        themeMode = state.settings.themeMode,
        isArabic = state.strings.isArabic,
        accentColorHex = state.settings.accentColorHex
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.systemBars,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                bottomBar = {
                    if (!useNavRail && !hideNavChrome) {
                        Column {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                            )
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface,
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                MainTab.entries.forEach { tab ->
                                    val selected = activeTab == tab
                                    val label = when (tab) {
                                        MainTab.SCHEDULE -> state.strings.navSchedule
                                        MainTab.GOALS -> if (state.strings.isArabic) "أهدافي" else "Goals"
                                        MainTab.STATS -> state.strings.navStats
                                        MainTab.SETTINGS -> state.strings.navSettings
                                    }
                                    val icon = when (tab) {
                                        MainTab.SCHEDULE -> if (selected) Icons.Filled.CalendarToday else Icons.Outlined.CalendarToday
                                        MainTab.GOALS -> if (selected) Icons.Filled.Flag else Icons.Outlined.Flag
                                        MainTab.STATS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
                                        MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                                    }
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activeTab = tab },
                                        icon = {
                                            if (tab == MainTab.STATS && state.achievements.newlyUnlocked.isNotEmpty()) {
                                                BadgedBox(badge = { Badge() }) {
                                                    Icon(icon, contentDescription = label)
                                                }
                                            } else {
                                                Icon(icon, contentDescription = label)
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = label,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .consumeWindowInsets(innerPadding)
                ) {
                    if (useNavRail && !hideNavChrome) {
                        NavigationRail {
                            MainTab.entries.forEach { tab ->
                                val selected = activeTab == tab
                                val label = when (tab) {
                                    MainTab.SCHEDULE -> state.strings.navSchedule
                                    MainTab.GOALS -> if (state.strings.isArabic) "أهدافي" else "Goals"
                                    MainTab.STATS -> state.strings.navStats
                                    MainTab.SETTINGS -> state.strings.navSettings
                                }
                                val icon = when (tab) {
                                    MainTab.SCHEDULE -> if (selected) Icons.Filled.CalendarToday else Icons.Outlined.CalendarToday
                                    MainTab.GOALS -> if (selected) Icons.Filled.Flag else Icons.Outlined.Flag
                                    MainTab.STATS -> if (selected) Icons.Filled.BarChart else Icons.Outlined.BarChart
                                    MainTab.SETTINGS -> if (selected) Icons.Filled.Settings else Icons.Outlined.Settings
                                }
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { activeTab = tab },
                                    icon = {
                                        if (tab == MainTab.STATS && state.achievements.newlyUnlocked.isNotEmpty()) {
                                            BadgedBox(badge = { Badge() }) {
                                                Icon(icon, contentDescription = label)
                                            }
                                        } else {
                                            Icon(icon, contentDescription = label)
                                        }
                                    },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                                )
                            }
                        }
                    }

                    when (activeTab) {
                        MainTab.SCHEDULE -> ScheduleScreen(
                            state = state,
                            canUndo = canUndo,
                            onSelectDate = viewModel::selectDate,
                            onPrevWeek = { viewModel.shiftWeek(-1) },
                            onNextWeek = { viewModel.shiftWeek(1) },
                            onJumpToday = viewModel::jumpToToday,
                            onTogglePrayer = { prayer ->
                                viewModel.togglePrayerCompleted(state.selectedDateIso, prayer)
                            },
                            onToggleTaskComplete = { taskId ->
                                viewModel.toggleTaskCompletion(taskId, state.selectedDateIso)
                            },
                            onSaveTask = viewModel::saveTask,
                            onCommitFixedDrag = viewModel::commitFixedTaskDrag,
                            onCommitPrayerDrag = viewModel::commitPrayerLinkedTaskDrag,
                            onUndoLastChange = viewModel::undoLastTaskChange,
                            onSetScheduleViewMode = viewModel::updateScheduleViewMode,
                            onSetTimelineOrientation = viewModel::updateTimelineOrientation,
                            onSetTimelineFitMode = viewModel::updateTimelineFitMode,
                            onSetTimelineZoomPercent = viewModel::updateTimelineZoomPercent,
                            onSetTimelineSnapMinutes = viewModel::updateTimelineSnapMinutes,
                            onSetTimelineRange = viewModel::updateTimelineRange,
                            onDuplicateTask = viewModel::duplicateTask,
                            onDeleteTask = viewModel::deleteTask,
                            onMoveUntimed = viewModel::moveUntimedTask,
                            onToggleOneTimePreset = viewModel::toggleOneTimePresetForDate,
                            onAddOneTimePreset = viewModel::addOneTimePreset,
                            onDeleteOneTimePreset = viewModel::deleteOneTimePreset,
                            onOpenLocationSettings = { activeTab = MainTab.SETTINGS },
                            modifier = Modifier.weight(1f)
                        )

                        MainTab.GOALS -> GoalsScreen(
                            viewModel = goalsViewModel,
                            isArabic = state.strings.isArabic,
                            onShowMessage = { msg ->
                                scope.launch { snackbarHostState.showSnackbar(msg) }
                            },
                            modifier = Modifier.weight(1f)
                        )

                        MainTab.STATS -> StatsScreen(
                            state = state,
                            onSetTimeframe = viewModel::setStatsTimeframe,
                            onShiftPeriod = viewModel::shiftStatsPeriod,
                            onSelectYearMonth = viewModel::selectStatsYearMonth,
                            onToggleTaskForDate = viewModel::toggleTaskCompletion,
                            onTogglePrayerForDate = viewModel::togglePrayerCompleted,
                            onOpenDateInSchedule = { dateIso ->
                                viewModel.selectDate(dateIso)
                                activeTab = MainTab.SCHEDULE
                            },
                            onSaveGoal = viewModel::saveGoal,
                            onDeleteGoal = viewModel::deleteGoal,
                            onAcknowledgeAll = viewModel::acknowledgeAllNewlyUnlocked,
                            modifier = Modifier.weight(1f)
                        )

                        MainTab.SETTINGS -> SettingsScreen(
                            state = state,
                            onUpdateLanguage = viewModel::updateLanguage,
                            onUpdateTheme = viewModel::updateTheme,
                            onUpdateAccentColor = viewModel::updateAccentColor,
                            onUpdateWeekStart = viewModel::updateWeekStart,
                            onUpdateTimeFormat = viewModel::updateTimeFormat,
                            onDetectLocation = ::requestLocationOrDetect,
                            onSelectCityPreset = viewModel::applyCityPreset,
                            onApplyManualCoords = viewModel::applyManualCoordinates,
                            onUpdatePrayerMode = viewModel::updatePrayerMode,
                            onUpdateManualPrayerTime = viewModel::updateManualPrayerTime,
                            onUpdateCalcMethod = viewModel::updateCalculationMethod,
                            onUpdateAsrMethod = viewModel::updateAsrMethod,
                            onUpdateCustomAngles = viewModel::updateCustomAngles,
                            onUpdatePrayerReminder = { enabled, lead ->
                                if (enabled) ensureNotificationPermissionIfNeeded()
                                viewModel.updatePrayerReminder(enabled, lead)
                            },
                            onUpdateTaskReminder = { enabled, lead ->
                                if (enabled) ensureNotificationPermissionIfNeeded()
                                viewModel.updateTaskReminder(enabled, lead)
                            },
                            onExportBackup = {
                                scope.launch {
                                    viewModel.prepareBackupJson()
                                    exportLauncher.launch("meeqat-backup-${state.todayIso}.json")
                                }
                            },
                            onImportBackup = {
                                importLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
                            },
                            onResetAllData = viewModel::resetAllData,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
