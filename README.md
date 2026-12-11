<div align="center">

<img src="./app/src/main/ic_launcher-playstore.png" width="128" height="128" alt="eXMusic icon" />

# eXMusic

### A Sleek, no-BS Android music streaming app

[![Latest release](https://img.shields.io/github/v/release/exilonium/eXMusic?style=for-the-badge&labelColor=0d1117)](https://github.com/exilonium/eXMusic/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/exilonium/eXMusic/total?style=for-the-badge&labelColor=0d1117)](https://github.com/exilonium/eXMusic/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/exilonium/eXMusic/build.yml?branch=main&style=for-the-badge&label=build&labelColor=0d1117)](https://github.com/exilonium/eXMusic/actions/workflows/build.yml)
[![License](https://img.shields.io/github/license/exilonium/eXMusic?style=for-the-badge&labelColor=0d1117)](LICENSE)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0d1117)](https://developer.android.com/about/versions/nougat)

[**Screenshots**](#screenshots) · [**Install**](#install) · [**Features**](#features) · [**What's Changed**](#what-this-fork-changes) · [**Building**](#building) · [**Acknowledgments**](#acknowledgments)

</div>

> [!IMPORTANT]
> eXMusic is an independent open-source project and is not affiliated with, funded by, or associated with YouTube or Google LLC.

---

## Screenshots

<div align="center">

<table>
  <tr>
    <td align="center"><img src="./docs/screenshots/home.png" width="200" alt="Home feed with quick picks and speed dial" /><br /><sub>Home feed</sub></td>
    <td align="center"><img src="./docs/screenshots/player-lyrics.png" width="200" alt="Player with aurora background and synced lyrics" /><br /><sub>Player &amp; synced lyrics</sub></td>
    <td align="center"><img src="./docs/screenshots/lyrics-fullscreen.png" width="200" alt="Fullscreen word-synced lyrics" /><br /><sub>Fullscreen lyrics</sub></td>
    <td align="center"><img src="./docs/screenshots/queue.png" width="200" alt="Playback queue" /><br /><sub>Queue</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="./docs/screenshots/player-modern.png" width="200" alt="Modern player layout" /><br /><sub>Modern layout</sub></td>
    <td align="center"><img src="./docs/screenshots/search-suggestions.png" width="200" alt="Search suggestions while typing" /><br /><sub>Instant search</sub></td>
    <td align="center"><img src="./docs/screenshots/search-results.png" width="200" alt="Search results grouped by type" /><br /><sub>Search results</sub></td>
    <td align="center"><img src="./docs/screenshots/settings.png" width="200" alt="Player settings" /><br /><sub>Settings</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="./docs/screenshots/swipe-play-next.png" width="200" alt="Swipe right to play next" /><br /><sub>Swipe: play next</sub></td>
    <td align="center"><img src="./docs/screenshots/swipe-left-enqueue.png" width="200" alt="Swipe left to enqueue" /><br /><sub>Swipe: enqueue</sub></td>
    <td align="center"><img src="./docs/screenshots/swipe-left-extreme-delete.png" width="200" alt="Deep swipe left to remove or hide" /><br /><sub>Swipe: remove / hide</sub></td>
    <td align="center"><img src="./docs/screenshots/undo-snack-bar.png" width="200" alt="Undo snackbar after removing a song" /><br /><sub>Undo snackbar</sub></td>
  </tr>
</table>

</div>

---

## Install

<a href="https://github.com/exilonium/eXMusic/releases/latest"><img src="https://img.shields.io/badge/Download_APK-GitHub_Releases-181717?style=for-the-badge&logo=github&logoColor=white" alt="Download APK from GitHub Releases" /></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/exilonium/eXMusic/"><img src="https://img.shields.io/badge/Add_to-Obtainium-8E44AD?style=for-the-badge" alt="Add to Obtainium" /></a>

---

## Features

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback & Audio

- Ad-free songs, albums, artists, and playlists from YouTube Music
- Offline track cache with a configurable size limit and background pre-caching
- Crossfade, volume normalization, skip silence, speed, and pitch
- Background playback, sleep timer, Android Auto, and slide-to-seek miniplayer
- SponsorBlock segment skipping with timeline markers
- Automatic stream fallback for reliable playback

    </td>
    <td width="50%" valign="top">

#### Discovery, Lyrics & Library

- Quick Picks and Speed Dial home feed with pull-to-refresh, charts, and moods
- Live search suggestions grouped by songs, albums, artists, and playlists
- Word-by-word, line-synced, and plain lyrics from multiple sources with manual picker and timing offset
- Fullscreen lyrics view with duet alignment, background vocals, and lockable controls
- Local playlists, swipe actions with undo, and YouTube / CSV import
- Opens YouTube and YouTube Music links directly

    </td>
  </tr>

</table>

---

## What this fork changes

Relative to [ViTune](https://github.com/bartoostveen/ViTune):

- Aurora player with an album-art gradient behind frosted controls and a glass queue sheet
- Unified Quick Picks, Speed Dial, and home shelves fetched directly from YouTube
- Rebuilt search with a shared bar across tabs, playable suggestions, and an "All" results tab
- Fullscreen and inline word-by-word lyrics (LyricsPlus, lrc.red, BetterLyrics/Unison, LRCLIB, KuGou) with dual-singer alignment, background vocals, gap loader, offset dial, and multi-mode picker
- Material 3 expressive motion, wavy seekbar and buffering indicators, swipe actions, and global haptics
- Fixed `yt3.googleusercontent.com` and `i.ytimg.com` artwork scaling, cropping, and cache keys, plus manual thumbnail refetch
- Stream fallback across YouTube clients, `:zemer-cipher`, and bundled `yt-dlp`
- RFC 4180 CSV playlist import and verified in-app APK update checks
- Off-main-thread palette extraction, no periodic service wakeups, and a themed launcher icon

---

## Building

<details>
<summary>Toolchain, Gradle commands, and signing</summary>

Needs JDK 25, Android SDK (API 37), NDK `29.0.14206865`, CMake `4.1.2`, and Python `3.15` (for bundled `yt-dlp` and QuickJS), or enter the Nix shell with `nix develop`.

```sh
./gradlew :app:assembleDebug          # arm64 + x64 APKs in app/build/outputs/apk/
./gradlew :app:assembleArm64Debug     # arm64 only
./gradlew :app:compileX64DebugKotlin  # typecheck only
./gradlew :app:detekt                 # static analysis (build/reports/detekt/)
```

Release builds read signing config from `keystore.properties` or `ANDROID_KEYSTORE` env vars. There is no universal APK so per-ABI version codes stay ordered cleanly.

</details>

<details>
<summary>Project layout</summary>

| Path | Role |
| --- | --- |
| `app/` | Android app: screens, playback service, Room database |
| `app/src/main/python`, `app/src/main/cpp` | Bundled `yt-dlp` and QuickJS binary |
| `core/data` | Shared models and enums |
| `core/ui` | Palettes, typography, dimensions, shared widgets |
| `core/material-compat` | Material 3 theme bridge |
| `compose/` | Routing, persistence, preferences, drag-to-reorder |
| `providers/innertube` | YouTube Music client and playback fallbacks |
| `providers/lrclib`, `providers/kugou` | Lyrics sources |
| `providers/sponsorblock`, `providers/piped` | SponsorBlock and Piped integration |
| `providers/github` | In-app release update checks |
| `zemer-cipher` | YouTube signature and `n`-parameter cipher |
| `ktor-client-brotli` | Brotli decoding for Ktor |

</details>

---

## Acknowledgments

| Project | Contribution |
| --- | --- |
| [ViTune](https://github.com/bartoostveen/ViTune) & [ViMusic](https://github.com/vfsfitvnm/ViMusic) | Upstream base |
| [ZiMusic](https://github.com/Jigen-Ohtsusuki/ZiMusic) | Aurora background concept |
| [Metrolist](https://github.com/MetrolistGroup/Metrolist) | Stream resolution & quick picks |
| [YouTube-Internal-Clients](https://github.com/zerodytrash/YouTube-Internal-Clients) | Client endpoint reference |
| [ionicons](https://github.com/ionic-team/ionicons) | Icon set |

---

## License

[GPL-3.0](LICENSE). Derivative works must stay GPL-3.0 and ship their source. All third-party trademarks belong to their respective owners.
