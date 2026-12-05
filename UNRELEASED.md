### Added

- Automatically lift subtitles above the seekbar and playback controls when the player UI is visible, and smoothly restore their configured position when the UI hides.

### Changed

- Enabled AMOLED Black Mode by default for dark themes.

### Fixed

- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
## Added
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
