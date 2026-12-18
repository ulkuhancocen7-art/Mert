package com.example.ui.components

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Equalizer
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.audio.PlayerState
import com.example.core.AppStrings
import com.example.data.Track
import com.example.data.formatDuration
import com.example.ui.theme.LocalZonePalette
import kotlin.math.sin

@Composable
fun FullPlayerOverlay(
    playerState: PlayerState,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    hapticsEnabled: Boolean,
    keepScreenOn: Boolean,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onDownloadClick: (Track) -> Unit,
    onOpenEqualizer: () -> Unit,
    onOpenColorStudio: () -> Unit
) {
    BackHandler(onBack = onDismiss)
    val palette = LocalZonePalette.current
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val view = LocalView.current
    val track = playerState.currentTrack

    DisposableEffect(keepScreenOn, playerState.isPlaying) {
        val previous = view.keepScreenOn
        if (keepScreenOn && playerState.isPlaying) {
            view.keepScreenOn = true
        }
        onDispose {
            view.keepScreenOn = previous
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val spinAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing)),
        label = "angle"
    )
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "wave"
    )

    fun tapHaptic() {
        if (hapticsEnabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.playerBg,
                        palette.playerBg,
                        palette.accent.copy(alpha = 0.14f)
                    )
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isLandscape = maxWidth > maxHeight && maxWidth > 540.dp
            val vinylOuterSize: Dp = if (isLandscape) 216.dp else 256.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                // Top controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            tapHaptic()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("player_close_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = strings.close,
                            tint = palette.playerFg,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Text(
                        text = strings.nowPlaying.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.playerMuted
                    )
                    Row {
                        if (track != null) {
                            IconButton(
                                onClick = {
                                    tapHaptic()
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(
                                            Intent.EXTRA_TEXT,
                                            "${track.title} — ${track.artist} (${track.album}) • Dalga"
                                        )
                                    }
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, strings.shareTrack)
                                    )
                                },
                                modifier = Modifier.testTag("player_share_btn")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Share,
                                    contentDescription = strings.shareTrack,
                                    tint = palette.playerFg
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                tapHaptic()
                                onOpenColorStudio()
                            },
                            modifier = Modifier.testTag("player_color_studio_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = strings.colorStudio,
                                tint = palette.playerFg
                            )
                        }
                        IconButton(
                            onClick = {
                                tapHaptic()
                                onOpenEqualizer()
                            },
                            modifier = Modifier.testTag("player_eq_btn")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Equalizer,
                                contentDescription = strings.equalizer,
                                tint = palette.playerFg
                            )
                        }
                    }
                }

                if (isLandscape) {
                    // Side-by-side landscape layout for phones rotated horizontally
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(0.45f)
                                .fillMaxHeight(),
                            contentAlignment = Alignment.Center
                        ) {
                            VinylArtworkDisc(
                                track = track,
                                outerSize = vinylOuterSize,
                                spinAngle = spinAngle,
                                isPlaying = playerState.isPlaying,
                                nothingPlayingText = strings.nothingPlaying
                            )
                        }
                        Column(
                            modifier = Modifier
                                .weight(0.55f)
                                .verticalScroll(rememberScrollState()),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PlayerControlsSection(
                                track = track,
                                playerState = playerState,
                                wavePhase = wavePhase,
                                isDownloaded = isDownloaded,
                                downloadProgress = downloadProgress,
                                strings = strings,
                                onPlayPause = { tapHaptic(); onPlayPause() },
                                onNext = { tapHaptic(); onNext() },
                                onPrevious = { tapHaptic(); onPrevious() },
                                onSeek = onSeek,
                                onToggleShuffle = { tapHaptic(); onToggleShuffle() },
                                onToggleRepeat = { tapHaptic(); onToggleRepeat() },
                                onDownloadClick = { tapHaptic(); onDownloadClick(it) }
                            )
                        }
                    }
                } else {
                    // Classic portrait handheld layout
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 14.dp, bottom = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        VinylArtworkDisc(
                            track = track,
                            outerSize = vinylOuterSize,
                            spinAngle = spinAngle,
                            isPlaying = playerState.isPlaying,
                            nothingPlayingText = strings.nothingPlaying
                        )
                        Spacer(Modifier.height(22.dp))
                        PlayerControlsSection(
                            track = track,
                            playerState = playerState,
                            wavePhase = wavePhase,
                            isDownloaded = isDownloaded,
                            downloadProgress = downloadProgress,
                            strings = strings,
                            onPlayPause = { tapHaptic(); onPlayPause() },
                            onNext = { tapHaptic(); onNext() },
                            onPrevious = { tapHaptic(); onPrevious() },
                            onSeek = onSeek,
                            onToggleShuffle = { tapHaptic(); onToggleShuffle() },
                            onToggleRepeat = { tapHaptic(); onToggleRepeat() },
                            onDownloadClick = { tapHaptic(); onDownloadClick(it) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VinylArtworkDisc(
    track: Track?,
    outerSize: Dp,
    spinAngle: Float,
    isPlaying: Boolean,
    nothingPlayingText: String
) {
    val palette = LocalZonePalette.current
    Box(
        modifier = Modifier
            .size(outerSize)
            .clip(CircleShape)
            .border(3.dp, palette.accent.copy(alpha = 0.45f), CircleShape)
            .padding(10.dp),
        contentAlignment = Alignment.Center
    ) {
        TrackArtwork(
            model = track?.effectiveArtwork,
            contentDescription = track?.title ?: nothingPlayingText,
            size = outerSize - 20.dp,
            cornerRadius = (outerSize - 20.dp) / 2,
            modifier = Modifier.rotate(if (isPlaying) spinAngle else 0f)
        )
        Box(
            modifier = Modifier
                .size(24.dp)
                .clip(CircleShape)
                .background(palette.playerBg)
                .border(2.dp, palette.accent, CircleShape)
        )
    }
}

@Composable
private fun PlayerControlsSection(
    track: Track?,
    playerState: PlayerState,
    wavePhase: Float,
    isDownloaded: Boolean,
    downloadProgress: Float?,
    strings: AppStrings,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onToggleRepeat: () -> Unit,
    onDownloadClick: (Track) -> Unit
) {
    val palette = LocalZonePalette.current

    // Animated Waveform Visualizer
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(38.dp)
            .padding(horizontal = 4.dp)
    ) {
        val barCount = 34
        val gap = size.width * 0.015f
        val barW = (size.width - gap * (barCount - 1)) / barCount
        for (i in 0 until barCount) {
            val activeRatio = if (playerState.durationMs > 0) {
                playerState.positionMs.toFloat() / playerState.durationMs.toFloat()
            } else 0f
            val barFraction = i.toFloat() / barCount
            val amp = if (playerState.isPlaying) {
                ((sin(wavePhase + i * 0.55f) + 1f) / 2f).coerceIn(0.20f, 1f)
            } else {
                0.22f + 0.14f * ((sin(i * 0.8f) + 1f) / 2f)
            }
            val h = size.height * amp
            val color = if (barFraction <= activeRatio) palette.accent else palette.playerFg.copy(alpha = 0.18f)
            drawRoundRect(
                color = color,
                topLeft = Offset(i * (barW + gap), (size.height - h) / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }

    Spacer(Modifier.height(14.dp))

    if (track != null) {
        Text(
            text = track.title,
            style = MaterialTheme.typography.headlineMedium,
            color = palette.playerFg,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = track.artist,
            style = MaterialTheme.typography.titleMedium,
            color = palette.accent,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(10.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MetadataBadge(
                text = track.genre,
                bg = palette.playerFg.copy(alpha = 0.10f),
                fg = palette.playerFg
            )
            if (track.year.isNotBlank()) {
                MetadataBadge(
                    text = track.year,
                    bg = palette.playerFg.copy(alpha = 0.10f),
                    fg = palette.playerFg
                )
            }
            MetadataBadge(
                text = if (track.isImportedLocal) strings.fullLocalBadge else strings.previewBadge,
                bg = palette.accent.copy(alpha = 0.16f),
                fg = palette.accent
            )
        }
    } else {
        Text(
            text = strings.nothingPlaying,
            style = MaterialTheme.typography.headlineSmall,
            color = palette.playerFg
        )
    }

    Spacer(Modifier.height(14.dp))

    val duration = playerState.durationMs.coerceAtLeast(1000L).toFloat()
    val position = playerState.positionMs.coerceIn(0L, playerState.durationMs.coerceAtLeast(1000L)).toFloat()
    Slider(
        value = position,
        onValueChange = { onSeek(it.toLong()) },
        valueRange = 0f..duration,
        colors = SliderDefaults.colors(
            thumbColor = palette.accent,
            activeTrackColor = palette.accent,
            inactiveTrackColor = palette.playerFg.copy(alpha = 0.18f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("player_seek_slider")
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = formatDuration(playerState.positionMs),
            style = MaterialTheme.typography.labelMedium,
            color = palette.playerMuted
        )
        Text(
            text = formatDuration(playerState.durationMs),
            style = MaterialTheme.typography.labelMedium,
            color = palette.playerMuted
        )
    }

    Spacer(Modifier.height(14.dp))

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onToggleShuffle, modifier = Modifier.testTag("player_shuffle_btn")) {
            Icon(
                imageVector = Icons.Rounded.Shuffle,
                contentDescription = strings.shuffle,
                tint = if (playerState.shuffleEnabled) palette.accent else palette.playerMuted,
                modifier = Modifier.size(24.dp)
            )
        }
        IconButton(onClick = onPrevious, modifier = Modifier.testTag("player_prev_btn")) {
            Icon(
                imageVector = Icons.Rounded.SkipPrevious,
                contentDescription = strings.previous,
                tint = palette.playerFg,
                modifier = Modifier.size(34.dp)
            )
        }
        Surface(
            shape = CircleShape,
            color = palette.accent,
            onClick = onPlayPause,
            modifier = Modifier
                .size(68.dp)
                .testTag("player_play_pause_btn")
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (playerState.isBuffering) {
                    CircularProgressIndicator(
                        color = palette.onAccent,
                        strokeWidth = 3.dp,
                        modifier = Modifier.size(28.dp)
                    )
                } else {
                    Icon(
                        imageVector = if (playerState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (playerState.isPlaying) strings.pause else strings.play,
                        tint = palette.onAccent,
                        modifier = Modifier.size(36.dp)
                    )
                }
            }
        }
        IconButton(onClick = onNext, modifier = Modifier.testTag("player_next_btn")) {
            Icon(
                imageVector = Icons.Rounded.SkipNext,
                contentDescription = strings.next,
                tint = palette.playerFg,
                modifier = Modifier.size(34.dp)
            )
        }
        IconButton(onClick = onToggleRepeat, modifier = Modifier.testTag("player_repeat_btn")) {
            Icon(
                imageVector = Icons.Rounded.Repeat,
                contentDescription = strings.repeat,
                tint = if (playerState.repeatEnabled) palette.accent else palette.playerMuted,
                modifier = Modifier.size(24.dp)
            )
        }
    }

    Spacer(Modifier.height(18.dp))

    if (track != null) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = palette.playerFg.copy(alpha = 0.08f),
            onClick = { if (!isDownloaded && downloadProgress == null) onDownloadClick(track) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("player_download_btn")
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                when {
                    downloadProgress != null -> {
                        CircularProgressIndicator(
                            progress = { downloadProgress.coerceIn(0.05f, 1f) },
                            color = palette.accent,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = "${strings.downloading} ${(downloadProgress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.playerFg
                        )
                    }
                    isDownloaded -> {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = strings.downloaded,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.downloaded,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                    }
                    else -> {
                        Icon(
                            imageVector = Icons.Outlined.Download,
                            contentDescription = strings.download,
                            tint = palette.playerFg,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = strings.download,
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.playerFg
                        )
                    }
                }
            }
        }
    }
}
