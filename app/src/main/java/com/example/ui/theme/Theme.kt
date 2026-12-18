package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.dp

private val DalgaShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun DalgaTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    zonePalette: ZonePalette = ZonePalette.ContrastBlackWhite,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDarkScheme = when (themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDarkScheme || zonePalette.contentBg.luminance() < 0.35f) {
        darkColorScheme(
            primary = zonePalette.accent,
            onPrimary = zonePalette.onAccent,
            secondary = CyanPulse,
            onSecondary = Obsidian,
            background = zonePalette.contentBg,
            onBackground = zonePalette.contentFg,
            surface = zonePalette.contentCard,
            onSurface = zonePalette.contentFg,
            surfaceVariant = elevateSurface(zonePalette.contentCard),
            onSurfaceVariant = zonePalette.contentMuted,
            error = SoftError,
            outline = zonePalette.contentBorder
        )
    } else {
        lightColorScheme(
            primary = zonePalette.accent,
            onPrimary = zonePalette.onAccent,
            secondary = IndigoAccent,
            onSecondary = PureWhite,
            background = zonePalette.contentBg,
            onBackground = zonePalette.contentFg,
            surface = zonePalette.contentCard,
            onSurface = zonePalette.contentFg,
            surfaceVariant = elevateSurface(zonePalette.contentCard),
            onSurfaceVariant = zonePalette.contentMuted,
            error = SoftError,
            outline = zonePalette.contentBorder
        )
    }

    CompositionLocalProvider(LocalZonePalette provides zonePalette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = DalgaTypography,
            shapes = DalgaShapes,
            content = content
        )
    }
}
