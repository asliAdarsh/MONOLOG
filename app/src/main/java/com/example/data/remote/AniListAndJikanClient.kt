package com.example.data.remote

import com.example.data.model.ArtistProfile
import com.example.data.model.CreditMember
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.RelatedMediaItem
import com.example.data.model.SortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class AniListAndJikanClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build(),
) {
    suspend fun searchOrDiscoverAnime(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<MediaEntry>> =
        searchOrDiscoverAnimeRanked(filter, page, effectiveSort).map { hits -> hits.map { it.entry } }

    suspend fun searchOrDiscoverAnimeRanked(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<ScoredCatalogHit>> = withContext(Dispatchers.IO) {
        val aniListResult = fetchFromAniList(filter, page, effectiveSort)
        if (aniListResult.isSuccess) {
            return@withContext aniListResult
        }
        // Automatic Jikan v4 fallback if AniList is unavailable or rate-limited
        fetchFromJikanFallback(filter, page)
    }

    suspend fun findBestAnimeMatch(
        title: String,
        releaseYear: Int? = null,
    ): Result<MediaEntry?> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return Result.success(null)
        return searchOrDiscoverAnime(
            filter = ExploreFilterState(query = cleanTitle),
            page = 1,
            effectiveSort = SortOrder.DEFAULT,
        ).map { candidates ->
            if (candidates.isEmpty()) return@map null
            val normTarget = cleanTitle.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            candidates.maxByOrNull { entry ->
                var score = 0
                val normEntry = entry.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
                if (normEntry == normTarget) {
                    score += 100
                } else if (normEntry.startsWith(normTarget) || normTarget in normEntry) {
                    score += 40
                }
                if (releaseYear != null && entry.releaseYear > 0) {
                    val diff = kotlin.math.abs(entry.releaseYear - releaseYear)
                    if (diff == 0) score += 50 else if (diff == 1) score += 25
                }
                if (entry.posterUrl.isNotBlank()) score += 10
                score
            }
        }
    }

    private fun fetchFromAniList(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<ScoredCatalogHit>> = try {
        val isSearch = filter.query.isNotBlank()
        val sortToken = when {
            isSearch && effectiveSort == SortOrder.DEFAULT -> "SEARCH_MATCH"
            effectiveSort == SortOrder.POPULAR || effectiveSort == SortOrder.TRENDING -> "TRENDING_DESC"
            effectiveSort == SortOrder.HIGHEST_RATED -> "SCORE_DESC"
            effectiveSort == SortOrder.LOWEST_RATED -> "SCORE"
            effectiveSort == SortOrder.LATEST || effectiveSort == SortOrder.YEAR_NEWEST -> "START_DATE_DESC"
            effectiveSort == SortOrder.YEAR_OLDEST -> "START_DATE"
            effectiveSort == SortOrder.TITLE_AZ -> "TITLE_ROMAJI"
            else -> "POPULARITY_DESC"
        }

        val variables = JSONObject().apply {
            put("page", page.coerceAtLeast(1))
            put("perPage", 20)
            put("sort", JSONArray(listOf(sortToken)))
            if (isSearch) {
                put("search", filter.query.trim())
            }
            filter.selectedGenre?.let { selected ->
                if (selected in ANILIST_TOP_GENRES) {
                    put("genreIn", JSONArray(listOf(selected)))
                } else {
                    put("tagIn", JSONArray(listOf(selected)))
                }
            }
            filter.yearFrom?.let { put("startDateGreater", it * 10000) }
            filter.yearTo?.let { put("startDateLesser", (it * 10000) + 1232) }
            filter.minRating?.let { put("scoreGreater", it * 10) }
        }

        val staffFragment = if (isSearch && page == 1) {
            """
            staffPage: Page(page: 1, perPage: 2) {
              staff(search: ${'$'}search, sort: [SEARCH_MATCH]) {
                id
                name { full }
                staffMedia(perPage: 10, sort: [POPULARITY_DESC], type: ANIME) {
                  nodes {
                    id
                    title { english romaji native }
                    seasonYear
                    startDate { year }
                    episodes
                    duration
                    averageScore
                    popularity
                    genres
                    description(asHtml: false)
                    coverImage { extraLarge large }
                    bannerImage
                    studios(isMain: true) { nodes { name } }
                    tags { name rank }
                    externalLinks { site }
                  }
                }
              }
            }
            """.trimIndent()
        } else ""

        val gql = """
            query (
              ${'$'}page: Int,
              ${'$'}perPage: Int,
              ${'$'}search: String,
              ${'$'}genreIn: [String],
              ${'$'}tagIn: [String],
              ${'$'}startDateGreater: FuzzyDateInt,
              ${'$'}startDateLesser: FuzzyDateInt,
              ${'$'}scoreGreater: Int,
              ${'$'}sort: [MediaSort]
            ) {
              Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                media(
                  type: ANIME,
                  isAdult: false,
                  search: ${'$'}search,
                  genre_in: ${'$'}genreIn,
                  tag_in: ${'$'}tagIn,
                  startDate_greater: ${'$'}startDateGreater,
                  startDate_lesser: ${'$'}startDateLesser,
                  averageScore_greater: ${'$'}scoreGreater,
                  sort: ${'$'}sort
                ) {
                  id
                  title { english romaji native }
                  seasonYear
                  startDate { year }
                  episodes
                  duration
                  averageScore
                  popularity
                  genres
                  description(asHtml: false)
                  coverImage { extraLarge large }
                  bannerImage
                  studios(isMain: true) {
                    nodes { name }
                  }
                  tags { name rank }
                  externalLinks { site }
                }
              }
              $staffFragment
            }
        """.trimIndent()

        val root = executeGraphQl(gql, variables)
        val dataObj = root.optJSONObject("data")
        val mediaArr = dataObj
            ?.optJSONObject("Page")
            ?.optJSONArray("media")
            ?: JSONArray()

        val hits = mutableListOf<ScoredCatalogHit>()
        val seenIds = mutableSetOf<String>()

        if (isSearch && page == 1) {
            val staffArr = dataObj?.optJSONObject("staffPage")?.optJSONArray("staff") ?: JSONArray()
            val normQ = filter.query.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            val qTokens = normQ.split(" ").filter { it.length >= 2 }
            for (s in 0 until staffArr.length()) {
                val staffObj = staffArr.optJSONObject(s) ?: continue
                val staffName = staffObj.optJSONObject("name")?.optString("full").orEmpty().trim()
                val staffNorm = staffName.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
                if (qTokens.isEmpty() || !qTokens.all { it in staffNorm }) continue
                val nodes = staffObj.optJSONObject("staffMedia")?.optJSONArray("nodes") ?: continue
                for (n in 0 until nodes.length()) {
                    val mObj = nodes.optJSONObject(n) ?: continue
                    val entry = parseAniListSummary(mObj).let {
                        if (staffName.isNotBlank()) it.copy(director = staffName) else it
                    }
                    if ((filter.selectedPlatform == null || entry.platform.equals(filter.selectedPlatform, ignoreCase = true)) &&
                        seenIds.add(entry.id)
                    ) {
                        val pop = mObj.optInt("popularity", 0).toDouble()
                        hits.add(
                            ScoredCatalogHit(
                                entry = entry,
                                popularity = pop / 500.0,
                                voteCount = pop.toInt(),
                                isPersonCredit = true,
                            ),
                        )
                    }
                }
            }
        }

        for (i in 0 until mediaArr.length()) {
            val obj = mediaArr.optJSONObject(i) ?: continue
            val entry = parseAniListSummary(obj)
            if ((filter.selectedPlatform == null || entry.platform.equals(filter.selectedPlatform, ignoreCase = true)) &&
                seenIds.add(entry.id)
            ) {
                val pop = obj.optInt("popularity", 0).toDouble()
                hits.add(
                    ScoredCatalogHit(
                        entry = entry,
                        popularity = pop / 500.0,
                        voteCount = pop.toInt(),
                    ),
                )
            }
        }

        val ordered = if (isSearch && effectiveSort == SortOrder.DEFAULT) {
            val normQ = filter.query.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
            val qTokens = normQ.split(" ").filter { it.length >= 2 }
            hits.sortedByDescending { hit ->
                val normTitle = hit.entry.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
                val titleBoost = when {
                    normTitle == normQ -> 1000.0
                    normTitle.startsWith(normQ) -> 420.0
                    qTokens.isNotEmpty() && qTokens.all { it in normTitle } -> 200.0
                    else -> 0.0
                }
                val personBoost = if (hit.isPersonCredit) 320.0 else 0.0
                titleBoost + personBoost + kotlin.math.ln(1.0 + hit.voteCount) * 80.0
            }
        } else {
            hits
        }
        Result.success(ordered)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun fetchAnimeDetail(aniListId: Long): Result<HydratedMediaResult> = withContext(Dispatchers.IO) {
        try {
            val gql = """
                query (${'$'}id: Int) {
                  Media(id: ${'$'}id, type: ANIME) {
                    id
                    title { english romaji native }
                    seasonYear
                    startDate { year }
                    episodes
                    duration
                    averageScore
                    genres
                    description(asHtml: false)
                    coverImage { extraLarge large }
                    bannerImage
                    studios(isMain: true) { nodes { name } }
                    tags { name rank }
                    externalLinks { site }
                    trailer { id site }
                    relations {
                      edges {
                        relationType
                        node {
                          id
                          type
                          title { english romaji }
                          seasonYear
                          averageScore
                          genres
                          coverImage { extraLarge large }
                        }
                      }
                    }
                    staff(perPage: 25, sort: [RELEVANCE]) {
                      edges {
                        role
                        node {
                          id
                          name { full }
                          image { large }
                        }
                      }
                    }
                    recommendations(perPage: 10, sort: [RATING_DESC]) {
                      nodes {
                        mediaRecommendation {
                          id
                          type
                          title { english romaji }
                          seasonYear
                          averageScore
                          genres
                          coverImage { extraLarge large }
                          bannerImage
                        }
                      }
                    }
                  }
                }
            """.trimIndent()
            val root = executeGraphQl(gql, JSONObject().put("id", aniListId))
            val obj = root.optJSONObject("data")?.optJSONObject("Media")
                ?: return@withContext Result.failure(IllegalStateException("Anime not found on AniList."))

            val base = parseAniListSummary(obj)
            val entryId = base.id
            val artists = mutableListOf<ArtistProfile>()
            val crewMembers = mutableListOf<CreditMember>()
            val castMembers = mutableListOf<CreditMember>()
            var primaryCreator = base.director

            val staffEdges = obj.optJSONObject("staff")?.optJSONArray("edges") ?: JSONArray()
            for (i in 0 until staffEdges.length()) {
                val edge = staffEdges.optJSONObject(i) ?: continue
                val node = edge.optJSONObject("node") ?: continue
                val sid = node.optLong("id", 0L)
                val name = node.optJSONObject("name")?.optString("full").orEmpty()
                val role = edge.optString("role").ifBlank { "Staff" }
                val img = node.optJSONObject("image")?.optString("large").orEmpty()
                if (sid > 0L && name.isNotBlank()) {
                    if (i == 0 && base.director.isBlank()) {
                        primaryCreator = name
                    }
                    val artistId = "ani_s_$sid"
                    val isVoice = role.contains("voice", ignoreCase = true) || role.contains("actor", ignoreCase = true)
                    val member = CreditMember(
                        artistId = artistId,
                        name = name,
                        role = role,
                        department = if (isVoice) "Voice Cast" else "Staff",
                        profileImageUrl = img,
                        isCrew = !isVoice,
                    )
                    if (isVoice) castMembers.add(member) else crewMembers.add(member)
                    if (artists.none { it.id == artistId }) {
                        artists.add(
                            ArtistProfile(
                                id = artistId,
                                name = name,
                                primaryRole = role,
                                biography = "Tap to load full AniList biography & credits.",
                                credits = listOf(entryId),
                                profileImageUrl = img,
                            ),
                        )
                    }
                }
            }

            val trailerObj = obj.optJSONObject("trailer")
            val trailerSite = trailerObj?.optString("site").orEmpty()
            val trailerKey = trailerObj?.optString("id").orEmpty().trim()
            val trailerUrl = if (trailerSite.equals("youtube", ignoreCase = true) && trailerKey.matches(Regex("^[a-zA-Z0-9_-]{6,20}$"))) {
                "https://www.youtube.com/watch?v=$trailerKey"
            } else ""

            val relatedEntries = mutableListOf<MediaEntry>()
            val relatedItems = mutableListOf<RelatedMediaItem>()
            val relEdges = obj.optJSONObject("relations")?.optJSONArray("edges") ?: JSONArray()
            for (i in 0 until relEdges.length()) {
                val edge = relEdges.optJSONObject(i) ?: continue
                val node = edge.optJSONObject("node") ?: continue
                if (node.optString("type", "ANIME") != "ANIME") continue
                val parsed = parseAniListSummary(node)
                val relLabel = edge.optString("relationType")
                    .replace("_", " ")
                    .lowercase()
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { "Related" }
                relatedEntries.add(parsed)
                relatedItems.add(
                    RelatedMediaItem(
                        id = parsed.id,
                        title = parsed.title,
                        subtitle = listOfNotNull(parsed.releaseYear.takeIf { it > 0 }?.toString(), relLabel).joinToString(" · "),
                        mediaType = MediaType.ANIME,
                        posterUrl = parsed.posterUrl,
                        releaseYear = parsed.releaseYear,
                        relationType = relLabel,
                        isNavigable = true,
                    ),
                )
            }

            val relatedIds = relatedItems.map { it.id }.toSet()
            val recNodes = obj.optJSONObject("recommendations")?.optJSONArray("nodes") ?: JSONArray()
            val similarEntries = buildList {
                for (i in 0 until recNodes.length()) {
                    val rec = recNodes.optJSONObject(i)?.optJSONObject("mediaRecommendation") ?: continue
                    if (rec.optString("type", "ANIME") != "ANIME") continue
                    val parsed = parseAniListSummary(rec)
                    if (parsed.id !in relatedIds && parsed.id != entryId) {
                        add(parsed)
                    }
                }
            }

            val hydrated = base.copy(
                director = primaryCreator,
                castIds = artists.map { it.id },
                similarIds = similarEntries.map { it.id },
                detailsHydrated = true,
                trailerUrl = trailerUrl,
                trailerLabel = if (trailerUrl.isNotBlank()) "Official Trailer" else "",
                relatedItems = relatedItems,
                castMembers = castMembers,
                crewMembers = crewMembers,
            )
            Result.success(HydratedMediaResult(hydrated, artists, relatedEntries + similarEntries))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchStaff(query: String, directorsOnly: Boolean = false): Result<List<ArtistProfile>> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        try {
            val gql = """
                query (${'$'}search: String) {
                  Page(page: 1, perPage: 12) {
                    staff(search: ${'$'}search, sort: [SEARCH_MATCH]) {
                      id
                      name { full }
                      primaryOccupations
                      image { large }
                    }
                  }
                }
            """.trimIndent()
            val root = executeGraphQl(gql, JSONObject().put("search", clean))
            val arr = root.optJSONObject("data")?.optJSONObject("Page")?.optJSONArray("staff") ?: JSONArray()
            val list = buildList {
                for (i in 0 until arr.length()) {
                    val s = arr.optJSONObject(i) ?: continue
                    val sid = s.optLong("id", 0L)
                    val name = s.optJSONObject("name")?.optString("full").orEmpty().trim()
                    if (sid <= 0L || name.isBlank()) continue
                    val occArr = s.optJSONArray("primaryOccupations")
                    val role = occArr?.optString(0)?.takeIf { it.isNotBlank() } ?: "Anime Creator"
                    if (directorsOnly && !role.contains("director", ignoreCase = true) && !role.contains("creator", ignoreCase = true)) {
                        continue
                    }
                    add(
                        ArtistProfile(
                            id = "ani_s_$sid",
                            name = name,
                            primaryRole = role,
                            biography = "Tap to load full AniList profile.",
                            credits = emptyList(),
                            profileImageUrl = s.optJSONObject("image")?.optString("large").orEmpty(),
                            detailsHydrated = false,
                        ),
                    )
                }
            }
            Result.success(list)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchStaffDetail(staffId: Long): Result<Pair<ArtistProfile, List<MediaEntry>>> = withContext(Dispatchers.IO) {
        try {
            val gql = """
                query (${'$'}id: Int) {
                  Staff(id: ${'$'}id) {
                    id
                    name { full }
                    primaryOccupations
                    description(asHtml: false)
                    image { large }
                    staffMedia(perPage: 10, sort: [POPULARITY_DESC], type: ANIME) {
                      nodes {
                        id
                        title { english romaji }
                        seasonYear
                        episodes
                        averageScore
                        genres
                        description(asHtml: false)
                        coverImage { extraLarge large }
                        bannerImage
                      }
                    }
                  }
                }
            """.trimIndent()
            val root = executeGraphQl(gql, JSONObject().put("id", staffId))
            val staff = root.optJSONObject("data")?.optJSONObject("Staff")
                ?: return@withContext Result.failure(IllegalStateException("Staff profile not found."))

            val mediaNodes = staff.optJSONObject("staffMedia")?.optJSONArray("nodes") ?: JSONArray()
            val credits = buildList {
                for (i in 0 until mediaNodes.length()) {
                    val m = mediaNodes.optJSONObject(i) ?: continue
                    add(parseAniListSummary(m))
                }
            }

            val occArr = staff.optJSONArray("primaryOccupations")
            val role = occArr?.optString(0)?.takeIf { it.isNotBlank() } ?: "Anime Creator"
            val bio = cleanText(staff.optString("description")).ifBlank { "Biography unavailable on AniList." }

            val profile = ArtistProfile(
                id = "ani_s_$staffId",
                name = staff.optJSONObject("name")?.optString("full").orEmpty(),
                primaryRole = role,
                biography = bio,
                credits = credits.map { it.id },
                profileImageUrl = staff.optJSONObject("image")?.optString("large").orEmpty(),
                detailsHydrated = true,
            )
            Result.success(profile to credits)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun fetchFromJikanFallback(filter: ExploreFilterState, page: Int): Result<List<ScoredCatalogHit>> = try {
        val urlBuilder = (if (filter.query.isNotBlank()) "$JIKAN_BASE/anime" else "$JIKAN_BASE/top/anime")
            .toHttpUrl()
            .newBuilder()
            .addQueryParameter("page", page.coerceAtLeast(1).toString())
            .addQueryParameter("limit", "20")
            .addQueryParameter("sfw", "true")
        if (filter.query.isNotBlank()) {
            urlBuilder.addQueryParameter("q", filter.query.trim())
            urlBuilder.addQueryParameter("order_by", "members")
            urlBuilder.addQueryParameter("sort", "desc")
        }
        val req = Request.Builder().url(urlBuilder.build().toString()).get().build()
        val raw = httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Jikan HTTP ${resp.code}")
            resp.body?.string().orEmpty()
        }
        val data = JSONObject(raw).optJSONArray("data") ?: JSONArray()
        val list = buildList {
            for (i in 0 until data.length()) {
                val item = data.optJSONObject(i) ?: continue
                val malId = item.optLong("mal_id", 0L)
                if (malId <= 0L) continue
                val title = item.optString("title_english").ifBlank { item.optString("title") }
                val genresArr = item.optJSONArray("genres") ?: JSONArray()
                val genres = buildList {
                    for (g in 0 until genresArr.length()) {
                        genresArr.optJSONObject(g)?.optString("name")?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                }.ifEmpty { listOf("Anime") }
                val year = item.optInt("year", 0).takeIf { it > 0 }
                    ?: item.optJSONObject("aired")?.optString("from")?.take(4)?.toIntOrNull()
                    ?: 0
                val score = item.optDouble("score", 0.0).takeIf { it > 0.0 }
                val members = item.optInt("members", 0)
                val poster = item.optJSONObject("images")
                    ?.optJSONObject("jpg")
                    ?.optString("large_image_url")
                    .orEmpty()
                val studiosArr = item.optJSONArray("studios") ?: JSONArray()
                val studio = studiosArr.optJSONObject(0)?.optString("name")?.ifBlank { null }.orEmpty()
                val eps = item.optInt("episodes", 0)
                add(
                    ScoredCatalogHit(
                        entry = MediaEntry(
                            id = "ani_mal_$malId",
                            title = title,
                            mediaType = MediaType.ANIME,
                            platform = "Crunchyroll",
                            releaseYear = year,
                            durationLabel = if (eps > 0) "$eps Eps" else "Anime",
                            genres = genres,
                            director = studio,
                            castIds = emptyList(),
                            synopsis = item.optString("synopsis").ifBlank { "No synopsis available." },
                            moodTags = genres.map { it.lowercase() },
                            posterUrl = poster,
                            editorialSubtitle = listOfNotNull(year.takeIf { it > 0 }?.toString(), studio.takeIf { it.isNotBlank() }).joinToString(" · "),
                            voteAverage = score,
                        ),
                        popularity = members / 500.0,
                        voteCount = members,
                    ),
                )
            }
        }
        Result.success(list)
    } catch (e: Exception) {
        Result.failure(e)
    }

    private fun parseAniListSummary(obj: JSONObject): MediaEntry {
        val id = obj.optLong("id", 0L)
        val titleObj = obj.optJSONObject("title")
        val title = titleObj?.optString("english")?.takeIf { it.isNotBlank() && it != "null" }
            ?: titleObj?.optString("romaji")?.takeIf { it.isNotBlank() && it != "null" }
            ?: "Untitled Anime"

        val year = obj.optInt("seasonYear", 0).takeIf { it > 0 }
            ?: obj.optJSONObject("startDate")?.optInt("year", 0)?.takeIf { it > 0 }
            ?: 0

        val genresArr = obj.optJSONArray("genres") ?: JSONArray()
        val tagsArr = obj.optJSONArray("tags") ?: JSONArray()
        val genres = buildList {
            for (i in 0 until genresArr.length()) {
                val g = genresArr.optString(i)
                if (g.isNotBlank()) add(g)
            }
            for (i in 0 until minOf(4, tagsArr.length())) {
                val t = tagsArr.optJSONObject(i)?.optString("name").orEmpty()
                if (t.isNotBlank() && t !in this) add(t)
            }
        }.ifEmpty { listOf("Drama") }

        val coverObj = obj.optJSONObject("coverImage")
        val posterUrl = coverObj?.optString("extraLarge")?.takeIf { it.isNotBlank() && it != "null" }
            ?: coverObj?.optString("large")?.takeIf { it.isNotBlank() && it != "null" }
            ?: ""

        val studioName = obj.optJSONObject("studios")
            ?.optJSONArray("nodes")
            ?.optJSONObject(0)
            ?.optString("name")
            ?.takeIf { it.isNotBlank() && it != "null" }
            .orEmpty()

        val platform = extractAnimePlatform(obj.optJSONArray("externalLinks"))
        val eps = obj.optInt("episodes", 0)
        val avgScore = obj.optInt("averageScore", 0).takeIf { it > 0 }?.let { it / 10.0 }
        val synopsis = cleanText(obj.optString("description")).ifBlank { "No synopsis available on AniList." }

        return MediaEntry(
            id = "ani_$id",
            title = title,
            mediaType = MediaType.ANIME,
            platform = platform,
            releaseYear = year,
            durationLabel = if (eps > 0) "$eps Eps" else "Anime",
            genres = genres,
            director = studioName,
            castIds = emptyList(),
            synopsis = synopsis,
            moodTags = genres.map { it.lowercase() },
            posterUrl = posterUrl,
            backdropUrl = obj.optString("bannerImage").takeIf { it.isNotBlank() && it != "null" }.orEmpty(),
            editorialSubtitle = if (year > 0) "$year · $studioName" else studioName,
            voteAverage = avgScore,
            detailsHydrated = false,
        )
    }

    private fun extractAnimePlatform(links: JSONArray?): String {
        if (links != null) {
            for (i in 0 until links.length()) {
                val site = links.optJSONObject(i)?.optString("site").orEmpty().lowercase()
                when {
                    "crunchyroll" in site -> return "Crunchyroll"
                    "netflix" in site -> return "Netflix"
                    "amazon" in site || "prime" in site -> return "Amazon Prime"
                    "disney" in site || "hotstar" in site -> return "Hotstar"
                    "hbo" in site || "max" in site -> return "HBO"
                }
            }
        }
        return "Crunchyroll"
    }

    private fun cleanText(raw: String?): String =
        raw.orEmpty()
            .replace(Regex("<[^>]*>"), " ")
            .replace("&quot;", "\"")
            .replace("&amp;", "&")
            .replace("&#39;", "'")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun executeGraphQl(query: String, variables: JSONObject): JSONObject {
        val payload = JSONObject().apply {
            put("query", query)
            put("variables", variables)
        }
        val req = Request.Builder()
            .url(ANILIST_GRAPHQL_URL)
            .post(payload.toString().toRequestBody("application/json".toMediaType()))
            .addHeader("Accept", "application/json")
            .build()
        httpClient.newCall(req).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("AniList HTTP ${response.code}")
            }
            return JSONObject(raw)
        }
    }

    companion object {
        private const val ANILIST_GRAPHQL_URL = "https://graphql.anilist.co"
        private const val JIKAN_BASE = "https://api.jikan.moe/v4"

        private val ANILIST_TOP_GENRES = setOf(
            "Action", "Adventure", "Comedy", "Drama", "Ecchi", "Fantasy", "Horror",
            "Mahou Shoujo", "Mecha", "Music", "Mystery", "Psychological", "Romance",
            "Sci-Fi", "Slice of Life", "Sports", "Supernatural", "Thriller",
        )
    }
}
