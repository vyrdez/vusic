import { Check, Lock } from "lucide-react";
import { DeviceFrame } from "@/components/DeviceFrame";
import { LYRICS_PROVIDERS, RADIO_QUOTAS } from "@/data/vusic";

const AUDIO_SPECS = [
  {
    label: "Gapless ExoPlayer engine",
    detail: "Single Media3 PlayerService shared with widgets and Android Auto",
  },
  {
    label: "Volume-ramp crossfade",
    detail: "Smooth ramp transition without risking scrobble timing",
  },
  {
    label: "Peak-limited ReplayGain",
    detail: "Scales down safely, never boosts past unity, zero clipping",
  },
  {
    label: "Per-network audio quality",
    detail: "Independent bitrate and format limits for Wi-Fi vs. mobile data",
  },
  {
    label: "HTTP Range resumable downloads",
    detail: "1–5 concurrent workers with offline cover art pruning",
  },
  {
    label: "Offline scrobbles & stars",
    detail: "Queued in Room and replayed with original timestamps on reconnect",
  },
];

export function FeatureShowcase() {
  return (
    <section id="features" className="py-20 sm:py-28">
      <div className="mx-auto max-w-7xl space-y-24 px-4 sm:px-6 lg:space-y-32 lg:px-8">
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
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a7abb4]">
              Vusic extracts a Material 3 Dynamic Theme V2 palette off the main thread with LRU
              caching, enforcing WCAG AA contrast across text (4.5:1+) and controls (3:1+) in both
              Dark and Light app themes.
            </p>
            <ul className="mt-6 space-y-3 text-[15px] text-[#cfd3d9]">
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0 text-[#f4f4f6]" aria-hidden="true" />
                <span>Three player backdrops: Default matte, Gradient wash, and Blur scrim.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0 text-[#f4f4f6]" aria-hidden="true" />
                <span>Live System, Dark, and Light switching without restarting playback.</span>
              </li>
              <li className="flex items-start gap-2.5">
                <Check className="mt-1 h-4 w-4 shrink-0 text-[#f4f4f6]" aria-hidden="true" />
                <span>Lyrics alignment, 80–220% text scaling, line gap, and hide mini-player toggle.</span>
              </li>
            </ul>
          </div>

          <div className="min-w-0 lg:col-span-7">
            <p className="mb-3 font-mono text-[11px] uppercase tracking-[0.06em] text-[#787d87] sm:hidden">
              Swipe to compare screens →
            </p>
            <div className="no-scrollbar -mx-4 flex snap-x snap-mandatory gap-4 overflow-x-auto px-4 pb-2 sm:mx-0 sm:grid sm:grid-cols-3 sm:items-center sm:gap-5 sm:overflow-visible sm:px-0">
              <DeviceFrame
                src="/screens/theme-settings.png"
                alt="Vusic Appearance and Layout settings screen"
                width={282}
                height={612}
                className="w-[70vw] max-w-[250px] shrink-0 snap-center sm:mt-6 sm:w-auto sm:max-w-none"
                caption="Layout controls"
              />
              <DeviceFrame
                src="/screens/theme-indigo-player.png"
                alt="Vusic Now Playing screen tinted indigo from album artwork"
                width={282}
                height={612}
                className="w-[70vw] max-w-[250px] shrink-0 snap-center sm:w-auto sm:max-w-none"
                caption="Blur dynamic theme"
              />
              <DeviceFrame
                src="/screens/theme-light-home.png"
                alt="Vusic Home screen in Light theme with artwork tinting"
                width={315}
                height={702}
                className="w-[70vw] max-w-[250px] shrink-0 snap-center sm:mt-6 sm:w-auto sm:max-w-none"
                caption="Light home tint"
              />
            </div>
          </div>
        </div>

        {/* Chapter 2 — 9-Provider Synced Lyrics */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="order-2 min-w-0 lg:order-1 lg:col-span-6">
            <p className="mb-3 font-mono text-[11px] uppercase tracking-[0.06em] text-[#787d87] sm:hidden">
              Swipe to compare screens →
            </p>
            <div className="no-scrollbar -mx-4 flex snap-x snap-mandatory gap-4 overflow-x-auto px-4 pb-2 sm:mx-0 sm:grid sm:grid-cols-2 sm:items-center sm:gap-6 sm:overflow-visible sm:px-0">
              <DeviceFrame
                src="/screens/lyrics-sources.png"
                alt="Vusic Lyrics sources drag-to-reorder screen showing nine providers"
                width={290}
                height={572}
                className="w-[70vw] max-w-[260px] shrink-0 snap-center sm:w-auto sm:max-w-none"
                caption="9-provider priority"
              />
              <DeviceFrame
                src="/screens/lyrics-fullscreen.png"
                alt="Vusic full-screen synced lyrics view with distance opacity falloff"
                width={452}
                height={910}
                className="w-[70vw] max-w-[260px] shrink-0 snap-center sm:mt-8 sm:w-auto sm:max-w-none"
                caption="Line-synced reader"
              />
            </div>
          </div>

          <div className="order-1 min-w-0 lg:order-2 lg:col-span-6">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              02 · Lyrics &amp; Romanization
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
            >
              Synced across nine providers, romanized on device.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a7abb4]">
              Drag to prioritize providers and toggle individual sources off. Lookups use bilingual
              title/artist matching within ±3 seconds of track duration and cache negative results
              locally.
            </p>

            <dl className="mt-6 grid grid-cols-1 divide-y divide-white/[0.08] border-y border-white/[0.08] sm:grid-cols-2 sm:gap-x-6">
              {LYRICS_PROVIDERS.map((p, i) => (
                <div key={p.name} className="flex items-start gap-3 py-3">
                  <span className="mt-0.5 font-mono text-[11px] text-[#787d87] tabular-nums">
                    {String(i + 1).padStart(2, "0")}
                  </span>
                  <div className="min-w-0">
                    <dt className="text-[14px] font-semibold text-[#f4f4f6]">{p.name}</dt>
                    <dd className="text-[12px] leading-snug text-[#9b9fa8]">{p.detail}</dd>
                  </div>
                </div>
              ))}
            </dl>

            <div className="mt-5 flex items-start gap-3 border-l-2 border-[#9adbb9]/60 pl-4 text-[13px] leading-relaxed text-[#b5b9c2]">
              <Lock className="mt-0.5 h-4 w-4 shrink-0 text-[#9adbb9]" aria-hidden="true" />
              <p>
                On-device romanization handles Japanese Hepburn (Kuromoji IPADIC), Korean Revised
                Romanization, and Chinese Pinyin. Online lookups send only title, artist, album,
                and duration—never your server URL, username, or file paths.
              </p>
            </div>
          </div>
        </div>

        {/* Chapter 3 — Radio Mixer */}
        <div className="border-y border-white/[0.09] py-12 sm:py-16">
          <div className="grid gap-10 lg:grid-cols-12 lg:items-center">
            <div className="min-w-0 lg:col-span-5">
              <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
                03 · Radio Mixer (Phase 12.4)
              </p>
              <h2
                className="mt-3 font-semibold leading-[1.12] tracking-[-0.03em] text-[#f4f4f6]"
                style={{ fontSize: "clamp(1.65rem, 1.2rem + 1.5vw, 2.35rem)" }}
              >
                Tap once. A balanced queue builds itself.
              </h2>
              <p className="mt-4 text-[15px] leading-[1.68] text-[#a7abb4]">
                Instead of repeating twenty songs by one artist, Vusic applies a 4-tier quota mixer
                across 10, 20, 30, and 50 track batches with collaborator-aware anti-clumping
                spacing. Works on Navidrome, OpenSubsonic, Jellyfin, Google Drive, and Offline
                libraries.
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

              <div className="mt-6 grid divide-y divide-white/[0.08] border-b border-white/[0.08] sm:grid-cols-2 sm:gap-x-8 sm:divide-y-0">
                {RADIO_QUOTAS.map((q) => (
                  <div key={q.label} className="border-t border-white/[0.08] py-4">
                    <div className="flex items-center justify-between gap-2">
                      <span className="flex items-center gap-2 text-[14px] font-semibold text-[#f4f4f6]">
                        <span
                          className="h-2.5 w-2.5 shrink-0 rounded-full"
                          style={{ backgroundColor: q.color }}
                          aria-hidden="true"
                        />
                        {q.label}
                      </span>
                      <span className="font-mono text-[15px] font-semibold text-[#f4f4f6] tabular-nums">
                        {q.pct}%
                      </span>
                    </div>
                    <p className="mt-1.5 text-[13px] leading-snug text-[#9b9fa8]">{q.note}</p>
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
              04 · Offline &amp; Audio Engine
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
            >
              Built for commutes, tunnels, and lossless files.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a7abb4]">
              Prefetch caching eliminates gaps between tracks while resumable WorkManager
              downloads keep albums and cover art available offline with reference-counted storage
              pruning.
            </p>

            <dl className="mt-7 grid gap-x-8 divide-y divide-white/[0.08] border-y border-white/[0.08] sm:grid-cols-2 sm:divide-y-0">
              {AUDIO_SPECS.map((spec) => (
                <div key={spec.label} className="border-t border-white/[0.08] py-4 sm:first:border-t-0 sm:[&:nth-child(2)]:border-t-0">
                  <dt className="text-[14px] font-semibold text-[#f4f4f6]">{spec.label}</dt>
                  <dd className="mt-1 text-[13px] leading-snug text-[#9b9fa8]">{spec.detail}</dd>
                </div>
              ))}
            </dl>
          </div>

          <div className="min-w-0 lg:col-span-6">
            <p className="mb-3 font-mono text-[11px] uppercase tracking-[0.06em] text-[#787d87] sm:hidden">
              Swipe to compare screens →
            </p>
            <div className="no-scrollbar -mx-4 flex snap-x snap-mandatory gap-4 overflow-x-auto px-4 pb-2 sm:mx-0 sm:grid sm:grid-cols-2 sm:items-center sm:gap-6 sm:overflow-visible sm:px-0">
              <DeviceFrame
                src="/screens/now-playing-emerald.png"
                alt="Vusic emerald dynamic theme Now Playing screen"
                width={298}
                height={634}
                className="w-[70vw] max-w-[260px] shrink-0 snap-center sm:w-auto sm:max-w-none"
                caption="Instant playback"
              />
              <DeviceFrame
                src="/screens/cached-library.png"
                alt="Vusic Cached collection showing offline ready tracks"
                width={332}
                height={720}
                className="w-[70vw] max-w-[260px] shrink-0 snap-center sm:mt-8 sm:w-auto sm:max-w-none"
                caption="Cached collection"
              />
            </div>
          </div>
        </div>

        {/* Chapter 5 — Multi-Server Setup, Android Auto & Widgets */}
        <div className="grid items-center gap-10 lg:grid-cols-12 lg:gap-12">
          <div className="order-2 flex justify-center lg:order-1 lg:col-span-5">
            <DeviceFrame
              src="/screens/add-server.png"
              alt="Vusic Add server screen with Navidrome, OpenSubsonic, Jellyfin, and Google Drive options"
              width={396}
              height={848}
              className="w-full max-w-[290px]"
              caption="Per-profile TLS & credentials"
            />
          </div>

          <div className="order-1 min-w-0 lg:order-2 lg:col-span-7">
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              05 · Beyond the Phone
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
            >
              Home screen, dashboard, and multiple servers in sync.
            </h2>
            <p className="mt-4 text-[16px] leading-[1.68] text-[#a7abb4]">
              Every surface talks to the same Media3{" "}
              <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f4f4f6]">
                MediaSession
              </code>
              , so the queue, mini player, car head unit, and home widget never disagree.
            </p>

            <div className="mt-8 grid gap-x-8 divide-y divide-white/[0.08] border-y border-white/[0.08] sm:grid-cols-2 sm:divide-y-0">
              <div className="py-5 sm:border-b sm:border-white/[0.08]">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Android Auto</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9b9fa8]">
                  Full MediaLibraryService with Home, Library, Favorites, Downloads, voice search,
                  shuffle, repeat, and seeking.
                </p>
              </div>
              <div className="py-5 sm:border-b sm:border-white/[0.08]">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Glance Widgets</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9b9fa8]">
                  Compact and large home screen widgets with transport controls that survive the
                  app process being killed.
                </p>
              </div>
              <div className="py-5">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Per-Tab Customization</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9b9fa8]">
                  Independent grid/list view and sort order across Playlists, Downloads, Albums,
                  Artists, and Songs.
                </p>
              </div>
              <div className="py-5">
                <h3 className="text-[15px] font-semibold text-[#f4f4f6]">Home-Lab TLS</h3>
                <p className="mt-1.5 text-[14px] leading-relaxed text-[#9b9fa8]">
                  Per-host self-signed certificate trust, LAN HTTP support, and a built-in
                  connection tester.
                </p>
              </div>
            </div>

            <p className="mt-5 text-[13px] text-[#8d929c]">
              Accessible by default: 48dp touch targets, TalkBack descriptions, and 1.3x font scale.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
