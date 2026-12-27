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

export const FALLBACK_RELEASES: VusicRelease[] = [
  {
    tagName: "v1.5.4",
    name: "Vusic 1.5.4",
    publishedAt: "2026-12-02T08:58:02Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.4",
    isLatest: true,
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
    highlights: [
      {
        group: "Added",
        items: [
          "Unified quota-based radio mixer enforcing 25% seed / 40% similar / 25% genre & era / 10% discovery across 10, 20, 30, and 50 track batches.",
          "Collaborator-aware anti-clumping spacing (max 1 consecutive primary artist) while keeping names like Above & Beyond and Lil Nas X intact.",
          "Profile-scoped random song fetches and parallel multi-tier server radio fetching across Navidrome, OpenSubsonic, Jellyfin, Google Drive, and Offline.",
        ],
      },
      {
        group: "Fixed",
        items: [
          "Resolved local and Google Drive radio double-append race condition (1 + 50 songs instead of 101).",
          "Anchored radio batch appends on the original seed track with consistent artist spacing across batch boundaries.",
        ],
      },
    ],
  },
  {
    tagName: "v1.5.3",
    name: "Vusic 1.5.3",
    publishedAt: "2026-12-01T22:54:28Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.3",
    highlights: [
      {
        group: "Added",
        items: [
          "Multi-account Google Drive sign-in with forced account chooser and explicit 403 / access_denied handling.",
          "Start radio support for Google Drive tracks, albums, and artists via 4-tier OfflineRadio.",
          "Two-stage automatic server fallback (#1 to #2 live profile) with a 30 s circuit-breaker cooldown.",
          "Deduplicated 9-provider lyrics roster with full-screen drag-to-reorder priority and TalkBack move actions.",
          "Hide mini-player in Settings toggle under Appearance & Layout.",
        ],
      },
      {
        group: "Fixed",
        items: [
          "Unified Empty and Data rendering in Library Playlists List/Grid modes.",
          "Smoothed ServerProfileCard collapse animations and enabled direct drag on collapsed server pills.",
        ],
      },
    ],
  },
  {
    tagName: "v1.5.2",
    name: "Vusic 1.5.2",
    publishedAt: "2026-11-28T13:59:25Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.2",
    highlights: [
      {
        group: "Added",
        items: [
          "Read-only Google Drive backend using Credential Manager + AuthorizationClient (drive.readonly) with single-flight token refresh.",
          "HTTP Range tag, embedded artwork (<= 2 MB), and lyrics extraction including 64-bit M4A tail moov atoms.",
          "Cross-server local playlists with .m3u / .m3u8 import and 2x2 collage artwork.",
        ],
      },
    ],
  },
  {
    tagName: "v1.5.1",
    name: "Vusic 1.5.1",
    publishedAt: "2026-11-26T13:20:21Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.1",
    highlights: [
      {
        group: "Notes",
        items: [
          "Multi-server profile refinements, stability updates, and federation polish.",
        ],
      },
    ],
  },
  {
    tagName: "v1.5.0",
    name: "Vusic 1.5.0",
    publishedAt: "2026-11-24T10:47:17Z",
    htmlUrl: "https://github.com/vyrdez/vusic/releases/tag/v1.5.0",
    highlights: [
      {
        group: "Notes",
        items: [
          "Expanded multi-backend architecture adding Jellyfin and OpenSubsonic federation alongside Navidrome.",
        ],
      },
    ],
  },
];

export const BACKENDS = [
  {
    name: "Navidrome",
    badge: "Native + OpenSubsonic",
    description:
      "Connect self-hosted Navidrome instances with encrypted credentials, ReplayGain metadata, instant mixes, and scrobbling.",
  },
  {
    name: "OpenSubsonic",
    badge: "Subsonic API v1.16+",
    description:
      "Compatible with Gonic, Ampache, LMS, and other servers implementing the public OpenSubsonic API specification.",
  },
  {
    name: "Jellyfin",
    badge: "Direct audio stream",
    description:
      "Stream albums, artists, and track-level InstantMix radio straight from your Jellyfin server alongside Subsonic profiles.",
  },
  {
    name: "Google Drive",
    badge: "Read-only · drive.readonly",
    description:
      "Indexes and streams your own audio folders using read-only OAuth access and HTTP Range tag parsing. Vusic never edits, uploads, or deletes Drive files.",
  },
  {
    name: "Device Files",
    badge: "Offline local library",
    description:
      "Browse and play local Songs, Albums, and Artists stored on Android without any server account required.",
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
  { label: "Seed artist", pct: 25, color: "#9BA9FF", note: "Spaced evenly, never slot 0 when non-seed exists" },
  { label: "Similar artists", pct: 40, color: "#7CE8B9", note: "Track-level InstantMix & OpenSubsonic similarity" },
  { label: "Genre & era", pct: 25, color: "#F6B48F", note: "Matches primary genre within ±10 year window" },
  { label: "Library discovery", pct: 10, color: "#7DD3FC", note: "Profile-scoped randoms with anti-clumping caps" },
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
