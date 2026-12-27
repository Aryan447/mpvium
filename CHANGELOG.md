# mpvium 1.7.0
# The Cinema Update

mpvium 1.7.0 turns your library and player into a full cinema experience. Home opens with an edge-to-edge featured carousel and official title logos, Movie and Series Detail screens have been rebuilt from the ground up, Media3 brings hardware Dolby Vision playback alongside libmpv, and the player gains Dynamic Crop, a Glow seekbar, Spoiler-Free Show Mode, and dozens of thoughtful playback touches across phone, tablet, and Android TV.

Already on mpvium? Open **About** and check for updates. New here? Grab the APK for your device and play something.

## A redesigned Home, Movie, and Series experience

Home now opens edge-to-edge with a swipeable **featured hero carousel** covering both your movies and TV shows. Banners auto-advance every five seconds, put your most recently played title first, and smoothly morph their artwork and title straight into the detail screen when you tap them. **Speed Binge** moves to an optional mode (off by default) so your library leads with full-bleed artwork out of the box.

Both **Movie Detail** and **Series Detail** have been rebuilt across phones, tablets, and Android TV. Each screen pairs a full-bleed hero with an inline expandable synopsis, compact technical badges, and a tap-to-preview **MediaInfo** sheet right from the metadata line. Series Detail adds a season dropdown with horizontal episode cards, and tapping back or swiping down on phones returns smoothly to the exact banner you came from.

Official transparent **title logos** now appear automatically on the Home hero carousel, Movie and Series Detail screens, and inside the player HUD, falling back cleanly to crisp typography whenever a logo is unavailable. **Show title logo in player** is on by default under **Settings → Player → Titles & continuity**.

<img src="docs/screenshots/mpvium-dark-default-home.jpg" width="220" alt="Home screen with featured hero carousel" />
<img src="docs/screenshots/mpvium-movie-showcase.jpg" width="220" alt="Redesigned Movie Detail screen" />
<img src="docs/screenshots/mpvium-series-detail.png" width="220" alt="Redesigned Series Detail screen" />

## Hardware Dolby Vision with Media3

mpvium now includes native **Android Media3** playback alongside libmpv for hardware **Dolby Vision** support. An **Auto** mode under **Settings → Decoder → Playback Engine** selects the best engine automatically, and you can switch engines on the fly from the in-player **Decoder** sheet.

Streams using pipe (`|`) URL parameters for custom HTTP headers (`Cookie`, `Referer`, `Origin`, `User-Agent`) or ClearKey DRM now parse and route automatically to Media3. Multi-quality HLS (`.m3u8`) and DASH (`.mpd`) streams also gain an in-player **Stream Quality** selector to pick a specific resolution or leave it on Auto.

<img src="docs/screenshots/mpvium-settings-decoder.png" width="220" alt="Decoder settings with Media3 Playback Engine" />
<img src="docs/screenshots/mpvium-player-stream-quality.png" alt="In-player Stream Quality selector for Media3 and HLS/DASH streams" />

## Dynamic Crop and Glow controls

**Dynamic Crop** joins Fit Screen, Stretch, and Crop as a built-in aspect-ratio mode that detects and trims black bars automatically without needing external Lua scripts. When enabled while using HW+, mpvium temporarily falls back to HW so crop detection works reliably.

The player seekbar, volume capsule, and brightness slider gain a new **Glow** style with a luminous gradient fill, soft bloom, and bright tip. You can also configure the controls auto-hide delay with a unified slider — including a **Never** option to keep controls on screen until you tap to hide them.

<img src="docs/screenshots/mpvium-player.jpg" alt="Modern player HUD with Standard controls and official title logo" />
<img src="docs/screenshots/mpvium-glow-sliders.png" alt="Glow style seekbar, volume, and brightness sliders" />
<img src="docs/screenshots/mpvium-player-end-time.png" alt="Tap-to-Peek End-Time Clock showing Ends 9:00 PM" />
<img src="docs/screenshots/mpvium-player-dynamic-crop.png" alt="Built-in Dynamic Crop aspect-ratio mode" />
<img src="docs/screenshots/mpvium-player-skip-intro.jpg" alt="Next episode countdown chip in the Modern player" />

## Spoiler-Free Show Mode and smarter binge watching

**Spoiler-Free Show Mode** lets you browse a series without ruining upcoming episodes: unwatched episode thumbnails are blurred, their synopses stay hidden, and episode names mask to `Episode XX` until you watch them. Turn it on globally under **Settings → Appearance** or per show from the Series Detail overflow menu.

During ending credits, a **Next episode** prompt chip with a live countdown replaces the bottom-right action pill and can be swiped away horizontally, controlled by **Next episode prompt** under **Settings → Player → Seeking**. Both **Skip Intro** and **Skip Recap** chips now support horizontal swipe-to-dismiss, optional 3-second auto-countdown with one-tap Cancel, and a dedicated **Skip intro and recap** toggle in **Settings → Player → Seeking**.

<img src="docs/screenshots/mpvium-series-spoiler-free.png" width="220" alt="Series Detail with Spoiler-Free Show Mode enabled" />
<img src="docs/screenshots/mpvium-skip-intro-swipe.png" alt="Skip Intro auto-countdown and horizontal swipe-to-dismiss" />

## Made for the big screen too

Android TV and Google TV receive the full redesigned Home carousel, Movie and Series Detail layouts, and updated Modern player HUD. A focusable **Now Playing** resume pill sits at the top of TV Home so you can jump straight back into your most recently paused video, and pressing **Up** on the remote while controls are hidden peeks a scrubbable **Jump to Chapter** strip.

<img src="docs/screenshots/mpvium-tv-home.png" alt="Android TV Home screen with featured hero carousel" />
<img src="docs/screenshots/mpvium-tv-movie-showcase.png" alt="Android TV Movie Detail screen" />
<img src="docs/screenshots/mpvium-tv-player.png" alt="Android TV Modern player HUD" />
<img src="docs/screenshots/mpvium-tv-chapters.png" alt="Android TV Jump to Chapter preview strip" />

## Side-Peek Drawer and One-Handed Thumb Arc

Browsing chapters or your Up-Next queue no longer pauses or covers your video. On landscape phones, tablets, and Android TV, the new **Side-Peek Drawer** slides in as a translucent glass rail along the trailing edge so you can jump chapters or switch episodes while watching.

For touch devices, an optional **One-Handed Thumb Arc** quick menu puts up to five actions — including Playback Speed, Subtitles, Audio, Aspect Ratio, and **What Did They Say?** Clarify Rewind — in a radial arc inside your thumb's reach, positioned safely inside Android system gesture insets (**Settings → Player Controls**).

<img src="docs/screenshots/mpvium-player-side-peek.png" alt="Translucent Side-Peek Drawer showing Chapters" />
<img src="docs/screenshots/mpvium-player-thumb-arc.png" alt="One-Handed Thumb Arc radial quick menu" />
<img src="docs/screenshots/mpvium-player-dark-room.png" alt="Dark-Room Comfort mode with Smart Subtitle Contrast Boost" />
<img src="docs/screenshots/mpvium-player-quick-pills.png" alt="Clarify Rewind and Subtitle Delay Quick-Nudge floating pills" />

## More features

- **Seek Undo pill**: Jumping more than 25 seconds via tap, scrub, or gesture shows a 4-second Undo pill beside the top-left controls (toggleable in **Settings → Player → Seek**).
- **Fine-scrubbing and drag-away cancel**: Sliding your finger upward while scrubbing shifts to 0.5× and 0.25× precision; sliding downward cancels the scrub and snaps back to where you started.
- **Time-Aware Resume Context Rewind**: Resuming after a break automatically steps back 3–10 seconds for context, with a 2-second pill to jump back to your exact saved spot.
- **What Did They Say? Clarify Rewind**: Rewind 8 seconds and temporarily turn on subtitles for 10 seconds from a customizable button, gesture, or TV remote mapping.
- **Dark-Room Comfort mode**: Softly caps pure-white subtitle luminance and HUD brightness for late-night watching without altering the video, found in the player More sheet and **Settings → Player → Display**.
- **Night / Clear Dialogue audio preset**: Boosts quiet dialogue and tames loud peaks using dynamic range compression in the Audio sheet and **Settings → Audio**.
- **Side-Peek Drawer**: Browse chapters and your Up-Next queue in a translucent glass drawer without blocking playback on landscape phones, tablets, and Android TV.
- **One-Handed Thumb Arc**: Optional touch-only radial quick menu with customizable corner and up to five actions under **Settings → Player Controls**.
- **Smart Subtitle Contrast Boost & seekbar lift**: Add a subtle dark backdrop pill behind subtitles on bright scenes, and automatically lift subtitles above the seekbar when player controls appear (**Settings → Subtitles → Avoid seekbar overlap**).
- **Volume-Zero Auto-Subtitles**: Automatically turn subtitles on when volume hits 0% and restore your previous state when you turn volume back up (**Settings → Subtitles**).
- **Subtitle Delay Quick-Nudge & live scale reset**: Adjusting subtitle delay shows a 4-second `-0.5s / +0.5s` nudge pill, and pinch-to-resize displays a live scale multiplier with a one-tap Reset chip.
- **Four keyless online subtitle sources**: Search SubtitleCat, Moviesubtitles.org, Tvsubtitles, and MySubs directly from online subtitle search, with a **Keyless Sources** filter in **Settings → Subtitles**.
- **Per-series track language memory**: Episodes automatically remember and prefer your last selected audio and subtitle language for each show.
- **Tap-to-Peek End-Time Clock**: Tap the player duration timer to cycle through Total, Remaining, and speed-adjusted "Ends HH:MM" wall-clock time.
- **Double-tap to reset**: Double-tap Speed, Video Zoom, Subtitle Delay/Speed, or Audio Delay controls to snap back to neutral defaults.
- **Gentle Sleep Timer Fade-Out**: Smoothly lowers playback volume over the final 15 seconds before pausing and restores your volume afterward.
- **Audio Disconnected · Resume pill**: Shows a 3-second Resume pill when headphones unplug or Bluetooth disconnects.
- **80ms audio micro-fade**: Play and Pause fade audio smoothly over 80ms to eliminate clicks on headphones and speakers.
- **Instant Resume Frame Snapshots**: Library thumbnails for in-progress local videos capture the exact scene where you paused.
- **Motion Preview on media cards**: Focus a card for 1.5s on Android TV or press and hold on mobile/tablet for a muted preview (automatically suppressed for unwatched episodes in Spoiler-Free Show Mode; toggle in **Settings → Appearance**).
- **Multi-Version Episode Grouping**: Duplicate files for the same episode collapse into a single card in Series Detail with a version picker pill.
- **One-tap Network → Add to Library**: Save stream links straight to your Titles tab and Home featured banners (with **Copy link** in Movie Detail) and play full YouTube playlists in queue order on standard GitHub builds.
- **Local `.m3u` and `.m3u8` playlists**: Browse, search, and play local playlists directly from the built-in file manager.
- **Two-finger trackpad swipe gestures**: Optional trackpad gestures for seeking, volume, and brightness (off by default in **Settings → Player → Gestures**).
- **Compact folders & auto-hidden bottom bar**: Enable a tighter, borderless folder list under **Settings → Appearance → File browser**, and automatically hide the bottom navigation bar when only one tab is enabled.
- **Long-press icon tooltips**: Hold icon-only buttons across the player, sheets, hero actions, and filter bars to see their labels.
- **mpvium GitHub coexist APK**: GitHub releases now include a separate `mpvium-github-universal` APK that installs side-by-side with the Play Store build.

## New defaults

- **Aura theme & AMOLED Black Mode**: New installs default to **Aura** (the classic purple theme is now called **Orchid**), and **AMOLED Black Mode** is enabled by default for dark themes.
- **Featured hero carousel on Home**: Home defaults to the swipeable featured hero carousel with **Speed Binge** turned off by default.
- **Official title logos**: Enabled by default on Home, Movie/Series Detail screens, and in the player HUD (**Show title logo in player** under **Settings → Player → Titles & continuity**).
- **Compact bottom navigation**: **Tab labels** now defaults to **Selected tab** (Always / Selected tab / Never) with **Compact navigation bar** enabled by default.
- **Precise volume**: Touch gestures adjust volume in 1% steps by default under **Settings → Player → Gestures**, while hardware volume keys keep system steps.
- **Clean vertical sliders**: Standard-style vertical volume and brightness sliders match the Modern player's clean pill style without a thumb dot.
- **Two-stage A-B loop close**: Tapping close on A-B loop clears active loop points first and collapses the bar on the second tap.
- **Cleaner online subtitle labels**: Search results display season and episode numbers instead of video tags like `1080p` or `x264`.

<img src="docs/screenshots/mpvium-settings-player.png" width="220" alt="Player settings with title logos, auto-hide delay, and Seek Undo" />
<img src="docs/screenshots/mpvium-settings-appearance.png" width="220" alt="Appearance settings with Tab labels, Spoiler-Free Show Mode, and AMOLED Black Mode" />

## Fixes

- Tapping near the left and right screen edges now reliably brings back hidden player controls, including after a hold gesture.
- The One-Handed Thumb Arc menu now stays on-screen in RTL layouts (with corner options labeled Bottom right and Bottom left) and hides properly when player controls dismiss, with improved clearance above bottom controls.
- Going back from a featured banner's detail screen no longer jumps the Home carousel back to the first banner.
- The Delete button is no longer cut off on narrow phones when Add to series is shown, and now properly deletes videos saved via Network → Add to Library.
- The Back button in the Classic layout's portrait top bar no longer expands over the video and blocks taps on playback controls.
- Playback position no longer reverts to an older checkpoint when returning from background playback and immediately closing the player.
- Subtitle track checkboxes in the Subtitles sheet now tick immediately without a ~1-second delay.
- PGS and VOBSUB bitmap subtitles now position accurately on cropped widescreen videos.
- Single-episode series no longer pull unrelated videos from the same folder into the Now Playing queue or freeze the player when tapping the title chevron.
- Opening or tapping Settings no longer crashes on Play Store builds.
- Battery usage during playback is reduced by pausing background polling, overlay recompositions, and 1 Hz notification updates while controls are hidden, and by matching display refresh rate to the video on Android 11+.
- Clicking the Settings search field now opens the on-screen keyboard, and TV settings search results navigate to the right Player Layout screen.
- Modern and TV player layouts now respect your configured controls auto-hide delay instead of hardcoded timeouts.
- A-B loop buttons keep a stable width when timestamps are set.
- Movie and Series Detail hero gradients no longer turn into a washed-out light-grey fog, and the MORE/LESS synopsis pill no longer overlaps text.
- Tapping or using gestures while playing with the Media3 decoder no longer crashes, and scrubbing no longer flashes a loading indicator on every frame.
- Hero ratings stay hidden when **Show poster ratings** is disabled, official title logos fetch reliably, and the MediaInfo preview sheet dismisses in a single swipe.
- Local `.m3u` playlists now parse entries, `#EXTINF` titles, and UTF-8 BOMs directly into the player queue.
- App launch and switching between Home and Titles tabs no longer stutter from duplicate startup scans.

## Contributors

Special thanks to **[sleepysleepwalker](https://github.com/sleepysleepwalker)** for contributing the unified controls auto-hide delay slider (including the Never option), two-stage A-B loop clearing, and Settings search navigation improvements.

---

*Sample media courtesy of the Blender Foundation (CC BY).*
