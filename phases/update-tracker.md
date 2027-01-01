# MONOLOG Feature Update Tracker

- [x] `feat/more-settings-pages` — restore Profile settings with inline insights/top picks, redesign More into full settings pages in order Profile → Appearance → AI Search Settings → Import & Export → About MONOLOG → Account, inline appearance/accent/theme settings, inline BYOK + AI prefs, unified Import & Export with guides, FAQ/guides/updates in About, Account last without updates
  - `testDebugUnitTest`: PASS
  - `assembleDebug`: BLOCKED — `debug.keystore` missing; no keystore actions taken per instruction
- [x] `fix/remove-ignored-status` — remove persisted Ignored status, v9→v10 cleanup migration, local-only dismissed titles table, Explore long-press “Ignore for now” (local-only), swipe-left local dismissal
  - `testDebugUnitTest`: PASS (includes v9→v10 migration test)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `feat/swipe-discovery-progress-tutorial` — v10→v11 seen progress table, resume/exclude seen titles, reset progress, 4-second Undo restoration, first-use four-control tap tutorial persisted in DataStore
  - `testDebugUnitTest`: PASS (includes v10→v11 migration test)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `feat/explore-for-you-and-offline` — per-media-type For You · Movies/TV Shows/Anime categories, friendly network failure classification, centered Retry + Go Offline Mode on Explore and category pages
  - `testDebugUnitTest`: PASS (includes For You and network classifier tests)
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `feat/collection-tabs-and-share-removal` — remove collection sharing UI/helpers/App Links for now, Genres tab limited to user collection titles with status-bearing titles and no platform/empty-group toggle, Artists tab limited to actors/actresses and directors
  - `testDebugUnitTest`: PASS
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`
- [x] `feat/slow-network-skeletons` — delayed skeleton loading (450ms threshold) respecting Reduce Motion on Explore/carousels/categories, public collections, Search results, and Discussion
  - `testDebugUnitTest`: PASS
  - `assembleDebug`: BLOCKED — same missing `debug.keystore`

## Room Migration Checks

- v9 → v10: `TvProgressTest` verifies Ignored media states are removed and `dismissed_titles` is created.
- v10 → v11: `TvProgressTest` verifies `swipe_discovery_seen` is created and writable.
- Existing v7 → v8 and v8 → v9 tests remain passing.

## Manual Follow-ups

- Provide the existing `debug.keystore` to the build environment before `assembleDebug`; it was intentionally not created or modified.
- Collection sharing / deep links are deferred; no public collection URL is currently generated or accepted.
- Deploy `firestore.rules` if not already deployed; no composite index is required for the current single-field feed ordering queries.
- BYOK users must configure a provider API key; built-in AI is no longer offered.
- UI behavior (swipes, tutorial overlay, skeletons, offline transitions) was not manually exercised on an emulator/device.
