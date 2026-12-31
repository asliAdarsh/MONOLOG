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
- [ ] `feat/collections-artists-sharing` — Artists/Genres collection tabs and URL-based public collection sharing
- [ ] `perf/firestore-pagination-and-cache` — paginated Feed/Collections queries and TTL Room cache
- [ ] `chore/settings-docs-byok` — About/import guides, remove built-in AI, import summary preview

## Notes

- Within-tab swipes replace main bottom-nav pager swiping; main nav taps are unchanged.
- Swipe discovery cards support Finished, Want to Watch, Ignore, and Add to Collection with Undo snackbars.
- Room schema v8 adds `cached_media.seasonsJson` and `episode_progress` with non-destructive `MIGRATION_7_8`.
