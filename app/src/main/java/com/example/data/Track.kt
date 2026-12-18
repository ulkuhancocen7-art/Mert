package com.example.data

data class Track(
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val streamUrl: String?,
    val localAudioPath: String? = null,
    val localArtworkPath: String? = null,
    val fileSizeBytes: Long = 0L,
    val isImportedLocal: Boolean = false
) {
    val isDownloaded: Boolean get() = !localAudioPath.isNullOrBlank()
    val effectiveArtwork: Any? get() = localArtworkPath?.takeIf { it.isNotBlank() } ?: artworkUrl
}

data class EqPreset(
    val name: String,
    val bands: List<Int>,
    val bassBoost: Int
)

val BuiltInEqPresets = listOf(
    EqPreset("Normal", listOf(0, 0, 0, 0, 0), 20),
    EqPreset("Bas Güçlü", listOf(75, 55, 5, -10, -5), 85),
    EqPreset("Pop", listOf(-15, 25, 55, 35, -10), 40),
    EqPreset("Rock", listOf(55, 25, -15, 35, 65), 60),
    EqPreset("Caz", listOf(35, 15, -10, 20, 45), 35),
    EqPreset("Elektronik", listOf(65, 40, -5, 25, 55), 80),
    EqPreset("Vokal", listOf(-25, 10, 65, 55, 10), 15),
    EqPreset("Akustik", listOf(40, 20, 15, 35, 30), 30)
)

data class ListeningStats(
    val totalPlays: Int = 0,
    val totalMinutes: Int = 0,
    val downloadedCount: Int = 0,
    val storageUsedMb: Float = 0f,
    val streakDays: Int = 0,
    val weeklyMinutes: List<Int> = List(7) { 0 },
    val topGenres: List<Pair<String, Int>> = emptyList(),
    val recentTrackTitles: List<String> = emptyList()
)

data class AiTrackSuggestion(
    val title: String,
    val artist: String,
    val genre: String,
    val reason: String
)

fun formatDuration(ms: Long): String {
    if (ms <= 0L) return "0:00"
    val totalSeconds = (ms / 1000L).toInt()
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return String.format("%d:%02d", minutes, seconds)
}
