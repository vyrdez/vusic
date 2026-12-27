"use client";

import { usePathname } from "next/navigation";
import { useEffect, useLayoutEffect, useRef, type ReactNode } from "react";
import {
  readRouteScroll,
  saveRouteScroll,
} from "@/lib/scrollMemory";

export function PageTransition({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const prevPathRef = useRef<string>(pathname);
  const pathMountedAtRef = useRef<number>(Date.now());

  // Disable browser auto-scroll restoration so it never fights our exact route scroll memory
  useEffect(() => {
    if ("scrollRestoration" in window.history) {
      window.history.scrollRestoration = "manual";
    }
  }, []);

  // Synchronously jump to the route's exact saved scroll offset (0 for unvisited routes)
  useLayoutEffect(() => {
    if (prevPathRef.current === pathname) return;
    prevPathRef.current = pathname;
    pathMountedAtRef.current = Date.now();

    if (!window.location.hash) {
      const targetY = readRouteScroll(pathname);
      window.scrollTo({ top: targetY, behavior: "instant" as ScrollBehavior });
    }
  }, [pathname]);

  // Save scroll position for the active route while settled
  useEffect(() => {
    let rafId = 0;
    const onScroll = () => {
      // Ignore synthetic scroll event fired by our own synchronous jump right after mount
      if (Date.now() - pathMountedAtRef.current < 80 || rafId) return;
      rafId = window.requestAnimationFrame(() => {
        rafId = 0;
        saveRouteScroll(pathname);
      });
    };

    window.addEventListener("scroll", onScroll, { passive: true });
    return () => {
      window.removeEventListener("scroll", onScroll);
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [pathname]);

  return (
    <div key={pathname} className="route-enter">
      {children}
    </div>
  );
}
