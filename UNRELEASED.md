### Added
- Added Watch Together sync playback, chapter navigation, remote sleep timer, moment bookmarks, searchable peer title filtering, and automatic Wi-Fi reconnect to Companion Mode.
- Added Companion Mode over local Wi-Fi/LAN with mDNS discovery, 4-digit PIN pairing, phone remote control (haptic jog wheel and touchpad), bidirectional library browsing and streaming between phone and tablet/TV, seamless playback handoff, second-screen track/subtitle/MediaInfo/Anime4K controls, URL throwing, and Late-Night Private Audio.
- Added an optional Support link in About that opens the website's support page.

- Automatically lift subtitles above the seekbar and playback controls when the player UI is visible and subtitles fall below the seekbar, with a toggle in Settings → Subtitles → Avoid seekbar overlap.
- Added an optional Precise volume setting (on by default) under Player → Gestures so touch gestures can adjust volume in 1% steps while hardware volume buttons keep using system volume steps.

### Changed

- Enabled AMOLED Black Mode by default for dark themes.

### Fixed

- Fixed a crash when opening Settings → Companion Mode caused by a missing preference theme composition local.
- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
## Added
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
