# mpvium 1.6.0
# The Television Update

mpvium 1.6.0 brings the full mpvium experience to Android TV and Google TV. The living-room experience has been rebuilt around D-Pad navigation, dedicated playback controls, and television-friendly layouts, making mpvium feel at home on the big screen. But this release goes well beyond television support: the player gains deeper customization, Theme Studio introduces complete color control, Speed Binge reshapes the Home screen, and 17 translations bring mpvium to more languages. Alongside extensive library improvements, network playback enhancements, and fixes across the application, this release makes mpvium more versatile than ever.

Already on mpvium? Open **About** and check for updates. New here? Grab the APK for your device and play something.

## Android TV & Google TV arrive

mpvium now supports **Android TV and Google TV**, bringing its playback experience to television screens with a dedicated Leanback launcher banner, landscape enforcement, and a carefully optimized 10-foot interface.

Navigation is built around the D-Pad, with clear visual focus rings, remote-friendly interactions, and dedicated TV playback controls. The Modern player automatically focuses the primary play/pause button, supports Left/Right seekbar scrubbing, and provides interactive focus indicators across transport controls, action pills, and sheets.

TV settings receive the same attention: centered content, D-Pad focus indicators on preference rows and choice sheets, and remotely navigable theme preview cards.

Phone-specific settings that have no place on a television — touch gestures, system status bar, portrait controls, and the mobile navigation pill — are automatically hidden.

<img src="docs/screenshots/android-tv-applist.png" alt="Android TV Leanback launcher banner" />
<img src="docs/screenshots/mpvium-tv-home.png" alt="Android TV Home screen" />
<img src="docs/screenshots/mpvium-tv-titles.png" alt="Android TV Titles grid with poster ratings" />
<img src="docs/screenshots/mpvium-tv-movie-showcase.png" alt="Android TV movie details" />
<img src="docs/screenshots/mpvium-tv-player.png" alt="Android TV Modern player" />

## A more customizable player

The Modern player continues to open itself up to customization.

The top-left action pill beside Close and PiP can now accommodate additional shortcuts, configurable through **Settings → Player controls**.

Custom Lua and mpv script buttons can now appear directly in the player overlay, supporting both single-tap and long-press actions. Script configurations can be imported and exported through XML, making it easier to move custom setups between installations.

Built-in button presets and installable example scripts are also available under **Settings → Player controls → Custom buttons** and **Manage scripts**.

Custom buttons now integrate directly into the Modern player layout, appearing between the title and bottom-right controls or between Close/PiP and volume controls without introducing additional rows.

## Theme Studio & My Canvas

Theme customization gets a substantial upgrade.

**Theme Studio** opens My Canvas, where you can build your own visual identity with complete primary, secondary, and tertiary color customization.

The editor includes continuous HSV and hexadecimal color pickers, with live previews of player controls and the homepage so you can see your changes as you make them.

Already have custom themes? Hold any custom theme in the theme picker to edit its colors or delete it.

<img src="docs/screenshots/mpvium-custom-theme3.jpg" width="220" alt="Theme Studio in Appearance settings" />
<img src="docs/screenshots/mpvium-custom-theme.jpg" width="220" alt="My Canvas theme editor with live player preview" />
<img src="docs/screenshots/mpvium-custom-theme2.jpg" width="220" alt="My Canvas HSV and hex color pickers" />
<img src="docs/screenshots/mpvium-custom-theme-update.jpg" width="220" alt="Custom theme options to change colors or delete" />

## Speed Binge

Home gets a new **Speed Binge** grid experience.

Your last-played show or movie takes priority, giving you instant access to where you left off. Progress indicators now appear across every title, while featured banners give way to a cleaner, media-focused grid.

Less decoration, more of what you actually watch.

<img src="docs/screenshots/mpvium-dark-default-home.jpg" width="220" alt="Speed Binge Home screen" />

## Seventeen new languages

mpvium now includes an application language selector directly in top-level Settings.

Choose between System default and 17 available translations:

Spanish, French, German, Portuguese, Italian, Russian, Ukrainian, Polish, Turkish, Arabic, Hindi, Indonesian, Vietnamese, Simplified Chinese, Traditional Chinese, Japanese, and Korean.

<img src="docs/screenshots/mpvium-dark-languages.jpg" width="220" alt="Application language selector" />

## YouTube, directly in mpvium

YouTube links can now be played through **Network → Stream Link**.

You can also share videos directly from the YouTube app to mpvium, making it easier to hand off a video without manually copying its URL.

## More control over your media

### Custom TV series

Creating your own TV series is now accessible directly from the unified **Titles** tab, through its top-bar action and empty states.

Organize videos into custom series without relying on automatic metadata detection.

### Poster ratings

A new **Show poster ratings** toggle under Settings → Appearance displays TMDb ratings at the top-right corner of posters across Titles, Shows, Movies, and individual episodes.

It's disabled by default.

### Cleaner detail screens

A new poster visibility toggle is available under Settings → Appearance and directly from individual screen menus. Hide artwork and display the title cleanly beneath the navigation bar.

### mpv.conf ownership

A new setting under **Settings → Advanced** lets you choose which groups of mpv options are controlled by your own mpv.conf instead of the application.

Your configuration, your rules.

## Aesthetics & UI/UX

### Refined Modern player

Modern is now the default player layout, while Classic remains one tap away under **Settings → Appearance → Player Layout**.

Custom script buttons render as individual floating glass-pill chips, matching the Modern player's visual language. Custom controls also integrate directly into the existing layout without unnecessary rows.

Player button backgrounds are now opt-in by default, giving controls a cleaner floating-icon appearance. They can still be re-enabled under Settings → Player controls.

### Redesigned movie and series details

Movie and TV series detail screens have been redesigned with Material 3 styling.

Backdrop sizing is more compact and optimized for tablets, top-level actions have been consolidated into an overflow menu, and the dark gradient overlay has been removed to preserve artwork clarity.

### Television-focused layouts

TV screens now receive dedicated layouts and navigation behavior rather than inheriting phone-specific settings and interactions.

Titles, Movies, and Shows use full-width seven-column poster grids, while detail screens open directly when selecting a card.

### Community

The official **r/mpvium** subreddit now joins Discord and Telegram in the About section and on the official website.

The rules mpvium is built against now also live in **DOCTRINE.md**, published as a dedicated Doctrine page on the website.

## Performance & Behavior

### Improved network playlists

Videos inside WebDAV, SMB, and FTP folders are now automatically queued when playlist mode is enabled.

Playback advances to the next file when the current video finishes or fails, making sequential playback across network folders more reliable.

HLS playlists (`.m3u8`) are also supported across WebDAV, SMB, and FTP connections.

### Improved series playback

Series playback now queues detected episodes across folders, with better handling of inconsistent episode filenames and alternative episode markers.

Externally downloaded videos also trigger automatic library refreshes, reducing the need for manual rescanning.

### Better TV remote behavior

TV navigation now features consistent D-Pad focus indicators, automatic sheet focus, remote-friendly dialogs, and improved keyboard activation behavior.

Network connection fields, preference dialogs, track selectors, and player menus are all optimized for remote navigation.

## Fixes

### Decoder & Playback

- Software decoder selection now strictly disables hardware decoding across playback reloads, playlist items, and singleTask session switches.
- Fixed direct switching between SW and HW (`mediacodec-copy`) decoders during 10-bit HEVC playback, which could leave the video pipeline stuck.
- Android TV now defaults to HW (`mediacodec-copy`) when no decoder is configured, preventing green alignment lines caused by zero-copy MediaCodec output.
- Fixed standalone movies sharing and overwriting subtitle position and scale profiles. Subtitle settings now remain scoped to individual titles.
- Deleting or renaming movies automatically removes or migrates their saved subtitle profile entries.

### Android TV & Remote Navigation

- Fixed network connection dialog fields and checkboxes not responding correctly to D-Pad navigation, with automatic scrolling and input activation.
- Fixed subtitle and audio track sheets lacking proper remote navigation, focus handling, and automatic action focus.
- Text fields no longer automatically summon the on-screen keyboard when D-Pad focus moves over them. Enter or Select explicitly activates input.
- Fixed distorted selection outlines on the TV navigation rail, replacing them with native Material 3 indicator pills.
- Improved focus indicators across navigation rails and TV cards with bolder 3dp D-Pad focus rings and proper elevation.
- Fixed player More menus and other bottom sheets not automatically receiving D-Pad focus or displaying focus highlights.
- Fixed Search mode in Home and Titles not dismissing correctly with the TV remote Back button.
- Stream Link, Play Link, and Subtitle Search fields now require Enter or Select before opening the keyboard.
- Fixed Android TV storage permission prompts launching missing or blank All Files Access settings screens when opening Folders.
- Fixed downloaded and sideloaded media being incorrectly excluded from the Titles library due to mobile transient folder thresholds.
- Fixed Titles, Movies, and Shows grids displaying tablet-style split panes instead of full-width seven-column poster layouts on Android TV.
- Fixed the Network Streaming Add Connection button disappearing during scrolling and added an inline section action for direct remote access.
- Fixed duplicate inner click targets and missing focus borders on network streaming and browser cards.
- Removed the redundant floating Add Connection button on TV to prevent overlap with Browse and Connect actions.

### Library & Metadata

- Fixed TMDb ratings failing to load and backfill for movies, shows, and individual episodes when Show poster ratings is enabled.
- Fixed series playback from Speed Binge and show details not queuing all detected episodes across folders.
- Improved episode grouping for filenames containing channel handles and alternative markers such as `@channel`, `Ep 02`, `Episode.02`, and `E02`.
- Externally downloaded videos now automatically refresh the library.
- Fixed anime releases without dash-separated episode numbers being incorrectly detected as standalone movies.
- Fixed movie sequels with quality metadata but no release years being incorrectly classified as TV episodes.
- Fixed series and movie poster cards and detail backdrops appearing blurry or downsampled on phones and tablets.
- Fixed the unified Titles tab filter chips becoming inaccessible and improved Show all and Back navigation.
- Fixed custom series creation being unavailable when filters returned no matching TV shows or movies.

### Customization & Player Interface

- Fixed custom script buttons failing to resolve case-insensitive script bindings.
- Added support for importing text-formatted script files directly through Manage scripts.
- Fixed Modern player custom action buttons scaling inconsistently with built-in controls.
- Fixed newly added bottom-pill buttons, including Chapter, Decoder, A-B Loop, and Vertical Flip, not matching the pill's size, alignment, and shadow-free appearance.
- Fixed the shader peek upscale chip overlapping top-right player buttons when Smart Skip was unavailable.

### Network & System

- Fixed network connection host fields containing URLs or embedded paths, such as `offcloud.com/webdav`, by automatically separating hostnames from directory paths.
- Fixed folder whitelist and blacklist dialogs failing to display parent directories containing videos.
- Fixed media control buttons and keys not following their configured actions under Preferences → Gestures.
- Fixed the bottom navigation bar overlapping system navigation buttons when using three-button navigation.
- Fixed the Audio bottom navigation tab disappearing after navigating back to Home or opening audio files on Android 11 and newer.
