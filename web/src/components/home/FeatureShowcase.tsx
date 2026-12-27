import {
  Car,
  Check,
  Disc3,
  LayoutGrid,
  Lock,
  Shuffle,
  SlidersHorizontal,
  Wifi,
} from "lucide-react";
import { DeviceFrame } from "@/components/DeviceFrame";
import { LYRICS_PROVIDERS, RADIO_QUOTAS } from "@/data/vusic";

const AUDIO_SPECS = [
  { label: "Gapless ExoPlayer engine", detail: "Single Media3 PlayerService shared with widgets and Android Auto" },
  { label: "Volume-ramp crossfade", detail: "Configurable smooth ramp without risking scrobble timing" },
  { label: "Peak-limited ReplayGain", detail: "Scales down safely, never boosts past unity, zero clipping" },
  { label: "Per-network audio quality", detail: "Independent bitrate and format limits for Wi-Fi vs. mobile data" },
  { label: "HTTP Range resumable downloads", detail: "1–5 concurrent workers with offline cover art pruning" },
  { label: "Offline scrobbles & stars", detail: "Queued in Room and replayed with original timestamps on reconnect" },
];

export function FeatureShowcase() {
  return (
    <section id="features" className="py-20 sm:py-28">
      <div className="mx-auto max-w-7xl space-y-24 px-4 sm:px-6 lg:space-y-32 lg:px-8">
        {/* Chapter 1 — Dynamic Themes */}
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <div className="lg:col-span-5">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
              01 · Appearance
            </p>
            <h2 className="mt-3 text-[clamp(1.85rem,3.4vw,2.65rem)] font-semibold leading-[1.12] tracking-[-0.03em] text-[#f5f5f7]">
              Color pulled straight from your album art.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a8aeb6]">
              Vusic extracts a Material 3 Dynamic Theme V2 palette off the main thread with LRU
              caching, enforcing WCAG AA contrast across text (4.5:1+) and controls (3:1+) in both
              Dark and Light app themes.
            </p>
            <ul className="mt-6 space-y-3 text-[15px] text-[#d0d4da]">
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <span>Three player backdrops: Default matte, Gradient wash, and Blur scrim.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <span>Live System, Dark, and Light switching without restarting playback.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <span>Lyrics alignment, 80–220% text scaling, line gap, and hide mini-player toggle.</span>
              </li>
            </ul>
          </div>

          <div className="grid grid-cols-3 items-center gap-3 sm:gap-5 lg:col-span-7">
            <DeviceFrame
              src="/screens/theme-settings.png"
              alt="Vusic Appearance and Layout settings screen"
              width={282}
              height={612}
              className="mt-6"
              caption="Layout controls"
            />
            <DeviceFrame
              src="/screens/theme-indigo-player.png"
              alt="Vusic Now Playing screen tinted indigo from album artwork"
              width={282}
              height={612}
              caption="Blur dynamic theme"
            />
            <DeviceFrame
              src="/screens/theme-light-home.png"
              alt="Vusic Home screen in Light theme with artwork tinting"
              width={315}
              height={702}
              className="mt-6"
              caption="Light home tint"
            />
          </div>
        </div>

        {/* Chapter 2 — 9-Provider Synced Lyrics */}
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <div className="order-2 grid grid-cols-2 items-center gap-4 sm:gap-6 lg:order-1 lg:col-span-6">
            <DeviceFrame
              src="/screens/lyrics-sources.png"
              alt="Vusic Lyrics sources drag-to-reorder screen showing nine providers"
              width={290}
              height={572}
              caption="9-provider priority"
            />
            <DeviceFrame
              src="/screens/lyrics-fullscreen.png"
              alt="Vusic full-screen synced lyrics view with distance opacity falloff"
              width={452}
              height={910}
              className="mt-8"
              caption="Line-synced reader"
            />
          </div>

          <div className="order-1 lg:order-2 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
              02 · Lyrics &amp; Romanization
            </p>
            <h2 className="mt-3 text-[clamp(1.85rem,3.4vw,2.65rem)] font-semibold leading-[1.12] tracking-[-0.03em] text-[#f5f5f7]">
              Synced across nine providers, romanized on device.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a8aeb6]">
              Drag to prioritize providers and toggle individual sources off. Lookups use bilingual
              title/artist matching within ±3 seconds of track duration and cache negative results
              locally.
            </p>

            <div className="mt-6 grid grid-cols-1 gap-2 sm:grid-cols-2">
              {LYRICS_PROVIDERS.map((p, i) => (
                <div
                  key={p.name}
                  className="flex items-start gap-2.5 rounded-xl border border-white/[0.07] bg-white/[0.025] px-3.5 py-2.5"
                >
                  <span className="mt-0.5 font-mono text-[11px] text-[#787e86] tabular-nums">
                    {String(i + 1).padStart(2, "0")}
                  </span>
                  <div className="min-w-0">
                    <p className="text-[13px] font-semibold text-[#f5f5f7]">{p.name}</p>
                    <p className="text-[12px] leading-snug text-[#9aa0a6]">{p.detail}</p>
                  </div>
                </div>
              ))}
            </div>

            <div className="mt-5 flex items-start gap-3 rounded-2xl border border-white/[0.09] bg-white/[0.03] p-4 text-[13px] leading-relaxed text-[#b4b9c0]">
              <Lock className="mt-0.5 h-4 w-4 shrink-0 text-[#7ce8b9]" aria-hidden="true" />
              <p>
                On-device romanization handles Japanese Hepburn (Kuromoji IPADIC), Korean Revised
                Romanization, and Chinese Pinyin. Online lookups send only title, artist, album,
                and duration—never your server URL, username, or file paths.
              </p>
            </div>
          </div>
        </div>

        {/* Chapter 3 — Radio Mixer Bento */}
        <div className="surface-card rounded-[28px] p-6 sm:p-10">
          <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
            <div className="lg:col-span-5">
              <div className="inline-flex items-center gap-2 rounded-full border border-white/10 bg-white/[0.04] px-3 py-1 font-mono text-[11px] text-[#9aa0a6]">
                <Shuffle className="h-3.5 w-3.5" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <span>Phase 12.4 Radio Mixer</span>
              </div>
              <h2 className="mt-4 text-[clamp(1.7rem,3vw,2.35rem)] font-semibold leading-[1.14] tracking-[-0.03em] text-[#f5f5f7]">
                Tap once. A balanced queue builds itself.
              </h2>
              <p className="mt-4 text-[15px] leading-[1.68] text-[#a8aeb6]">
                Instead of dumping twenty tracks by the same artist, Vusic applies a strict
                4-tier quota mixer across 10, 20, 30, and 50 song batches with collaborator-aware
                anti-clumping spacing. Works on Navidrome, OpenSubsonic, Jellyfin, Google Drive,
                and Offline libraries.
              </p>
            </div>

            <div className="lg:col-span-7">
              {/* Proportional visual quota bar */}
              <div
                className="quota-bar flex h-5 w-full overflow-hidden rounded-full border border-white/10"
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

              <div className="mt-6 grid gap-3 sm:grid-cols-2">
                {RADIO_QUOTAS.map((q) => (
                  <div
                    key={q.label}
                    className="rounded-2xl border border-white/[0.08] bg-[#0b0b0e] p-4"
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="flex items-center gap-2 text-[14px] font-semibold text-[#f5f5f7]">
                        <span
                          className="h-2.5 w-2.5 rounded-full"
                          style={{ backgroundColor: q.color }}
                          aria-hidden="true"
                        />
                        {q.label}
                      </span>
                      <span className="font-mono text-[15px] font-semibold text-[#f5f5f7] tabular-nums">
                        {q.pct}%
                      </span>
                    </div>
                    <p className="mt-1.5 text-[13px] leading-snug text-[#9aa0a6]">{q.note}</p>
                  </div>
                ))}
              </div>
            </div>
          </div>
        </div>

        {/* Chapter 4 — Auto-Cache & Audio Engine */}
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <div className="lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
              04 · Offline &amp; Audio Engine
            </p>
            <h2 className="mt-3 text-[clamp(1.85rem,3.4vw,2.65rem)] font-semibold leading-[1.12] tracking-[-0.03em] text-[#f5f5f7]">
              Built for commutes, tunnels, and lossless files.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a8aeb6]">
              Prefetch caching eliminates gaps between tracks while resumable WorkManager
              downloads keep albums and cover art available completely offline with reference-counted
              storage pruning.
            </p>

            <div className="mt-7 grid gap-3 sm:grid-cols-2">
              {AUDIO_SPECS.map((spec) => (
                <div
                  key={spec.label}
                  className="rounded-2xl border border-white/[0.08] bg-white/[0.025] p-4"
                >
                  <p className="text-[14px] font-semibold text-[#f5f5f7]">{spec.label}</p>
                  <p className="mt-1 text-[13px] leading-snug text-[#9aa0a6]">{spec.detail}</p>
                </div>
              ))}
            </div>
          </div>

          <div className="grid grid-cols-2 items-center gap-4 sm:gap-6 lg:col-span-6">
            <DeviceFrame
              src="/screens/now-playing-emerald.png"
              alt="Vusic emerald dynamic theme Now Playing screen"
              width={298}
              height={634}
              caption="Instant playback"
            />
            <DeviceFrame
              src="/screens/cached-library.png"
              alt="Vusic Cached collection showing offline ready tracks"
              width={332}
              height={720}
              className="mt-8"
              caption="Cached collection"
            />
          </div>
        </div>

        {/* Chapter 5 — Multi-Server Setup, Android Auto & Widgets */}
        <div className="grid items-center gap-12 lg:grid-cols-12">
          <div className="order-2 flex justify-center lg:order-1 lg:col-span-5">
            <DeviceFrame
              src="/screens/add-server.png"
              alt="Vusic Add server screen with Navidrome, OpenSubsonic, Jellyfin, and Google Drive options"
              width={396}
              height={848}
              className="w-full max-w-[300px]"
              caption="Per-profile TLS & credentials"
            />
          </div>

          <div className="order-1 lg:order-2 lg:col-span-7">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
              05 · Beyond the Phone
            </p>
            <h2 className="mt-3 text-[clamp(1.85rem,3.4vw,2.65rem)] font-semibold leading-[1.12] tracking-[-0.03em] text-[#f5f5f7]">
              Home screen, dashboard, and multiple servers in sync.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a8aeb6]">
              Every surface talks to the same Media3 <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f5f5f7]">MediaSession</code>, so
              the queue, mini player, car head unit, and home widget never disagree.
            </p>

            <div className="mt-8 grid gap-4 sm:grid-cols-2">
              <div className="surface-card rounded-2xl p-5">
                <Car className="h-5 w-5" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <h3 className="mt-3 text-[15px] font-semibold text-[#f5f5f7]">Android Auto</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9aa0a6]">
                  Full MediaLibraryService with Home, Library, Favorites, Downloads, voice search,
                  shuffle, repeat, and seeking.
                </p>
              </div>
              <div className="surface-card rounded-2xl p-5">
                <LayoutGrid className="h-5 w-5" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <h3 className="mt-3 text-[15px] font-semibold text-[#f5f5f7]">Glance Widgets</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9aa0a6]">
                  Compact and large home screen widgets with transport controls that survive the
                  app process being killed.
                </p>
              </div>
              <div className="surface-card rounded-2xl p-5">
                <SlidersHorizontal className="h-5 w-5" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <h3 className="mt-3 text-[15px] font-semibold text-[#f5f5f7]">Per-Tab Customization</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9aa0a6]">
                  Independent grid/list view and sort order across Playlists, Downloads, Albums,
                  Artists, and Songs.
                </p>
              </div>
              <div className="surface-card rounded-2xl p-5">
                <Wifi className="h-5 w-5" style={{ color: "var(--accent)" }} aria-hidden="true" />
                <h3 className="mt-3 text-[15px] font-semibold text-[#f5f5f7]">Home-Lab TLS</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9aa0a6]">
                  Per-host self-signed certificate trust, LAN HTTP support, and a built-in
                  connection tester.
                </p>
              </div>
            </div>

            <div className="mt-5 flex items-center gap-2.5 text-[13px] text-[#8f969e]">
              <Disc3 className="h-4 w-4 shrink-0" aria-hidden="true" />
              <span>Accessible by default: 48dp touch targets, TalkBack descriptions, and 1.3x font scale.</span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
