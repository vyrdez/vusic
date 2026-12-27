"use client";

import Image from "next/image";
import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import {
  Check,
  ChevronDown,
  ChevronRight,
  Download,
  Heart,
  MoreVertical,
  Pause,
  Play,
  Repeat,
  Save,
  Share2,
  Shuffle,
  SkipBack,
  SkipForward,
  X,
} from "lucide-react";
import { useDynamicTheme } from "@/components/DynamicThemeProvider";
import { SHOWCASE_TRACKS, type PlayerBgStyle } from "@/data/tracks";
import { RELEASES_URL } from "@/data/vusic";
import { cn, formatBytes, formatTime } from "@/lib/utils";

interface HeroPlaygroundProps {
  latestVersion: string;
  downloadUrl?: string;
  apkSizeBytes?: number;
}

const BG_STYLES: { id: PlayerBgStyle; label: string }[] = [
  { id: "default", label: "Default" },
  { id: "gradient", label: "Gradient" },
  { id: "blur", label: "Blur" },
];

export function HeroPlayground({
  latestVersion,
  downloadUrl,
  apkSizeBytes,
}: HeroPlaygroundProps) {
  const { activeTrack, setActiveTrackId, nextTrack, prevTrack, bgStyle, setBgStyle } =
    useDynamicTheme();
  const [tab, setTab] = useState<"song" | "lyrics">("song");
  const [playing, setPlaying] = useState(true);
  const [elapsed, setElapsed] = useState(activeTrack.initialTimeSec);
  const [favorites, setFavorites] = useState<Record<string, boolean>>({
    "pine-and-static": true,
  });
  const [saved, setSaved] = useState<Record<string, boolean>>({});
  const [downloaded, setDownloaded] = useState<Record<string, boolean>>({
    "pine-and-static": true,
  });
  const [shareCopied, setShareCopied] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [shuffleOn, setShuffleOn] = useState(false);
  const [repeatOn, setRepeatOn] = useState(false);
  const [inView, setInView] = useState(true);
  const [reducedMotion, setReducedMotion] = useState(false);
  const phoneRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setElapsed(activeTrack.initialTimeSec);
    setMenuOpen(false);
  }, [activeTrack]);

  useEffect(() => {
    const mq = window.matchMedia("(prefers-reduced-motion: reduce)");
    setReducedMotion(mq.matches);
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener("change", onChange);
    return () => mq.removeEventListener("change", onChange);
  }, []);

  useEffect(() => {
    const el = phoneRef.current;
    if (!el || typeof IntersectionObserver === "undefined") return;
    const observer = new IntersectionObserver(
      (entries) => {
        setInView(entries[0]?.isIntersecting ?? true);
      },
      { threshold: 0.1 },
    );
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    if (!playing || !inView || reducedMotion) return;
    const id = window.setInterval(() => {
      setElapsed((prev) => (prev + 1 >= activeTrack.durationSec ? 0 : prev + 1));
    }, 1000);
    return () => window.clearInterval(id);
  }, [playing, inView, reducedMotion, activeTrack.durationSec]);

  const activeLyricIdx = useMemo(() => {
    let idx = 0;
    for (let i = 0; i < activeTrack.lyrics.length; i++) {
      if (elapsed >= activeTrack.lyrics[i].time) {
        idx = i;
      } else {
        break;
      }
    }
    return idx;
  }, [elapsed, activeTrack.lyrics]);

  const isFavorite = Boolean(favorites[activeTrack.id]);
  const isSaved = Boolean(saved[activeTrack.id]);
  const isDownloaded = Boolean(downloaded[activeTrack.id]);
  const progressPct = Math.min(100, (elapsed / activeTrack.durationSec) * 100);
  const primaryHref = downloadUrl ?? RELEASES_URL;
  const sizeLabel = apkSizeBytes ? formatBytes(apkSizeBytes) : "16.8 MB";

  function handleShare() {
    const text = `${activeTrack.title} - ${activeTrack.artist}`;
    navigator.clipboard?.writeText(text).catch(() => {});
    setShareCopied(true);
    window.setTimeout(() => setShareCopied(false), 1600);
  }

  return (
    <section className="hero-stage border-b border-white/[0.08]">
      <div className="mx-auto grid max-w-7xl items-center gap-12 px-4 pb-16 pt-10 sm:px-6 lg:grid-cols-12 lg:gap-12 lg:px-8 lg:pb-24 lg:pt-14">
        {/* Left editorial column */}
        <div className="min-w-0 lg:col-span-7">
          <p className="inline-flex items-center gap-2 whitespace-nowrap font-mono text-[12px] tracking-tight text-[#9b9fa8]">
            <span className="text-[#f4f4f6]">{latestVersion}</span>
            <span aria-hidden="true">·</span>
            <span>GPL-3.0</span>
            <span aria-hidden="true">·</span>
            <span>Android 8.0+</span>
          </p>

          <h1
            className="mt-4 font-bold leading-[1.06] tracking-[-0.035em] text-[#f4f4f6]"
            style={{ fontSize: "clamp(2.15rem, 1.35rem + 2.8vw, 3.85rem)" }}
          >
            One native Android player for your own music.
          </h1>

          <p className="mt-5 max-w-2xl text-[17px] leading-[1.65] text-[#a7abb4]">
            Connect Navidrome, OpenSubsonic, Jellyfin, read-only Google Drive folders, or local
            device files. Written in Kotlin and Jetpack Compose with artwork-tinted dynamic
            themes, 9-provider synced lyrics, and offline caching.
          </p>

          <div className="mt-8 flex flex-wrap items-center gap-3">
            <a
              href={primaryHref}
              className="pressable pressable-cta inline-flex min-h-[50px] items-center gap-2.5 whitespace-nowrap rounded-full bg-[#f4f4f6] px-6 text-[15px] font-semibold text-[#09090b]"
            >
              <Download className="h-4.5 w-4.5 shrink-0" aria-hidden="true" />
              <span>Download {latestVersion} APK</span>
              <span className="rounded-full bg-black/10 px-2 py-0.5 font-mono text-[12px] font-medium">
                {sizeLabel}
              </span>
            </a>

            <Link
              href="/docs"
              className="pressable pressable-ghost inline-flex min-h-[50px] items-center whitespace-nowrap rounded-full border border-white/[0.16] px-6 text-[15px] font-medium text-[#f4f4f6]"
            >
              Setup guide
            </Link>
          </div>

          <p className="mt-4 text-[13px] text-[#8d929c]">
            No ads. No telemetry. No developer backend.{" "}
            <Link
              href="/privacy"
              className="text-[#c9cdd4] underline decoration-white/25 underline-offset-2 hover:text-[#f4f4f6]"
            >
              Privacy policy
            </Link>
          </p>

          {/* Spacious 2x2 Track Option Pills (container-query driven) */}
          <div className="mt-10 border-t border-white/[0.09] pt-6">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
              <p className="text-[13px] font-medium text-[#c9cdd4]">
                Preview Dynamic Theme V2
              </p>
              <p className="font-mono text-[12px] text-[#8d929c]">
                {activeTrack.theme.label}
              </p>
            </div>

            <div className="track-grid-wrap mt-3.5">
              <div
                role="group"
                aria-label="Preview dynamic artwork theme"
                className="track-grid"
              >
                {SHOWCASE_TRACKS.map((track) => {
                  const selected = track.id === activeTrack.id;
                  return (
                    <button
                      key={track.id}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => setActiveTrackId(track.id)}
                      className={cn(
                        "pressable theme-surface flex min-h-[72px] w-full items-center gap-3.5 rounded-2xl border px-4 py-3 text-left",
                        selected
                          ? "bg-white/[0.06] text-[#f4f4f6]"
                          : "border-white/[0.09] bg-[#111114] text-[#b5b9c2]",
                      )}
                      style={
                        selected
                          ? {
                              borderColor: track.theme.accent,
                              backgroundColor: track.theme.accentSoft,
                            }
                          : undefined
                      }
                    >
                      <Image
                        src={track.coverSrc}
                        alt=""
                        width={48}
                        height={48}
                        className="h-12 w-12 shrink-0 rounded-xl border border-white/15 object-cover"
                      />
                      <span className="min-w-0 flex-1">
                        <span className="block truncate text-[15px] font-semibold leading-snug text-[#f4f4f6]">
                          {track.title}
                        </span>
                        <span className="mt-0.5 block truncate text-[12px] text-[#9b9fa8]">
                          {track.artist} · {track.backend}
                        </span>
                      </span>
                      {selected ? (
                        <span
                          className="inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-full"
                          style={{
                            backgroundColor: track.theme.accent,
                            color: track.theme.accentOn,
                          }}
                          aria-label="Selected"
                        >
                          <Check className="h-3.5 w-3.5 stroke-[2.5]" aria-hidden="true" />
                        </span>
                      ) : null}
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </div>

        {/* Right: 1-to-1 Vusic NowPlayingScreen replica */}
        <div ref={phoneRef} className="flex flex-col items-center lg:col-span-5">
          <div
            className="phone-shell relative w-full max-w-[348px] rounded-[42px] border border-white/[0.14] bg-[#0a0a0c] p-[8px]"
            style={{
              boxShadow: "0 36px 80px -28px rgba(0, 0, 0, 0.9), inset 0 1px 0 rgba(255,255,255,0.12)",
            }}
          >
            <div
              className="theme-surface relative flex min-h-[640px] flex-col overflow-hidden rounded-[34px] text-white"
              style={{
                backgroundColor:
                  bgStyle === "default" ? "#0f0f0f" : activeTrack.theme.accentDeep,
              }}
            >
              {/* Backdrop layer matching Vusic Default / Gradient / Blur */}
              {bgStyle === "gradient" ? (
                <div
                  className="pointer-events-none absolute inset-0 transition-opacity duration-500"
                  style={{
                    background: `linear-gradient(180deg, ${activeTrack.theme.accentSurface} 0%, #0f0f0f 85%)`,
                  }}
                  aria-hidden="true"
                />
              ) : null}

              {bgStyle === "blur" ? (
                <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
                  <Image
                    src={activeTrack.coverSrc}
                    alt=""
                    fill
                    sizes="348px"
                    className="scale-125 object-cover opacity-55 blur-[14px]"
                  />
                  <div
                    className="absolute inset-0"
                    style={{
                      background: `linear-gradient(180deg, rgba(10,10,12,0.34) 0%, ${activeTrack.theme.accentDeep}cc 68%, ${activeTrack.theme.accentDeep}ee 100%)`,
                    }}
                  />
                </div>
              ) : null}

              {/* Foreground content */}
              <div className="relative z-10 flex flex-1 flex-col px-4 pt-3">
                {/* Android status bar */}
                <div className="flex items-center justify-between px-1.5 text-[11px] font-medium text-white/80">
                  <span className="tabular-nums">9:41</span>
                  <span
                    className="h-3.5 w-3.5 rounded-full bg-black/80 ring-1 ring-white/10"
                    aria-hidden="true"
                  />
                  <span className="font-mono text-[10px] tracking-tight text-white/70">
                    {activeTrack.codec.split(" ")[0]}
                  </span>
                </div>

                {/* Top row: collapse far left, Song|Lyrics capsule centered, options far right */}
                <div className="relative mt-2.5 flex h-11 items-center">
                  <button
                    type="button"
                    aria-label="Reset to Song tab"
                    onClick={() => {
                      setTab("song");
                      setMenuOpen(false);
                    }}
                    className="pressable inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-white/85"
                  >
                    <ChevronDown className="h-5 w-5" aria-hidden="true" />
                  </button>

                  <div className="flex flex-1 justify-center">
                    <div
                      role="tablist"
                      aria-label="Player view"
                      className="relative grid w-[142px] grid-cols-2 rounded-full bg-white/[0.15] p-[3px]"
                    >
                      <span
                        className="pointer-events-none absolute inset-y-[3px] left-[3px] w-[calc(50%-3px)] rounded-full transition-transform duration-300"
                        style={{
                          backgroundColor: "var(--player-accent)",
                          transform: tab === "lyrics" ? "translateX(100%)" : "translateX(0%)",
                          transitionTimingFunction: "var(--ease-out)",
                        }}
                        aria-hidden="true"
                      />
                      <button
                        type="button"
                        role="tab"
                        aria-selected={tab === "song"}
                        onClick={() => setTab("song")}
                        className="pressable relative z-10 min-h-[30px] rounded-full text-[13px] font-medium"
                        style={{
                          color: tab === "song" ? "var(--player-accent-on)" : "rgba(255,255,255,0.78)",
                        }}
                      >
                        Song
                      </button>
                      <button
                        type="button"
                        role="tab"
                        aria-selected={tab === "lyrics"}
                        onClick={() => setTab("lyrics")}
                        className="pressable relative z-10 min-h-[30px] rounded-full text-[13px] font-medium"
                        style={{
                          color:
                            tab === "lyrics" ? "var(--player-accent-on)" : "rgba(255,255,255,0.78)",
                        }}
                      >
                        Lyrics
                      </button>
                    </div>
                  </div>

                  <button
                    type="button"
                    aria-label="Track details"
                    aria-expanded={menuOpen}
                    onClick={() => setMenuOpen((o) => !o)}
                    className="pressable inline-flex h-10 w-10 shrink-0 items-center justify-center rounded-full text-white/85"
                  >
                    {menuOpen ? (
                      <X className="h-4.5 w-4.5" aria-hidden="true" />
                    ) : (
                      <MoreVertical className="h-5 w-5" aria-hidden="true" />
                    )}
                  </button>

                  {menuOpen ? (
                    <div className="absolute right-1 top-11 z-30 w-56 rounded-2xl border border-white/15 bg-[#16161a] p-3.5 text-[12px] shadow-2xl">
                      <p className="font-semibold text-white">{activeTrack.album}</p>
                      <p className="mt-1 text-white/70">Source: {activeTrack.backend}</p>
                      <p className="text-white/70">Stream: {activeTrack.codec}</p>
                      <p className="text-white/70">Lyrics: {activeTrack.provider}</p>
                      <p className="mt-1.5 font-mono text-[11px] text-white/55">
                        ReplayGain: Peak-limited
                      </p>
                    </div>
                  ) : null}
                </div>

                {/* Song tab (1-to-1 with NowPlayingScreen.kt) */}
                {tab === "song" ? (
                  <div className="mt-4 flex flex-1 flex-col items-center">
                    <div className="relative aspect-square w-[86%] max-w-[262px] overflow-hidden rounded-[16px] shadow-[0_18px_40px_-14px_rgba(0,0,0,0.7)]">
                      <Image
                        src={activeTrack.coverSrc}
                        alt={activeTrack.coverAlt}
                        fill
                        sizes="262px"
                        priority
                        className="object-cover"
                      />
                    </div>

                    {/* Centered Title Row with balanced spacer + ChevronRight */}
                    <div className="mt-4 flex w-full items-center">
                      <span className="h-9 w-9 shrink-0" aria-hidden="true" />
                      <h2 className="min-w-0 flex-1 truncate text-center font-[family-name:var(--font-sans)] text-[20px] font-semibold tracking-[-0.02em] text-white">
                        {activeTrack.title}
                      </h2>
                      <button
                        type="button"
                        aria-label="Go to album details"
                        onClick={() => setMenuOpen((o) => !o)}
                        className="pressable inline-flex h-9 w-9 shrink-0 items-center justify-center rounded-full text-white/70"
                      >
                        <ChevronRight className="h-5 w-5" aria-hidden="true" />
                      </button>
                    </div>

                    {/* Centered Artist */}
                    <p className="-mt-0.5 truncate text-center text-[14px] text-white/70">
                      {activeTrack.artist}
                    </p>

                    {/* Exact NpChipsRow: Favorite / Save / Share / Download */}
                    <div className="no-scrollbar mt-4 flex w-full items-center justify-center gap-1.5 overflow-x-auto px-0.5 pb-1">
                      <button
                        type="button"
                        aria-pressed={isFavorite}
                        onClick={() =>
                          setFavorites((prev) => ({
                            ...prev,
                            [activeTrack.id]: !prev[activeTrack.id],
                          }))
                        }
                        className="pressable inline-flex shrink-0 items-center gap-1 rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium whitespace-nowrap"
                        style={{ color: isFavorite ? "#ff6b6b" : "#ffffff" }}
                      >
                        <Heart
                          className={cn("h-3 w-3 shrink-0", isFavorite && "fill-current")}
                          aria-hidden="true"
                        />
                        <span>{isFavorite ? "Favorited" : "Favorite"}</span>
                      </button>

                      <button
                        type="button"
                        aria-pressed={isSaved}
                        onClick={() =>
                          setSaved((prev) => ({
                            ...prev,
                            [activeTrack.id]: !prev[activeTrack.id],
                          }))
                        }
                        className="pressable inline-flex shrink-0 items-center gap-1 rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium whitespace-nowrap text-white"
                      >
                        <Save className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span>{isSaved ? "Saved" : "Save"}</span>
                      </button>

                      <button
                        type="button"
                        onClick={handleShare}
                        className="pressable inline-flex shrink-0 items-center gap-1 rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium whitespace-nowrap text-white"
                      >
                        <Share2 className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span>{shareCopied ? "Copied" : "Share"}</span>
                      </button>

                      <button
                        type="button"
                        aria-pressed={isDownloaded}
                        onClick={() =>
                          setDownloaded((prev) => ({
                            ...prev,
                            [activeTrack.id]: !prev[activeTrack.id],
                          }))
                        }
                        className="pressable inline-flex shrink-0 items-center gap-1 rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium whitespace-nowrap text-white"
                      >
                        {isDownloaded ? (
                          <Check className="h-3 w-3 shrink-0" aria-hidden="true" />
                        ) : (
                          <Download className="h-3 w-3 shrink-0" aria-hidden="true" />
                        )}
                        <span>{isDownloaded ? "Offline" : "Download"}</span>
                      </button>
                    </div>
                  </div>
                ) : (
                  /* Lyrics tab (1-to-1 with lyrics-fullscreen.png) */
                  <div className="lyrics-edge-fade mt-3 flex flex-1 flex-col overflow-hidden px-1">
                    <div
                      className="space-y-5 pt-20 transition-transform duration-300"
                      style={{
                        transform: `translateY(-${Math.max(0, activeLyricIdx - 1) * 62}px)`,
                        transitionTimingFunction: "var(--ease-out)",
                      }}
                    >
                      {activeTrack.lyrics.map((line, i) => {
                        const dist = Math.abs(i - activeLyricIdx);
                        const isActive = i === activeLyricIdx;
                        const opacity = isActive ? 1 : dist === 1 ? 0.56 : dist === 2 ? 0.3 : 0.14;
                        return (
                          <button
                            key={`${activeTrack.id}-${line.time}`}
                            type="button"
                            onClick={() => setElapsed(line.time)}
                            className="block w-full text-center transition-opacity duration-200"
                            style={{ opacity }}
                          >
                            <span
                              className={cn(
                                "block leading-snug tracking-[-0.015em]",
                                isActive
                                  ? "text-[21px] font-bold text-white"
                                  : "text-[17px] font-medium text-white/95",
                              )}
                            >
                              {line.text}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                )}

                {/* Shared SeekBar & Transport controls */}
                <div className="mt-auto px-1 pt-3">
                  <input
                    type="range"
                    aria-label="Playback position"
                    min={0}
                    max={activeTrack.durationSec}
                    value={elapsed}
                    onChange={(e) => setElapsed(Number(e.target.value))}
                    className="vusic-scrubber w-full"
                    style={{
                      background: `linear-gradient(to right, #ffffff 0%, #ffffff ${progressPct}%, rgba(255,255,255,0.28) ${progressPct}%, rgba(255,255,255,0.28) 100%)`,
                      height: "4px",
                      borderRadius: "999px",
                    }}
                  />
                  <div className="mt-1 flex items-center justify-between font-mono text-[11px] text-white/70 tabular-nums">
                    <span>{formatTime(elapsed)}</span>
                    <span>{formatTime(activeTrack.durationSec)}</span>
                  </div>

                  <div className="mt-3 flex items-center justify-between">
                    <button
                      type="button"
                      aria-label="Shuffle"
                      aria-pressed={shuffleOn}
                      onClick={() => setShuffleOn((s) => !s)}
                      className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full"
                      style={{ color: shuffleOn ? "var(--player-accent)" : "rgba(255,255,255,0.72)" }}
                    >
                      <Shuffle className="h-[18px] w-[18px]" />
                    </button>
                    <button
                      type="button"
                      aria-label="Previous track"
                      onClick={prevTrack}
                      className="pressable inline-flex h-11 w-11 items-center justify-center rounded-full text-white"
                    >
                      <SkipBack className="h-5.5 w-5.5 fill-current" />
                    </button>
                    <button
                      type="button"
                      aria-label={playing ? "Pause preview" : "Play preview"}
                      onClick={() => setPlaying((p) => !p)}
                      className="pressable theme-surface inline-flex h-[58px] w-[58px] items-center justify-center rounded-full shadow-md"
                      style={{
                        backgroundColor: "var(--player-accent)",
                        color: "var(--player-accent-on)",
                      }}
                    >
                      {playing ? (
                        <Pause className="h-6 w-6 fill-current" />
                      ) : (
                        <Play className="h-6 w-6 translate-x-[1px] fill-current" />
                      )}
                    </button>
                    <button
                      type="button"
                      aria-label="Next track"
                      onClick={nextTrack}
                      className="pressable inline-flex h-11 w-11 items-center justify-center rounded-full text-white"
                    >
                      <SkipForward className="h-5.5 w-5.5 fill-current" />
                    </button>
                    <button
                      type="button"
                      aria-label="Repeat"
                      aria-pressed={repeatOn}
                      onClick={() => setRepeatOn((r) => !r)}
                      className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full"
                      style={{ color: repeatOn ? "var(--player-accent)" : "rgba(255,255,255,0.72)" }}
                    >
                      <Repeat className="h-[18px] w-[18px]" />
                    </button>
                  </div>
                </div>

                {/* Exact collapsed QueueSheet peek strip (36dp x 4dp handle + Playing from...) */}
                <div className="mt-4 flex flex-col items-center pb-3 pt-2">
                  <span
                    className="h-1 w-9 rounded-full bg-white/40"
                    aria-hidden="true"
                  />
                  <p className="mt-2.5 truncate text-center text-[11px] font-medium text-white/65">
                    {activeTrack.context}
                  </p>
                </div>
              </div>
            </div>
          </div>

          {/* Spacious Backdrop Mode Control */}
          <div
            role="group"
            aria-label="Player backdrop mode"
            className="mt-5 inline-flex items-center gap-1 rounded-full border border-white/[0.12] bg-[#111114] p-1"
          >
            <span className="px-3 text-[12px] font-medium text-[#8d929c]">Backdrop</span>
            {BG_STYLES.map((style) => {
              const active = bgStyle === style.id;
              return (
                <button
                  key={style.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setBgStyle(style.id)}
                  className={cn(
                    "pressable min-h-[36px] rounded-full px-3.5 text-[13px] font-medium",
                    active ? "bg-[#f4f4f6] text-[#09090b]" : "text-[#9b9fa8]",
                  )}
                >
                  {style.label}
                </button>
              );
            })}
          </div>
          <p className="mt-2 text-center text-[12px] text-[#787d87]">
            Simulated playback preview — no audio plays
          </p>
        </div>
      </div>
    </section>
  );
}
