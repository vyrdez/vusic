"use client";

import Image from "next/image";
import { useState } from "react";
import { SHOWCASE_TRACKS } from "@/data/tracks";
import { cn } from "@/lib/utils";

interface SurfaceItem {
  id: string;
  label: string;
  mode: string;
  src: string;
  alt: string;
  w: number;
  h: number;
  accent: string;
  hexes: string[];
  contrast: string;
}

const SURFACES: SurfaceItem[] = [
  {
    id: "emerald",
    label: "Forest Emerald",
    mode: "Artwork Dark",
    src: "/screens/now-playing-emerald.png",
    alt: "Vusic Forest Emerald now playing screen",
    w: 298,
    h: 634,
    accent: SHOWCASE_TRACKS[0].theme.accent,
    hexes: ["#9adbb9", "#152e25", "#0b1713"],
    contrast: "11.4:1 AA+",
  },
  {
    id: "indigo",
    label: "Harbor Blur",
    mode: "Artwork Blur",
    src: "/screens/theme-indigo-player.png",
    alt: "Vusic Harbor Blur now playing screen",
    w: 282,
    h: 612,
    accent: "#a8b7ff",
    hexes: ["#a8b7ff", "#181d38", "#0c0f1e"],
    contrast: "9.8:1 AA+",
  },
  {
    id: "light",
    label: "Daylight Home",
    mode: "Light Theme",
    src: "/screens/theme-light-home.png",
    alt: "Vusic Home library in daylight Light mode",
    w: 315,
    h: 702,
    accent: "#f4f4f6",
    hexes: ["#f4f4f6", "#e4e4e9", "#18181c"],
    contrast: "14.2:1 AAA",
  },
  {
    id: "controls",
    label: "OLED Settings",
    mode: "Dark Chrome",
    src: "/screens/theme-settings.png",
    alt: "Vusic Appearance and Layout controls screen",
    w: 282,
    h: 612,
    accent: "#9aa0a6",
    hexes: ["#f4f4f6", "#18181c", "#09090b"],
    contrast: "17.6:1 AAA",
  },
];

export function PaletteDeck() {
  const [activeIdx, setActiveIdx] = useState(0);
  const current = SURFACES[activeIdx];

  return (
    <section
      aria-labelledby="palette-deck-heading"
      className="overflow-x-clip border-b border-white/[0.08] bg-[#0b0b0e] py-16 sm:py-24 lg:py-28"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          {/* Left: Interactive color-extraction swatch specimen list */}
          <div className="min-w-0 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              Material 3 theming
            </p>
            <h2
              id="palette-deck-heading"
              className="mt-3 font-display font-bold leading-[1.05] tracking-[-0.032em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.95rem, 1.3rem + 2vw, 3rem)" }}
            >
              Palettes sampled directly from album sleeves.
            </h2>
            <p className="mt-4 max-w-lg text-[16px] leading-[1.6] text-[#a7abb4]">
              Every track derives safe foreground, container, and accent tones automatically—no
              unreadable text, no manual theme editing.
            </p>

            {/* Hover or click rows to peel the matching card forward */}
            <div className="mt-8 space-y-2.5" role="tablist" aria-label="Theme surfaces">
              {SURFACES.map((surface, i) => {
                const selected = activeIdx === i;
                return (
                  <button
                    key={surface.id}
                    type="button"
                    role="tab"
                    aria-selected={selected}
                    onPointerEnter={(e) => {
                      if (e.pointerType === "mouse") setActiveIdx(i);
                    }}
                    onFocus={() => setActiveIdx(i)}
                    onClick={() => setActiveIdx(i)}
                    className={cn(
                      "palette-swatch-row flex w-full cursor-pointer items-center justify-between gap-4 rounded-2xl border px-4 py-3.5 text-left focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/60",
                      selected
                        ? "border-white/[0.22] bg-[#141418]"
                        : "border-white/[0.08] bg-[#101014]",
                    )}
                  >
                    <div className="flex min-w-0 items-center gap-3.5">
                      {/* Live triple swatch dot cluster */}
                      <span className="flex shrink-0 -space-x-1.5" aria-hidden="true">
                        {surface.hexes.map((hex) => (
                          <span
                            key={hex}
                            className="h-5 w-5 rounded-full border border-black/40"
                            style={{ backgroundColor: hex }}
                          />
                        ))}
                      </span>
                      <span className="min-w-0">
                        <span className="block truncate text-[15px] font-semibold text-[#f4f4f6]">
                          {surface.label}
                        </span>
                        <span className="block text-[12px] text-[#9b9fa8]">{surface.mode}</span>
                      </span>
                    </div>

                    <span
                      className={cn(
                        "shrink-0 rounded-full border px-2.5 py-0.5 font-mono text-[11px] tabular-nums transition-colors",
                        selected
                          ? "border-white/20 bg-white/[0.08] text-[#f4f4f6]"
                          : "border-white/[0.08] text-[#8d929c]",
                      )}
                    >
                      {surface.contrast}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>

          {/* Right: Interactive stacked card deck peeling smoothly to the hovered surface */}
          <div className="relative flex flex-col items-center justify-center lg:col-span-6">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -inset-6 rounded-full opacity-55"
              style={{
                background: `radial-gradient(50% 50% at 50% 52%, ${current.accent}33 0%, transparent 72%)`,
                transition: "background 420ms cubic-bezier(0.23, 1, 0.32, 1)",
              }}
            />

            <div className="relative h-[530px] w-full max-w-[380px] sm:h-[595px]">
              {SURFACES.map((surface, i) => {
                // Relative distance cycling cleanly through the 4-card stack
                const rel = (i - activeIdx + SURFACES.length) % SURFACES.length;
                const isFront = rel === 0;
                const tx = rel * 24;
                const ty = rel * 10;
                const rz = rel * 2.4;
                const scale = 1 - rel * 0.055;
                const opacity = isFront ? 1 : Math.max(0.32, 0.85 - rel * 0.22);

                return (
                  <button
                    key={surface.id}
                    type="button"
                    aria-label={`Show ${surface.label}`}
                    onClick={() => setActiveIdx(i)}
                    className="palette-card absolute left-1/2 top-0 w-[218px] cursor-pointer overflow-hidden rounded-[34px] border bg-[#0a0a0d] p-[6px] sm:w-[244px]"
                    style={{
                      marginLeft: "-116px",
                      transform: `translate3d(${tx - 20}px, ${ty}px, 0) rotateZ(${rz}deg) scale(${scale})`,
                      zIndex: 40 - rel * 10,
                      opacity,
                      borderColor: isFront ? "rgba(255,255,255,0.26)" : "rgba(255,255,255,0.1)",
                      filter: isFront ? "brightness(1)" : "brightness(0.75)",
                      boxShadow: isFront
                        ? `0 36px 80px -24px rgba(0,0,0,0.92), 0 0 56px -22px ${surface.accent}66`
                        : "0 20px 44px -20px rgba(0,0,0,0.8)",
                    }}
                  >
                    <div className="overflow-hidden rounded-[28px] bg-[#0e0e12]">
                      <Image
                        src={surface.src}
                        alt={surface.alt}
                        width={surface.w}
                        height={surface.h}
                        sizes="260px"
                        className="block h-auto w-full object-cover"
                      />
                    </div>
                  </button>
                );
              })}
            </div>

            {/* Active hex readout */}
            <div className="mt-4 flex flex-wrap items-center justify-center gap-3 font-mono text-[11px] text-[#9b9fa8]">
              {current.hexes.map((hex) => (
                <span key={hex} className="inline-flex items-center gap-1.5">
                  <span
                    className="h-2.5 w-2.5 rounded-full border border-white/15"
                    style={{ backgroundColor: hex }}
                    aria-hidden="true"
                  />
                  <span>{hex.toUpperCase()}</span>
                </span>
              ))}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
