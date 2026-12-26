<div align="center">
  <img src="docs/assets/monolog_icon.png" alt="MONOLOG App Icon" width="112" height="112" />

  <h1>MONOLOG</h1>

  <p>
    <strong>Minimalist editorial catalog, personal library tracker, and AI story-discovery app for Movies, TV Shows, and Anime.</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Material%203-8%20Editorial%20Themes-141413?style=flat-square" alt="Material 3 Themes" />
    <img src="https://img.shields.io/badge/Firebase-Auth%20%C2%B7%20Firestore%20%C2%B7%20AI%20Logic-FFCA28?style=flat-square&logo=firebase&logoColor=black" alt="Firebase" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" />
    </a>
  </p>
</div>

---

**MONOLOG** brings **Movies**, **TV Shows**, and **Anime** into one calm, high-contrast Android workspace. Live catalog metadata and original posters from **TMDB**, **AniList**, and **Jikan** pair with an offline-first **Room** cache, **Cloud Firestore** sync, **Gemini** natural-language story discovery, and full list portability.

---

## Screenshots

<div align="center">
  <table>
    <tr>
      <td align="center"><strong>Explore &amp; Live Catalog</strong></td>
      <td align="center"><strong>AI Story Search</strong></td>
      <td align="center"><strong>Themes &amp; Settings</strong></td>
    </tr>
    <tr>
      <td align="center">
        <img src="docs/screenshots/explore.jpg" alt="MONOLOG Explore screen with full-color posters and filters" width="250" />
      </td>
      <td align="center">
        <img src="docs/screenshots/ai_search.jpg" alt="MONOLOG AI Story Search matching plot descriptions" width="250" />
      </td>
      <td align="center">
        <img src="docs/screenshots/themes_more.jpg" alt="MONOLOG More screen with Lavender theme and settings" width="250" />
      </td>
    </tr>
  </table>
</div>

---

## Features

### 1. Live Explore & Credit-Aware Search
- **Real External Catalogs**: Discovers and paginates live Movies and TV Shows via **TMDB**, and live Anime via **AniList GraphQL** with automatic **Jikan v4** fallback.
- **Original Artwork + Monochrome Mode**: Renders full-color original posters and backdrops by default, with an optional **Grayscale Artwork** toggle in **More**.
- **Popularity- & Credit-First Ranking**: Prioritizes exact title matches and high-popularity works first, while resolving **directors, creators, cast, and anime staff** (`person` / `staff` search) into interactive filmographies.
- **Deep Multi-Criteria Filtering**: Filter by medium (`All`, `Movies`, `TV Shows`, `Anime`), 10 streaming platforms (`Netflix`, `Amazon Prime`, `HBO`, `Apple Original`, `Hotstar`, `Zee5`, `MX Player`, `Sony Liv`, `Crunchyroll`, `Jio Cinema`), medium-specific genres, watch status, minimum rating, release year range, and 6 sort orders (`Default`, `Highest Rated`, `Lowest Rated`, `Year Newest`, `Year Oldest`, `Title A–Z`).
- **Adaptive Layouts**: Switch between **Grid** and **Rows** view with optional **Compact Density**, plus responsive **NavigationBar** (phones) and **NavigationRail** (tablets/foldables).

### 2. AI Story Search
- **Remembered-Plot Discovery**: Powered by **Firebase AI Logic (Gemini)** with structured JSON output, MONOLOG identifies real Movies, TV Shows, and Anime from loose plot memories, scenes, or vibes—then hydrates each match with live TMDB/AniList metadata and posters.
- **Filter-Aware Results**: Constrain AI matches by medium, genre, streaming platform, release year range, minimum rating, and minimum match relevance (`0–100%`), plus choose whether `Plan to Watch` items appear.
- **Offline Room Fallback**: When **Offline Mode** is toggled on, queries score and rank cached Room titles locally.

### 3. Folders, Playlists & Artist Profiles
- **1-to-1 Watch Statuses**: Track titles across `Watching`, `Finished`, `On Hold`, `Dropped`, and `Plan to Watch`.
- **10-Point Scoring & Personal Notes**: Rate titles `1–10` and save personal reviews inside the **Title Detail** sheet.
- **Custom Playlists**: Create, rename, sort (`Custom Order`, `Media Type`, `Genre / Platform`, `Director / Actor`, `Release Year`, `Rating`), and organize items manually across folders.
- **Filmmaker & Staff Profiles**: Tap any director, creator, actor, or anime staff member to inspect their biography and credited titles.

### 4. Discussion Hub & Spoiler Protection
- **Threaded Discussions**: Start title-linked threads, upvote discussions, and leave nested replies or likes.
- **Spoiler Blurring**: Enable **Blur Spoiler Comments** to keep spoiler-tagged threads and replies obscured until tapped.

### 5. Editorial Themes & Accessibility
- **8 Built-In Color Themes**:
  - **Obsidian** (Default Dark Monochrome)
  - **Paper** (Light Monochrome)
  - **OLED** (Pure Black)
  - **Lavender** (Light Lavender Mist)
  - **Dusk Violet** (Dark Lavender)
  - **Warm Beige** (Light Warm Beige)
  - **Forest Sage** (Dark Sage)
  - **Terracotta** (Dark Terracotta)
- **Reading & Motion Controls**: Grayscale Artwork toggle, Compact Density, Font Scale slider (`0.85x–1.35x`), Hide Personal Ratings on cards, and **Reduce Motion** (disables crossfades and panel transitions).

### 6. Authentication & Offline-First Cloud Sync
- **Flexible Sign-In**:
  - **Google Sign-In** via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`).
  - **Email & Password** with custom **Username** registration and password-reset support (`Firebase Auth`).
- **Room + Firestore Sync**: Library states, custom folders, discussions, comments, snapshots, and preferences persist locally in **Room** and **DataStore**, syncing automatically or on demand to **Cloud Firestore**.

### 7. Snapshots & Cross-Platform Import / Export
- **Point-in-Time Snapshots**: Create, restore, and delete named library snapshots synced across local and cloud storage.
- **Third-Party Library Sync**:
  - **MyAnimeList** (`.xml` import/export)
  - **Letterboxd** (`.csv` import/export with automatic 5-star to 10-point scaling)
  - **IMDb** (`.csv` import/export)
  - **AniList** (`.json` import/export + live public username sync)
  - **MONOLOG JSON & CSV** full backups via clipboard or system document picker.
- **Conflict Resolution Preview**: Review matched, unmatched, and conflicting titles (`Skip Existing`, `Overwrite`, or `Keep Newest`) before applying imports.

### 8. Play-Compliant In-App Updates
- Built with **Google Play In-App Updates** (`play:app-update-ktx`) to check for new versions on resume and from **More → Account → App Updates**, supporting background flexible downloads, restart-to-install banners, and a direct **Open Google Play Listing** fallback.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **UI & Design** | Kotlin, Jetpack Compose, Material Design 3, Edge-to-Edge (`enableEdgeToEdge`) |
| **Architecture** | MVVM (`MonologViewModel`), `StateFlow`, Room offline cache, DataStore Preferences |
| **Networking & Media** | OkHttp, `org.json`, Coil (`coil-compose`) |
| **Backend & AI** | Firebase Auth, Cloud Firestore, Firebase App Check, Firebase AI Logic (`Firebase.ai`) |
| **Identity & Updates** | Jetpack Credential Manager (`googleid`), Google Play In-App Updates (`app-update-ktx`) |
| **Testing** | JUnit 4, Robolectric (`:app:testDebugUnitTest`), Firestore Rules Tests |

---

## Project Structure

```text
├── app/
│   ├── google-services.json.example       # Safe template for Firebase client config
│   ├── firebase_applet_config.xml.example # Safe template for Firestore ID & ReCaptcha key
│   └── src/main/java/com/example/
│       ├── MainActivity.kt                # App entry, auth gate, adaptive navigation, Play updates
│       ├── data/
│       │   ├── local/                     # Room DB (MonologDatabase, MonologDao) & PreferencesStore
│       │   ├── model/                     # Domain models, themes, Firestore DTOs, taxonomies
│       │   └── remote/                    # TmdbClient, AniListAndJikanClient, CatalogRepository,
│       │                                  # AiSearchRepository, MonologSyncRepository, AuthHelper,
│       │                                  # PortabilityService, AppUpdateHelper
│       └── ui/
│           ├── components/                # AuthScreen, EditorialPoster, MediaCards, FilterPanel, Sheets
│           ├── screens/                   # ExploreScreen, FoldersScreen, AiSearchScreen,
│           │                              # DiscussionScreen, MoreScreen, MoreSheets, MoreDialogs
│           ├── theme/                     # Color.kt, Theme.kt, Type.kt
│           └── viewmodel/                 # MonologViewModel.kt
├── docs/                                  # README icon & showcase screenshots
├── scripts/
│   └── setup-secrets.sh                   # Generates gitignored Firebase config files from .env
├── .env.example                           # Safe environment template (no real keys)
├── firestore.rules                        # Per-user Firestore security rules
└── LICENSE                                # MIT License
```

---

## Setup & Secret Configuration

All confidential credentials live in `.env` (already excluded by `.gitignore` alongside `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml`, and `*.keystore` / `*.jks` files) so you never accidentally push secrets to your repository.

1. **Create your local `.env` from the template:**
   ```bash
   cp .env.example .env
   ```
2. **Add your credentials inside `.env`:**
   - Set `TMDB_API_KEY` to your free TMDB v3 API key (or configure `TMDB_API_KEY` in the AI Studio **Secrets** panel). *Anime discovery via AniList/Jikan and Gemini via Firebase AI Logic (App Check) do not require API keys in `.env`.*
   - Fill in your Firebase project values (`FIREBASE_*`, `FIRESTORE_DATABASE_ID`, `RECAPTCHA_SITE_KEY`).
3. **Generate the gitignored Firebase Android config files from `.env`:**
   ```bash
   ./scripts/setup-secrets.sh
   ```
4. **Enable Firebase providers & deploy security rules:**
   - Enable **Google** and **Email/Password** providers in Firebase Authentication.
   - Deploy `firestore.rules` to your Firestore database.
5. **Run unit tests and build:**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ```

> **Security Note:** Third-party API keys such as `TMDB_API_KEY` injected into `BuildConfig` are bundled inside the compiled APK, where a determined actor could inspect them via reverse engineering. Keep `.env` and Firebase config files untracked in Git and follow TMDB/Firebase key restrictions for production releases.

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
