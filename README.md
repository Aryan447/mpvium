<div align="center">

<img src="docs/icon.png" width="128" alt="mpvium logo" />

<!-- ![mpvium](fastlane/metadata/android/en-US/images/featureGraphic.png) -->

# mpvium

**Sane defaults, pro-level control.**

An Android video player powered by [mpv](https://mpv.io/) and
[libmpv](https://github.com/mpv-player/mpv).

[![Latest release](https://img.shields.io/github/v/release/aryan447/mpvium?logo=github)](https://github.com/aryan447/mpvium/releases/latest)
[![Google Play](https://img.shields.io/badge/Google_Play-closed_testing-blue.svg?logo=googleplay)](https://mpvium.pages.dev/download/)
[![Downloads](https://img.shields.io/github/downloads/aryan447/mpvium/total?logo=github)](https://github.com/aryan447/mpvium/releases)
[![Discord](https://img.shields.io/badge/discord-join-blue.svg?logo=discord)](https://discord.gg/g72fmqU7Sw)
[![Telegram](https://img.shields.io/badge/telegram-join-blue.svg?logo=telegram)](https://t.me/mpvium)
[![Reddit](https://img.shields.io/badge/reddit-join-blue.svg?logo=reddit)](https://www.reddit.com/r/mpvium/)
[![License](https://img.shields.io/badge/license-GPL--3.0--or--later-blue.svg)](LICENSE)

</div>

## About

mpvium is a free and open-source Android frontend for mpv. It combines
mpv’s flexible playback engine with a modern Material 3 interface, convenient
media browsing, and support for local and network media.

Philosophy: sane defaults, pro-level control — opinionated for everyday
watching, fully customizable for pros. The rules behind those defaults are
written down in [DOCTRINE.md](DOCTRINE.md).

The project is actively developed. Preview builds may contain unfinished
features or bugs.

## Screenshots

<p align="center">
  <img src="docs/screenshots/mpvium-dark-default-home.jpg" width="220" alt="Home library" />
  <img src="docs/screenshots/mpvium-movie-showcase.jpg" width="220" alt="Movie details" />
  <img src="docs/screenshots/mpvium-series-detail.png" width="220" alt="Series details" />
</p>

<p align="center">
  <img src="docs/screenshots/mpvium-player.jpg" width="380" alt="Modern player" />
  <img src="docs/screenshots/mpvium-player-skip-intro.jpg" width="380" alt="Player with Next episode countdown" />
</p>

<p align="center">
  <img src="docs/screenshots/mpvium-tv-home.png" width="380" alt="Android TV Home" />
  <img src="docs/screenshots/mpvium-tv-movie-showcase.png" width="380" alt="Android TV Movie Details" />
</p>

<p align="center">
  <img src="docs/screenshots/mpvium-tv-player.png" width="380" alt="Android TV Player" />
  <img src="docs/screenshots/mpvium-tv-chapters.png" width="380" alt="Android TV Jump to Chapter" />
</p>

<p align="center">
  <a href="docs/screenshots/">More screenshots</a> · Sample media courtesy of the Blender Foundation (CC BY) · Play Store set in <code>fastlane/metadata/android/en-US/images/phoneScreenshots/</code> (and <code>tvScreenshots/</code>)
</p>

## Features

- Hardware-accelerated, high-quality video playback through libmpv
- Full Android TV and Google TV support with Leanback launcher banner, 10-foot D-Pad remote navigation, and landscape-optimized playback controls
- Material 3 interface with light and dark themes
- Picture-in-picture and background playback
- Gesture controls, zoom, and screen orientation controls
- One-tap intro and recap skipping with a countdown chip and offline cache
- Chapters, playlists, playback history, and resume support
- External subtitles and audio tracks
- Local media browsing with folder and tree views
- Network playback through SMB, FTP, and WebDAV
- Custom mpv configuration, scripts, and advanced playback options
- Media information and metadata caching
- No advertisements and no unnecessary permissions

## Download

Download the latest APK from the
[GitHub Releases](https://github.com/aryan447/mpvium/releases) page, or join
[Google Play closed testing](https://mpvium.pages.dev/download/).

The repository may provide several APKs for different CPU architectures:

| APK | Devices |
| --- | --- |
| `universal` | Most devices, Android TV, and Google TV; larger download |
| `arm64-v8a` | Modern 64-bit ARM devices (phones, tablets, Android TV) |
| `armeabi-v7a` | Older 32-bit ARM devices (older phones and TV sticks) |
| `x86` | 32-bit Intel/AMD devices |
| `x86_64` | 64-bit Intel/AMD devices |

Preview builds are intended for testing and may be available through the
project’s [preview releases](https://github.com/aryan447/mpvium/releases).

## Build from source

### Requirements

- JDK 17
- Android SDK with compile SDK 36
- Git

The project uses Kotlin, Jetpack Compose, Material 3, Room, Koin, and native
components for media playback. Dependencies are resolved by Gradle and some
are hosted on JitPack.

Builds are normally performed by GitHub Actions. If you build locally, the
Gradle wrapper may download the required Gradle distribution and dependencies.

```bash
bash ./gradlew assembleStandardDebug
```

Useful build variants include:

```bash
bash ./gradlew assembleStandardRelease
bash ./gradlew assembleStandardPreview
```

The generated APKs are written to `app/build/outputs/apk/`.

## Flavors

- `standard` — full-featured build with update support

## Contributing

Bug reports, feature requests, and pull requests are welcome. Please read
[CONTRIBUTING.md](CONTRIBUTING.md), our [Code of Conduct](CODE_OF_CONDUCT.md),
and [SECURITY.md](SECURITY.md) first. Join our [Discord server](https://discord.gg/g72fmqU7Sw),
[Telegram community](https://t.me/mpvium), or [subreddit](https://www.reddit.com/r/mpvium/)
for tester discussion, preview builds, and help.

- [Contributing guide](CONTRIBUTING.md)
- [Report a bug](https://github.com/aryan447/mpvium/issues/new?template=bug_report.md)
- [Request a feature](https://github.com/aryan447/mpvium/issues/new?template=feature_request.md)
- [Browse the source code](https://github.com/aryan447/mpvium)
- [Changelog](CHANGELOG.md)

Good first contributions: tablet / large-screen polish, performance +
battery measurements, player UX fixes, SMB / FTP / WebDAV fixes, docs.

## Support

mpvium is free, open source, and has no ads. If it has been useful to you, you can support its development on the [support page](https://mpvium.pages.dev/support) or via [Buy Me a Coffee](https://buymeacoffee.com/aryan4477) — and if you can’t, leaving a star on GitHub means just as much.

## License

mpvium as a whole is distributed under the [GNU General Public License v3.0 or later](LICENSE).
It links GPL components (mpv, mpv-android, FFmpeg); see [NOTICE](NOTICE) for full attribution.
