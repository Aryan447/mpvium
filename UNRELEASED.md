### Added
- Added an optional Support link in About that opens the website's support page.

- Automatically lift subtitles above the seekbar and playback controls when the player UI is visible and subtitles fall below the seekbar, with a toggle in Settings → Subtitles → Avoid seekbar overlap.
- Added an optional Precise volume setting (on by default) under Player → Gestures so touch gestures can adjust volume in 1% steps while hardware volume buttons keep using system volume steps.

### Changed

- Enabled AMOLED Black Mode by default for dark themes.

### Fixed

- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
## Added
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- Zen player layout in Settings → Player controls → Layout Style (Modern, Zen, Classic) with floating frosted-glass pills, an expandable `...` single-line clean title pill, customizable action shortcuts with swipe/long-press alternate actions, seekbar style, and custom script buttons.
- Player UI background option in Settings → Player controls → Appearance to choose between Glass, Blur, and None across Modern, Zen, and Classic layouts.
