# Changelog

## 1.6.1

### Fixed
- **Google Drive `0:00` Durations & Cross-Store Live Backfill**:
  - Added startup background self-heal (`DriveLibraryIndexer.repairMissingDurationsForAllEnabled()`) repairing existing `0:00` `drive_tracks` rows without requiring a manual re-index (respects `offlineMode`, `downloadWifiOnly`, active scans, and HTTP 429).
  - Added `TrackDurationBackfill` updating `cached_tracks`, `drive_tracks`, `downloads`, and `local_playlist_tracks` JSON snapshots, plus `PlaylistEvent.TrackDurationUpdated` so open Album, Playlist, Artist, Library Songs, Search, and Player Queue screens update immediately without manual refresh.
  - Enriched `0:00` local playlist snapshots from `drive_tracks` on read (`LocalPlaylistRepository`).
  - Hardened Drive duration parsers (`DriveTagParser`, `DriveRangeReader`): ID3v2.4 footer (`0x10`), ID3v2.2 MPEG seek, expanded >64 KB ID3v2 fetch including 8 KB of audio, ID3v2-prefixed FLAC (`expectHeader = true`), ADTS AAC, WAV (`RIFF`/`WAVE`), AIFF/AIFC (`FORM`/`AIFF` 80-bit extended sample rate), MP4 v0 `0xFFFFFFFF` unknown sentinel fallback to `mdhd`, and Ogg 64 KB → 128 KB tail granule fallback.
  - Also triggered `maybeBackfillDuration` on ExoPlayer `onTimelineChanged` for streaming sources whose duration arrives slightly after `STATE_READY`.
- **Stuck Pull-to-Refresh Indicator Across All Screens**:
  - Added reusable `VusicPullToRefreshBox` preventing Material3 `1.3.0`'s stuck `↻` arrow when local/fast refreshes complete within a frame (waits for `state.isAnimating` settle, then calls `animateToHidden()` / `snapTo(0f)` without fighting active user drags).
  - Replaced `PullToRefreshBox` on `AlbumDetailScreen`, `PlaylistDetailScreen`, `ArtistScreen`, `HomeScreen`, `GenreScreen` (also wired to `vm.refreshing` and preserved `UiState.Data` during refresh), and `LibraryScreen`.
- **Version Bump**: Bumped app version to `1.6.1 (28)`.
- **Verification**: `1272` unit tests across `161` suites (`0` failures, `0` errors, `0` skipped — `DriveTagParserTest` `14/14`, `DriveLibraryIndexerTest` `10/10`, `LocalPlaylistRepositoryTest` `6/6`, `CachedTrackStoreTest` `3/3`, `TrackDurationBackfillTest` `1/1`), `assembleDebug` & `assembleDebugAndroidTest` green (incl. `VusicPullToRefreshBoxTest`), `0` lint errors (`150` warnings, `2` info), and signed R8 release APKs verified via `apksigner` (`CN=Vusic`): `app-arm64-v8a-release.apk` (`17,674,479` bytes, SHA-256 `FD61E0163D6E24B06914F2779415CE2D3ACCEBB02AE4D4931E9366402E031057`) and `app-x86_64-release.apk` (`17,673,585` bytes, SHA-256 `E6A5D578D0A2404D21DB9A54C2BCE99795430F1F0FDD2844BD12BC3D73B0C2FD`). On-device `VusicPullToRefreshBoxTest` execution was skipped (`0` connected devices; `Sdk\emulator` & `system-images` missing).

## 1.6.0

### Fixed
- **Reliability, Cross-Server Polish & Playback Quality (Phase 12.6)**:
  - **Drive Audio Duration Parsing & Self-Healing Backfill (`P12.6-A`, `af361df`)**: Added Drive ID3v2 oversized-header, Ogg Opus/Vorbis tail granule, and oversized MP4 `moov` duration parsing, self-healing re-index (`durationSec > 0`), and ExoPlayer `STATE_READY` duration backfill.
  - **Cross-Server Search Deduplication (`P12.6-B`, `4939b57`)**: Hardened cross-server search deduplication with fuzzy-merge for `0:00` / ±5 s / blank or `"Unknown Album"`, variant marker preservation, and metadata enrichment.
  - **Disabled Profile Isolation & Cross-Backend Fallback (`P12.6-C`, `dfa19ac`)**: Blocked disabled-profile bare Subsonic XML requests in `ProfileAuthInterceptor`, restricted `resolveBackend` to enabled profiles, added cross-backend album/artist fallback with optional nav hints, and hardened `artistInfo` error handling.
  - **Live Lyrics Provider Ladder Enforcement (`P12.6-D`, `30c02f5`)**: Enforced live lyrics provider ladder/disabled checks in `LyricsRepository` (`lyricsLadderChangedAtMs`, `encodeDefaults = true`), preserved custom `CACHE` lyrics, and purged disabled providers immediately on toggle OFF.
  - **Unified Network Quality Policy & Prefetch Matching (`P12.6-E`, `aecb452`)**: Unified `PlayerService`/`PlayerManager` on `QualityPolicy.forNetwork`, classified metered Wi-Fi hotspots as `MOBILE`, enforced quality matching in `PrefetchManager` (treating Drive raw-only as matched), fixed `BitrateChoiceRow` raw/bitrate trap, and added Drive original-file footnote.
  - **Library Downloads Pull-to-Refresh Scoping (`P12.6-F`, `76cead4`)**: Excluded `LibraryTab.DOWNLOADS` from `LibraryPullToRefresh`, scoped remote PTR state via `key(tab)` + `animateToHidden()`, and added `LibraryDownloadsTabTest`.
  - **Check-for-Updates Animation Rework (`a4b0836`)**: Simplified `UpdateCard` transitions to calm fade-only crossfades, steady `CircularProgressIndicator`, standard M3 ripple, and zero bounce/overshoot.
  - **Version Bump & Release Docs (`P12.6-G`)**: Bumped app version to `1.6.0 (27)` and updated `CHANGELOG.md`.
  - **Verification**: `1261` unit tests across `160` suites (0 failures, 0 errors, 0 skipped), `assembleDebug` & `assembleDebugAndroidTest` green (proving `LibraryDownloadsTabTest`, `AboutUpdatesCardTest`, and `UpdateMiniBannerTest` compile for `1.6.0 (27)`), `0` lint errors (`150` warnings, `2` info), and signed R8 release APKs verified via `apksigner` (`CN=Vusic`): `app-arm64-v8a-release.apk` (`17,674,479` bytes) and `app-x86_64-release.apk` (`17,673,585` bytes). On-device `feishin_test` instrumentation/walkthrough was skipped because `Sdk\emulator` and `system-images` are missing on this host with 0 connected devices.

## 1.5.5

### Added
- **In-App GitHub Releases Updater (Phase 12.5)**:
  - **Update Checker & Semantic Version Logic (`P12.5-A`)**: Added GitHub Releases API checker against `vyrdez/vusic` with semantic version comparison, ABI-matched APK selection, `.sha256` digest parsing, and offline/rate-limit handling.
  - **Download, SHA-256 Verification & FileProvider Install (`P12.5-B`)**: Added background APK download with progress tracking, mandatory `.sha256` integrity verification, and Android `FileProvider` install handoff.
  - **Update State, Preferences & Auto-Check (`P12.5-C`)**: Added toggleable `Auto-check for updates` and opt-in `Auto-download on Wi-Fi` preferences with snooze/skip-version state and lifecycle-safe `StateFlow` management.
  - **Mini Notification Banner & Settings UI (`P12.5-D`..`E`)**: Added an animated mini update notification banner (with dismiss, download/install progress, and retry states) and an **Updates** section in Settings with manual `"Check for updates"` and toggle controls.
  - **Version Bump & Release Docs (`P12.5-F`)**: Bumped app version to `1.5.5 (26)` and updated `README.md` and `CHANGELOG.md`.
  - **Verification**: `1224` unit tests across `155` suites (0 failures, 0 errors, 0 skipped), `15/15` Compose UI tests (`AboutUpdatesCardTest` 8/8, `UpdateMiniBannerTest` 7/7), live `feishin_test` Settings -> About GitHub Releases check + toggle walkthrough (`0` logcat secret leaks), `0` lint errors, and signed R8 `arm64-v8a` / `x86_64` release APKs verified.

## 1.5.4

### Added
- **Radio Mix Balancing, Anti-Clumping & Race Condition Fix (Phase 12.4)**:
  - **Unified Quota-Based Radio Mixer & Token-Set Anti-Clumping (`P12.4-B`)**:
    - Added `OfflineRadio.mixTiered`, `computeQuotas`, `nonSeedArtistCap`, `spacingArtistTokens`, `sharesArtist`, and `primaryGenre`, enforcing 25% Tier 1 / 40% Tier 2 / 25% Tier 3 (`3a` ±10y era then `3b`) / 10% Tier 4 quotas across all batch presets (`10`, `20`, `30`, `50`) with downward/sideways-only spill, even Tier 1 spacing (`minSeedGap >= 2`, never slot `0` when non-seed exists), and non-seed per-artist caps (`2`/`3`/`5`/`6`) with graceful small-library relaxation.
    - Lowered `RadioProgrammer.MAX_CONSECUTIVE_SAME_ARTIST` from `2` to `1` with collaborator token-set overlap matching (treating e.g. `"Wuthering Waves"` and `"Wuthering Waves, lzq"` as the same primary artist while keeping `"Above & Beyond"` and `"Lil Nas X"` intact and ignoring `"Various Artists"` / `"Unknown Artist"`).
  - **Profile-Scoped Randoms & Clean Subsonic Similarity Signal (`P12.4-C`)**:
    - Extended `MusicDataRepository.randomSongs` and `FederatedMusicRepository.randomSongs` with optional `profileId` scoping to prevent cross-backend leakage during single-server radio sessions.
    - Removed the unfiltered `getRandomSongs(genre = null)` fallback from `SubsonicBackend.similarSongs` so empty Tier 2 is reported honestly to `RadioFetcher`.
  - **Parallel Multi-Tier Server Radio Fetcher (`P12.4-D`)**:
    - Updated `RadioFetcher.fetchBatch` to forward both `songId` and `artistId` (enabling Jellyfin track-level `InstantMix` and Subsonic `resolveSongGenre`), extract `primaryGenre`, scope `randomSongs` to `seedProfileId`, fetch `similarSongs`, `randomSongs(primaryGenre)`, and `randomSongs(null)` in parallel under `supervisorScope`, always exclude `seed.id`, and route through `OfflineRadio.mixTiered`.
  - **Verification (`P12.4-E`)**:
    - `1173` unit tests across `150` suites (0 failures), `0` lint errors, R8 `assembleRelease` green, and emulator radio walkthrough verified on both Navidrome and Google Drive (`51 songs` for batch `50`, track #2 != seed artist, zero back-to-back primary artists, `0` logcat secret leaks).

### Fixed
- **Local/Drive Radio 101-Song Double-Append Race & Seed-Anchor Drift (`P12.4-A`)**:
  - Guarded `PlayerManager.startRadio()` local/Drive branch with `radioTrigger.tryBegin(gen)` / `finally { radioTrigger.end(gen) }` so `syncFromPlayer` -> `maybeAppendRadio()` cannot append a duplicate concurrent batch (`1 + 50` instead of `1 + 50 + 50 = 101`).
  - Anchored `PlayerManager.maybeAppendRadio()` on `_radioSeed.value` for both local/Drive and server radio and passed `_queue.value.lastOrNull()?.song` as `initialLastTrack` for seamless spacing across batch boundaries.

## 1.5.3

### Added
- **Multi-Account Google Drive, Auto-Fallback & Lyrics Expansion (Phase 12.3)**:
  - **Google Drive Multi-Account & Radio (`P12.3-F`..`G`)**:
    - Added forced account chooser for multi-account Google Drive OAuth sign-in and explicit `403` / `access_denied` UX.
    - Unlocked `"Start radio"` for Google Drive tracks/albums/artists with 4-tier Same-Genre & Similar-Artist `OfflineRadio`, plus `"Local radio"` chip on `ServerProfileCard`.
  - **Two-Stage Auto-Fallback Backend (`P12.3-H`)**:
    - Added automatic fallback from `#1` to `#2` live server profiles on `401`/`403`/`5xx`/unreachable failures with a 30 s circuit-breaker cooldown (`HomeViewModel.refresh()` & Connection Test reset).
  - **Appearance & Settings (`P12.3-I`)**:
    - Added `"Hide mini-player in Settings"` toggle in Appearance & Layout (`NavRules`, `MiniPlayer` `forceHidden`, and `Nav` `miniClaim` sync).
  - **9-Provider Lyrics Roster & Reorder UI (`P12.3-J`)**:
    - Replaced defunct `Paxsenix` with a deduplicated 9-provider roster (`Local data`, `BetterLyrics`, `Unison`, `BiniLyrics`, `Lyprio`, `lrc.red`, `Musixmatch`, `LRCLIB`, `KuGou`), full-screen drag-to-reorder `Lyrics sources` (with TalkBack move actions and `"Reset to default"`), `SettingsStore` migration, and R8 `proguard-rules.pro` keep rules.
  - **Verification**:
    - `1165` unit tests across `149` suites, `34/34` Android instrumentation tests across 9 classes (including `AutoBrowseDeviceTest` and `Migration7To8Test`), `0` lint errors, `ServerProfileCard` Compose compiler `restartable skippable` (0 unstable params), and R8 `assembleRelease` APKs verified.

### Fixed
- **UI Polish & Animations (`P12.3-A`..`E`)**:
  - `P12.3-A`: Unified `UiState.Empty` and `UiState.Data` rendering in Library Playlists List/Grid modes to eliminate overlap and display empty/query hints.
  - `P12.3-B`..`D`: Fixed `ServerProfileCard` non-bouncy collapse animation (`clip = true`, conditional `animateItemModifier`), enabled long-press drag directly on collapsed server pills, and relocated `+ Add backend` to a full-width card CTA (`SettingsFullWidthActionCard`).
  - `P12.3-E`: Fixed `LoginToggleRow` warning callout unmount snap during exit transition.

## 1.5.2

### Added
- **Google Drive Backend & Local Cross-Server Persistence (Phase 12.2)**:
  - **Google Drive Auth & Token Lifecycle (`P12.2-A`)**:
    - Added Credential Manager + `AuthorizationClient` (`drive.readonly`) sign-in and single-flight `DriveTokenAuthenticator` for automatic token refresh.
  - **Room Schema `v7 -> v8` (`P12.2-B`)**:
    - Added `MIGRATION_7_8` with `drive_tracks`, `local_playlists`, `local_playlist_tracks`, `local_favorites`, and `local_play_history` tables.
  - **HTTP Range Metadata & Indexing (`P12.2-C`..`D`)**:
    - Added HTTP Range tag/art/lyrics extraction supporting 64-bit M4A tail `moov` atoms and `<= 2 MB` embedded cover art.
    - Added `DriveLibraryIndexer` with MIME-free BFS traversal, HTTP 429 exponential backoff, and 2-stage scan progress.
  - **Backend & Cover Art (`P12.2-E`)**:
    - Added `GoogleDriveBackend` and `DriveCoverFetcher` (`drive-cover://`) for streaming and embedded artwork loading.
  - **Cross-Server Local Playlists & Mixes (`P12.2-F`..`G`)**:
    - Added cross-server `local_pl:*` playlists with editable `.m3u`/`.m3u8` import and 2x2 cover collages.
    - Wired `PlayerService` local play history, 5 personalized mixes, and `OfflineRadio`.
  - **Lyrics & UI (`P12.2-H`..`I`)**:
    - Added `DriveEmbeddedLyricsProvider` for embedded track lyrics.
    - Added Drive folder picker, Login/Add/Edit Drive profile flows, and `ServerProfileCard` UI updates.
  - **Verification**:
    - `1141` unit tests across `147` suites, `22/22` Android instrumentation tests (including `Migration7To8Test`), `0` lint errors, and R8 `assembleRelease` green.

## 1.5.1

### Added
- **Jellyfin Backend & Server/Login UI Redesign (Phase 12.1)**:
  - **Native Jellyfin Backend (`P12.1-A`..`F`)**:
    - Added `JellyfinApi` and `JellyfinBackend` with `AuthenticateByName` token auth, `ProfileIdTag` request tagging, and 401 token-expiry isolation.
    - Added `JellyfinUrlBuilder` for static/universal audio streaming URLs and artwork cover URLs.
    - Added Jellyfin playlist CRUD, `playlistItemId`-based track removal, and offline favorites replay.
    - Added `PlayerService` `JellyfinSessionCoordinator` scrobbling and offline `SCROBBLE` queue replay.
    - Added `JellyfinLyricsProvider` for server-side lyrics retrieval.
  - **Server & Account UI Redesign (`P12.1-G`..`I`)**:
    - Redesigned Server & Account management with collapsed-by-default multi-profile cards and drag/chevron profile reordering.
    - Redesigned Add/Edit Server flow with `BackendTile`, `ConnectionBanner`, `ServerFormContent`, locked backend type on edit, `1.3x` font-scale support, and `48dp` touch targets.
    - Added rank-ordered `"View My"` server source filtering in Library.
  - **First-Run Login Redesign (`P12.1-J`..`K`)**:
    - Redesigned First-Run Login with animated `Motion.kt` `EaseOutQuint` press scales, `"Use Device files only"` fallback, and hoisted `SnackbarHostState`.
  - **Verification**:
    - `1089` unit tests across `138` suites, `18/18` Android instrumentation tests, and `0` lint errors.

## 1.5.0

### Added
- **Multi-Backend Core Foundation & OpenSubsonic (Phase 12.0)**:
  - Added multi-backend architecture (`BackendType` for `NAVIDROME`, `OPENSUBSONIC`, and `JELLYFIN` placeholder; `ServerProfile`; `BackendCapabilities`; colon-safe `GlobalId` scoping; `FederatedMusicRepository` with parallel 4 s fan-out and cache-first fallback; `FederatedDeduplicator`).
  - Added per-profile `EncryptedSharedPreferences` (`ProfileStore` with automatic one-shot `"feishin_auth"` -> `"p1"` migration and headless service preload), 4-client `ProfileAuthInterceptor` with credential-stripping `redirectGuard`, per-host `ProfileTrustManager`, `CleartextGuardInterceptor`, and `BackendClientFactory` with zero plaintext secret leakage in `VusicHttp` logs.
  - Added Room `v6 -> v7` migration (`MIGRATION_6_7` with exported `6.json`/`7.json` schemas, `profileId` columns/indices, preserved `cached_tracks.cacheKey`), v6-compatible `StableCacheKey`, `CoverCacheKey`, per-profile `OfflineSyncStore.flush()`, and per-profile download directories.
  - Added `BackendUrlResolver` and capability gating across UI and services (`PlaylistPickerSheet` owning-backend filter, `NowPlayingScreen` chips, `PlayerService` scrobbling gate, `ScanCoordinator` per-profile states).
  - Added `LoginScreen` backend selector and `"Use Device files only"` entry, `SettingsScreen` reorderable Server Profiles manager, and `LibraryScreen` `"View my"` source filter with concurrent load deduplication.
  - Added OpenSubsonic `getOpenSubsonicExtensions` capability persistence, `@POST updatePlaylist.view` (`formPost`), `getSimilarSongs2` -> `getRandomSongs(genre)` radio fallback, and default `LOCAL_DATA -> BETTER_LYRICS -> LRCLIB -> PAXSENIX -> KUGOU` lyrics chain routed through active server backends.

## 1.4.2

### Fixed
- **Seamless Unified Player Background & Collapsed Queue Strip (Section A)**:
  - Removed the collapsed queue sheet's opaque background fill/blur/scrim at `progress == 0f` and moved sheet surface fade-in to a draw-phase `graphicsLayer` alpha (`queueSheetSurfaceAlpha`, ramping `0f -> 1f` over `0f..0.25f`) so the `"Playing from ..."` strip sits seamlessly on the continuous `NowPlayingScreen` backdrop across `Default`, `Gradient`, and `Blur` in both Dark and Light themes and across `Song <-> Lyrics` tab switches.
  - Added contrast-safe `resolveCollapsedStripColors` for the collapsed drag handle and `"Playing from ..."` label, and verified `96.dp` bottom clearance + `56.dp` `DstIn` edge fade keeps synced and plain lyrics cleanly clear of the strip even at `1.3x` font scale.
- **Full-Context Filtered Queueing (Section B)**:
  - Added `QueueContextResolver.resolvePlayContext` so tapping a track inside a filtered/searched list queues the full sorted source collection starting at the tapped track (preserving active sort order and duplicate playlist entries) instead of a 1-song filtered queue.
  - Wired across playlists (`PlaylistDetailScreen`, covering user playlists, Favorites, and Cached), `Library > Songs`, `Library > Downloads`, and `Device Files > Songs`, while keeping header Play/Shuffle scoped to the visible subset and playlist removal mapped to stored source indices.

## 1.4.1

### Changed
- **Search Section Headers (Section A)**:
  - Unified Search header styling (`Recent searches`, `Top result`, `Songs`, `Albums`, `Artists`, `Playlists`) with Home via shared `SectionHeader` (`titleLarge`/`titleMedium` + `primary` tint).
- **Light Theme Dynamic Tint (Section B)**:
  - Strengthened Light theme dynamic surface/container chroma (`LightTintSpec` `T=94.5`/`C=12` background, `T=90..92`/`C=13..16` containers) so artwork hues read clearly in Light mode while enforcing >= 4.5:1 WCAG AA contrast.
- **Opaque Spatial Blur (Section C)**:
  - Enforced 100% opaque base (`baseAlpha = 1.0f`) beneath `BlurredArtworkBackground`, clipped blurred artwork (`0.80f..0.90f`), and uniform luminance-aware contrast scrimming so blurred backgrounds follow artwork colors spatially without underlying page bleed-through.
- **Queue Sheet Polish (Section D)**:
  - Added `7.dp` row spacing, `>= 64.dp` row height, concentric `20.dp`/`10.dp` current-row and cover radii with `0.40f` full-cover equalizer scrim, full-bleed `QueueList` with `28.dp` `DstIn` edge fade behind a transparent bottom bar, and frosted translucent highlight styling in `Blur` mode.

## 1.4.0

### Added
- **Configurable Background Styles (Section F)**:
  - Added configurable background styles (`Default`, `Gradient`, `Blur`) for Mini-player, Now Playing player, and Queue sheet.
  - Implemented high-performance off-main-thread artwork blur cache (`ArtworkBlurCache`) with downscaled separable 3-pass box blur for legacy APIs and hardware-accelerated blur for modern Android.
  - Integrated dynamic luminance-aware scrimming (`BlurScrim`) guaranteeing >= 4.5:1 WCAG AA text contrast across dark and light themes for all artwork.
  - Added "PLAYER" section to Settings > Appearance & Layout with dropdown selectors (`VusicDropdownSelector`).

### Changed
- **Material 3 Dynamic Theme V2 & Contrast Engine (Sections B & D)**:
  - Overhauled dynamic theme engine with full Material 3 color scheme generation (`MaterialDynamicScheme`) guaranteeing WCAG AA compliance across dark and light themes.
  - Bulletproof handling for challenging artwork (pure white, pastel, monochrome, vivid colors).
  - Enforced strict >= 4.5:1 text and >= 3:1 component contrast across all dynamic color palettes.
- **App-Wide Dynamic Theme Propagation (Section C)**:
  - Seamlessly applied dynamic theme color accents across Home, Library tabs (Playlists, Downloads, Albums, Artists, Songs, Favorites), Search, Settings, and Playlist pages.
- **Filled Tonal Chips & Mini Player Polish (Section E)**:
  - Replaced outlined filter chips with clean filled tonal chips across Home, Library, and Search.
  - Added subtle 0.5dp hairline border and 10dp scrim shadow to floating mini player capsule with responsive 1.3x font scaling.
- **Fast Palette Pipeline & Jank Elimination (Section A)**:
  - Offloaded AndroidX `Palette` extraction to background worker with thread-safe LRU caching.
  - Eliminated UI freezes and dropped frames during track changes; removed deprecated refresh rate display hacks.

## 1.3.3

### Fixed
- **Rapid Skip Stability & Queue Index Synchronization (Section A)**:
  - Eliminated rapid Next/Previous track skipping queue corruption and crashes in `PlayerManager` and `PlayerService`.
  - Maintained atomic in-flight track tracking and synchronized `MediaController` window transitions during burst skipping.
- **Mini Player Scrubbing Precision & Live Seek Feedback (Section B)**:
  - Overhauled mini player progress scrub bar and drag responsiveness.
  - Implemented real-time audio seek synchronization and smooth visual feedback without jumpy progress.
- **Offline Playback Resilience & Queue Retention (Section C)**:
  - Hardened offline playback transitions, ensuring downloaded tracks play seamlessly during network drops.
  - Preserved queue structure across online/offline transitions, skipping missing un-downloaded tracks gracefully.
- **Lyrics Synchronization Engine & Romanization Polish (Section D)**:
  - Enhanced line-by-line synced lyrics engine with accurate scroll offset calculation and rubies/furigana pronunciation alignment.
  - Smooth animation timing and user-scrolled freeze recovery on the Lyrics tab.
- **Library Rescan Real-time Progress Tracking (Section E)**:
  - Fixed library rescan status stuck at "Scanning… (0 files)" by polling `scanStatus` continuously until idle.
  - Mapped full `ScanStatusDto` (folderCount, lastScan) and added snackbar feedback for scan completion and errors.
- **Bug Sweep & System Stability (Section F)**:
  - Protected `EmbeddedLyricsExtractor` against OOM / NegativeArraySizeException on malformed or oversized ID3v2 tags.
  - Ensured Android Auto queue adoption and radio mix preserve unique `queueId`s for duplicate tracks in `PlayerService`.
  - Restored `repeatMode` snapshot persistence across app restarts in `PlayerManager`.
  - Sanitized `coverArtId` in `DownloadRepository` and guarded concurrent playback queue mutations.
  - Automated stress verification: 6,000 monkey events across 3 seeds with zero fatal crashes and zero ANRs, plus 40-screen UI sweep at 1.3x font scale in Dark and Light themes.

## 1.3.2

### Fixed
- **Stationary Fading Now Playing Background**:
  - Split `NowPlayingScreen` into a stationary full-screen backdrop layer (`translationY = 0f`) and an inner sliding foreground UI layer. The backdrop smoothly fades in and out (`alpha = (p / 0.65f).coerceIn(0f, 1f)`) over Home without creating a moving horizontal cut-off edge.
- **Unstuck Downward Close Drag on Now Playing**:
  - Removed the `700f` hard-clamp (which previously stalled downward drags at 25–35% on tall displays) and moving-coordinate `pointerInput`. Attached `draggable` and nested scroll connection directly to the stationary root container, driving `nowPlayingSheet` smoothly 1:1 all the way down from `1.0f` to `0.0f` on both `Song` and `Lyrics` tabs.
- **Lyrics Reopen Sync Preservation**:
  - Froze lyrics list scroll position during close drag (`isLeaving = !lyricsMode || isClosingOrDragging`) to prevent drag events from scrolling the list toward line 0.
  - Automatically re-anchors the active lyric line at the ~35% top viewport anchor upon reopen (matching `Song -> Lyrics` tab switches) so the active line never shifts to the bottom of the screen.
- **Downloaded Song In-App Progress Bar Scrub Crash**:
  - Overrode `seekTo(mediaItemIndex, positionMs)`, `seekToDefaultPosition(mediaItemIndex)`, and `seekTo(positionMs)` in `BoundedQueuePlayer` to translate window-relative indices back to true ExoPlayer timeline indices using `windowStart()`.
  - Fixed an IPC seek bug where MediaController's window-relative index caused ExoPlayer to seek backwards into wrong or un-downloaded tracks in large queues (like 900+ songs in Downloads).
  - Hardened `SeekBar` and `PlayerManager.seekTo` with duration safety checks (`dur <= 0L`) and `runCatching` to guarantee zero seek crashes.

## 1.3.1

### Added
- **5 Algorithmic Mixes ("Mixed for you")**:
  - Deterministic `MixGenerator` reliably generates exactly 5 distinct mixes ("My Mix 1" through "My Mix 5") for any library with 5+ songs, eliminating random 1-3 mix drops.
  - Tailors mixes across Top Affinity, Secondary Cluster, Playlist & Favorites Blend, Mood/Era Cluster, and Deep Cuts with 2x2 collage artwork. Pull-to-refresh and genre changes re-seed the shelf.
  - Enforces cross-mix deduplication and distinct 2x2 cover collages across all 5 mixes even on heavily skewed libraries.

### Fixed
- **Now Playing Fade-In / Fade-Out Transition & Queue-Style Short-Swipe Open**:
  - Applied `(progress / 0.65f).coerceIn(0f, 1f)` alpha crossfade to `NowPlayingScreen` so it smoothly crossfades with Home during drag open and collapse.
  - Set `nowPlayingSheet` position threshold to `0.15f` and mapped upward drag $\ge 36\text{dp}$ / velocity $\le -300\text{dp/s}$ to open immediately without snapping back.
- **Eliminate Brief "Song" Tab Flash on Lyrics Reopen**:
  - Synchronously reads `nowPlayingLyricsMode` on frame 0, removing the intermediate false flash, and gates tab transitions behind explicit user taps.
- **Coupled Miniplayer Swipe-Up & Simultaneous Now Playing Expansion**:
  - Hoisted `nowPlayingSheet` (`SheetState`) directly couples MiniPlayer upward drag to Now Playing expansion: the player screen rises 1:1 with finger travel from pixel 0 while MiniPlayer rides upward and fades out.
  - Momentum flick or threshold release cleanly settles with spring physics; tapping MiniPlayer expands smoothly.
- **Unified Single Drag Indicator for Queue Sheet**:
  - Replaced the duplicate bottom handle pill with a single 36dp x 4dp indicator that physically travels with the sheet's top edge from the peek strip up to full height.
  - Smoothly crossfades "Playing from <source>" into the Queue header, track count, Save pill, queue list, and playback controls.
- **Smooth Song Pager Momentum & Natural Snap**:
  - Removed fragile dynamic page-size hacks from `SongPagerSection` in favor of uniform fixed page width (`maxWidth - 40.dp`), 16dp horizontal padding, and 12dp spacing.
  - Added spring fling behavior (`PagerDefaults.flingBehavior`) for effortless glide, naturally flush last-page alignment, and jitter-free indicator dots keyed on `targetPage`.
- **Lyrics Scroll Sync on Player Collapse & Session Tab Expiry**:
  - Hoisted lyrics list state across collapse/expansion cycles and added synchronous pre-frame-1 snap to the 35% viewport anchor so reopening Now Playing never resets lyrics to line 0.
  - Process cold start always defaults Now Playing to the `Song` tab; background idle timeout (>= 5 minutes) resets lyrics mode back to `Song`, while sessions under 5 minutes remember the user's choice.
- **Inverted MiniPlayer Horizontal Swipe Direction**:
  - Swiping LEFT now advances to the NEXT song, and swiping RIGHT returns to the PREVIOUS song for an intuitive natural feel matching card motion.
- **Settings Dropdown Bottom-Edge Spawn & Jump Fix**:
  - Removed dynamic height expansion (`expandVertically`) that caused `PopupPositionProvider` to push popups upward across frames.
  - Implemented deterministic frame-0 placement (above vs below anchor with 6dp gap) and pure `graphicsLayer` scale/alpha entrance/exit for rock-solid popup positioning.

## 1.3.0

### Added
- **Home pull-to-refresh & 3-page Speed Dial**:
  - Uncouples pull-to-refresh spinner lifecycle from stale cache paints via `refreshing` state, keeping the indicator visible until fresh network data arrives.
  - Expands Speed Dial up to 27 tiles across 3 horizontal pages of 3x3 grids with animated indicator dots.
- **Forgotten Favorites playlist query & quick-play UI**:
  - Surfaces neglected songs from user playlists that have not been played recently, prioritizing unplayed and oldest-played tracks.
  - Renders as a dedicated 6-page horizontal pager with 4 tracks per page and a 1-tap "Play all" action.
- **Polished Settings dropdown menu (`VusicDropdownSelector`)**:
  - Redesigned dropdown with rounded trigger, subtle surface fill, 1.5dp animated primary border highlight, and 0° -> 180° rotating chevron.
  - Custom elevated popup card with 16dp rounded corners, scale + vertical expand + alpha fade transitions, left-aligned checkmark, and theme-tinted selection pill.

### Fixed
- **Miniplayer bounce-back and upward swipe-up fade**:
  - Miniplayer pill applies `tanh` rubber-band resistance during horizontal dragging and smoothly springs back to center (`Spring.DampingRatioMediumBouncy`) rather than sliding off-screen.
  - Internal track cover and title/artist animate with a 220 ms horizontal slide and crossfade on skip.
  - Upward swipe-up smoothly tracks finger travel and fades out (`1f -> 0f` over 120dp) into Now Playing.
- **Quick Picks pager alignment**:
  - Replaces fixed end padding with dynamic page-size adjustment and symmetric horizontal padding, removing trailing empty black space on the final page while keeping previous page peek.
- **Queue bar upward tracking and fade**:
  - The bottom "Playing from ..." bar now moves upward in lockstep with the Queue sheet's leading edge and fades out smoothly by 45% sheet progress, reversing cleanly on dismiss.
- **App-wide transition polish & cover art instant load**:
  - Pre-seeds Coil image memory cache key from the thumbnail already in memory so large Now Playing artwork appears instantly with zero gray-box flash and smoothly crossfades.
  - Top-level bottom bar navigation now uses a crisp fade-through with subtle scale, while detail screens retain 120Hz shared-axis slide and fade.

## 1.2.5

### Fixed
- **Seamless queue shuffle and drag-reorder without audio cutout**:
  - Replaces `setMediaItems` in `PlayerManager.applyOrder` with slice mutations (`removeMediaItems` and `addMediaItems` around the active item), keeping the currently playing `MediaItem` untouched in the ExoPlayer timeline with 0 ms of pause or re-buffering.
  - Routes drag-reorder drops (`commitOrder`) through `QueueCommit.singleMove` and `moveMediaItem(fromIndex, toIndex)` without re-preparing the player.
- **Offline playback crash & self-healing protection for downloaded songs**:
  - Routes `file://`, `content://`, and `android.resource://` URIs directly through local `DefaultDataSource` (`FileDataSource`), completely bypassing `CacheDataSource` and `SimpleCache` so seeking across downloaded tracks is a pure local disk operation.
  - Prevents `onPlayerError` from deleting downloaded files or evicting `SimpleCache` entries when the device is offline (`shouldDeleteDownloadOnError`, `shouldEvictStreamCacheOnError`).
  - Guards `skipToNext`, `skipToPrevious`, `playAt`, and `playOrToggle` while offline to skip to the next playable downloaded/cached track or pause cleanly with an `"Offline: <title> is not downloaded"` message instead of crashing or cascading through dead stream URLs.
- **Downloads tab search filter, sort options, row cleanup, and full-list queueing**:
  - Wires live case-insensitive filtering by title, artist, and album on the Library > `Downloads` tab.
  - Replaces the single `Name` sort option on `Downloads` with `Title` (default, migrating saved `Name` values), `Artist`, `Date added`, and `Duration` (with Ascending / Descending support).
  - Removes the redundant per-row `X` delete button on `Downloads` rows while keeping the downloaded checkmark and `⋮` menu aligned.
  - Queues the entire currently visible (filtered and sorted) downloaded songs list starting at the tapped index (`Playing from Downloads`) instead of queueing only 1 song.
- **Block touch bleed from Now Playing to underlying search bars**:
  - Consumes all pointer events across 100% of the `NowPlayingScreen` and `QueueSheet` root containers so taps on empty regions never pass through to underlying screens.
  - Automatically clears focus and hides the soft keyboard (`focusManager.clearFocus()`, `keyboardController?.hide()`) when expanding Now Playing.
- **Accurate playlist duplicate detection & partial overlap auto-add**:
  - Replaces false "all songs already in playlist" dialog triggers with `PlaylistAddPlanner.plan()`.
  - For partial duplicates when saving Queue, Playlist, Album, or Artist, skips existing songs and automatically adds only the new songs with a clear notice: `"Added X songs to <playlist> (Y already there)"`.
  - Only prompts `"Already in playlist: All X songs are already in '<playlist>'. Add anyway?"` when 100% of candidate songs already exist in the target playlist.
  - Resolves target playlist songs from network/cache when details are not yet locally cached, ensuring duplicate detection is 100% accurate.

## 1.2.4

### Fixed
- **Playback recovery for downloaded tracks and corrupted cache**:
  - Validates minimum audio payload size (>=8 KB) and Content-Type during downloads, rejecting Subsonic JSON/XML error bodies and truncated files.
  - Automatically evicts corrupt/partial cache entries on player errors and transparently falls back to network streaming if a local download fails to play.
  - Strict local file existence and size validation before resolving downloaded tracks.
  - Resolves correct container file extensions and sets explicit audio MIME hints on local `MediaItem`s.
  - Fixes player permanently freezing at `0:00/--:--` in `STATE_IDLE` by automatically preparing ExoPlayer before playback commands.
  - Hardens `PrefetchManager` with error-ignoring cache flags and discards tiny error payloads before persisting.
- **Lyrics tab zero-pop-in entry and immediate snap**:
  - Removes tab-transition delay blocking auto-scroll, enabling immediate scroll positioning during the 300 ms enter animation.
  - Eliminates first-entry layout shifting by gating lyrics rendering until the initial scroll snap completes.
  - Seeds active-line scale and opacity targets with instant snap animation on initial composition, avoiding unwanted 420 ms pop-in tweens.
  - Hoists lyrics settings into `LyricsPanel` to prevent single-frame uninitialized metric re-evaluations.

## 1.2.3

### Added
- **Offline cover art download**:
  - Automatically downloads and stores cover art in a persistent offline art directory when songs, albums, or playlists are downloaded.
  - Offline-first Coil image loader reads local cached covers before network requests.
  - Reference-counted cover deletion ensures art is kept while any downloaded song uses it.
  - Low-priority background backfill fetches missing covers for previously downloaded tracks.
- **Configurable simultaneous downloads**:
  - New "Simultaneous downloads" stepper (1–5, default 2) in Settings > Storage > Downloaded music.
  - Dynamic slot limiter starts extra queued downloads when increased and avoids canceling active downloads when decreased.
- **Clear all download queue**:
  - "Clear all" button in the download queue header with a confirmation dialog.
  - Cancels queued and active jobs in a single batch, deletes partial files, and resets track states.
- **Adjustable lyrics line gap**:
  - Stepper row (50% to 200% in 10% steps, default 100% = 22 dp) in both Lyrics menu and Settings > Lyrics.
  - Scales line-to-line spacing smoothly without affecting the gap to romaji sub-lines.
- **Cleaner, smaller romaji with morphological word joining**:
  - 6-rule Kuromoji morphological joining joins verb/adjective endings, auxiliaries (`shira nai` -> `shiranai`, `aishi te` -> `aishite`), and non-independent verbs while keeping particles separate.
  - Smaller 60% text size, regular weight, and 70% active opacity.
- **Modern fluid lyrics animation**:
  - Distance-based opacity falloff curve (dist 0 = 1.0, dist 1 = 0.42, dist 2 = 0.22, dist 3+ = 0.10) with 1.06x active scale.
  - 420 ms FastOutSlowInEasing transition for fluid line gliding.

### Fixed
- **Download auto-resume after Wi-Fi disconnect and reconnect**:
  - Interrupted downloads remain in queued/paused state without being marked failed.
  - WorkManager jobs re-enqueued automatically when network reconnects via `MobileDataPolicy` observer.
  - HTTP Range requests (`bytes=N-`) open files in append mode on HTTP 206 responses, avoiding file truncation.
- **Lyrics tab sync and anchor drift**:
  - Retains exact scroll position when returning to the Lyrics tab while paused or when the active line has not changed.
  - Fixes double-offset downward shift on tab re-entry by hoisting scroll tracking state to `NowPlayingScreen` and accounting for top content padding in the anchor offset calculation (0 px drift verified).
  - Properly wires `isTabActive` and `isLeaving` to freeze auto-scroll animations during tab exits or sheet dismiss.
  - Tightened player position polling to 100 ms and added live ExoPlayer position resolution for instantaneous sync upon tab entry.

## 1.2.2

### Added
- **Provider chain and synced lyrics coverage**:
  - New default lookup order: BetterLyrics, LRCLIB, Paxsenix, KuGou, and Local data with automatic DataStore migration.
  - Multi-query search with intelligent title and artist variant generator (handles bilingual " - " titles, bracket tags, and multi-artist credits).
  - Duration-first scoring (±3 s) accepting matches across romanized and kanji artist spellings.
  - Automated JVM `lyricsProbe` test reading `tools/lyrics_probe.txt` verifying real synced lyrics coverage.
- **Full Japanese morphological romanization**:
  - Integrated Kuromoji IPADIC morphological analyzer for complete kanji-to-Hepburn transliteration.
  - Plain Hepburn format without macrons (phonetic ou/uu, particles wa/e/o, word spacing, and CJK removal).
  - Single global "Romanize lyrics" setting across Lyrics menu and Settings > Lyrics, removing per-track toggles.
- **Metrolist-inspired lyrics display & smooth flow**:
  - Full-line highlight only; removed word-by-word highlight and settings to eliminate character spacing artifacts.
  - Bold typography, 22 dp inter-line gaps, and draw-phase opacity scaling in `graphicsLayer`.
  - Zero-reflow continuous scroll engine with dynamic easing and seek jump acceleration.
- **Lyrics menu restyle**:
  - Matched Song menu sheet container across all Dark/Light and Dynamic Theme combinations.
  - Replaced circle buttons with big rounded-square `ActionTile` controls (Edit, Refetch, Search, Copy).
  - High-contrast controls and switches meeting WCAG AA standards.
- **Queue bottom strip on Lyrics tab**:
  - Mirrored bottom "Playing from" queue strip with identical 72 dp peek height and shared sheet gestures on the Lyrics tab.
  - Solid opaque background on the queue strip extending under navigation bar insets, preventing lyrics from bleeding behind it.
  - Hoisted top bar and single queue strip outside tab transitions, keeping the strip completely static without sliding, fading, or flickering.
- **Lyrics edge fade & exit freeze**:
  - Smooth 56 dp vertical gradient alpha mask (`DstIn`) at top and bottom of the lyrics container.
  - Lyrics list freezes in place during tab transitions or sheet dismiss, snapping directly to the active line upon return without jumping from the top.

### Fixed
- **Queue sheet shuffle freeze & Bluetooth daemon crash**:
  - Pre-cached `MediaItem`s in `PlayerManager` and replaced sequential IPC loops with atomic single-call reordering.
  - Coalesced rapid shuffle toggles to prevent Binder transaction buffer overflow and Bluetooth daemon restarts.
- **Queue item tap toggle**:
  - Tapping the currently playing song in the queue toggles pause/play without seeking back to 0. Tapping any other song jumps and plays from 0.

## 1.2.1

### Added
- **Configurable lyrics sources**:
  - Lookup chain over LRCLIB, BetterLyrics (TTML word timing), KuGou (KRC word timing, unofficial source) and local metadata (server lyrics plus device file tags). Paxsenix is still listed, but disabled: its public endpoint is gone.
  - Sources are tried in the order you set, with per-request timeouts and a 15 s budget per song.
  - Settings > Appearance & Layout > Lyrics > "Lyrics sources" has a switch per source, up/down buttons for priority, "Reset order" and a "Prefer word-by-word lyrics" switch.
  - Online lookups send the title, artist, album and duration only. Nothing else leaves the device.
- **Lyrics menu**:
  - 3-dot menu on the Lyrics tab with Edit (paste LRC or plain text, cached for that song), Refetch (skips the cache), Search (LRCLIB lookup by title/artist) and Copy.
  - Switches for agent positioning, interval indicator, lyrics offset (+/- ms) and romanizing the current track.
- **Continuous lyrics text size**:
  - + / - buttons step the lyrics size from 80% to 220%, replacing the Small/Normal/Large choices. Existing values still map to 85/100/125.
- **Dual-line romanization**:
  - Romanized readings under the original line for Japanese (Hepburn), Korean (Revised Romanization) and Chinese (Pinyin with tone marks).
  - Per-track toggle in the lyrics menu, plus a global auto-romanize switch for CJK tracks in Lyrics settings.
- **Now Playing tab memory**:
  - The Song/Lyrics selection is persisted, so collapsing and reopening the sheet keeps the tab you were on.

### Fixed
- **Large queues and MediaSession**:
  - Item building and download-path lookups for big queues moved off the main thread and into one batched query, instead of per-item work on the UI thread.
  - Artwork decoded for the session is capped at 256×256, so a full-size bitmap cannot fill the Binder buffer on its own.
  - The session publishes a 100-item window around the current track to external clients (Bluetooth AVRCP, Android Auto, lockscreen) instead of the whole playlist.
  - Restoring a queue after the app process is killed keeps the full queue; it used to adopt the published 100-item window as the queue and drop the rest. The session is now seeded in 100-item chunks instead of one oversized transaction.
  - "Play next" and "Play next all" insert at the real queue position instead of the edge of the published window.
  - Queue state is saved on a 500 ms debounce rather than on every position tick.
- **Add to playlist**:
  - Removed the pre-flight network calls; the picker reads playlists from the local cache and checks duplicates locally.
  - Duplicates ask "<song> is already in <playlist>. Add anyway?" with Add / Cancel.
  - The picker closes once the optimistic cache write lands, and the snackbar reports "Added to <playlist>" (or "Added N to <playlist>").
  - The server update appends just the new ids via `songIdToAdd`, so existing playlist contents are not re-uploaded.
  - On failure the cache change is rolled back and an error message is shown.
  - A newly created playlist now refreshes its detail screen; the refresh event used to carry the name instead of the server id.
- **Lyrics reliability**:
  - One failing provider no longer aborts the rest of the chain.
  - Timeouts and HTTP errors are no longer cached as "no lyrics" for 7 days; only a real "not found" answer is.
  - TTML lines are rebuilt from the line body, so word spans no longer run together ("Lookatthestars").
  - KuGou lyric lookup and download switched to HTTPS. Its search host has no usable certificate and stays on HTTP.
  - KRC payloads are capped at 2 MB compressed and 4 MB inflated.
  - Saving the lyrics editor without changes no longer rewrites a word-synced lyric as line-only LRC.

## 1.2.0

### Added
- **Synced Lyrics Engine (LRCLIB first, metadata fallback)**:
  - Real-time line-by-line synced lyrics with active line enlargement, smooth 32-35% auto-scroll, drag-pause (3.5s auto-resume with floating "Sync" pill), instrumental gap notes ("♪"), and 3-dot intro countdowns.
  - LRCLIB integration with smart candidate matching, fuzzy title cleaning, artist splitting, duration scoring, and rate-limited non-storm lookups.
  - OpenSubsonic structured lyrics fallback (`getLyricsBySongId` with fallback to legacy `getLyrics`) and embedded local audio tags (ID3v2 USLT/SYLT, Vorbis/FLAC, MP4).
  - Room `lyrics_cache` persistence with 7-day negative caching and manual "Search again" in the Lyrics menu.
  - Comprehensive Lyrics settings in Appearance & Layout: online fetch toggle, priority selection (Online first / Song file first), text alignment (Left/Center), text size (Small/Normal/Large), auto-scroll, tap line to seek, word-by-word highlight, keep screen on, sync offset adjustment (-2000ms to +2000ms), show unsynced lyrics fallback, and "Clear lyrics cache" action.
- **Device Files in Library**:
  - Optional local device music playback integrated into the Library tab via a "View my" bottom sheet switcher with persistent state (`library_view_mode`).
  - Native MediaStore integration with live `ContentObserver` updates, Songs, Albums, Artists tabs, and local Album / Artist detail views.
  - Local album cover art resolver via MediaStore album art and `MediaMetadataRetriever`.
  - Storage settings: "Show device files" switch with 3-state permission handling (`READ_MEDIA_AUDIO` / `READ_EXTERNAL_STORAGE`) and minimum track duration filter (Off, 15s, 30s, 60s) to exclude short notification/ringtone audio clips.
  - Seamless mixed queues supporting both Navidrome server and local device tracks without scrobbling or starring local files.

### Changed
- Renamed "Dynamic Now Playing color" setting to "Dynamic Theme" in Settings > Appearance & Layout (preserving existing user preference).

### Fixed
- Device files: favourite, save-to-playlist, download and "go to album / artist" actions are no longer offered for local tracks, where they used to send a local id to the server.
- Lyrics: embedded file-tag lyrics now parse for real device files, whose `content://` streams are buffered before the format sniff.
- Lyrics: server lyric offsets are applied in milliseconds (including negative offsets) instead of being scaled by 1000.
- Lyrics: lookups are paced between requests, so skipping through tracks quickly does not hammer LRCLIB.
- Device files: revoking audio permission now flips the screen back to the permission card instead of failing a query.
- Device files: a permanently denied permission offers "Open app settings", and returning to the app picks up a newly granted permission.
- Queue restore keeps each track's local file URI, so a queue of device tracks still plays after the service is recreated.

## 1.1.3

### Fixed
- Search: the "offline - downloaded music only" hint no longer paints behind the
  search bar. It's a real layout row inside the content column, clipped to its
  bounds, and hidden when the app-wide offline banner already says it.
- Queue: swiping a song away removes exactly that song, once - a fast swipe no
  longer takes neighboring rows with it or leaves a blank gap.
- Queue restore: a paused queue survives recents-swipe and force-stop - same
  songs, same order, same position, same "Playing from", paused, shuffle/repeat
  restored, nothing plays by itself.
- Library: tabs open instantly from what is already stored and refresh quietly
  in the background (at most once every few minutes); pull-to-refresh still
  forces a full refresh. Failed refreshes keep the old list.

## 1.1.2

### Queue
- Dragging down the song list now closes the queue once the list reaches its
  first song: the sheet follows your finger from that point and closes on
  release, or springs back to fully open if you let go early. A drag that
  starts with the list already at the top closes it the same way. The list
  still scrolls first while it has somewhere to scroll, an upward drag still
  only ever scrolls the list, and a fling the list consumed never closes the
  sheet on its own.
- The list no longer stretches at its top edge: that animation was swallowing
  the drag before the sheet could see it.

### Storage
- The song cache limit now goes up to 100 GB, in sensible steps (256 MB and
  512 MB, then 1 GB steps, coarser above 10 GB). The slider's full travel is
  exactly 100 GB.
- The slider says so when the size you picked is bigger than this phone can
  hold ("Only 12 GB is free on this phone. The cache can't grow past what's
  free."). The choice is still allowed - you may be about to free space.
- Below 1 GB of free space the cache stops taking in new songs instead of
  filling the phone up. Nothing is deleted, so a song that is playing right
  now is never interrupted, and downloads are left alone.
- Sizes saved by earlier versions still load, and every size on the rail can
  now actually be picked.

### Connectivity
- Two new switches in Settings > Connectivity > MOBILE DATA, both off by
  default: "Download over mobile data" and "Auto-cache over mobile data".
  Each says that mobile data may be used and that extra data charges may
  apply.
- Turning one on applies straight away: a download that was waiting for
  Wi-Fi starts on mobile data, and one that is running on mobile data is
  interrupted and waits for Wi-Fi again. Progress is kept - it is resumed,
  never restarted and never failed.
- The download queue now says "Waiting for Wi-Fi" instead of the bare word
  "Queued" when that is why nothing is happening.
- A Wi-Fi hotspot that Android marks as metered is treated as metered, and
  mobile data is never used while roaming.

### Deliberate limitations
- Roaming is refused for downloads and caching even when mobile data is
  allowed; the app never spends data abroad.
- The free-space warning does not stop the choice, and the cache limit
  itself is not lowered automatically - only the growth is stopped.

## 1.1.1 - playlist page rework, Now Playing colours, lyrics transition, queue fixes

### Playlist page
- Header row is now shuffle / play / more, centred; the heart is gone (it
  was wired to nothing on the playlist screen, so nothing is lost). Delete
  moved into the menu with a confirmation dialog, offered only for
  user-created playlists.
- Search moved to the top bar, next to the back arrow; it stays put while
  scrolling and scrolls the cover and buttons away before the field
  appears. Results filter live; Back or clear closes it without moving the
  list.
- Sort chips replaced by one sort button (the Library's sheet, reused) with
  the same five keys and asc/desc, directly above the song list, on the
  right. An Edit pencil next to it reveals the per-row remove buttons with
  a short animation; removal still addresses the stored entry, so it is
  correct under any sort or filter.
- Downloads & storage got the same sort button + sheet + bar search.

### Now Playing
- With dynamic colour off, Now Playing uses only the static theme (no
  cover-derived tint anywhere: background, buttons, progress, queue peek,
  lyrics, mini-player expand transition) with one consistent accent. With
  it on, behaviour is unchanged except every text and icon meets contrast
  in all four combinations (Light/Dark x dynamic on/off).
- Song / Lyrics now switches with a 250-350 ms transition: the selection
  pill slides, the panels cross-fade with a short travel, the background
  colour animates instead of snapping. Playback, lyrics scroll and the
  progress bar are unaffected; 10 fast taps do not jank; the system
  animation scale is honoured (off = instant).

### Queue
- Scrolling up from the bottom of the queue scrolls the list to the top
  instead of closing the sheet; the sheet only closes once nothing is left
  to scroll, and a fling the list consumed no longer closes it. Dragging on
  the handle or header still opens and closes it.
- The highlighted row now follows the current track by its stable queue id
  (so duplicate songs and reorders are tracked correctly), including
  during a drag, and lands on the right row after a drop with no
  restart or skip.

### Deliberate limitations
- The search scroll is 350 ms and needs a header tall enough to scroll; on
  very short playlists the field still appears but the list may not move.
- A genuine downward flick shorter than the sheet's settle threshold no
  longer closes a sheet that is being dragged (the price of not closing on
  a fling the list consumed).

## 1.1.0 - gesture fixes, playlist sort & search, new icon

### Playback & queue
- Fixed the queue sheet: tapping or dragging the "Playing from" peel now opens
  and closes reliably, respects the fling velocity, and settles from the position
  you actually released at - it used to pop in, flicker on a short drag, or
  ignore a fast fling.
- Fixed the mini player: it follows your finger on both axes with a real axis
  lock and fling-aware thresholds. Drag left/right skips (left = previous,
  right = next), drag down clears the queue, drag up opens Now Playing, and the
  first/last track with repeat off springs back instead of restarting.

### Library & discovery
- New: sort and search inside a playlist - Playlist order / Title / Artist /
  Date added / Duration with an ascending/descending toggle, and a search box
  that filters that playlist's tracks by title, artist or album. Works for
  normal playlists, Favorite songs, Cached and Downloaded; the choice is
  remembered per playlist and never changes anything on the server.

### Everywhere else
- The offline banner is part of the layout now, so it no longer covers the
  screen title, and content glides down instead of being overlapped.
- The library search field animates open and closed.
- The storage sliders only offer cache sizes that actually apply, so the value
  you pick finally sticks (the song cache used to bounce back to 5 GB).
- "Standard 60 Hz" now asks for exactly 60 Hz, and "Running at X Hz" updates
  live instead of freezing at whatever it said when the screen opened.
- New app icon: the Vusic eighth note (matching the in-app mark) on black, with
  a matching splash, round icon, monochrome layer and playback-notification icon.

### Deliberate limitations
- Cache ceilings stay at the app's supported sizes (5 GB stream, 1 GB image).
- Date-added sort falls back to the server's order (tracks carry no date).
- The 60 Hz request is a public-API hint; vendor smart-refresh may override it.

## 1.0.0 - first release

Vusic is an Android music player streaming from a Navidrome server via the
Subsonic/OpenSubsonic API.

### Playback & queue
- Gapless-capable ExoPlayer with a volume-ramp crossfade, ReplayGain
  (peak-limited, never clips), per-network quality, and a smart
  prefetch/LRU stream cache so transitions have no loading gap.
- Queue with drag reorder, swipe-to-remove, shuffle with order restore,
  Save as playlist, radio from any song, undo after clear, and Now Playing
  with synced lyrics.
- Mini player with progress ring, artwork-driven dynamic colors, and
  drag-down-to-clear with Undo.

### Library & discovery
- Home (Listen again, New releases, Forgotten favorites, mixes, Explore),
  full Library (songs/albums/artists/playlists, grid/list, per-tab sort),
  Search with recent searches, artist pages, Favorites and Cached collections.
- Offline: per-collection downloads, offline browsing/playback/scrobbles
  (queued in Room and replayed with original timestamps), airplane-mode
  support with an offline banner.

### Everywhere else
- Android Auto: Home/Library/Favorites/Downloads tabs, paged browsing, voice
  search, transport + shuffle/repeat/seek from the car, favorite/star actions.
- Home screen widget (compact and large) with transport controls that work
  even with the app process dead.
- System / Dark / Light themes with live switching, artwork-tinted Now
  Playing and queue, and a 90/120 Hz refresh-rate preference (Auto/Max/60 Hz).
- Accessibility: content descriptions, 48dp targets, 1.3x font scaling
  without clipping, full TalkBack navigation of the main screens.

### Deliberate limitations
- Crossfade is a volume ramp, not a true two-player overlap.
- No sleep timer.
- Gray album covers fall back to the neutral theme (unit-tested only).