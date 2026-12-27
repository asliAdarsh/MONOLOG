package com.example

import com.example.data.model.ExploreFilterState
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.SortOrder
import com.example.data.model.defaultExploreShowcaseCategories
import com.example.data.model.filterExploreShowcaseEntries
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
    fun `default showcase includes trending top rated award and genre categories`() {
        val ids = defaultExploreShowcaseCategories().map { it.id }
        assertTrue(ids.containsAll(listOf("trending_movies", "trending_tv", "trending_anime")))
        assertTrue(ids.containsAll(listOf("top_rated_movies", "award_movies", "genre_crime", "genre_psych_thriller")))
        assertEquals(ids.size, ids.distinct().size)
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
}
