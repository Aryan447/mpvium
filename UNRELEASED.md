### Added
- Added optional two-finger trackpad swipe gestures (off by default in Settings → Player → Gestures) for seeking, volume, and brightness.
- Added a notification dot beside the **mpvium** wordmark on Home after app updates that prompts to open the online changelog (`mpvium.pages.dev/changelog`).
- Added a **Compact folders** setting (off by default) under Settings → Appearance → File browser for a borderless, tighter folder list layout, and automatically hid the bottom navigation bar when only a single tab is enabled.
- Added horizontal swipe-to-dismiss on the player's Skip Intro / Skip Recap chip and a **Skip intro and recap** toggle in Settings → Player → Seeking to disable the prompt and its intro lookups.
- Added long-press tooltips on icon-only buttons across player controls, track sheets, hero actions, and library filter bars to show each icon's label.
- Added an Add to Library button beside Paste and Play in Network → Stream Link so stream URLs can be titled and added to your Titles tab and Home featured banners.
- Added a 4-second Marked Watched · Undo pill in Series Detail when returning from a video that just crossed the watched threshold.
- Added Quiet Next Episode Pre-Warm during the last 20 seconds of playback to resolve the next playlist item's metadata and saved state in the background for hitch-free transitions.
- Added subtle edge scrim breathing so player gradient scrims glide in slightly before controls and fade out softly afterward.
- Added Smart Controls Auto-Fade so player controls dismiss ~1.2s after finishing a seek instead of lingering for the full timeout.
- Added Instant Resume Frame Snapshots so library thumbnails for in-progress local videos reflect the exact scene where you paused or exited.
- Added Fine-Scrubbing Gear Shift on the seekbar: sliding your finger upward while scrubbing shifts to 0.5× and 0.25× precision with a Fine Scrubbing indicator.
- Added drag-away seekbar scrub cancellation: sliding your finger downward away from the seekbar snaps back to where you started.
- Added an 80ms audio micro-fade on Play and Pause for click-free transitions on headphones and speakers.
- Added a morphing aspect-ratio preview pill when cycling Fit, Crop, Stretch, or custom aspect ratios.
- Added elastic rubber-band overscroll and boundary haptic feedback when swiping brightness or volume past 0% or 100%.
- Added a focusable TV "Now Playing" Resume Pill at the top of the Android TV library Home screen to jump back into your most recently paused video.
- Added Gentle Sleep Timer Fade-Out, smoothly lowering playback volume over the final 15 seconds before pausing and restoring your volume level afterward.
- Added double-tap-to-reset on player Speed, Video Zoom, Subtitle Delay/Speed, and Audio Delay controls to snap back to neutral defaults.
- Added a TV "Jump to Chapter" D-Pad Preview Strip: pressing Up on Android TV while controls are hidden peeks a scrubbable chapter strip.
- Added Multi-Version Episode Grouping in Series Detail to collapse duplicate episode files into a single card with a version picker pill.
- Added a Night / Clear Dialogue audio preset (in the Audio sheet and Settings → Audio) using libmpv dynamic range compression to boost quiet dialogue and tame loud peaks.
- Added a 3-second Audio Disconnected · Resume pill when headphones unplug or Bluetooth disconnects and pauses playback.
- Added a live subtitle scale multiplier (`1.15×`) and one-tap Reset chip to the pinch-to-resize subtitle preview pill.
- Added Tap-to-Peek End-Time Clock: tapping the player duration timer now cycles through Total, Remaining, and speed-adjusted "Ends HH:MM" wall-clock time.
- Added Volume-Zero Auto-Subtitles in Settings → Subtitles to automatically enable subtitles when volume hits 0% and restore your previous state when raised.
- Added muted Motion Preview on media cards (after 1.5s D-Pad focus on Android TV or press-and-hold on mobile/tablet), automatically suppressed for unwatched episodes in Spoiler-Free Show Mode, with a toggle in Settings → Appearance.
- Added Spoiler-Free Show Mode (global toggle in Settings → Appearance and per-series toggle in Series Detail overflow menu) to blur unwatched episode thumbnails, hide synopses, and mask titles to Episode XX until watched.
- Added an optional touch-only One-Handed Thumb Arc quick menu in Settings → Player Controls, positioned safely inside system gesture insets with customizable corner and up to 5 radial actions.
- Added a non-blocking translucent glass Side-Peek Drawer for Chapters and Up-Next Queue on landscape phones, tablets, and Android TV.
- Added Dark-Room Comfort mode (in the player More sheet and Settings → Player → Display) to softly cap pure-white subtitle luminance and HUD brightness without altering video playback.
- Added "What Did They Say?" Clarify Rewind, a customizable button, gesture, and TV remote mapping that rewinds 8 seconds and temporarily enables subtitles for 10 seconds.
- Added Time-Aware Resume Context Rewind, stepping back 3–10 seconds based on how long ago you last watched a video, with a 2-second pill to jump back to the exact saved spot and a toggle in Settings → Player.
- Added an Undo pill for 4 seconds after jumping more than 25 seconds via seekbar tap, scrub, or gesture, with a toggle in Settings → Player → Seek.

- Added Android Media3 (ExoPlayer) native playback support for hardware Dolby Vision, with an Auto mode in Settings → Decoder → Playback Engine and an in-player engine switcher in the Decoder sheet.
- Added Smart Subtitle Contrast Boost toggle in the Subtitles sheet for a subtle dark backdrop pill behind subtitles on bright scenes.
- Added a 4-second Subtitle Delay Quick-Nudge pill (-0.5s / +0.5s) after adjusting subtitle delay.
- Added optional 3-second auto-countdown with one-tap Cancel on the Smart Intro/Recap Skip chip.
- Added per-series audio and subtitle language memory so episodes automatically prefer your last selected track language.
- Added tap-to-preview MediaInfo technical sheet on Movie and Series Detail metadata lines, plus Resume remaining time, Start Over, and swipe-down-to-dismiss on phones.
- Added long-press Play Next and Add to Queue actions on Movie and Episode cards, a floating Scroll-to-Top pill on long library grids, and haptic pull-to-refresh feedback.
- Added an All Episodes shortcut in the hold menu of the first Speed Binge item to jump straight to the series page.
- YouTube playlist links now load every video into the player queue, so next, previous, shuffle, and repeat work across the playlist.
- Added an optional Support link in About that opens the website's support page.
- Added four keyless subtitle sources — SubtitleCat, Moviesubtitles.org, Tvsubtitles, and MySubs — to online subtitle search, with a Keyless Sources filter in Settings → Subtitles.
- Added a Stream Quality selector (Auto, Highest, Data Saver, 4K, 2K, 1080p, 720p, 480p, 240p, 144p) in the player menu for YouTube and network streams.
- Automatically lift subtitles above the seekbar and playback controls when the player UI is visible and subtitles fall below the seekbar, with a toggle in Settings → Subtitles → Avoid seekbar overlap.
- Added an optional Precise volume setting (on by default) under Player → Gestures so touch gestures can adjust volume in 1% steps while hardware volume buttons keep using system volume steps.
- A unified slider to configure the player controls auto-hide delay, including a "Never" option to keep controls visible until manually toggled.
- Added **Glow** style option for the player seekbar, volume slider, and brightness slider with a luminous gradient fill, soft bloom, and glowing tip.
- Added **Show title logo in player** setting under Settings → Player (off by default) to replace the player title text with the show or movie's official logo.

### Changed

- Player episode headers now prefer official episode titles fetched from TMDB, keeping the locally parsed filename title as a fallback.
- Replaced the bottom navigation tab labels switch with a three-way **Tab labels** setting (Always, Selected tab, Never; defaulting to **Selected tab**) plus a **Compact navigation bar** toggle (on by default) that hugs the tabs when labels are hidden or selected-only.
- Home featured hero banners now auto-advance every 5 seconds and prioritize movies and series with backdrop/poster artwork.
- Removed YouTube link playback and the YouTube URL placeholder from Play Store builds, keeping YouTube playback available in standard GitHub releases.
- Hid the external Support / Buy Me a Coffee link in About on Play Store builds.
- Online subtitle results now show the season and episode (or season, for a pack) instead of video tags like 1080p, NF, and x264, which do not describe a subtitle.
- Enabled AMOLED Black Mode by default for dark themes.
- Changed the default app theme on new installs to Aura, and renamed the classic purple theme to Orchid.
- Positioned the Modern player's Seek Undo pill beside the top-left pill (matching the top-right 8dp gap) when no top custom buttons are present, or just above the bottom-right action shortcuts pill matching its height and shape.
- Updated the "What Did They Say?" Clarify Rewind icon to an ear icon so it is distinct from Captions and Rewind 10s.
- Redesigned both Movie Detail and Series Detail pages across phones, tablets, and Android TV with a full-bleed hero (distinct portrait hero artwork on phones and landscape backdrops on TV/landscape tablets), inline MORE synopsis pill, compact technical badges, season dropdown with horizontal episode cards, and smooth scale-and-fade open/close transitions.
- Updated the Standard-style vertical volume and brightness sliders to match the Modern player's clean pill seekbar without a thumb dot.
- Updated the Home screen to default to a swipeable full-bleed featured hero carousel (featuring both TV shows and movies) with parallax transitions and capsule page indicators, with Speed Binge turned off by default.
- Enabled official transparent title logos from TMDB on the Home hero carousel, Movie/Series Detail hero screens, and in-player HUD by default (configurable in Settings → Player → Titles & continuity), falling back cleanly to text when unavailable.
- Made the Home screen edge-to-edge, removed the category filter chips, unified top actions into a 3-dot menu, made featured and detail Play buttons theme-aware, preferred textless backdrop art on hero banners, and removed the extra season/episode badge pill.

### Fixed

- Fixed playback position reverting to an older checkpoint when returning from background playback and immediately closing the player with the X button.
- Fixed a ~1-second delay before subtitle track checkboxes ticked when toggling subtitles in the Subtitles sheet.
- Fixed PGS and VOBSUB bitmap subtitles appearing too high on cropped widescreen videos by matching image-subtitle resolution to the video frame.
- Fixed the One-Handed Thumb Arc menu staying visible on screen when player controls are hidden, and improved its spacing above the bottom controls.

- Fixed single-episode series pulling unrelated videos from the same folder into the Now Playing queue.
- Fixed player UI freezing when tapping the title chevron on a single-episode series with no chapters.
- Settings no longer crashes when opened or tapped on Play Store builds.
- Reduced battery drain during video playback by stopping background position polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and matching the display refresh rate to the video on Android 11+.
- Opening the on-screen keyboard when the Settings search field is clicked.
- Modern and TV layouts now respect the configured controls auto-hide delay setting instead of using hardcoded values.
- Fixed incorrect settings search navigation in TV layout, where results could lead to the wrong settings (Player Layout screen only).
- Fixed the Movie and Series Detail hero gradient turning into a washed-out light-grey fog, tightened its height to keep artwork clear, and fixed the MORE/LESS synopsis pill overlapping text.
- Fixed a crash when tapping or using gestures on the video while playing with the Media3 decoder.
- Fixed hero ratings showing when **Show poster ratings** is disabled, fixed official title logo fetching, and fixed the MediaInfo preview sheet requiring two swipes to dismiss.
- Fixed Media3 seekbar scrubbing flashing a loading indicator on every drag frame and triggering transient Source errors.
