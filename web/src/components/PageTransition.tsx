"use client";

import { motion } from "motion/react";
import { usePathname } from "next/navigation";
import { useEffect, useRef, type ReactNode } from "react";

const SCROLL_PREFIX = "vusic-scroll:";

export function PageTransition({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const prevPathRef = useRef<string>(pathname);

  // Disable erratic native scroll restoration so we restore each route cleanly where left off
  useEffect(() => {
    if ("scrollRestoration" in window.history) {
      window.history.scrollRestoration = "manual";
    }
  }, []);

  // Track exact scroll offset per route so returning to a tab picks up where you left off
  useEffect(() => {
    const key = `${SCROLL_PREFIX}${pathname}`;
    let rafId = 0;

    const saveScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        rafId = 0;
        try {
          window.sessionStorage.setItem(key, String(Math.round(window.scrollY)));
        } catch {
          // Ignore storage errors
        }
      });
    };

    window.addEventListener("scroll", saveScroll, { passive: true });
    return () => {
      window.removeEventListener("scroll", saveScroll);
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, [pathname]);

  // Restore scroll position when navigating between routes (unless URL specifies a hash)
  useEffect(() => {
    if (prevPathRef.current === pathname) return;
    prevPathRef.current = pathname;

    if (window.location.hash) {
      return;
    }

    const key = `${SCROLL_PREFIX}${pathname}`;
    let savedY = 0;
    try {
      const raw = window.sessionStorage.getItem(key);
      if (raw) savedY = Math.max(0, Number(raw) || 0);
    } catch {
      savedY = 0;
    }

    const timer = window.setTimeout(() => {
      window.scrollTo({ top: savedY, behavior: "instant" as ScrollBehavior });
    }, 30);

    return () => window.clearTimeout(timer);
  }, [pathname]);

  return (
    <motion.div
      key={pathname}
      initial={{ opacity: 0.01, transform: "translateY(10px)", filter: "blur(4px)" }}
      animate={{ opacity: 1, transform: "translateY(0px)", filter: "blur(0px)" }}
      transition={{ duration: 0.34, ease: [0.23, 1, 0.32, 1] }}
      style={{ willChange: "transform, opacity, filter" }}
    >
      {children}
    </motion.div>
  );
}
