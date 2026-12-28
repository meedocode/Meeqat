package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.domain.CityPreset
import com.example.domain.DateUtils
import com.example.domain.PrayerCalculator
import com.example.model.AsrMethod
import com.example.model.CalculationMethod
import com.example.model.LanguageMode
import com.example.model.PrayerKey
import com.example.model.PrayerMode
import com.example.model.ThemeMode
import com.example.model.WeekStartDay
import com.example.ui.MeeqatUiState
import com.example.ui.theme.AccentPaletteHexes
import com.example.ui.theme.parseHexColor

@Composable
fun SettingsScreen(
    state: MeeqatUiState,
    onUpdateLanguage: (LanguageMode) -> Unit,
    onUpdateTheme: (ThemeMode) -> Unit,
    onUpdateAccentColor: (String) -> Unit,
    onUpdateWeekStart: (WeekStartDay) -> Unit,
    onUpdateTimeFormat: (Boolean) -> Unit,
    onDetectLocation: () -> Unit,
    onSelectCityPreset: (CityPreset) -> Unit,
    onApplyManualCoords: (lat: String, lng: String, tz: String) -> Unit,
    onUpdatePrayerMode: (PrayerMode) -> Unit,
    onUpdateManualPrayerTime: (PrayerKey, String) -> Unit,
    onUpdateCalcMethod: (CalculationMethod) -> Unit,
    onUpdateAsrMethod: (AsrMethod) -> Unit,
    onUpdateCustomAngles: (fajr: Double, isha: Double) -> Unit,
    onUpdatePrayerReminder: (enabled: Boolean, leadMinutes: Int) -> Unit,
    onUpdateTaskReminder: (enabled: Boolean, leadMinutes: Int) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onResetAllData: () -> Unit,
    onShowMessage: (String) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val strings = state.strings
    val settings = state.settings
    val prayerSettings = settings.prayerSettings

    var latInput by remember(prayerSettings.latitude) {
        mutableStateOf(prayerSettings.latitude.toString())
    }
    var lngInput by remember(prayerSettings.longitude) {
        mutableStateOf(prayerSettings.longitude.toString())
    }
    var tzInput by remember(prayerSettings.timezoneOffsetHours) {
        mutableStateOf(prayerSettings.timezoneOffsetHours.toString())
    }
    var customFajrInput by remember(prayerSettings.customFajrAngle) {
        mutableStateOf(prayerSettings.customFajrAngle.toString())
    }
    var customIshaInput by remember(prayerSettings.customIshaAngle) {
        mutableStateOf(prayerSettings.customIshaAngle.toString())
    }
    var showResetConfirm by remember { mutableStateOf(false) }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 0. AI (Smart Goal Coach) — Personal Gemini API Key
            GeminiApiKeyCard(
                isArabic = strings.isArabic,
                onShowMessage = onShowMessage
            )

            // 1. Language & Appearance
            SettingsSectionCard(title = strings.settingsAppearanceTitle) {
                Text(strings.settingsLanguage, style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_selector")
                ) {
                    val langs = listOf(
                        LanguageMode.SYSTEM to strings.langSystem,
                        LanguageMode.ARABIC to strings.langArabic,
                        LanguageMode.ENGLISH to strings.langEnglish
                    )
                    langs.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = settings.languageMode == mode,
                            onClick = { onUpdateLanguage(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, langs.size),
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Text(strings.settingsTheme, style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_selector")
                ) {
                    val themes = listOf(
                        ThemeMode.SYSTEM to strings.themeSystem,
                        ThemeMode.LIGHT to strings.themeLight,
                        ThemeMode.DARK to strings.themeDark
                    )
                    themes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = settings.themeMode == mode,
                            onClick = { onUpdateTheme(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, themes.size),
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                Text(strings.accentColorLabel, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AccentPaletteHexes.forEachIndexed { idx, hex ->
                        val isSelected = settings.accentColorHex.equals(hex, ignoreCase = true)
                        val swatchColor = parseHexColor(hex)
                        val checkColor = if (swatchColor.luminance() > 0.5f) Color.Black else Color.White
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .clickable(role = Role.RadioButton) { onUpdateAccentColor(hex) }
                                .semantics {
                                    contentDescription = "${strings.accentColorLabel} $hex"
                                }
                                .testTag("accent_swatch_$idx")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .then(
                                        if (isSelected) {
                                            Modifier.border(
                                                width = 2.5.dp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                shape = CircleShape
                                            )
                                        } else {
                                            Modifier
                                        }
                                    )
                            ) {
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = checkColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Calendar & Timeline
            SettingsSectionCard(title = strings.settingsCalendarTitle) {
                Text(strings.weekStartLabel, style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("week_start_selector")
                ) {
                    val weekStarts = listOf(
                        WeekStartDay.SATURDAY,
                        WeekStartDay.SUNDAY,
                        WeekStartDay.MONDAY
                    )
                    weekStarts.forEachIndexed { idx, day ->
                        SegmentedButton(
                            selected = settings.weekStart == day,
                            onClick = { onUpdateWeekStart(day) },
                            shape = SegmentedButtonDefaults.itemShape(idx, weekStarts.size),
                            label = { Text(strings.weekStartName(day), maxLines = 1) }
                        )
                    }
                }

                Text(strings.timeFormatLabel, style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("time_format_selector")
                ) {
                    val formats = listOf(
                        false to strings.format24h,
                        true to strings.format12h
                    )
                    formats.forEachIndexed { idx, (use12h, label) ->
                        SegmentedButton(
                            selected = settings.use12HourFormat == use12h,
                            onClick = { onUpdateTimeFormat(use12h) },
                            shape = SegmentedButtonDefaults.itemShape(idx, formats.size),
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }

            // 3. Location & Coordinates
            SettingsSectionCard(title = strings.settingsLocationTitle) {
                Button(
                    onClick = onDetectLocation,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("detect_gps_button")
                ) {
                    Icon(Icons.Rounded.MyLocation, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(strings.detectGpsButton)
                }

                Text(strings.cityPresetsLabel, style = MaterialTheme.typography.labelLarge)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PrayerCalculator.cityPresets.forEach { preset ->
                        val label = if (strings.isArabic) preset.nameAr else preset.nameEn
                        FilterChip(
                            selected = prayerSettings.locationName == label,
                            onClick = { onSelectCityPreset(preset) },
                            label = { Text(label) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = latInput,
                        onValueChange = { latInput = it },
                        label = { Text(strings.latitudeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = lngInput,
                        onValueChange = { lngInput = it },
                        label = { Text(strings.longitudeLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = tzInput,
                        onValueChange = { tzInput = it },
                        label = { Text(strings.timezoneLabel) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(0.9f)
                    )
                }

                OutlinedButton(
                    onClick = { onApplyManualCoords(latInput, lngInput, tzInput) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(strings.applyCoordsButton)
                }
            }

            // 4. Prayer Times (Auto vs Manual, Method, Custom Angles & Asr)
            SettingsSectionCard(title = strings.settingsPrayerCalcTitle) {
                Text(strings.prayerModeLabel, style = MaterialTheme.typography.labelLarge)
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("prayer_mode_selector")
                ) {
                    val modes = listOf(
                        PrayerMode.AUTO to strings.prayerModeAuto,
                        PrayerMode.MANUAL to strings.prayerModeManual
                    )
                    modes.forEachIndexed { idx, (mode, label) ->
                        SegmentedButton(
                            selected = prayerSettings.prayerMode == mode,
                            onClick = { onUpdatePrayerMode(mode) },
                            shape = SegmentedButtonDefaults.itemShape(idx, modes.size),
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }

                if (prayerSettings.prayerMode == PrayerMode.AUTO) {
                    Text(strings.calcMethodLabel, style = MaterialTheme.typography.labelLarge)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        CalculationMethod.entries.forEach { method ->
                            FilterChip(
                                selected = prayerSettings.method == method,
                                onClick = { onUpdateCalcMethod(method) },
                                label = { Text(strings.methodName(method)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("calc_method_${method.name.lowercase()}")
                            )
                        }
                    }

                    if (prayerSettings.method == CalculationMethod.CUSTOM) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = customFajrInput,
                                onValueChange = {
                                    customFajrInput = it
                                    val f = it.toDoubleOrNull()
                                    val i = customIshaInput.toDoubleOrNull() ?: prayerSettings.customIshaAngle
                                    if (f != null) onUpdateCustomAngles(f, i)
                                },
                                label = { Text(strings.fajrAngleLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("fajr_angle_input")
                            )
                            OutlinedTextField(
                                value = customIshaInput,
                                onValueChange = {
                                    customIshaInput = it
                                    val i = it.toDoubleOrNull()
                                    val f = customFajrInput.toDoubleOrNull() ?: prayerSettings.customFajrAngle
                                    if (i != null) onUpdateCustomAngles(f, i)
                                },
                                label = { Text(strings.ishaAngleLabel) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("isha_angle_input")
                            )
                        }
                    }

                    Text(strings.asrMethodLabel, style = MaterialTheme.typography.labelLarge)
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("asr_method_selector")
                    ) {
                        val asrMethods = listOf(
                            AsrMethod.SHAFI to strings.asrShafi,
                            AsrMethod.HANAFI to strings.asrHanafi
                        )
                        asrMethods.forEachIndexed { idx, (method, label) ->
                            SegmentedButton(
                                selected = prayerSettings.asrMethod == method,
                                onClick = { onUpdateAsrMethod(method) },
                                shape = SegmentedButtonDefaults.itemShape(idx, asrMethods.size),
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.manualPrayersHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val pairs = PrayerKey.entries.chunked(2)
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        pairs.forEach { rowKeys ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowKeys.forEach { key ->
                                    val savedValue = prayerSettings.manualPrayerTimes.timeStringFor(key)
                                    var fieldText by remember(key, savedValue) {
                                        mutableStateOf(savedValue)
                                    }
                                    val isValid = DateUtils.parseHhMmToMinutes(fieldText) != null
                                    OutlinedTextField(
                                        value = fieldText,
                                        onValueChange = { next ->
                                            fieldText = next
                                            if (DateUtils.parseHhMmToMinutes(next) != null) {
                                                onUpdateManualPrayerTime(key, next)
                                            }
                                        },
                                        label = { Text(strings.prayerName(key)) },
                                        placeholder = { Text("HH:mm") },
                                        isError = !isValid,
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("manual_prayer_${key.name.lowercase()}")
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Reminders & Notifications
            SettingsSectionCard(title = strings.settingsRemindersTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.prayerRemindersToggle, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.prayerReminderEnabled,
                        onCheckedChange = { enabled ->
                            onUpdatePrayerReminder(enabled, settings.prayerReminderLeadMinutes)
                        }
                    )
                }
                if (settings.prayerReminderEnabled) {
                    LeadTimeSelector(
                        label = strings.leadTimeLabel,
                        selectedMinutes = settings.prayerReminderLeadMinutes,
                        minuteUnit = strings.minutesShort,
                        onSelect = { lead -> onUpdatePrayerReminder(true, lead) }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.taskRemindersToggle, style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = settings.taskReminderEnabled,
                        onCheckedChange = { enabled ->
                            onUpdateTaskReminder(enabled, settings.taskReminderLeadMinutes)
                        }
                    )
                }
                if (settings.taskReminderEnabled) {
                    LeadTimeSelector(
                        label = strings.leadTimeLabel,
                        selectedMinutes = settings.taskReminderLeadMinutes,
                        minuteUnit = strings.minutesShort,
                        onSelect = { lead -> onUpdateTaskReminder(true, lead) }
                    )
                }
            }

            // 6. JSON Backup & Reset
            SettingsSectionCard(title = strings.settingsBackupTitle) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("export_json_button")
                    ) {
                        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.exportJsonButton, maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("import_json_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(strings.importJsonButton, maxLines = 1)
                    }
                }

                Button(
                    onClick = { showResetConfirm = true },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reset_data_button")
                ) {
                    Icon(Icons.Rounded.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(strings.resetDataButton)
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(strings.resetConfirmTitle) },
            text = { Text(strings.resetConfirmBody) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetAllData()
                    }
                ) {
                    Text(strings.confirm, color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.22f),
                RoundedCornerShape(20.dp)
            )
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            content()
        }
    }
}

@Composable
private fun LeadTimeSelector(
    label: String,
    selectedMinutes: Int,
    minuteUnit: String,
    onSelect: (Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(0, 5, 10, 15, 30).forEach { mins ->
                FilterChip(
                    selected = selectedMinutes == mins,
                    onClick = { onSelect(mins) },
                    label = { Text("$mins$minuteUnit") }
                )
            }
        }
    }
}
