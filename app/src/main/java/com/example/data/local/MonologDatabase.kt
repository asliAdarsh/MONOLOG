package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        MediaStateEntity::class,
        PlaylistEntity::class,
        SavedCollectionEntity::class,
        SearchHistoryEntity::class,
        DiscussionEntity::class,
        CommentEntity::class,
        SnapshotEntity::class,
        PendingSyncEntity::class,
        CachedMediaEntity::class,
        CachedArtistEntity::class,
        DismissedTitleEntity::class,
        SwipeDiscoverySeenEntity::class,
        EpisodeProgressEntity::class,
        CachedCommunityPostEntity::class,
        CachedPublicCollectionEntity::class,
    ],
    version = 11,
    exportSchema = false,
)
abstract class MonologDatabase : RoomDatabase() {
    abstract fun monologDao(): MonologDao

    companion object {
        @Volatile
        private var instance: MonologDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_media` (
                        `mediaId` TEXT NOT NULL PRIMARY KEY,
                        `title` TEXT NOT NULL,
                        `mediaType` TEXT NOT NULL,
                        `platform` TEXT NOT NULL,
                        `releaseYear` INTEGER NOT NULL,
                        `durationLabel` TEXT NOT NULL,
                        `genresSerialized` TEXT NOT NULL,
                        `director` TEXT NOT NULL,
                        `castIdsSerialized` TEXT NOT NULL,
                        `synopsis` TEXT NOT NULL,
                        `moodTagsSerialized` TEXT NOT NULL,
                        `posterUrl` TEXT NOT NULL,
                        `backdropUrl` TEXT NOT NULL,
                        `editorialSubtitle` TEXT NOT NULL,
                        `similarIdsSerialized` TEXT NOT NULL,
                        `voteAverage` REAL,
                        `detailsHydrated` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cached_artists` (
                        `artistId` TEXT NOT NULL PRIMARY KEY,
                        `name` TEXT NOT NULL,
                        `primaryRole` TEXT NOT NULL,
                        `biography` TEXT NOT NULL,
                        `creditsSerialized` TEXT NOT NULL,
                        `profileImageUrl` TEXT NOT NULL,
                        `detailsHydrated` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `playlists` ADD COLUMN `isPublic` INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE `playlists` ADD COLUMN `description` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `discussions` ADD COLUMN `mediaTitle` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `discussions` ADD COLUMN `authorId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `discussions` ADD COLUMN `authorHandle` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `discussions` ADD COLUMN `authorAvatar` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `discussions` ADD COLUMN `mediaAttachmentType` TEXT NOT NULL DEFAULT 'NONE'")
                db.execSQL("ALTER TABLE `discussions` ADD COLUMN `mediaAttachmentUrl` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `comments` ADD COLUMN `authorId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `comments` ADD COLUMN `authorHandle` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `comments` ADD COLUMN `authorAvatar` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `comments` ADD COLUMN `gifUrl` TEXT NOT NULL DEFAULT ''")

                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `imdbId` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `originalLanguage` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `popularity` REAL NOT NULL DEFAULT 0.0")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `imdbRating` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `rottenTomatoesScore` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `metacriticScore` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `externalRatingsHydrated` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `trailerUrl` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `trailerLabel` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `relatedItemsJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `castMembersJson` TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE `cached_media` ADD COLUMN `crewMembersJson` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `saved_collections` (
                        `collectionId` TEXT NOT NULL,
                        `userId` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `description` TEXT NOT NULL,
                        `sortMode` TEXT NOT NULL,
                        `mediaIdsSerialized` TEXT NOT NULL,
                        `posterUrlsSerialized` TEXT NOT NULL,
                        `ownerId` TEXT NOT NULL,
                        `ownerName` TEXT NOT NULL,
                        `ownerHandle` TEXT NOT NULL,
                        `savedAtEpochMs` INTEGER NOT NULL,
                        `updatedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`, `collectionId`)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `search_history` (
                        `userId` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `query` TEXT NOT NULL,
                        `searchedAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`userId`, `category`, `query`)
                    )
                    """.trimIndent(),
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `saved_collections` ADD COLUMN `saveCount` INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                monologMigration7To8Statements().forEach(db::execSQL)
            }
        }

        private val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                monologMigration8To9Statements().forEach(db::execSQL)
            }
        }

        private val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                monologMigration9To10Statements().forEach(db::execSQL)
            }
        }

        private val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                monologMigration10To11Statements().forEach(db::execSQL)
            }
        }

        fun getInstance(context: Context): MonologDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    MonologDatabase::class.java,
                    "monolog_cache.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11)
                    .build()
                    .also { instance = it }
            }
        }
    }
}

internal fun monologMigration8To9Statements(): List<String> = listOf(
    """
    CREATE TABLE IF NOT EXISTS `cached_community_posts` (
        `postId` TEXT NOT NULL,
        `payloadJson` TEXT NOT NULL,
        `createdAtEpochMs` INTEGER NOT NULL,
        `fetchedAtEpochMs` INTEGER NOT NULL,
        PRIMARY KEY(`postId`)
    )
    """.trimIndent(),
    """
    CREATE TABLE IF NOT EXISTS `cached_public_collections` (
        `collectionId` TEXT NOT NULL,
        `payloadJson` TEXT NOT NULL,
        `updatedAtEpochMs` INTEGER NOT NULL,
        `fetchedAtEpochMs` INTEGER NOT NULL,
        PRIMARY KEY(`collectionId`)
    )
    """.trimIndent(),
)

internal fun monologMigration7To8Statements(): List<String> = listOf(
    "ALTER TABLE `cached_media` ADD COLUMN `seasonsJson` TEXT NOT NULL DEFAULT ''",
    """
    CREATE TABLE IF NOT EXISTS `episode_progress` (
        `userId` TEXT NOT NULL,
        `mediaId` TEXT NOT NULL,
        `seasonNumber` INTEGER NOT NULL,
        `episodeNumber` INTEGER NOT NULL,
        `watched` INTEGER NOT NULL,
        `updatedAtEpochMs` INTEGER NOT NULL,
        PRIMARY KEY(`userId`, `mediaId`, `seasonNumber`, `episodeNumber`)
    )
    """.trimIndent(),
)

internal fun monologMigration9To10Statements(): List<String> = listOf(
    "DELETE FROM `media_states` WHERE `statusTag` IN ('Ignored', 'IGNORED')",
    """
    CREATE TABLE IF NOT EXISTS `dismissed_titles` (
        `userId` TEXT NOT NULL,
        `mediaId` TEXT NOT NULL,
        `dismissedAtEpochMs` INTEGER NOT NULL,
        PRIMARY KEY(`userId`, `mediaId`)
    )
    """.trimIndent(),
)

internal fun monologMigration10To11Statements(): List<String> = listOf(
    """
    CREATE TABLE IF NOT EXISTS `swipe_discovery_seen` (
        `userId` TEXT NOT NULL,
        `mediaId` TEXT NOT NULL,
        `action` TEXT NOT NULL,
        `seenAtEpochMs` INTEGER NOT NULL,
        PRIMARY KEY(`userId`, `mediaId`)
    )
    """.trimIndent(),
)
