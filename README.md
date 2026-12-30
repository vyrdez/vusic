<div align="center">

<img src="assets/vusic-icon.svg" width="84" alt="Vusic app icon">

# Vusic

**A personal Android music player for [Navidrome](https://www.navidrome.org/), OpenSubsonic, [Jellyfin](https://jellyfin.org/), and Google Drive.**

Written in Kotlin with Jetpack Compose and Material 3 — multi-server profiles, cross-server local playlists, real-time synced lyrics, and artwork-tinted dynamic themes.

[![Latest Release](https://img.shields.io/github/v/release/vyrdez/vusic?style=flat-square&label=Release)](https://github.com/vyrdez/vusic/releases)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white)](#requirements)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](#architecture)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue?style=flat-square)](LICENSE)

[Screenshots](#screenshots) • [Features](#what-it-does) • [Install](#installing-a-release) • [Build](#building-from-source) • [Architecture](#architecture)

</div>

---

## Screenshots

| | |
|:---:|:---:|
| <img src="assets/gallery/01-home-screen.png" alt="Home Screen — Speed dial, mixes, and your library"><br>**Home Screen** — Speed dial, mixes & quick picks | <img src="assets/gallery/02-auto-fetch-lyrics.png" alt="Auto-fetch lyrics — Synced line by line across nine providers"><br>**Synced Lyrics** — 9 providers with drag-to-reorder priority |
| <img src="assets/gallery/05-multiple-backends.png" alt="Multiple backends — Navidrome, OpenSubsonic, Jellyfin, and Google Drive"><br>**Multiple Backends** — Navidrome, OpenSubsonic, Jellyfin & Google Drive | <img src="assets/gallery/03-radio-playback.png" alt="Radio playback — Tap once, a balanced queue builds itself"><br>**Radio Playback** — Quota-balanced queue & anti-clumping mixer |
| <img src="assets/gallery/04-auto-cache.png" alt="Auto cache — Instant playback with smart offline storage"><br>**Auto Cache & Offline** — Smart caching & background downloads | <img src="assets/gallery/06-dynamic-themes.png" alt="Dynamic themes — Color pulled straight from your album art"><br>**Dynamic Themes** — Artwork-tinted Material 3 (Dark, Light & Blur) |

---

## What it does

Vusic streams and caches music from one or more self-hosted Navidrome or
OpenSubsonic servers, with optional support for browsing and playing local device music files. The queue is
gapless-capable ExoPlayer with a volume-ramp crossfade, ReplayGain (peak-limited,
never clips), per-network quality for mobile and Wi-Fi, and a smart prefetch cache
so transitions have no loading gap. There's a full-screen Now Playing with
real-time synced lyrics across a deduplicated 9-provider roster (`Local data`, `BetterLyrics`, `Unison`, `BiniLyrics`, `Lyprio`, `lrc.red`, `Musixmatch`, `LRCLIB`, `KuGou`) with full-screen drag-to-reorder `Lyrics sources` (defunct Paxsenix removed),
a mini player you can drag to skip, clear, or open Now Playing,
and a queue sheet with drag-reorder, swipe-to-remove, shuffle with order
restore, save-as-playlist, quota-balanced anti-clumping radio (25/40/25/10 tier mix with collaborator-aware spacing across Navidrome, OpenSubsonic, Jellyfin, Google Drive, and Offline), and undo after clearing.

The library has Home (Listen again, New releases, Forgotten favorites, genre
chips, mixes), Library tabs (playlists, downloads, albums, artists, songs) with
per-tab sort and grid/list layouts, search with recent searches, artist and
album pages, Favorites, a Cached collection, and an optional Device Files mode
with Songs, Albums and Artists tabs for local music. You can download songs or whole
albums for offline playback together with their cover art (stored persistently and loaded offline-first
with reference-counted pruning), configure simultaneous downloads (1–5), clear the download queue in one batch,
and rely on automatic resume over HTTP Range after connection drops. Offline scrobbles and stars are queued and
replayed with their original timestamps when you reconnect.

It also ships an Android Auto service (Home, Library, Favorites, Downloads
tabs, voice search, transport + shuffle/repeat/seek), a compact and large home
screen widget with transport controls that survive the app process being killed,
an app-wide artwork-tinted Material 3 Dynamic Theme V2, configurable background styles (Default, Gradient, Blur) for the mini player, player and queue, System/Dark/Light themes with live
switching, and an in-app GitHub Releases updater with a mini notification banner,
toggleable auto-check, and opt-in auto-download on Wi-Fi.

### Lyrics & Privacy

When online lyrics sources (`BetterLyrics`, `Unison`, `BiniLyrics`, `Lyprio`, `lrc.red`, `Musixmatch`, `LRCLIB`, `KuGou`) are enabled, Vusic queries
the enabled providers sequentially (configurable via full-screen drag-to-reorder `Lyrics sources`) for synced lyrics using smart bilingual title and artist variants
with duration-first matching (±3 s). A single global "Romanize lyrics" setting provides on-device
word-spaced Hepburn transliteration for Japanese (via Kuromoji IPADIC morphological analysis with word-joining rules)
without macrons, plus Revised Romanization for Korean and Pinyin for Chinese.
Lyrics are displayed with clean whole-line highlighting, bold typography, an adjustable line gap (50–200%),
distance-based opacity falloff, and a smooth continuous scroll engine that stays perfectly in sync when switching tabs. A lookup sends only the song's title, artist, album name,
and duration. Your server URL, username, internal song IDs, and local file paths are never sent.
As with any HTTP request, external providers see the IP address the request originates from.
Negative lookups are cached locally with expiry, and online lookups are skipped entirely in Offline
mode or when all online providers are disabled. KuGou is an unofficial service marked in settings.

Accessibility was built in from the start: content descriptions, 48dp touch
targets, text that scales to 1.3x without clipping, full TalkBack navigation on
the main screens.

## Requirements

- Android 8.0 (API 26) or newer.
- One or more Navidrome or OpenSubsonic-compatible servers reachable from the
  device (or use **Device files only** for local music).
- Server account credentials, stored per profile in Android's
  `EncryptedSharedPreferences` with per-host TLS trust controls.

## Installing a release

1. Download `Vusic-<version>-arm64-v8a.apk` from the
   [Releases page](https://github.com/vyrdez/vusic/releases) (the phone build;
   `Vusic-<version>-x86_64.apk` is for emulators only).
2. Allow installs from your browser or file manager: **Settings → Apps →
   Special app access → Install unknown apps**.
3. Install the APK and open Vusic, then enter your server URL, username and
   password. Turn on *Allow self-signed certificates* if your server uses one.

Every release ships a `.sha256` file next to the APK. To verify a download:

```powershell
Get-FileHash .\Vusic-<version>-arm64-v8a.apk -Algorithm SHA256
```

Official releases are signed with a certificate whose SHA-256 fingerprint is:

```
33:99:ED:FC:E8:D6:82:E4:B1:99:D8:0A:A2:6D:6B:09:2B:78:EF:BE:C9:29:77:F9:49:1F:27:97:BD:CC:66:2C
```

Check it with `apksigner verify --print-certs` if you want to be sure the APK
came from this project.

## Building from source

Prerequisites: **JDK 17**, Android SDK with **platform 34**, **build-tools 34.0.0**
and **platform-tools**. Point `sdk.dir` at your SDK in `local.properties` (Android
Studio writes this for you), or set `ANDROID_HOME`.

```bash
git clone https://github.com/vyrdez/vusic.git
cd vusic
./gradlew assembleDebug          # macOS / Linux
gradlew.bat assembleDebug        # Windows
```

The debug APK is written per ABI to
`app/build/outputs/apk/debug/app-<abi>-debug.apk` — install
`app-x86_64-debug.apk` on an emulator or `app-arm64-v8a-debug.apk` on a phone.

Other useful tasks:

```bash
./gradlew testDebugUnitTest      # unit tests
./gradlew lint                   # Android Lint
./gradlew assembleRelease        # R8-minified release build (see signing)
./gradlew clean
```

CI runs `assembleDebug`, `testDebugUnitTest` and `lint` on every push and pull
request to `main`.

### Release signing is local only

The release keystore is **not** in this repository and never will be. Android
ties app updates to the signing certificate, so the project key is kept outside
version control with a private backup.

`./gradlew assembleRelease` works without any signing material and produces an
*unsigned* APK. To sign your own build, create your own key — do not reuse
anyone else's:

```bash
keytool -genkeypair -v \
  -keystore keystore/vusic-release.jks \
  -alias vusic -keyalg RSA -keysize 4096 -validity 10950
```

Then copy `keystore.properties.example` to `keystore/keystore.properties` and
fill in your own passwords:

```properties
storePassword=your-store-password
keyAlias=vusic
keyPassword=your-key-password
```

Both `keystore/` and `*.jks` are gitignored. Back your key up somewhere safe.

## Architecture

Two Gradle modules: `app` (the whole application) and `baselineprofile` (a
hand-written Baseline Profile packaged into the release APK).

Inside `app/src/main/java/com/feishin/mobile`:

| Package | Responsibility |
| --- | --- |
| `core/common` | Pure helpers: URL building, auth tokens, replay-gain math, row layout, lyrics cache. |
| `core/network` | Stream/cover-art URL providers and request signing. |
| `core/ui` | Framework-free UI logic: contrast math, dark-tone spec, and Now Playing colour palettes. |
| `data/remote` | Retrofit `SubsonicApi` and DTOs, the redacting HTTP logger. |
| `data/network` | OkHttp setup, TLS trust for self-signed servers, host rewriting. |
| `data/db` | Room database for offline scrobbles, stars and download bookkeeping. |
| `data/auth` | Credential store (`EncryptedSharedPreferences`) and session state. |
| `data/cache`, `data/download` | Media3 caches and the WorkManager download pipeline. |
| `data/settings`, `data/favorites`, `data/queue` | DataStore-backed settings, favourites, queue persistence. |
| `data/repo`, `data/mapper` | Repositories and DTO → domain mapping. |
| `domain/model`, `domain/repo` | Platform-independent models and repository interfaces. |
| `di` | Hilt modules wiring the graph. |
| `playback` | `PlayerService` (Media3 `MediaLibraryService`), `PlayerManager`, prefetch, audio focus. |
| `ui/` | Compose screens: `home`, `library`, `player`, `search`, `detail`, `settings`, `login`, `offline`, plus `components`, `theme`, `navigation`. |
| `widget` | Glance home-screen widget and its action receiver. |

A few choices worth calling out:

- **One player.** A single Media3 `PlayerService` is the only playback engine.
  The queue, the mini player, the widget, Android Auto and the notification all
  talk to the same `MediaSession`, so they can never disagree.
- **Plain coroutines + StateFlow**, no third-party DI/architecture framework
  beyond Hilt.
- **DataStore** for settings, **Room** for the offline scrobble/star queue and
  download bookkeeping, **EncryptedSharedPreferences** for credentials.
- **Build-time release hardening**: R8 with explicit keep rules for Retrofit,
  kotlinx.serialization, Hilt, Room, Media3, WorkManager, Coil and Glance; a
  packaged Baseline Profile; ABI splits (`arm64-v8a` for phones, `x86_64` for
  emulators); English-only resources; all HTTP logging compiled out of release
  builds.

## Settings overview

Settings is a single list of six sub-screens:

- **Server & Account** — multi-profile server management (Navidrome, OpenSubsonic, Jellyfin, Google Drive), two-stage auto-fallback with 30 s circuit-breaker cooldown, change-server and logout (with a choice of whether downloads are kept).
- **Appearance & Layout** — theme (System/Dark/Light, live), Dynamic Now Playing
  colour, `"Hide mini-player in Settings"` toggle, lyrics display & sources, per-tab grid/list layout, per-tab sort order.
- **Sound & Playback** — bitrate and format per network, crossfade, ReplayGain,
  gapless, headphone/volume/focus behaviour, playback cache size, mix & radio length.
- **Connectivity** — allow self-signed certificates, test connection, mobile
  data toggles for downloads and auto-caching.
- **Storage** — disk usage, download queue and concurrency, song-cache size,
  download limits, clear-cache actions.
- **About** — version and build number.

## Limitations

These are deliberate, not oversights:

- **Crossfade is a volume ramp**, not a true two-player overlap. A second
  ExoPlayer would put gapless playback, scrobble timing and queue edits at risk,
  so the ramp is the safe version that ships.
- **ReplayGain is peak-limited** — gain is applied as a volume scale that never
  boosts above unity, so it cannot clip.
- **Gapless is a build-time ExoPlayer property.** The toggle is persisted and
  applied when the player is constructed, not switched live.
- **No sleep timer.** Crossfade, buffer settings and cache tuning already change
  the sound; a timer that pauses at a fixed offset tends to land badly with
  variable bitrate, so it was left out.
- **Android Auto** browse art may not render in the head unit when your server
  uses a self-signed certificate, because the car's own image loader cannot use
  the app's trust settings.
- **Cleartext HTTP** is permitted by the manifest so LAN servers work; there is
  no per-server enforcement at runtime.
- **English only.** Resources are packaged for `en` alone.

## Acknowledgements

- Inspired by the open-source [Feishin](https://github.com/Feishin) project. No
  source code was copied from it — Vusic is an independent implementation, and
  the repository contains no third-party copyright headers or license notices.
- Built on the [Subsonic](https://subsonic.org/) / OpenSubsonic API
  specification, a public HTTP API implemented by Navidrome and many other
  servers.
- The application id `com.feishin.mobile` was chosen early in development and is
  retained so existing installs keep receiving updates.

## Disclaimer

Vusic is a personal, unofficial project. It is not affiliated with, endorsed by
or supported by the Navidrome or Subsonic projects, or by the Feishin project.
Use it at your own risk; there is no warranty of any kind. Your music, your
server, your data.

## License

GPL-3.0-only. See [LICENSE](LICENSE).