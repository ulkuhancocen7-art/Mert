package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Clear
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.SuggestionChipDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.Track
import com.example.ui.CatalogUiState
import com.example.ui.components.MetadataBadge
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.LocalZonePalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    query: String,
    searchState: CatalogUiState,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    playerState: PlayerState,
    strings: AppStrings,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onImportLocalAudio: (Uri) -> Unit
) {
    val palette = LocalZonePalette.current
    val keyboard = LocalSoftwareKeyboardController.current

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportLocalAudio(uri)
    }

    val popularQueries = if (strings.lang == AppLanguage.TR) {
        listOf("Tarkan", "Mabel Matiz", "Sezen Aksu", "Duman", "Daft Punk", "The Weeknd")
    } else {
        listOf("Daft Punk", "The Weeknd", "Coldplay", "Radiohead", "Billie Eilish", "Tame Impala")
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.contentBg)
    ) {
        // Independently colorable Search Zone! (e.g., Black Search Area over White Content/Player)
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(palette.searchBg)
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.searchHintTitle,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.searchFg
                )
                MetadataBadge(
                    text = strings.autoMetadataBadge,
                    bg = palette.accent.copy(alpha = 0.22f),
                    fg = palette.accent
                )
            }
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                placeholder = {
                    Text(
                        text = strings.searchPlaceholder,
                        color = palette.searchMuted,
                        maxLines = 1
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = strings.navSearch, tint = palette.accent)
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = {
                            onQueryChange("")
                            onSearch("")
                        }) {
                            Icon(Icons.Rounded.Clear, contentDescription = strings.cancel, tint = palette.searchMuted)
                        }
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    keyboard?.hide()
                    onSearch(query)
                }),
                shape = RoundedCornerShape(16.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = palette.searchFg,
                    unfocusedTextColor = palette.searchFg,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.searchFg.copy(alpha = 0.24f),
                    cursorColor = palette.accent,
                    focusedContainerColor = palette.searchFg.copy(alpha = 0.06f),
                    unfocusedContainerColor = palette.searchFg.copy(alpha = 0.05f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("search_input_field")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        keyboard?.hide()
                        onSearch(query)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("search_submit_btn")
                ) {
                    Icon(Icons.Rounded.Search, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.navSearch, maxLines = 1)
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.searchFg.copy(alpha = 0.12f),
                    onClick = { audioPicker.launch(arrayOf("audio/*")) },
                    modifier = Modifier.testTag("import_local_audio_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AudioFile,
                            contentDescription = strings.importAudioFile,
                            tint = palette.searchFg,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.importedBadge,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.searchFg,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Results zone
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            when (searchState) {
                is CatalogUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 48.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = palette.accent)
                                Text(strings.loadingTracks, color = palette.contentMuted)
                            }
                        }
                    }
                }
                is CatalogUiState.Error -> {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(strings.networkError, color = palette.contentFg, textAlign = TextAlign.Center)
                            Button(
                                onClick = { onSearch(query) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.accent,
                                    contentColor = palette.onAccent
                                )
                            ) {
                                Text(strings.retry)
                            }
                        }
                    }
                }
                is CatalogUiState.Success -> {
                    if (searchState.tracks.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (query.isNotBlank()) {
                                    Text(
                                        text = strings.searchNoResults,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.contentMuted
                                    )
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(18.dp),
                                        color = palette.contentCard,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(16.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.AutoAwesome,
                                                contentDescription = null,
                                                tint = palette.accent,
                                                modifier = Modifier.size(28.dp)
                                            )
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = strings.searchHintTitle,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.contentFg
                                                )
                                                Text(
                                                    text = strings.searchHintBody,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = palette.contentMuted
                                                )
                                            }
                                        }
                                    }
                                }
                                Text(
                                    text = strings.searchSuggestions,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.contentFg
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    popularQueries.forEach { term ->
                                        SuggestionChip(
                                            onClick = {
                                                onQueryChange(term)
                                                onSearch(term)
                                            },
                                            label = { Text(term) },
                                            colors = SuggestionChipDefaults.suggestionChipColors(
                                                containerColor = palette.contentCard,
                                                labelColor = palette.contentFg
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(searchState.tracks, key = { it.id }) { track ->
                            TrackRowCard(
                                track = track,
                                isCurrent = playerState.currentTrack?.id == track.id,
                                isPlaying = playerState.isPlaying && playerState.currentTrack?.id == track.id,
                                isDownloaded = downloadedIds.contains(track.id),
                                downloadProgress = downloadProgress[track.id],
                                strings = strings,
                                onPlayClick = { onPlayTrack(track, searchState.tracks) },
                                onDownloadClick = { onDownloadTrack(track) }
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(90.dp)) }
        }
    }
}
