### Added

- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- A unified slider to configure the player controls auto-hide delay, including a "Never" option to keep controls visible until manually toggled.

- Enabled AMOLED Black Mode by default for dark themes.

### Fixed

- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
- Modern and TV layouts now respect the configured controls auto-hide delay setting instead of using hardcoded values.
- Fixed incorrect settings search navigation in TV layout, where results could lead to the wrong settings (Player Layout screen only).
