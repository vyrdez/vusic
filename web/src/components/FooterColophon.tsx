"use client";

import { useRef } from "react";

export function FooterColophon() {
  const bandRef = useRef<HTMLDivElement>(null);
  const wordRef = useRef<HTMLDivElement>(null);

  function handleMove(e: React.PointerEvent<HTMLDivElement>) {
    if (e.pointerType !== "mouse") return;
    const band = bandRef.current;
    const word = wordRef.current;
    if (!band || !word) return;

    const br = band.getBoundingClientRect();
    band.style.setProperty("--bx", `${e.clientX - br.left}px`);
    band.style.setProperty("--by", `${e.clientY - br.top}px`);
    band.style.setProperty("--f-lit", "1");

    const wr = word.getBoundingClientRect();
    word.style.setProperty("--fx", `${e.clientX - wr.left}px`);
    word.style.setProperty("--fy", `${e.clientY - wr.top}px`);
  }

  function handleLeave() {
    bandRef.current?.style.setProperty("--f-lit", "0");
  }

  return (
    <div
      ref={bandRef}
      onPointerMove={handleMove}
      onPointerLeave={handleLeave}
      aria-hidden="true"
      className="colophon-band mx-auto mt-10 flex max-w-7xl select-none items-center justify-center px-4 py-6 sm:px-6 sm:py-8 lg:px-8"
    >
      <div className="colophon-glow pointer-events-none absolute inset-0" />
      <div className="relative flex w-full items-center justify-between border-y border-white/[0.06] py-5 sm:py-6">
        <span className="hidden font-mono text-[11px] uppercase tracking-[0.14em] text-[#787e86] sm:inline">
          Own your library
        </span>
        <div
          ref={wordRef}
          className="relative mx-auto font-display font-bold lowercase leading-[0.86] tracking-[-0.045em]"
        >
          <span
            className="colophon-stroke block"
            style={{ fontSize: "clamp(3.2rem, 9vw, 6.8rem)" }}
          >
            vusic.
          </span>
          <span
            className="colophon-fill pointer-events-none absolute inset-0 block"
            style={{ fontSize: "clamp(3.2rem, 9vw, 6.8rem)" }}
          >
            vusic.
          </span>
        </div>
        <span className="hidden font-mono text-[11px] uppercase tracking-[0.14em] text-[#787e86] sm:inline">
          GPL-3.0 · Android
        </span>
      </div>
    </div>
  );
}
