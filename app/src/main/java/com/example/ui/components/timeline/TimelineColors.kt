package com.example.ui.components.timeline

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.parseHexColor

/**
 * Opaque high-contrast Timeline color palette matching the Meeqat dual-track visual design:
 * - Matte charcoal canvas in dark mode (warm crisp alabaster in light mode).
 * - Solid opaque emerald for Track 1 (PRAYER_LINKED) — never glassy/transparent.
 * - Solid opaque purple for Track 2 (FIXED) — never glassy/transparent.
 * - Crisp gold pin heads, subtle dashed marker lines, and Edit Mode highlight.
 */
@Immutable
data class TimelinePalette(
    val isDark: Boolean,
    val cardBackground: Color,
    val cardBorder: Color,
    val gridBandBackground: Color,
    val axisBackground: Color,
    val gridLine: Color,
    val gridLineMajor: Color,
    val trackDivider: Color,
    val infoStripBackground: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val mutedText: Color,
    val prayerTrackFill: Color,
    val prayerTrackCompletedFill: Color,
    val prayerTrackBorder: Color,
    val prayerRailFill: Color,
    val prayerRailBorder: Color,
    val prayerRailText: Color,
    val prayerTrackDot: Color,
    val fixedTrackFill: Color,
    val fixedTrackCompletedFill: Color,
    val fixedTrackBorder: Color,
    val fixedRailFill: Color,
    val fixedRailBorder: Color,
    val fixedRailText: Color,
    val fixedTrackDot: Color,
    val prayerPinGold: Color,
    val prayerPinGoldDark: Color,
    val prayerPinLine: Color,
    val prayerPinInnerBg: Color,
    val editModeAccent: Color,
    val editModeBg: Color,
    val editModeBorder: Color,
    val nowLine: Color,
    val toolbarSurface: Color,
    val toolbarChipBg: Color,
    val toolbarChipBorder: Color,
    val toolbarActiveBg: Color,
    val toolbarActiveBorder: Color,
    val toolbarActiveText: Color
)

private val DarkTimelinePalette = TimelinePalette(
    isDark = true,
    cardBackground = Color(0xFF14161D),
    cardBorder = Color(0xFF282C38),
    gridBandBackground = Color(0xFF191C24),
    axisBackground = Color(0xFF111319),
    gridLine = Color(0xFF252936),
    gridLineMajor = Color(0xFF333849),
    trackDivider = Color(0xFF2E3342),
    infoStripBackground = Color(0xFF111319),
    primaryText = Color(0xFFF2F4F8),
    secondaryText = Color(0xFFCDD3DE),
    mutedText = Color(0xFF8E96A6),
    // Track 1: Solid opaque deep emerald
    prayerTrackFill = Color(0xFF135547),
    prayerTrackCompletedFill = Color(0xFF0E3B31),
    prayerTrackBorder = Color(0xFF2DB18E),
    prayerRailFill = Color(0xFF0D3D33),
    prayerRailBorder = Color(0xFF1F8066),
    prayerRailText = Color(0xFFE9F7F3),
    prayerTrackDot = Color(0xFF26B893),
    // Track 2: Solid opaque deep purple
    fixedTrackFill = Color(0xFF4F2E75),
    fixedTrackCompletedFill = Color(0xFF35204F),
    fixedTrackBorder = Color(0xFFA678E8),
    fixedRailFill = Color(0xFF3D225E),
    fixedRailBorder = Color(0xFF7D54BA),
    fixedRailText = Color(0xFFF2ECFA),
    fixedTrackDot = Color(0xFFA06CE6),
    // Gold prayer markers & edit accent
    prayerPinGold = Color(0xFFEEC155),
    prayerPinGoldDark = Color(0xFFC49228),
    prayerPinLine = Color(0xFFEEC155),
    prayerPinInnerBg = Color(0xFF161820),
    editModeAccent = Color(0xFFEEC155),
    editModeBg = Color(0xFF3B2E12),
    editModeBorder = Color(0xFFEEC155),
    nowLine = Color(0xFFEF6C6C),
    toolbarSurface = Color(0xFF161922),
    toolbarChipBg = Color(0xFF1E222E),
    toolbarChipBorder = Color(0xFF313748),
    toolbarActiveBg = Color(0xFF4B3712),
    toolbarActiveBorder = Color(0xFFEEC155),
    toolbarActiveText = Color(0xFFFFE18A)
)

private val LightTimelinePalette = TimelinePalette(
    isDark = false,
    cardBackground = Color(0xFFF8F7F3),
    cardBorder = Color(0xFFD5CFC3),
    gridBandBackground = Color(0xFFF2EFE8),
    axisBackground = Color(0xFFE8E3D9),
    gridLine = Color(0xFFDBD5C9),
    gridLineMajor = Color(0xFFC6BEB0),
    trackDivider = Color(0xFFC2B9A9),
    infoStripBackground = Color(0xFFECE8DF),
    primaryText = Color(0xFFFFFFFF),
    secondaryText = Color(0xFFECEFF3),
    mutedText = Color(0xFF555E58),
    // Track 1: Solid opaque emerald
    prayerTrackFill = Color(0xFF126955),
    prayerTrackCompletedFill = Color(0xFF3C7B6C),
    prayerTrackBorder = Color(0xFF0A4739),
    prayerRailFill = Color(0xFF0E5343),
    prayerRailBorder = Color(0xFF0A3D31),
    prayerRailText = Color(0xFFFFFFFF),
    prayerTrackDot = Color(0xFF126955),
    // Track 2: Solid opaque purple
    fixedTrackFill = Color(0xFF5E398A),
    fixedTrackCompletedFill = Color(0xFF775C97),
    fixedTrackBorder = Color(0xFF412363),
    fixedRailFill = Color(0xFF4D2B75),
    fixedRailBorder = Color(0xFF361C54),
    fixedRailText = Color(0xFFFFFFFF),
    fixedTrackDot = Color(0xFF5E398A),
    // Gold prayer markers & edit accent
    prayerPinGold = Color(0xFFC98C12),
    prayerPinGoldDark = Color(0xFF9E6B06),
    prayerPinLine = Color(0xFFC98C12),
    prayerPinInnerBg = Color(0xFFFFFBF2),
    editModeAccent = Color(0xFFB57A0C),
    editModeBg = Color(0xFFFFF0C7),
    editModeBorder = Color(0xFFC98C12),
    nowLine = Color(0xFFC93B3B),
    toolbarSurface = Color(0xFFF1EDE4),
    toolbarChipBg = Color(0xFFFFFFFF),
    toolbarChipBorder = Color(0xFFD2CBBF),
    toolbarActiveBg = Color(0xFF59400F),
    toolbarActiveBorder = Color(0xFFB57A0C),
    toolbarActiveText = Color(0xFFFFEEBD)
)

@Composable
fun rememberTimelinePalette(): TimelinePalette {
    val isDark = MaterialTheme.colorScheme.background.luminance() < 0.4f ||
        (MaterialTheme.colorScheme.surface.luminance() < 0.4f && isSystemInDarkTheme())
    return if (isDark) DarkTimelinePalette else LightTimelinePalette
}

data class ResolvedOpaqueTaskColors(
    val fill: Color,
    val border: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val iconTint: Color,
    val badgeBg: Color
)

/**
 * Resolves 100% opaque high-contrast task box colors.
 * Always keeps Track 1 visually anchored to deep emerald and Track 2 to deep purple,
 * while subtly blending custom user hex colors when provided (NEVER translucent alpha!).
 */
fun resolveOpaqueTaskColors(
    palette: TimelinePalette,
    isPrayerLinked: Boolean,
    customHex: String,
    isCompleted: Boolean,
    isDragging: Boolean,
    isSplitOuter: Boolean
): ResolvedOpaqueTaskColors {
    val baseFill = if (isPrayerLinked) {
        if (isCompleted) palette.prayerTrackCompletedFill else palette.prayerTrackFill
    } else {
        if (isCompleted) palette.fixedTrackCompletedFill else palette.fixedTrackFill
    }
    val baseBorder = if (isPrayerLinked) palette.prayerTrackBorder else palette.fixedTrackBorder

    // Blend custom user swatch subtly while staying strictly 100% opaque and track-consistent
    val custom = parseHexColor(customHex, baseFill)
    val isDefaultTrackColor = isPrayerLinked && (customHex.equals("#0F5E4B", ignoreCase = true)) ||
        (!isPrayerLinked && customHex.equals("#7B4BAF", ignoreCase = true))

    val solidFill = when {
        isDefaultTrackColor -> baseFill
        palette.isDark -> lerp(baseFill, lerp(custom, Color(0xFF101319), 0.35f), 0.32f)
        else -> lerp(baseFill, lerp(custom, Color(0xFF181C20), 0.15f), 0.28f)
    }.copy(alpha = 1f)

    val finalFill = when {
        isDragging -> lerp(solidFill, if (palette.isDark) Color.White else Color.Black, 0.14f).copy(alpha = 1f)
        isCompleted -> lerp(solidFill, palette.cardBackground, if (palette.isDark) 0.26f else 0.18f).copy(alpha = 1f)
        else -> solidFill
    }

    val finalBorder = when {
        isDragging -> palette.editModeAccent
        isSplitOuter -> lerp(baseBorder, Color.White, 0.18f)
        isCompleted -> lerp(baseBorder, finalFill, 0.35f)
        else -> baseBorder
    }

    val textPrimary = if (isCompleted) {
        Color(0xFFD2D8E2)
    } else {
        Color(0xFFF6F8FB)
    }
    val textSecondary = if (isCompleted) {
        Color(0xFFADB6C6)
    } else {
        Color(0xFFD9E1EA)
    }

    return ResolvedOpaqueTaskColors(
        fill = finalFill,
        border = finalBorder,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        iconTint = if (isCompleted) Color(0xFFCFD6E0) else Color(0xFFF4F7FA),
        badgeBg = lerp(finalFill, Color.Black, 0.28f).copy(alpha = 1f)
    )
}
