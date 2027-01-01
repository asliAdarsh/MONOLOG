package com.example

import android.database.sqlite.SQLiteDatabase
import com.example.data.local.monologMigration7To8Statements
import com.example.data.local.monologMigration8To9Statements
import com.example.data.local.monologMigration9To10Statements
import com.example.data.local.monologMigration10To11Statements
import com.example.data.model.MediaEntry
import com.example.data.model.MediaType
import com.example.data.model.StatusTag
import com.example.data.model.TvEpisode
import com.example.data.model.TvSeason
import com.example.data.model.UserMediaState
import com.example.data.model.buildUpNextItems
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class TvProgressTest {

    @Test
    fun `migration 7 to 8 preserves cached media and creates episode progress`() {
        val db = SQLiteDatabase.create(null)
        try {
            db.execSQL("CREATE TABLE `cached_media` (`mediaId` TEXT NOT NULL PRIMARY KEY, `title` TEXT NOT NULL)")
            db.execSQL("INSERT INTO `cached_media` (`mediaId`, `title`) VALUES ('tmdb_tv_1', 'Severance')")
            monologMigration7To8Statements().forEach(db::execSQL)

            db.rawQuery("SELECT `title`, `seasonsJson` FROM `cached_media` WHERE `mediaId` = 'tmdb_tv_1'", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("Severance", c.getString(0))
                assertEquals("", c.getString(1))
            }
            db.rawQuery("PRAGMA table_info(`episode_progress`)", null).use { c ->
                val columns = buildList {
                    while (c.moveToNext()) add(c.getString(c.getColumnIndexOrThrow("name")))
                }
                assertTrue(columns.containsAll(listOf("userId", "mediaId", "seasonNumber", "episodeNumber", "watched")))
                assertEquals(6, columns.size)
            }
        } finally {
            db.close()
        }
    }

    private fun show(): MediaEntry = MediaEntry(
        id = "tmdb_tv_100",
        title = "Test Show",
        mediaType = MediaType.TV_SHOW,
        platform = "",
        releaseYear = 2024,
        durationLabel = "",
        genres = listOf("Drama"),
        director = "",
        castIds = emptyList(),
        synopsis = "",
        moodTags = emptyList(),
        seasons = listOf(
            TvSeason(
                seasonNumber = 1,
                name = "Season 1",
                episodes = listOf(
                    TvEpisode("s1e1", 1, 1, "Pilot"),
                    TvEpisode("s1e2", 1, 2, "Second"),
                ),
            ),
            TvSeason(
                seasonNumber = 2,
                name = "Season 2",
                episodes = listOf(
                    TvEpisode("s2e1", 2, 1, "Return"),
                ),
            ),
        ),
    )

    @Test
    fun `migration 8 to 9 creates feed caches with cursor columns`() {
        val db = SQLiteDatabase.create(null)
        try {
            monologMigration8To9Statements().forEach(db::execSQL)
            db.execSQL(
                "INSERT INTO `cached_community_posts` (`postId`, `payloadJson`, `createdAtEpochMs`, `fetchedAtEpochMs`) VALUES ('p1', '{}', 100, 200)",
            )
            db.rawQuery("SELECT `payloadJson`, `fetchedAtEpochMs` FROM `cached_community_posts` WHERE `postId` = 'p1'", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("{}", c.getString(0))
                assertEquals(200L, c.getLong(1))
            }
            db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name='cached_public_collections'", null).use { c ->
                assertTrue(c.moveToFirst())
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 9 to 10 removes ignored statuses and creates dismissed titles`() {
        val db = SQLiteDatabase.create(null)
        try {
            db.execSQL("CREATE TABLE `media_states` (`mediaId` TEXT NOT NULL, `userId` TEXT NOT NULL, `statusTag` TEXT)")
            db.execSQL("INSERT INTO `media_states` VALUES ('ignored', 'u1', 'Ignored')")
            db.execSQL("INSERT INTO `media_states` VALUES ('watched', 'u1', 'Finished')")
            monologMigration9To10Statements().forEach(db::execSQL)

            db.rawQuery("SELECT `mediaId` FROM `media_states` ORDER BY `mediaId`", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("watched", c.getString(0))
                assertTrue(!c.moveToNext())
            }
            db.execSQL(
                "INSERT INTO `dismissed_titles` (`userId`, `mediaId`, `dismissedAtEpochMs`) VALUES ('u1', 'm1', 123)",
            )
            db.rawQuery("SELECT `dismissedAtEpochMs` FROM `dismissed_titles` WHERE `mediaId` = 'm1'", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals(123L, c.getLong(0))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `migration 10 to 11 creates swipe discovery seen table`() {
        val db = SQLiteDatabase.create(null)
        try {
            monologMigration10To11Statements().forEach(db::execSQL)
            db.execSQL(
                "INSERT INTO `swipe_discovery_seen` (`userId`, `mediaId`, `action`, `seenAtEpochMs`) VALUES ('u1', 'm1', 'FINISHED', 42)",
            )
            db.rawQuery("SELECT `mediaId`, `action` FROM `swipe_discovery_seen` WHERE `userId` = 'u1'", null).use { c ->
                assertTrue(c.moveToFirst())
                assertEquals("m1", c.getString(0))
                assertEquals("FINISHED", c.getString(1))
            }
        } finally {
            db.close()
        }
    }

    @Test
    fun `up next returns the next unwatched episode and skips finished shows`() {
        val catalog = listOf(show())
        val progress = mapOf("tmdb_tv_100" to setOf("1:1"))
        val result = buildUpNextItems(catalog, emptyMap(), progress)
        assertEquals(1, result.size)
        assertEquals(1, result.first().seasonNumber)
        assertEquals(2, result.first().episode.episodeNumber)

        val finished = buildUpNextItems(
            catalog,
            mapOf("tmdb_tv_100" to UserMediaState("tmdb_tv_100", statusTag = StatusTag.FINISHED)),
            progress,
        )
        assertTrue(finished.isEmpty())
    }

    @Test
    fun `up next advances across seasons when a season is complete`() {
        val result = buildUpNextItems(
            listOf(show()),
            emptyMap(),
            mapOf("tmdb_tv_100" to setOf("1:1", "1:2")),
        )
        assertEquals(2, result.first().seasonNumber)
        assertEquals(1, result.first().episode.episodeNumber)
    }
}
