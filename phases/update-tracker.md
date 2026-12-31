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
- [ ] `chore/settings-docs-byok` — About/import guides, remove built-in AI, import summary preview

## Notes

- Firestore broad listeners for Discussion and public Collections replaced with one-shot `.get()` queries, 15/20 item limits, and `startAfter` pagination.
- Room v9 caches community posts and public collections with a 7-minute TTL; pull-to-refresh forces network bypass.
