<div align="center">
  <img src="docs/assets/monolog_icon.png" alt="MONOLOG App Icon" width="112" height="112" />

  <h1>MONOLOG</h1>

  <p>
    <strong>A minimalist, editorial-grade catalog, personal library tracker, community hub, and AI story-discovery app for Movies, TV Shows, and Anime.</strong>
  </p>

  <p>
    <img src="https://img.shields.io/badge/Platform-Android%20(API%2024%2B)-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android API 24+" />
    <img src="https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin & Jetpack Compose" />
    <img src="https://img.shields.io/badge/Material%203-8%20Editorial%20Themes-141413?style=flat-square" alt="Material 3 Themes" />
    <img src="https://img.shields.io/badge/Firebase-Auth%20%C2%B7%20Firestore%20%C2%B7%20AI%20Logic-FFCA28?style=flat-square&logo=firebase&logoColor=black" alt="Firebase" />
    <img src="https://img.shields.io/badge/Offline--First-Room%20%2B%20DataStore-4479A1?style=flat-square" alt="Offline-first" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-blue?style=flat-square" alt="MIT License" />
    </a>
  </p>
</div>

---

**MONOLOG** unifies **Movies**, **TV Shows**, and **Anime** inside one calm, high-contrast Android workspace. Live catalog metadata, original posters, trailers, and external critic scores from **TMDB**, **AniList**, **Jikan**, and **OMDb** are paired with an offline-first **Room** cache, **Cloud Firestore** sync, **Gemini** natural-language story discovery (with optional Bring-Your-Own-Key LLM providers), public profiles, shared collections, reviews, discussions, and full list portability.

---

## Table of Contents

- [Screenshots](#screenshots)
- [Features](#features)
  - [1. Live Explore & Catalog Discovery](#1-live-explore--catalog-discovery)
  - [2. Unified Search & AI Story Search](#2-unified-search--ai-story-search)
  - [3. Title Details, Cast & Crew, Trailers & Ratings](#3-title-details-cast--crew-trailers--ratings)
  - [4. Personal Library, Collections & Insights](#4-personal-library-collections--insights)
  - [5. Profiles, Public Collections & Community Reviews](#5-profiles-public-collections--community-reviews)
  - [6. Discussion Hub & Media Sharing](#6-discussion-hub--media-sharing)
  - [7. Editorial Themes, Accessibility & Personalization](#7-editorial-themes-accessibility--personalization)
  - [8. Authentication, Offline-First Sync & Security](#8-authentication-offline-first-sync--security)
  - [9. Backups, Snapshots & Cross-Platform Import/Export](#9-backups-snapshots--cross-platform-importexport)
  - [10. In-App Updates & Delivery](#10-in-app-updates--delivery)
- [Tech Stack](#tech-stack)
- [Architecture Overview](#architecture-overview)
- [Project Structure](#project-structure)
- [Setup & Secret Configuration](#setup--secret-configuration)
- [Environment Variables](#environment-variables)
- [Firebase & Firestore Setup](#firebase--firestore-setup)
- [Build, Test & CI](#build-test--ci)
- [Data Sources & Attribution](#data-sources--attribution)
- [Security Notes](#security-notes)
- [License](#license)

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

### 1. Live Explore & Catalog Discovery
- **Real External Catalogs**: Discovers and paginates live Movies and TV Shows via **TMDB v3**, and live Anime via **AniList GraphQL** with automatic **Jikan v4** fallback.
- **Original Artwork + Monochrome Mode**: Renders full-color original posters and backdrops by default, with an optional **Grayscale Artwork** toggle for an editorial monochrome look.
- **Editorial Banner Carousel**: Full-bleed featured carousel powered by hydrated backdrops/posters, showing title, media type, release year, rating, synopsis, and page indicators. Tap any banner to open title details.
- **Explore Sections**:
  - **Films** — live Movies, TV Shows, and Anime catalog.
  - **Collections** — public community collections published by other users.
  - **Reviews** — community reviews across titles, searchable by title or `@user`.
- **Popularity- & Credit-First Ranking**: Prioritizes exact title matches and high-popularity works, while resolving **directors, creators, cast, crew, and anime staff** (`person` / `staff` search) into interactive filmographies.
- **Deep Multi-Criteria Filtering** (dedicated full-page filter sheet):
  - Medium: `All`, `Movies`, `TV Shows`, `Anime`
  - Genres: **23** movie/TV genres and **67** anime genres (taxonomy-aware by medium)
  - Streaming platforms: **10** (`Netflix`, `Amazon Prime`, `HBO`, `Apple Original`, `Hotstar`, `Zee5`, `MX Player`, `Sony Liv`, `Crunchyroll`, `Jio Cinema`)
  - Languages: **15** language filters (English, Japanese, Korean, Hindi, Spanish, French, German, Italian, Chinese, Tamil, Telugu, Malayalam, Portuguese, Russian, Swedish)
  - Library status: `All`, `Watching`, `Finished`, `On Hold`, `Dropped`, `Plan to Watch`, `Untagged`
  - Minimum rating, release year range (`From` / `To`)
  - **8 sort orders**: `Default`, `Popular`, `Latest`, `Most Rated`, `Lowest Rated`, `Year Newest`, `Year Oldest`, `Title A–Z`
- **Adaptive Layouts**: Switch between **Grid** and **Rows** view with optional **Compact Density**; responsive **NavigationBar** on phones and **NavigationRail** on tablets/foldables (`≥ 600dp`).
- **Infinite Catalog Pagination**: `Load More Titles` continues fetching live pages with retry and empty-state recovery (`Reset Filters`, `Refresh`, `Retry`).
- **Quick Actions on Cards**: Open details, watch trailer, set/clear watch status, add/remove titles from collections, and optionally hide personal ratings.
- **Offline Catalog Cache**: Hydrated media entries and artist profiles are stored in Room so previously viewed titles remain browsable offline.

### 2. Unified Search & AI Story Search
- **Two Search Modes** in the **Search** tab:
  - **Search** — unified search across the app.
  - **AI Search** — natural-language story discovery.
- **Unified Search Categories**: `Films`, `Reviews`, `Collections`, `Cast & Crew`, `Directors`, and `Users`, with debounced live results, popularity-aware ranking, and direct navigation to titles, reviews, collections, artist profiles, and public user profiles.
- **Remembered-Plot Discovery**: Powered by **Firebase AI Logic (Gemini)** with structured JSON output. Describe a plot, remembered scene, premise, or mood and MONOLOG identifies up to **6** real Movies, TV Shows, or Anime, then hydrates each match with live TMDB/AniList/Jikan metadata, posters, and providers.
- **Relevance & Explanations**: Each AI match shows a match relevance percentage (`1–100%`) and a short explanation of why it fits the query.
- **Filter-Aware AI Results**: Constrain AI discovery by medium, genre, streaming platform, release year range, minimum rating, minimum match relevance threshold (`0–100%`, default `35%`), and whether `Plan to Watch` titles appear.
- **AI Result Controls**: Example prompt chips, configurable provider pill, retry on error, clear filters, and empty-state handling when no match meets the threshold.
- **Offline Room Fallback**: When **Offline Mode** is enabled, AI queries score and rank cached Room titles locally without network access; cached-title matching also acts as a fallback when live metadata hydration fails.
- **Bring Your Own Key (BYOK) LLM Support**:
  - **Providers**: Built-in Firebase AI Logic, OpenAI, Anthropic (Claude), Google Gemini, OpenRouter, OpenCode (**Zen** and **Go** plans), DeepSeek, and Custom OpenAI-compatible endpoints.
  - Curated model lists per provider, custom model ID, optional base URL override, fetch-models, and **Test Connection**.
  - **Encrypted key storage**: API keys are encrypted on-device with **Android Keystore AES/GCM**; keys are never synced to Firestore, exported in backups, or written to logs.

### 3. Title Details, Cast & Crew, Trailers & Ratings
- **Rich Title Detail Sheet**:
  - Backdrop/poster art, title, media type, release year, runtime/duration, genres, mood tags, synopsis, and external ratings.
  - **External Critic Scores**: IMDb, Rotten Tomatoes, and Metacritic ratings hydrated through **OMDb** (when `OMDB_API_KEY` is configured).
  - **Watch Trailer**: Safe HTTPS YouTube trailer launch with label.
  - **Watch Status & Personal Tracking**: Set/clear the 1-to-1 status tag (`Watching`, `Finished`, `On Hold`, `Dropped`, `Plan to Watch`), rate `1–10`, and write/edit/delete a personal review.
  - **Community Reviews**: Read other users' published reviews for the title and open their public profiles.
  - **Full Cast & Crew**: Expandable cast and crew lists with avatars/roles; tap any credit to open the person's profile.
  - **Related Films & Seasons**: Relation-aware carousel (seasons, sequels, franchises) that opens related titles where navigable.
  - **Similar Titles Carousel**: Recommendations hydrated from catalog metadata.
  - **Collection Management**: Add/remove the title from existing collections or create a new collection inline.
- **Artist & Staff Profiles**: Inspect biographies, primary roles, profile images, credited works with tracked counts, and open any credited title.

### 4. Personal Library, Collections & Insights
- **1-to-1 Watch Statuses**: Track titles across `Watching`, `Finished`, `On Hold`, `Dropped`, and `Plan to Watch`.
- **10-Point Scoring & Personal Notes**: Rate titles `1–10` and save personal reviews inside the **Title Detail** sheet; saved reviews are published to the community Reviews feed when online.
- **Custom Collections / Playlists**:
  - Create, edit, rename, describe, and delete collections.
  - Mix Movies, TV Shows, and Anime in one list.
  - **Publish Publicly** — optionally expose collections to the Explore → Collections feed and public profiles.
  - **6 sort modes**: `Custom Order`, `Media Type`, `Genre / Platform`, `Director / Actor`, `Release Year`, `Rating`; manual reordering in Custom Order.
  - Add/remove titles from cards or the title detail sheet.
- **Collection Hub Tabs**:
  - **Collections** — custom private/public collections with poster mosaics.
  - **Status** — auto-grouped tracked titles by status tag.
  - **Genres & Platforms** — auto-grouped taxonomy shelves (toggle showing empty groups).
  - **Directors & Actors** — artist credits directory with tracked counts.
- **Library Insights & Top Picks**: Review count, thread count, reply count, visual status breakdown bar, and top-rated picks carousel.

### 5. Profiles, Public Collections & Community Reviews
- **Editable Editorial Profile**: Display name, unique `@handle`, bio, favorite medium, avatar, and banner.
- **Avatar & Banner Options**: Upload images via **Cloudinary** (unsigned uploads) or pick built-in banner presets (`Cinema`, `Noir`, `Crimson`, `Slate`, `Olive`).
- **Avatar Frame Styles**: `Minimal`, `Cinema Frame`, `Editorial Glow`, and `Monochrome`.
- **Public Profile**: View your own public profile (`More → View My Public Profile`) or any community member's profile from reviews, collections, posts, comments, and search.
- **Public Profile Contents**: Avatar, banner, handle, bio, favorite medium, public collection count, review count, and tabs for **Public Collections** and **Reviews**.
- **Public Collections**: Browse published collections from the Explore → Collections feed, open a collection detail sheet, and inspect titles.
- **Community Reviews Feed**: Explore → Reviews shows reviews published by users with search by title or user, rating badges, and profile links.
- **Public Profile Sync**: Public profile stats and public collection metadata stay in sync through Firestore (`publicProfiles`, `publicCollections`, `publicReviews`).

### 6. Discussion Hub & Media Sharing
- **Community Posts**:
  - Create, edit, and delete posts with a headline and body.
  - Link a post to a specific Movie, TV Show, or Anime using a live title picker search.
  - Search posts by text, title, or `@user`; filter by media type; sort by `Latest`, `Most Active`, or `Most Upvoted`.
- **Post Interactions**: Upvote/unvote, open the linked title, open the thread, long-press action menu, and view upvote/comment counts.
- **Spoiler Protection**: Mark posts and comments as containing spoilers; enable **Blur Spoiler Comments** to require tap-to-reveal on spoiler-tagged content.
- **Threaded Comments & Replies**:
  - Comment on posts or titles, reply inline to comments, like/unlike comments and replies.
  - Author avatars, display names, and handles link to public profiles.
- **Rich Media Attachments**:
  - Attach an **image** or **video** to posts via gallery upload (Cloudinary) or HTTPS URL paste.
  - Post video preview dialog.
  - Attach **GIFs** to comments: live **GIPHY** search/trending with key, paste any GIF URL, or upload an image from the gallery to Cloudinary.
  - Safe URL validation for external media links.
- **Cloud Community Sync**: Community posts, comments, upvotes, and likes sync through Firestore (`communityPosts`) when online; local copies keep the discussion hub usable offline and queue edits for sync.

### 7. Editorial Themes, Accessibility & Personalization
- **8 Built-In Color Themes**:
  - **Obsidian** (Default Dark Monochrome)
  - **Paper** (Light Monochrome)
  - **OLED** (Pure Black)
  - **Lavender** (Light Lavender Mist)
  - **Dusk Violet** (Dark Lavender)
  - **Warm Beige** (Light Warm Beige)
  - **Forest Sage** (Dark Sage)
  - **Terracotta** (Dark Terracotta)
- **Appearance Controls**: Grayscale Artwork, Grid/Rows view, Compact Density, and default Sort Order.
- **Accessibility & Privacy Controls**:
  - Font Scale slider (`0.85x–1.35x`).
  - **Reduce Motion** — minimizes crossfades and panel transitions.
  - **Blur Spoiler Comments** — tap-to-reveal spoilers.
  - **Hide Personal Ratings on Cards** — conceal scores in Explore grids and playlist rows.
- **Editorial Design System**: Material 3, hairline borders, high-contrast typography, monogram fallbacks for missing artwork, edge-to-edge layout, and adaptive navigation for phones, tablets, and foldables.
- **Per-User Preferences**: All display, accessibility, AI, and profile preferences are stored per user in **DataStore Preferences**, synced to Firestore, and included in JSON backups.

### 8. Authentication, Offline-First Sync & Security
- **Flexible Sign-In**:
  - **Google Sign-In** via Jetpack `CredentialManager` (`GetSignInWithGoogleOption`).
  - **Email & Password** sign-in with either **username or email**.
  - **Create Account** with unique `@handle` registration.
  - **Forgot Password** via Firebase password-reset email.
- **Account Lifecycle**: Auto sign-in attempt, persistent Firebase session, per-user ViewModel scoping, and sign-out with credential-state clearing.
- **Offline-First Architecture**:
  - **Room** stores media states, playlists, discussions, comments, snapshots, pending sync queue, cached media entries, and cached artists.
  - **DataStore Preferences** stores profile, appearance, accessibility, AI, and offline settings per user.
  - **Pending Sync Queue** tracks unsynced local edits and is drained via `Sync Now`.
  - **Offline Mode**: Keep all edits strictly local until disabled; when re-enabled, the Explore feed refreshes and sync resumes.
- **Cloud Firestore Sync**:
  - User library under `users/{uid}` (profile, `mediaStates`, `playlists`, `snapshots`, `discussions`, `titleComments`, `comments`).
  - Public/community data: `publicProfiles`, `publicCollections`, `publicReviews`, `communityPosts` with `comments`.
  - Unique handle registry under `usernames/{handleKey}` for username sign-in and handle claims.
  - Remote media-state and playlist listeners reconcile local Room data when online, then hydrate missing catalog metadata.
  - Snapshots, profile edits, collections, reviews, discussions, and comments are written through with failure handling and status banners.
- **Firebase App Check**: Debug App Check provider for debug builds; reCAPTCHA provider with the configured site key for release builds.
- **Security Rules**: Per-user Firestore rules (`firestore.rules`) enforcing ownership and validated public writes, plus Firestore rules unit tests (`firestore.test.js`).

### 9. Backups, Snapshots & Cross-Platform Import/Export
- **Point-in-Time Snapshots**:
  - Create named snapshots of library states, collections, discussions, and comments.
  - Restore or delete snapshots; snapshot metadata is synced to Firestore.
- **Full MONOLOG Backups**:
  - Export full **JSON** (preferences, media states, playlists, discussions, comments) via clipboard or system save-file picker.
  - Export **CSV** of the cached catalog and personal states.
  - Import JSON via paste or document picker with a **preview** showing media states, collections, discussions, comments, and export timestamp before confirming restore.
- **Third-Party Library Sync** (import & export through a dedicated hub):
  - **MyAnimeList** — `.xml` export/import (`<myanimelist>` format with status mapping).
  - **Letterboxd** — `.csv` import/export with automatic 5-star (`0.5–5`) to 10-point rating scaling.
  - **IMDb** — `.csv` ratings/watchlist import/export.
  - **AniList** — `.json` import/export plus **live public username lookup** to fetch a user's public anime list.
- **Import Preview & Conflict Resolution**:
  - Matched, unmatched, and conflicting titles are listed before applying.
  - Choose a duplicate strategy: **Skip Existing**, **Overwrite**, or **Keep Newest**.
- **Local Cache Management**: Clear the local catalog cache from `More → Cloud Sync & Offline Mode` or the confirmation dialog.

### 10. In-App Updates & Delivery
- **Self-Contained In-App Updater** (`AppUpdateHelper.kt` + `UpdateComponents.kt`):
  - Single shared controller wired through `MonologViewModel` so the startup popup, optional notification, and `More → Account → App Updates` stay in sync.
  - Fetches an HTTPS JSON manifest (`versionCode`, `versionName`, `apkUrl`, `notes`) and compares `versionCode` against `BuildConfig.VERSION_CODE` on launch and manual checks.
  - **Startup popup** with **Update Now** / **Later**: downloads the APK directly inside the app (never opening a browser as the primary flow), streams to `cache/updates/monolog-update.apk.part`, and atomically moves it to `monolog-update.apk` on completion.
  - Live `LinearProgressIndicator` with percentage and MB readout in both the popup and **App Updates** settings sheet; **Install Update** appears once ready; errors show retry controls.
  - **Later** dismisses the popup without cancelling an in-flight download; optional notification progress/completion updates (Android 13+ `POST_NOTIFICATIONS` requested safely) reopen the in-app install prompt.
  - **Direct APK install**: `FileProvider` (`${applicationId}.fileprovider`, `cache-path updates/`), `REQUEST_INSTALL_PACKAGES`, and the Android 8+ `canRequestPackageInstalls()` check that opens **Install unknown apps** settings when needed.
  - **Same-key requirement**: in-place APK updates only succeed when the downloaded APK is signed with the exact same signing key as the installed MONOLOG build. Never commit keystores, `.env`, or Firebase config files.
  - Manifest location is `BuildConfig.UPDATE_MANIFEST_URL` (default `docs/update-manifest.json`; override with `-PUPDATE_MANIFEST_URL=...` or the `UPDATE_MANIFEST_URL` environment variable).
- **GitHub Actions CI**: `.github/workflows/build-apk.yml` builds a debug APK from repository secrets and uploads the APK artifact.

---

## Tech Stack

| Layer | Technologies |
| :--- | :--- |
| **UI & Design** | Kotlin, Jetpack Compose, Material Design 3, Coil (`coil-compose`), Edge-to-Edge (`enableEdgeToEdge`) |
| **Architecture** | MVVM (`MonologViewModel`), Kotlin `StateFlow`, Room offline cache, DataStore Preferences |
| **Networking & Media** | OkHttp, `org.json`, Coil image loading, Cloudinary unsigned uploads, GIPHY API |
| **Catalog & Knowledge** | TMDB v3, AniList GraphQL, Jikan v4, OMDb API |
| **Backend & AI** | Firebase Auth, Cloud Firestore, Firebase App Check, Firebase AI Logic (`Firebase.ai` / Gemini), BYOK OpenAI-compatible HTTP client |
| **Identity & Updates** | Jetpack Credential Manager (`googleid`), self-contained OkHttp APK updater with `FileProvider` + `NotificationCompat` |
| **Build & Tooling** | Gradle Kotlin DSL, Secrets Gradle Plugin, KSP, AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01 |
| **Testing** | JUnit 4, Robolectric (`:app:testDebugUnitTest`), Firestore Rules Tests (`firestore.test.js`) |

---

## Architecture Overview

```text
MainActivity
 ├── Auth gate (Firebase Auth + Credential Manager)
 └── MonologAppShell
      ├── NavigationBar / NavigationRail  (Explore · Collection · Search · Discussion · More)
      ├── MonologViewModel  (StateFlow, per-user scoping)
      │    ├── MonologSyncRepository   → Room + DataStore ↔ Firestore + public/community collections
      │    ├── CatalogRepository       → TMDB / AniList / Jikan / OMDb → Room cache
      │    ├── AiSearchRepository      → Firebase AI Logic (Gemini) + offline fallback
      │    ├── ByokLlmClient           → OpenAI-compatible providers via encrypted keys
      │    ├── PortabilityService      → JSON / CSV / MAL / Letterboxd / IMDb / AniList
      │    └── CloudinaryUploader      → Avatars, banners, post/comment images
      └── Screens & Sheets
           ├── ExploreScreen, AiSearchScreen, FoldersScreen, DiscussionScreen, MoreScreen
           └── TitleDetailSheet, ArtistProfileSheet, PublicProfileSheet, ByokConfigSheet, ...
```

---

## Project Structure

```text
├── app/
│   ├── google-services.json.example        # Safe template for Firebase client config
│   ├── firebase_applet_config.xml.example  # Safe template for Firestore ID & reCAPTCHA key
│   ├── build.gradle.kts                    # App module, SDKs, signing, dependencies
│   └── src/main/java/com/example/
│       ├── MainActivity.kt                 # Entry point, auth gate, adaptive shell, in-app update prompt/install
│       ├── data/
│       │   ├── local/                      # Room DB/DAO/entities, DataStore PreferencesStore
│       │   ├── model/                      # Catalog models, Firestore DTOs, taxonomies, themes
│       │   └── remote/                     # TmdbClient, AniListAndJikanClient, OmdbAndGiphyClients,
│       │                                   # CatalogRepository, AiSearchRepository, ByokLlmClient,
│       │                                   # ByokKeyVault, AuthHelper, AppCheckConfig,
│       │                                   # MonologSyncRepository, PortabilityService,
│       │                                   # CloudinaryUploader, AppUpdateHelper (manifest + APK downloader), FirestoreErrorHandler
│       └── ui/
│           ├── components/                 # AuthScreen, TitleDetailSheet, MediaCards, FilterPanel,
│           │                               # FullPageFilterScreen, MonologArtwork, ByokConfigSheet,
│           │                               # ArtistProfileSheet, PublicProfileSheet
│           ├── screens/                    # ExploreScreen, FoldersScreen, AiSearchScreen,
│           │                               # DiscussionScreen, MoreScreen, MoreSheets, MoreDialogs
│           ├── theme/                      # Color.kt, Theme.kt, Type.kt
│           └── viewmodel/                  # MonologViewModel.kt
├── docs/
│   ├── assets/monolog_icon.png             # README icon
│   └── screenshots/                        # Showcase screenshots (explore, ai_search, themes_more)
├── scripts/
│   └── setup-secrets.sh                    # Generates gitignored Firebase config files from .env
├── firestore.rules                         # Per-user + public/community Firestore security rules
├── firebase-blueprint.json                 # Data model blueprint
├── firebase.json / firestore.test.js       # Firestore emulator test config & rules tests
├── .github/workflows/build-apk.yml         # CI debug APK build
├── .env.example                            # Safe environment template (no real keys)
├── metadata.json                           # AI Studio metadata
├── gradle/libs.versions.toml               # Dependency catalog
└── LICENSE                                 # MIT License
```

---

## Setup & Secret Configuration

All confidential credentials live in `.env` (already excluded by `.gitignore` alongside `app/google-services.json`, `app/src/main/res/values/firebase_applet_config.xml`, and `*.keystore` / `*.jks` files) so you never accidentally push secrets to your repository.

1. **Create your local `.env` from the template:**
   ```bash
   cp .env.example .env
   ```
2. **Fill in your credentials inside `.env`** (see the table below).
3. **Generate the gitignored Firebase Android config files from `.env`:**
   ```bash
   ./scripts/setup-secrets.sh
   ```
4. **Enable Firebase providers & deploy security rules:**
   - Enable **Google** and **Email/Password** providers in Firebase Authentication.
   - Ensure a default Cloud Firestore database and database ID match your `.env`.
   - Deploy `firestore.rules` to your Firestore database.
   - Register the app's debug SHA-1/SHA-256 fingerprints for Google Sign-In and App Check.
5. **Run unit tests and build:**
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```

---

## Environment Variables

| Variable | Required | Used For |
| :--- | :---: | :--- |
| `TMDB_API_KEY` | Yes | Live Movies & TV Shows discovery, search, and original posters |
| `OMDB_API_KEY` | Optional | IMDb, Rotten Tomatoes, and Metacritic ratings on title details |
| `GIPHY_API_KEY` | Optional | Live GIF search/trending in comments (URL paste and gallery upload still work) |
| `CLOUDINARY_CLOUD_NAME` | Optional | Unsigned Cloudinary uploads for avatars, banners, post/comment images |
| `CLOUDINARY_UPLOAD_PRESET` | Optional | Unsigned upload preset for Cloudinary |
| `FIREBASE_PROJECT_NUMBER` | Yes | Generates `app/google-services.json` |
| `FIREBASE_PROJECT_ID` | Yes | Generates `app/google-services.json` |
| `FIREBASE_STORAGE_BUCKET` | Yes | Generates `app/google-services.json` |
| `FIREBASE_APP_ID` | Yes | Generates `app/google-services.json` |
| `FIREBASE_API_KEY` | Yes | Generates `app/google-services.json` |
| `FIREBASE_ANDROID_OAUTH_CLIENT_ID` | Yes | Google Sign-In Android OAuth client |
| `FIREBASE_ANDROID_CERT_HASH` | Yes | Debug/release signing certificate hash for Google Sign-In |
| `FIREBASE_WEB_OAUTH_CLIENT_ID` | Yes | Web OAuth client for Credential Manager |
| `FIRESTORE_DATABASE_ID` | Yes | Generates `firebase_applet_config.xml` |
| `RECAPTCHA_SITE_KEY` | Yes | Firebase App Check reCAPTCHA provider for release builds |
| `UPDATE_MANIFEST_URL` | Optional (build-time) | Overrides the HTTPS update manifest URL (`versionCode`, `versionName`, `apkUrl`, `notes`); not part of `.env` startup generation |

> `AniList`/`Jikan` catalog calls and Gemini story search via Firebase AI Logic (App Check) do not require API keys in `.env`.

---

## Firebase & Firestore Setup

**Firestore data layout**

| Collection | Purpose |
| :--- | :--- |
| `users/{uid}` | Private user profile and preferences |
| `users/{uid}/mediaStates` | Tracked statuses, ratings, reviews |
| `users/{uid}/playlists` | Private/public collections |
| `users/{uid}/snapshots` | Library snapshots |
| `users/{uid}/discussions` and `titleComments` | Personal discussion/comment records |
| `usernames/{handleKey}` | Unique handle registry for username sign-in |
| `publicProfiles` | Public profile metadata and stats |
| `publicCollections` | Published collections |
| `publicReviews` | Published reviews |
| `communityPosts` (+ `comments`) | Community discussion posts and replies |

**App Check**: debug builds accept a debug token; release builds use the reCAPTCHA site key from `firebase_applet_config.xml`.

**Firestore rules tests**: `firestore.test.js` uses Node's built-in test runner (`node --test`) with `@firebase/rules-unit-testing` against the Firestore emulator configured in `firebase.json` (`127.0.0.1:8085`). Install `@firebase/rules-unit-testing`, start the Firestore emulator, and run `node --test firestore.test.js`.

---

## Build, Test & CI

| Task | Command |
| :--- | :--- |
| Unit tests (JUnit + Robolectric) | `./gradlew :app:testDebugUnitTest` |
| Debug APK | `./gradlew :app:assembleDebug` |
| Release APK | `./gradlew :app:assembleRelease` |

- `app/src/test/java/com/example/MonologDomainTest.kt` covers taxonomy counts, rating conversion, JSON round-trips, offline AI story ranking, Room metadata round-trips, API-key placeholder handling, search ranking, theme round-trips, and auth validation.
- `app/src/test/java/com/example/AppUpdateHelperTest.kt` covers update version comparison and manifest parsing/validation.
- `app/src/test/java/com/example/ExampleRobolectricTest.kt` covers Android resource/context checks.
- **CI**: `.github/workflows/build-apk.yml` runs on pushes to `main` or manual dispatch, restores `.env` and the debug keystore from repository secrets, builds the debug APK, and uploads it as the `monolog-debug-apk` artifact.

---

## Data Sources & Attribution

- **Movie & TV metadata, artwork, trailers**: [TMDB](https://www.themoviedb.org/) — this product uses the TMDB API but is not endorsed or certified by TMDB.
- **Anime metadata & rankings**: [AniList](https://anilist.co/) GraphQL API, with [Jikan](https://jikan.moe/) (MyAnimeList unofficial API) fallback.
- **External critic scores**: [OMDb API](https://www.omdbapi.com/) (IMDb, Rotten Tomatoes, Metacritic).
- **GIF search**: [GIPHY](https://giphy.com/).
- **Media uploads**: [Cloudinary](https://cloudinary.com/) unsigned uploads.
- **AI story discovery**: Google **Firebase AI Logic / Gemini**.

---

## Security Notes

- Third-party API keys injected into `BuildConfig` (such as `TMDB_API_KEY`, `OMDB_API_KEY`, `GIPHY_API_KEY`, and Cloudinary unsigned settings) are bundled inside the compiled APK, where a determined actor could inspect them via reverse engineering. Keep `.env` and Firebase config files untracked in Git and apply provider-side key restrictions for production releases.
- In-app APK updates require the update APK to be signed with the exact same signing key as the installed build; mismatched signing keys make Android's package installer reject the update. Keystores, `.env`, and Firebase secrets stay untracked.
- BYOK provider API keys are encrypted with Android Keystore AES/GCM and never leave the device except over HTTPS to the selected provider; they are excluded from Firestore sync and backup exports.
- External media and trailer URLs are validated (HTTPS / safe URL checks) before opening or rendering.
- Firestore security rules enforce per-user ownership and validated public/community writes.

---

## License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details.
