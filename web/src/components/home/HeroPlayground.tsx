"use client";

import Link from "next/link";
import { useEffect, useMemo, useRef, useState } from "react";
import {
  ChevronDown,
  Download,
  HardDriveDownload,
  Heart,
  Languages,
  Pause,
  Play,
  Repeat,
  Shuffle,
  SkipBack,
  SkipForward,
} from "lucide-react";
import { useDynamicTheme } from "@/components/DynamicThemeProvider";
import { TrackArtwork } from "@/components/home/TrackArtwork";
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
  const [favorite, setFavorite] = useState(true);
  const [romanize, setRomanize] = useState(true);
  const [inView, setInView] = useState(true);
  const [reducedMotion, setReducedMotion] = useState(false);
  const phoneRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    setElapsed(activeTrack.initialTimeSec);
  }, [activeTrack]);

  useEffect(() => {
    const mq = window.matchMedia("(prefers-reduced-motion: reduce)");
    setReducedMotion(mq.matches);
    const onChange = (e: MediaQueryListEvent) => setReducedMotion(e.matches);
    mq.addEventListener("change", onChange);
    return () => mq.removeEventListener("change", onChange);
  }, []);

  // Pause simulated playback timer when off-screen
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

  const progressPct = Math.min(100, (elapsed / activeTrack.durationSec) * 100);
  const primaryHref = downloadUrl ?? RELEASES_URL;
  const sizeLabel = apkSizeBytes ? formatBytes(apkSizeBytes) : "16.8 MB";

  const phoneBgStyle = useMemo(() => {
    if (bgStyle === "default") {
      return { background: "#111114" };
    }
    if (bgStyle === "gradient") {
      return {
        background: `linear-gradient(180deg, ${activeTrack.theme.accentSurface} 0%, #0d0d11 72%)`,
      };
    }
    return {
      background: `radial-gradient(110% 80% at 50% 18%, ${activeTrack.theme.accentGlow} 0%, ${activeTrack.theme.accentSurface} 52%, ${activeTrack.theme.accentDeep} 100%)`,
    };
  }, [bgStyle, activeTrack.theme]);

  return (
    <section className="relative overflow-hidden border-b border-white/[0.06]">
      <div className="hero-ambient pointer-events-none absolute inset-0" aria-hidden="true" />

      <div className="relative mx-auto grid max-w-7xl items-center gap-14 px-4 pb-20 pt-12 sm:px-6 lg:grid-cols-12 lg:gap-10 lg:px-8 lg:pb-28 lg:pt-16">
        {/* Left editorial column */}
        <div className="lg:col-span-7">
          <div className="inline-flex flex-wrap items-center gap-x-2 gap-y-1 whitespace-nowrap rounded-full border border-white/12 bg-white/[0.04] px-3.5 py-1.5 text-[12px] font-medium text-[#d4d7dc] sm:text-[13px]">
            <span className="font-mono text-[#f5f5f7]">{latestVersion}</span>
            <span className="text-white/25" aria-hidden="true">·</span>
            <span>GPL-3.0</span>
            <span className="text-white/25" aria-hidden="true">·</span>
            <span>Android 8.0+</span>
          </div>

          <h1 className="mt-6 text-[clamp(2.35rem,5vw,4.1rem)] font-bold leading-[1.06] tracking-[-0.035em] text-[#f5f5f7]">
            Your music library, built for the player it deserves.
          </h1>

          <p className="mt-5 max-w-2xl text-[17px] leading-[1.65] text-[#b4b9c0] sm:text-[18px]">
            A native Kotlin and Jetpack Compose player for Navidrome, OpenSubsonic, Jellyfin,
            read-only Google Drive folders, and local device files—with artwork-tinted dynamic
            themes, 9-provider synced lyrics, and smart offline caching.
          </p>

          <div className="mt-8 flex flex-wrap items-center gap-3.5">
            <a
              href={primaryHref}
              className="accent-pill-glow pressable pressable-accent inline-flex min-h-[50px] items-center gap-2.5 rounded-full px-6 text-[15px] font-semibold"
              style={{
                backgroundColor: "var(--accent)",
                color: "var(--accent-on)",
              }}
            >
              <Download className="h-4.5 w-4.5" aria-hidden="true" />
              <span>Download {latestVersion} APK</span>
              <span className="rounded-full bg-black/15 px-2 py-0.5 font-mono text-[12px] font-medium">
                {sizeLabel}
              </span>
            </a>

            <Link
              href="/docs"
              className="pressable pressable-ghost inline-flex min-h-[50px] items-center rounded-full border border-white/14 bg-white/[0.03] px-6 text-[15px] font-medium text-[#f5f5f7]"
            >
              Setup guide
            </Link>
          </div>

          <p className="mt-3.5 text-[13px] text-[#8f969e]">
            No ads. No telemetry. No developer backend.{" "}
            <Link
              href="/privacy"
              className="text-[#c8cdd4] underline decoration-white/25 underline-offset-2 hover:text-[#f5f5f7]"
            >
              Read our privacy policy
            </Link>
          </p>

          {/* Dynamic Theme V2 Track Switcher */}
          <div className="mt-10 border-t border-white/[0.08] pt-6">
            <p className="text-[12px] font-semibold uppercase tracking-[0.08em] text-[#8f969e]">
              Try Dynamic Theme V2 — select a track to re-tint the page
            </p>
            <div
              role="group"
              aria-label="Preview dynamic artwork theme"
              className="mt-3 grid grid-cols-2 gap-2.5 sm:flex sm:flex-wrap"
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
                      "pressable theme-surface flex min-h-[46px] items-center gap-2.5 rounded-2xl border px-3 py-2 text-left",
                      selected
                        ? "border-white/25 bg-white/[0.09] text-[#f5f5f7]"
                        : "border-white/[0.08] bg-white/[0.025] text-[#b4b9c0]",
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
                    <span
                      className="h-6 w-6 shrink-0 rounded-lg border border-white/20"
                      style={{ background: track.theme.swatch }}
                      aria-hidden="true"
                    />
                    <span className="min-w-0">
                      <span className="block truncate text-[13px] font-semibold leading-tight text-[#f5f5f7]">
                        {track.title}
                      </span>
                      <span className="block truncate text-[11px] text-[#9aa0a6]">
                        {track.backend}
                      </span>
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        {/* Right interactive Vusic phone playground */}
        <div ref={phoneRef} className="flex flex-col items-center lg:col-span-5">
          <div
            className="relative w-full max-w-[336px] rounded-[42px] border border-white/[0.16] bg-[#0b0b0e] p-[8px]"
            style={{
              boxShadow:
                "0 40px 90px -28px rgba(0, 0, 0, 0.92), 0 0 80px -24px var(--accent-glow), inset 0 1px 0 rgba(255,255,255,0.16)",
              transition: "box-shadow 450ms var(--ease-out)",
            }}
          >
            <div
              className="theme-surface relative flex h-[624px] flex-col overflow-hidden rounded-[34px] px-5 pb-4 pt-3.5"
              style={phoneBgStyle}
            >
              {/* Status bar / top chrome */}
              <div className="flex items-center justify-between text-[11px] font-medium text-white/75">
                <span className="tabular-nums">9:41</span>
                <span
                  className="h-3.5 w-3.5 rounded-full bg-black/75 ring-1 ring-white/10"
                  aria-hidden="true"
                />
                <span className="font-mono text-[10px] tracking-tight text-white/65">
                  {activeTrack.codec.split(" ")[0]}
                </span>
              </div>

              {/* Player top toggle (Song | Lyrics) */}
              <div className="mt-4 flex items-center justify-between">
                <span
                  className="inline-flex h-8 w-8 items-center justify-center rounded-full text-white/70"
                  aria-hidden="true"
                >
                  <ChevronDown className="h-4.5 w-4.5" />
                </span>

                <div
                  role="tablist"
                  aria-label="Player view"
                  className="relative grid w-[144px] grid-cols-2 rounded-full border border-white/10 bg-black/30 p-0.5"
                >
                  <span
                    className="pointer-events-none absolute inset-y-0.5 left-0.5 w-[calc(50%-2px)] rounded-full transition-transform duration-200"
                    style={{
                      backgroundColor: "var(--accent)",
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
                    className={cn(
                      "pressable relative z-10 min-h-[30px] rounded-full text-[12px] font-semibold",
                      tab === "song" ? "text-[#090b14]" : "text-white/75",
                    )}
                    style={tab === "song" ? { color: "var(--accent-on)" } : undefined}
                  >
                    Song
                  </button>
                  <button
                    type="button"
                    role="tab"
                    aria-selected={tab === "lyrics"}
                    onClick={() => setTab("lyrics")}
                    className={cn(
                      "pressable relative z-10 min-h-[30px] rounded-full text-[12px] font-semibold",
                      tab === "lyrics" ? "text-[#090b14]" : "text-white/75",
                    )}
                    style={tab === "lyrics" ? { color: "var(--accent-on)" } : undefined}
                  >
                    Lyrics
                  </button>
                </div>

                <button
                  type="button"
                  aria-label={favorite ? "Remove from favorites" : "Add to favorites"}
                  aria-pressed={favorite}
                  onClick={() => setFavorite((f) => !f)}
                  className="pressable inline-flex h-8 w-8 items-center justify-center rounded-full text-white/80"
                >
                  <Heart
                    className={cn("h-4 w-4", favorite && "fill-current")}
                    style={favorite ? { color: "var(--accent)" } : undefined}
                  />
                </button>
              </div>

              {/* View body */}
              {tab === "song" ? (
                <div className="mt-4 flex min-h-0 flex-1 flex-col">
                  <div className="mx-auto w-[84%] max-w-[240px]">
                    <TrackArtwork variant={activeTrack.artworkVariant} />
                  </div>

                  <div className="mt-4 flex items-center justify-between gap-2.5">
                    <div className="min-w-0">
                      <h2 className="truncate text-[19px] font-semibold leading-tight tracking-[-0.02em] text-white">
                        {activeTrack.title}
                      </h2>
                      <p className="mt-0.5 truncate text-[13px] text-white/70">
                        {activeTrack.artist}
                        {activeTrack.subtitle ? (
                          <span className="text-white/50"> · {activeTrack.subtitle}</span>
                        ) : null}
                      </p>
                    </div>
                    <span className="shrink-0 rounded-full border border-white/12 bg-black/25 px-2.5 py-1 text-[10px] font-medium text-white/80">
                      {activeTrack.backend}
                    </span>
                  </div>

                  {/* Quick pill row */}
                  <div className="mt-3 flex items-center gap-2">
                    <span className="inline-flex items-center gap-1.5 rounded-full border border-white/12 bg-white/[0.08] px-3 py-1.5 text-[11px] font-medium text-white/85">
                      <HardDriveDownload className="h-3 w-3" aria-hidden="true" />
                      Cached
                    </span>
                    <button
                      type="button"
                      onClick={() => setTab("lyrics")}
                      className="pressable inline-flex items-center gap-1.5 rounded-full border border-white/12 bg-white/[0.05] px-3 py-1.5 text-[11px] font-medium text-white/85"
                    >
                      Synced lyrics
                    </button>
                  </div>
                </div>
              ) : (
                <div className="mt-4 flex flex-1 flex-col overflow-hidden">
                  <div className="flex items-center justify-between gap-2 pb-2">
                    <span className="truncate text-[11px] font-medium text-white/60">
                      {activeTrack.provider}
                    </span>
                    {activeTrack.lyrics.some((l) => l.romanized) ? (
                      <button
                        type="button"
                        aria-pressed={romanize}
                        onClick={() => setRomanize((r) => !r)}
                        className={cn(
                          "pressable inline-flex min-h-[28px] items-center gap-1 rounded-full border px-2.5 text-[11px] font-medium",
                          romanize
                            ? "border-white/25 bg-white/15 text-white"
                            : "border-white/10 bg-black/25 text-white/65",
                        )}
                      >
                        <Languages className="h-3 w-3" aria-hidden="true" />
                        <span>Romanize</span>
                      </button>
                    ) : null}
                  </div>

                  <div className="relative flex-1 overflow-hidden">
                    <div
                      className="space-y-4 pt-16 transition-transform duration-300"
                      style={{
                        transform: `translateY(-${Math.max(0, activeLyricIdx - 1) * 56}px)`,
                        transitionTimingFunction: "var(--ease-out)",
                      }}
                    >
                      {activeTrack.lyrics.map((line, i) => {
                        const dist = Math.abs(i - activeLyricIdx);
                        const isActive = i === activeLyricIdx;
                        const opacity = isActive ? 1 : dist === 1 ? 0.56 : dist === 2 ? 0.3 : 0.16;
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
                                  ? "text-[20px] font-semibold text-white"
                                  : "text-[16px] font-medium text-white/90",
                              )}
                            >
                              {line.text}
                            </span>
                            {romanize && line.romanized ? (
                              <span className="mt-0.5 block text-[11px] font-normal text-white/75">
                                {line.romanized}
                              </span>
                            ) : null}
                          </button>
                        );
                      })}
                    </div>
                  </div>
                </div>
              )}

              {/* Scrubber & transport */}
              <div className="mt-auto pt-3">
                <input
                  type="range"
                  aria-label="Playback position"
                  min={0}
                  max={activeTrack.durationSec}
                  value={elapsed}
                  onChange={(e) => setElapsed(Number(e.target.value))}
                  className="vusic-scrubber w-full"
                  style={{
                    background: `linear-gradient(to right, var(--ink) 0%, var(--ink) ${progressPct}%, rgba(255,255,255,0.2) ${progressPct}%, rgba(255,255,255,0.2) 100%)`,
                    height: "4px",
                    borderRadius: "999px",
                  }}
                />
                <div className="mt-1.5 flex items-center justify-between font-mono text-[11px] text-white/65 tabular-nums">
                  <span>{formatTime(elapsed)}</span>
                  <span>{formatTime(activeTrack.durationSec)}</span>
                </div>

                <div className="mt-3 flex items-center justify-between px-1">
                  <button
                    type="button"
                    aria-label="Shuffle"
                    onClick={nextTrack}
                    className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full text-white/65"
                  >
                    <Shuffle className="h-4 w-4" />
                  </button>
                  <button
                    type="button"
                    aria-label="Previous track"
                    onClick={prevTrack}
                    className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full text-white"
                  >
                    <SkipBack className="h-5 w-5 fill-current" />
                  </button>
                  <button
                    type="button"
                    aria-label={playing ? "Pause preview" : "Play preview"}
                    onClick={() => setPlaying((p) => !p)}
                    className="pressable theme-surface inline-flex h-14 w-14 items-center justify-center rounded-full shadow-lg"
                    style={{
                      backgroundColor: "var(--accent)",
                      color: "var(--accent-on)",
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
                    className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full text-white"
                  >
                    <SkipForward className="h-5 w-5 fill-current" />
                  </button>
                  <button
                    type="button"
                    aria-label="Repeat"
                    onClick={() => setElapsed(0)}
                    className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full text-white/65"
                  >
                    <Repeat className="h-4 w-4" />
                  </button>
                </div>

                <p className="mt-3 text-center text-[11px] text-white/55">
                  {activeTrack.context}
                </p>
              </div>
            </div>
          </div>

          {/* Background style switcher (Default / Gradient / Blur) */}
          <div className="mt-4 inline-flex items-center gap-1 rounded-full border border-white/10 bg-white/[0.03] p-1">
            <span className="px-2.5 text-[11px] font-medium text-[#8f969e]">Backdrop</span>
            {BG_STYLES.map((style) => {
              const active = bgStyle === style.id;
              return (
                <button
                  key={style.id}
                  type="button"
                  aria-pressed={active}
                  onClick={() => setBgStyle(style.id)}
                  className={cn(
                    "pressable min-h-[32px] rounded-full px-3 text-[12px] font-medium",
                    active ? "bg-white/[0.14] text-[#f5f5f7]" : "text-[#9aa0a6]",
                  )}
                >
                  {style.label}
                </button>
              );
            })}
          </div>
          <p className="mt-2 text-center text-[11px] text-[#787e86]">
            Interactive UI preview — simulated playback, no audio plays
          </p>
        </div>
      </div>
    </section>
  );
}
