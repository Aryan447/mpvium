### Added

- Added Android Media3 (ExoPlayer) native playback support for hardware Dolby Vision, with an Auto mode in Settings → Decoder → Playback Engine and an in-player engine switcher in the Decoder sheet.
- YouTube playlist links now load every video into the player queue, so next, previous, shuffle, and repeat work across the playlist.
- Added an optional Support link in About that opens the website's support page.
- Added four keyless subtitle sources — SubtitleCat, Moviesubtitles.org, Tvsubtitles, and MySubs — to online subtitle search, with a Keyless Sources filter in Settings → Subtitles.
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- Automatically lift subtitles above the seekbar and playback controls when the player UI is visible and subtitles fall below the seekbar, with a toggle in Settings → Subtitles → Avoid seekbar overlap.
- Added an optional Precise volume setting (on by default) under Player → Gestures so touch gestures can adjust volume in 1% steps while hardware volume buttons keep using system volume steps.
- A unified slider to configure the player controls auto-hide delay, including a "Never" option to keep controls visible until manually toggled.

### Changed

- Removed YouTube link playback and the YouTube URL placeholder from Play Store builds, keeping YouTube playback available in standard GitHub releases.
- Hid the external Support / Buy Me a Coffee link in About on Play Store builds.
- Online subtitle results now show the season and episode (or season, for a pack) instead of video tags like 1080p, NF, and x264, which do not describe a subtitle.
- Enabled AMOLED Black Mode by default for dark themes.

### Fixed

- Settings no longer crashes when opened or tapped on Play Store builds.
- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
- Opening the on-screen keyboard when the Settings search field is clicked.
- Modern and TV layouts now respect the configured controls auto-hide delay setting instead of using hardcoded values.
- Fixed incorrect settings search navigation in TV layout, where results could lead to the wrong settings (Player Layout screen only).
