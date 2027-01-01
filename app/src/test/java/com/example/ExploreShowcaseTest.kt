package com.example

import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.SortOrder
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.buildForYouRecommendations
import com.example.data.model.defaultExploreShowcaseCategories
import com.example.data.model.filterExploreShowcaseEntries
import com.example.data.model.forYouExploreShowcaseCategories
import com.example.data.remote.isNetworkUnavailableError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExploreShowcaseTest {

    private fun entry(
        id: String,
        type: MediaType,
        genres: List<String> = emptyList(),
        rating: Double = 7.0,
        popularity: Double = 1.0,
    ) = MediaEntry(
        id = id,
        title = id,
        mediaType = type,
        platform = "",
        releaseYear = 2020,
        durationLabel = "",
        genres = genres,
        director = "",
        castIds = emptyList(),
        synopsis = "",
        moodTags = emptyList(),
        voteAverage = rating,
        popularity = popularity,
    )

    @Test
    fun `default showcase includes trending top rated and genre categories without award rows`() {
        val ids = defaultExploreShowcaseCategories().map { it.id }
        assertTrue(ids.containsAll(listOf("trending_movies", "trending_tv", "trending_anime")))
        assertTrue(ids.containsAll(listOf("top_rated_movies", "genre_crime", "genre_psych_thriller")))
        assertTrue(ids.none { it.startsWith("award_") })
        assertEquals(ids.size, ids.distinct().size)
    }

    @Test
    fun `for you rows exist for movies tv and anime`() {
        val categories = forYouExploreShowcaseCategories()
        assertEquals(
            listOf(MediaType.MOVIE, MediaType.TV_SHOW, MediaType.ANIME),
            categories.mapNotNull { it.filter.selectedMediaType },
        )
        assertEquals(categories.size, categories.map { it.id }.distinct().size)
    }

    @Test
    fun `network errors are recognized through nested causes`() {
        assertTrue(isNetworkUnavailableError(java.net.UnknownHostException("api.themoviedb.org")))
        assertTrue(isNetworkUnavailableError(RuntimeException(java.net.ConnectException("refused"))))
        assertTrue(!isNetworkUnavailableError(IllegalStateException("parse failed")))
        assertTrue(!isNetworkUnavailableError(null))
    }

    @Test
    fun `showcase filter matches media type genre and minimum rating and sorts`() {
        val source = listOf(
            entry("low", MediaType.MOVIE, listOf("Thriller"), rating = 6.5, popularity = 9.0),
            entry("popular", MediaType.MOVIE, listOf("Thriller"), rating = 7.4, popularity = 8.0),
            entry("acclaimed", MediaType.MOVIE, listOf("Thriller"), rating = 8.4, popularity = 2.0),
            entry("anime", MediaType.ANIME, listOf("Thriller"), rating = 9.0, popularity = 10.0),
        )
        val filter = ExploreFilterState(
            selectedMediaType = MediaType.MOVIE,
            selectedGenre = "Thriller",
            minRating = 7,
            sortOrder = SortOrder.HIGHEST_RATED,
        )
        assertEquals(
            listOf("acclaimed", "popular"),
            filterExploreShowcaseEntries(source, filter).map { it.id },
        )
    }

    @Test
    fun `for you ranks matching genres and excludes finished and plan to watch titles`() {
        val candidates = listOf(
            entry("seed", MediaType.MOVIE, listOf("Sci-Fi")),
            entry("match", MediaType.MOVIE, listOf("Sci-Fi"), rating = 8.1, popularity = 4.0),
            entry("finished", MediaType.MOVIE, listOf("Sci-Fi"), rating = 9.0, popularity = 99.0),
            entry("plan", MediaType.MOVIE, listOf("Sci-Fi"), rating = 9.0, popularity = 98.0),
            entry("other", MediaType.ANIME, listOf("Fantasy"), rating = 9.2, popularity = 90.0),
        )
        val states = mapOf(
            "seed" to UserMediaState("seed", statusTag = StatusTag.WATCHING),
            "finished" to UserMediaState("finished", statusTag = StatusTag.FINISHED),
            "plan" to UserMediaState("plan", statusTag = StatusTag.PLAN_TO_WATCH),
        )
        val result = buildForYouRecommendations(candidates, setOf("seed"), states)
        assertEquals("match", result.first().id)
        assertTrue(result.none { it.id in setOf("finished", "plan", "seed") })
    }

    @Test
    fun `for you falls back to trending when library is empty`() {
        val candidates = listOf(
            entry("low", MediaType.MOVIE, rating = 7.0, popularity = 1.0),
            entry("high", MediaType.MOVIE, rating = 6.0, popularity = 9.0),
        )
        assertEquals(
            listOf("high", "low"),
            buildForYouRecommendations(candidates, emptySet(), emptyMap()).map { it.id },
        )
    }
}
