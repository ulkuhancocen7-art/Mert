package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.Track

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val year: String,
    val durationMs: Long,
    val artworkUrl: String?,
    val localAudioPath: String,
    val localArtworkPath: String?,
    val fileSizeBytes: Long,
    val isImportedLocal: Boolean,
    val downloadedAt: Long = System.currentTimeMillis()
) {
    fun toTrack(): Track = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        year = year,
        durationMs = durationMs,
        artworkUrl = artworkUrl,
        streamUrl = null,
        localAudioPath = localAudioPath,
        localArtworkPath = localArtworkPath,
        fileSizeBytes = fileSizeBytes,
        isImportedLocal = isImportedLocal
    )
}

@Entity(tableName = "play_history")
data class PlayHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val title: String,
    val artist: String,
    val genre: String,
    val durationMs: Long,
    val playedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "playlist_tracks", primaryKeys = ["playlistId", "trackId"])
data class PlaylistTrackEntity(
    val playlistId: Long,
    val trackId: String,
    val addedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val label: String,
    val hour: Int,
    val minute: Int,
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)
