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

enum class SearchHubMode(val label: String) {
    SEARCH("Search"),
    AI_SEARCH("AI Search"),
}

enum class SearchCategoryTab(val label: String) {
    FILMS("Films"),
    REVIEWS("Reviews"),
    COLLECTIONS("Collections"),
    CAST_CREW("Cast & Crew"),
    DIRECTORS("Directors"),
    USERS("Users"),
}

enum class OpenCodePlan(
    val label: String,
    val shortLabel: String,
    val baseUrl: String,
    val description: String,
    val curatedModels: List<String>,
) {
    ZEN(
        label = "OpenCode Zen",
        shortLabel = "Zen",
        baseUrl = "https://opencode.ai/zen/v1",
        description = "Pay-as-you-go curated gateway",
        curatedModels = listOf(
            "gpt-5-nano",
            "gpt-4o-mini",
            "claude-sonnet-4",
            "gemini-2.5-flash",
            "deepseek-chat",
        ),
    ),
    GO(
        label = "OpenCode Go",
        shortLabel = "Go",
        baseUrl = "https://opencode.ai/zen/go/v1",
        description = "Subscription open-weight models",
        curatedModels = listOf(
            "glm-5",
            "kimi-k2.5",
            "deepseek-chat",
            "minimax-m2.5",
            "qwen3-coder",
        ),
    );

    companion object {
        fun fromName(raw: String?): OpenCodePlan =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ZEN
    }
}

enum class ByokProvider(
    val label: String,
    val shortLabel: String,
    val defaultBaseUrl: String,
    val curatedModels: List<String>,
    val keyHint: String,
    val requiresKey: Boolean = true,
) {
    BUILT_IN(
        label = "Built-in AI (Firebase)",
        shortLabel = "Built-in",
        defaultBaseUrl = "",
        curatedModels = listOf("gemini-2.5-flash"),
        keyHint = "Uses built-in app AI with no API key required.",
        requiresKey = false,
    ),
    OPENAI(
        label = "OpenAI",
        shortLabel = "OpenAI",
        defaultBaseUrl = "https://api.openai.com/v1",
        curatedModels = listOf("gpt-4o-mini", "gpt-4o", "gpt-4.1-mini", "gpt-4.1"),
        keyHint = "sk-...",
    ),
    ANTHROPIC(
        label = "Anthropic (Claude)",
        shortLabel = "Anthropic",
        defaultBaseUrl = "https://api.anthropic.com/v1",
        curatedModels = listOf("claude-3-5-haiku-latest", "claude-3-5-sonnet-latest", "claude-3-7-sonnet-latest"),
        keyHint = "sk-ant-...",
    ),
    GEMINI(
        label = "Google Gemini (Key)",
        shortLabel = "Gemini",
        defaultBaseUrl = "https://generativelanguage.googleapis.com/v1beta",
        curatedModels = listOf("gemini-2.5-flash", "gemini-2.0-flash", "gemini-2.5-pro"),
        keyHint = "AIza...",
    ),
    OPENROUTER(
        label = "OpenRouter",
        shortLabel = "OpenRouter",
        defaultBaseUrl = "https://openrouter.ai/api/v1",
        curatedModels = listOf("openai/gpt-4o-mini", "anthropic/claude-3.5-sonnet", "google/gemini-2.5-flash", "deepseek/deepseek-chat"),
        keyHint = "sk-or-...",
    ),
    OPENCODE(
        label = "OpenCode (Zen & Go)",
        shortLabel = "OpenCode",
        defaultBaseUrl = "https://opencode.ai/zen/v1",
        curatedModels = OpenCodePlan.ZEN.curatedModels,
        keyHint = "sk-...",
    ),
    DEEPSEEK(
        label = "DeepSeek",
        shortLabel = "DeepSeek",
        defaultBaseUrl = "https://api.deepseek.com/v1",
        curatedModels = listOf("deepseek-chat", "deepseek-reasoner"),
        keyHint = "sk-...",
    ),
    CUSTOM(
        label = "Custom OpenAI-Compatible",
        shortLabel = "Custom",
        defaultBaseUrl = "",
        curatedModels = emptyList(),
        keyHint = "Bearer token / API key",
    );

    fun effectiveBaseUrl(openCodePlan: OpenCodePlan = OpenCodePlan.ZEN): String =
        if (this == OPENCODE) openCodePlan.baseUrl else defaultBaseUrl

    fun effectiveCuratedModels(openCodePlan: OpenCodePlan = OpenCodePlan.ZEN): List<String> =
        if (this == OPENCODE) openCodePlan.curatedModels else curatedModels

    companion object {
        fun fromName(raw: String?): ByokProvider =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) && it != BUILT_IN } ?: OPENAI
    }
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
    IGNORED("Ignored", "I"),
    PLAN_TO_WATCH("Plan to Watch", "P");

    companion object {
        fun fromLabel(raw: String?): StatusTag? =
            entries.firstOrNull { it.label.equals(raw, ignoreCase = true) || it.name.equals(raw, ignoreCase = true) }
    }
}

enum class AccentColor(val label: String) {
    MONOCHROME("Monochrome"),
    AMBER("Amber"),
    ROSE("Rose"),
    VIOLET("Violet"),
    EMERALD("Emerald"),
    SKY("Sky");

    companion object {
        fun fromName(raw: String?): AccentColor =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: MONOCHROME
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
    TRENDING("Trending"),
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
