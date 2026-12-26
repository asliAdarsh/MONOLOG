package com.example.data.remote

import android.util.Log
import com.example.data.model.AiMatchResult
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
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

data class AiTitleSuggestion(
    val title: String,
    val mediaType: MediaType,
    val releaseYear: Int?,
    val relevancePercent: Int,
    val explanation: String,
)

class AiSearchRepository {

    private val storyIdentificationSchema = Schema.obj(
        properties = mapOf(
            "matches" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Exact official English release title without release year or extra parentheticals"),
                        "mediaType" to Schema.string(description = "Exact medium: MOVIE, TV_SHOW, or ANIME"),
                        "releaseYear" to Schema.integer(description = "4-digit initial release year, or 0 if unknown"),
                        "relevancePercent" to Schema.integer(description = "Match relevance score from 1 to 100"),
                        "explanation" to Schema.string(description = "Concise 1-2 sentence explanation of why this title matches the story, plot, or mood query"),
                    ),
                ),
                description = "Up to 6 real-world titles that best fit the story query, ordered highest relevance first",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel, schema: Schema) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = schema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryStoryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW, storyIdentificationSchema),
        )
    }

    private val fallbackStoryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL, storyIdentificationSchema),
        )
    }

    suspend fun identifyMatchingStories(
        query: String,
        filter: ExploreFilterState,
        minThreshold: Int,
    ): Result<List<AiTitleSuggestion>> {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return Result.success(emptyList())

        return try {
            val constraints = buildList {
                filter.selectedMediaType?.let { add("Required mediaType: ${it.name} ONLY.") }
                filter.selectedGenre?.let { add("Required genre/theme: $it.") }
                filter.selectedPlatform?.let { add("Preferred streaming platform: $it.") }
                filter.yearFrom?.let { add("Released in or after $it.") }
                filter.yearTo?.let { add("Released in or before $it.") }
                filter.minRating?.let { add("Well-regarded titles rated at least $it/10.") }
            }.joinToString(" ")

            val prompt = """
                You are MONOLOG's film, TV series, and anime story-identification engine.
                A user is searching by describing a plot, remembered scene, premise, or mood:
                Query: "$cleanQuery"
                ${if (constraints.isNotBlank()) "Constraints: $constraints" else ""}

                Identify up to 6 real-world Movies, TV Shows, or Anime that match this description.
                Rules:
                - If the user describes a specific plot or remembered premise (even loosely phrased), put the exact canonical title first with high relevancePercent (85-100).
                - Respect explicit medium hints in the query (e.g., "a movie", "an anime", "a TV show", "a series") unless overridden by Constraints.
                - Use exact mediaType values: "MOVIE", "TV_SHOW", or "ANIME" (use "ANIME" for Japanese animation, "MOVIE" for feature films, "TV_SHOW" for live-action or non-anime television series).
                - Provide the exact official English release title without years or parenthetical notes.
                - Only include titles with relevancePercent >= $minThreshold, ordered highest relevancePercent first.
            """.trimIndent()

            val jsonString = runWithFallback(
                primary = primaryStoryModel,
                fallback = fallbackStoryModel,
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buffer.append(delta)
                    }
                }
                buffer.toString()
            }

            if (jsonString.isBlank()) {
                return Result.failure(IllegalStateException("Gemini returned an empty response."))
            }

            val root = JSONObject(jsonString)
            val arr = root.optJSONArray("matches") ?: return Result.success(emptyList())
            val parsed = buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val title = obj.optString("title").trim()
                    if (title.isBlank()) continue
                    val mediaType = parseMediaTypeToken(obj.optString("mediaType"))
                    if (filter.selectedMediaType != null && mediaType != filter.selectedMediaType) continue
                    val year = obj.optInt("releaseYear", 0).takeIf { it in 1900..2100 }
                    val score = obj.optInt("relevancePercent", 0).coerceIn(1, 100)
                    if (score < minThreshold) continue
                    val explanation = obj.optString("explanation").trim().ifBlank {
                        "Matches the plot and themes described in your query."
                    }
                    add(
                        AiTitleSuggestion(
                            title = title,
                            mediaType = mediaType,
                            releaseYear = year,
                            relevancePercent = score,
                            explanation = explanation,
                        ),
                    )
                }
            }
            Result.success(parsed.sortedByDescending { it.relevancePercent })
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Gemini AI story identification timed out", e)
            Result.failure(IllegalStateException("AI story search timed out. Please try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Gemini AI story identification failed", e)
            Result.failure(e)
        }
    }

    fun offlineMatch(
        query: String,
        candidates: List<MediaEntry>,
        minThreshold: Int,
    ): List<AiMatchResult> {
        val tokens = query.lowercase()
            .split(Regex("[^a-z0-9]+"))
            .filter { it.length >= 3 && it !in STOP_WORDS }
            .distinct()
        if (tokens.isEmpty()) return emptyList()

        return candidates.mapNotNull { entry ->
            val matchedSignals = mutableListOf<String>()
            var score = 0

            val synopsisLower = entry.synopsis.lowercase()
            val titleLower = entry.title.lowercase()
            val directorLower = entry.director.lowercase()

            tokens.forEach { token ->
                if (token in titleLower) {
                    score += 24
                    matchedSignals.add("title")
                }
                val matchingMoods = entry.moodTags.filter { token in it.lowercase() }
                if (matchingMoods.isNotEmpty()) {
                    score += 26
                    matchedSignals.addAll(matchingMoods)
                }
                val matchingGenres = entry.genres.filter { token in it.lowercase() }
                if (matchingGenres.isNotEmpty()) {
                    score += 22
                    matchedSignals.addAll(matchingGenres)
                }
                if (token in synopsisLower) {
                    score += 18
                    matchedSignals.add("synopsis theme '$token'")
                }
                if (token in directorLower) {
                    score += 15
                    matchedSignals.add(entry.director)
                }
            }

            val qLower = query.lowercase()
            entry.moodTags.forEach { mood ->
                if (mood.lowercase() in qLower) {
                    score += 32
                    matchedSignals.add(mood)
                }
            }
            if ("time" in qLower && ("Time Travel" in entry.genres || "time" in synopsisLower)) {
                score += 22
            }

            val normalized = score.coerceAtMost(98)
            if (normalized >= minThreshold && matchedSignals.isNotEmpty()) {
                val distinctSignals = matchedSignals.distinct().take(3).joinToString(", ")
                AiMatchResult(
                    entry = entry,
                    relevancePercent = normalized,
                    explanation = "Offline match via $distinctSignals across ${entry.mediaType.label.lowercase()} metadata.",
                    fromOfflineFallback = true,
                )
            } else {
                null
            }
        }.sortedByDescending { it.relevancePercent }
    }

    private fun parseMediaTypeToken(raw: String): MediaType = when (raw.trim().uppercase()) {
        "ANIME" -> MediaType.ANIME
        "TV_SHOW", "TV", "SERIES", "TV SERIES" -> MediaType.TV_SHOW
        else -> MediaType.MOVIE
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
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

    companion object {
        private const val TAG = "AiSearchRepo"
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
            "deadline exceeded",
        )
        private val STOP_WORDS = setOf(
            "the", "and", "for", "that", "this", "with", "from", "into", "when", "they",
            "them", "their", "which", "where", "what", "who", "was", "were", "are", "have",
            "has", "had", "about", "movie", "film", "show", "series", "anime", "story",
        )
    }
}
