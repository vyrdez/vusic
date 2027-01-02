"use client";

import { useEffect } from "react";
import { usePathname } from "next/navigation";
import Lenis from "lenis";

/**
 * Gives notched mouse wheels a short smooth glide while leaving touch screens
 * and trackpads completely native (matching Aeri's scroll feel without lag).
 */
export function SmoothScroll() {
  const pathname = usePathname();

  useEffect(() => {
    const finePointer = window.matchMedia("(any-pointer: fine)");
    const reduced = window.matchMedia("(prefers-reduced-motion: reduce)");
    if (!finePointer.matches || reduced.matches) return;

    let lastWheelAt = 0;
    let isNotchedWheel = false;

    const lenis = new Lenis({
      lerp: 0.16,
      smoothWheel: true,
      syncTouch: false,
      virtualScroll: ({ event }) => {
        if (event instanceof WheelEvent) {
          const now = event.timeStamp;
          if (now - lastWheelAt > 180) {
            isNotchedWheel =
              event.deltaMode === 1 ||
              (Math.abs(event.deltaY) >= 80 && Number.isInteger(event.deltaY));
            if (!isNotchedWheel) {
              lenis.stop();
              lenis.start();
              return false;
            }
          }
          lastWheelAt = now;
          return isNotchedWheel;
        }
        return false;
      },
    });

    let rafId = 0;
    const raf = (time: number) => {
      lenis.raf(time);
      rafId = window.requestAnimationFrame(raf);
    };
    rafId = window.requestAnimationFrame(raf);

    const onReducedChange = (e: MediaQueryListEvent) => {
      if (e.matches) {
        window.cancelAnimationFrame(rafId);
        lenis.destroy();
      }
    };
    reduced.addEventListener("change", onReducedChange);

    return () => {
      window.cancelAnimationFrame(rafId);
      reduced.removeEventListener("change", onReducedChange);
      lenis.destroy();
    };
  }, [pathname]);

  return null;
}
