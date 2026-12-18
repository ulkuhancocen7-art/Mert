package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.util.Log
import com.example.data.Track
import com.example.widget.DalgaMusicWidgetProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

private const val TAG = "DalgaAudio"

data class PlayerState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatEnabled: Boolean = false,
    val eqActiveOnHardware: Boolean = false,
    val errorMessage: String? = null
)

class DalgaAudioController(
    private val context: Context,
    private val onTrackStarted: (Track) -> Unit
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var equalizer: Equalizer? = null
    private var bassBoostFx: BassBoost? = null
    private var progressJob: Job? = null

    private var eqEnabled: Boolean = true
    private var eqBands: List<Int> = listOf(0, 0, 0, 0, 0)
    private var bassBoostLevel: Int = 25

    private val _state = MutableStateFlow(PlayerState())
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    fun playTrack(track: Track, queue: List<Track> = emptyList()) {
        val effectiveQueue = if (queue.isNotEmpty()) queue else listOf(track)
        val localFile = track.localAudioPath?.let { File(it) }?.takeIf { it.exists() }
        val dataSource = localFile?.absolutePath ?: track.streamUrl

        if (dataSource.isNullOrBlank()) {
            _state.update { it.copy(errorMessage = "No playable audio source.", isBuffering = false) }
            return
        }

        releasePlayer()

        _state.update {
            it.copy(
                currentTrack = track,
                queue = effectiveQueue,
                isPlaying = false,
                isBuffering = true,
                positionMs = 0L,
                durationMs = track.durationMs.coerceAtLeast(1000L),
                errorMessage = null
            )
        }

        try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )
                setDataSource(dataSource)
                setOnPreparedListener { player ->
                    attachAudioEffects(player.audioSessionId)
                    player.start()
                    val dur = player.duration.toLong().coerceAtLeast(track.durationMs)
                    _state.update {
                        it.copy(
                            isPlaying = true,
                            isBuffering = false,
                            durationMs = dur
                        )
                    }
                    startProgressTicker()
                    onTrackStarted(track)
                    pushWidgetUpdate(track.title, track.artist, true)
                }
                setOnCompletionListener {
                    if (_state.value.repeatEnabled) {
                        seekTo(0L)
                        it.start()
                    } else {
                        skipNext()
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            isBuffering = false,
                            errorMessage = "Playback error ($what)"
                        )
                    }
                    pushWidgetUpdate(track.title, track.artist, false)
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        } catch (e: Exception) {
            Log.e(TAG, "Failed to prepare track", e)
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = e.localizedMessage ?: "Audio error"
                )
            }
        }
    }

    fun togglePlayPause() {
        val mp = mediaPlayer
        val track = _state.value.currentTrack ?: return
        if (mp == null) {
            playTrack(track, _state.value.queue)
            return
        }
        try {
            if (mp.isPlaying) {
                mp.pause()
                stopProgressTicker()
                _state.update { it.copy(isPlaying = false) }
                pushWidgetUpdate(track.title, track.artist, false)
            } else {
                mp.start()
                startProgressTicker()
                _state.update { it.copy(isPlaying = true) }
                pushWidgetUpdate(track.title, track.artist, true)
            }
        } catch (e: Exception) {
            Log.e(TAG, "togglePlayPause failed", e)
        }
    }

    fun seekTo(positionMs: Long) {
        try {
            mediaPlayer?.seekTo(positionMs.toInt())
            _state.update { it.copy(positionMs = positionMs) }
        } catch (e: Exception) {
            Log.w(TAG, "seekTo failed", e)
        }
    }

    fun skipNext() {
        val st = _state.value
        val queue = st.queue
        if (queue.isEmpty()) return
        val currentIdx = queue.indexOfFirst { it.id == st.currentTrack?.id }
        val nextTrack = if (st.shuffleEnabled && queue.size > 1) {
            queue.filter { it.id != st.currentTrack?.id }.random()
        } else {
            queue[(currentIdx + 1) % queue.size]
        }
        playTrack(nextTrack, queue)
    }

    fun skipPrevious() {
        val st = _state.value
        if (st.positionMs > 4000L) {
            seekTo(0L)
            return
        }
        val queue = st.queue
        if (queue.isEmpty()) return
        val currentIdx = queue.indexOfFirst { it.id == st.currentTrack?.id }.coerceAtLeast(0)
        val prevIdx = if (currentIdx == 0) queue.lastIndex else currentIdx - 1
        playTrack(queue[prevIdx], queue)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun toggleRepeat() {
        _state.update { it.copy(repeatEnabled = !it.repeatEnabled) }
    }

    fun updateEqualizer(enabled: Boolean, bands: List<Int>, bassBoost: Int) {
        eqEnabled = enabled
        eqBands = bands
        bassBoostLevel = bassBoost.coerceIn(0, 100)
        applyEqualizerToHardware()
    }

    private fun attachAudioEffects(sessionId: Int) {
        releaseEffects()
        var attached = false
        try {
            equalizer = Equalizer(0, sessionId).apply {
                enabled = eqEnabled
            }
            attached = true
        } catch (e: Exception) {
            Log.w(TAG, "Hardware Equalizer unavailable: ${e.message}")
        }
        try {
            bassBoostFx = BassBoost(0, sessionId).apply {
                enabled = eqEnabled
            }
        } catch (e: Exception) {
            Log.w(TAG, "Hardware BassBoost unavailable: ${e.message}")
        }
        _state.update { it.copy(eqActiveOnHardware = attached) }
        applyEqualizerToHardware()
    }

    private fun applyEqualizerToHardware() {
        runCatching {
            equalizer?.let { eq ->
                eq.enabled = eqEnabled
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                val numBands = eq.numberOfBands.toInt().coerceAtMost(eqBands.size)
                for (i in 0 until numBands) {
                    val normalized = eqBands[i].coerceIn(-100, 100) / 100f
                    val level = if (normalized >= 0f) {
                        (normalized * maxLevel).toInt()
                    } else {
                        (-normalized * minLevel).toInt()
                    }
                    eq.setBandLevel(i.toShort(), level.coerceIn(minLevel, maxLevel).toShort())
                }
            }
        }
        runCatching {
            bassBoostFx?.let { bb ->
                bb.enabled = eqEnabled && bassBoostLevel > 0
                if (bb.strengthSupported) {
                    bb.setStrength((bassBoostLevel * 10).coerceIn(0, 1000).toShort())
                }
            }
        }
    }

    private fun startProgressTicker() {
        stopProgressTicker()
        progressJob = scope.launch {
            while (true) {
                val mp = mediaPlayer
                if (mp != null) {
                    runCatching {
                        if (mp.isPlaying) {
                            _state.update { it.copy(positionMs = mp.currentPosition.toLong()) }
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun stopProgressTicker() {
        progressJob?.cancel()
        progressJob = null
    }

    private fun pushWidgetUpdate(title: String, artist: String, isPlaying: Boolean) {
        DalgaMusicWidgetProvider.updateWidgetState(context, title, artist, isPlaying)
    }

    private fun releaseEffects() {
        runCatching { equalizer?.release() }
        runCatching { bassBoostFx?.release() }
        equalizer = null
        bassBoostFx = null
    }

    private fun releasePlayer() {
        stopProgressTicker()
        releaseEffects()
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    fun release() {
        releasePlayer()
    }
}
