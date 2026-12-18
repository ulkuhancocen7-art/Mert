package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.data.BuiltInEqPresets
import com.example.data.EqPreset
import com.example.ui.theme.LocalZonePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EqualizerOverlay(
    enabled: Boolean,
    activePreset: String,
    bands: List<Int>,
    bassBoost: Int,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectPreset: (EqPreset) -> Unit,
    onBandChange: (Int, Int) -> Unit,
    onBassBoostChange: (Int) -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LocalZonePalette.current

    Surface(
        color = palette.contentBg,
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars)
            .navigationBarsPadding()
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header matching topBarBg zone
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(palette.topBarBg)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("eq_close_btn")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = strings.close, tint = palette.topBarFg)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.eqTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.topBarFg
                    )
                    Text(
                        text = strings.eqSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.topBarMuted
                    )
                }
                Switch(
                    checked = enabled,
                    onCheckedChange = onToggleEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = palette.onAccent,
                        checkedTrackColor = palette.accent
                    ),
                    modifier = Modifier.testTag("eq_enable_switch")
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                // Live animated Frequency Response Curve
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.contentCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
                ) {
                    val animatedBands = bands.mapIndexed { idx, value ->
                        animateFloatAsState(
                            targetValue = if (enabled) value.toFloat() else 0f,
                            animationSpec = spring(stiffness = 280f),
                            label = "eq_band_$idx"
                        ).value
                    }
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp, vertical = 20.dp)
                    ) {
                        val midY = size.height / 2f
                        // Center 0dB reference line
                        drawLine(
                            color = palette.contentMuted.copy(alpha = 0.25f),
                            start = Offset(0f, midY),
                            end = Offset(size.width, midY),
                            strokeWidth = 2f
                        )
                        val stepX = if (animatedBands.size > 1) size.width / (animatedBands.size - 1) else size.width
                        val points = animatedBands.mapIndexed { i, v ->
                            val y = midY - (v / 100f) * (size.height * 0.44f)
                            Offset(i * stepX, y)
                        }
                        val curvePath = Path().apply {
                            if (points.isNotEmpty()) {
                                moveTo(points.first().x, points.first().y)
                                for (i in 0 until points.lastIndex) {
                                    val p0 = points[i]
                                    val p1 = points[i + 1]
                                    val cx = (p0.x + p1.x) / 2f
                                    cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                                }
                            }
                        }
                        val fillPath = Path().apply {
                            addPath(curvePath)
                            lineTo(size.width, size.height)
                            lineTo(0f, size.height)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    palette.accent.copy(alpha = if (enabled) 0.28f else 0.08f),
                                    palette.accent.copy(alpha = 0.0f)
                                )
                            )
                        )
                        drawPath(
                            path = curvePath,
                            color = if (enabled) palette.accent else palette.contentMuted.copy(alpha = 0.45f),
                            style = Stroke(width = 6f, cap = StrokeCap.Round)
                        )
                        points.forEach { pt ->
                            drawCircle(
                                color = if (enabled) palette.accent else palette.contentMuted,
                                radius = 9f,
                                center = pt
                            )
                        }
                    }
                }

                // Preset Chips
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.eqPresets,
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.contentFg
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        BuiltInEqPresets.forEach { preset ->
                            val selected = activePreset == preset.name
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectPreset(preset) },
                                label = { Text(preset.name, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    labelColor = palette.contentFg
                                ),
                                modifier = Modifier.testTag("eq_preset_${preset.name.lowercase().replace(" ", "_")}")
                            )
                        }
                    }
                }

                // 5-Band Sliders
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.contentCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        bands.forEachIndexed { idx, value ->
                            val label = strings.eqBandLabels.getOrElse(idx) { "${idx + 1}" }
                            val dbLabel = String.format("%+.1f dB", (value / 100f) * 15f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = palette.contentFg,
                                    modifier = Modifier.width(56.dp)
                                )
                                Slider(
                                    value = value.toFloat(),
                                    onValueChange = { onBandChange(idx, it.toInt()) },
                                    valueRange = -100f..100f,
                                    enabled = enabled,
                                    colors = SliderDefaults.colors(
                                        thumbColor = palette.accent,
                                        activeTrackColor = palette.accent,
                                        inactiveTrackColor = palette.contentBorder
                                    ),
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = dbLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = palette.contentMuted,
                                    modifier = Modifier.width(54.dp)
                                )
                            }
                        }
                    }
                }

                // Bass Boost
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = palette.contentCard,
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.bassBoost,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.contentFg
                            )
                            Text(
                                text = "$bassBoost%",
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.accent
                            )
                        }
                        Spacer(Modifier.height(4.dp))
                        Slider(
                            value = bassBoost.toFloat(),
                            onValueChange = { onBassBoostChange(it.toInt()) },
                            valueRange = 0f..100f,
                            enabled = enabled,
                            colors = SliderDefaults.colors(
                                thumbColor = palette.accent,
                                activeTrackColor = palette.accent,
                                inactiveTrackColor = palette.contentBorder
                            ),
                            modifier = Modifier.testTag("eq_bass_slider")
                        )
                    }
                }

                Text(
                    text = strings.eqSessionNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.contentMuted
                )
            }
        }
    }
}
