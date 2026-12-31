import Image from "next/image";
import { Check, Lock } from "lucide-react";
import { LYRICS_PROVIDERS, RADIO_QUOTAS } from "@/data/vusic";

const AUDIO_SPECS = [
  { label: "Gapless playback", detail: "Shared Media3 engine" },
  { label: "Crossfade", detail: "Smooth volume ramp" },
  { label: "ReplayGain", detail: "Peak-limited, no clipping" },
  { label: "Per-network quality", detail: "Separate Wi-Fi & mobile limits" },
  { label: "Resumable downloads", detail: "1–5 concurrent, offline art" },
  { label: "Offline scrobbles", detail: "Queued & replayed on reconnect" },
];

export function FeatureShowcase() {
  return (
    <section id="features" className="py-16 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-7xl space-y-16 px-4 sm:space-y-24 sm:px-6 lg:space-y-32 lg:px-8">
        {/* Chapter 1 — Dynamic Themes */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="min-w-0 lg:col-span-5">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              01 · Appearance
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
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

          <div className="min-w-0 lg:col-span-7">
            <div className="overflow-hidden rounded-[24px] border border-white/[0.08] bg-[#0b0a0d]">
              <Image
                src="/gallery/dynamic-themes.png"
                alt="Vusic Appearance settings, Now Playing Blur theme, and Light Home screen"
                width={1400}
                height={850}
                sizes="(max-width: 1024px) 100vw, 58vw"
                className="block h-auto w-full"
              />
            </div>
          </div>
        </div>

        {/* Chapter 2 — Synced Lyrics */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="order-2 min-w-0 lg:order-1 lg:col-span-6">
            <div className="mx-auto max-w-[560px] overflow-hidden rounded-[24px] border border-white/[0.08] bg-[#0b0a0d]">
              <Image
                src="/gallery/lyrics.png"
                alt="Vusic nine-provider Lyrics sources list and full-screen synced lyrics view"
                width={960}
                height={1020}
                sizes="(max-width: 1024px) 100vw, 560px"
                className="block h-auto w-full"
              />
            </div>
          </div>

          <div className="order-1 min-w-0 lg:order-2 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              02 · Lyrics
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
            >
              Synced across nine providers, romanized on device.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.6] text-[#a7abb4]">
              Drag to reorder priority or switch any source off. On-device romanization supports
              Japanese, Korean, and Chinese.
            </p>

            <div className="mt-6 flex flex-wrap gap-2">
              {LYRICS_PROVIDERS.map((p) => (
                <span
                  key={p.name}
                  className="rounded-full border border-white/[0.1] bg-white/[0.03] px-3 py-1 font-mono text-[12px] text-[#d0d4dc]"
                >
                  {p.name}
                </span>
              ))}
            </div>

            <div className="mt-6 flex items-start gap-2.5 border-l-2 border-[#9adbb9]/60 pl-3.5 text-[13px] leading-relaxed text-[#a7abb4]">
              <Lock className="mt-0.5 h-4 w-4 shrink-0 text-[#9adbb9]" aria-hidden="true" />
              <p>
                Sends only title, artist, album, and duration—never your server URL, username, or
                file paths.
              </p>
            </div>
          </div>
        </div>

        {/* Chapter 3 — Radio Mixer */}
        <div className="border-y border-white/[0.09] py-12 sm:py-16">
          <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
            <div className="min-w-0 lg:col-span-5">
              <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
                03 · Radio
              </p>
              <h2
                className="mt-3 font-semibold leading-[1.12] tracking-[-0.03em] text-[#f4f4f6]"
                style={{ fontSize: "clamp(1.65rem, 1.2rem + 1.5vw, 2.35rem)" }}
              >
                Tap once. A balanced queue builds itself.
              </h2>
              <p className="mt-4 text-[15px] leading-[1.6] text-[#a7abb4]">
                Balanced four-tier mix across every backend and offline library.
              </p>
            </div>

            <div className="min-w-0 lg:col-span-7">
              <div
                className="flex h-4 w-full overflow-hidden rounded-full border border-white/10"
                role="img"
                aria-label="Radio queue distribution: 25 percent seed artist, 40 percent similar artists, 25 percent genre and era, 10 percent library discovery"
              >
                {RADIO_QUOTAS.map((q) => (
                  <div
                    key={q.label}
                    style={{ width: `${q.pct}%`, backgroundColor: q.color }}
                    className="h-full border-r border-black/30 last:border-r-0"
                    title={`${q.label}: ${q.pct}%`}
                  />
                ))}
              </div>

              <div className="mt-6 grid grid-cols-2 gap-x-8 gap-y-4 sm:grid-cols-4">
                {RADIO_QUOTAS.map((q) => (
                  <div key={q.label}>
                    <span className="font-mono text-[22px] font-semibold text-[#f4f4f6] tabular-nums">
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
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>

        {/* Chapter 4 — Auto-Cache & Audio Engine */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="min-w-0 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              04 · Offline &amp; Audio
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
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
                  className="border-t border-white/[0.08] py-3.5 sm:first:border-t-0 sm:[&:nth-child(2)]:border-t-0"
                >
                  <dt className="text-[14px] font-semibold text-[#f4f4f6]">{spec.label}</dt>
                  <dd className="text-[13px] text-[#9b9fa8]">{spec.detail}</dd>
                </div>
              ))}
            </dl>
          </div>

          <div className="min-w-0 lg:col-span-6">
            <div className="mx-auto max-w-[560px] overflow-hidden rounded-[24px] border border-white/[0.12] bg-[#f1f1f1] shadow-[0_30px_70px_-24px_rgba(0,0,0,0.85)]">
              <Image
                src="/gallery/auto-cache.png"
                alt="Vusic Now Playing emerald theme and Cached offline songs collection"
                width={930}
                height={880}
                sizes="(max-width: 1024px) 100vw, 560px"
                className="block h-auto w-full"
              />
            </div>
          </div>
        </div>

        {/* Chapter 5 — Beyond the Phone */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="order-2 flex justify-center lg:order-1 lg:col-span-5">
            <div className="w-full max-w-[380px] overflow-hidden rounded-[24px] border border-white/[0.12] bg-[#f8f8f8] shadow-[0_30px_70px_-24px_rgba(0,0,0,0.85)]">
              <Image
                src="/gallery/multiple-backends.png"
                alt="Vusic Add server screen showing Navidrome, OpenSubsonic, Jellyfin, and Google Drive"
                width={630}
                height={1040}
                sizes="(max-width: 1024px) 100vw, 380px"
                className="block h-auto w-full"
              />
            </div>
          </div>

          <div className="order-1 min-w-0 lg:order-2 lg:col-span-7">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              05 · Beyond the Phone
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
            >
              Car, widgets, and multiple servers in sync.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.6] text-[#a7abb4]">
              One Media3 session drives the queue, mini player, car dashboard, and home widgets.
            </p>

            <div className="mt-7 grid gap-x-8 divide-y divide-white/[0.08] border-y border-white/[0.08] sm:grid-cols-2 sm:divide-y-0">
              <div className="py-4 sm:border-b sm:border-white/[0.08]">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Android Auto</h3>
                <p className="mt-1 text-[13px] text-[#9b9fa8]">
                  Browse tabs, voice search, and full playback controls.
                </p>
              </div>
              <div className="py-4 sm:border-b sm:border-white/[0.08]">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Glance Widgets</h3>
                <p className="mt-1 text-[13px] text-[#9b9fa8]">
                  Compact and large widgets that survive process death.
                </p>
              </div>
              <div className="py-4">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Per-Tab Layouts</h3>
                <p className="mt-1 text-[13px] text-[#9b9fa8]">
                  Grid/list and sort preferences saved per library tab.
                </p>
              </div>
              <div className="py-4">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Home-Lab TLS</h3>
                <p className="mt-1 text-[13px] text-[#9b9fa8]">
                  Self-signed certs, LAN HTTP, and connection testing.
                </p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
