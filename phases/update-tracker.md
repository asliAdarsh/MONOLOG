# MONOLOG Feature Update Tracker

- [x] `feat/nav-and-filters` — within-tab header swiping, Search/Discussion filter menus, More dedicated pages, title-page Add to Collection FAB
  - `testDebugUnitTest`: PASS
  - `assembleDebug`: BLOCKED — `debug.keystore` missing; no keystore actions taken per instruction
- [x] `feat/explore-swipe-and-sort` — remove award categories, Explore sorting, For You, swipe discovery, expanded descriptions, artist sorting
  - `testDebugUnitTest`: PASS
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `feat/tv-seasons-episodes` — unified TV seasons/episodes, Room progress migration, Up Next row
  - `testDebugUnitTest`: PASS (includes `TvProgressTest` and v7→v8 migration check)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `feat/collections-artists-sharing` — Artists/Genres collection tabs and URL-based public collection sharing
  - `testDebugUnitTest`: PASS (includes `CollectionShareLinkTest`)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `perf/firestore-pagination-and-cache` — paginated Feed/Collections queries and TTL Room cache
  - `testDebugUnitTest`: PASS (includes v8→v9 migration check)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `chore/settings-docs-byok` — About/import guides, remove built-in AI, import summary preview
  - `testDebugUnitTest`: PASS (includes `ImportSummaryTest`)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`

## Room Migration Checks

- v7 → v8: `TvProgressTest` verifies `cached_media.seasonsJson` preservation and `episode_progress` table creation.
- v8 → v9: `TvProgressTest` verifies `cached_community_posts` and `cached_public_collections` tables and cursor columns.

## Manual Follow-ups

- Swap `SHARE_BASE_URL` in `CollectionShare.kt` and the `MainActivity` App Links host/path when the launch domain is live.
- Host `/.well-known/assetlinks.json` with release signing SHA-256 fingerprints for verified App Links.
- Deploy `firestore.rules` if not already deployed; no composite index is required for the single-field feed ordering queries.
- BYOK users must configure a provider API key; built-in AI is no longer offered.
