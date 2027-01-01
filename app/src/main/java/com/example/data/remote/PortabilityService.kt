package com.example.data.remote

import com.example.data.model.AddonPlatform
import com.example.data.model.DiscussionComment
import com.example.data.model.DiscussionThread
import com.example.data.model.DuplicateStrategy
import com.example.data.model.ImportCandidate
import com.example.data.model.ImportPreview
import com.example.data.model.JsonImportPreview
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.PlaylistCollection
import com.example.data.model.PlaylistSortMode
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class PortabilityService {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    fun exportFullJson(
        prefs: UserPreferences,
        states: List<UserMediaState>,
        playlists: List<PlaylistCollection>,
        discussions: List<DiscussionThread>,
        comments: List<DiscussionComment>,
    ): String {
        val root = JSONObject()
        root.put("app", "MONOLOG")
        root.put("version", 1)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).format(Date()))

        val prefsObj = JSONObject().apply {
            put("displayName", prefs.displayName)
            put("handle", prefs.handle)
            put("bio", prefs.bio)
            put("favoriteMedium", prefs.favoriteMedium)
            put("themeMode", prefs.themeMode.name)
            put("accentColor", prefs.accentColor.name)
            put("viewMode", prefs.viewMode.name)
            put("grayscaleArtwork", prefs.grayscaleArtwork)
            put("compactDensity", prefs.compactDensity)
            put("defaultSort", prefs.defaultSort.name)
            put("reduceMotion", prefs.reduceMotion)
            put("fontScale", prefs.fontScale.toDouble())
            put("blurSpoilers", prefs.blurSpoilers)
            put("hideRatingsOnCards", prefs.hideRatingsOnCards)
            put("aiMatchThreshold", prefs.aiMatchThreshold)
            put("aiIncludePlanToWatch", prefs.aiIncludePlanToWatch)
        }
        root.put("preferences", prefsObj)

        val statesArr = JSONArray()
        states.forEach { st ->
            statesArr.put(
                JSONObject().apply {
                    put("mediaId", st.mediaId)
                    if (st.statusTag != null) put("statusTag", st.statusTag.label)
                    if (st.rating != null) put("rating", st.rating)
                    put("reviewText", st.reviewText)
                    put("updatedAtEpochMs", st.updatedAtEpochMs)
                },
            )
        }
        root.put("mediaStates", statesArr)

        val plArr = JSONArray()
        playlists.forEach { pl ->
            plArr.put(
                JSONObject().apply {
                    put("id", pl.id)
                    put("name", pl.name)
                    put("sortMode", pl.sortMode.name)
                    put("mediaIds", JSONArray(pl.mediaIds))
                    put("updatedAtEpochMs", pl.updatedAtEpochMs)
                },
            )
        }
        root.put("playlists", plArr)

        val discArr = JSONArray()
        discussions.forEach { d ->
            discArr.put(
                JSONObject().apply {
                    put("id", d.id)
                    put("mediaId", d.mediaId)
                    put("mediaType", d.mediaType.label)
                    put("title", d.title)
                    put("body", d.body)
                    put("authorName", d.authorName)
                    put("hasSpoiler", d.hasSpoiler)
                    put("upvoteCount", d.upvoteCount)
                    put("upvotedByUser", d.upvotedByUser)
                    put("replyCount", d.replyCount)
                    put("createdAtEpochMs", d.createdAtEpochMs)
                    put("isSeeded", d.isSeeded)
                },
            )
        }
        root.put("discussions", discArr)

        val commentArr = JSONArray()
        comments.forEach { c ->
            commentArr.put(
                JSONObject().apply {
                    put("id", c.id)
                    if (c.discussionId != null) put("discussionId", c.discussionId)
                    put("mediaId", c.mediaId)
                    if (c.parentCommentId != null) put("parentCommentId", c.parentCommentId)
                    put("authorName", c.authorName)
                    put("body", c.body)
                    put("hasSpoiler", c.hasSpoiler)
                    put("likeCount", c.likeCount)
                    put("likedByUser", c.likedByUser)
                    put("createdAtEpochMs", c.createdAtEpochMs)
                },
            )
        }
        root.put("comments", commentArr)

        return root.toString(2)
    }

    fun previewFullJsonImport(rawJson: String): Result<JsonImportPreview> = try {
        val root = JSONObject(rawJson)
        val states = root.optJSONArray("mediaStates")?.length() ?: 0
        val playlists = root.optJSONArray("playlists")?.length() ?: 0
        val discussions = root.optJSONArray("discussions")?.length() ?: 0
        val comments = root.optJSONArray("comments")?.length() ?: 0
        val exportedAt = root.optString("exportedAt").ifBlank { "Unknown date" }
        if (states == 0 && playlists == 0 && discussions == 0 && !root.has("preferences")) {
            Result.failure(IllegalArgumentException("JSON does not contain valid MONOLOG library data."))
        } else {
            Result.success(
                JsonImportPreview(
                    rawJson = rawJson,
                    mediaStateCount = states,
                    playlistCount = playlists,
                    discussionCount = discussions,
                    commentCount = comments,
                    exportedAtLabel = exportedAt,
                ),
            )
        }
    } catch (e: Exception) {
        Result.failure(IllegalArgumentException("Invalid JSON format: ${e.localizedMessage}"))
    }

    data class ParsedFullBackup(
        val states: List<UserMediaState>,
        val playlists: List<PlaylistCollection>,
        val discussions: List<DiscussionThread>,
        val comments: List<DiscussionComment>,
    )

    fun parseFullJsonBackup(rawJson: String): ParsedFullBackup {
        val root = JSONObject(rawJson)
        val states = mutableListOf<UserMediaState>()
        val sArr = root.optJSONArray("mediaStates")
        if (sArr != null) {
            for (i in 0 until sArr.length()) {
                val o = sArr.optJSONObject(i) ?: continue
                val mediaId = o.optString("mediaId")
                if (mediaId.isBlank()) continue
                states.add(
                    UserMediaState(
                        mediaId = mediaId,
                        statusTag = StatusTag.fromLabel(o.optString("statusTag").ifBlank { null }),
                        rating = if (o.has("rating") && !o.isNull("rating")) o.optInt("rating").coerceIn(1, 10) else null,
                        reviewText = o.optString("reviewText"),
                        updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis()),
                    ),
                )
            }
        }

        val playlists = mutableListOf<PlaylistCollection>()
        val pArr = root.optJSONArray("playlists")
        if (pArr != null) {
            for (i in 0 until pArr.length()) {
                val o = pArr.optJSONObject(i) ?: continue
                val id = o.optString("id").ifBlank { "pl_${System.currentTimeMillis()}_$i" }
                val idsArr = o.optJSONArray("mediaIds")
                val mIds = buildList {
                    if (idsArr != null) {
                        for (j in 0 until idsArr.length()) {
                            add(idsArr.getString(j))
                        }
                    }
                }
                playlists.add(
                    PlaylistCollection(
                        id = id,
                        name = o.optString("name", "Imported Playlist"),
                        sortMode = PlaylistSortMode.fromName(o.optString("sortMode")),
                        mediaIds = mIds,
                        updatedAtEpochMs = o.optLong("updatedAtEpochMs", System.currentTimeMillis()),
                    ),
                )
            }
        }

        val discussions = mutableListOf<DiscussionThread>()
        val dArr = root.optJSONArray("discussions")
        if (dArr != null) {
            for (i in 0 until dArr.length()) {
                val o = dArr.optJSONObject(i) ?: continue
                discussions.add(
                    DiscussionThread(
                        id = o.optString("id").ifBlank { "disc_${System.currentTimeMillis()}_$i" },
                        mediaId = o.optString("mediaId"),
                        mediaType = MediaType.fromLabel(o.optString("mediaType")),
                        title = o.optString("title"),
                        body = o.optString("body"),
                        authorName = o.optString("authorName", "Archivist"),
                        hasSpoiler = o.optBoolean("hasSpoiler", false),
                        upvoteCount = o.optInt("upvoteCount", 0),
                        upvotedByUser = o.optBoolean("upvotedByUser", false),
                        replyCount = o.optInt("replyCount", 0),
                        createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
                        isSeeded = o.optBoolean("isSeeded", false),
                    ),
                )
            }
        }

        val comments = mutableListOf<DiscussionComment>()
        val cArr = root.optJSONArray("comments")
        if (cArr != null) {
            for (i in 0 until cArr.length()) {
                val o = cArr.optJSONObject(i) ?: continue
                comments.add(
                    DiscussionComment(
                        id = o.optString("id").ifBlank { "cmt_${System.currentTimeMillis()}_$i" },
                        discussionId = o.optString("discussionId").ifBlank { null },
                        mediaId = o.optString("mediaId"),
                        parentCommentId = o.optString("parentCommentId").ifBlank { null },
                        authorName = o.optString("authorName", "Archivist"),
                        body = o.optString("body"),
                        hasSpoiler = o.optBoolean("hasSpoiler", false),
                        likeCount = o.optInt("likeCount", 0),
                        likedByUser = o.optBoolean("likedByUser", false),
                        createdAtEpochMs = o.optLong("createdAtEpochMs", System.currentTimeMillis()),
                    ),
                )
            }
        }

        return ParsedFullBackup(states, playlists, discussions, comments)
    }

    fun exportCsv(
        catalog: List<MediaEntry>,
        statesById: Map<String, UserMediaState>,
    ): String {
        val sb = StringBuilder("id,title,media_type,platform,year,status,rating_10,review\n")
        catalog.forEach { entry ->
            val st = statesById[entry.id]
            val review = (st?.reviewText ?: "").replace("\"", "\"\"")
            sb.append(
                "${entry.id},\"${entry.title}\",${entry.mediaType.label},${entry.platform},${entry.releaseYear},${st?.statusTag?.label ?: ""},${st?.rating ?: ""},\"$review\"\n",
            )
        }
        return sb.toString()
    }

    fun exportAddonFormat(
        platform: AddonPlatform,
        catalog: List<MediaEntry>,
        statesById: Map<String, UserMediaState>,
    ): String = when (platform) {
        AddonPlatform.MAL -> buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"UTF-8\" ?>")
            appendLine("<myanimelist>")
            catalog.filter { it.mediaType == MediaType.ANIME }.forEach { entry ->
                val st = statesById[entry.id] ?: return@forEach
                val malStatus = when (st.statusTag) {
                    StatusTag.WATCHING -> "Watching"
                    StatusTag.FINISHED -> "Completed"
                    StatusTag.ON_HOLD -> "On-Hold"
                    StatusTag.DROPPED, StatusTag.IGNORED -> "Dropped"
                    StatusTag.PLAN_TO_WATCH -> "Plan to Watch"
                    null -> return@forEach
                }
                appendLine("  <anime>")
                appendLine("    <series_title><![CDATA[${entry.title}]]></series_title>")
                appendLine("    <my_score>${st.rating ?: 0}</my_score>")
                appendLine("    <my_status>$malStatus</my_status>")
                appendLine("  </anime>")
            }
            appendLine("</myanimelist>")
        }

        AddonPlatform.LETTERBOXD -> buildString {
            appendLine("Name,Year,Rating,WatchedDate")
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            catalog.filter { it.mediaType == MediaType.MOVIE }.forEach { entry ->
                val st = statesById[entry.id] ?: return@forEach
                if (st.statusTag != null || st.rating != null) {
                    val fiveScale = st.rating?.let { (it / 2.0).toString() } ?: ""
                    appendLine("\"${entry.title}\",${entry.releaseYear},$fiveScale,$today")
                }
            }
        }

        AddonPlatform.IMDB -> buildString {
            appendLine("Const,Title,Title Type,Year,Your Rating")
            catalog.filter { it.mediaType != MediaType.ANIME }.forEach { entry ->
                val st = statesById[entry.id] ?: return@forEach
                if (st.rating != null || st.statusTag != null) {
                    val tType = if (entry.mediaType == MediaType.MOVIE) "movie" else "tvSeries"
                    appendLine("${entry.id},\"${entry.title}\",$tType,${entry.releaseYear},${st.rating ?: ""}")
                }
            }
        }

        AddonPlatform.ANILIST -> {
            val arr = JSONArray()
            catalog.filter { it.mediaType == MediaType.ANIME }.forEach { entry ->
                val st = statesById[entry.id] ?: return@forEach
                if (st.statusTag != null || st.rating != null) {
                    arr.put(
                        JSONObject().apply {
                            put("title", entry.title)
                            put("year", entry.releaseYear)
                            put("status", st.statusTag?.name ?: "CURRENT")
                            put("score", st.rating ?: 0)
                        },
                    )
                }
            }
            JSONObject().put("entries", arr).toString(2)
        }
    }

    fun previewAddonImport(
        platform: AddonPlatform,
        rawInput: String,
        catalog: List<MediaEntry>,
        existingStates: Map<String, UserMediaState>,
    ): ImportPreview {
        val candidates = when (platform) {
            AddonPlatform.MAL -> parseMalXml(rawInput, catalog, existingStates)
            AddonPlatform.LETTERBOXD -> parseLetterboxdCsv(rawInput, catalog, existingStates)
            AddonPlatform.IMDB -> parseImdbCsv(rawInput, catalog, existingStates)
            AddonPlatform.ANILIST -> parseAniListJson(rawInput, catalog, existingStates)
        }
        return ImportPreview(
            sourceName = platform.title,
            candidates = candidates,
            matchedCount = candidates.count { it.matchedMediaId != null },
            unmatchedCount = candidates.count { it.matchedMediaId == null },
            conflictCount = candidates.count { it.hasConflictWithExisting },
        )
    }

    suspend fun fetchAniListPublicList(
        username: String,
        catalog: List<MediaEntry>,
        existingStates: Map<String, UserMediaState>,
    ): Result<ImportPreview> = withContext(Dispatchers.IO) {
        try {
            val cleanUser = username.trim()
            require(cleanUser.isNotBlank()) { "Enter an AniList username." }
            val query = """
                query (${'$'}name: String) {
                  MediaListCollection(userName: ${'$'}name, type: ANIME) {
                    lists {
                      entries {
                        status
                        score(format: POINT_10)
                        media {
                          title { romaji english }
                          seasonYear
                        }
                      }
                    }
                  }
                }
            """.trimIndent()
            val bodyJson = JSONObject().apply {
                put("query", query)
                put("variables", JSONObject().put("name", cleanUser))
            }
            val request = Request.Builder()
                .url("https://graphql.anilist.co")
                .post(bodyJson.toString().toRequestBody("application/json".toMediaType()))
                .build()
            val response = httpClient.newCall(request).execute()
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                return@withContext Result.failure(IllegalStateException("AniList returned HTTP ${response.code}"))
            }
            val root = JSONObject(raw)
            val lists = root.optJSONObject("data")
                ?.optJSONObject("MediaListCollection")
                ?.optJSONArray("lists")
                ?: return@withContext Result.failure(IllegalStateException("No public AniList entries found for '$cleanUser'."))

            val normalizedArr = JSONArray()
            for (i in 0 until lists.length()) {
                val entries = lists.optJSONObject(i)?.optJSONArray("entries") ?: continue
                for (j in 0 until entries.length()) {
                    val e = entries.optJSONObject(j) ?: continue
                    val media = e.optJSONObject("media") ?: continue
                    val titleObj = media.optJSONObject("title")
                    val title = titleObj?.optString("english")?.ifBlank { null }
                        ?: titleObj?.optString("romaji").orEmpty()
                    normalizedArr.put(
                        JSONObject().apply {
                            put("title", title)
                            put("year", media.optInt("seasonYear", 0))
                            put("status", e.optString("status"))
                            put("score", e.optDouble("score", 0.0).roundToInt())
                        },
                    )
                }
            }
            val preview = parseAniListJson(
                JSONObject().put("entries", normalizedArr).toString(),
                catalog,
                existingStates,
            )
            Result.success(
                ImportPreview(
                    sourceName = "AniList (@$cleanUser)",
                    candidates = preview,
                    matchedCount = preview.count { it.matchedMediaId != null },
                    unmatchedCount = preview.count { it.matchedMediaId == null },
                    conflictCount = preview.count { it.hasConflictWithExisting },
                ),
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseMalXml(
        raw: String,
        catalog: List<MediaEntry>,
        existing: Map<String, UserMediaState>,
    ): List<ImportCandidate> {
        val blockRegex = Regex("<anime>(.*?)</anime>", RegexOption.DOT_MATCHES_ALL)
        val titleRegex = Regex("<series_title>(?:<!\\[CDATA\\[)?(.*?)(?:\\]\\]>)?</series_title>")
        val scoreRegex = Regex("<my_score>(\\d+)</my_score>")
        val statusRegex = Regex("<my_status>(.*?)</my_status>")

        return blockRegex.findAll(raw).mapNotNull { m ->
            val block = m.groupValues[1]
            val title = titleRegex.find(block)?.groupValues?.get(1)?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val scoreRaw = scoreRegex.find(block)?.groupValues?.get(1)?.toIntOrNull()?.takeIf { it > 0 }
            val statusRaw = statusRegex.find(block)?.groupValues?.get(1)?.trim()
            val mappedStatus = when (statusRaw?.lowercase()) {
                "watching" -> StatusTag.WATCHING
                "completed" -> StatusTag.FINISHED
                "on-hold", "on hold" -> StatusTag.ON_HOLD
                "dropped" -> StatusTag.DROPPED
                "plan to watch" -> StatusTag.PLAN_TO_WATCH
                else -> null
            }
            buildCandidate(title, null, mappedStatus, scoreRaw?.coerceIn(1, 10), scoreRaw?.toString(), catalog, existing)
        }.toList()
    }

    private fun parseLetterboxdCsv(
        raw: String,
        catalog: List<MediaEntry>,
        existing: Map<String, UserMediaState>,
    ): List<ImportCandidate> {
        val lines = raw.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val dataLines = if (lines.first().contains("Name", ignoreCase = true)) lines.drop(1) else lines
        return dataLines.mapNotNull { line ->
            val cols = splitCsvLine(line)
            val title = cols.getOrNull(0)?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val year = cols.getOrNull(1)?.trim()?.toIntOrNull()
            val ratingFive = cols.getOrNull(2)?.trim()?.toDoubleOrNull()
            val convertedTen = ratingFive?.let { (it * 2.0).roundToInt().coerceIn(1, 10) }
            buildCandidate(
                sourceTitle = title,
                sourceYear = year,
                mappedStatus = StatusTag.FINISHED,
                mappedRating = convertedTen,
                rawRatingLabel = ratingFive?.let { "$it/5 -> ${convertedTen}/10" },
                catalog = catalog,
                existing = existing,
            )
        }
    }

    private fun parseImdbCsv(
        raw: String,
        catalog: List<MediaEntry>,
        existing: Map<String, UserMediaState>,
    ): List<ImportCandidate> {
        val lines = raw.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return emptyList()
        val header = splitCsvLine(lines.first()).map { it.lowercase().trim() }
        val hasHeader = header.any { "title" in it }
        val titleIdx = header.indexOfFirst { it == "title" }.takeIf { it >= 0 } ?: 1
        val yearIdx = header.indexOfFirst { it == "year" }.takeIf { it >= 0 } ?: 3
        val ratingIdx = header.indexOfFirst { "your rating" in it || it == "rating" }.takeIf { it >= 0 } ?: 4

        val rows = if (hasHeader) lines.drop(1) else lines
        return rows.mapNotNull { line ->
            val cols = splitCsvLine(line)
            val title = cols.getOrNull(titleIdx)?.trim().orEmpty()
            if (title.isBlank()) return@mapNotNull null
            val year = cols.getOrNull(yearIdx)?.trim()?.toIntOrNull()
            val rating = cols.getOrNull(ratingIdx)?.trim()?.toIntOrNull()?.coerceIn(1, 10)
            buildCandidate(
                sourceTitle = title,
                sourceYear = year,
                mappedStatus = if (rating != null) StatusTag.FINISHED else StatusTag.PLAN_TO_WATCH,
                mappedRating = rating,
                rawRatingLabel = rating?.let { "$it/10" },
                catalog = catalog,
                existing = existing,
            )
        }
    }

    private fun parseAniListJson(
        raw: String,
        catalog: List<MediaEntry>,
        existing: Map<String, UserMediaState>,
    ): List<ImportCandidate> = try {
        val root = JSONObject(raw)
        val arr = root.optJSONArray("entries") ?: JSONArray()
        buildList {
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val title = o.optString("title").trim()
                if (title.isBlank()) continue
                val year = o.optInt("year", 0).takeIf { it > 1900 }
                val score = o.optInt("score", 0).takeIf { it > 0 }?.coerceIn(1, 10)
                val status = when (o.optString("status").uppercase()) {
                    "CURRENT", "REPEATING" -> StatusTag.WATCHING
                    "COMPLETED" -> StatusTag.FINISHED
                    "PAUSED" -> StatusTag.ON_HOLD
                    "DROPPED" -> StatusTag.DROPPED
                    "PLANNING" -> StatusTag.PLAN_TO_WATCH
                    else -> null
                }
                add(buildCandidate(title, year, status, score, score?.let { "$it/10" }, catalog, existing))
            }
        }
    } catch (_: Exception) {
        emptyList()
    }

    private fun buildCandidate(
        sourceTitle: String,
        sourceYear: Int?,
        mappedStatus: StatusTag?,
        mappedRating: Int?,
        rawRatingLabel: String?,
        catalog: List<MediaEntry>,
        existing: Map<String, UserMediaState>,
    ): ImportCandidate {
        val match = catalog.firstOrNull { entry ->
            entry.title.equals(sourceTitle, ignoreCase = true) ||
                entry.title.lowercase().contains(sourceTitle.lowercase()) ||
                sourceTitle.lowercase().contains(entry.title.lowercase())
        }
        val prev = match?.let { existing[it.id] }
        val conflict = prev != null && (prev.statusTag != null || prev.rating != null)
        return ImportCandidate(
            sourceTitle = sourceTitle,
            sourceYear = sourceYear,
            matchedMediaId = match?.id,
            matchedTitle = match?.title,
            mappedStatus = mappedStatus,
            mappedRating = mappedRating,
            rawRatingLabel = rawRatingLabel,
            hasConflictWithExisting = conflict,
        )
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        for (ch in line) {
            when {
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    out.add(cur.toString())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
        }
        out.add(cur.toString())
        return out
    }

    fun resolveImportUpdates(
        preview: ImportPreview,
        strategy: DuplicateStrategy,
        existingStates: Map<String, UserMediaState>,
    ): List<UserMediaState> {
        val now = System.currentTimeMillis()
        return preview.candidates.mapNotNull { candidate ->
            val mediaId = candidate.matchedMediaId ?: return@mapNotNull null
            val existing = existingStates[mediaId]
            when (strategy) {
                DuplicateStrategy.SKIP_EXISTING -> {
                    if (existing != null && (existing.statusTag != null || existing.rating != null)) {
                        return@mapNotNull null
                    }
                    UserMediaState(
                        mediaId = mediaId,
                        statusTag = candidate.mappedStatus,
                        rating = candidate.mappedRating,
                        reviewText = existing?.reviewText ?: "",
                        updatedAtEpochMs = now,
                    )
                }
                DuplicateStrategy.OVERWRITE -> {
                    UserMediaState(
                        mediaId = mediaId,
                        statusTag = candidate.mappedStatus ?: existing?.statusTag,
                        rating = candidate.mappedRating ?: existing?.rating,
                        reviewText = existing?.reviewText ?: "",
                        updatedAtEpochMs = now,
                    )
                }
                DuplicateStrategy.KEEP_NEWEST -> {
                    UserMediaState(
                        mediaId = mediaId,
                        statusTag = existing?.statusTag ?: candidate.mappedStatus,
                        rating = existing?.rating ?: candidate.mappedRating,
                        reviewText = existing?.reviewText ?: "",
                        updatedAtEpochMs = now,
                    )
                }
            }
        }
    }
}
