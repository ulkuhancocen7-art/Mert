package com.example.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String): ThemeMode =
            entries.firstOrNull { it.key == key } ?: DARK
    }
}

enum class AppZone {
    TOP_BAR,
    SEARCH,
    CONTENT,
    PLAYER,
    BOTTOM_BAR,
    ACCENT
}

@Immutable
data class ZonePalette(
    val topBarBg: Color,
    val searchBg: Color,
    val contentBg: Color,
    val playerBg: Color,
    val bottomBarBg: Color,
    val accent: Color
) {
    val topBarFg: Color get() = contrastForeground(topBarBg)
    val topBarMuted: Color get() = topBarFg.copy(alpha = 0.65f)
    val searchFg: Color get() = contrastForeground(searchBg)
    val searchMuted: Color get() = searchFg.copy(alpha = 0.60f)
    val contentFg: Color get() = contrastForeground(contentBg)
    val contentMuted: Color get() = contentFg.copy(alpha = 0.64f)
    val contentCard: Color get() = elevateSurface(contentBg)
    val contentBorder: Color get() = contentFg.copy(alpha = if (contentBg.luminance() > 0.45f) 0.10f else 0.12f)
    val playerFg: Color get() = contrastForeground(playerBg)
    val playerMuted: Color get() = playerFg.copy(alpha = 0.64f)
    val bottomBarFg: Color get() = contrastForeground(bottomBarBg)
    val bottomBarMuted: Color get() = bottomBarFg.copy(alpha = 0.56f)
    val onAccent: Color get() = contrastForeground(accent)

    fun colorFor(zone: AppZone): Color = when (zone) {
        AppZone.TOP_BAR -> topBarBg
        AppZone.SEARCH -> searchBg
        AppZone.CONTENT -> contentBg
        AppZone.PLAYER -> playerBg
        AppZone.BOTTOM_BAR -> bottomBarBg
        AppZone.ACCENT -> accent
    }

    fun withZoneColor(zone: AppZone, color: Color): ZonePalette = when (zone) {
        AppZone.TOP_BAR -> copy(topBarBg = color)
        AppZone.SEARCH -> copy(searchBg = color)
        AppZone.CONTENT -> copy(contentBg = color)
        AppZone.PLAYER -> copy(playerBg = color)
        AppZone.BOTTOM_BAR -> copy(bottomBarBg = color)
        AppZone.ACCENT -> copy(accent = color)
    }

    companion object {
        // Default signature look: Black top & search, crisp white player & bottom bar, coral accent!
        val ContrastBlackWhite = ZonePalette(
            topBarBg = Color(0xFF0C0D12),
            searchBg = Color(0xFF14161E),
            contentBg = Color(0xFFF3F4F8),
            playerBg = Color(0xFFFFFFFF),
            bottomBarBg = Color(0xFFFFFFFF),
            accent = Color(0xFFFF5A36)
        )

        val MidnightStudio = ZonePalette(
            topBarBg = Color(0xFF0A0B10),
            searchBg = Color(0xFF151824),
            contentBg = Color(0xFF10121A),
            playerBg = Color(0xFF181B28),
            bottomBarBg = Color(0xFF0A0B10),
            accent = Color(0xFF2EE6D6)
        )

        val DaylightMinimal = ZonePalette(
            topBarBg = Color(0xFFFFFFFF),
            searchBg = Color(0xFFEEF0F5),
            contentBg = Color(0xFFF8F9FC),
            playerBg = Color(0xFFFFFFFF),
            bottomBarBg = Color(0xFFFFFFFF),
            accent = Color(0xFFFF5A36)
        )

        val DualToneNeon = ZonePalette(
            topBarBg = Color(0xFF0E1630),
            searchBg = Color(0xFF162247),
            contentBg = Color(0xFFF2F5FA),
            playerBg = Color(0xFFFFFFFF),
            bottomBarBg = Color(0xFF0E1630),
            accent = Color(0xFF00C896)
        )

        val AmberVinyl = ZonePalette(
            topBarBg = Color(0xFF1B1411),
            searchBg = Color(0xFF2B201B),
            contentBg = Color(0xFFFBF6EE),
            playerBg = Color(0xFFFFFCF7),
            bottomBarBg = Color(0xFF1B1411),
            accent = Color(0xFFD98A00)
        )

        val InvertedFrost = ZonePalette(
            topBarBg = Color(0xFFFFFFFF),
            searchBg = Color(0xFFF1F2F6),
            contentBg = Color(0xFFF7F8FB),
            playerBg = Color(0xFF0F1117),
            bottomBarBg = Color(0xFF0B0C11),
            accent = Color(0xFF6366F1)
        )
    }
}

data class ZonePreset(
    val id: String,
    val palette: ZonePalette
)

val BuiltInZonePresets = listOf(
    ZonePreset("contrast", ZonePalette.ContrastBlackWhite),
    ZonePreset("midnight", ZonePalette.MidnightStudio),
    ZonePreset("daylight", ZonePalette.DaylightMinimal),
    ZonePreset("neon", ZonePalette.DualToneNeon),
    ZonePreset("vinyl", ZonePalette.AmberVinyl),
    ZonePreset("frost", ZonePalette.InvertedFrost)
)

val QuickColorSwatches: List<Color> = listOf(
    Color(0xFF0C0D12), // Obsidian Black
    Color(0xFF1E2029), // Charcoal
    Color(0xFF0E1630), // Deep Navy
    Color(0xFF1B1411), // Espresso
    Color(0xFF1A2A27), // Forest Ink
    Color(0xFF2D1635), // Plum Night
    Color(0xFFFFFFFF), // Pure White
    Color(0xFFF3F4F8), // Mist Gray
    Color(0xFFFBF6EE), // Warm Ivory
    Color(0xFFE8EEF7), // Ice Slate
    Color(0xFFFF5A36), // Electric Coral
    Color(0xFF2EE6D6), // Cyan Pulse
    Color(0xFF6366F1), // Royal Indigo
    Color(0xFFD98A00), // Amber Gold
    Color(0xFF00C896), // Emerald Mint
    Color(0xFFE91E63)  // Rose Neon
)

fun contrastForeground(background: Color): Color {
    return if (background.luminance() > 0.45f) {
        Color(0xFF111318)
    } else {
        Color(0xFFF8F9FC)
    }
}

fun elevateSurface(background: Color): Color {
    return if (background.luminance() > 0.45f) {
        // Light canvas -> pure white cards
        if (background.red > 0.97f && background.green > 0.97f && background.blue > 0.97f) {
            Color(0xFFEEEEF3)
        } else {
            Color(0xFFFFFFFF)
        }
    } else {
        // Dark canvas -> subtle elevated slate
        Color(
            red = (background.red + 0.06f).coerceAtMost(1f),
            green = (background.green + 0.06f).coerceAtMost(1f),
            blue = (background.blue + 0.08f).coerceAtMost(1f),
            alpha = 1f
        )
    }
}

fun Color.toHexString(): String {
    val r = (red * 255).toInt().coerceIn(0, 255)
    val g = (green * 255).toInt().coerceIn(0, 255)
    val b = (blue * 255).toInt().coerceIn(0, 255)
    return String.format("#%02X%02X%02X", r, g, b)
}

val LocalZonePalette = staticCompositionLocalOf { ZonePalette.ContrastBlackWhite }
