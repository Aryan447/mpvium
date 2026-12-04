## Unreleased

<!-- Scratch pad. One short line per user-facing change while you work.
     At release time these are rewritten into the announcement style used in
     CHANGELOG.md — see AGENTS.md → "What's New". -->

### Added
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- Added a 3-way Controls backdrop option (Blur, Vignette, Off, defaulting to Blur) with progressive blur behind player controls on Android 13+.

- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.

### Changed
- Updated show and movie detail screens on phones to extend the Titles poster via a shared-element transition, hide the redundant inner title when a poster is available, and use progressive blur at the bottom edge on Android 13+.

- Redesigned the in-player Subtitles, Audio Tracks, Chapters, Decoder, and More menus with Material 3 Expressive sheets, grouped cards, tonal action buttons, and animated selection states.

### Fixed

- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
