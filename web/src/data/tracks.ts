export interface LyricLine {
  time: number;
  text: string;
}

export interface ShowcaseTrack {
  id: string;
  title: string;
  artist: string;
  album: string;
  backend: "Navidrome" | "Jellyfin" | "Google Drive" | "Device Files";
  provider: string;
  durationSec: number;
  initialTimeSec: number;
  context: string;
  codec: string;
  coverSrc: string;
  coverAlt: string;
  theme: {
    label: string;
    accent: string;
    accentSoft: string;
    accentGlow: string;
    accentSurface: string;
    accentDeep: string;
    accentOn: string;
  };
  lyrics: LyricLine[];
}

export const SHOWCASE_TRACKS: ShowcaseTrack[] = [
  {
    id: "pine-and-static",
    title: "Pine & Static",
    artist: "Alder Run",
    album: "Northbound Tapes",
    backend: "Navidrome",
    provider: "BetterLyrics · Synced",
    durationSec: 222,
    initialTimeSec: 46,
    context: "Playing from Radio · Navidrome",
    codec: "FLAC · 964 kbps",
    coverSrc: "/covers/pine-and-static.png",
    coverAlt: "Misty pine forest at dawn in deep forest emerald tones",
    theme: {
      label: "Forest Emerald",
      accent: "#9adbb9",
      accentSoft: "rgba(154, 219, 185, 0.16)",
      accentGlow: "rgba(74, 158, 122, 0.28)",
      accentSurface: "#152e25",
      accentDeep: "#0b1713",
      accentOn: "#061810",
    },
    lyrics: [
      { time: 0, text: "Low fog sits across the timberline" },
      { time: 16, text: "Radio hums along the wet highway" },
      { time: 30, text: "Cedar smoke and cold coffee in the cab" },
      { time: 44, text: "Every mile softens the static in my head" },
      { time: 60, text: "Mile markers fading in the rearview glass" },
      { time: 76, text: "Hold the dial steady till the rain breaks" },
      { time: 94, text: "Morning climbs slowly past the ridge" },
      { time: 112, text: "We leave the city noise behind us" },
    ],
  },
  {
    id: "amber-avenue",
    title: "Amber Avenue",
    artist: "Nora Hale",
    album: "After Five",
    backend: "Google Drive",
    provider: "LRCLIB · Synced",
    durationSec: 218,
    initialTimeSec: 38,
    context: "Playing from Drive · Read-only",
    codec: "M4A · 320 kbps",
    coverSrc: "/covers/amber-avenue.png",
    coverAlt: "Golden hour sunlight reflecting across ocean waves and wet sand",
    theme: {
      label: "Warm Terracotta",
      accent: "#f2b893",
      accentSoft: "rgba(242, 184, 147, 0.16)",
      accentGlow: "rgba(214, 126, 78, 0.28)",
      accentSurface: "#2e1b14",
      accentDeep: "#160d0a",
      accentOn: "#1b0d07",
    },
    lyrics: [
      { time: 0, text: "Late sun leans across the brick facade" },
      { time: 16, text: "Puddles mirror windows turning gold" },
      { time: 32, text: "Bakery shutters rattle down the block" },
      { time: 48, text: "Two blocks left before the streetlights wake" },
      { time: 64, text: "Footsteps echo slower after rain" },
      { time: 82, text: "Keep this quiet hour in your pocket" },
      { time: 100, text: "Nothing urgent waiting past the bend" },
    ],
  },
  {
    id: "midnight-harbor",
    title: "Midnight Harbor",
    artist: "The Glass Tides",
    album: "Channel Lights",
    backend: "Jellyfin",
    provider: "Unison · Synced",
    durationSec: 245,
    initialTimeSec: 52,
    context: "Playing from InstantMix · Jellyfin",
    codec: "Opus · 256 kbps",
    coverSrc: "/covers/midnight-harbor.png",
    coverAlt: "Long wooden pier leading across calm twilight water beneath a dusk sky",
    theme: {
      label: "Harbor Slate",
      accent: "#a8b7ff",
      accentSoft: "rgba(168, 183, 255, 0.16)",
      accentGlow: "rgba(96, 120, 210, 0.26)",
      accentSurface: "#181d38",
      accentDeep: "#0c0f1e",
      accentOn: "#0a0d1c",
    },
    lyrics: [
      { time: 0, text: "Pier lamps tremble on the outgoing tide" },
      { time: 18, text: "Ferry horns travel half a mile inland" },
      { time: 34, text: "Salt wind threads between the parked cars" },
      { time: 50, text: "We stay parked till the harbor clears" },
      { time: 68, text: "Low chords drift out past the breakwater" },
      { time: 86, text: "One bright beacon marking where to turn" },
      { time: 104, text: "Hold the quiet till the engine cools" },
    ],
  },
  {
    id: "quiet-frequencies",
    title: "Quiet Frequencies",
    artist: "Kite & Loom",
    album: "Concrete Studies",
    backend: "Device Files",
    provider: "Local data · Embedded",
    durationSec: 256,
    initialTimeSec: 40,
    context: "Playing from Device Files",
    codec: "FLAC · 1,140 kbps",
    coverSrc: "/covers/quiet-frequencies.png",
    coverAlt: "High-contrast monochrome brutalist concrete building facade against a black sky",
    theme: {
      label: "Monochrome Slate",
      accent: "#d4dce5",
      accentSoft: "rgba(212, 220, 229, 0.14)",
      accentGlow: "rgba(148, 163, 184, 0.2)",
      accentSurface: "#1c2026",
      accentDeep: "#0e1014",
      accentOn: "#0b0d10",
    },
    lyrics: [
      { time: 0, text: "Rain settles softly on the studio floor" },
      { time: 18, text: "Low strings hum against the window glass" },
      { time: 36, text: "Every quiet room holds its own echo" },
      { time: 52, text: "Waiting for the next chord to arrive" },
      { time: 72, text: "Keep the signal clean, keep the tape rolling" },
      { time: 94, text: "Fade out slow across the open concrete" },
    ],
  },
];

export type PlayerBgStyle = "default" | "gradient" | "blur";
