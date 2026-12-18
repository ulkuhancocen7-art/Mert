package com.example.ai

import android.util.Log
import com.example.core.AppLanguage
import com.example.data.AiTrackSuggestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "DalgaAiRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class AiRecommendationRepository {
    private val recommendationsSchema = Schema.obj(
        properties = mapOf(
            "curatorNote" to Schema.string(description = "A short 1-sentence DJ introduction matching the mood"),
            "tracks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Real popular song title"),
                        "artist" to Schema.string(description = "Exact recording artist name"),
                        "genre" to Schema.string(description = "Music genre"),
                        "reason" to Schema.string(description = "Short reason why this track fits the mood and history")
                    )
                ),
                description = "List of 6 real song recommendations"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = recommendationsSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary AI model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary AI model transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateRecommendations(
        mood: String,
        extraNote: String,
        recentTracks: List<String>,
        topGenres: List<String>,
        language: AppLanguage
    ): Pair<String, List<AiTrackSuggestion>> {
        val langLabel = if (language == AppLanguage.TR) "Turkish" else "English"
        val historyContext = if (recentTracks.isEmpty()) {
            "New listener with no history yet; mix beloved Turkish and global hits."
        } else {
            "Recent tracks: ${recentTracks.take(8).joinToString(", ")}. Top genres: ${topGenres.take(4).joinToString(", ")}."
        }
        val customNote = extraNote.trim().takeIf { it.isNotEmpty() }?.let { "User extra request: $it." } ?: ""

        val prompt = """
            You are Dalga AI DJ, an expert music curator.
            Respond in $langLabel for curatorNote and each track's reason.
            Recommend 6 real, well-known songs available on iTunes/Apple Music that fit the mood "$mood".
            $historyContext
            $customNote
            Keep song titles and artist names accurate so the user can search and download previews immediately.
        """.trimIndent()

        val rawJson = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            buffer.toString()
        }

        if (rawJson.isBlank()) {
            throw IllegalStateException("AI returned an empty response.")
        }

        val json = JSONObject(rawJson)
        val note = json.optString("curatorNote", "")
        val arr = json.optJSONArray("tracks") ?: error("Missing tracks array in AI JSON.")
        val suggestions = buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val title = obj.optString("title").trim()
                val artist = obj.optString("artist").trim()
                if (title.isNotBlank() && artist.isNotBlank()) {
                    add(
                        AiTrackSuggestion(
                            title = title,
                            artist = artist,
                            genre = obj.optString("genre", "Music"),
                            reason = obj.optString("reason", "")
                        )
                    )
                }
            }
        }
        return note to suggestions
    }
}
