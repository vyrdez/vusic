"use client";

import { useState } from "react";
import { Check, Lock } from "lucide-react";
import { DeviceFrame } from "@/components/DeviceFrame";
import { LYRICS_PROVIDERS, RADIO_QUOTAS } from "@/data/vusic";
import { cn } from "@/lib/utils";

const AUDIO_SPECS = [
  { label: "Gapless playback", detail: "Shared Media3 engine" },
  { label: "Crossfade", detail: "Smooth volume ramp" },
  { label: "ReplayGain", detail: "Peak-limited, no clipping" },
  { label: "Per-network quality", detail: "Separate Wi-Fi & mobile limits" },
  { label: "Resumable downloads", detail: "1–5 concurrent, offline art" },
  { label: "Offline scrobbles", detail: "Queued & replayed on reconnect" },
];

export function FeatureShowcase() {
  const [hoveredProvider, setHoveredProvider] = useState<string | null>(null);
  const [hoveredTier, setHoveredTier] = useState<string | null>(null);

  const activeProvider = LYRICS_PROVIDERS.find((p) => p.name === hoveredProvider) ?? null;

  return (
    <section id="features" className="overflow-x-clip py-16 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-7xl space-y-20 px-4 sm:space-y-28 sm:px-6 lg:space-y-36 lg:px-8">
        {/* Chapter 1 — Dynamic Themes (matches 06-dynamic-themes.png: center raised & larger, outer two lower & fanned) */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="min-w-0 lg:col-span-5">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              01 · Appearance
            </p>
            <h2
              className="mt-3 font-display font-bold leading-[1.05] tracking-[-0.032em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.8rem, 1.25rem + 1.8vw, 2.7rem)" }}
            >
              Color pulled straight from your album art.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.6] text-[#a7abb4]">
              Material 3 colors extracted from artwork, with WCAG AA contrast in Dark and Light
              modes.
            </p>
            <ul className="mt-5 space-y-2.5 text-[15px] text-[#cfd3d9]">
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0 text-[#f4f4f6]" aria-hidden="true" />
                <span>Live System, Dark, and Light theme switching.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0 text-[#f4f4f6]" aria-hidden="true" />
                <span>Default, Gradient, and Blur player backgrounds.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0 text-[#f4f4f6]" aria-hidden="true" />
                <span>Adjustable lyrics scale (80–220%), alignment, and line gap.</span>
              </li>
            </ul>
          </div>

          <div className="relative min-w-0 lg:col-span-7">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -inset-8 rounded-full opacity-55"
              style={{
                background:
                  "radial-gradient(50% 50% at 55% 50%, rgba(122, 138, 224, 0.22) 0%, transparent 72%)",
              }}
            />
            <div className="relative z-10 flex flex-col items-center gap-8 sm:grid sm:grid-cols-[0.9fr_1.12fr_0.9fr] sm:items-end sm:gap-4 sm:px-2 sm:py-6">
              <DeviceFrame
                src="/screens/theme-settings.png"
                alt="Vusic Appearance and Layout settings screen"
                width={282}
                height={612}
                tilt="left-fan"
                className="w-full max-w-[270px] sm:max-w-none"
                caption="Layout controls"
              />
              <DeviceFrame
                src="/screens/theme-light-home.png"
                alt="Vusic Home screen in Light theme with artwork tinting"
                width={315}
                height={702}
                tilt="center-hero"
                className="z-10 w-full max-w-[270px] sm:max-w-none sm:-translate-y-4"
                caption="Light home"
              />
              <DeviceFrame
                src="/screens/theme-indigo-player.png"
                alt="Vusic Now Playing screen tinted indigo from album artwork"
                width={282}
                height={612}
                tilt="right-fan"
                className="w-full max-w-[270px] sm:max-w-none"
                caption="Blur theme"
              />
            </div>
          </div>
        </div>

        {/* Chapter 2 — Synced Lyrics (matches 02-auto-fetch-lyrics.png: smaller left sources, larger taller right reader) */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="relative order-2 min-w-0 lg:order-1 lg:col-span-6">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -inset-8 rounded-full opacity-50"
              style={{
                background:
                  "radial-gradient(50% 50% at 50% 50%, rgba(168, 146, 200, 0.2) 0%, transparent 72%)",
              }}
            />
            <div className="relative z-10 flex flex-col items-center gap-8 sm:grid sm:grid-cols-[0.78fr_1.15fr] sm:items-end sm:gap-5 sm:px-2 sm:py-6">
              <DeviceFrame
                src="/screens/lyrics-sources.png"
                alt="Vusic Lyrics sources drag-to-reorder screen showing nine providers"
                width={290}
                height={572}
                tilt="secondary-left"
                className="w-full max-w-[270px] sm:max-w-none"
                caption="9-provider priority"
              />
              <DeviceFrame
                src="/screens/lyrics-fullscreen.png"
                alt="Vusic full-screen synced lyrics view with distance opacity falloff"
                width={452}
                height={910}
                tilt="primary-right"
                className="w-full max-w-[270px] sm:max-w-none"
                caption="Synced reader"
              />
            </div>
          </div>

          <div className="order-1 min-w-0 lg:order-2 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              02 · Lyrics
            </p>
            <h2
              className="mt-3 font-display font-bold leading-[1.05] tracking-[-0.032em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.8rem, 1.25rem + 1.8vw, 2.7rem)" }}
            >
              Synced across nine providers, romanized on device.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.6] text-[#a7abb4]">
              Drag to reorder priority or switch any source off. On-device romanization supports
              Japanese, Korean, and Chinese.
            </p>

            {/* Hover/focus interactive provider chips revealing each provider's real format */}
            <div
              className="mt-6 flex flex-wrap gap-2"
              onPointerLeave={(e) => {
                if (e.pointerType === "mouse") setHoveredProvider(null);
              }}
            >
              {LYRICS_PROVIDERS.map((p) => {
                const active = hoveredProvider === p.name;
                return (
                  <button
                    key={p.name}
                    type="button"
                    onPointerEnter={(e) => {
                      if (e.pointerType === "mouse") setHoveredProvider(p.name);
                    }}
                    onFocus={() => setHoveredProvider(p.name)}
                    onBlur={() => setHoveredProvider((prev) => (prev === p.name ? null : prev))}
                    onClick={() =>
                      setHoveredProvider((prev) => (prev === p.name ? null : p.name))
                    }
                    className={cn(
                      "pressable cursor-pointer rounded-full border px-3 py-1 font-mono text-[12px] transition-colors",
                      active
                        ? "border-[var(--player-accent)] bg-[var(--player-accent-soft)] text-[#f4f4f6]"
                        : "border-white/[0.11] bg-white/[0.03] text-[#d0d4dc] hover:border-white/25 hover:bg-white/[0.07]",
                    )}
                  >
                    {p.name}
                  </button>
                );
              })}
            </div>

            <p className="mt-3 min-h-[22px] text-[13px] text-[#9b9fa8] transition-colors">
              {activeProvider ? (
                <>
                  <span className="font-semibold text-[#f4f4f6]">{activeProvider.name}:</span>{" "}
                  {activeProvider.detail}
                </>
              ) : (
                "Hover or tap a provider to see what lyric timing it supplies."
              )}
            </p>

            <div className="mt-5 flex items-start gap-2.5 border-l-2 border-[#9adbb9]/60 pl-3.5 text-[13px] leading-relaxed text-[#a7abb4]">
              <Lock className="mt-0.5 h-4 w-4 shrink-0 text-[#9adbb9]" aria-hidden="true" />
              <p>
                Sends only title, artist, album, and duration—never your server URL, username, or
                file paths.
              </p>
            </div>
          </div>
        </div>

        {/* Chapter 3 — Interactive Radio Mixer */}
        <div className="border-y border-white/[0.09] py-12 sm:py-16">
          <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
            <div className="min-w-0 lg:col-span-5">
              <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
                03 · Radio
              </p>
              <h2
                className="mt-3 font-display font-bold leading-[1.08] tracking-[-0.03em] text-[#f4f4f6]"
                style={{ fontSize: "clamp(1.7rem, 1.25rem + 1.5vw, 2.45rem)" }}
              >
                Tap once. A balanced queue builds itself.
              </h2>
              <p className="mt-4 text-[15px] leading-[1.6] text-[#a7abb4]">
                Balanced four-tier mix across every backend and offline library.
              </p>
            </div>

            <div
              className="min-w-0 lg:col-span-7"
              onPointerLeave={(e) => {
                if (e.pointerType === "mouse") setHoveredTier(null);
              }}
            >
              <div
                className="flex h-5 w-full overflow-hidden rounded-full border border-white/10"
                role="img"
                aria-label="Radio queue distribution: 25 percent seed artist, 40 percent similar artists, 25 percent genre and era, 10 percent library discovery"
              >
                {RADIO_QUOTAS.map((q) => {
                  const dimmed = hoveredTier !== null && hoveredTier !== q.label;
                  return (
                    <button
                      key={q.label}
                      type="button"
                      aria-label={`${q.label}: ${q.pct}%`}
                      onPointerEnter={(e) => {
                        if (e.pointerType === "mouse") setHoveredTier(q.label);
                      }}
                      onFocus={() => setHoveredTier(q.label)}
                      onBlur={() => setHoveredTier(null)}
                      onClick={() =>
                        setHoveredTier((prev) => (prev === q.label ? null : q.label))
                      }
                      style={{
                        width: `${q.pct}%`,
                        backgroundColor: q.color,
                        opacity: dimmed ? 0.35 : 1,
                      }}
                      className="h-full cursor-pointer border-r border-black/30 transition-[opacity,filter] duration-200 last:border-r-0 hover:brightness-110 focus-visible:outline-none"
                      title={`${q.label}: ${q.pct}%`}
                    />
                  );
                })}
              </div>

              <div className="mt-6 grid grid-cols-2 gap-x-6 gap-y-4 sm:grid-cols-4">
                {RADIO_QUOTAS.map((q) => {
                  const active = hoveredTier === q.label;
                  const dimmed = hoveredTier !== null && !active;
                  return (
                    <button
                      key={q.label}
                      type="button"
                      onPointerEnter={(e) => {
                        if (e.pointerType === "mouse") setHoveredTier(q.label);
                      }}
                      onFocus={() => setHoveredTier(q.label)}
                      onBlur={() => setHoveredTier(null)}
                      onClick={() =>
                        setHoveredTier((prev) => (prev === q.label ? null : q.label))
                      }
                      className="cursor-pointer rounded-xl p-2 text-left transition-all duration-200 hover:bg-white/[0.04]"
                      style={{ opacity: dimmed ? 0.42 : 1 }}
                    >
                      <span
                        className="font-mono text-[24px] font-semibold tabular-nums transition-colors"
                        style={{ color: active ? q.color : "#f4f4f6" }}
                      >
                        {q.pct}%
                      </span>
                      <p className="mt-0.5 flex items-center gap-1.5 text-[13px] font-medium text-[#d0d4dc]">
                        <span
                          className="h-2 w-2 shrink-0 rounded-full"
                          style={{ backgroundColor: q.color }}
                          aria-hidden="true"
                        />
                        {q.label}
                      </p>
                    </button>
                  );
                })}
              </div>
            </div>
          </div>
        </div>

        {/* Chapter 4 — Auto-Cache & Audio Engine (matches 04-auto-cache.png: smaller left player, larger right cached list) */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="min-w-0 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              04 · Offline &amp; Audio
            </p>
            <h2
              className="mt-3 font-display font-bold leading-[1.05] tracking-[-0.032em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.8rem, 1.25rem + 1.8vw, 2.7rem)" }}
            >
              Built for commutes, tunnels, and lossless files.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.6] text-[#a7abb4]">
              Smart prefetch caching and resumable offline downloads keep your library ready with
              or without a signal.
            </p>

            <dl className="mt-7 grid gap-x-8 divide-y divide-white/[0.08] border-y border-white/[0.08] sm:grid-cols-2 sm:divide-y-0">
              {AUDIO_SPECS.map((spec) => (
                <div
                  key={spec.label}
                  className="group border-t border-white/[0.08] px-2 py-3.5 transition-colors hover:bg-white/[0.025] sm:first:border-t-0 sm:[&:nth-child(2)]:border-t-0"
                >
                  <dt className="text-[14px] font-semibold text-[#f4f4f6] transition-colors group-hover:text-[var(--player-accent)]">
                    {spec.label}
                  </dt>
                  <dd className="text-[13px] text-[#9b9fa8]">{spec.detail}</dd>
                </div>
              ))}
            </dl>
          </div>

          <div className="relative min-w-0 lg:col-span-6">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -inset-8 rounded-full opacity-55"
              style={{
                background:
                  "radial-gradient(50% 50% at 48% 54%, rgba(74, 158, 122, 0.24) 0%, transparent 72%)",
              }}
            />
            <div className="relative z-10 flex flex-col items-center gap-8 sm:grid sm:grid-cols-[0.86fr_1.08fr] sm:items-end sm:gap-5 sm:px-2 sm:py-6">
              <DeviceFrame
                src="/screens/now-playing-emerald.png"
                alt="Vusic emerald Now Playing screen"
                width={298}
                height={634}
                tilt="secondary-left"
                className="w-full max-w-[270px] sm:max-w-none"
                caption="Instant playback"
              />
              <DeviceFrame
                src="/screens/cached-library.png"
                alt="Vusic Cached collection showing offline ready tracks"
                width={332}
                height={720}
                tilt="primary-right"
                className="w-full max-w-[270px] sm:max-w-none"
                caption="Cached collection"
              />
            </div>
          </div>
        </div>

        {/* Chapter 5 — Beyond the Phone (matches 05-multiple-backends.png: single subtle-angled hero phone) */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="relative order-2 flex justify-center py-4 lg:order-1 lg:col-span-5">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute -inset-8 rounded-full opacity-45"
              style={{
                background:
                  "radial-gradient(52% 52% at 50% 50%, rgba(255, 255, 255, 0.1) 0%, transparent 72%)",
              }}
            />
            <DeviceFrame
              src="/screens/add-server.png"
              alt="Vusic Add server screen with Navidrome, OpenSubsonic, Jellyfin, and Google Drive"
              width={396}
              height={848}
              tilt="single"
              className="relative z-10 w-full max-w-[290px]"
              caption="Per-profile TLS & credentials"
            />
          </div>

          <div className="order-1 min-w-0 lg:order-2 lg:col-span-7">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              05 · Beyond the Phone
            </p>
            <h2
              className="mt-3 font-display font-bold leading-[1.05] tracking-[-0.032em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.8rem, 1.25rem + 1.8vw, 2.7rem)" }}
            >
              Car, widgets, and multiple servers in sync.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.6] text-[#a7abb4]">
              One Media3 session drives the queue, mini player, car dashboard, and home widgets.
            </p>

            <div className="mt-7 grid gap-x-8 divide-y divide-white/[0.08] border-y border-white/[0.08] sm:grid-cols-2 sm:divide-y-0">
              {[
                {
                  title: "Android Auto",
                  body: "Browse tabs, voice search, and full playback controls.",
                },
                {
                  title: "Glance Widgets",
                  body: "Compact and large widgets that survive process death.",
                },
                {
                  title: "Per-Tab Layouts",
                  body: "Grid/list and sort preferences saved per library tab.",
                },
                {
                  title: "Home-Lab TLS",
                  body: "Self-signed certs, LAN HTTP, and connection testing.",
                },
              ].map((item, idx) => (
                <div
                  key={item.title}
                  className={cn(
                    "group px-2 py-4 transition-colors hover:bg-white/[0.025]",
                    idx < 2 && "sm:border-b sm:border-white/[0.08]",
                  )}
                >
                  <h3 className="text-[15px] font-semibold text-[#f4f4f6] transition-colors group-hover:text-[var(--player-accent)]">
                    {item.title}
                  </h3>
                  <p className="mt-1 text-[13px] text-[#9b9fa8]">{item.body}</p>
                </div>
              ))}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
