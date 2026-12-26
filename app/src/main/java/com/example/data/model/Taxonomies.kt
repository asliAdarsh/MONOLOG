package com.example.data.model

enum class MediaType(val label: String) {
    MOVIE("Movie"),
    TV_SHOW("TV Show"),
    ANIME("Anime");

    companion object {
        fun fromLabel(raw: String?): MediaType =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
                ?: MOVIE
    }
}

enum class ExploreSectionTab(val label: String) {
    FILMS("Films"),
    COLLECTIONS("Collections"),
    REVIEWS("Reviews"),
}

enum class PostMediaType(val label: String) {
    NONE("Text"),
    IMAGE("Image"),
    VIDEO("Video");

    companion object {
        fun fromName(raw: String?): PostMediaType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

enum class ProfileFrameStyle(val label: String, val description: String) {
    MINIMAL("Minimal", "Clean hairline border"),
    CINEMA("Cinema Frame", "Double matte gallery border"),
    GLOW("Editorial Glow", "Primary accent highlight"),
    MONO("Monochrome", "High-contrast solid frame");

    companion object {
        fun fromName(raw: String?): ProfileFrameStyle =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MINIMAL
    }
}

enum class StatusTag(val label: String, val shortCode: String) {
    WATCHING("Watching", "W"),
    FINISHED("Finished", "F"),
    ON_HOLD("On Hold", "H"),
    DROPPED("Dropped", "D"),
    PLAN_TO_WATCH("Plan to Watch", "P");

    companion object {
        fun fromLabel(raw: String?): StatusTag? =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
    }
}

enum class MonologThemeMode(val label: String) {
    DARK("Obsidian"),
    LIGHT("Paper"),
    OLED("OLED"),
    LAVENDER("Lavender"),
    DUSK_LAVENDER("Dusk Violet"),
    BEIGE("Warm Beige"),
    SAGE("Forest Sage"),
    TERRACOTTA("Terracotta");

    companion object {
        fun fromName(raw: String?): MonologThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DARK
    }
}

enum class ViewMode(val label: String) {
    GRID("Grid"),
    ROWS("Rows");

    companion object {
        fun fromName(raw: String?): ViewMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: GRID
    }
}

enum class SortOrder(val label: String) {
    DEFAULT("Default"),
    POPULAR("Popular"),
    LATEST("Latest"),
    HIGHEST_RATED("Most Rated"),
    LOWEST_RATED("Lowest Rated"),
    YEAR_NEWEST("Year Newest"),
    YEAR_OLDEST("Year Oldest"),
    TITLE_AZ("Title A–Z");

    companion object {
        fun fromName(raw: String?): SortOrder =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEFAULT
    }
}

enum class PlaylistSortMode(val label: String) {
    CUSTOM("Custom Order"),
    MEDIA_TYPE("Media Type"),
    GENRE_PLATFORM("Genre / Platform"),
    CREATOR("Director / Actor"),
    YEAR("Release Year"),
    RATING("Rating");

    companion object {
        fun fromName(raw: String?): PlaylistSortMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: CUSTOM
    }
}

enum class DiscussionSortMode(val label: String) {
    LATEST("Latest"),
    MOST_ACTIVE("Most Active"),
    MOST_UPVOTED("Most Upvoted")
}

enum class DuplicateStrategy(val label: String, val description: String) {
    SKIP_EXISTING("Skip Existing", "Keep your current statuses and ratings unchanged."),
    OVERWRITE("Overwrite", "Replace existing statuses and ratings with imported values."),
    KEEP_NEWEST("Keep Newest", "Only update entries that are untagged or unrated.")
}

enum class AddonPlatform(val title: String, val subtitle: String, val formatHint: String) {
    MAL("MyAnimeList", "MAL XML Export / Import", "Supports MAL <myanimelist> XML or anime list backup"),
    LETTERBOXD("Letterboxd", "Ratings & Diary CSV", "Supports Letterboxd ratings.csv / watched.csv (0.5–5 scale)"),
    IMDB("IMDb", "Ratings & Watchlist CSV", "Supports IMDb export CSV with Title, Year, Your Rating"),
    ANILIST("AniList", "Public List Lookup & JSON", "Lookup any public AniList username or paste/import JSON")
}

object MonologTaxonomies {
    val STREAMING_PLATFORMS: List<String> = listOf(
        "Netflix",
        "Amazon Prime",
        "HBO",
        "Apple Original",
        "Hotstar",
        "Zee5",
        "MX Player",
        "Sony Liv",
        "Crunchyroll",
        "Jio Cinema",
    )

    val LANGUAGES: List<Pair<String, String>> = listOf(
        "en" to "English",
        "ja" to "Japanese",
        "ko" to "Korean",
        "hi" to "Hindi",
        "es" to "Spanish",
        "fr" to "French",
        "de" to "German",
        "it" to "Italian",
        "zh" to "Chinese",
        "ta" to "Tamil",
        "te" to "Telugu",
        "ml" to "Malayalam",
        "pt" to "Portuguese",
        "ru" to "Russian",
        "sv" to "Swedish",
    )

    fun languageLabel(code: String?): String {
        if (code.isNullOrBlank()) return "All Languages"
        return LANGUAGES.firstOrNull { it.first.equals(code, ignoreCase = true) }?.second
            ?: code.uppercase()
    }

    val MOVIE_GENRES: List<String> = listOf(
        "Action",
        "Adventure",
        "Animation",
        "Biography",
        "Comedy",
        "Crime",
        "Documentary",
        "Drama",
        "Family",
        "Fantasy",
        "History",
        "Horror",
        "Mystery",
        "Music",
        "Musical",
        "Romance",
        "Sci-Fi",
        "Sport",
        "Short",
        "Suspense",
        "Thriller",
        "War",
        "Western",
    )

    val ANIME_GENRES: List<String> = listOf(
        "Action",
        "Adult Cast",
        "Adventure",
        "Anthropomorphic",
        "Avant Garde",
        "Award Winning",
        "Boys Love",
        "CGDCT",
        "Childcare",
        "Comedy",
        "Crossdressing",
        "Detective",
        "Drama",
        "Ecchi",
        "Fantasy",
        "Gag Humor",
        "Gore",
        "Harem",
        "High Stakes Game",
        "Historical",
        "Horror",
        "Idols (Female)",
        "Idols (Male)",
        "Isekai",
        "Iyashikei",
        "Josei",
        "Kids",
        "Love Polygon",
        "Magical Sex Shift",
        "Mahou Shoujo",
        "Martial Arts",
        "Mecha",
        "Medical",
        "Military",
        "Music",
        "Mystery",
        "Mythology",
        "Organized Crime",
        "Otaku Culture",
        "Parody",
        "Performing Arts",
        "Pets",
        "Psychological",
        "Racing",
        "Reincarnation",
        "Romance",
        "Samurai",
        "School",
        "Sci-Fi",
        "Seinen",
        "Shoujo",
        "Shounen",
        "Showbiz",
        "Slice of Life",
        "Sports",
        "Strategy Game",
        "Super Power",
        "Supernatural",
        "Survival",
        "Suspense",
        "Team Sports",
        "Time Travel",
        "Urban Fantasy",
        "Vampire",
        "Video Game",
        "Villainess",
        "Workplace",
    )

    fun genresForMediaType(mediaType: MediaType?): List<String> = when (mediaType) {
        MediaType.MOVIE -> MOVIE_GENRES
        MediaType.TV_SHOW -> MOVIE_GENRES
        MediaType.ANIME -> ANIME_GENRES
        null -> (MOVIE_GENRES + ANIME_GENRES).distinct().sorted()
    }
}
