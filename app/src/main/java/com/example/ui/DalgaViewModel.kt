package com.example.ui

import android.app.Application
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRecommendationRepository
import com.example.audio.DalgaAudioController
import com.example.audio.PlayerState
import com.example.core.AppLanguage
import com.example.core.stringsFor
import com.example.data.AiTrackSuggestion
import com.example.data.DownloadRepository
import com.example.data.EqPreset
import com.example.data.ListeningStats
import com.example.data.PreferencesManager
import com.example.data.Track
import com.example.data.UserPreferences
import com.example.data.db.DalgaDatabase
import com.example.data.db.PlayHistoryEntity
import com.example.data.db.PlaylistEntity
import com.example.data.db.PlaylistTrackEntity
import com.example.data.db.ReminderEntity
import com.example.data.network.MusicCatalogRepository
import com.example.notifications.NotificationHelper
import com.example.ui.theme.AppZone
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.ZonePalette
import com.example.widget.DalgaMusicWidgetProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.concurrent.TimeUnit

private const val TAG = "DalgaViewModel"

enum class NavTab {
    DISCOVER,
    SEARCH,
    LIBRARY,
    AI,
    PROFILE
}

sealed interface CatalogUiState {
    data object Loading : CatalogUiState
    data class Success(val tracks: List<Track>) : CatalogUiState
    data class Error(val message: String) : CatalogUiState
}

sealed interface AiUiState {
    data object Idle : AiUiState
    data object Loading : AiUiState
    data class Success(val curatorNote: String, val tracks: List<AiTrackSuggestion>) : AiUiState
    data class Error(val message: String) : AiUiState
}

class DalgaViewModel(application: Application) : AndroidViewModel(application) {
    private val appContext: Context = application.applicationContext
    private val prefsManager = PreferencesManager(appContext)
    private val database = DalgaDatabase.getInstance(appContext)
    private val dao = database.dalgaDao()
    private val catalogRepo = MusicCatalogRepository()
    private val downloadRepo = DownloadRepository(appContext, dao, catalogRepo.httpClient)
    private val aiRepo = AiRecommendationRepository()

    private val audioController = DalgaAudioController(appContext) { track ->
        viewModelScope.launch {
            dao.insertPlayHistory(
                PlayHistoryEntity(
                    trackId = track.id,
                    title = track.title,
                    artist = track.artist,
                    genre = track.genre,
                    durationMs = track.durationMs.coerceAtLeast(30_000L)
                )
            )
        }
    }

    val preferences: StateFlow<UserPreferences> = prefsManager.preferencesFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserPreferences()
    )

    val playerState: StateFlow<PlayerState> = audioController.state

    val downloadedTracks: StateFlow<List<Track>> = dao.observeDownloadedTracks()
        .map { list -> list.map { it.toTrack() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlists: StateFlow<List<PlaylistEntity>> = dao.observePlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playlistLinks: StateFlow<List<PlaylistTrackEntity>> = dao.observePlaylistTrackLinks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val reminders: StateFlow<List<ReminderEntity>> = dao.observeReminders()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val playHistory: StateFlow<List<PlayHistoryEntity>> = dao.observePlayHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val stats: StateFlow<ListeningStats> = combine(
        dao.observePlayHistory(),
        dao.observeDownloadedTracks()
    ) { history, downloads ->
        computeStats(history, downloads.size, downloads.sumOf { it.fileSizeBytes })
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ListeningStats())

    private val _activeTab = MutableStateFlow(NavTab.DISCOVER)
    val activeTab: StateFlow<NavTab> = _activeTab.asStateFlow()

    private val _discoverState = MutableStateFlow<CatalogUiState>(CatalogUiState.Loading)
    val discoverState: StateFlow<CatalogUiState> = _discoverState.asStateFlow()

    private val _selectedGenre = MutableStateFlow("Türkçe Pop")
    val selectedGenre: StateFlow<String> = _selectedGenre.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searchState = MutableStateFlow<CatalogUiState>(CatalogUiState.Success(emptyList()))
    val searchState: StateFlow<CatalogUiState> = _searchState.asStateFlow()

    private val _downloadProgress = MutableStateFlow<Map<String, Float>>(emptyMap())
    val downloadProgress: StateFlow<Map<String, Float>> = _downloadProgress.asStateFlow()

    private val _aiState = MutableStateFlow<AiUiState>(AiUiState.Idle)
    val aiState: StateFlow<AiUiState> = _aiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    init {
        NotificationHelper.ensureChannels(appContext)
        DalgaMusicWidgetProvider.onControlAction = { action ->
            when (action) {
                DalgaMusicWidgetProvider.ACTION_PLAY_PAUSE -> audioController.togglePlayPause()
                DalgaMusicWidgetProvider.ACTION_NEXT -> audioController.skipNext()
            }
        }
        viewModelScope.launch {
            preferences.collect { prefs ->
                audioController.updateEqualizer(
                    enabled = prefs.eqEnabled,
                    bands = prefs.eqBands,
                    bassBoost = prefs.bassBoost
                )
            }
        }
        loadDiscoverTracks("Türkçe Pop")
    }

    fun selectTab(tab: NavTab) {
        _activeTab.value = tab
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = genre
        loadDiscoverTracks(genre)
    }

    fun loadDiscoverTracks(query: String = _selectedGenre.value) {
        if (preferences.value.offlineMode || !isNetworkAvailable()) {
            _discoverState.value = CatalogUiState.Success(downloadedTracks.value)
            return
        }
        viewModelScope.launch {
            _discoverState.value = CatalogUiState.Loading
            try {
                val country = if (preferences.value.language == AppLanguage.TR) "TR" else "US"
                val tracks = catalogRepo.search(query = query, country = country, limit = 20)
                _discoverState.value = CatalogUiState.Success(tracks)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Discover fetch failed", e)
                _discoverState.value = CatalogUiState.Error(
                    e.localizedMessage ?: "Network error"
                )
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun performSearch(query: String = _searchQuery.value) {
        val trimmed = query.trim()
        _searchQuery.value = trimmed
        if (trimmed.isEmpty()) {
            _searchState.value = CatalogUiState.Success(emptyList())
            return
        }
        if (preferences.value.offlineMode) {
            val filtered = downloadedTracks.value.filter {
                it.title.contains(trimmed, ignoreCase = true) ||
                    it.artist.contains(trimmed, ignoreCase = true) ||
                    it.album.contains(trimmed, ignoreCase = true)
            }
            _searchState.value = CatalogUiState.Success(filtered)
            return
        }
        viewModelScope.launch {
            _searchState.value = CatalogUiState.Loading
            try {
                val country = if (preferences.value.language == AppLanguage.TR) "TR" else "US"
                val results = catalogRepo.search(query = trimmed, country = country, limit = 25)
                _searchState.value = CatalogUiState.Success(results)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Search failed", e)
                _searchState.value = CatalogUiState.Error(
                    e.localizedMessage ?: "Search error"
                )
            }
        }
    }

    fun findSuggestionInCatalog(suggestion: AiTrackSuggestion) {
        val query = "${suggestion.title} ${suggestion.artist}"
        _activeTab.value = NavTab.SEARCH
        performSearch(query)
    }

    fun playTrack(track: Track, queue: List<Track>) {
        val localMatch = downloadedTracks.value.firstOrNull { it.id == track.id }
        val resolvedTrack = localMatch ?: track
        val resolvedQueue = queue.map { item ->
            downloadedTracks.value.firstOrNull { it.id == item.id } ?: item
        }
        audioController.playTrack(resolvedTrack, resolvedQueue)
    }

    fun togglePlayPause() = audioController.togglePlayPause()
    fun seekTo(positionMs: Long) = audioController.seekTo(positionMs)
    fun skipNext() = audioController.skipNext()
    fun skipPrevious() = audioController.skipPrevious()
    fun toggleShuffle() = audioController.toggleShuffle()
    fun toggleRepeat() = audioController.toggleRepeat()

    fun downloadTrack(track: Track) {
        if (_downloadProgress.value.containsKey(track.id)) return
        if (preferences.value.offlineMode) {
            emitMessage(stringsFor(preferences.value.language).offlineBanner)
            return
        }
        viewModelScope.launch {
            _downloadProgress.update { it + (track.id to 0.05f) }
            val result = downloadRepo.downloadTrack(track) { progress ->
                _downloadProgress.update { it + (track.id to progress) }
            }
            _downloadProgress.update { it - track.id }
            val s = stringsFor(preferences.value.language)
            result.onSuccess { entity ->
                NotificationHelper.showNotification(
                    context = appContext,
                    channelId = NotificationHelper.CHANNEL_DOWNLOADS,
                    notificationId = entity.id.hashCode(),
                    title = s.downloadCompleteTitle,
                    body = "${entity.title} • ${entity.artist}"
                )
                emitMessage("${s.downloaded}: ${entity.title}")
            }.onFailure { err ->
                Log.e(TAG, "Download failed", err)
                emitMessage(s.downloadFailedMsg)
            }
        }
    }

    fun importLocalAudio(uri: Uri) {
        viewModelScope.launch {
            val s = stringsFor(preferences.value.language)
            downloadRepo.importLocalAudio(uri)
                .onSuccess { emitMessage("${s.downloaded}: ${it.title}") }
                .onFailure { emitMessage(it.localizedMessage ?: s.downloadFailedMsg) }
        }
    }

    fun exportTrack(track: Track, targetUri: Uri) {
        viewModelScope.launch {
            val s = stringsFor(preferences.value.language)
            downloadRepo.exportTrackToUri(track, targetUri)
                .onSuccess { emitMessage(s.exportSuccess) }
                .onFailure { emitMessage(s.exportError) }
        }
    }

    fun deleteDownloadedTrack(track: Track) {
        viewModelScope.launch {
            downloadRepo.deleteTrack(track)
        }
    }

    // Playlists
    fun createPlaylist(name: String) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            dao.insertPlaylist(PlaylistEntity(name = clean))
        }
    }

    fun deletePlaylist(playlistId: Long) {
        viewModelScope.launch {
            dao.clearPlaylistTracks(playlistId)
            dao.deletePlaylist(playlistId)
        }
    }

    fun addTrackToPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            dao.addTrackToPlaylist(PlaylistTrackEntity(playlistId = playlistId, trackId = trackId))
            emitMessage(stringsFor(preferences.value.language).addedToPlaylist)
        }
    }

    fun removeTrackFromPlaylist(playlistId: Long, trackId: String) {
        viewModelScope.launch {
            dao.removeTrackFromPlaylist(playlistId, trackId)
        }
    }

    // Reminders
    fun addReminder(label: String, hour: Int, minute: Int) {
        val clean = label.trim().ifEmpty { "Dalga" }
        viewModelScope.launch {
            val entity = ReminderEntity(label = clean, hour = hour, minute = minute, enabled = true)
            val newId = dao.insertReminder(entity).toInt()
            NotificationHelper.scheduleReminder(appContext, entity.copy(id = newId))
        }
    }

    fun toggleReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            val updated = reminder.copy(enabled = !reminder.enabled)
            dao.updateReminder(updated)
            NotificationHelper.scheduleReminder(appContext, updated)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch {
            NotificationHelper.cancelReminder(appContext, reminder.id)
            dao.deleteReminder(reminder.id)
        }
    }

    fun sendTestNotification() {
        val s = stringsFor(preferences.value.language)
        NotificationHelper.showNotification(
            context = appContext,
            channelId = NotificationHelper.CHANNEL_REMINDERS,
            notificationId = 9001,
            title = s.appName,
            body = s.notificationSent
        )
        emitMessage(s.notificationSent)
    }

    // Preferences & Theme Studio
    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsManager.setLanguage(language) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun setOfflineMode(offline: Boolean) {
        viewModelScope.launch {
            prefsManager.setOfflineMode(offline)
            if (!offline) {
                loadDiscoverTracks()
            }
        }
    }

    fun applyZonePreset(palette: ZonePalette) {
        viewModelScope.launch { prefsManager.setZonePalette(palette) }
    }

    fun updateZoneColor(zone: AppZone, color: Color) {
        val updated = preferences.value.zonePalette.withZoneColor(zone, color)
        viewModelScope.launch { prefsManager.setZonePalette(updated) }
    }

    fun resetZonePalette() {
        viewModelScope.launch { prefsManager.setZonePalette(ZonePalette.ContrastBlackWhite) }
    }

    fun setOwnerName(name: String) {
        viewModelScope.launch { prefsManager.setOwnerName(name) }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setHapticsEnabled(enabled) }
    }

    fun setKeepScreenOnPlayer(enabled: Boolean) {
        viewModelScope.launch { prefsManager.setKeepScreenOnPlayer(enabled) }
    }

    fun notifyMessage(message: String) {
        emitMessage(message)
    }

    // Equalizer
    fun setEqEnabled(enabled: Boolean) {
        val p = preferences.value
        viewModelScope.launch {
            prefsManager.setEqSettings(enabled, p.eqPreset, p.eqBands, p.bassBoost)
        }
    }

    fun applyEqPreset(preset: EqPreset) {
        viewModelScope.launch {
            prefsManager.setEqSettings(true, preset.name, preset.bands, preset.bassBoost)
        }
    }

    fun updateEqBand(index: Int, value: Int) {
        val p = preferences.value
        val updated = p.eqBands.toMutableList().apply {
            if (index in indices) this[index] = value.coerceIn(-100, 100)
        }
        viewModelScope.launch {
            prefsManager.setEqSettings(p.eqEnabled, "Custom", updated, p.bassBoost)
        }
    }

    fun updateBassBoost(value: Int) {
        val p = preferences.value
        viewModelScope.launch {
            prefsManager.setEqSettings(p.eqEnabled, p.eqPreset, p.eqBands, value.coerceIn(0, 100))
        }
    }

    // AI DJ Recommendations
    fun generateAiRecommendations(mood: String, extraNote: String) {
        if (preferences.value.offlineMode) {
            _aiState.value = AiUiState.Error(stringsFor(preferences.value.language).aiOfflineWarning)
            return
        }
        viewModelScope.launch {
            _aiState.value = AiUiState.Loading
            try {
                val historyStats = stats.value
                val (note, tracks) = aiRepo.generateRecommendations(
                    mood = mood,
                    extraNote = extraNote,
                    recentTracks = historyStats.recentTrackTitles,
                    topGenres = historyStats.topGenres.map { it.first },
                    language = preferences.value.language
                )
                if (tracks.isEmpty()) {
                    _aiState.value = AiUiState.Error("No tracks returned by AI.")
                } else {
                    _aiState.value = AiUiState.Success(note, tracks)
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI recommendation timed out", e)
                _aiState.value = AiUiState.Error("AI request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI recommendation failed", e)
                _aiState.value = AiUiState.Error(
                    e.localizedMessage ?: "Failed to load AI recommendations."
                )
            }
        }
    }

    private fun computeStats(
        history: List<PlayHistoryEntity>,
        downloadedCount: Int,
        storageBytes: Long
    ): ListeningStats {
        val totalPlays = history.size
        val totalMinutes = (history.sumOf { it.durationMs } / 60_000L).toInt()
        val storageMb = storageBytes / (1024f * 1024f)

        // Weekly minutes buckets (6 = today, 0 = 6 days ago)
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val buckets = IntArray(7)
        val activeDays = mutableSetOf<Long>()
        history.forEach { entry ->
            val daysAgo = TimeUnit.MILLISECONDS.toDays(todayStart - startOfDay(entry.playedAt)).toInt()
            if (daysAgo in 0..6) {
                buckets[6 - daysAgo] += (entry.durationMs / 60_000L).toInt().coerceAtLeast(1)
            }
            activeDays.add(startOfDay(entry.playedAt))
        }

        // Streak count
        var streak = 0
        var checkDay = todayStart
        while (activeDays.contains(checkDay)) {
            streak++
            checkDay -= TimeUnit.DAYS.toMillis(1)
        }

        val topGenres = history.groupingBy { it.genre.ifBlank { "Music" } }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(4)
            .map { it.key to it.value }

        val recentTitles = history.take(10).map { "${it.title} - ${it.artist}" }.distinct()

        return ListeningStats(
            totalPlays = totalPlays,
            totalMinutes = totalMinutes,
            downloadedCount = downloadedCount,
            storageUsedMb = storageMb,
            streakDays = streak,
            weeklyMinutes = buckets.toList(),
            topGenres = topGenres,
            recentTrackTitles = recentTitles
        )
    }

    private fun startOfDay(timeMs: Long): Long = Calendar.getInstance().apply {
        timeInMillis = timeMs
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun isNetworkAvailable(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun emitMessage(message: String) {
        viewModelScope.launch { _snackbarEvents.emit(message) }
    }

    override fun onCleared() {
        DalgaMusicWidgetProvider.onControlAction = null
        audioController.release()
        super.onCleared()
    }
}
