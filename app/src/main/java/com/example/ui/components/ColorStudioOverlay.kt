package com.example.ui.components

import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.ui.theme.AppZone
import com.example.ui.theme.BuiltInZonePresets
import com.example.ui.theme.QuickColorSwatches
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZonePalette
import com.example.ui.theme.toHexString

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ColorStudioOverlay(
    palette: ZonePalette,
    themeMode: ThemeMode,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onPresetSelected: (ZonePalette) -> Unit,
    onZoneColorChanged: (AppZone, Color) -> Unit,
    onReset: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var selectedZone by remember { mutableStateOf(AppZone.TOP_BAR) }
    val activeColor = palette.colorFor(selectedZone)

    Surface(
        color = palette.contentBg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.topBarBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("studio_close_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.close,
                        tint = palette.topBarFg
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.studioTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.topBarFg
                    )
                    Text(
                        text = strings.studioSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.topBarMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onReset,
                    modifier = Modifier.testTag("studio_reset_btn")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = strings.resetColors,
                        tint = palette.topBarFg
                    )
                }
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Live interactive miniature preview!
                LiveZonePreviewCard(
                    palette = palette,
                    selectedZone = selectedZone,
                    strings = strings,
                    onSelectZone = { selectedZone = it }
                )

                // Theme Mode (System / Light / Dark)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.themeModeTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.contentFg
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val modes = listOf(
                            ThemeMode.DARK to strings.themeDark,
                            ThemeMode.LIGHT to strings.themeLight,
                            ThemeMode.SYSTEM to strings.themeSystem
                        )
                        modes.forEach { (mode, label) ->
                            val selected = themeMode == mode
                            FilterChip(
                                selected = selected,
                                onClick = { onThemeModeSelected(mode) },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    labelColor = palette.contentFg
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_mode_${mode.key}")
                            )
                        }
                    }
                }

                // 1-Tap Material You phone wallpaper palette pull
                OutlinedButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val dyn = if (themeMode == ThemeMode.LIGHT) {
                                dynamicLightColorScheme(context)
                            } else {
                                dynamicDarkColorScheme(context)
                            }
                            onPresetSelected(
                                ZonePalette(
                                    topBarBg = dyn.surfaceContainerHigh,
                                    searchBg = dyn.surfaceContainer,
                                    contentBg = dyn.background,
                                    playerBg = dyn.primaryContainer,
                                    bottomBarBg = dyn.surfaceContainerHighest,
                                    accent = dyn.primary
                                )
                            )
                            Toast.makeText(context, strings.wallpaperColorsApplied, Toast.LENGTH_SHORT).show()
                        } else {
                            Toast.makeText(context, strings.wallpaperColorsUnsupported, Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("match_wallpaper_colors_btn")
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.useWallpaperColors, maxLines = 1)
                }

                // Ready-made zone presets
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.presetsTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.contentFg
                    )
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(BuiltInZonePresets) { preset ->
                            val (title, desc) = when (preset.id) {
                                "contrast" -> strings.presetContrastName to strings.presetContrastDesc
                                "midnight" -> strings.presetMidnightName to strings.presetMidnightDesc
                                "daylight" -> strings.presetDaylightName to strings.presetDaylightDesc
                                "neon" -> strings.presetNeonName to strings.presetNeonDesc
                                "vinyl" -> strings.presetVinylName to strings.presetVinylDesc
                                else -> strings.presetFrostName to strings.presetFrostDesc
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.contentCard,
                                modifier = Modifier
                                    .width(172.dp)
                                    .border(1.dp, palette.contentBorder, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { onPresetSelected(preset.palette) }
                                    .testTag("preset_${preset.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // Miniature 5-band swatch bar representing each zone
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(18.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .border(0.5.dp, Color.Gray.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                    ) {
                                        Box(Modifier.weight(1f).fillMaxSize().background(preset.palette.topBarBg))
                                        Box(Modifier.weight(1f).fillMaxSize().background(preset.palette.searchBg))
                                        Box(Modifier.weight(1f).fillMaxSize().background(preset.palette.contentBg))
                                        Box(Modifier.weight(1f).fillMaxSize().background(preset.palette.playerBg))
                                        Box(Modifier.weight(1f).fillMaxSize().background(preset.palette.bottomBarBg))
                                        Box(Modifier.weight(0.7f).fillMaxSize().background(preset.palette.accent))
                                    }
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.contentFg,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.contentMuted,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Per-zone selector chips
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.customZonesTitle,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.contentFg
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val zones = listOf(
                            AppZone.TOP_BAR to strings.zoneTopBar,
                            AppZone.SEARCH to strings.zoneSearch,
                            AppZone.CONTENT to strings.zoneContent,
                            AppZone.PLAYER to strings.zonePlayer,
                            AppZone.BOTTOM_BAR to strings.zoneBottomBar,
                            AppZone.ACCENT to strings.zoneAccent
                        )
                        zones.forEach { (zone, label) ->
                            val selected = selectedZone == zone
                            FilterChip(
                                selected = selected,
                                onClick = { selectedZone = zone },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(palette.colorFor(zone))
                                            .border(1.dp, palette.contentFg.copy(alpha = 0.25f), CircleShape)
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent.copy(alpha = 0.16f),
                                    selectedLabelColor = palette.contentFg,
                                    labelColor = palette.contentMuted
                                ),
                                modifier = Modifier.testTag("zone_chip_${zone.name.lowercase()}")
                            )
                        }
                    }
                }

                // Swatch Grid for selected zone
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.contentCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (selectedZone) {
                                    AppZone.TOP_BAR -> strings.zoneTopBar
                                    AppZone.SEARCH -> strings.zoneSearch
                                    AppZone.CONTENT -> strings.zoneContent
                                    AppZone.PLAYER -> strings.zonePlayer
                                    AppZone.BOTTOM_BAR -> strings.zoneBottomBar
                                    AppZone.ACCENT -> strings.zoneAccent
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.contentFg
                            )
                            Text(
                                text = activeColor.toHexString(),
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            QuickColorSwatches.forEach { swatch ->
                                val isSelected = swatch.toHexString() == activeColor.toHexString()
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(swatch)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) palette.accent else palette.contentBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { onZoneColorChanged(selectedZone, swatch) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = if (swatch.luminance() > 0.45f) Color.Black else Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Fine-grain RGB Sliders
                        ColorChannelSlider(
                            label = strings.red,
                            value = activeColor.red,
                            tint = Color(0xFFEF5350),
                            labelColor = palette.contentMuted,
                            onValueChange = { r ->
                                onZoneColorChanged(selectedZone, activeColor.copy(red = r))
                            }
                        )
                        ColorChannelSlider(
                            label = strings.green,
                            value = activeColor.green,
                            tint = Color(0xFF66BB6A),
                            labelColor = palette.contentMuted,
                            onValueChange = { g ->
                                onZoneColorChanged(selectedZone, activeColor.copy(green = g))
                            }
                        )
                        ColorChannelSlider(
                            label = strings.blue,
                            value = activeColor.blue,
                            tint = Color(0xFF42A5F5),
                            labelColor = palette.contentMuted,
                            onValueChange = { b ->
                                onZoneColorChanged(selectedZone, activeColor.copy(blue = b))
                            }
                        )
                    }
                }

                // Bottom actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onReset,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.resetColors, maxLines = 1, color = palette.contentFg)
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_done_btn")
                    ) {
                        Text(strings.save, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveZonePreviewCard(
    palette: ZonePalette,
    selectedZone: AppZone,
    strings: AppStrings,
    onSelectZone: (AppZone) -> Unit
) {
    val topBg by animateColorAsState(palette.topBarBg, tween(220), label = "top")
    val searchBg by animateColorAsState(palette.searchBg, tween(220), label = "search")
    val contentBg by animateColorAsState(palette.contentBg, tween(220), label = "content")
    val playerBg by animateColorAsState(palette.playerBg, tween(220), label = "player")
    val bottomBg by animateColorAsState(palette.bottomBarBg, tween(220), label = "bottom")
    val accent by animateColorAsState(palette.accent, tween(220), label = "accent")

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = strings.previewLabel,
            style = MaterialTheme.typography.labelSmall,
            color = palette.contentMuted
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .border(1.5.dp, palette.contentBorder, RoundedCornerShape(18.dp))
        ) {
            // Top Bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(topBg)
                    .border(if (selectedZone == AppZone.TOP_BAR) 2.dp else 0.dp, if (selectedZone == AppZone.TOP_BAR) accent else Color.Transparent)
                    .clickable { onSelectZone(AppZone.TOP_BAR) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("DALGA", style = MaterialTheme.typography.labelLarge, color = palette.topBarFg)
                Box(Modifier.size(10.dp).clip(CircleShape).background(accent))
            }
            // Search Zone preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(searchBg)
                    .border(if (selectedZone == AppZone.SEARCH) 2.dp else 0.dp, if (selectedZone == AppZone.SEARCH) accent else Color.Transparent)
                    .clickable { onSelectZone(AppZone.SEARCH) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = palette.searchMuted, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.searchPlaceholder, style = MaterialTheme.typography.bodySmall, color = palette.searchMuted, maxLines = 1)
            }
            // Content Zone preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(contentBg)
                    .border(if (selectedZone == AppZone.CONTENT) 2.dp else 0.dp, if (selectedZone == AppZone.CONTENT) accent else Color.Transparent)
                    .clickable { onSelectZone(AppZone.CONTENT) }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Box(Modifier.size(28.dp).clip(RoundedCornerShape(8.dp)).background(accent.copy(alpha = 0.25f)))
                    Column {
                        Box(Modifier.width(100.dp).height(8.dp).clip(RoundedCornerShape(4.dp)).background(palette.contentFg.copy(alpha = 0.7f)))
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.width(64.dp).height(6.dp).clip(RoundedCornerShape(4.dp)).background(palette.contentMuted.copy(alpha = 0.45f)))
                    }
                }
            }
            // Player Bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(playerBg)
                    .border(if (selectedZone == AppZone.PLAYER) 2.dp else 0.dp, if (selectedZone == AppZone.PLAYER) accent else Color.Transparent)
                    .clickable { onSelectZone(AppZone.PLAYER) }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.nowPlaying, style = MaterialTheme.typography.labelLarge, color = palette.playerFg)
                Box(Modifier.size(20.dp).clip(CircleShape).background(accent))
            }
            // Bottom Bar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bottomBg)
                    .border(if (selectedZone == AppZone.BOTTOM_BAR) 2.dp else 0.dp, if (selectedZone == AppZone.BOTTOM_BAR) accent else Color.Transparent)
                    .clickable { onSelectZone(AppZone.BOTTOM_BAR) }
                    .padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                repeat(5) { idx ->
                    Box(
                        modifier = Modifier
                            .size(width = if (idx == 0) 20.dp else 12.dp, height = 6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(if (idx == 0) accent else palette.bottomBarMuted.copy(alpha = 0.45f))
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorChannelSlider(
    label: String,
    value: Float,
    tint: Color,
    labelColor: Color,
    onValueChange: (Float) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = labelColor,
            modifier = Modifier.width(56.dp)
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = 0f..1f,
            colors = SliderDefaults.colors(
                thumbColor = tint,
                activeTrackColor = tint,
                inactiveTrackColor = tint.copy(alpha = 0.22f)
            ),
            modifier = Modifier.weight(1f)
        )
        Text(
            text = (value * 255).toInt().toString(),
            style = MaterialTheme.typography.labelMedium,
            color = labelColor,
            modifier = Modifier.width(30.dp)
        )
    }
}
