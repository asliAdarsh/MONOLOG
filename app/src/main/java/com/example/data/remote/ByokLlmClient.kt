package com.example.data.remote

import com.example.data.model.ByokProvider
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaType
import com.example.data.model.OpenCodePlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID
import java.util.concurrent.TimeUnit

class ByokLlmClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS)
        .build(),
) {
    // OpenCode requires a stable session header to route requests efficiently.
    private val openCodeSessionId: String = UUID.randomUUID().toString()

    suspend fun identifyMatchingStories(
        provider: ByokProvider,
        apiKey: String,
        model: String,
        customBaseUrl: String,
        query: String,
        filter: ExploreFilterState,
        minThreshold: Int,
        openCodePlan: OpenCodePlan = OpenCodePlan.ZEN,
    ): Result<List<AiTitleSuggestion>> = withContext(Dispatchers.IO) {
        if (provider == ByokProvider.BUILT_IN) {
            return@withContext Result.failure(IllegalArgumentException("Use built-in AI repository for BUILT_IN provider."))
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Add an API key for ${provider.label} in More → AI Search."))
        }
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return@withContext Result.success(emptyList())

        val resolvedModel = model.trim().ifBlank { provider.effectiveCuratedModels(openCodePlan).firstOrNull().orEmpty() }
        if (resolvedModel.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Choose or enter a model ID for ${provider.label}."))
        }

        val baseUrl = resolveAndValidateBaseUrl(provider, customBaseUrl, openCodePlan)
            .getOrElse { return@withContext Result.failure(it) }

        val prompt = buildStoryPrompt(cleanQuery, filter, minThreshold)

        val rawResponseResult = when (provider) {
            ByokProvider.ANTHROPIC -> callAnthropic(baseUrl, cleanKey, resolvedModel, prompt)
            ByokProvider.GEMINI -> callGeminiRest(baseUrl, cleanKey, resolvedModel, prompt)
            else -> callOpenAiCompatible(provider, baseUrl, cleanKey, resolvedModel, prompt)
        }

        rawResponseResult.mapCatching { rawText ->
            parseSuggestionsFromText(rawText, filter, minThreshold)
        }
    }

    suspend fun testConnection(
        provider: ByokProvider,
        apiKey: String,
        model: String,
        customBaseUrl: String,
        openCodePlan: OpenCodePlan = OpenCodePlan.ZEN,
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Enter an API key first."))
        }
        val resolvedModel = model.trim().ifBlank { provider.effectiveCuratedModels(openCodePlan).firstOrNull().orEmpty() }
        if (resolvedModel.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Enter a model ID first."))
        }
        val baseUrl = resolveAndValidateBaseUrl(provider, customBaseUrl, openCodePlan)
            .getOrElse { return@withContext Result.failure(it) }

        val testPrompt = """Return strictly JSON: {"ok":true,"matches":[]}"""
        val res = when (provider) {
            ByokProvider.ANTHROPIC -> callAnthropic(baseUrl, cleanKey, resolvedModel, testPrompt)
            ByokProvider.GEMINI -> callGeminiRest(baseUrl, cleanKey, resolvedModel, testPrompt)
            else -> callOpenAiCompatible(provider, baseUrl, cleanKey, resolvedModel, testPrompt)
        }
        val targetLabel = if (provider == ByokProvider.OPENCODE) openCodePlan.label else provider.shortLabel
        res.map { "Connected to $targetLabel ($resolvedModel)" }
    }

    suspend fun fetchAvailableModels(
        provider: ByokProvider,
        apiKey: String,
        openCodePlan: OpenCodePlan = OpenCodePlan.ZEN,
        customBaseUrl: String = "",
    ): Result<List<String>> = withContext(Dispatchers.IO) {
        if (provider == ByokProvider.BUILT_IN) {
            return@withContext Result.success(provider.curatedModels)
        }
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Enter an API key first to load your plan models."))
        }
        val baseUrl = resolveAndValidateBaseUrl(provider, customBaseUrl, openCodePlan)
            .getOrElse { return@withContext Result.failure(it) }

        runCatching {
            val endpoint = "${baseUrl.trimEnd('/')}/models"
            val reqBuilder = Request.Builder().url(endpoint).get()
            when (provider) {
                ByokProvider.ANTHROPIC -> reqBuilder
                    .addHeader("x-api-key", cleanKey)
                    .addHeader("anthropic-version", "2023-06-01")
                ByokProvider.GEMINI -> reqBuilder
                    .addHeader("x-goog-api-key", cleanKey)
                else -> reqBuilder
                    .addHeader("Authorization", "Bearer $cleanKey")
                    .apply {
                        if (provider == ByokProvider.OPENCODE) {
                            addHeader("x-opencode-session", openCodeSessionId)
                        }
                        if (provider == ByokProvider.OPENROUTER) {
                            addHeader("X-Title", "MONOLOG")
                        }
                    }
            }

            httpClient.newCall(reqBuilder.build()).execute().use { resp ->
                val raw = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val label = if (provider == ByokProvider.OPENCODE) openCodePlan.label else provider.shortLabel
                    throw IllegalStateException("$label HTTP ${resp.code}: ${extractErrorMessage(raw)}")
                }
                val parsed = when (provider) {
                    ByokProvider.GEMINI -> parseGeminiModels(raw)
                    else -> parseOpenAiStyleModels(raw)
                }
                if (parsed.isEmpty()) {
                    throw IllegalStateException("No models returned by endpoint.")
                }
                parsed
            }
        }
    }

    private fun parseOpenAiStyleModels(raw: String): List<String> {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("data") ?: root.optJSONArray("models") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val id = obj.optString("id").trim().ifBlank { obj.optString("name").trim() }
                if (id.isNotBlank()) add(id)
            }
        }.distinct().sorted()
    }

    private fun parseGeminiModels(raw: String): List<String> {
        val arr = JSONObject(raw).optJSONArray("models") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val methods = obj.optJSONArray("supportedGenerationMethods")
                val supportsGenerate = if (methods == null) {
                    true
                } else {
                    (0 until methods.length()).any { idx ->
                        methods.optString(idx) == "generateContent"
                    }
                }
                if (!supportsGenerate) continue
                val name = obj.optString("name").trim().removePrefix("models/")
                if (name.isNotBlank()) add(name)
            }
        }.distinct().sorted()
    }

    private fun resolveAndValidateBaseUrl(
        provider: ByokProvider,
        customBaseUrl: String,
        openCodePlan: OpenCodePlan = OpenCodePlan.ZEN,
    ): Result<String> {
        val raw = when (provider) {
            ByokProvider.CUSTOM -> customBaseUrl.trim()
            else -> customBaseUrl.trim().ifBlank { provider.effectiveBaseUrl(openCodePlan) }
        }.trimEnd('/')

        if (raw.isBlank()) {
            return Result.failure(IllegalArgumentException("Enter an HTTPS base URL (e.g., https://api.example.com/v1)."))
        }
        if (!raw.startsWith("https://", ignoreCase = true)) {
            return Result.failure(IllegalArgumentException("Only HTTPS endpoints are allowed for API key security."))
        }
        return Result.success(raw)
    }

    private fun callOpenAiCompatible(
        provider: ByokProvider,
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
    ): Result<String> = runCatching {
        val endpoint = if (baseUrl.endsWith("/chat/completions")) baseUrl else "$baseUrl/chat/completions"
        val messages = JSONArray()
            .put(JSONObject().put("role", "system").put("content", "Respond with valid JSON only. No markdown fences."))
            .put(JSONObject().put("role", "user").put("content", prompt))
        val bodyJson = JSONObject()
            .put("model", model)
            .put("messages", messages)
            .put("temperature", 0.2)
            .apply {
                if (provider == ByokProvider.OPENAI || provider == ByokProvider.DEEPSEEK) {
                    put("response_format", JSONObject().put("type", "json_object"))
                }
            }

        val reqBuilder = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
        if (provider == ByokProvider.OPENCODE) {
            reqBuilder.addHeader("x-opencode-session", openCodeSessionId)
        }
        if (provider == ByokProvider.OPENROUTER) {
            reqBuilder.addHeader("X-Title", "MONOLOG")
        }

        httpClient.newCall(reqBuilder.build()).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("${provider.shortLabel} HTTP ${resp.code}: ${extractErrorMessage(raw)}")
            }
            val root = JSONObject(raw)
            val content = root.optJSONArray("choices")
                ?.optJSONObject(0)
                ?.optJSONObject("message")
                ?.optString("content")
                .orEmpty()
            if (content.isBlank()) throw IllegalStateException("${provider.shortLabel} returned an empty response.")
            content
        }
    }

    private fun callAnthropic(
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
    ): Result<String> = runCatching {
        val endpoint = if (baseUrl.endsWith("/messages")) baseUrl else "$baseUrl/messages"
        val bodyJson = JSONObject()
            .put("model", model)
            .put("max_tokens", 1500)
            .put("system", "Respond with valid JSON only. No markdown fences.")
            .put(
                "messages",
                JSONArray().put(
                    JSONObject().put("role", "user").put("content", prompt),
                ),
            )

        val req = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("x-api-key", apiKey)
            .addHeader("anthropic-version", "2023-06-01")
            .addHeader("Content-Type", "application/json")
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Anthropic HTTP ${resp.code}: ${extractErrorMessage(raw)}")
            }
            val contentArr = JSONObject(raw).optJSONArray("content") ?: JSONArray()
            val text = buildString {
                for (i in 0 until contentArr.length()) {
                    val part = contentArr.optJSONObject(i) ?: continue
                    if (part.optString("type") == "text") append(part.optString("text"))
                }
            }
            if (text.isBlank()) throw IllegalStateException("Anthropic returned an empty response.")
            text
        }
    }

    private fun callGeminiRest(
        baseUrl: String,
        apiKey: String,
        model: String,
        prompt: String,
    ): Result<String> = runCatching {
        val safeModel = model.removePrefix("models/")
        val endpoint = "$baseUrl/models/$safeModel:generateContent"
        val bodyJson = JSONObject()
            .put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt)),
                    ),
                ),
            )
            .put(
                "generationConfig",
                JSONObject()
                    .put("responseMimeType", "application/json")
                    .put("temperature", 0.2),
            )

        val req = Request.Builder()
            .url(endpoint)
            .post(bodyJson.toString().toRequestBody(JSON_MEDIA_TYPE))
            .addHeader("x-goog-api-key", apiKey)
            .addHeader("Content-Type", "application/json")
            .build()

        httpClient.newCall(req).execute().use { resp ->
            val raw = resp.body?.string().orEmpty()
            if (!resp.isSuccessful) {
                throw IllegalStateException("Gemini HTTP ${resp.code}: ${extractErrorMessage(raw)}")
            }
            val root = JSONObject(raw)
            val text = root.optJSONArray("candidates")
                ?.optJSONObject(0)
                ?.optJSONObject("content")
                ?.optJSONArray("parts")
                ?.optJSONObject(0)
                ?.optString("text")
                .orEmpty()
            if (text.isBlank()) throw IllegalStateException("Gemini returned an empty response.")
            text
        }
    }

    private fun buildStoryPrompt(
        cleanQuery: String,
        filter: ExploreFilterState,
        minThreshold: Int,
    ): String {
        val constraints = buildList {
            filter.selectedMediaType?.let { add("Required mediaType: ${it.name} ONLY.") }
            filter.selectedGenre?.let { add("Required genre/theme: $it.") }
            filter.selectedPlatform?.let { add("Preferred streaming platform: $it.") }
            filter.yearFrom?.let { add("Released in or after $it.") }
            filter.yearTo?.let { add("Released in or before $it.") }
            filter.minRating?.let { add("Rated at least $it/10.") }
        }.joinToString(" ")

        return """
            You are MONOLOG's film, TV series, and anime story-identification engine.
            User query: "$cleanQuery"
            ${if (constraints.isNotBlank()) "Constraints: $constraints" else ""}

            Return ONLY valid JSON matching this schema:
            {
              "matches": [
                {
                  "title": "Exact official English release title without year",
                  "mediaType": "MOVIE" | "TV_SHOW" | "ANIME",
                  "releaseYear": 2010,
                  "relevancePercent": 92,
                  "explanation": "Concise 1-2 sentence reason this matches."
                }
              ]
            }
            Include up to 6 real-world matches with relevancePercent >= $minThreshold, highest first.
        """.trimIndent()
    }

    internal fun parseSuggestionsFromText(
        rawText: String,
        filter: ExploreFilterState,
        minThreshold: Int,
    ): List<AiTitleSuggestion> {
        val cleaned = rawText
            .trim()
            .removePrefix("```json")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val start = cleaned.indexOf('{')
        val end = cleaned.lastIndexOf('}')
        if (start == -1 || end <= start) {
            throw IllegalStateException("Model did not return valid JSON matches.")
        }
        val root = JSONObject(cleaned.substring(start, end + 1))
        val arr = root.optJSONArray("matches") ?: return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val title = obj.optString("title").trim()
                if (title.isBlank()) continue
                val mediaType = when (obj.optString("mediaType").trim().uppercase()) {
                    "ANIME" -> MediaType.ANIME
                    "TV_SHOW", "TV", "SERIES", "TV SERIES" -> MediaType.TV_SHOW
                    else -> MediaType.MOVIE
                }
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
        }.sortedByDescending { it.relevancePercent }
    }

    private fun extractErrorMessage(raw: String): String {
        val parsed = runCatching {
            val obj = JSONObject(raw)
            obj.optJSONObject("error")?.optString("message")?.takeIf { it.isNotBlank() }
                ?: obj.optString("message").takeIf { it.isNotBlank() }
        }.getOrNull()
        return (parsed ?: raw.ifBlank { "Request failed" }).take(160)
    }

    companion object {
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    }
}
