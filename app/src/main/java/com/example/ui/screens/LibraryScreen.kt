package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.core.AppStrings
import com.example.data.Track
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackEntity
import com.example.ui.components.TrackRowCard
import com.example.ui.theme.LocalZonePalette

@Composable
fun LibraryScreen(
    downloadedTracks: List<Track>,
    playlists: List<PlaylistEntity>,
    playlistLinks: List<PlaylistTrackEntity>,
    storageUsedMb: Float,
    playerState: PlayerState,
    strings: AppStrings,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onDeleteTrack: (Track) -> Unit,
    onExportTrack: (Track, Uri) -> Unit,
    onCreatePlaylist: (String) -> Unit,
    onDeletePlaylist: (Long) -> Unit,
    onAddTrackToPlaylist: (Long, String) -> Unit
) {
    val palette = LocalZonePalette.current
    var activeSubTab by remember { mutableIntStateOf(0) } // 0 = Downloads, 1 = Playlists
    var trackForActions by remember { mutableStateOf<Track?>(null) }
    var trackToExport by remember { mutableStateOf<Track?>(null) }
    var showCreatePlaylist by remember { mutableStateOf(false) }
    var newPlaylistName by remember { mutableStateOf("") }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mp4")
    ) { uri ->
        val pending = trackToExport
        trackToExport = null
        if (uri != null && pending != null) {
            onExportTrack(pending, uri)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.contentBg),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.libraryTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        color = palette.contentFg
                    )
                    Text(
                        text = "${downloadedTracks.size} ${strings.songs} • ${String.format("%.1f", storageUsedMb)} ${strings.mb}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.contentMuted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = palette.accent,
                    onClick = { showCreatePlaylist = true },
                    modifier = Modifier.testTag("new_playlist_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = strings.newPlaylist, tint = palette.onAccent, modifier = Modifier.size(18.dp))
                        Text(strings.newPlaylist, style = MaterialTheme.typography.labelLarge, color = palette.onAccent)
                    }
                }
            }
        }

        // Sub-tabs
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = activeSubTab == 0,
                    onClick = { activeSubTab = 0 },
                    leadingIcon = { Icon(Icons.Outlined.DownloadDone, null, modifier = Modifier.size(18.dp)) },
                    label = { Text(strings.tabDownloads) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.onAccent,
                        selectedLeadingIconColor = palette.onAccent,
                        labelColor = palette.contentFg
                    )
                )
                FilterChip(
                    selected = activeSubTab == 1,
                    onClick = { activeSubTab = 1 },
                    leadingIcon = { Icon(Icons.Outlined.QueueMusic, null, modifier = Modifier.size(18.dp)) },
                    label = { Text(strings.tabPlaylists) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = palette.accent,
                        selectedLabelColor = palette.onAccent,
                        selectedLeadingIconColor = palette.onAccent,
                        labelColor = palette.contentFg
                    )
                )
            }
        }

        if (activeSubTab == 0) {
            if (downloadedTracks.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        icon = { Icon(Icons.Outlined.DownloadDone, null, tint = palette.accent, modifier = Modifier.size(40.dp)) },
                        title = strings.emptyDownloadsTitle,
                        body = strings.emptyDownloadsBody
                    )
                }
            } else {
                items(downloadedTracks, key = { it.id }) { track ->
                    TrackRowCard(
                        track = track,
                        isCurrent = playerState.currentTrack?.id == track.id,
                        isPlaying = playerState.isPlaying && playerState.currentTrack?.id == track.id,
                        isDownloaded = true,
                        downloadProgress = null,
                        strings = strings,
                        onPlayClick = { onPlayTrack(track, downloadedTracks) },
                        onDownloadClick = {},
                        onMoreClick = { trackForActions = track }
                    )
                }
            }
        } else {
            if (playlists.isEmpty()) {
                item {
                    EmptyLibraryCard(
                        icon = { Icon(Icons.Outlined.QueueMusic, null, tint = palette.accent, modifier = Modifier.size(40.dp)) },
                        title = strings.emptyPlaylistsTitle,
                        body = strings.emptyPlaylistsBody
                    )
                }
            } else {
                items(playlists, key = { it.id }) { playlist ->
                    val trackIds = playlistLinks.filter { it.playlistId == playlist.id }.map { it.trackId }.toSet()
                    val playlistTracks = downloadedTracks.filter { it.id in trackIds }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = palette.contentCard,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, palette.contentBorder, RoundedCornerShape(18.dp))
                            .clickable(enabled = playlistTracks.isNotEmpty()) {
                                if (playlistTracks.isNotEmpty()) {
                                    onPlayTrack(playlistTracks.first(), playlistTracks)
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(palette.accent.copy(alpha = 0.14f), RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.QueueMusic, contentDescription = playlist.name, tint = palette.accent)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = playlist.name,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = palette.contentFg
                                )
                                Text(
                                    text = "${playlistTracks.size} ${strings.songs}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.contentMuted
                                )
                            }
                            IconButton(onClick = { onDeletePlaylist(playlist.id) }) {
                                Icon(Icons.Outlined.Delete, contentDescription = strings.delete, tint = palette.contentMuted)
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(90.dp)) }
    }

    // Track action dialog (Export, Add to Playlist, Delete)
    trackForActions?.let { track ->
        AlertDialog(
            onDismissRequest = { trackForActions = null },
            title = { Text(track.title) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("${track.artist} • ${track.album}", style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(4.dp))
                    if (playlists.isNotEmpty()) {
                        Text(strings.addToPlaylist, style = MaterialTheme.typography.labelLarge)
                        playlists.forEach { playlist ->
                            TextButton(
                                onClick = {
                                    onAddTrackToPlaylist(playlist.id, track.id)
                                    trackForActions = null
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PlaylistAdd, null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(playlist.name, modifier = Modifier.weight(1f))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                trackToExport = track
                                trackForActions = null
                                val safeName = track.title.replace(Regex("[^a-zA-Z0-9 _-]"), "")
                                exportLauncher.launch("${safeName.ifBlank { "dalga_track" }}.m4a")
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.accent,
                                contentColor = palette.onAccent
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.IosShare, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.export, maxLines = 1)
                        }
                        TextButton(
                            onClick = {
                                onDeleteTrack(track)
                                trackForActions = null
                            }
                        ) {
                            Icon(Icons.Outlined.Delete, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.delete)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { trackForActions = null }) {
                    Text(strings.close)
                }
            }
        )
    }

    // Create playlist dialog
    if (showCreatePlaylist) {
        AlertDialog(
            onDismissRequest = { showCreatePlaylist = false },
            title = { Text(strings.newPlaylist) },
            text = {
                OutlinedTextField(
                    value = newPlaylistName,
                    onValueChange = { newPlaylistName = it },
                    placeholder = { Text(strings.playlistNameHint) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("playlist_name_input")
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreatePlaylist(newPlaylistName)
                        newPlaylistName = ""
                        showCreatePlaylist = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.accent,
                        contentColor = palette.onAccent
                    )
                ) {
                    Text(strings.save)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCreatePlaylist = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun EmptyLibraryCard(
    icon: @Composable () -> Unit,
    title: String,
    body: String
) {
    val palette = LocalZonePalette.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = palette.contentCard,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, palette.contentBorder, RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 34.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            icon()
            Text(title, style = MaterialTheme.typography.titleMedium, color = palette.contentFg, textAlign = TextAlign.Center)
            Text(body, style = MaterialTheme.typography.bodySmall, color = palette.contentMuted, textAlign = TextAlign.Center)
        }
    }
}
