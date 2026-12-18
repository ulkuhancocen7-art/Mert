package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.AppStrings
import com.example.data.AiTrackSuggestion
import com.example.ui.AiUiState
import com.example.ui.components.MetadataBadge
import com.example.ui.theme.LocalZonePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AiDjScreen(
    aiState: AiUiState,
    historyCount: Int,
    offlineMode: Boolean,
    strings: AppStrings,
    onGenerate: (String, String) -> Unit,
    onFindSuggestion: (AiTrackSuggestion) -> Unit
) {
    val palette = LocalZonePalette.current
    var selectedMood by remember(strings.aiMoods) { mutableStateOf(strings.aiMoods.first()) }
    var extraNote by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.contentBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Atmospheric AI Header Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(168.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                Image(
                    painter = painterResource(R.drawable.img_ai_aurora),
                    contentDescription = strings.aiTitle,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0x55000000), Color(0xCC0A0B10))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFF2EE6D6),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.aiTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (historyCount > 0) "${strings.aiSubtitle} • ${strings.aiBasedOnHistory}" else strings.aiSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        // Mood selector + optional vibe note
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = palette.contentCard,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = strings.aiMoodLabel,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        color = palette.contentFg
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        strings.aiMoods.forEach { mood ->
                            FilterChip(
                                selected = selectedMood == mood,
                                onClick = { selectedMood = mood },
                                label = { Text(mood, maxLines = 1) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = palette.accent,
                                    selectedLabelColor = palette.onAccent,
                                    labelColor = palette.contentFg
                                )
                            )
                        }
                    }
                    OutlinedTextField(
                        value = extraNote,
                        onValueChange = { extraNote = it },
                        placeholder = { Text(strings.aiPromptHint) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("ai_prompt_input")
                    )
                    Button(
                        onClick = { onGenerate(selectedMood, extraNote) },
                        enabled = !offlineMode && aiState !is AiUiState.Loading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.accent,
                            contentColor = palette.onAccent
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("ai_generate_btn")
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (offlineMode) strings.aiOfflineWarning else strings.aiGenerateButton,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // State content
        when (aiState) {
            is AiUiState.Idle -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.aiEmptyTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.contentFg,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = strings.aiEmptyBody,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.contentMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            is AiUiState.Loading -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                        Text(
                            text = strings.aiGenerating,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.contentMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            is AiUiState.Error -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.aiErrorTitle,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = aiState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.contentFg
                            )
                        }
                    }
                }
            }
            is AiUiState.Success -> {
                if (aiState.curatorNote.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.accent.copy(alpha = 0.12f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = aiState.curatorNote,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                                color = palette.contentFg,
                                modifier = Modifier.padding(14.dp)
                            )
                        }
                    }
                }
                itemsIndexed(aiState.tracks) { idx, suggestion ->
                    AnimatedVisibility(
                        visible = true,
                        enter = fadeIn() + slideInVertically { (idx + 1) * 16 }
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = palette.contentCard,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = suggestion.title,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.contentFg
                                        )
                                        Text(
                                            text = suggestion.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = palette.accent
                                        )
                                    }
                                    MetadataBadge(
                                        text = suggestion.genre,
                                        bg = palette.contentFg.copy(alpha = 0.08f),
                                        fg = palette.contentFg
                                    )
                                }
                                if (suggestion.reason.isNotBlank()) {
                                    Text(
                                        text = suggestion.reason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.contentMuted
                                    )
                                }
                                Button(
                                    onClick = { onFindSuggestion(suggestion) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = palette.accent,
                                        contentColor = palette.onAccent
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Icon(Icons.Rounded.Search, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.aiFindAndDownload, maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(90.dp)) }
    }
}
