package com.example.data

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.db.DalgaDao
import com.example.data.db.DownloadedTrackEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

class DownloadRepository(
    private val context: Context,
    private val dao: DalgaDao,
    private val httpClient: OkHttpClient
) {
    private val downloadsDir: File
        get() = File(context.filesDir, "downloads").apply { if (!exists()) mkdirs() }

    private val artworkDir: File
        get() = File(context.filesDir, "artwork").apply { if (!exists()) mkdirs() }

    suspend fun downloadTrack(
        track: Track,
        onProgress: (Float) -> Unit
    ): Result<DownloadedTrackEntity> = withContext(Dispatchers.IO) {
        try {
            val url = track.streamUrl ?: return@withContext Result.failure(
                IllegalStateException("No downloadable audio stream URL available.")
            )
            val safeId = track.id.replace(Regex("[^a-zA-Z0-9_-]"), "_")
            val audioFile = File(downloadsDir, "$safeId.m4a")
            val tempFile = File(downloadsDir, "$safeId.m4a.tmp")

            val request = Request.Builder().url(url).build()
            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException("HTTP ${response.code}")
                    )
                }
                val body = response.body ?: return@withContext Result.failure(
                    IllegalStateException("Empty response body")
                )
                val contentLength = body.contentLength()
                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        val buffer = ByteArray(8 * 1024)
                        var totalBytes = 0L
                        var read: Int
                        while (input.read(buffer).also { read = it } != -1) {
                            output.write(buffer, 0, read)
                            totalBytes += read
                            if (contentLength > 0L) {
                                onProgress((totalBytes.toFloat() / contentLength).coerceIn(0f, 0.92f))
                            }
                        }
                        output.flush()
                    }
                }
            }

            if (audioFile.exists()) audioFile.delete()
            tempFile.renameTo(audioFile)

            // Download album artwork locally so offline mode displays real covers
            var localArtPath: String? = null
            if (!track.artworkUrl.isNullOrBlank()) {
                runCatching {
                    val artFile = File(artworkDir, "$safeId.jpg")
                    val artReq = Request.Builder().url(track.artworkUrl).build()
                    httpClient.newCall(artReq).execute().use { res ->
                        if (res.isSuccessful) {
                            res.body?.byteStream()?.use { inp ->
                                FileOutputStream(artFile).use { out -> inp.copyTo(out) }
                            }
                            if (artFile.exists() && artFile.length() > 0) {
                                localArtPath = artFile.absolutePath
                            }
                        }
                    }
                }
            }

            onProgress(1f)

            val entity = DownloadedTrackEntity(
                id = track.id,
                title = track.title,
                artist = track.artist,
                album = track.album,
                genre = track.genre,
                year = track.year,
                durationMs = track.durationMs.coerceAtLeast(30_000L),
                artworkUrl = track.artworkUrl,
                localAudioPath = audioFile.absolutePath,
                localArtworkPath = localArtPath,
                fileSizeBytes = audioFile.length(),
                isImportedLocal = false
            )
            dao.insertDownloadedTrack(entity)
            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importLocalAudio(uri: Uri): Result<DownloadedTrackEntity> =
        withContext(Dispatchers.IO) {
            try {
                val id = "local_${UUID.randomUUID().toString().take(8)}"
                val displayName = resolveDisplayName(uri) ?: "Audio Track"
                val destFile = File(downloadsDir, "$id.m4a")

                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(destFile).use { output -> input.copyTo(output) }
                } ?: return@withContext Result.failure(IllegalStateException("Cannot open selected audio file"))

                var title = displayName.substringBeforeLast('.')
                var artist = "Local Audio"
                var album = "Device Library"
                var genre = "Local"
                var durationMs = 0L
                var year = ""
                var artPath: String? = null

                runCatching {
                    val retriever = MediaMetadataRetriever()
                    retriever.setDataSource(destFile.absolutePath)
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                        ?.takeIf { it.isNotBlank() }?.let { title = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                        ?.takeIf { it.isNotBlank() }?.let { artist = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                        ?.takeIf { it.isNotBlank() }?.let { album = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                        ?.takeIf { it.isNotBlank() }?.let { genre = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_YEAR)
                        ?.takeIf { it.isNotBlank() }?.let { year = it }
                    retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull()?.let { durationMs = it }
                    retriever.embeddedPicture?.let { bytes ->
                        val artFile = File(artworkDir, "$id.jpg")
                        FileOutputStream(artFile).use { it.write(bytes) }
                        artPath = artFile.absolutePath
                    }
                    retriever.release()
                }

                val entity = DownloadedTrackEntity(
                    id = id,
                    title = title,
                    artist = artist,
                    album = album,
                    genre = genre,
                    year = year,
                    durationMs = durationMs,
                    artworkUrl = null,
                    localAudioPath = destFile.absolutePath,
                    localArtworkPath = artPath,
                    fileSizeBytes = destFile.length(),
                    isImportedLocal = true
                )
                dao.insertDownloadedTrack(entity)
                Result.success(entity)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun exportTrackToUri(track: Track, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val path = track.localAudioPath
                    ?: return@withContext Result.failure(IllegalStateException("Track not downloaded locally"))
                val source = File(path)
                if (!source.exists()) {
                    return@withContext Result.failure(IllegalStateException("Downloaded file not found"))
                }
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    source.inputStream().use { inp -> inp.copyTo(out) }
                } ?: return@withContext Result.failure(IllegalStateException("Cannot write destination"))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    suspend fun deleteTrack(track: Track) = withContext(Dispatchers.IO) {
        track.localAudioPath?.let { runCatching { File(it).delete() } }
        track.localArtworkPath?.let { runCatching { File(it).delete() } }
        dao.deleteDownloadedTrack(track.id)
    }

    private fun resolveDisplayName(uri: Uri): String? {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull()
    }
}
