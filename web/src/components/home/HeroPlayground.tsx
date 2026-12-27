"use client";

import Image from "next/image";
import Link from "next/link";
import { useCallback, useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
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
import { SHOWCASE_TRACKS } from "@/data/tracks";
import { RELEASES_URL } from "@/data/vusic";
import { saveRouteScroll } from "@/lib/scrollMemory";
import { cn, formatBytes, formatTime } from "@/lib/utils";

interface HeroPlaygroundProps {
  latestVersion: string;
  downloadUrl?: string;
  apkSizeBytes?: number;
}

interface HighlightRect {
  x: number;
  y: number;
  w: number;
  h: number;
  ready: boolean;
}

export function HeroPlayground({
  latestVersion,
  downloadUrl,
  apkSizeBytes,
}: HeroPlaygroundProps) {
  const {
    activeTrack,
    setActiveTrackId,
    nextTrack,
    prevTrack,
    tab,
    setTab,
    playing,
    setPlaying,
    elapsed,
    setElapsed,
    favorites,
    toggleFavorite,
    saved,
    toggleSaved,
    downloaded,
    toggleDownloaded,
    shuffleOn,
    toggleShuffle,
    repeatOn,
    toggleRepeat,
    setPlaygroundInView,
  } = useDynamicTheme();

  const [shareCopied, setShareCopied] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const [highlight, setHighlight] = useState<HighlightRect>({
    x: 0,
    y: 0,
    w: 0,
    h: 0,
    ready: false,
  });
  const [animateHighlight, setAnimateHighlight] = useState(false);

  const phoneRef = useRef<HTMLDivElement>(null);
  const gridRef = useRef<HTMLDivElement>(null);
  const highlightRef = useRef<HTMLSpanElement>(null);
  const cardRefs = useRef<Record<string, HTMLButtonElement | null>>({});

  function handleSelectTrack(track: (typeof SHOWCASE_TRACKS)[number]) {
    // Drive highlight overlay imperatively at 0ms so it glides immediately on click
    const el = cardRefs.current[track.id];
    const hlEl = highlightRef.current;
    if (el && hlEl) {
      hlEl.style.transition =
        "transform 220ms cubic-bezier(0.23, 1, 0.32, 1), width 220ms cubic-bezier(0.23, 1, 0.32, 1), height 220ms cubic-bezier(0.23, 1, 0.32, 1), border-color 240ms ease, background-color 240ms ease, opacity 140ms ease";
      hlEl.style.width = `${el.offsetWidth}px`;
      hlEl.style.height = `${el.offsetHeight}px`;
      hlEl.style.transform = `translate3d(${el.offsetLeft}px, ${el.offsetTop}px, 0)`;
      hlEl.style.borderColor = track.theme.accent;
      hlEl.style.backgroundColor = track.theme.accentSoft;
      hlEl.style.opacity = "1";
    }
    setActiveTrackId(track.id);
  }

  useEffect(() => {
    setMenuOpen(false);
  }, [activeTrack.id]);

  // Measure active track card cleanly inside .track-grid for pure CSS GPU glide
  const measureHighlight = useCallback(() => {
    const el = cardRefs.current[activeTrack.id];
    if (!el) return;
    setHighlight({
      x: el.offsetLeft,
      y: el.offsetTop,
      w: el.offsetWidth,
      h: el.offsetHeight,
      ready: true,
    });
  }, [activeTrack.id]);

  useLayoutEffect(() => {
    measureHighlight();
  }, [measureHighlight]);

  useEffect(() => {
    const raf = window.requestAnimationFrame(() => setAnimateHighlight(true));
    return () => window.cancelAnimationFrame(raf);
  }, []);

  useEffect(() => {
    const gridEl = gridRef.current;
    if (!gridEl || typeof ResizeObserver === "undefined") return;
    const ro = new ResizeObserver(() => measureHighlight());
    ro.observe(gridEl);
    window.addEventListener("resize", measureHighlight);
    return () => {
      ro.disconnect();
      window.removeEventListener("resize", measureHighlight);
    };
  }, [measureHighlight]);

  // Pause simulated playback when scrolled off-screen
  useEffect(() => {
    const el = phoneRef.current;
    if (!el || typeof IntersectionObserver === "undefined") return;
    const observer = new IntersectionObserver(
      (entries) => {
        setPlaygroundInView(entries[0]?.isIntersecting ?? true);
      },
      { threshold: 0.1 },
    );
    observer.observe(el);
    return () => {
      observer.disconnect();
      setPlaygroundInView(false);
    };
  }, [setPlaygroundInView]);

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
              scroll={false}
              onClick={() => saveRouteScroll("/")}
              className="pressable pressable-ghost inline-flex min-h-[50px] items-center whitespace-nowrap rounded-full border border-white/[0.16] px-6 text-[15px] font-medium text-[#f4f4f6]"
            >
              Setup guide
            </Link>
          </div>

          <p className="mt-4 text-[13px] text-[#8d929c]">
            No ads. No telemetry. No developer backend.{" "}
            <Link
              href="/privacy"
              scroll={false}
              onClick={() => saveRouteScroll("/")}
              className="text-[#c9cdd4] underline decoration-white/25 underline-offset-2 hover:text-[#f4f4f6]"
            >
              Privacy policy
            </Link>
          </p>

          {/* Spacious 2x2 Track Option Pills with pure CSS-measured gliding highlight */}
          <div className="mt-10 border-t border-white/[0.09] pt-6">
            <div className="flex flex-wrap items-baseline justify-between gap-2">
              <p className="text-[13px] font-medium text-[#c9cdd4]">
                Preview Dynamic Theme V2
              </p>
              <p className="font-mono text-[12px] text-[#9b9fa8]">
                {activeTrack.theme.label}
              </p>
            </div>

            <div className="track-grid-wrap mt-3.5">
              <div
                ref={gridRef}
                role="group"
                aria-label="Preview dynamic artwork theme"
                className="track-grid"
              >
                {/* Single permanently-mounted gliding highlight overlay (zero layoutId wobble) */}
                <span
                  ref={highlightRef}
                  aria-hidden="true"
                  className="pointer-events-none absolute left-0 top-0 z-10 rounded-2xl border-[1.5px]"
                  style={{
                    width: `${highlight.w}px`,
                    height: `${highlight.h}px`,
                    transform: `translate3d(${highlight.x}px, ${highlight.y}px, 0)`,
                    opacity: highlight.ready ? 1 : 0,
                    borderColor: activeTrack.theme.accent,
                    backgroundColor: activeTrack.theme.accentSoft,
                    transition: animateHighlight
                      ? "transform 220ms cubic-bezier(0.23, 1, 0.32, 1), width 220ms cubic-bezier(0.23, 1, 0.32, 1), height 220ms cubic-bezier(0.23, 1, 0.32, 1), border-color 240ms ease, background-color 240ms ease, opacity 140ms ease"
                      : "none",
                  }}
                />

                {SHOWCASE_TRACKS.map((track) => {
                  const selected = track.id === activeTrack.id;
                  return (
                    <button
                      key={track.id}
                      ref={(node) => {
                        cardRefs.current[track.id] = node;
                      }}
                      type="button"
                      aria-pressed={selected}
                      onClick={() => handleSelectTrack(track)}
                      className="pressable relative flex min-h-[72px] w-full items-center gap-3.5 rounded-2xl border border-white/[0.09] bg-[#111114] px-4 py-3 text-left"
                    >
                      <Image
                        src={track.coverSrc}
                        alt=""
                        width={48}
                        height={48}
                        className="relative z-20 h-12 w-12 shrink-0 rounded-xl border border-white/15 object-cover"
                      />
                      <span className="relative z-20 min-w-0 flex-1">
                        <span className="block truncate text-[15px] font-semibold leading-snug text-[#f4f4f6]">
                          {track.title}
                        </span>
                        <span className="mt-0.5 block truncate text-[12px] text-[#9b9fa8]">
                          {track.artist} · {track.backend}
                        </span>
                      </span>
                      <span className="relative z-20 flex h-6 w-6 shrink-0 items-center justify-center">
                        <span
                          aria-hidden={!selected}
                          className="inline-flex h-6 w-6 items-center justify-center rounded-full"
                          style={{
                            backgroundColor: track.theme.accent,
                            color: track.theme.accentOn,
                            opacity: selected ? 1 : 0,
                            transform: selected ? "scale(1)" : "scale(0.8)",
                            transition:
                              "opacity 200ms cubic-bezier(0.23, 1, 0.32, 1), transform 220ms cubic-bezier(0.23, 1, 0.32, 1)",
                          }}
                        >
                          <Check className="h-3.5 w-3.5 stroke-[2.5]" aria-hidden="true" />
                        </span>
                      </span>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </div>

        {/* Right: FIXED-HEIGHT 1-to-1 Vusic NowPlayingScreen replica */}
        <div ref={phoneRef} className="flex flex-col items-center lg:col-span-5">
          <div
            className="phone-shell relative w-full max-w-[348px] rounded-[42px] border border-white/[0.14] bg-[#0a0a0c] p-[8px]"
            style={{
              boxShadow:
                "0 36px 80px -28px rgba(0, 0, 0, 0.9), inset 0 1px 0 rgba(255,255,255,0.12)",
            }}
          >
            <div
              className="theme-surface relative flex h-[648px] flex-col overflow-hidden rounded-[34px] text-white"
              style={{ backgroundColor: activeTrack.theme.accentDeep }}
            >
              {/* All 4 blurred artwork backdrops pre-mounted for zero-flicker GPU crossfade */}
              <div className="pointer-events-none absolute inset-0 overflow-hidden" aria-hidden="true">
                {SHOWCASE_TRACKS.map((track) => {
                  const isActive = track.id === activeTrack.id;
                  return (
                    <div
                      key={track.id}
                      className="absolute inset-0"
                      style={{
                        opacity: isActive ? 1 : 0,
                        transition: "opacity 420ms cubic-bezier(0.23, 1, 0.32, 1)",
                        willChange: "opacity",
                      }}
                    >
                      <Image
                        src={track.coverSrc}
                        alt=""
                        fill
                        sizes="348px"
                        priority={track.id === SHOWCASE_TRACKS[0].id}
                        className="scale-125 object-cover opacity-55 blur-[14px]"
                      />
                      <div
                        className="absolute inset-0"
                        style={{
                          background: `linear-gradient(180deg, rgba(10,10,12,0.34) 0%, ${track.theme.accentDeep}cc 68%, ${track.theme.accentDeep}ee 100%)`,
                        }}
                      />
                    </div>
                  );
                })}
              </div>

              {/* Foreground content */}
              <div className="relative z-10 flex h-full flex-col px-4 pt-3">
                {/* Android status bar */}
                <div className="flex shrink-0 items-center justify-between px-1.5 text-[11px] font-medium text-white/80">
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
                <div className="relative mt-2.5 flex h-11 shrink-0 items-center">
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
                        className="pointer-events-none absolute inset-y-[3px] left-[3px] w-[calc(50%-3px)] rounded-full"
                        style={{
                          backgroundColor: "var(--player-accent)",
                          transform: tab === "lyrics" ? "translate3d(100%, 0, 0)" : "translate3d(0, 0, 0)",
                          transition:
                            "transform 260ms cubic-bezier(0.23, 1, 0.32, 1), background-color 350ms ease",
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
                          color:
                            tab === "song" ? "var(--player-accent-on)" : "rgba(255,255,255,0.78)",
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

                  {/* Popover using CSS transform/opacity for crisp origin-aware motion */}
                  <div
                    style={{
                      transformOrigin: "top right",
                      opacity: menuOpen ? 1 : 0,
                      transform: menuOpen ? "scale(1) translateY(0)" : "scale(0.96) translateY(-4px)",
                      pointerEvents: menuOpen ? "auto" : "none",
                      transition:
                        "opacity 160ms cubic-bezier(0.23, 1, 0.32, 1), transform 180ms cubic-bezier(0.23, 1, 0.32, 1)",
                    }}
                    className="absolute right-1 top-11 z-30 w-56 rounded-2xl border border-white/15 bg-[#16161a] p-3.5 text-[12px] shadow-2xl"
                  >
                    <p className="font-semibold text-white">{activeTrack.album}</p>
                    <p className="mt-1 text-white/70">Source: {activeTrack.backend}</p>
                    <p className="text-white/70">Stream: {activeTrack.codec}</p>
                    <p className="text-white/70">Lyrics: {activeTrack.provider}</p>
                    <p className="mt-1.5 font-mono text-[11px] text-white/55">
                      ReplayGain: Peak-limited
                    </p>
                  </div>
                </div>

                {/* Dual-mounted fixed-height panels — zero unmount jank, 0px height delta */}
                <div className="relative min-h-0 flex-1 overflow-hidden">
                  {/* Song Panel */}
                  <div
                    aria-hidden={tab !== "song"}
                    className="absolute inset-0 flex flex-col items-center pt-4"
                    style={{
                      opacity: tab === "song" ? 1 : 0,
                      transform:
                        tab === "song" ? "translate3d(0, 0, 0)" : "translate3d(-24px, 0, 0)",
                      pointerEvents: tab === "song" ? "auto" : "none",
                      transition:
                        "opacity 220ms cubic-bezier(0.23, 1, 0.32, 1), transform 260ms cubic-bezier(0.23, 1, 0.32, 1)",
                      willChange: "transform, opacity",
                    }}
                  >
                    {/* All 4 album covers pre-mounted for instant zero-decode crossfade */}
                    <div className="relative aspect-square w-[86%] max-w-[260px] overflow-hidden rounded-[16px] shadow-[0_18px_40px_-14px_rgba(0,0,0,0.7)]">
                      {SHOWCASE_TRACKS.map((track) => {
                        const isActive = track.id === activeTrack.id;
                        return (
                          <div
                            key={track.id}
                            className="absolute inset-0"
                            style={{
                              opacity: isActive ? 1 : 0,
                              transform: isActive ? "scale(1)" : "scale(1.03)",
                              transition:
                                "opacity 320ms cubic-bezier(0.23, 1, 0.32, 1), transform 380ms cubic-bezier(0.23, 1, 0.32, 1)",
                              willChange: "opacity, transform",
                            }}
                          >
                            <Image
                              src={track.coverSrc}
                              alt={isActive ? track.coverAlt : ""}
                              fill
                              sizes="260px"
                              priority
                              className="object-cover"
                            />
                          </div>
                        );
                      })}
                    </div>

                    {/* Centered Title Row */}
                    <div className="mt-4 flex w-full items-center">
                      <span className="h-9 w-9 shrink-0" aria-hidden="true" />
                      <h2 className="min-w-0 flex-1 truncate text-center font-[family-name:var(--font-sans)] text-[20px] font-semibold tracking-[-0.02em] text-white">
                        {activeTrack.title}
                      </h2>
                      <button
                        type="button"
                        aria-label="Go to album details"
                        tabIndex={tab === "song" ? 0 : -1}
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

                    {/* Exact NpChipsRow: Favorite / Save / Share / Offline */}
                    <div className="no-scrollbar mt-4 flex w-full items-center justify-center gap-1.5 overflow-x-auto px-0.5 pb-1">
                      <button
                        type="button"
                        tabIndex={tab === "song" ? 0 : -1}
                        aria-pressed={isFavorite}
                        onClick={() => toggleFavorite(activeTrack.id)}
                        className="pressable inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium"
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
                        tabIndex={tab === "song" ? 0 : -1}
                        aria-pressed={isSaved}
                        onClick={() => toggleSaved(activeTrack.id)}
                        className="pressable inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium text-white"
                      >
                        <Save className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span>{isSaved ? "Saved" : "Save"}</span>
                      </button>

                      <button
                        type="button"
                        tabIndex={tab === "song" ? 0 : -1}
                        onClick={handleShare}
                        className="pressable inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium text-white"
                      >
                        <Share2 className="h-3 w-3 shrink-0" aria-hidden="true" />
                        <span>{shareCopied ? "Copied" : "Share"}</span>
                      </button>

                      <button
                        type="button"
                        tabIndex={tab === "song" ? 0 : -1}
                        aria-pressed={isDownloaded}
                        onClick={() => toggleDownloaded(activeTrack.id)}
                        className="pressable inline-flex shrink-0 items-center gap-1 whitespace-nowrap rounded-[20px] bg-white/[0.14] px-2.5 py-[6px] text-[11px] font-medium text-white"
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

                  {/* Lyrics Panel */}
                  <div
                    aria-hidden={tab !== "lyrics"}
                    className="lyrics-edge-fade absolute inset-0 overflow-hidden px-2"
                    style={{
                      opacity: tab === "lyrics" ? 1 : 0,
                      transform:
                        tab === "lyrics" ? "translate3d(0, 0, 0)" : "translate3d(24px, 0, 0)",
                      pointerEvents: tab === "lyrics" ? "auto" : "none",
                      transition:
                        "opacity 220ms cubic-bezier(0.23, 1, 0.32, 1), transform 260ms cubic-bezier(0.23, 1, 0.32, 1)",
                      willChange: "transform, opacity",
                    }}
                  >
                    <div
                      className="flex flex-col gap-5 pt-[152px]"
                      style={{
                        transform: `translate3d(0, -${activeLyricIdx * 62}px, 0)`,
                        transition: "transform 300ms cubic-bezier(0.23, 1, 0.32, 1)",
                      }}
                    >
                      {activeTrack.lyrics.map((line, i) => {
                        const dist = Math.abs(i - activeLyricIdx);
                        const isActive = i === activeLyricIdx;
                        const opacity = isActive
                          ? 1
                          : dist === 1
                            ? 0.56
                            : dist === 2
                              ? 0.28
                              : 0.14;
                        return (
                          <button
                            key={`${activeTrack.id}-${line.time}`}
                            type="button"
                            tabIndex={tab === "lyrics" ? 0 : -1}
                            onClick={() => setElapsed(line.time)}
                            className="flex min-h-[42px] w-full items-center justify-center text-center transition-opacity duration-200"
                            style={{ opacity }}
                          >
                            <span
                              className={cn(
                                "block leading-snug tracking-[-0.015em]",
                                isActive
                                  ? "text-[20px] font-bold text-white"
                                  : "text-[16px] font-medium text-white/95",
                              )}
                            >
                              {line.text}
                            </span>
                          </button>
                        );
                      })}
                    </div>
                  </div>
                </div>

                {/* Shared SeekBar & Transport controls */}
                <div className="mt-auto shrink-0 px-1 pt-2">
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
                      onClick={toggleShuffle}
                      className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full"
                      style={{
                        color: shuffleOn ? "var(--player-accent)" : "rgba(255,255,255,0.72)",
                      }}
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
                      onClick={toggleRepeat}
                      className="pressable inline-flex h-10 w-10 items-center justify-center rounded-full"
                      style={{
                        color: repeatOn ? "var(--player-accent)" : "rgba(255,255,255,0.72)",
                      }}
                    >
                      <Repeat className="h-[18px] w-[18px]" />
                    </button>
                  </div>
                </div>

                {/* Exact collapsed QueueSheet peek strip */}
                <div className="mt-3 flex shrink-0 flex-col items-center pb-3 pt-2">
                  <span className="h-1 w-9 rounded-full bg-white/40" aria-hidden="true" />
                  <p className="mt-2 truncate text-center text-[11px] font-medium text-white/65">
                    {activeTrack.context}
                  </p>
                </div>
              </div>
            </div>
          </div>

          <p className="mt-4 text-center text-[12px] text-[#787d87]">
            Simulated playback preview — no audio plays
          </p>
        </div>
      </div>
    </section>
  );
}
