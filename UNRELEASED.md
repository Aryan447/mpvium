### Added

- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- A unified slider to configure the player controls auto-hide delay, including a "Never" option to keep controls visible until manually toggled.
- Added an optional Precise volume setting (off by default) under Player → Gestures so touch gestures can adjust volume in 1% steps while hardware volume buttons keep using system volume steps.

### Changed

- Enabled AMOLED Black Mode by default for dark themes.

### Fixed

- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
- Modern and TV layouts now respect the configured controls auto-hide delay setting instead of using hardcoded values.
- Fixed incorrect settings search navigation in TV layout, where results could lead to the wrong settings (Player Layout screen only).
## Added
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- Added a 3-way Controls backdrop option (Blur, Vignette, Off, defaulting to Blur) with progressive blur behind player controls on Android 13+.
