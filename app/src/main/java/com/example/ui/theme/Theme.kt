package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.model.ThemeMode

val AccentPaletteHexes: List<String> = listOf(
    "#0F5E4B", // Sacred Emerald (Default)
    "#5368D8", // Legacy Indigo
    "#1B6CA8", // Deep Sapphire
    "#7B4BAF", // Royal Plum
    "#B37618", // Warm Gold
    "#B84A39"  // Terracotta
)

val TaskColorSwatchesHexes: List<String> = listOf(
    "#0F5E4B",
    "#5368D8",
    "#2B6CB0",
    "#7B4BAF",
    "#2F855A",
    "#C05621",
    "#B84A39",
    "#4A5568"
)

fun parseHexColor(hex: String, fallback: Color = EmeraldPrimaryLight): Color {
    return runCatching {
        val cleaned = hex.trim().removePrefix("#")
        val value = cleaned.toLong(16)
        when (cleaned.length) {
            6 -> Color((0xFF000000L or value).toInt())
            8 -> Color(value.toInt())
            else -> fallback
        }
    }.getOrDefault(fallback)
}

val MeeqatShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MeeqatTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    isArabic: Boolean = false,
    accentColorHex: String = "#0F5E4B",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val baseAccent = parseHexColor(accentColorHex, EmeraldPrimaryLight)

    val colorScheme = if (darkTheme) {
        val primaryDark = lerp(baseAccent, Color.White, 0.35f)
        val primaryContainerDark = lerp(baseAccent, Color.Black, 0.45f)
        darkColorScheme(
            primary = primaryDark,
            onPrimary = Color(0xFF041C15),
            primaryContainer = primaryContainerDark,
            onPrimaryContainer = Color(0xFFEAF7F2),
            secondary = GoldSecondaryDark,
            onSecondary = OnGoldDark,
            secondaryContainer = GoldContainerDark,
            onSecondaryContainer = OnGoldContainerDark,
            tertiary = SlateTertiaryDark,
            onTertiary = OnSlateDark,
            tertiaryContainer = SlateContainerDark,
            onTertiaryContainer = OnSlateContainerDark,
            background = BackgroundDark,
            onBackground = OnBackgroundDark,
            surface = SurfaceDark,
            onSurface = OnBackgroundDark,
            surfaceVariant = SurfaceVariantDark,
            onSurfaceVariant = OnSurfaceVariantDark,
            surfaceContainer = SurfaceContainerDark,
            outline = OutlineDark,
            error = ErrorDark
        )
    } else {
        val primaryContainerLight = lerp(baseAccent, Color.White, 0.84f)
        val onPrimaryContainerLight = lerp(baseAccent, Color.Black, 0.55f)
        lightColorScheme(
            primary = baseAccent,
            onPrimary = Color.White,
            primaryContainer = primaryContainerLight,
            onPrimaryContainer = onPrimaryContainerLight,
            secondary = GoldSecondaryLight,
            onSecondary = OnGoldLight,
            secondaryContainer = GoldContainerLight,
            onSecondaryContainer = OnGoldContainerLight,
            tertiary = SlateTertiaryLight,
            onTertiary = OnSlateLight,
            tertiaryContainer = SlateContainerLight,
            onTertiaryContainer = OnSlateContainerLight,
            background = BackgroundLight,
            onBackground = OnBackgroundLight,
            surface = SurfaceLight,
            onSurface = OnBackgroundLight,
            surfaceVariant = SurfaceVariantLight,
            onSurfaceVariant = OnSurfaceVariantLight,
            surfaceContainer = SurfaceContainerLight,
            outline = OutlineLight,
            error = ErrorLight
        )
    }

    val layoutDirection = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildMeeqatTypography(isArabic),
            shapes = MeeqatShapes,
            content = content
        )
    }
}
