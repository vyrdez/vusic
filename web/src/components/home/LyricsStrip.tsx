"use client";

import Image from "next/image";
import { useMemo, useState } from "react";
import { ArrowDown, ArrowUp, Check, Lock, RotateCcw, ShieldCheck, X } from "lucide-react";
import { useDynamicTheme } from "@/components/DynamicThemeProvider";
import { LYRICS_PROVIDERS } from "@/data/vusic";
import { cn, formatTime } from "@/lib/utils";

type ProviderItem = (typeof LYRICS_PROVIDERS)[number];

export function LyricsStrip() {
  const { activeTrack, elapsed, setElapsed } = useDynamicTheme();
  const [order, setOrder] = useState<ProviderItem[]>(() => [...LYRICS_PROVIDERS]);
  const [disabled, setDisabled] = useState<Record<string, boolean>>({});
  const [hoveredName, setHoveredName] = useState<string | null>(order[1]?.name ?? null);
  const [privacyOpen, setPrivacyOpen] = useState(false);

  function moveProvider(index: number, delta: -1 | 1) {
    const target = index + delta;
    if (target < 0 || target >= order.length) return;
    setOrder((prev) => {
      const next = [...prev];
      const [item] = next.splice(index, 1);
      next.splice(target, 0, item);
      return next;
    });
  }

  function toggleProvider(name: string) {
    setDisabled((prev) => ({ ...prev, [name]: !prev[name] }));
  }

  function resetOrder() {
    setOrder([...LYRICS_PROVIDERS]);
    setDisabled({});
  }

  const activeLyricIdx = useMemo(() => {
    let idx = 0;
    for (let i = 0; i < activeTrack.lyrics.length; i++) {
      if (elapsed >= activeTrack.lyrics[i].time) idx = i;
      else break;
    }
    return idx;
  }, [elapsed, activeTrack.lyrics]);

  const highlighted =
    order.find((p) => p.name === hoveredName) ??
    order.find((p) => !disabled[p.name]) ??
    order[0];

  const isModified =
    Object.values(disabled).some(Boolean) ||
    order.some((item, i) => item.name !== LYRICS_PROVIDERS[i].name);

  return (
    <section
      aria-labelledby="lyrics-ladder-heading"
      className="overflow-x-clip border-b border-white/[0.08] bg-[#09090b] py-16 sm:py-24 lg:py-28"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
          <div>
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              Lyrics engine
            </p>
            <h2
              id="lyrics-ladder-heading"
              className="mt-2 font-display font-bold leading-[1.05] tracking-[-0.032em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.95rem, 1.3rem + 2vw, 3rem)" }}
            >
              Nine providers. Zero leaks.
            </h2>
          </div>

          <button
            type="button"
            aria-expanded={privacyOpen}
            onClick={() => setPrivacyOpen((v) => !v)}
            className={cn(
              "pressable inline-flex min-h-[42px] w-fit cursor-pointer items-center gap-2 rounded-full border px-4 text-[13px] font-medium",
              privacyOpen
                ? "border-[var(--player-accent)] bg-[var(--player-accent-soft)] text-[#f4f4f6]"
                : "border-white/[0.14] bg-[#111114] text-[#d0d4dc] hover:border-white/25",
            )}
          >
            <ShieldCheck className="h-4 w-4 text-[var(--player-accent)]" aria-hidden="true" />
            <span>{privacyOpen ? "Hide privacy check" : "What gets sent?"}</span>
          </button>
        </div>

        {/* Expandable zero-leak disclosure strip */}
        <div data-open={privacyOpen} className="disclosure-body">
          <div className="disclosure-inner">
            <div className="mt-6 grid gap-4 rounded-2xl border border-white/[0.1] bg-[#111114] p-5 sm:grid-cols-2">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-[0.08em] text-[var(--player-accent)]">
                  Sent to lookup lyrics
                </p>
                <ul className="mt-2.5 flex flex-wrap gap-2 text-[13px] text-[#e1e4ea]">
                  {["Title", "Artist", "Album", "Duration"].map((f) => (
                    <li
                      key={f}
                      className="inline-flex items-center gap-1.5 rounded-full border border-white/10 bg-white/[0.04] px-3 py-1"
                    >
                      <Check className="h-3.5 w-3.5 text-[var(--player-accent)]" aria-hidden="true" />
                      {f}
                    </li>
                  ))}
                </ul>
              </div>
              <div>
                <p className="font-mono text-[11px] uppercase tracking-[0.08em] text-[#9b9fa8]">
                  Never leaves your phone
                </p>
                <ul className="mt-2.5 flex flex-wrap gap-2 text-[13px] text-[#a7abb4]">
                  {["Server URL", "Username / password", "File paths", "OAuth tokens"].map((f) => (
                    <li
                      key={f}
                      className="inline-flex items-center gap-1.5 rounded-full border border-white/[0.08] bg-[#09090b] px-3 py-1"
                    >
                      <X className="h-3.5 w-3.5 text-[#8d929c]" aria-hidden="true" />
                      {f}
                    </li>
                  ))}
                </ul>
              </div>
            </div>
          </div>
        </div>

        <div className="mt-10 grid gap-6 lg:grid-cols-12 lg:gap-8">
          {/* Left: Interactive reorderable 9-provider fallback ladder */}
          <div className="min-w-0 rounded-[24px] border border-white/[0.1] bg-[#101014] p-4 sm:p-6 lg:col-span-6">
            <div className="mb-3 flex items-center justify-between gap-2 px-1">
              <p className="text-[13px] font-medium text-[#c9cdd4]">
                Tried top to bottom — reorder or toggle off
              </p>
              {isModified ? (
                <button
                  type="button"
                  onClick={resetOrder}
                  className="pressable inline-flex items-center gap-1 rounded-full border border-white/12 px-2.5 py-1 text-[11px] font-medium text-[#cfd3d9] hover:bg-white/[0.06]"
                >
                  <RotateCcw className="h-3 w-3" aria-hidden="true" />
                  <span>Reset</span>
                </button>
              ) : null}
            </div>

            <ol className="divide-y divide-white/[0.07]">
              {order.map((p, idx) => {
                const off = Boolean(disabled[p.name]);
                const active = hoveredName === p.name;
                return (
                  <li
                    key={p.name}
                    onPointerEnter={(e) => {
                      if (e.pointerType === "mouse") setHoveredName(p.name);
                    }}
                    className={cn(
                      "group flex items-center gap-3 rounded-xl px-2 py-2.5 transition-colors duration-200",
                      active ? "bg-white/[0.045]" : "hover:bg-white/[0.025]",
                      off && "opacity-45",
                    )}
                  >
                    <span className="w-5 shrink-0 font-mono text-[11px] text-[#787d87] tabular-nums">
                      {idx + 1}
                    </span>
                    <div className="min-w-0 flex-1">
                      <p className="truncate text-[14px] font-semibold text-[#f4f4f6]">{p.name}</p>
                      <p className="line-clamp-2 text-[12px] leading-snug text-[#9b9fa8] sm:truncate">
                        {p.detail}
                      </p>
                    </div>

                    <div className="flex shrink-0 items-center gap-1">
                      <button
                        type="button"
                        aria-label={`Move ${p.name} up`}
                        disabled={idx === 0}
                        onClick={() => moveProvider(idx, -1)}
                        className="pressable inline-flex h-7 w-7 cursor-pointer items-center justify-center rounded-full text-[#9b9fa8] hover:bg-white/10 hover:text-white disabled:cursor-not-allowed disabled:opacity-25"
                      >
                        <ArrowUp className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        aria-label={`Move ${p.name} down`}
                        disabled={idx === order.length - 1}
                        onClick={() => moveProvider(idx, 1)}
                        className="pressable inline-flex h-7 w-7 cursor-pointer items-center justify-center rounded-full text-[#9b9fa8] hover:bg-white/10 hover:text-white disabled:cursor-not-allowed disabled:opacity-25"
                      >
                        <ArrowDown className="h-3.5 w-3.5" />
                      </button>
                      <button
                        type="button"
                        role="switch"
                        aria-checked={!off}
                        aria-label={`Toggle ${p.name}`}
                        onClick={() => toggleProvider(p.name)}
                        className={cn(
                          "ml-1 inline-flex h-6 w-10 cursor-pointer items-center rounded-full p-0.5 transition-colors duration-200",
                          !off ? "bg-[var(--player-accent)]" : "bg-white/[0.14]",
                        )}
                      >
                        <span
                          className={cn(
                            "h-5 w-5 rounded-full bg-[#09090b] transition-transform duration-200",
                            !off ? "translate-x-4" : "translate-x-0",
                          )}
                        />
                      </button>
                    </div>
                  </li>
                );
              })}
            </ol>
          </div>

          {/* Right: Live synced reader tied to Vusic's own active Playground track */}
          <div className="relative flex min-w-0 flex-col justify-between overflow-hidden rounded-[24px] border border-white/[0.1] bg-[#111114] p-6 sm:p-8 lg:col-span-6">
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-0"
              style={{
                background:
                  "radial-gradient(65% 65% at 85% 20%, var(--player-accent-glow) 0%, transparent 72%)",
                transition: "background 450ms var(--ease-out)",
              }}
            />

            <div className="relative z-10 flex items-center justify-between gap-3">
              <div className="flex min-w-0 items-center gap-3">
                <Image
                  src={activeTrack.coverSrc}
                  alt={activeTrack.coverAlt}
                  width={44}
                  height={44}
                  className="h-11 w-11 shrink-0 rounded-xl border border-white/15 object-cover"
                />
                <div className="min-w-0">
                  <p className="truncate text-[14px] font-semibold text-[#f4f4f6]">
                    {activeTrack.title}
                  </p>
                  <p className="truncate text-[12px] text-[#9b9fa8]">
                    {activeTrack.artist} · {activeTrack.backend}
                  </p>
                </div>
              </div>
              <span className="shrink-0 rounded-full border border-white/[0.12] bg-black/35 px-3 py-1 font-mono text-[11px] text-[#d4d7dc]">
                {highlighted.name}
              </span>
            </div>

            <div className="relative z-10 my-8 space-y-3">
              {activeTrack.lyrics.slice(0, 6).map((line, i) => {
                const isActive = i === activeLyricIdx;
                const dist = Math.abs(i - activeLyricIdx);
                const opacity = isActive ? 1 : dist === 1 ? 0.56 : 0.28;
                return (
                  <button
                    key={`${activeTrack.id}-strip-${line.time}`}
                    type="button"
                    data-active={isActive}
                    onClick={() => setElapsed(line.time)}
                    className="lyr-demo-row flex w-full cursor-pointer items-baseline gap-4 text-left"
                    style={{ opacity }}
                  >
                    <span className="w-10 shrink-0 font-mono text-[11px] text-[#9b9fa8] tabular-nums">
                      {formatTime(line.time)}
                    </span>
                    <span
                      className={cn(
                        "leading-snug tracking-[-0.02em]",
                        isActive
                          ? "font-display text-[22px] font-bold text-[#f4f4f6] sm:text-[26px]"
                          : "text-[17px] font-medium text-[#d4d7dc] sm:text-[19px]",
                      )}
                    >
                      {line.text}
                    </span>
                  </button>
                );
              })}
            </div>

            <div className="relative z-10 flex items-center justify-between gap-3 border-t border-white/[0.09] pt-4 text-[12px] text-[#9b9fa8]">
              <span className="inline-flex items-center gap-1.5">
                <Lock className="h-3.5 w-3.5 text-[var(--player-accent)]" aria-hidden="true" />
                <span>Synced with the player preview above · tap any line to seek</span>
              </span>
              <span className="hidden shrink-0 font-mono text-[#cfd3d9] sm:inline">
                CJK romanize ready
              </span>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
