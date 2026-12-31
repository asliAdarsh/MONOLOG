package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.ArtistProfile
import com.example.data.model.CreditMember
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.RelatedMediaItem
import com.example.data.model.SortOrder
import com.example.data.model.TvEpisode
import com.example.data.model.TvSeason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

class TmdbClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .build(),
) {
    private val apiKey: String
        get() = BuildConfig.TMDB_API_KEY.trim()

    fun isConfigured(): Boolean =
        apiKey.isNotBlank() && apiKey != "MY_TMDB_API_KEY"

    suspend fun searchOrDiscoverMovies(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<MediaEntry>> =
        searchOrDiscoverMoviesRanked(filter, page, effectiveSort).map { hits -> hits.map { it.entry } }

    suspend fun searchOrDiscoverMoviesRanked(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<ScoredCatalogHit>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(TmdbMissingKeyException())
        }
        try {
            val isSearch = filter.query.isNotBlank()
            val urlBuilder = (if (isSearch) "$BASE_URL/search/movie" else "$BASE_URL/discover/movie")
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("include_adult", "false")
                .addQueryParameter("page", page.coerceAtLeast(1).toString())

            if (isSearch) {
                urlBuilder.addQueryParameter("query", filter.query.trim())
                filter.yearFrom?.let { if (filter.yearTo == it) urlBuilder.addQueryParameter("year", it.toString()) }
            } else {
                urlBuilder.addQueryParameter("sort_by", mapTmdbMovieSort(effectiveSort))
                urlBuilder.addQueryParameter("vote_count.gte", "60")
                filter.selectedGenre?.let { genreName ->
                    MOVIE_GENRE_NAME_TO_ID[genreName]?.let { gid ->
                        urlBuilder.addQueryParameter("with_genres", gid.toString())
                    }
                }
                filter.selectedPlatform?.let { platform ->
                    PLATFORM_TO_TMDB_PROVIDER[platform]?.let { providerId ->
                        urlBuilder.addQueryParameter("with_watch_providers", providerId)
                        urlBuilder.addQueryParameter("watch_region", "US")
                    }
                }
                filter.selectedLanguage?.let { lang ->
                    if (lang.isNotBlank()) urlBuilder.addQueryParameter("with_original_language", lang)
                }
                filter.yearFrom?.let { urlBuilder.addQueryParameter("primary_release_date.gte", "$it-01-01") }
                filter.yearTo?.let { urlBuilder.addQueryParameter("primary_release_date.lte", "$it-12-31") }
                filter.minRating?.let { urlBuilder.addQueryParameter("vote_average.gte", it.toString()) }
            }

            val root = executeGetJson(urlBuilder.build().toString())
            val results = root.optJSONArray("results") ?: JSONArray()
            val list = buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val entry = parseMovieSummary(obj, filter.selectedPlatform)
                    if (matchesClientSideFilters(entry, filter)) {
                        add(
                            ScoredCatalogHit(
                                entry = entry,
                                popularity = obj.optDouble("popularity", 0.0),
                                voteCount = obj.optInt("vote_count", 0),
                            ),
                        )
                    }
                }
            }
            val ordered = if (isSearch && effectiveSort == SortOrder.DEFAULT) {
                rankHitsByRelevanceAndPopularity(list, filter.query)
            } else {
                list
            }
            Result.success(ordered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchOrDiscoverTv(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<MediaEntry>> =
        searchOrDiscoverTvRanked(filter, page, effectiveSort).map { hits -> hits.map { it.entry } }

    suspend fun searchOrDiscoverTvRanked(
        filter: ExploreFilterState,
        page: Int,
        effectiveSort: SortOrder,
    ): Result<List<ScoredCatalogHit>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) {
            return@withContext Result.failure(TmdbMissingKeyException())
        }
        try {
            val isSearch = filter.query.isNotBlank()
            val urlBuilder = (if (isSearch) "$BASE_URL/search/tv" else "$BASE_URL/discover/tv")
                .toHttpUrl()
                .newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("include_adult", "false")
                .addQueryParameter("page", page.coerceAtLeast(1).toString())

            if (isSearch) {
                urlBuilder.addQueryParameter("query", filter.query.trim())
            } else {
                urlBuilder.addQueryParameter("sort_by", mapTmdbTvSort(effectiveSort))
                urlBuilder.addQueryParameter("vote_count.gte", "50")
                filter.selectedGenre?.let { genreName ->
                    TV_GENRE_NAME_TO_ID[genreName]?.let { gid ->
                        urlBuilder.addQueryParameter("with_genres", gid.toString())
                    }
                }
                filter.selectedPlatform?.let { platform ->
                    PLATFORM_TO_TMDB_PROVIDER[platform]?.let { providerId ->
                        urlBuilder.addQueryParameter("with_watch_providers", providerId)
                        urlBuilder.addQueryParameter("watch_region", "US")
                    }
                }
                filter.selectedLanguage?.let { lang ->
                    if (lang.isNotBlank()) urlBuilder.addQueryParameter("with_original_language", lang)
                }
                filter.yearFrom?.let { urlBuilder.addQueryParameter("first_air_date.gte", "$it-01-01") }
                filter.yearTo?.let { urlBuilder.addQueryParameter("first_air_date.lte", "$it-12-31") }
                filter.minRating?.let { urlBuilder.addQueryParameter("vote_average.gte", it.toString()) }
            }

            val root = executeGetJson(urlBuilder.build().toString())
            val results = root.optJSONArray("results") ?: JSONArray()
            val list = buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val entry = parseTvSummary(obj, filter.selectedPlatform)
                    if (matchesClientSideFilters(entry, filter)) {
                        add(
                            ScoredCatalogHit(
                                entry = entry,
                                popularity = obj.optDouble("popularity", 0.0),
                                voteCount = obj.optInt("vote_count", 0),
                            ),
                        )
                    }
                }
            }
            val ordered = if (isSearch && effectiveSort == SortOrder.DEFAULT) {
                rankHitsByRelevanceAndPopularity(list, filter.query)
            } else {
                list
            }
            Result.success(ordered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchPersonWorks(
        query: String,
        filter: ExploreFilterState,
    ): Result<List<ScoredCatalogHit>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.failure(TmdbMissingKeyException())
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        try {
            val personSearchUrl = "$BASE_URL/search/person".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("include_adult", "false")
                .addQueryParameter("query", clean)
                .build()
                .toString()

            val searchRoot = executeGetJson(personSearchUrl)
            val people = searchRoot.optJSONArray("results") ?: JSONArray()
            if (people.length() == 0) return@withContext Result.success(emptyList())

            val queryTokens = normalizeLookupTitle(clean).split(" ").filter { it.length >= 2 }
            val topPerson = (0 until minOf(3, people.length()))
                .mapNotNull { people.optJSONObject(it) }
                .firstOrNull { personObj ->
                    val nameNorm = normalizeLookupTitle(personObj.optString("name"))
                    val pop = personObj.optDouble("popularity", 0.0)
                    (queryTokens.isNotEmpty() && queryTokens.all { it in nameNorm }) || pop >= 6.0
                } ?: return@withContext Result.success(emptyList())

            val personId = topPerson.optLong("id", 0L)
            val personName = topPerson.optString("name").trim()
            val dept = topPerson.optString("known_for_department")
            if (personId <= 0L || personName.isBlank()) return@withContext Result.success(emptyList())

            val creditsUrl = "$BASE_URL/person/$personId/combined_credits".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .build()
                .toString()
            val creditsRoot = executeGetJson(creditsUrl)

            val hits = mutableListOf<ScoredCatalogHit>()
            val seenIds = mutableSetOf<String>()

            fun appendCreditItem(obj: JSONObject, isDirectorOrCreator: Boolean) {
                val mediaTypeToken = obj.optString("media_type")
                val wantMovie = filter.selectedMediaType == null || filter.selectedMediaType == MediaType.MOVIE
                val wantTv = filter.selectedMediaType == null || filter.selectedMediaType == MediaType.TV_SHOW
                val baseEntry = when (mediaTypeToken) {
                    "movie" -> if (wantMovie) parseMovieSummary(obj, filter.selectedPlatform) else null
                    "tv" -> if (wantTv) parseTvSummary(obj, filter.selectedPlatform) else null
                    else -> null
                } ?: return
                if (!matchesClientSideFilters(baseEntry, filter)) return
                if (!seenIds.add(baseEntry.id)) return
                val entry = if (isDirectorOrCreator) baseEntry.copy(director = personName) else baseEntry
                hits.add(
                    ScoredCatalogHit(
                        entry = entry,
                        popularity = obj.optDouble("popularity", 0.0),
                        voteCount = obj.optInt("vote_count", 0),
                        isPersonCredit = true,
                    ),
                )
            }

            // Prioritize directing / creator credits first, then writing/producing, then acting.
            val crewArr = creditsRoot.optJSONArray("crew") ?: JSONArray()
            val sortedCrew = (0 until crewArr.length()).mapNotNull { crewArr.optJSONObject(it) }
                .sortedWith(
                    compareByDescending<JSONObject> {
                        val job = it.optString("job")
                        when {
                            job.equals("Director", ignoreCase = true) || job.equals("Creator", ignoreCase = true) -> 3
                            job.equals("Writer", ignoreCase = true) || job.equals("Screenplay", ignoreCase = true) -> 2
                            else -> 1
                        }
                    }.thenByDescending { it.optInt("vote_count", 0) },
                )
            for (item in sortedCrew) {
                val job = item.optString("job")
                val isDirector = job.equals("Director", ignoreCase = true) || job.equals("Creator", ignoreCase = true)
                if (isDirector || dept != "Acting") {
                    appendCreditItem(item, isDirectorOrCreator = isDirector)
                }
            }

            if (dept == "Acting" || hits.isEmpty()) {
                val castArr = creditsRoot.optJSONArray("cast") ?: JSONArray()
                val sortedCast = (0 until castArr.length()).mapNotNull { castArr.optJSONObject(it) }
                    .sortedByDescending { it.optInt("vote_count", 0) }
                for (item in sortedCast) {
                    appendCreditItem(item, isDirectorOrCreator = false)
                }
            }

            val ordered = hits.sortedByDescending { hit ->
                kotlin.math.ln(1.0 + hit.voteCount) * 85.0 + hit.popularity * 1.5
            }.take(20)
            Result.success(ordered)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun rankHitsByRelevanceAndPopularity(
        hits: List<ScoredCatalogHit>,
        rawQuery: String,
    ): List<ScoredCatalogHit> {
        val normQuery = normalizeLookupTitle(rawQuery)
        val queryTokens = normQuery.split(" ").filter { it.length >= 2 }
        return hits.sortedByDescending { hit ->
            val normTitle = normalizeLookupTitle(hit.entry.title)
            val titleBoost = when {
                normTitle == normQuery -> 1000.0
                normTitle.startsWith(normQuery) -> 420.0
                queryTokens.isNotEmpty() && queryTokens.all { it in normTitle } -> 200.0
                else -> 0.0
            }
            val posterBonus = if (hit.entry.posterUrl.isNotBlank()) 30.0 else 0.0
            val popularityWeight = kotlin.math.ln(1.0 + hit.voteCount) * 85.0 + hit.popularity * 1.5
            titleBoost + posterBonus + popularityWeight
        }
    }

    suspend fun findBestMovieMatch(
        title: String,
        releaseYear: Int? = null,
    ): Result<MediaEntry?> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return Result.success(null)
        val withYear = if (releaseYear != null) {
            searchOrDiscoverMovies(
                filter = ExploreFilterState(query = cleanTitle, yearFrom = releaseYear, yearTo = releaseYear),
                page = 1,
                effectiveSort = SortOrder.DEFAULT,
            )
        } else {
            null
        }
        val yearMatches = withYear?.getOrNull().orEmpty()
        if (withYear?.exceptionOrNull() is TmdbMissingKeyException) {
            return Result.failure(withYear.exceptionOrNull()!!)
        }
        if (yearMatches.isNotEmpty()) {
            return Result.success(pickBestTitleMatch(yearMatches, cleanTitle, releaseYear))
        }
        return searchOrDiscoverMovies(
            filter = ExploreFilterState(query = cleanTitle),
            page = 1,
            effectiveSort = SortOrder.DEFAULT,
        ).map { candidates ->
            pickBestTitleMatch(candidates, cleanTitle, releaseYear)
        }
    }

    suspend fun findBestTvMatch(
        title: String,
        releaseYear: Int? = null,
    ): Result<MediaEntry?> {
        val cleanTitle = title.trim()
        if (cleanTitle.isBlank()) return Result.success(null)
        return searchOrDiscoverTv(
            filter = ExploreFilterState(query = cleanTitle),
            page = 1,
            effectiveSort = SortOrder.DEFAULT,
        ).map { candidates ->
            pickBestTitleMatch(candidates, cleanTitle, releaseYear)
        }
    }

    private fun pickBestTitleMatch(
        candidates: List<MediaEntry>,
        targetTitle: String,
        targetYear: Int?,
    ): MediaEntry? {
        if (candidates.isEmpty()) return null
        val normalizedTarget = normalizeLookupTitle(targetTitle)
        return candidates.maxByOrNull { entry ->
            var score = 0
            val normEntry = normalizeLookupTitle(entry.title)
            if (normEntry == normalizedTarget) {
                score += 100
            } else if (normEntry.startsWith(normalizedTarget) || normalizedTarget in normEntry) {
                score += 40
            }
            if (targetYear != null && entry.releaseYear > 0) {
                val diff = kotlin.math.abs(entry.releaseYear - targetYear)
                if (diff == 0) score += 50 else if (diff == 1) score += 25
            }
            if (entry.posterUrl.isNotBlank()) score += 10
            score
        }
    }

    private fun normalizeLookupTitle(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    suspend fun fetchMovieDetail(tmdbId: Long): Result<HydratedMediaResult> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.failure(TmdbMissingKeyException())
        try {
            val url = "$BASE_URL/movie/$tmdbId".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("append_to_response", "credits,watch/providers,recommendations,external_ids,videos")
                .build()
                .toString()
            val root = executeGetJson(url)

            val genresArr = root.optJSONArray("genres") ?: JSONArray()
            val genres = buildList {
                for (i in 0 until genresArr.length()) {
                    val name = genresArr.optJSONObject(i)?.optString("name").orEmpty()
                    if (name.isNotBlank()) add(normalizeTmdbGenreName(name))
                }
            }.distinct()

            val runtime = root.optInt("runtime", 0)
            val durationLabel = if (runtime > 0) "$runtime min" else "Feature Film"

            val creditsObj = root.optJSONObject("credits")
            val crewArr = creditsObj?.optJSONArray("crew") ?: JSONArray()
            val castArr = creditsObj?.optJSONArray("cast") ?: JSONArray()

            val artists = mutableListOf<ArtistProfile>()
            val castMembers = mutableListOf<CreditMember>()
            val crewMembers = mutableListOf<CreditMember>()
            var directorName = "Unknown Director"
            val entryId = "tmdb_m_$tmdbId"

            val seenCrew = mutableSetOf<String>()
            val importantCrewJobs = setOf(
                "Director", "Writer", "Screenplay", "Story", "Creator",
                "Director of Photography", "Cinematography", "Original Music Composer",
                "Composer", "Producer", "Executive Producer", "Editor",
            )
            val prioritizedCrew = (0 until crewArr.length())
                .mapNotNull { crewArr.optJSONObject(it) }
                .sortedBy { c ->
                    when (c.optString("job")) {
                        "Director" -> 0
                        "Writer", "Screenplay", "Story" -> 1
                        "Director of Photography", "Cinematography" -> 2
                        "Original Music Composer", "Composer" -> 3
                        "Editor" -> 4
                        "Producer", "Executive Producer" -> 5
                        else -> 6
                    }
                }
            for (c in prioritizedCrew) {
                val job = c.optString("job").ifBlank { c.optString("department").ifBlank { "Crew" } }
                val name = c.optString("name").trim()
                val pid = c.optLong("id", 0L)
                if (name.isBlank()) continue
                if (job == "Director" && directorName == "Unknown Director") {
                    directorName = name
                }
                val key = "${pid}_$job"
                if (crewMembers.size < 30 && (job in importantCrewJobs || crewMembers.size < 12) && seenCrew.add(key)) {
                    val img = buildPosterUrl(c.optString("profile_path"))
                    val artistId = if (pid > 0L) "tmdb_p_$pid" else ""
                    crewMembers.add(
                        CreditMember(
                            artistId = artistId,
                            name = name,
                            role = job,
                            department = c.optString("department").ifBlank { job },
                            profileImageUrl = img,
                            isCrew = true,
                        ),
                    )
                    if (pid > 0L && artists.none { it.id == artistId }) {
                        artists.add(
                            ArtistProfile(
                                id = artistId,
                                name = name,
                                primaryRole = job,
                                biography = "Tap to load full TMDB biography & credits.",
                                credits = listOf(entryId),
                                profileImageUrl = img,
                            ),
                        )
                    }
                }
            }

            for (i in 0 until minOf(30, castArr.length())) {
                val actor = castArr.optJSONObject(i) ?: continue
                val pid = actor.optLong("id", 0L)
                val name = actor.optString("name").trim()
                if (name.isBlank()) continue
                val img = buildPosterUrl(actor.optString("profile_path"))
                val role = actor.optString("character").ifBlank { "Actor" }
                val artistId = if (pid > 0L) "tmdb_p_$pid" else ""
                castMembers.add(
                    CreditMember(
                        artistId = artistId,
                        name = name,
                        role = role,
                        department = "Acting",
                        profileImageUrl = img,
                        isCrew = false,
                    ),
                )
                if (pid > 0L && artists.none { it.id == artistId }) {
                    artists.add(
                        ArtistProfile(
                            id = artistId,
                            name = name,
                            primaryRole = role,
                            biography = "Tap to load full TMDB biography & credits.",
                            credits = listOf(entryId),
                            profileImageUrl = img,
                        ),
                    )
                }
            }

            val relatedEntries = mutableListOf<MediaEntry>()
            val relatedItems = mutableListOf<RelatedMediaItem>()
            val collectionObj = root.optJSONObject("belongs_to_collection")
            val collectionId = collectionObj?.optLong("id", 0L) ?: 0L
            if (collectionId > 0L) {
                runCatching {
                    val colUrl = "$BASE_URL/collection/$collectionId".toHttpUrl().newBuilder()
                        .addQueryParameter("api_key", apiKey)
                        .addQueryParameter("language", "en-US")
                        .build()
                        .toString()
                    val colRoot = executeGetJson(colUrl)
                    val partsArr = colRoot.optJSONArray("parts") ?: JSONArray()
                    val colName = colRoot.optString("name").ifBlank { "Franchise" }
                    val parts = (0 until partsArr.length())
                        .mapNotNull { partsArr.optJSONObject(it) }
                        .filter { it.optLong("id", 0L) != tmdbId && it.optLong("id", 0L) > 0L }
                        .sortedBy { it.optString("release_date").ifBlank { "9999" } }
                    for (part in parts) {
                        val parsed = parseMovieSummary(part, null)
                        relatedEntries.add(parsed)
                        relatedItems.add(
                            RelatedMediaItem(
                                id = parsed.id,
                                title = parsed.title,
                                subtitle = listOfNotNull(
                                    parsed.releaseYear.takeIf { it > 0 }?.toString(),
                                    colName,
                                ).joinToString(" · "),
                                mediaType = MediaType.MOVIE,
                                posterUrl = parsed.posterUrl,
                                releaseYear = parsed.releaseYear,
                                relationType = "Franchise",
                                isNavigable = true,
                            ),
                        )
                    }
                }
            }

            val (trailerUrl, trailerLabel) = extractYouTubeTrailer(root.optJSONObject("videos"))
            val providers = extractWatchProvider(root.optJSONObject("watch/providers"))
            val recsArr = root.optJSONObject("recommendations")?.optJSONArray("results") ?: JSONArray()
            val relatedIds = relatedItems.map { it.id }.toSet()
            val similarEntries = buildList {
                for (i in 0 until recsArr.length()) {
                    if (size >= 10) break
                    val rec = recsArr.optJSONObject(i) ?: continue
                    val parsed = parseMovieSummary(rec, null)
                    if (parsed.id !in relatedIds && parsed.id != entryId) {
                        add(parsed)
                    }
                }
            }

            val releaseYear = root.optString("release_date").take(4).toIntOrNull() ?: 0
            val tagline = root.optString("tagline").trim()
            val imdbId = root.optString("imdb_id")
                .takeIf { it.startsWith("tt") }
                ?: root.optJSONObject("external_ids")?.optString("imdb_id")?.takeIf { it.startsWith("tt") }
                .orEmpty()
            val entry = MediaEntry(
                id = entryId,
                title = root.optString("title").ifBlank { root.optString("original_title") },
                mediaType = MediaType.MOVIE,
                platform = providers,
                releaseYear = releaseYear,
                durationLabel = durationLabel,
                genres = genres.ifEmpty { listOf("Drama") },
                director = directorName,
                castIds = artists.map { it.id },
                synopsis = root.optString("overview").ifBlank { "No synopsis available on TMDB." },
                moodTags = genres.map { it.lowercase() },
                posterUrl = buildPosterUrl(root.optString("poster_path")),
                backdropUrl = buildBackdropUrl(root.optString("backdrop_path")),
                editorialSubtitle = tagline.ifBlank { "$releaseYear · MOVIE" },
                similarIds = similarEntries.map { it.id },
                voteAverage = root.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                detailsHydrated = true,
                imdbId = imdbId,
                originalLanguage = root.optString("original_language").orEmpty(),
                popularity = root.optDouble("popularity", 0.0),
                trailerUrl = trailerUrl,
                trailerLabel = trailerLabel,
                relatedItems = relatedItems,
                castMembers = castMembers,
                crewMembers = crewMembers,
            )

            Result.success(HydratedMediaResult(entry, artists, relatedEntries + similarEntries))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun fetchTvDetail(tmdbId: Long): Result<HydratedMediaResult> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.failure(TmdbMissingKeyException())
        try {
            val url = "$BASE_URL/tv/$tmdbId".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("append_to_response", "credits,watch/providers,recommendations,external_ids,videos")
                .build()
                .toString()
            val root = executeGetJson(url)

            val genresArr = root.optJSONArray("genres") ?: JSONArray()
            val genres = buildList {
                for (i in 0 until genresArr.length()) {
                    val name = genresArr.optJSONObject(i)?.optString("name").orEmpty()
                    if (name.isNotBlank()) add(normalizeTmdbGenreName(name))
                }
            }.distinct()

            val seasons = root.optInt("number_of_seasons", 0)
            val episodes = root.optInt("number_of_episodes", 0)
            val durationLabel = when {
                seasons > 0 && episodes > 0 -> "$seasons Seasons · $episodes Eps"
                episodes > 0 -> "$episodes Episodes"
                else -> "TV Series"
            }

            val entryId = "tmdb_tv_$tmdbId"
            val artists = mutableListOf<ArtistProfile>()
            val castMembers = mutableListOf<CreditMember>()
            val crewMembers = mutableListOf<CreditMember>()
            val creatorsArr = root.optJSONArray("created_by") ?: JSONArray()
            var creatorName = "Series Creator"
            for (i in 0 until creatorsArr.length()) {
                val c = creatorsArr.optJSONObject(i) ?: continue
                val name = c.optString("name").trim()
                if (name.isBlank()) continue
                if (i == 0) creatorName = name
                val pid = c.optLong("id", 0L)
                val img = buildPosterUrl(c.optString("profile_path"))
                val artistId = if (pid > 0L) "tmdb_p_$pid" else ""
                crewMembers.add(
                    CreditMember(
                        artistId = artistId,
                        name = name,
                        role = "Creator",
                        department = "Creating",
                        profileImageUrl = img,
                        isCrew = true,
                    ),
                )
                if (pid > 0L && artists.none { it.id == artistId }) {
                    artists.add(
                        ArtistProfile(
                            id = artistId,
                            name = name,
                            primaryRole = "Creator",
                            biography = "Tap to load full TMDB biography & credits.",
                            credits = listOf(entryId),
                            profileImageUrl = img,
                        ),
                    )
                }
            }

            val creditsObj = root.optJSONObject("credits")
            val crewArr = creditsObj?.optJSONArray("crew") ?: JSONArray()
            val seenCrew = crewMembers.map { "${it.artistId}_${it.role}" }.toMutableSet()
            for (i in 0 until crewArr.length()) {
                if (crewMembers.size >= 25) break
                val c = crewArr.optJSONObject(i) ?: continue
                val name = c.optString("name").trim()
                val job = c.optString("job").ifBlank { c.optString("department").ifBlank { "Crew" } }
                val pid = c.optLong("id", 0L)
                val key = "${pid}_$job"
                if (name.isBlank() || !seenCrew.add(key)) continue
                val img = buildPosterUrl(c.optString("profile_path"))
                val artistId = if (pid > 0L) "tmdb_p_$pid" else ""
                crewMembers.add(
                    CreditMember(
                        artistId = artistId,
                        name = name,
                        role = job,
                        department = c.optString("department").ifBlank { job },
                        profileImageUrl = img,
                        isCrew = true,
                    ),
                )
                if (pid > 0L && artists.none { it.id == artistId }) {
                    artists.add(
                        ArtistProfile(
                            id = artistId,
                            name = name,
                            primaryRole = job,
                            biography = "Tap to load full TMDB biography & credits.",
                            credits = listOf(entryId),
                            profileImageUrl = img,
                        ),
                    )
                }
            }

            val castArr = creditsObj?.optJSONArray("cast") ?: JSONArray()
            for (i in 0 until minOf(30, castArr.length())) {
                val actor = castArr.optJSONObject(i) ?: continue
                val pid = actor.optLong("id", 0L)
                val name = actor.optString("name").trim()
                if (name.isBlank()) continue
                val img = buildPosterUrl(actor.optString("profile_path"))
                val role = actor.optString("character").ifBlank { "Cast" }
                val artistId = if (pid > 0L) "tmdb_p_$pid" else ""
                castMembers.add(
                    CreditMember(
                        artistId = artistId,
                        name = name,
                        role = role,
                        department = "Acting",
                        profileImageUrl = img,
                        isCrew = false,
                    ),
                )
                if (pid > 0L && artists.none { it.id == artistId }) {
                    artists.add(
                        ArtistProfile(
                            id = artistId,
                            name = name,
                            primaryRole = role,
                            biography = "Tap to load full TMDB biography & credits.",
                            credits = listOf(entryId),
                            profileImageUrl = img,
                        ),
                    )
                }
            }

            val seasonsArr = root.optJSONArray("seasons") ?: JSONArray()
            val showPoster = buildPosterUrl(root.optString("poster_path"))
            val tvSeasons: List<TvSeason> = buildList {
                for (i in 0 until seasonsArr.length()) {
                    val s = seasonsArr.optJSONObject(i) ?: continue
                    val seasonNum = s.optInt("season_number", -1)
                    if (seasonNum < 0) continue
                    val sName = s.optString("name").ifBlank { if (seasonNum == 0) "Specials" else "Season $seasonNum" }
                    val epCount = s.optInt("episode_count", 0)
                    val seasonEpisodes: List<TvEpisode> = if (epCount > 0) {
                        runCatching {
                            val seasonUrl = "$BASE_URL/tv/$tmdbId/season/$seasonNum".toHttpUrl().newBuilder()
                                .addQueryParameter("api_key", apiKey)
                                .addQueryParameter("language", "en-US")
                                .build()
                                .toString()
                            val seasonRoot = executeGetJson(seasonUrl)
                            val epsArr = seasonRoot.optJSONArray("episodes") ?: JSONArray()
                            buildList {
                                for (j in 0 until epsArr.length()) {
                                    val ep = epsArr.optJSONObject(j) ?: continue
                                    val epNum = ep.optInt("episode_number", 0)
                                    if (epNum <= 0) continue
                                    add(
                                        TvEpisode(
                                            id = "${entryId}_s_${seasonNum}_e_$epNum",
                                            seasonNumber = seasonNum,
                                            episodeNumber = epNum,
                                            title = ep.optString("name").ifBlank { "Episode $epNum" },
                                            overview = ep.optString("overview").orEmpty(),
                                            airDate = ep.optString("air_date").orEmpty(),
                                            stillUrl = buildStillUrl(ep.optString("still_path")),
                                        ),
                                    )
                                }
                            }.sortedBy { it.episodeNumber }
                        }.getOrDefault(emptyList())
                    } else emptyList()
                    add(
                        TvSeason(
                            seasonNumber = seasonNum,
                            name = sName,
                            overview = s.optString("overview").orEmpty(),
                            airDate = s.optString("air_date").orEmpty(),
                            episodes = seasonEpisodes,
                        ),
                    )
                }
            }.sortedBy { it.seasonNumber }
            val relatedItems = buildList {
                for (i in 0 until seasonsArr.length()) {
                    val s = seasonsArr.optJSONObject(i) ?: continue
                    val seasonNum = s.optInt("season_number", -1)
                    if (seasonNum < 0) continue
                    val sName = s.optString("name").ifBlank { if (seasonNum == 0) "Specials" else "Season $seasonNum" }
                    val epCount = s.optInt("episode_count", 0)
                    val sYear = s.optString("air_date").take(4).toIntOrNull() ?: 0
                    add(
                        RelatedMediaItem(
                            id = "${entryId}_s_$seasonNum",
                            title = sName,
                            subtitle = listOfNotNull(
                                epCount.takeIf { it > 0 }?.let { "$it Eps" },
                                sYear.takeIf { it > 0 }?.toString(),
                            ).joinToString(" · "),
                            mediaType = MediaType.TV_SHOW,
                            posterUrl = buildPosterUrl(s.optString("poster_path")).ifBlank { showPoster },
                            releaseYear = sYear,
                            relationType = if (seasonNum == 0) "Special" else "Season",
                            isNavigable = false,
                        ),
                    )
                }
            }

            val (trailerUrl, trailerLabel) = extractYouTubeTrailer(root.optJSONObject("videos"))
            val providers = extractWatchProvider(root.optJSONObject("watch/providers"))
            val recsArr = root.optJSONObject("recommendations")?.optJSONArray("results") ?: JSONArray()
            val similarEntries = buildList {
                for (i in 0 until minOf(10, recsArr.length())) {
                    val rec = recsArr.optJSONObject(i) ?: continue
                    add(parseTvSummary(rec, null))
                }
            }

            val releaseYear = root.optString("first_air_date").take(4).toIntOrNull() ?: 0
            val tagline = root.optString("tagline").trim()
            val imdbId = root.optJSONObject("external_ids")?.optString("imdb_id")
                ?.takeIf { it.startsWith("tt") }.orEmpty()
            val entry = MediaEntry(
                id = entryId,
                title = root.optString("name").ifBlank { root.optString("original_name") },
                mediaType = MediaType.TV_SHOW,
                platform = providers,
                releaseYear = releaseYear,
                durationLabel = durationLabel,
                genres = genres.ifEmpty { listOf("Drama") },
                director = creatorName,
                castIds = artists.map { it.id },
                synopsis = root.optString("overview").ifBlank { "No synopsis available on TMDB." },
                moodTags = genres.map { it.lowercase() },
                posterUrl = showPoster,
                backdropUrl = buildBackdropUrl(root.optString("backdrop_path")),
                editorialSubtitle = tagline.ifBlank { "$releaseYear · SERIES" },
                seasons = tvSeasons,
                similarIds = similarEntries.map { it.id },
                voteAverage = root.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
                detailsHydrated = true,
                imdbId = imdbId,
                originalLanguage = root.optString("original_language").orEmpty(),
                popularity = root.optDouble("popularity", 0.0),
                trailerUrl = trailerUrl,
                trailerLabel = trailerLabel,
                relatedItems = relatedItems,
                castMembers = castMembers,
                crewMembers = crewMembers,
            )

            Result.success(HydratedMediaResult(entry, artists, similarEntries))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchPeople(query: String, directorsOnly: Boolean = false): Result<List<ArtistProfile>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.failure(TmdbMissingKeyException())
        val clean = query.trim()
        if (clean.length < 2) return@withContext Result.success(emptyList())
        try {
            val url = "$BASE_URL/search/person".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("include_adult", "false")
                .addQueryParameter("query", clean)
                .build()
                .toString()
            val root = executeGetJson(url)
            val results = root.optJSONArray("results") ?: JSONArray()
            val list = buildList {
                for (i in 0 until results.length()) {
                    val obj = results.optJSONObject(i) ?: continue
                    val pid = obj.optLong("id", 0L)
                    val name = obj.optString("name").trim()
                    if (pid <= 0L || name.isBlank()) continue
                    val dept = obj.optString("known_for_department").ifBlank { "Filmmaker" }
                    if (directorsOnly && !dept.equals("Directing", ignoreCase = true) && !dept.equals("Writing", ignoreCase = true)) {
                        continue
                    }
                    val knownFor = obj.optJSONArray("known_for")?.let { arr ->
                        (0 until minOf(3, arr.length()))
                            .mapNotNull { arr.optJSONObject(it) }
                            .mapNotNull { k -> k.optString("title").ifBlank { k.optString("name") }.takeIf { it.isNotBlank() } }
                            .joinToString(" · ")
                    }.orEmpty()
                    add(
                        ArtistProfile(
                            id = "tmdb_p_$pid",
                            name = name,
                            primaryRole = if (dept.equals("Directing", ignoreCase = true)) "Director" else dept,
                            biography = if (knownFor.isNotBlank()) "Known for: $knownFor" else "Tap to load full TMDB profile.",
                            credits = emptyList(),
                            profileImageUrl = buildPosterUrl(obj.optString("profile_path")),
                            detailsHydrated = false,
                        ),
                    )
                }
            }
            Result.success(list.take(24))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun extractYouTubeTrailer(videosObj: JSONObject?): Pair<String, String> {
        val results = videosObj?.optJSONArray("results") ?: return "" to ""
        val candidates = (0 until results.length()).mapNotNull { results.optJSONObject(it) }
            .filter { it.optString("site").equals("YouTube", ignoreCase = true) && it.optString("key").isNotBlank() }
        val chosen = candidates.firstOrNull {
            it.optString("type").equals("Trailer", ignoreCase = true) && it.optBoolean("official", false)
        } ?: candidates.firstOrNull {
            it.optString("type").equals("Trailer", ignoreCase = true)
        } ?: candidates.firstOrNull {
            it.optString("type").equals("Teaser", ignoreCase = true)
        } ?: candidates.firstOrNull()
        if (chosen == null) return "" to ""
        val key = chosen.optString("key").trim()
        if (!key.matches(Regex("^[a-zA-Z0-9_-]{6,20}$"))) return "" to ""
        val label = chosen.optString("name").ifBlank { "Watch Trailer" }
        return "https://www.youtube.com/watch?v=$key" to label
    }

    suspend fun fetchPersonDetail(personId: Long): Result<Pair<ArtistProfile, List<MediaEntry>>> = withContext(Dispatchers.IO) {
        if (!isConfigured()) return@withContext Result.failure(TmdbMissingKeyException())
        try {
            val url = "$BASE_URL/person/$personId".toHttpUrl().newBuilder()
                .addQueryParameter("api_key", apiKey)
                .addQueryParameter("language", "en-US")
                .addQueryParameter("append_to_response", "combined_credits")
                .build()
                .toString()
            val root = executeGetJson(url)
            val creditsObj = root.optJSONObject("combined_credits")
            val castArr = creditsObj?.optJSONArray("cast") ?: JSONArray()
            val crewArr = creditsObj?.optJSONArray("crew") ?: JSONArray()

            val creditedEntries = mutableListOf<MediaEntry>()
            val seenIds = mutableSetOf<String>()
            val allCreditObjs = buildList {
                for (i in 0 until crewArr.length()) crewArr.optJSONObject(i)?.let { add(it) }
                for (i in 0 until castArr.length()) castArr.optJSONObject(i)?.let { add(it) }
            }.sortedByDescending { it.optDouble("popularity", 0.0) }

            for (obj in allCreditObjs) {
                if (creditedEntries.size >= 10) break
                val type = obj.optString("media_type")
                val entry = when (type) {
                    "movie" -> parseMovieSummary(obj, null)
                    "tv" -> parseTvSummary(obj, null)
                    else -> null
                } ?: continue
                if (seenIds.add(entry.id)) {
                    creditedEntries.add(entry)
                }
            }

            val profile = ArtistProfile(
                id = "tmdb_p_$personId",
                name = root.optString("name"),
                primaryRole = root.optString("known_for_department").ifBlank { "Filmmaker" },
                biography = root.optString("biography").ifBlank { "Biography unavailable on TMDB." },
                credits = creditedEntries.map { it.id },
                profileImageUrl = buildPosterUrl(root.optString("profile_path")),
                detailsHydrated = true,
            )
            Result.success(profile to creditedEntries)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun parseMovieSummary(obj: JSONObject, hintedPlatform: String?): MediaEntry {
        val tmdbId = obj.optLong("id", 0L)
        val genreIds = obj.optJSONArray("genre_ids") ?: JSONArray()
        val genres = buildList {
            for (i in 0 until genreIds.length()) {
                MOVIE_GENRE_ID_TO_NAME[genreIds.optInt(i)]?.let { add(it) }
            }
        }.ifEmpty { listOf("Drama") }
        val year = obj.optString("release_date").take(4).toIntOrNull() ?: 0
        return MediaEntry(
            id = "tmdb_m_$tmdbId",
            title = obj.optString("title").ifBlank { obj.optString("original_title") },
            mediaType = MediaType.MOVIE,
            platform = hintedPlatform.orEmpty(),
            releaseYear = year,
            durationLabel = "Feature Film",
            genres = genres,
            director = "",
            castIds = emptyList(),
            synopsis = obj.optString("overview").ifBlank { "Tap to load full synopsis & credits." },
            moodTags = genres.map { it.lowercase() },
            posterUrl = buildPosterUrl(obj.optString("poster_path")),
            backdropUrl = buildBackdropUrl(obj.optString("backdrop_path")),
            editorialSubtitle = if (year > 0) "$year · MOVIE" else "MOVIE",
            voteAverage = obj.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
            detailsHydrated = false,
            originalLanguage = obj.optString("original_language").orEmpty(),
            popularity = obj.optDouble("popularity", 0.0),
        )
    }

    private fun parseTvSummary(obj: JSONObject, hintedPlatform: String?): MediaEntry {
        val tmdbId = obj.optLong("id", 0L)
        val genreIds = obj.optJSONArray("genre_ids") ?: JSONArray()
        val genres = buildList {
            for (i in 0 until genreIds.length()) {
                TV_GENRE_ID_TO_NAME[genreIds.optInt(i)]?.let { add(it) }
            }
        }.ifEmpty { listOf("Drama") }
        val year = obj.optString("first_air_date").take(4).toIntOrNull() ?: 0
        return MediaEntry(
            id = "tmdb_tv_$tmdbId",
            title = obj.optString("name").ifBlank { obj.optString("original_name") },
            mediaType = MediaType.TV_SHOW,
            platform = hintedPlatform.orEmpty(),
            releaseYear = year,
            durationLabel = "TV Series",
            genres = genres,
            director = "",
            castIds = emptyList(),
            synopsis = obj.optString("overview").ifBlank { "Tap to load full synopsis & credits." },
            moodTags = genres.map { it.lowercase() },
            posterUrl = buildPosterUrl(obj.optString("poster_path")),
            backdropUrl = buildBackdropUrl(obj.optString("backdrop_path")),
            editorialSubtitle = if (year > 0) "$year · SERIES" else "SERIES",
            voteAverage = obj.optDouble("vote_average", 0.0).takeIf { it > 0.0 },
            detailsHydrated = false,
            originalLanguage = obj.optString("original_language").orEmpty(),
            popularity = obj.optDouble("popularity", 0.0),
        )
    }

    private fun matchesClientSideFilters(entry: MediaEntry, filter: ExploreFilterState): Boolean {
        val matchesGenre = filter.selectedGenre == null ||
            entry.genres.any { it.equals(filter.selectedGenre, ignoreCase = true) }
        val matchesLanguage = filter.selectedLanguage.isNullOrBlank() ||
            entry.originalLanguage.isBlank() ||
            entry.originalLanguage.equals(filter.selectedLanguage, ignoreCase = true)
        val matchesFrom = filter.yearFrom == null || (entry.releaseYear > 0 && entry.releaseYear >= filter.yearFrom)
        val matchesTo = filter.yearTo == null || (entry.releaseYear > 0 && entry.releaseYear <= filter.yearTo)
        val matchesScore = filter.minRating == null || (entry.voteAverage ?: 0.0) >= filter.minRating
        return matchesGenre && matchesLanguage && matchesFrom && matchesTo && matchesScore
    }

    private fun extractWatchProvider(providersObj: JSONObject?): String {
        val results = providersObj?.optJSONObject("results") ?: return "Streaming"
        val regionObj = results.optJSONObject("IN") ?: results.optJSONObject("US") ?: run {
            val firstKey = results.keys().asSequence().firstOrNull() ?: return "Streaming"
            results.optJSONObject(firstKey)
        } ?: return "Streaming"

        val flatrate = regionObj.optJSONArray("flatrate") ?: regionObj.optJSONArray("ads") ?: JSONArray()
        for (i in 0 until flatrate.length()) {
            val name = flatrate.optJSONObject(i)?.optString("provider_name").orEmpty()
            val mapped = normalizeProviderName(name)
            if (mapped != null) return mapped
        }
        return flatrate.optJSONObject(0)?.optString("provider_name")?.ifBlank { null } ?: "Streaming"
    }

    private fun normalizeProviderName(raw: String): String? {
        val low = raw.lowercase()
        return when {
            "netflix" in low -> "Netflix"
            "amazon" in low || "prime video" in low -> "Amazon Prime"
            "max" in low || "hbo" in low -> "HBO"
            "apple tv" in low -> "Apple Original"
            "hotstar" in low || "disney" in low -> "Hotstar"
            "zee5" in low -> "Zee5"
            "mx player" in low -> "MX Player"
            "sonyliv" in low || "sony liv" in low -> "Sony Liv"
            "crunchyroll" in low -> "Crunchyroll"
            "jiocinema" in low || "jio cinema" in low -> "Jio Cinema"
            else -> null
        }
    }

    private fun normalizeTmdbGenreName(raw: String): String = when (raw) {
        "Science Fiction" -> "Sci-Fi"
        "Sci-Fi & Fantasy" -> "Sci-Fi"
        "Action & Adventure" -> "Action"
        "War & Politics" -> "War"
        else -> raw
    }

    private fun mapTmdbMovieSort(sort: SortOrder): String = when (sort) {
        SortOrder.DEFAULT, SortOrder.POPULAR, SortOrder.TRENDING -> "popularity.desc"
        SortOrder.LATEST, SortOrder.YEAR_NEWEST -> "primary_release_date.desc"
        SortOrder.HIGHEST_RATED -> "vote_average.desc"
        SortOrder.LOWEST_RATED -> "vote_average.asc"
        SortOrder.YEAR_OLDEST -> "primary_release_date.asc"
        SortOrder.TITLE_AZ -> "title.asc"
    }

    private fun mapTmdbTvSort(sort: SortOrder): String = when (sort) {
        SortOrder.DEFAULT, SortOrder.POPULAR, SortOrder.TRENDING -> "popularity.desc"
        SortOrder.LATEST, SortOrder.YEAR_NEWEST -> "first_air_date.desc"
        SortOrder.HIGHEST_RATED -> "vote_average.desc"
        SortOrder.LOWEST_RATED -> "vote_average.asc"
        SortOrder.YEAR_OLDEST -> "first_air_date.asc"
        SortOrder.TITLE_AZ -> "name.asc"
    }

    private fun buildStillUrl(path: String): String {
        if (path.isBlank()) return ""
        return "https://image.tmdb.org/t/p/w780${path}"
    }

    private fun buildPosterUrl(path: String): String =
        if (!path.isNullOrBlank() && path != "null") "$IMAGE_W500$path" else ""

    private fun buildBackdropUrl(path: String?): String =
        if (!path.isNullOrBlank() && path != "null") "$IMAGE_W780$path" else ""

    private fun executeGetJson(url: String): JSONObject {
        val request = Request.Builder().url(url).get().build()
        httpClient.newCall(request).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("TMDB HTTP ${response.code}: ${raw.take(180)}")
            }
            return JSONObject(raw)
        }
    }

    companion object {
        private const val BASE_URL = "https://api.themoviedb.org/3"
        private const val IMAGE_W500 = "https://image.tmdb.org/t/p/w500"
        private const val IMAGE_W780 = "https://image.tmdb.org/t/p/w780"

        private val MOVIE_GENRE_ID_TO_NAME = mapOf(
            28 to "Action",
            12 to "Adventure",
            16 to "Animation",
            35 to "Comedy",
            80 to "Crime",
            99 to "Documentary",
            18 to "Drama",
            10751 to "Family",
            14 to "Fantasy",
            36 to "History",
            27 to "Horror",
            10402 to "Music",
            9648 to "Mystery",
            10749 to "Romance",
            878 to "Sci-Fi",
            53 to "Thriller",
            10752 to "War",
            37 to "Western",
        )

        private val MOVIE_GENRE_NAME_TO_ID = MOVIE_GENRE_ID_TO_NAME.entries.associate { (k, v) -> v to k }

        private val TV_GENRE_ID_TO_NAME = mapOf(
            10759 to "Action",
            16 to "Animation",
            35 to "Comedy",
            80 to "Crime",
            99 to "Documentary",
            18 to "Drama",
            10751 to "Family",
            10762 to "Family",
            9648 to "Mystery",
            10765 to "Sci-Fi",
            10768 to "War",
            37 to "Western",
        )

        private val TV_GENRE_NAME_TO_ID = mapOf(
            "Action" to 10759,
            "Adventure" to 10759,
            "Animation" to 16,
            "Comedy" to 35,
            "Crime" to 80,
            "Documentary" to 99,
            "Drama" to 18,
            "Family" to 10751,
            "Fantasy" to 10765,
            "Mystery" to 9648,
            "Sci-Fi" to 10765,
            "Thriller" to 80,
            "Suspense" to 9648,
            "War" to 10768,
            "Western" to 37,
        )

        private val PLATFORM_TO_TMDB_PROVIDER = mapOf(
            "Netflix" to "8",
            "Amazon Prime" to "9|119",
            "HBO" to "1899|384",
            "Apple Original" to "350|2",
            "Hotstar" to "122|337",
            "Zee5" to "232",
            "MX Player" to "515",
            "Sony Liv" to "237",
            "Crunchyroll" to "283",
            "Jio Cinema" to "220",
        )
    }
}

class TmdbMissingKeyException : IllegalStateException("TMDB_API_KEY not configured in AI Studio Secrets.")

data class HydratedMediaResult(
    val entry: MediaEntry,
    val artists: List<ArtistProfile>,
    val similarEntries: List<MediaEntry>,
)

data class ScoredCatalogHit(
    val entry: MediaEntry,
    val popularity: Double,
    val voteCount: Int,
    val isPersonCredit: Boolean = false,
)
