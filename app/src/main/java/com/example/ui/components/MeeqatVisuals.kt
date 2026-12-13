package com.example.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material.icons.rounded.Work
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.model.PrayerKey
import com.example.model.TaskCategory
import com.example.ui.theme.AsrAccent
import com.example.ui.theme.CategoryFamilyColor
import com.example.ui.theme.CategoryHealthColor
import com.example.ui.theme.CategoryPersonalColor
import com.example.ui.theme.CategoryStudyColor
import com.example.ui.theme.CategoryWorkColor
import com.example.ui.theme.CategoryWorshipColor
import com.example.ui.theme.DhuhrAccent
import com.example.ui.theme.FajrAccent
import com.example.ui.theme.IshaAccent
import com.example.ui.theme.MaghribAccent
import com.example.ui.theme.SunriseAccent

fun prayerColor(key: PrayerKey): Color = when (key) {
    PrayerKey.FAJR -> FajrAccent
    PrayerKey.SUNRISE -> SunriseAccent
    PrayerKey.DHUHR -> DhuhrAccent
    PrayerKey.ASR -> AsrAccent
    PrayerKey.MAGHRIB -> MaghribAccent
    PrayerKey.ISHA -> IshaAccent
}

fun prayerIcon(key: PrayerKey): ImageVector = when (key) {
    PrayerKey.FAJR -> Icons.Rounded.WbTwilight
    PrayerKey.SUNRISE -> Icons.Rounded.WbSunny
    PrayerKey.DHUHR -> Icons.Rounded.WbSunny
    PrayerKey.ASR -> Icons.Rounded.WbSunny
    PrayerKey.MAGHRIB -> Icons.Rounded.NightsStay
    PrayerKey.ISHA -> Icons.Rounded.Bedtime
}

fun categoryColor(category: TaskCategory): Color = when (category) {
    TaskCategory.WORSHIP -> CategoryWorshipColor
    TaskCategory.WORK -> CategoryWorkColor
    TaskCategory.STUDY -> CategoryStudyColor
    TaskCategory.HEALTH -> CategoryHealthColor
    TaskCategory.FAMILY -> CategoryFamilyColor
    TaskCategory.PERSONAL -> CategoryPersonalColor
}

fun categoryIcon(category: TaskCategory): ImageVector = when (category) {
    TaskCategory.WORSHIP -> Icons.Rounded.AutoAwesome
    TaskCategory.WORK -> Icons.Rounded.Work
    TaskCategory.STUDY -> Icons.Rounded.MenuBook
    TaskCategory.HEALTH -> Icons.Rounded.Favorite
    TaskCategory.FAMILY -> Icons.Rounded.CheckCircle
    TaskCategory.PERSONAL -> Icons.Rounded.Person
}
