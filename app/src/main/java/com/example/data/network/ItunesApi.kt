package com.example.data.network

import com.example.data.Track
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ItunesSearchResponse(
    val resultCount: Int = 0,
    val results: List<ItunesTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class ItunesTrackDto(
    val trackId: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val collectionName: String? = null,
    val primaryGenreName: String? = null,
    val releaseDate: String? = null,
    val trackTimeMillis: Long? = null,
    val artworkUrl100: String? = null,
    val previewUrl: String? = null
) {
    fun toTrack(): Track? {
        val id = trackId ?: return null
        val title = trackName?.takeIf { it.isNotBlank() } ?: return null
        val preview = previewUrl?.takeIf { it.startsWith("http") } ?: return null
        val highResArt = artworkUrl100
            ?.replace("100x100bb", "600x600bb")
            ?.replace("100x100", "600x600")
        val year = releaseDate?.take(4) ?: ""
        return Track(
            id = "itunes_$id",
            title = title,
            artist = artistName ?: "Unknown Artist",
            album = collectionName ?: "Single",
            genre = primaryGenreName ?: "Music",
            year = year,
            durationMs = trackTimeMillis ?: 30_000L,
            artworkUrl = highResArt,
            streamUrl = preview,
            isImportedLocal = false
        )
    }
}

interface ItunesApiService {
    @GET("search")
    suspend fun searchTracks(
        @Query("term") term: String,
        @Query("media") media: String = "music",
        @Query("entity") entity: String = "song",
        @Query("limit") limit: Int = 24,
        @Query("country") country: String = "TR"
    ): ItunesSearchResponse
}

class MusicCatalogRepository {
    val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val api: ItunesApiService by lazy {
        Retrofit.Builder()
            .baseUrl("https://itunes.apple.com/")
            .client(httpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(ItunesApiService::class.java)
    }

    suspend fun search(query: String, country: String = "TR", limit: Int = 24): List<Track> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.isEmpty()) return@withContext emptyList()
            val response = api.searchTracks(term = trimmed, limit = limit, country = country)
            response.results.mapNotNull { it.toTrack() }
        }
}
