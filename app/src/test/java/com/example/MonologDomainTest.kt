package com.example

import com.example.data.local.toCachedEntity
import com.example.data.local.toDomain
import com.example.data.model.AddonPlatform
import com.example.data.model.DiscussionComment
import com.example.data.model.DiscussionThread
import com.example.data.model.DuplicateStrategy
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.MonologTaxonomies
import com.example.data.model.MonologThemeMode
import com.example.data.model.PlaylistCollection
import com.example.data.model.StatusTag
import com.example.data.model.UserMediaState
import com.example.data.model.UserPreferences
import com.example.ui.theme.themeSwatchColors
import com.example.data.remote.AiSearchRepository
import com.example.data.remote.PendingUsernameStore
import com.example.data.remote.PortabilityService
import com.example.data.remote.ScoredCatalogHit
import com.example.data.remote.TmdbClient
import com.example.data.remote.formatHandleFromDisplayName
import com.example.data.remote.rankCrossMediumSearchHits
import com.example.data.remote.validateSignInInputs
import com.example.data.remote.validateSignUpInputs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MonologDomainTest {

    private fun sampleCatalog(): List<MediaEntry> = listOf(
        MediaEntry(
            id = "tmdb_m_27205",
            title = "Inception",
            mediaType = MediaType.MOVIE,
            platform = "Netflix",
            releaseYear = 2010,
            durationLabel = "148 min",
            genres = listOf("Action", "Sci-Fi", "Thriller"),
            director = "Christopher Nolan",
            castIds = listOf("tmdb_p_6193", "tmdb_p_24045"),
            synopsis = "A thief enters shared dreamscapes in a time loop of memory and guilt.",
            moodTags = listOf("Cerebral", "Dreamlike"),
            posterUrl = "https://image.tmdb.org/t/p/w500/edv5CZvWj09upOsy2Y6IwDhK8bt.jpg",
            voteAverage = 8.4,
            detailsHydrated = true,
        ),
        MediaEntry(
            id = "ani_9253",
            title = "Steins;Gate",
            mediaType = MediaType.ANIME,
            platform = "Crunchyroll",
            releaseYear = 2011,
            durationLabel = "24 eps",
            genres = listOf("Sci-Fi", "Suspense", "Time Travel"),
            director = "Hiroshi Hamasaki",
            castIds = listOf("ani_s_1001"),
            synopsis = "A self-proclaimed mad scientist uncovers a microwave time loop conspiracy.",
            moodTags = listOf("Suspenseful", "Time Loop"),
            posterUrl = "https://s4.anilist.co/file/anilistcdn/media/anime/cover/large/bx9253-x1Tub8f1f3k9.jpg",
            voteAverage = 9.1,
            detailsHydrated = true,
        ),
        MediaEntry(
            id = "tmdb_tv_95396",
            title = "Severance",
            mediaType = MediaType.TV_SHOW,
            platform = "Apple Original",
            releaseYear = 2022,
            durationLabel = "2 seasons",
            genres = listOf("Drama", "Mystery", "Sci-Fi"),
            director = "Ben Stiller",
            castIds = listOf("tmdb_p_36801"),
            synopsis = "Employees surgically sever work memories from personal life memories.",
            moodTags = listOf("Eerie", "Minimalist"),
            posterUrl = "https://image.tmdb.org/t/p/w500/lFf6LLrQjYldcZItzOkGmMMigP7.jpg",
            voteAverage = 8.4,
            detailsHydrated = true,
        ),
    )

    @Test
    fun `exact taxonomy counts match specification`() {
        assertEquals(10, MonologTaxonomies.STREAMING_PLATFORMS.size)
        assertEquals(23, MonologTaxonomies.MOVIE_GENRES.size)
        assertEquals(67, MonologTaxonomies.ANIME_GENRES.size)
    }

    @Test
    fun `letterboxd import converts 5-star ratings to 10-point scale and detects conflicts`() {
        val service = PortabilityService()
        val catalog = sampleCatalog()
        val sampleMovie = catalog.first { it.mediaType == MediaType.MOVIE }
        val existing = mapOf(
            sampleMovie.id to UserMediaState(
                mediaId = sampleMovie.id,
                statusTag = StatusTag.WATCHING,
                rating = 7,
            ),
        )
        val csv = """
            Name,Year,Rating,WatchedDate
            "${sampleMovie.title}",${sampleMovie.releaseYear},4.5,2026-01-10
            "Nonexistent Indie Film",2020,4.0,2026-01-11
        """.trimIndent()

        val preview = service.previewAddonImport(
            AddonPlatform.LETTERBOXD,
            csv,
            catalog,
            existing,
        )

        assertEquals(1, preview.matchedCount)
        assertEquals(1, preview.unmatchedCount)
        assertEquals(1, preview.conflictCount)
        assertEquals(9, preview.candidates.first().mappedRating)

        val skipped = service.resolveImportUpdates(preview, DuplicateStrategy.SKIP_EXISTING, existing)
        assertTrue(skipped.isEmpty())

        val overwritten = service.resolveImportUpdates(preview, DuplicateStrategy.OVERWRITE, existing)
        assertEquals(1, overwritten.size)
        assertEquals(9, overwritten.first().rating)
        assertEquals(StatusTag.FINISHED, overwritten.first().statusTag)
    }

    @Test
    fun `full json export and import backup round-trips cleanly`() {
        val service = PortabilityService()
        val states = listOf(
            UserMediaState(
                mediaId = "tmdb_m_27205",
                statusTag = StatusTag.FINISHED,
                rating = 9,
                reviewText = "Crisp architectural pacing.",
            ),
            UserMediaState(
                mediaId = "ani_9253",
                statusTag = StatusTag.WATCHING,
                rating = 10,
            ),
        )
        val playlists = listOf(
            PlaylistCollection(id = "pl_1", name = "Test Mix", mediaIds = listOf("tmdb_m_27205", "ani_9253")),
        )
        val discussions = listOf(
            DiscussionThread(
                id = "disc_1",
                mediaId = "tmdb_m_27205",
                mediaType = MediaType.MOVIE,
                title = "Ending totem ambiguity",
                body = "Did the top wobble or stay spinning?",
                authorName = "Test Archivist",
            ),
        )
        val comments = listOf(
            DiscussionComment(
                id = "cmt_1",
                mediaId = "tmdb_m_27205",
                discussionId = "disc_1",
                authorName = "Test Archivist",
                body = "Focus on the wedding ring instead of the top.",
            ),
        )
        val json = service.exportFullJson(
            prefs = UserPreferences(displayName = "Test Archivist"),
            states = states,
            playlists = playlists,
            discussions = discussions,
            comments = comments,
        )

        val preview = service.previewFullJsonImport(json).getOrNull()
        assertNotNull(preview)
        assertEquals(states.size, preview!!.mediaStateCount)
        assertEquals(1, preview.playlistCount)

        val parsed = service.parseFullJsonBackup(json)
        assertEquals(states.size, parsed.states.size)
        assertEquals("Test Mix", parsed.playlists.first().name)
        assertEquals(1, parsed.discussions.size)
        assertEquals(1, parsed.comments.size)
    }

    @Test
    fun `offline ai search ranks relevant story matches`() {
        val ai = AiSearchRepository()
        val matches = ai.offlineMatch(
            query = "time loop memory mystery",
            candidates = sampleCatalog(),
            minThreshold = 20,
        )
        assertTrue(matches.isNotEmpty())
        assertTrue(matches.all { it.fromOfflineFallback && it.relevancePercent >= 20 })
    }

    @Test
    fun `room metadata entity round-trips media entry fields including poster url`() {
        val original = sampleCatalog().first()
        val restored = original.toCachedEntity().toDomain()
        assertEquals(original.id, restored.id)
        assertEquals(original.title, restored.title)
        assertEquals(original.posterUrl, restored.posterUrl)
        assertEquals(original.voteAverage, restored.voteAverage)
        assertEquals(original.detailsHydrated, restored.detailsHydrated)
    }

    @Test
    fun `tmdb placeholder key is treated as unconfigured`() {
        val client = TmdbClient()
        if (BuildConfig.TMDB_API_KEY.isBlank() || BuildConfig.TMDB_API_KEY == "MY_TMDB_API_KEY") {
            assertFalse(client.isConfigured())
        }
    }

    @Test
    fun `plot description matches specific movie despite natural language stop words`() {
        val ai = AiSearchRepository()
        val homeAlone = MediaEntry(
            id = "tmdb_m_771",
            title = "Home Alone",
            mediaType = MediaType.MOVIE,
            platform = "Hotstar",
            releaseYear = 1990,
            durationLabel = "103 min",
            genres = listOf("Comedy", "Family"),
            director = "Chris Columbus",
            castIds = emptyList(),
            synopsis = "Eight-year-old Kevin McCallister is accidentally left behind at home when his family flies to Paris for vacation.",
            moodTags = listOf("holiday", "family", "slapstick"),
            posterUrl = "https://image.tmdb.org/t/p/w500/9wSbe4CwObACCQvaUVhWQyLR5Vz.jpg",
            voteAverage = 7.4,
            detailsHydrated = true,
        )
        val matches = ai.offlineMatch(
            query = "A movie in which family left a boy at home when they went for a vacation",
            candidates = sampleCatalog() + homeAlone,
            minThreshold = 35,
        )
        assertTrue(matches.isNotEmpty())
        assertEquals("Home Alone", matches.first().entry.title)
    }

    @Test
    fun `search ranking puts popular exact title and director matches ahead of obscure hits`() {
        val obscureHit = ScoredCatalogHit(
            entry = MediaEntry(
                id = "tmdb_m_999999",
                title = "Inception: Making Of Short",
                mediaType = MediaType.MOVIE,
                platform = "",
                releaseYear = 2011,
                durationLabel = "Feature Film",
                genres = listOf("Documentary"),
                director = "",
                castIds = emptyList(),
                synopsis = "Behind the scenes.",
                moodTags = emptyList(),
                posterUrl = "",
                voteAverage = 5.0,
            ),
            popularity = 1.2,
            voteCount = 4,
        )
        val popularExactHit = ScoredCatalogHit(
            entry = sampleCatalog().first(),
            popularity = 95.0,
            voteCount = 36000,
        )
        val rankedByTitle = rankCrossMediumSearchHits("Inception", listOf(obscureHit, popularExactHit))
        assertEquals("tmdb_m_27205", rankedByTitle.first().entry.id)

        val directorHit = ScoredCatalogHit(
            entry = sampleCatalog().first(),
            popularity = 95.0,
            voteCount = 36000,
            isPersonCredit = true,
        )
        val rankedByDirector = rankCrossMediumSearchHits("Christopher Nolan", listOf(obscureHit, directorHit))
        assertEquals("tmdb_m_27205", rankedByDirector.first().entry.id)
    }

    @Test
    fun `email auth validation and username handle formatting enforce safe constraints`() {
        assertNotNull(validateSignInInputs("", "secret123"))
        assertNotNull(validateSignInInputs("bad-email", "secret123"))
        assertNotNull(validateSignInInputs("user@example.com", ""))
        assertNull(validateSignInInputs("user@example.com", "secret123"))

        assertNotNull(validateSignUpInputs("a", "user@example.com", "secret123"))
        assertNotNull(validateSignUpInputs("Akira", "not-an-email", "secret123"))
        assertNotNull(validateSignUpInputs("Akira", "user@example.com", "12345"))
        assertNull(validateSignUpInputs("Akira Kurosawa", "user@example.com", "secret123"))

        assertEquals("@akirakurosawa", formatHandleFromDisplayName("Akira Kurosawa!"))
        assertEquals("@monolog", formatHandleFromDisplayName("   "))

        PendingUsernameStore.put("User@Example.COM", "  Adarsh  ")
        assertEquals("Adarsh", PendingUsernameStore.consume("user@example.com"))
        assertNull(PendingUsernameStore.consume("user@example.com"))
    }

    @Test
    fun `all theme modes including lavender and beige round-trip and provide swatches`() {
        assertTrue(MonologThemeMode.entries.contains(MonologThemeMode.LAVENDER))
        assertTrue(MonologThemeMode.entries.contains(MonologThemeMode.DUSK_LAVENDER))
        assertTrue(MonologThemeMode.entries.contains(MonologThemeMode.BEIGE))
        assertTrue(MonologThemeMode.entries.contains(MonologThemeMode.SAGE))
        assertTrue(MonologThemeMode.entries.contains(MonologThemeMode.TERRACOTTA))

        MonologThemeMode.entries.forEach { mode ->
            assertEquals(mode, MonologThemeMode.fromName(mode.name))
            val swatch = themeSwatchColors(mode)
            assertTrue(swatch.background != swatch.primary)
        }
    }
}
