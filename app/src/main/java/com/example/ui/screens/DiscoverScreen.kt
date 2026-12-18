package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Smartphone
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.PlayerState
import com.example.core.AppLanguage
import com.example.core.AppStrings
import com.example.data.Track
import com.example.ui.CatalogUiState
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.LocalZonePalette

@Composable
fun DiscoverScreen(
    discoverState: CatalogUiState,
    selectedGenre: String,
    downloadedIds: Set<String>,
    downloadProgress: Map<String, Float>,
    playerState: PlayerState,
    offlineMode: Boolean,
    ownerName: String,
    strings: AppStrings,
    onSelectGenre: (String) -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onOpenColorStudio: () -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenSettings: () -> Unit,
    onGoToSearch: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalZonePalette.current
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }

    val genres = remember(strings.lang) {
        if (strings.lang == AppLanguage.TR) {
            listOf("Türkçe Pop", "Anadolu Rock", "Türkçe Rap", "Indie", "Lo-Fi", "Elektronik", "Akustik")
        } else {
            listOf("Pop", "Rock", "Hip Hop", "Indie", "Lo-Fi", "Electronic", "Acoustic")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.contentBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (ownerName.isNotBlank()) {
            item {
                Text(
                    text = "${strings.greetingPrefix}, $ownerName",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.contentFg
                )
            }
        }
        // Offline indicator banner
        if (offlineMode) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = palette.accent.copy(alpha = 0.14f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudOff,
                            contentDescription = strings.offlineMode,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.offlineBanner,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.contentFg
                        )
                    }
                }
            }
        }

        // Hero Studio Card with generated artwork
        item {
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn() + slideInVertically { it / 4 }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .clickable(onClick = onGoToSearch)
                        .testTag("hero_banner_card")
                ) {
                    Image(
                        painter = painterResource(R.drawable.img_hero_studio),
                        contentDescription = strings.heroTitle,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xE60A0B10),
                                        Color(0x990A0B10),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = strings.heroTitle,
                                style = MaterialTheme.typography.headlineMedium,
                                color = Color.White
                            )
                            Text(
                                text = strings.heroSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.80f),
                                modifier = Modifier.fillMaxWidth(0.75f)
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = palette.accent,
                                onClick = onGoToSearch
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = palette.onAccent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.exploreNow,
                                        style = MaterialTheme.typography.labelLarge,
                                        color = palette.onAccent
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Quick studio launchers (Zone Colors + Equalizer)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.contentCard,
                    onClick = onOpenColorStudio,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
                        .testTag("home_open_color_studio")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Palette, contentDescription = strings.colorStudio, tint = palette.accent)
                        }
                        Text(
                            text = strings.openColorStudio,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.contentFg,
                            maxLines = 1
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = palette.contentCard,
                    onClick = onOpenEqualizer,
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
                        .testTag("home_open_eq")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.accent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Equalizer, contentDescription = strings.equalizer, tint = palette.accent)
                        }
                        Text(
                            text = strings.openEqualizer,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.contentFg,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Direct "My Phone & Settings" entry banner right on the home screen
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = palette.contentCard,
                onClick = onOpenSettings,
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
                    .testTag("home_open_settings")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(palette.accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Smartphone,
                            contentDescription = strings.myDeviceTitle,
                            tint = palette.accent
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${strings.navProfile} • ${strings.myDeviceTitle}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.contentFg,
                            maxLines = 1
                        )
                        Text(
                            text = strings.myDeviceSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.contentMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Quick genres selector
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.quickGenres,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.contentFg
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(genres) { genre ->
                        val selected = genre == selectedGenre
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectGenre(genre) },
                            label = { Text(genre, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = palette.accent,
                                selectedLabelColor = palette.onAccent,
                                labelColor = palette.contentFg
                            )
                        )
                    }
                }
            }
        }

        // Catalog honest note
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.contentCard)
                    .border(1.dp, palette.contentBorder, RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = palette.contentMuted,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = strings.catalogNotice,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.contentMuted
                )
            }
        }

        // Track listing header
        item {
            Text(
                text = strings.trendingNow,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.contentFg
            )
        }

        when (discoverState) {
            is CatalogUiState.Loading -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = palette.accent)
                        Text(strings.loadingTracks, color = palette.contentMuted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            is CatalogUiState.Error -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(strings.networkError, color = palette.contentFg, style = MaterialTheme.typography.bodyMedium)
                        Button(
                            onClick = onRetry,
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
                if (discoverState.tracks.isEmpty()) {
                    item {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = strings.emptyDownloadsTitle,
                                style = MaterialTheme.typography.titleSmall,
                                color = palette.contentFg
                            )
                            Text(
                                text = strings.emptyDownloadsBody,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.contentMuted
                            )
                        }
                    }
                } else {
                    itemsIndexed(
                        items = discoverState.tracks,
                        key = { _, item -> item.id }
                    ) { _, track ->
                        TrackRowCard(
                            track = track,
                            isCurrent = playerState.currentTrack?.id == track.id,
                            isPlaying = playerState.isPlaying && playerState.currentTrack?.id == track.id,
                            isDownloaded = downloadedIds.contains(track.id),
                            downloadProgress = downloadProgress[track.id],
                            strings = strings,
                            onPlayClick = { onPlayTrack(track, discoverState.tracks) },
                            onDownloadClick = { onDownloadTrack(track) }
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(90.dp)) }
    }
}
