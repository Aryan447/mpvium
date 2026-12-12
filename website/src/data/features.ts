export interface Feature {
  title: string;
  description: string;
  /** Inner SVG markup, rendered with `set:html`. */
  icon: string;
}

export const features: Feature[] = [
  {
    title: "Auto-Categorized Library",
    description:
      "Your files sorted into Shows & Movies automatically — posters, Up Next and Recently Added rails included.",
    icon: '<rect x="3" y="4" width="8" height="7" rx="1.5"/><rect x="13" y="4" width="8" height="7" rx="1.5"/><rect x="3" y="13" width="8" height="7" rx="1.5"/><rect x="13" y="13" width="8" height="7" rx="1.5"/><path d="M6 6.4v2.4l2-1.2z"/>',
  },
  {
    title: "Auto Skip Intro & Recap",
    description:
      "One-tap skip buttons in the player, plus an offline cache that skips intros for you.",
    icon: '<path d="M5 6l7 6-7 6z"/><path d="M13 6l7 6-7 6z"/>',
  },
  {
    title: "Explain Button",
    description:
      "Tap any word in the dialogue for dictionary lookups and Wikipedia explanations.",
    icon: '<path d="M4 5h9M8.5 3v2c0 3.5-2 6.5-4.5 8"/><path d="M6 9c1 2.5 3 4.5 5.5 5.5"/><path d="M13 21l4.5-9L22 21M14.8 17h5.4"/>',
  },
  {
    title: "Library Insights",
    description:
      "Collection size, storage, runtime, watch progress and weekly activity in one dashboard.",
    icon: '<path d="M4 20h16"/><path d="M7 20v-6M12 20V8M17 20v-9"/>',
  },
  {
    title: "Modern Material 3 UI",
    description:
      "Expressive motion, morphing controls, 16 themes, and 10-foot Android TV support.",
    icon: '<rect x="3" y="5" width="18" height="14" rx="3"/><path d="M10 9.5v5l4.5-2.5z"/>',
  },
  {
    title: "Subtitles & Online Search",
    description:
      "External tracks, OpenSubtitles and optional SubSource search, styling, and pinch-to-resize.",
    icon: '<rect x="3" y="5" width="18" height="14" rx="2"/><path d="M7 12h4M7 15h7"/>',
  },
  {
    title: "Advanced Config",
    description: "Full mpv.conf, input.conf and Lua script support.",
    icon: '<path d="M4 8h16M4 16h16"/><circle cx="9" cy="8" r="2"/><circle cx="15" cy="16" r="2"/>',
  },
  {
    title: "Picture-in-Picture",
    description: "Keep watching while you multitask.",
    icon: '<rect x="3" y="4" width="18" height="12" rx="2"/><rect x="13" y="16" width="8" height="5" rx="1"/>',
  },
  {
    title: "Background Playback",
    description: "Audio-only mode for music and podcasts.",
    icon: '<path d="M3 11l9-7 9 7"/><path d="M6 10v9h12v-9"/>',
  },
  {
    title: "Network Streaming",
    description: "Open URLs plus SMB, FTP and WebDAV.",
    icon: '<circle cx="12" cy="12" r="2"/><path d="M8.5 8.5a5 5 0 000 7M15.5 8.5a5 5 0 010 7M5.5 5.5a9 9 0 000 13M18.5 5.5a9 9 0 010 13"/>',
  },
  {
    title: "File Management",
    description: "Folder & tree views, playlists, history, resume.",
    icon: '<path d="M3 7a2 2 0 012-2h4l2 2h8a2 2 0 012 2v9a2 2 0 01-2 2H5a2 2 0 01-2-2z"/>',
  },
  {
    title: "Private & Ad-Free",
    description: "No trackers, no ads, no unnecessary permissions.",
    icon: '<rect x="5" y="10" width="14" height="10" rx="2"/><path d="M8 10V7a4 4 0 018 0v3"/>',
  },
];

/** Extra capabilities from the README, shown on /features. */
export const moreFeatures: string[] = [
  "Android TV & Google TV support with Leanback banner and full D-Pad remote navigation",
  "Hardware-accelerated, high-quality playback through libmpv and Media3 (Dolby Vision)",
  "One-Handed Thumb Arc quick menu, Seek Undo pill, and \"What Did They Say?\" Clarify Rewind",
  "Fine-Scrubbing Gear Shift (0.5× / 0.25×) and chapter-boundary haptic ticks",
  "Dark-Room Comfort mode, Smart Subtitle Contrast Boost, and per-series track language memory",
  "Spoiler-Free Show Mode, Motion Preview on cards, and color-matched Movie & Series Detail pages",
  "Tap-to-preview MediaInfo technical sheets and Play Next / Add to Queue actions",
  "Gesture controls, zoom, and screen orientation controls",
  "Chapters, playlists, playback history, and resume support",
  "Local media browsing with folder and tree views",
  "Custom mpv configuration, scripts, and advanced playback options",
  "Custom Theme Studio (My Canvas) with color pickers and live previews",
  "Media information and metadata caching",
];
