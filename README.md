<div align="center">

<br />

<img src="docs/icon.png" width="96" alt="mpvium" />

<h1>mpvium</h1>

<p>
  <strong>Sane defaults, pro-level control.</strong><br />
  Free &amp; open-source Android and Android TV video player powered by <a href="https://mpv.io/">libmpv</a> and Media3.
</p>

<p>
  <a href="https://play.google.com/store/apps/details?id=app.aryan447.mpvium"><img src="docs/badges/google-play.svg" height="54" alt="Get it on Google Play — Recommended" /></a>&nbsp;&nbsp;<a href="https://github.com/aryan447/mpvium/releases/latest"><img src="docs/badges/github-releases.svg" height="54" alt="Get it via GitHub Releases — Pro" /></a>
</p>

<p>
  <sub>
    <a href="https://mpvium.pages.dev/">Website</a> &nbsp;·&nbsp;
    <a href="https://mpvium.pages.dev/changelog/">What's New</a> &nbsp;·&nbsp;
    <a href="DOCTRINE.md">Doctrine</a> &nbsp;·&nbsp;
    <a href="https://discord.gg/g72fmqU7Sw">Discord</a> &nbsp;·&nbsp;
    <a href="https://t.me/mpvium">Telegram</a> &nbsp;·&nbsp;
    <a href="https://www.reddit.com/r/mpvium/">Reddit</a> &nbsp;·&nbsp;
    <a href="https://mpvium.pages.dev/support">Support</a>
  </sub>
</p>

<p>
  <a href="https://github.com/aryan447/mpvium/releases/latest"><img src="https://img.shields.io/github/v/release/aryan447/mpvium?style=flat&label=version&labelColor=14121A&color=1C1924" alt="Latest release" /></a>&nbsp;<a href="https://github.com/aryan447/mpvium/releases"><img src="https://img.shields.io/endpoint?url=https://raw.githubusercontent.com/Aryan447/mpvium/main/docs/badges/downloads.json&style=flat" alt="Total downloads" /></a>&nbsp;<a href="LICENSE"><img src="https://img.shields.io/badge/GPL--3.0-1C1924?style=flat" alt="License: GPL-3.0-or-later" /></a>
</p>

<br />

<img src="docs/screenshots/mpvium-player.jpg" width="100%" alt="mpvium Modern player HUD" />

</div>

<br />

## Why mpvium

Most mpv frontends stop at the engine. Most video players stop at the library. **mpvium is the overlap** — pairing `libmpv` and native Android `Media3` with a cinema-grade Shows & Movies library and controls built for both touch and TV remotes.

No ads. No account. No analytics. Every default follows the [mpvium doctrine](DOCTRINE.md).

<br />

## Highlights

<table>
  <tr>
    <td width="50%" valign="top">
      <h3>Cinema Playback</h3>
      <ul>
        <li><b>libmpv + Android Media3</b> side by side — switch engines on the fly, with hardware <b>Dolby Vision</b> and HLS/DASH quality selection.</li>
        <li><b>Dynamic Crop</b> trims black bars automatically without external Lua scripts.</li>
        <li>HDR tone mapping, debanding, picture-in-picture, and background playback.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Smart Library</h3>
      <ul>
        <li>Edge-to-edge hero carousel, rebuilt Movie &amp; Series Detail pages, and automatic official <b>title logos</b>.</li>
        <li><b>Spoiler-Free Show Mode</b> blurs unwatched thumbnails, hides synopses, and masks titles.</li>
        <li>Local files, folder/tree views, <code>.m3u</code> playlists, direct URLs, SMB, FTP, and WebDAV.</li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <h3>Touch &amp; Remote UX</h3>
      <ul>
        <li>Translucent <b>Side-Peek Drawer</b> for chapters and Up-Next without pausing or blocking video.</li>
        <li><b>Seek Undo</b>, fine-scrubbing (0.5× / 0.25×), <b>One-Handed Thumb Arc</b>, and <b>Dark-Room Comfort</b>.</li>
        <li>Swipeable <b>Skip Intro</b>, <b>Skip Recap</b>, and <b>Next episode</b> chips, plus full Android TV D-Pad navigation.</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <h3>Pro Control</h3>
      <ul>
        <li>Custom <code>mpv.conf</code>, <code>input.conf</code>, and Lua scripts right inside the app.</li>
        <li>16 themes (including <b>Aura</b>, <b>Cinema</b>, <b>Glass</b>, and AMOLED Black) + custom theme studio.</li>
        <li>Built-in <b>MediaInfo</b> inspector, per-series track memory, and keyless online subtitle search.</li>
      </ul>
    </td>
  </tr>
</table>

<br />

## Gallery

<p align="center">
  <img src="docs/screenshots/mpvium-dark-default-home.jpg" width="32%" alt="Home screen with featured hero carousel" />
  <img src="docs/screenshots/mpvium-movie-showcase.jpg" width="32%" alt="Movie detail screen with MediaInfo" />
  <img src="docs/screenshots/mpvium-series-detail.png" width="32%" alt="Series detail screen with season picker" />
</p>

<p align="center">
  <img src="docs/screenshots/mpvium-player-skip-intro.jpg" width="49%" alt="Player with Next episode countdown" />
  <img src="docs/screenshots/mpvium-player-side-peek.png" width="49%" alt="Side-Peek Drawer listing chapters" />
</p>

<p align="center">
  <img src="docs/screenshots/mpvium-tv-home.png" width="49%" alt="Android TV Home screen" />
  <img src="docs/screenshots/mpvium-tv-chapters.png" width="49%" alt="Android TV Jump to Chapter strip" />
</p>

<p align="center">
  <sub>
    <a href="https://mpvium.pages.dev/screenshots/">Browse all screenshots →</a> &nbsp;·&nbsp; Sample media courtesy of the Blender Foundation (CC BY)
  </sub>
</p>

<br />

## Choose Your Build

Requires **Android 8.0** or newer.

| | [Google Play](https://play.google.com/store/apps/details?id=app.aryan447.mpvium) | [GitHub Releases](https://github.com/aryan447/mpvium/releases/latest) |
| --- | --- | --- |
| **Best for** | Most optimized everyday experience | Pros & power users |
| **Delivery** | Per-device optimized via Play | Direct APK (`arm64-v8a`, `universal`, etc.) |
| **Updates** | Automatic via Google Play | Built-in GitHub updater |
| **Storage** | Scoped media access | Full storage access |
| **YouTube** | Not included | Built-in extraction & playlists |

<details>
<summary><b>APK architecture guide</b></summary>

<br />

Most modern phones, tablets, and TVs use **`arm64-v8a`**. Pick **`universal`** if unsure.

| APK | Target devices |
| --- | --- |
| `arm64-v8a` | Modern 64-bit ARM phones, tablets, and Android TV |
| `armeabi-v7a` | Older 32-bit ARM phones and TV sticks |
| `x86_64` | 64-bit Intel / AMD devices |
| `x86` | 32-bit Intel / AMD devices |
| `universal` | All architectures above (larger download) |
| `github-universal` | Coexist build (`app.aryan447.mpvium.github`) that installs beside Google Play |

</details>

<details>
<summary><b>Build from source</b></summary>

<br />

Requires **Git**, **JDK 17**, and **Android SDK (compileSdk 36)**.

```bash
git clone https://github.com/aryan447/mpvium.git
cd mpvium
bash ./gradlew assembleStandardDebug
```

APKs are output to `app/build/outputs/apk/`. Flavors: `standard` (GitHub), `github` (coexist), and `playstore` (scoped storage), each with `Debug`, `Preview`, and `Release` variants.

</details>

<br />

## Contributing & Support

- Found a bug or have an idea? Open a [bug report](https://github.com/aryan447/mpvium/issues/new?template=bug_report.md) or [feature request](https://github.com/aryan447/mpvium/issues/new?template=feature_request.md).
- Want to contribute? Read [CONTRIBUTING.md](CONTRIBUTING.md), [CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md), and [SECURITY.md](SECURITY.md).
- Like mpvium? Star the repo, [support development](https://mpvium.pages.dev/support), or [buy me a coffee](https://buymeacoffee.com/aryan4477).

---

<div align="center">
  <sub>Licensed under <a href="LICENSE">GPL-3.0-or-later</a> · Built on mpv, mpv-android, and FFmpeg (<a href="NOTICE">NOTICE</a>)</sub>
</div>
