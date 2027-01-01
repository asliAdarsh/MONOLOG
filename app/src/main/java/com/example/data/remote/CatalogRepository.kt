package com.example.data.remote

import com.example.data.local.MonologDao
import com.example.data.local.toCachedEntity
import com.example.data.local.toDomain
import com.example.data.model.ArtistProfile
import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.SortOrder
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class CatalogPageResult(
    val entries: List<MediaEntry>,
    val tmdbKeyMissing: Boolean = false,
    val warningMessage: String? = null,
    val networkUnavailable: Boolean = false,
)

internal fun isNetworkUnavailableError(error: Throwable?): Boolean {
    var current = error
    while (current != null) {
        if (current is java.net.UnknownHostException ||
            current is java.net.ConnectException ||
            current is java.net.SocketTimeoutException ||
            current is java.net.NoRouteToHostException
        ) {
            return true
        }
        current = current.cause
    }
    return false
}

class CatalogRepository(
    private val dao: MonologDao,
    private val tmdbClient: TmdbClient = TmdbClient(),
    private val aniListClient: AniListAndJikanClient = AniListAndJikanClient(),
    val omdbClient: OmdbClient = OmdbClient(),
) {
    fun observeCachedMedia(): Flow<List<MediaEntry>> =
        dao.observeCachedMedia().map { rows -> rows.map { it.toDomain() } }

    fun observeCachedArtists(): Flow<List<ArtistProfile>> =
        dao.observeCachedArtists().map { rows -> rows.map { it.toDomain() } }

    suspend fun loadCatalogPage(
        filter: ExploreFilterState,
        page: Int,
        defaultSort: SortOrder,
        offlineMode: Boolean,
    ): CatalogPageResult {
        if (offlineMode) {
            return CatalogPageResult(
                entries = dao.getCachedMediaOnce().map { it.toDomain() },
                tmdbKeyMissing = !tmdbClient.isConfigured(),
                warningMessage = "Offline Mode active — showing cached titles.",
            )
        }

        val isSearch = filter.query.isNotBlank()
        val effectiveSort = if (filter.sortOrder == SortOrder.DEFAULT) {
            if (isSearch) SortOrder.DEFAULT else defaultSort
        } else {
            filter.sortOrder
        }
        val wantMovies = filter.selectedMediaType == null || filter.selectedMediaType == MediaType.MOVIE
        val wantTv = filter.selectedMediaType == null || filter.selectedMediaType == MediaType.TV_SHOW
        val wantAnime = filter.selectedMediaType == null || filter.selectedMediaType == MediaType.ANIME

        return coroutineScope {
            val movieDeferred = if (wantMovies) {
                async { tmdbClient.searchOrDiscoverMoviesRanked(filter, page, effectiveSort) }
            } else null
            val tvDeferred = if (wantTv) {
                async { tmdbClient.searchOrDiscoverTvRanked(filter, page, effectiveSort) }
            } else null
            val animeDeferred = if (wantAnime) {
                async { aniListClient.searchOrDiscoverAnimeRanked(filter, page, effectiveSort) }
            } else null
            val personDeferred = if (isSearch && page == 1 && (wantMovies || wantTv)) {
                async { tmdbClient.searchPersonWorks(filter.query, filter) }
            } else null

            val movieRes = movieDeferred?.await()
            val tvRes = tvDeferred?.await()
            val animeRes = animeDeferred?.await()
            val personRes = personDeferred?.await()

            val tmdbMissing = (movieRes?.exceptionOrNull() is TmdbMissingKeyException) ||
                (tvRes?.exceptionOrNull() is TmdbMissingKeyException)

            val movieHits = movieRes?.getOrNull().orEmpty()
            val tvHits = tvRes?.getOrNull().orEmpty()
            val animeHits = animeRes?.getOrNull().orEmpty()
            val personHits = personRes?.getOrNull().orEmpty()

            val combinedEntries: List<MediaEntry> = if (isSearch) {
                mergeAndRankSearchHits(
                    query = filter.query,
                    effectiveSort = effectiveSort,
                    personHits = personHits,
                    movieHits = movieHits,
                    tvHits = tvHits,
                    animeHits = animeHits,
                )
            } else {
                interleaveLists(
                    movieHits.map { it.entry },
                    tvHits.map { it.entry },
                    animeHits.map { it.entry },
                )
            }

            if (combinedEntries.isNotEmpty()) {
                // Preserve hydrated details already cached in Room
                val existing = dao.getCachedMediaOnce().associateBy { it.mediaId }
                val mergedForCache = combinedEntries.map { fresh ->
                    val old = existing[fresh.id]
                    if (old != null && old.detailsHydrated) {
                        old.copy(
                            posterUrl = fresh.posterUrl.ifBlank { old.posterUrl },
                            backdropUrl = fresh.backdropUrl.ifBlank { old.backdropUrl },
                            voteAverage = fresh.voteAverage ?: old.voteAverage,
                            director = old.director.ifBlank { fresh.director },
                            originalLanguage = old.originalLanguage.ifBlank { fresh.originalLanguage },
                            popularity = maxOf(old.popularity, fresh.popularity),
                        )
                    } else {
                        fresh.toCachedEntity()
                    }
                }
                dao.upsertCachedMedia(mergedForCache)
            }

            val errors = listOfNotNull(
                movieRes?.exceptionOrNull()?.takeIf { it !is TmdbMissingKeyException },
                tvRes?.exceptionOrNull()?.takeIf { it !is TmdbMissingKeyException },
                animeRes?.exceptionOrNull(),
            )
            val networkUnavailable = errors.any(::isNetworkUnavailableError)
            val warning = when {
                tmdbMissing && (wantMovies || wantTv) ->
                    "Add TMDB_API_KEY in AI Studio Secrets for live Movies & TV Shows. Anime via AniList is active."
                combinedEntries.isEmpty() && networkUnavailable ->
                    "No internet connection."
                combinedEntries.isEmpty() && errors.isNotEmpty() ->
                    "Unable to reach catalog APIs. Try again."
                else -> null
            }

            CatalogPageResult(
                entries = combinedEntries,
                tmdbKeyMissing = tmdbMissing,
                warningMessage = warning,
                networkUnavailable = networkUnavailable && combinedEntries.isEmpty(),
            )
        }
    }

    suspend fun ensureMediaHydrated(mediaId: String, offlineMode: Boolean) {
        if (offlineMode) return
        val existing = dao.getCachedMediaById(mediaId)
        val hasRichDetails = existing != null && (
            existing.castMembersJson.isNotBlank() ||
                existing.crewMembersJson.isNotBlank() ||
                existing.trailerUrl.isNotBlank() ||
                existing.relatedItemsJson.isNotBlank()
            )
        if (existing != null && existing.detailsHydrated && hasRichDetails) {
            if (!existing.externalRatingsHydrated && omdbClient.isConfigured()) {
                hydrateOmdbRatings(existing.toDomain())
            }
            return
        }

        val result = when {
            mediaId.startsWith("tmdb_m_") -> {
                val id = mediaId.removePrefix("tmdb_m_").toLongOrNull() ?: return
                tmdbClient.fetchMovieDetail(id)
            }
            mediaId.startsWith("tmdb_tv_") -> {
                val id = mediaId.removePrefix("tmdb_tv_").toLongOrNull() ?: return
                tmdbClient.fetchTvDetail(id)
            }
            mediaId.startsWith("ani_") && !mediaId.startsWith("ani_mal_") -> {
                val id = mediaId.removePrefix("ani_").toLongOrNull() ?: return
                aniListClient.fetchAnimeDetail(id)
            }
            else -> return
        }

        result.onSuccess { hydrated ->
            val withOmdb = if (omdbClient.isConfigured()) {
                val omdb = omdbClient.fetchRatings(
                    imdbId = hydrated.entry.imdbId,
                    title = hydrated.entry.title,
                    year = hydrated.entry.releaseYear.takeIf { it > 0 },
                ).getOrNull()
                if (omdb != null) {
                    hydrated.entry.copy(
                        imdbId = hydrated.entry.imdbId.ifBlank { omdb.imdbId },
                        imdbRating = omdb.imdbRating,
                        rottenTomatoesScore = omdb.rottenTomatoesScore,
                        metacriticScore = omdb.metacriticScore,
                        externalRatingsHydrated = true,
                    )
                } else {
                    hydrated.entry
                }
            } else {
                hydrated.entry
            }
            dao.upsertCachedMediaItem(withOmdb.toCachedEntity())
            if (hydrated.artists.isNotEmpty()) {
                val existingArtists = dao.getCachedArtistsOnce().associateBy { it.artistId }
                val mergedArtists = hydrated.artists.map { a ->
                    val old = existingArtists[a.id]
                    if (old != null && old.detailsHydrated) {
                        old.copy(
                            creditsSerialized = (old.toDomain().credits + a.credits).distinct().joinToString("\u001F"),
                        )
                    } else {
                        a.toCachedEntity()
                    }
                }
                dao.upsertCachedArtists(mergedArtists)
            }
            if (hydrated.similarEntries.isNotEmpty()) {
                val existingMedia = dao.getCachedMediaOnce().associateBy { it.mediaId }
                val newSims = hydrated.similarEntries.filter { it.id !in existingMedia }.map { it.toCachedEntity() }
                if (newSims.isNotEmpty()) dao.upsertCachedMedia(newSims)
            }
        }
    }

    private suspend fun hydrateOmdbRatings(entry: MediaEntry) {
        val omdb = omdbClient.fetchRatings(
            imdbId = entry.imdbId,
            title = entry.title,
            year = entry.releaseYear.takeIf { it > 0 },
        ).getOrNull() ?: return
        dao.upsertCachedMediaItem(
            entry.copy(
                imdbId = entry.imdbId.ifBlank { omdb.imdbId },
                imdbRating = omdb.imdbRating,
                rottenTomatoesScore = omdb.rottenTomatoesScore,
                metacriticScore = omdb.metacriticScore,
                externalRatingsHydrated = true,
            ).toCachedEntity(),
        )
    }

    fun isOmdbConfigured(): Boolean = omdbClient.isConfigured()

    suspend fun ensureArtistHydrated(artistId: String, offlineMode: Boolean) {
        if (offlineMode) return
        val existing = dao.getCachedArtistById(artistId)
        if (existing != null && existing.detailsHydrated) return

        val result = when {
            artistId.startsWith("tmdb_p_") -> {
                val id = artistId.removePrefix("tmdb_p_").toLongOrNull() ?: return
                tmdbClient.fetchPersonDetail(id)
            }
            artistId.startsWith("ani_s_") -> {
                val id = artistId.removePrefix("ani_s_").toLongOrNull() ?: return
                aniListClient.fetchStaffDetail(id)
            }
            else -> return
        }

        result.onSuccess { (profile, credits) ->
            dao.upsertCachedArtist(profile.toCachedEntity())
            if (credits.isNotEmpty()) {
                val existingMedia = dao.getCachedMediaOnce().associateBy { it.mediaId }
                val toInsert = credits.filter { it.id !in existingMedia }.map { it.toCachedEntity() }
                if (toInsert.isNotEmpty()) dao.upsertCachedMedia(toInsert)
            }
        }
    }

    suspend fun hydrateMissingIds(mediaIds: Collection<String>, offlineMode: Boolean) {
        if (offlineMode || mediaIds.isEmpty()) return
        val cachedIds = dao.getCachedMediaOnce().map { it.mediaId }.toSet()
        mediaIds.distinct()
            .filter { it !in cachedIds }
            .take(15)
            .forEach { id -> ensureMediaHydrated(id, offlineMode = false) }
    }

    suspend fun searchAcrossAllSources(
        query: String,
        offlineMode: Boolean,
    ): List<MediaEntry> {
        val clean = query.trim()
        if (clean.isBlank()) return dao.getCachedMediaOnce().map { it.toDomain() }
        if (offlineMode) {
            return dao.getCachedMediaOnce().map { it.toDomain() }.filter {
                it.title.contains(clean, ignoreCase = true) ||
                    it.director.contains(clean, ignoreCase = true) ||
                    it.genres.any { g -> g.contains(clean, ignoreCase = true) }
            }
        }
        val filter = ExploreFilterState(query = clean)
        return loadCatalogPage(filter, page = 1, defaultSort = SortOrder.DEFAULT, offlineMode = false).entries
    }

    suspend fun searchPeopleAcrossSources(
        query: String,
        directorsOnly: Boolean,
        offlineMode: Boolean,
    ): List<ArtistProfile> {
        val clean = query.trim()
        val cached = dao.getCachedArtistsOnce().map { it.toDomain() }.filter { artist ->
            val matchesRole = !directorsOnly ||
                artist.primaryRole.contains("director", ignoreCase = true) ||
                artist.primaryRole.contains("creator", ignoreCase = true)
            val matchesQuery = clean.isBlank() ||
                artist.name.contains(clean, ignoreCase = true) ||
                artist.primaryRole.contains(clean, ignoreCase = true)
            matchesRole && matchesQuery
        }
        if (offlineMode || clean.length < 2) return cached.take(40)
        return coroutineScope {
            val tmdbDef = async { tmdbClient.searchPeople(clean, directorsOnly) }
            val aniDef = async { aniListClient.searchStaff(clean, directorsOnly) }
            val remote = tmdbDef.await().getOrNull().orEmpty() + aniDef.await().getOrNull().orEmpty()
            val merged = (remote + cached).distinctBy { it.id }
            if (remote.isNotEmpty()) {
                val existingIds = dao.getCachedArtistsOnce().map { it.artistId }.toSet()
                val newOnes = remote.filter { it.id !in existingIds }.map { it.toCachedEntity() }
                if (newOnes.isNotEmpty()) dao.upsertCachedArtists(newOnes)
            }
            merged.take(40)
        }
    }

    suspend fun resolveAiSuggestions(
        suggestions: List<AiTitleSuggestion>,
    ): AiResolutionBatch = coroutineScope {
        if (suggestions.isEmpty()) return@coroutineScope AiResolutionBatch(emptyList(), tmdbKeyMissing = false)
        val cachedById = dao.getCachedMediaOnce().associateBy { it.mediaId }

        val outcomes = suggestions.map { suggestion ->
            async {
                val res = when (suggestion.mediaType) {
                    MediaType.MOVIE -> tmdbClient.findBestMovieMatch(suggestion.title, suggestion.releaseYear)
                    MediaType.TV_SHOW -> tmdbClient.findBestTvMatch(suggestion.title, suggestion.releaseYear)
                    MediaType.ANIME -> aniListClient.findBestAnimeMatch(suggestion.title, suggestion.releaseYear)
                }
                suggestion to res
            }
        }.awaitAll()

        var tmdbMissing = false
        val resolved = mutableListOf<ResolvedAiMatch>()
        val toCache = mutableListOf<com.example.data.local.CachedMediaEntity>()
        val seenIds = mutableSetOf<String>()

        outcomes.forEach { (suggestion, res) ->
            if (res.exceptionOrNull() is TmdbMissingKeyException) {
                tmdbMissing = true
            }
            val fresh = res.getOrNull()
            if (fresh != null && seenIds.add(fresh.id)) {
                val existing = cachedById[fresh.id]
                val effective = if (existing != null && existing.detailsHydrated) {
                    existing.toDomain().copy(
                        posterUrl = fresh.posterUrl.ifBlank { existing.posterUrl },
                        voteAverage = fresh.voteAverage ?: existing.voteAverage,
                    )
                } else {
                    fresh
                }
                resolved.add(ResolvedAiMatch(suggestion, effective))
                if (existing == null || !existing.detailsHydrated) {
                    toCache.add(effective.toCachedEntity())
                }
            }
        }

        if (toCache.isNotEmpty()) {
            dao.upsertCachedMedia(toCache)
        }

        AiResolutionBatch(matches = resolved, tmdbKeyMissing = tmdbMissing)
    }

    suspend fun clearLocalCatalogCache() {
        dao.clearCachedMedia()
        dao.clearCachedArtists()
    }

    private fun mergeAndRankSearchHits(
        query: String,
        effectiveSort: SortOrder,
        personHits: List<ScoredCatalogHit>,
        movieHits: List<ScoredCatalogHit>,
        tvHits: List<ScoredCatalogHit>,
        animeHits: List<ScoredCatalogHit>,
    ): List<MediaEntry> {
        val mergedById = linkedMapOf<String, ScoredCatalogHit>()
        val all = personHits + movieHits + tvHits + animeHits
        for (hit in all) {
            val prev = mergedById[hit.entry.id]
            if (prev == null) {
                mergedById[hit.entry.id] = hit
            } else {
                val mergedEntry = prev.entry.copy(
                    director = prev.entry.director.ifBlank { hit.entry.director },
                    posterUrl = prev.entry.posterUrl.ifBlank { hit.entry.posterUrl },
                    voteAverage = prev.entry.voteAverage ?: hit.entry.voteAverage,
                )
                mergedById[hit.entry.id] = ScoredCatalogHit(
                    entry = mergedEntry,
                    popularity = maxOf(prev.popularity, hit.popularity),
                    voteCount = maxOf(prev.voteCount, hit.voteCount),
                    isPersonCredit = prev.isPersonCredit || hit.isPersonCredit,
                )
            }
        }
        val hits = mergedById.values.toList()
        if (effectiveSort != SortOrder.DEFAULT) {
            return hits.map { it.entry }
        }
        return rankCrossMediumSearchHits(query, hits).map { it.entry }
    }

    private fun interleaveLists(
        a: List<MediaEntry>,
        b: List<MediaEntry>,
        c: List<MediaEntry>,
    ): List<MediaEntry> {
        val maxLen = maxOf(a.size, b.size, c.size)
        return buildList {
            for (i in 0 until maxLen) {
                if (i < a.size) add(a[i])
                if (i < b.size) add(b[i])
                if (i < c.size) add(c[i])
            }
        }
    }
}

internal fun rankCrossMediumSearchHits(
    query: String,
    hits: List<ScoredCatalogHit>,
): List<ScoredCatalogHit> {
    val normQ = query.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
    val qTokens = normQ.split(" ").filter { it.length >= 2 }
    return hits.sortedByDescending { hit ->
        val normTitle = hit.entry.title.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
        val normDirector = hit.entry.director.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()
        val titleBoost = when {
            normQ.isNotEmpty() && normTitle == normQ -> 1050.0
            normQ.isNotEmpty() && normTitle.startsWith(normQ) -> 450.0
            qTokens.isNotEmpty() && qTokens.all { it in normTitle } -> 220.0
            else -> 0.0
        }
        val directorBoost = when {
            qTokens.isNotEmpty() && normDirector.isNotBlank() && qTokens.all { it in normDirector } -> 500.0
            hit.isPersonCredit -> 350.0
            else -> 0.0
        }
        val posterBonus = if (hit.entry.posterUrl.isNotBlank()) 25.0 else 0.0
        val popularityWeight = kotlin.math.ln(1.0 + hit.voteCount) * 85.0 + hit.popularity * 1.5
        titleBoost + directorBoost + posterBonus + popularityWeight
    }
}

data class ResolvedAiMatch(
    val suggestion: AiTitleSuggestion,
    val entry: MediaEntry,
)

data class AiResolutionBatch(
    val matches: List<ResolvedAiMatch>,
    val tmdbKeyMissing: Boolean,
)
