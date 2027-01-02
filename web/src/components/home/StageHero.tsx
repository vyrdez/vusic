"use client";

import Image from "next/image";
import Link from "next/link";
import { useState } from "react";
import { ArrowDown, Download } from "lucide-react";
import { RELEASES_URL } from "@/data/vusic";
import { saveRouteScroll } from "@/lib/scrollMemory";
import { cn, formatBytes } from "@/lib/utils";

interface StageHeroProps {
  latestVersion: string;
  downloadUrl?: string;
  apkSizeBytes?: number;
}

interface StagePhone {
  id: string;
  label: string;
  detail: string;
  src: string;
  alt: string;
  w: number;
  h: number;
  glow: string;
  accent: string;
}

const DECK_PHONES: StagePhone[] = [
  {
    id: "settings",
    label: "Layout controls",
    detail: "Lyrics scale, alignment & source order",
    src: "/screens/theme-settings.png",
    alt: "Vusic Appearance and Layout settings screen",
    w: 282,
    h: 612,
    glow: "rgba(154, 160, 176, 0.24)",
    accent: "#cfd3d9",
  },
  {
    id: "emerald",
    label: "Emerald theme",
    detail: "Palette extracted straight from cover art",
    src: "/screens/now-playing-emerald.png",
    alt: "Vusic Now Playing screen tinted emerald",
    w: 298,
    h: 634,
    glow: "rgba(74, 158, 122, 0.34)",
    accent: "#9adbb9",
  },
  {
    id: "home",
    label: "Light home",
    detail: "Daylight library with Material 3 contrast",
    src: "/screens/theme-light-home.png",
    alt: "Vusic Home screen in Light mode",
    w: 315,
    h: 702,
    glow: "rgba(235, 235, 244, 0.22)",
    accent: "#f4f4f6",
  },
  {
    id: "blur",
    label: "Blur player",
    detail: "Soft artwork backdrop behind playback controls",
    src: "/screens/theme-indigo-player.png",
    alt: "Vusic Now Playing screen with indigo blur backdrop",
    w: 282,
    h: 612,
    glow: "rgba(110, 128, 224, 0.34)",
    accent: "#a8b7ff",
  },
  {
    id: "lyrics",
    label: "Synced lyrics",
    detail: "Smooth line focus with distance opacity falloff",
    src: "/screens/lyrics-fullscreen.png",
    alt: "Vusic full-screen synced lyrics view",
    w: 452,
    h: 910,
    glow: "rgba(176, 150, 210, 0.3)",
    accent: "#d4c3e8",
  },
];

const CENTER_IDX = 2;

export function StageHero({ latestVersion, downloadUrl, apkSizeBytes }: StageHeroProps) {
  const [focusedIdx, setFocusedIdx] = useState<number>(CENTER_IDX);
  const [mobileIdx, setMobileIdx] = useState<number>(CENTER_IDX);
  const [tilt, setTilt] = useState<{ x: number; y: number }>({ x: 0, y: 0 });

  const activePhone = DECK_PHONES[focusedIdx];
  const mobilePhone = DECK_PHONES[mobileIdx];
  const primaryHref = downloadUrl ?? RELEASES_URL;
  const sizeLabel = apkSizeBytes ? formatBytes(apkSizeBytes) : "16.9 MB";

  function handleDeckMove(e: React.PointerEvent<HTMLDivElement>) {
    if (e.pointerType !== "mouse") return;
    const rect = e.currentTarget.getBoundingClientRect();
    const nx = ((e.clientX - rect.left) / rect.width) * 2 - 1;
    const ny = ((e.clientY - rect.top) / rect.height) * 2 - 1;
    setTilt({ x: nx, y: ny });
  }

  return (
    <section
      aria-label="Vusic hero"
      className="relative overflow-x-clip border-b border-white/[0.08] bg-[#09090b] pt-10 sm:pt-14 lg:pt-16"
    >
      {/* Dynamic ambient glow shifting smoothly with hovered/active phone */}
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0"
        style={{
          background: `radial-gradient(54% 48% at 50% 82%, ${activePhone.glow} 0%, transparent 72%)`,
          transition: "background 480ms cubic-bezier(0.23, 1, 0.32, 1)",
        }}
      />

      {/* Asymmetric Vusic editorial masthead (Bricolage Grotesque, sentence case) */}
      <div className="relative z-10 mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="grid gap-8 lg:grid-cols-12 lg:items-end lg:gap-10">
          <div className="min-w-0 lg:col-span-8">
            <p className="inline-flex items-center gap-2 font-mono text-[12px] tracking-tight text-[#9b9fa8]">
              <span
                className="h-1.5 w-1.5 rounded-full transition-colors duration-300"
                style={{ backgroundColor: activePhone.accent }}
                aria-hidden="true"
              />
              <span className="text-[#f4f4f6]">{latestVersion}</span>
              <span aria-hidden="true">·</span>
              <span>GPL-3.0</span>
              <span aria-hidden="true">·</span>
              <span>Android 8.0+</span>
            </p>

            <h1
              className="mt-4 font-display font-bold leading-[1.01] tracking-[-0.038em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(2.45rem, 1.3rem + 3.8vw, 4.65rem)" }}
            >
              Your library. Every server. One pocket player.
            </h1>
          </div>

          <div className="min-w-0 lg:col-span-4 lg:pb-1">
            <p className="text-[15px] leading-[1.6] text-[#a7abb4]">
              Native Kotlin playback for Navidrome, OpenSubsonic, Jellyfin, Google Drive, and
              local files. No ads or tracking.
            </p>

            <div className="mt-5 flex flex-wrap items-center gap-2.5">
              <a
                href={primaryHref}
                className="pressable pressable-cta inline-flex min-h-[48px] items-center gap-2 whitespace-nowrap rounded-full bg-[#f4f4f6] px-5 text-[14px] font-semibold text-[#09090b]"
              >
                <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Download APK</span>
                <span className="rounded-full bg-black/10 px-2 py-0.5 font-mono text-[11px]">
                  {sizeLabel}
                </span>
              </a>

              <a
                href="#playground"
                className="pressable pressable-ghost inline-flex min-h-[48px] items-center gap-1.5 whitespace-nowrap rounded-full border border-white/[0.16] px-4 text-[14px] font-medium text-[#f4f4f6]"
              >
                <span>Try player</span>
                <ArrowDown className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
              </a>
            </div>

            <p className="mt-3 text-[12px] text-[#8d929c]">
              Read-only Drive access.{" "}
              <Link
                href="/privacy"
                scroll={false}
                onClick={() => saveRouteScroll("/")}
                className="underline decoration-white/30 underline-offset-4 hover:text-[#f4f4f6]"
              >
                Privacy policy
              </Link>
            </p>
          </div>
        </div>

        {/* Desktop & tablet interactive fanned 5-phone studio deck */}
        <div
          onPointerMove={handleDeckMove}
          onPointerLeave={(e) => {
            if (e.pointerType === "mouse") {
              setFocusedIdx(CENTER_IDX);
              setTilt({ x: 0, y: 0 });
            }
          }}
          className="stage-deck relative mt-12 hidden flex-col items-center pb-10 sm:flex lg:mt-16"
        >
          <div className="relative flex h-[430px] w-full max-w-[1120px] items-end justify-center lg:h-[490px]">
            {DECK_PHONES.map((phone, i) => {
              const offset = i - focusedIdx;
              const absOff = Math.abs(offset);
              const isFocus = offset === 0;
              // Base arc coordinates + gentle pointer deck tilt
              const tx = offset * 158 + tilt.x * (isFocus ? 10 : -8);
              const ty = absOff * 22 + (isFocus ? -16 : 6) + tilt.y * (isFocus ? 6 : 3);
              const ry = offset * -14 - tilt.x * 5;
              const rz = offset * 3.2;
              const scale = isFocus ? 1 : Math.max(0.76, 0.9 - absOff * 0.065);
              const zIndex = 30 - absOff * 5;
              const opacity = isFocus ? 1 : Math.max(0.5, 0.88 - absOff * 0.14);

              return (
                <button
                  key={phone.id}
                  type="button"
                  aria-label={`Inspect ${phone.label}: ${phone.detail}`}
                  aria-pressed={isFocus}
                  onPointerEnter={(e) => {
                    if (e.pointerType === "mouse") setFocusedIdx(i);
                  }}
                  onFocus={() => setFocusedIdx(i)}
                  onClick={() => setFocusedIdx(i)}
                  className="stage-phone absolute bottom-0 w-[198px] cursor-pointer overflow-hidden rounded-[30px] border bg-[#0a0a0d] p-[5px] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-white/70 lg:w-[228px] lg:rounded-[34px] lg:p-[6px]"
                  style={{
                    transform: `translate3d(${tx}px, ${ty}px, ${isFocus ? 40 : -absOff * 20}px) rotateY(${ry}deg) rotateZ(${rz}deg) scale(${scale})`,
                    opacity,
                    zIndex,
                    borderColor: isFocus ? "rgba(255,255,255,0.28)" : "rgba(255,255,255,0.12)",
                    filter: isFocus ? "brightness(1)" : "brightness(0.82)",
                    boxShadow: isFocus
                      ? `0 34px 80px -22px rgba(0,0,0,0.92), 0 0 48px -18px ${phone.glow}`
                      : "0 24px 54px -22px rgba(0,0,0,0.85)",
                  }}
                >
                  <div className="overflow-hidden rounded-[25px] bg-[#0e0e12] lg:rounded-[28px]">
                    <Image
                      src={phone.src}
                      alt={phone.alt}
                      width={phone.w}
                      height={phone.h}
                      priority={i >= 1 && i <= 3}
                      sizes="240px"
                      className="block h-auto w-full object-cover"
                    />
                  </div>
                </button>
              );
            })}
          </div>

          {/* Crisp screen caption pill synced to hovered/selected phone */}
          <div className="relative z-40 mt-7 flex items-center gap-3 rounded-full border border-white/[0.12] bg-[#111114]/90 px-4 py-2 text-[13px] backdrop-blur-md">
            <span
              className="h-2 w-2 shrink-0 rounded-full transition-colors duration-300"
              style={{ backgroundColor: activePhone.accent }}
              aria-hidden="true"
            />
            <span className="font-semibold text-[#f4f4f6]">{activePhone.label}</span>
            <span className="text-[#8d929c]" aria-hidden="true">
              ·
            </span>
            <span className="text-[#a7abb4]">{activePhone.detail}</span>
          </div>
        </div>

        {/* Mobile focused phone + compact tap selector (zero swipe, zero overflow) */}
        <div className="mt-10 flex flex-col items-center pb-10 sm:hidden">
          <div
            className="w-full max-w-[262px] overflow-hidden rounded-[34px] border border-white/[0.16] bg-[#0a0a0d] p-[6px] shadow-[0_32px_70px_-24px_rgba(0,0,0,0.9)]"
            style={{
              boxShadow: `0 30px 72px -22px rgba(0,0,0,0.9), 0 0 46px -16px ${mobilePhone.glow}`,
            }}
          >
            <div className="overflow-hidden rounded-[28px] bg-[#0e0e12]">
              <Image
                src={mobilePhone.src}
                alt={mobilePhone.alt}
                width={mobilePhone.w}
                height={mobilePhone.h}
                priority
                sizes="262px"
                className="block h-auto w-full object-cover"
              />
            </div>
          </div>

          <div className="mt-5 flex flex-wrap justify-center gap-2">
            {DECK_PHONES.map((phone, i) => {
              const selected = mobileIdx === i;
              return (
                <button
                  key={phone.id}
                  type="button"
                  aria-pressed={selected}
                  onClick={() => setMobileIdx(i)}
                  className={cn(
                    "pressable inline-flex min-h-[38px] items-center gap-1.5 rounded-full border px-3.5 text-[12px] font-medium",
                    selected
                      ? "border-[#f4f4f6] bg-[#f4f4f6] text-[#09090b]"
                      : "border-white/[0.12] bg-[#111114] text-[#c4c8ce]",
                  )}
                >
                  <span
                    className="h-1.5 w-1.5 rounded-full"
                    style={{ backgroundColor: selected ? "#09090b" : phone.accent }}
                    aria-hidden="true"
                  />
                  {phone.label}
                </button>
              );
            })}
          </div>
        </div>
      </div>
    </section>
  );
}
