<div align="center">

<img src="./docs/banner.png" width="100%" alt="eXMusic app banner showing Quick Picks, fullscreen word-synced lyrics, and the Material 3 player" />

<br /><br />

[![Latest release](https://img.shields.io/github/v/release/exilonium/eXMusic?style=for-the-badge&labelColor=0d1117)](https://github.com/exilonium/eXMusic/releases/latest)
[![Downloads](https://img.shields.io/github/downloads/exilonium/eXMusic/total?style=for-the-badge&labelColor=0d1117)](https://github.com/exilonium/eXMusic/releases)
[![Build](https://img.shields.io/github/actions/workflow/status/exilonium/eXMusic/build.yml?branch=main&style=for-the-badge&label=build&labelColor=0d1117)](https://github.com/exilonium/eXMusic/actions/workflows/build.yml)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white&labelColor=0d1117)](https://developer.android.com/about/versions/nougat)
[![License](https://img.shields.io/github/license/exilonium/eXMusic?style=for-the-badge&labelColor=0d1117)](LICENSE)

<br />

<a href="https://github.com/exilonium/eXMusic/releases/latest/download/app-arm64-release.apk"><img src="https://img.shields.io/badge/Download_APK-arm64-3DDC84?style=for-the-badge&logo=android&logoColor=white" alt="Download eXMusic arm64 APK" /></a>
<a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/exilonium/eXMusic/"><img src="https://img.shields.io/badge/Add_to-Obtainium-8E44AD?style=for-the-badge" alt="Add eXMusic to Obtainium" /></a>
<a href="https://github.com/exilonium/eXMusic/releases/latest"><img src="https://img.shields.io/badge/All_Releases-GitHub-181717?style=for-the-badge&logo=github&logoColor=white" alt="All releases on GitHub" /></a>

<br />

[**Features**](#features) · [**What's different**](#whats-different-from-vitune) · [**Screenshots**](#screenshots) · [**Install**](#install) · [**FAQ**](#faq) · [**Building**](#building)

</div>

> [!IMPORTANT]
> eXMusic is an independent open-source project and is not affiliated with, funded by, or associated with YouTube or Google LLC.

---

## Features

<table>
  <tr>
    <td width="50%" valign="top">

#### Playback and audio

- Ad-free songs, albums, artists, and playlists from YouTube Music
- Offline track cache with a configurable size limit, background pre-caching, and swipe to remove
- Crossfade between tracks, volume normalization, skip silence, speed, and pitch controls
- Background playback, sleep timer, PiP, Android Auto, Android TV, and slide-to-seek miniplayer
- SponsorBlock skips non-music segments automatically
- Automatic fallback across multiple YouTube clients, a built-in cipher solver, and `yt-dlp` if a track fails to play

    </td>
    <td width="50%" valign="top">

#### Discovery, lyrics, and library

- Quick Picks and Speed Dial home feed with pull-to-refresh, charts, and moods
- Live search suggestions grouped by songs, albums, artists, and playlists
- Word-by-word, line-synced, and plain lyrics from 12 sources with a manual picker and timing offset
- Fullscreen lyrics with duet alignment, background vocals, and lockable controls
- Local audio playback, local playlists, Piped sync, scheduled backups, and YouTube or CSV import
- Opens YouTube and YouTube Music links directly

    </td>
  </tr>

</table>

---

## What's different from ViTune

Relative to [ViTune](https://github.com/bartoostveen/ViTune): (trust me it more than the list below :p)

- Crossfade between tracks and more configurable stream fallbacks (multiple YouTube clients, cipher solver, and existing `yt-dlp`)
- Aurora player mode, glass queue sheet, Material 3 menus, and new app icons
- Word-by-word lyrics from 12 sources with tap-to-seek, duet alignment, backing vocals, blur, offset dial, and dedicated lyrics settings
- Swipe actions with undo, hold-and-slide miniplayer seek, drag ticks, and a global haptics toggle
- Unified Quick Picks, Speed Dial, mood chips, charts, pull-to-refresh, and rotating favorites
- Shared search bar with live playable suggestions and an All tab
- Date-grouped history, shuffle on Songs, monthly listeners on artists, and copy title on long press
- Sharper album art, manual cover refetch, clear cache button, and swipe to remove cached tracks
- Scheduled automatic backups, CSV playlist import, and an in-app APK updater
- Lower background battery use and faster playback recovery

---

## Screenshots

<div align="center">

<table>
  <tr>
    <td align="center"><img src="./docs/screenshots/player-lyrics.png" width="200" alt="Player with aurora background and synced lyrics" /><br /><sub>Player and lyrics</sub></td>
    <td align="center"><img src="./docs/screenshots/queue.png" width="200" alt="Playback queue" /><br /><sub>Queue</sub></td>
    <td align="center"><img src="./docs/screenshots/search-results.png" width="200" alt="Search results grouped by type" /><br /><sub>Search results</sub></td>
    <td align="center"><img src="./docs/screenshots/settings.png" width="200" alt="Player settings" /><br /><sub>Settings</sub></td>
  </tr>
</table>

<details>
<summary>More screenshots</summary>
<br />
<table>
  <tr>
    <td align="center"><img src="./docs/screenshots/home.png" width="180" alt="Home feed with quick picks and speed dial" /><br /><sub>Home feed</sub></td>
    <td align="center"><img src="./docs/screenshots/lyrics-fullscreen.png" width="180" alt="Fullscreen word-synced lyrics" /><br /><sub>Fullscreen lyrics</sub></td>
    <td align="center"><img src="./docs/screenshots/player-modern.png" width="180" alt="Modern player layout" /><br /><sub>Modern layout</sub></td>
    <td align="center"><img src="./docs/screenshots/search-suggestions.png" width="180" alt="Search suggestions while typing" /><br /><sub>Instant search</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="./docs/screenshots/swipe-play-next.png" width="180" alt="Swipe right to play next" /><br /><sub>Swipe: play next</sub></td>
    <td align="center"><img src="./docs/screenshots/swipe-left-enqueue.png" width="180" alt="Swipe left to enqueue" /><br /><sub>Swipe: enqueue</sub></td>
    <td align="center"><img src="./docs/screenshots/swipe-left-extreme-delete.png" width="180" alt="Deep swipe left to remove or hide" /><br /><sub>Swipe: remove or hide</sub></td>
    <td align="center"><img src="./docs/screenshots/undo-snack-bar.png" width="180" alt="Undo snackbar after removing a song" /><br /><sub>Undo snackbar</sub></td>
  </tr>
</table>
</details>

</div>

---

## Install

Requires Android 7.0+. Most phones should grab [`app-arm64-release.apk`](https://github.com/exilonium/eXMusic/releases/latest/download/app-arm64-release.apk). Use [`app-x64-release.apk`](https://github.com/exilonium/eXMusic/releases/latest/download/app-x64-release.apk) for emulators and Chromebooks, or [`app-universal-release.apk`](https://github.com/exilonium/eXMusic/releases/latest/download/app-universal-release.apk) if you are not sure.

You can check for updates inside the app or track releases with [Obtainium](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/exilonium/eXMusic/).

---

## FAQ

<details>
<summary>Is eXMusic free and ad-free?</summary>
Yes. It is free, open-source under GPL-3.0, and plays music without ads or a subscription.
</details>

<details>
<summary>Do I need to sign in with a Google account?</summary>
No. It works without an account. You can link a <a href="https://github.com/TeamPiped/Piped">Piped</a> account if you want playlist sync.
</details>

<details>
<summary>Can I import playlists from Spotify or other services?</summary>
Yes. Export your playlist as a CSV with a tool like Exportify or TuneMyMusic, then open <b>Settings</b>, go to <b>Sync</b>, and choose <b>Import from CSV</b>. You can also import public YouTube playlists by URL.
</details>

<details>
<summary>Does it work offline and with Android Auto?</summary>
Yes. The app caches played tracks for offline playback with a configurable size limit and background pre-caching. It also works with Android Auto and plays audio files from your device.
</details>

---

## Building

<details>
<summary>Toolchain, Gradle commands, and signing</summary>

Needs JDK 25, Android SDK (API 37), NDK `29.0.14206865`, CMake `4.1.2`, and Python `3.14`/`3.15` (for bundled `yt-dlp` and QuickJS), or enter the Nix shell with `nix develop`.

```sh
./gradlew :app:assembleDebug          # arm64, x64 & universal APKs in app/build/outputs/apk/
./gradlew :app:assembleArm64Debug     # arm64 only
./gradlew :app:compileX64DebugKotlin  # typecheck only
./gradlew :app:detekt                 # static analysis (build/reports/detekt/)
```

Release builds read signing config from `keystore.properties` or `ANDROID_KEYSTORE` env vars and output `arm64`, `x64`, and `universal` APKs under `app/build/outputs/apk/<flavor>/release/`.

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
| [Metrolist](https://github.com/MetrolistGroup/Metrolist) | Stream resolution and quick picks |
| [YouTube-Internal-Clients](https://github.com/zerodytrash/YouTube-Internal-Clients) | Client endpoint reference |
| [ionicons](https://github.com/ionic-team/ionicons) | Icon set |

---

## License

[GPL-3.0](LICENSE). Derivative works must stay GPL-3.0 and ship their source. All third-party trademarks belong to their respective owners.
