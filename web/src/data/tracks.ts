export interface LyricLine {
  time: number;
  text: string;
  romanized?: string;
}

export interface ShowcaseTrack {
  id: string;
  title: string;
  subtitle?: string;
  artist: string;
  album: string;
  backend: "Navidrome" | "Jellyfin" | "Google Drive" | "Device Files";
  provider: string;
  durationSec: number;
  initialTimeSec: number;
  context: string;
  codec: string;
  theme: {
    label: string;
    accent: string;
    accentSoft: string;
    accentGlow: string;
    accentSurface: string;
    accentDeep: string;
    accentOn: string;
    swatch: string;
  };
  artworkVariant: "starlight" | "hourglass" | "lantern" | "horizon";
  lyrics: LyricLine[];
}

export const SHOWCASE_TRACKS: ShowcaseTrack[] = [
  {
    id: "indigo-star",
    title: "流星の声",
    subtitle: "Whisper of the Star",
    artist: "Rokudenashi",
    album: "Demo Mix — Indigo",
    backend: "Navidrome",
    provider: "BetterLyrics · Synced",
    durationSec: 232,
    initialTimeSec: 46,
    context: "Playing from Radio · Navidrome",
    codec: "FLAC · 982 kbps",
    theme: {
      label: "Starlight Indigo",
      accent: "#9BA9FF",
      accentSoft: "rgba(155, 169, 255, 0.16)",
      accentGlow: "rgba(102, 120, 255, 0.28)",
      accentSurface: "#141628",
      accentDeep: "#0D0F1B",
      accentOn: "#090B14",
      swatch: "linear-gradient(135deg, #2B3A8C 0%, #6D7EFF 52%, #E8ECFF 100%)",
    },
    artworkVariant: "starlight",
    lyrics: [
      {
        time: 0,
        text: "静かな夜空が",
        romanized: "shizuka na yozora ga",
      },
      {
        time: 14,
        text: "遠くで揺れている",
        romanized: "tooku de yurete iru",
      },
      {
        time: 28,
        text: "消えそうな光も",
        romanized: "kiesou na hikari mo",
      },
      {
        time: 42,
        text: "胸の奥でまだ響いてる",
        romanized: "mune no oku de mada hibiiteru",
      },
      {
        time: 56,
        text: "言葉にならない願いを",
        romanized: "kotoba ni naranai negai o",
      },
      {
        time: 72,
        text: "この音に預けて眠ろう",
        romanized: "kono oto ni azukete nemurou",
      },
      {
        time: 88,
        text: "朝が来るまでずっと",
        romanized: "asa ga kuru made zutto",
      },
      {
        time: 108,
        text: "流星の跡を辿るように",
        romanized: "ryuusei no ato o tadoru you ni",
      },
    ],
  },
  {
    id: "emerald-glass",
    title: "ゆずれない",
    subtitle: "Unyielding",
    artist: "Chiai Fujikawa",
    album: "Demo Mix — Emerald",
    backend: "Jellyfin",
    provider: "LRCLIB · Synced",
    durationSec: 242,
    initialTimeSec: 38,
    context: "Playing from Cached · Jellyfin",
    codec: "Opus · 256 kbps",
    theme: {
      label: "Seafoam Emerald",
      accent: "#7CE8B9",
      accentSoft: "rgba(124, 232, 185, 0.14)",
      accentGlow: "rgba(52, 211, 153, 0.24)",
      accentSurface: "#0F211C",
      accentDeep: "#0A1512",
      accentOn: "#06140F",
      swatch: "linear-gradient(135deg, #164438 0%, #4BB593 58%, #CFF7E6 100%)",
    },
    artworkVariant: "hourglass",
    lyrics: [
      {
        time: 0,
        text: "砂時計が静かに落ちる",
        romanized: "sunadokei ga shizuka ni ochiru",
      },
      {
        time: 16,
        text: "振り返る暇もなく",
        romanized: "furikaeru hima mo naku",
      },
      {
        time: 34,
        text: "守りたいものだけを",
        romanized: "mamoritai mono dake o",
      },
      {
        time: 52,
        text: "両手いっぱいに抱きしめた",
        romanized: "ryoute ippai ni dakishimeta",
      },
      {
        time: 70,
        text: "風向きが変わっても",
        romanized: "kazamuki ga kawatte mo",
      },
      {
        time: 88,
        text: "この声だけは消えない",
        romanized: "kono koe dake wa kienai",
      },
      {
        time: 108,
        text: "もう一度歩き出すから",
        romanized: "mou ichido arukidasu kara",
      },
    ],
  },
  {
    id: "amber-dusk",
    title: "晩餐歌",
    subtitle: "Bansanka",
    artist: "tuki.",
    album: "Demo Mix — Warm Dusk",
    backend: "Google Drive",
    provider: "KuGou · Synced",
    durationSec: 217,
    initialTimeSec: 32,
    context: "Playing from Drive · Read-only",
    codec: "M4A · 320 kbps",
    theme: {
      label: "Warm Amber",
      accent: "#F6B48F",
      accentSoft: "rgba(246, 180, 143, 0.15)",
      accentGlow: "rgba(245, 158, 11, 0.24)",
      accentSurface: "#231713",
      accentDeep: "#150E0C",
      accentOn: "#180D08",
      swatch: "linear-gradient(135deg, #5C2C1C 0%, #D97E54 55%, #FDE2D1 100%)",
    },
    artworkVariant: "lantern",
    lyrics: [
      {
        time: 0,
        text: "灯りが揺れる窓辺で",
        romanized: "akari ga yureru madobe de",
      },
      {
        time: 16,
        text: "小さな約束を交わす",
        romanized: "chiisana yakusoku o kawasu",
      },
      {
        time: 29,
        text: "不器用な優しささえ",
        romanized: "bukiyou na yasashisa sae",
      },
      {
        time: 46,
        text: "今なら少しわかる気がする",
        romanized: "ima nara sukoshi wakaru ki ga suru",
      },
      {
        time: 64,
        text: "夜風に溶けるメロディ",
        romanized: "yokaze ni tokeru merodi",
      },
      {
        time: 84,
        text: "明日もここで笑っていよう",
        romanized: "ashita mo koko de waratte iyou",
      },
    ],
  },
  {
    id: "slate-horizon",
    title: "Nocturne in Glass",
    subtitle: "Acoustic Session",
    artist: "Kiasmos",
    album: "Demo Mix — Horizon",
    backend: "Device Files",
    provider: "Local data · Embedded",
    durationSec: 268,
    initialTimeSec: 54,
    context: "Playing from Device Files · Offline",
    codec: "FLAC · 1,140 kbps",
    theme: {
      label: "Arctic Slate",
      accent: "#7DD3FC",
      accentSoft: "rgba(125, 211, 252, 0.14)",
      accentGlow: "rgba(56, 189, 248, 0.22)",
      accentSurface: "#101B24",
      accentDeep: "#0A1117",
      accentOn: "#05121B",
      swatch: "linear-gradient(135deg, #163A4E 0%, #38BDF8 56%, #E0F2FE 100%)",
    },
    artworkVariant: "horizon",
    lyrics: [
      { time: 0, text: "Rain settles softly on the studio floor" },
      { time: 18, text: "Low strings hum against the window glass" },
      { time: 36, text: "Every quiet room holds its own echo" },
      { time: 52, text: "Waiting for the next chord to arrive" },
      { time: 72, text: "Keep the signal clean, keep the tape rolling" },
      { time: 94, text: "Fade out slow across the open tide" },
    ],
  },
];

export type PlayerBgStyle = "default" | "gradient" | "blur";
