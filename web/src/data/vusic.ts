export const SITE_URL = "https://vusic.vyrde.site";
export const REPO_URL = "https://github.com/vyrdez/vusic";
export const RELEASES_URL = "https://github.com/vyrdez/vusic/releases";
export const ISSUES_URL = "https://github.com/vyrdez/vusic/issues";
export const SECURITY_URL = "https://github.com/vyrdez/vusic/security/advisories/new";
export const LICENSE_URL = "https://github.com/vyrdez/vusic/blob/main/LICENSE";
export const CONTACT_EMAIL = "vyrdez@gmail.com";
export const PACKAGE_ID = "com.feishin.mobile";
export const SIGNING_CERT_SHA256 =
  "33:99:ED:FC:E8:D6:82:E4:B1:99:D8:0A:A2:6D:6B:09:2B:78:EF:BE:C9:29:77:F9:49:1F:27:97:BD:CC:66:2C";

export const EFFECTIVE_DATE = "December 27, 2026";

export interface ReleaseAsset {
  name: string;
  size: number;
  url: string;
  digest?: string;
}

export interface VusicRelease {
  tagName: string;
  name: string;
  publishedAt: string;
  htmlUrl: string;
  isLatest?: boolean;
  arm64Apk?: ReleaseAsset;
  arm64Sha?: ReleaseAsset;
  x86Apk?: ReleaseAsset;
  x86Sha?: ReleaseAsset;
  highlights: {
    group: "Added" | "Fixed" | "Notes";
    items: string[];
  }[];
}

export interface ReleaseHighlights {
  group: "Added" | "Fixed" | "Notes";
  items: string[];
}

export const FRIENDLY_RELEASE_NOTES: Record<string, ReleaseHighlights[]> = {
  "v1.6.0": [
    {
      group: "Fixed",
      items: [
        "Google Drive songs now show accurate track lengths and fill in missing durations automatically during playback.",
        "Improved search across multiple servers so duplicate songs merge cleanly into one result.",
        "Turned-off server profiles now stay completely disconnected in the background, with better fallback when opening albums and artists.",
        "Toggling a lyrics provider off now takes effect immediately and clears its old cached lyrics.",
        "Mobile data and Wi-Fi quality settings now apply consistently—including metered hotspots—and Google Drive songs play in their original file quality.",
        "Removed unnecessary pull-to-refresh on the Downloads tab and calmed the update checker animations.",
      ],
    },
  ],
  "v1.5.5": [
    {
      group: "Added",
      items: [
        "Built-in app updates: check for new versions right inside Settings and download them with automatic file verification.",
        "Optional auto-check and Wi-Fi-only auto-download controls, plus a compact banner when an update is ready.",
      ],
    },
  ],
  "v1.5.4": [
    {
      group: "Added",
      items: [
        "More balanced radio queues with a better mix of the artist you started from, similar artists, matching genres, and fresh picks.",
        "Prevents the same artist from playing back-to-back, even on collaborations.",
      ],
    },
    {
      group: "Fixed",
      items: [
        "Fixed a bug that added double the songs when starting radio on Google Drive or local music.",
      ],
    },
  ],
  "v1.5.3": [
    {
      group: "Added",
      items: [
        "Sign in with multiple Google accounts for Google Drive and start radio directly from Drive songs, albums, and artists.",
        "Automatic backup server switching if your main server goes offline.",
        "Updated lyrics list with 9 sources you can drag to reorder, plus a setting to hide the mini-player inside Settings.",
      ],
    },
    {
      group: "Fixed",
      items: [
        "Smoother server card animations and cleaner empty playlist views.",
      ],
    },
  ],
  "v1.5.2": [
    {
      group: "Added",
      items: [
        "Added read-only Google Drive support so you can browse and stream music stored in your Drive folders.",
        "Automatic song tags, album art, and embedded lyrics loading without downloading full files first.",
        "Local playlists that combine songs from any source, with .m3u playlist import.",
      ],
    },
  ],
  "v1.5.1": [
    {
      group: "Added",
      items: [
        "Added Jellyfin server support including playlists, favorites, lyrics, and play history.",
        "Redesigned Server & Account management, Add/Edit Server screens, and the first-time sign-in flow.",
        "Added source filtering in Library so you can view music from one server at a time.",
      ],
    },
  ],
  "v1.5.0": [
    {
      group: "Added",
      items: [
        "Added support for connecting multiple music servers at once, including OpenSubsonic servers.",
        "Added a local Device Files mode so you can use Vusic without any server account.",
        "Kept server credentials, downloads, and offline actions separated cleanly per account.",
      ],
    },
  ],
  "v1.4.2": [
    {
      group: "Fixed",
      items: [
        "Blended the bottom \"Playing from\" bar smoothly into the Now Playing background across all themes.",
        "Tapping a song inside a searched or filtered list now queues the full list from that song instead of only matching items.",
      ],
    },
  ],
};

export const FALLBACK_RELEASES: VusicRelease[] = [
  {
    tagName: "v1.6.0",
    name: "Vusic 1.6.0",
    publishedAt: "2026-12-30T11:21:19Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.6.0",
    isLatest: true,
    highlights: FRIENDLY_RELEASE_NOTES["v1.6.0"],
  },
  {
    tagName: "v1.5.5",
    name: "Vusic 1.5.5",
    publishedAt: "2026-12-30T09:40:26Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.5",
    highlights: FRIENDLY_RELEASE_NOTES["v1.5.5"],
  },
  {
    tagName: "v1.5.4",
    name: "Vusic 1.5.4",
    publishedAt: "2026-12-02T08:58:02Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.4",
    arm64Apk: {
      name: "Vusic-1.5.4-arm64-v8a.apk",
      size: 17592071,
      url: "https://github.com/vyrdez/vusic/releases/download/v1.5.4/Vusic-1.5.4-arm64-v8a.apk",
      digest: "a9dd8626a541003037a1a2979097add5e05a2af1c47e33c12b9d2ab170398314",
    },
    arm64Sha: {
      name: "Vusic-1.5.4-arm64-v8a.apk.sha256",
      size: 91,
      url: "https://github.com/vyrdez/vusic/releases/download/v1.5.4/Vusic-1.5.4-arm64-v8a.apk.sha256",
    },
    x86Apk: {
      name: "Vusic-1.5.4-x86_64.apk",
      size: 17591177,
      url: "https://github.com/vyrdez/vusic/releases/download/v1.5.4/Vusic-1.5.4-x86_64.apk",
      digest: "169c7f6f7a224e65835485b77c9487aa8dd390c4bdd866524a2539128499b3d6",
    },
    x86Sha: {
      name: "Vusic-1.5.4-x86_64.apk.sha256",
      size: 88,
      url: "https://github.com/vyrdez/vusic/releases/download/v1.5.4/Vusic-1.5.4-x86_64.apk.sha256",
    },
    highlights: FRIENDLY_RELEASE_NOTES["v1.5.4"],
  },
  {
    tagName: "v1.5.3",
    name: "Vusic 1.5.3",
    publishedAt: "2026-12-01T22:54:28Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.3",
    highlights: FRIENDLY_RELEASE_NOTES["v1.5.3"],
  },
  {
    tagName: "v1.5.2",
    name: "Vusic 1.5.2",
    publishedAt: "2026-11-28T13:59:25Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.2",
    highlights: FRIENDLY_RELEASE_NOTES["v1.5.2"],
  },
  {
    tagName: "v1.5.1",
    name: "Vusic 1.5.1",
    publishedAt: "2026-11-26T13:20:21Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.1",
    highlights: FRIENDLY_RELEASE_NOTES["v1.5.1"],
  },
  {
    tagName: "v1.5.0",
    name: "Vusic 1.5.0",
    publishedAt: "2026-11-24T10:47:17Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.0",
    highlights: FRIENDLY_RELEASE_NOTES["v1.5.0"],
  },
  {
    tagName: "v1.4.2",
    name: "Vusic 1.4.2",
    publishedAt: "2026-11-19T05:53:28Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.4.2",
    highlights: FRIENDLY_RELEASE_NOTES["v1.4.2"],
  },
];

export const BACKENDS = [
  {
    name: "Navidrome",
    badge: "Native",
    description: "Full sync, ReplayGain, mixes, and scrobbling.",
  },
  {
    name: "OpenSubsonic",
    badge: "API v1.16+",
    description: "Works with Gonic, Ampache, and LMS servers.",
  },
  {
    name: "Jellyfin",
    badge: "Direct stream",
    description: "Albums, artists, and InstantMix radio.",
  },
  {
    name: "Google Drive",
    badge: "Read-only",
    description: "Stream your own folders. Never edits or deletes files.",
  },
  {
    name: "Device Files",
    badge: "Local",
    description: "Play offline audio stored on your phone.",
  },
] as const;

export const LYRICS_PROVIDERS = [
  {
    name: "Local data",
    detail: "Embedded server lyrics, audio file tags, and Drive metadata",
  },
  {
    name: "BetterLyrics",
    detail: "Word- and syllable-synced TTML lyrics",
  },
  {
    name: "Unison",
    detail: "Crowdsourced word, line, and plain lyrics",
  },
  {
    name: "BiniLyrics",
    detail: "Word- and syllable-synced TTML",
  },
  {
    name: "Lyprio",
    detail: "Word/line timing and transliterations",
  },
  {
    name: "lrc.red",
    detail: "Word- and line-timed TTML",
  },
  {
    name: "Musixmatch",
    detail: "Word- and line-synced lyrics",
  },
  {
    name: "LRCLIB",
    detail: "Community database of line-synced and plain lyrics",
  },
  {
    name: "KuGou",
    detail: "Line-synced LRC (strong for Asian & CJK tracks; unofficial service)",
  },
] as const;

export const RADIO_QUOTAS = [
  { label: "Seed artist", pct: 25, color: "#9BA9FF" },
  { label: "Similar artists", pct: 40, color: "#7CE8B9" },
  { label: "Genre & era", pct: 25, color: "#F6B48F" },
  { label: "Discovery", pct: 10, color: "#7DD3FC" },
] as const;

export const ANDROID_PERMISSIONS = [
  {
    permission: "INTERNET",
    purpose: "Stream audio from your configured servers or Google Drive, fetch cover art, and optionally look up lyrics.",
  },
  {
    permission: "ACCESS_NETWORK_STATE",
    purpose: "Detect Wi-Fi vs. mobile data to apply your per-network bitrate, auto-cache, and download rules.",
  },
  {
    permission: "FOREGROUND_SERVICE",
    purpose: "Keep active media playback and user-started downloads running reliably when you leave the app.",
  },
  {
    permission: "FOREGROUND_SERVICE_MEDIA_PLAYBACK",
    purpose: "Required by Android 14+ for continuous background audio playback via Media3 PlayerService.",
  },
  {
    permission: "FOREGROUND_SERVICE_DATA_SYNC",
    purpose: "Required by Android 14+ for WorkManager offline track downloads with HTTP Range resume.",
  },
  {
    permission: "WAKE_LOCK",
    purpose: "Prevent audio stuttering when the screen is off during playback or active downloads.",
  },
  {
    permission: "BLUETOOTH (API <= 30)",
    purpose: "Handle legacy Bluetooth headset routing and media button events on Android 8–11.",
  },
  {
    permission: "MODIFY_AUDIO_SETTINGS",
    purpose: "Support audio focus, volume-ramp crossfade, and peak-limited ReplayGain volume scaling.",
  },
  {
    permission: "POST_NOTIFICATIONS",
    purpose: "Display media playback controls and download progress notifications on Android 13+.",
  },
  {
    permission: "READ_MEDIA_AUDIO",
    purpose: "Browse and play local audio files in the optional Device Files mode (Android 13+).",
  },
  {
    permission: "READ_EXTERNAL_STORAGE (API <= 32)",
    purpose: "Browse and play local audio files in the optional Device Files mode on Android 8–12.",
  },
] as const;

export const FAQ_ITEMS = [
  {
    question: "How does Vusic access my Google Drive music?",
    answer:
      "Vusic requests the read-only scope (https://www.googleapis.com/auth/drive.readonly) and your basic Google account email to identify the profile. It uses this strictly to list, index metadata via HTTP Range reads, stream, and optionally cache audio files you select. Vusic never modifies, uploads, shares, or deletes anything in your Google Drive, and it complies with the Google API Services User Data Policy, including Limited Use requirements.",
  },
  {
    question: "Does Vusic collect telemetry, run ads, or operate a backend server?",
    answer:
      "No. Vusic has no developer-operated backend, no analytics SDKs, no advertising identifiers, and no crash-reporting trackers. Server credentials and tokens stay on your device inside EncryptedSharedPreferences backed by the Android Keystore, with android:allowBackup set to false.",
  },
  {
    question: "What gets sent when online lyrics lookup is enabled?",
    answer:
      "Only the current song's title, artist, album name, and duration are sent to the online lyrics providers you leave enabled. Your server URL, username, password, internal song IDs, and local file paths are never sent. Online lookups are skipped completely in Offline mode or when all online providers are toggled off.",
  },
  {
    question: "Can I use self-signed HTTPS certificates on a home lab server?",
    answer:
      "Yes. Toggle 'Allow self-signed certificate' per profile in Server & Account or Connectivity settings. Note that Android Auto head units use the car's own image loader, so browse artwork may not display on the dashboard when using a self-signed certificate.",
  },
  {
    question: "Which APK should I download and how do I verify it?",
    answer:
      "Download Vusic-<version>-arm64-v8a.apk for virtually all modern Android phones (Android 8.0 / API 26+). The x86_64 APK is intended for emulators only. Every release publishes a .sha256 file so you can verify file integrity and check the official signing certificate fingerprint before installing.",
  },
  {
    question: "How do I delete my data or disconnect Google Drive?",
    answer:
      "Remove any server or Google Drive profile inside Settings → Server & Account (choosing whether to keep or remove offline downloads), clear app storage or uninstall Vusic on Android, and revoke Vusic's OAuth permission anytime at myaccount.google.com/permissions. Full instructions live at /data-deletion.",
  },
] as const;
