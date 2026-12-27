"use client";

import Image from "next/image";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useCallback, useEffect, useLayoutEffect, useRef, useState } from "react";
import { Download, Menu, X } from "lucide-react";
import { RELEASES_URL, REPO_URL } from "@/data/vusic";
import { saveRouteScroll } from "@/lib/scrollMemory";
import { cn } from "@/lib/utils";

interface NavbarProps {
  latestVersion: string;
  downloadUrl?: string;
}

const NAV_LINKS = [
  { href: "/", label: "Home" },
  { href: "/docs", label: "Docs" },
  { href: "/changelog", label: "Changelog" },
  { href: "/privacy", label: "Privacy" },
];

interface PillMetrics {
  left: number;
  width: number;
  ready: boolean;
}

export function Navbar({ latestVersion, downloadUrl }: NavbarProps) {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const [pendingHref, setPendingHref] = useState<string | null>(null);
  const [pill, setPill] = useState<PillMetrics>({ left: 0, width: 0, ready: false });
  const [animatePill, setAnimatePill] = useState(false);

  const navRef = useRef<HTMLElement>(null);
  const pillRef = useRef<HTMLSpanElement>(null);
  const linkRefs = useRef<Record<string, HTMLAnchorElement | null>>({});

  // Clear optimistic target as soon as the router lands on the new pathname
  useEffect(() => {
    setOpen(false);
    setPendingHref(null);
  }, [pathname]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  // Determine active route tab (optimistically uses pendingHref at 0ms on click)
  const effectivePath = pendingHref ?? pathname;
  const activeHref = NAV_LINKS.some((l) => l.href === effectivePath) ? effectivePath : null;

  const measurePill = useCallback(() => {
    if (!activeHref) {
      setPill((prev) => (prev.ready ? { ...prev, ready: false } : prev));
      return;
    }
    const el = linkRefs.current[activeHref];
    if (!el) return;
    setPill({
      left: el.offsetLeft,
      width: el.offsetWidth,
      ready: true,
    });
  }, [activeHref]);

  useLayoutEffect(() => {
    measurePill();
  }, [measurePill]);

  // Enable CSS transition only after first paint so the pill never flies in from x=0 on load
  useEffect(() => {
    const raf = window.requestAnimationFrame(() => setAnimatePill(true));
    return () => window.cancelAnimationFrame(raf);
  }, []);

  // Keep pill aligned across window resizes and font shifts
  useEffect(() => {
    const navEl = navRef.current;
    if (!navEl || typeof ResizeObserver === "undefined") return;
    const ro = new ResizeObserver(() => measurePill());
    ro.observe(navEl);
    window.addEventListener("resize", measurePill);
    return () => {
      ro.disconnect();
      window.removeEventListener("resize", measurePill);
    };
  }, [measurePill]);

  function handleNavClick(href: string) {
    saveRouteScroll(pathname);
    // Drive the white pill imperatively at 0ms so it glides immediately on click
    const el = linkRefs.current[href];
    const pillEl = pillRef.current;
    if (el && pillEl) {
      pillEl.style.transition =
        "transform 220ms cubic-bezier(0.23, 1, 0.32, 1), width 220ms cubic-bezier(0.23, 1, 0.32, 1), opacity 140ms ease";
      pillEl.style.width = `${el.offsetWidth}px`;
      pillEl.style.transform = `translate3d(${el.offsetLeft}px, 0, 0)`;
      pillEl.style.opacity = "1";
    }
    if (href !== pathname) {
      setPendingHref(href);
    }
    setOpen(false);
  }

  const primaryHref = downloadUrl ?? RELEASES_URL;

  return (
    <header
      className="sticky top-0 z-50 border-b border-white/[0.09] bg-[#09090b]/92 backdrop-blur-md"
      style={{
        paddingTop: "env(safe-area-inset-top, 0px)",
        paddingLeft: "env(safe-area-inset-left, 0px)",
        paddingRight: "env(safe-area-inset-right, 0px)",
      }}
    >
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-3 px-4 sm:px-6 lg:px-8">
        <div className="flex min-w-0 items-center gap-3">
          <Link
            href="/"
            scroll={false}
            onClick={() => handleNavClick("/")}
            className="pressable inline-flex min-h-[44px] items-center gap-2.5 rounded-full pr-2 text-[#f4f4f6]"
            aria-label="Vusic home"
          >
            <Image
              src="/vusic-icon.svg"
              alt=""
              width={28}
              height={28}
              className="shrink-0 rounded-lg border border-white/15"
              priority
            />
            <span className="whitespace-nowrap font-[family-name:var(--font-display)] text-[17px] font-semibold tracking-[-0.02em]">
              Vusic
            </span>
          </Link>
          <Link
            href="/changelog"
            scroll={false}
            onClick={() => handleNavClick("/changelog")}
            className="pressable hidden shrink-0 rounded-full border border-white/10 bg-white/[0.03] px-2.5 py-0.5 font-mono text-[11px] font-medium text-[#9b9fa8] sm:inline-flex"
          >
            {latestVersion}
          </Link>
        </div>

        {/* Pure CSS-measured sliding white pill (zero layoutId wobble or flicker) */}
        <nav
          ref={navRef}
          aria-label="Primary"
          className="relative hidden items-center gap-1 lg:flex"
        >
          <span
            ref={pillRef}
            aria-hidden="true"
            className="pointer-events-none absolute inset-y-0 left-0 z-0 rounded-full bg-[#f4f4f6]"
            style={{
              width: `${pill.width}px`,
              transform: `translate3d(${pill.left}px, 0, 0)`,
              opacity: pill.ready ? 1 : 0,
              transition: animatePill
                ? "transform 220ms cubic-bezier(0.23, 1, 0.32, 1), width 220ms cubic-bezier(0.23, 1, 0.32, 1), opacity 140ms ease"
                : "none",
            }}
          />

          {NAV_LINKS.map((item) => {
            const active = activeHref === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                scroll={false}
                ref={(node) => {
                  linkRefs.current[item.href] = node;
                }}
                onClick={() => handleNavClick(item.href)}
                aria-current={pathname === item.href ? "page" : undefined}
                className={cn(
                  "pressable relative z-10 inline-flex min-h-[40px] shrink-0 items-center whitespace-nowrap rounded-full px-4 text-[14px] font-medium",
                  active ? "text-[#09090b]" : "nav-link text-[#9b9fa8]",
                )}
              >
                {item.label}
              </Link>
            );
          })}
          <a
            href={REPO_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="nav-link pressable relative z-10 inline-flex min-h-[40px] shrink-0 items-center whitespace-nowrap rounded-full px-4 text-[14px] font-medium text-[#9b9fa8]"
          >
            GitHub
          </a>
        </nav>

        <div className="flex shrink-0 items-center gap-2">
          <a
            href={primaryHref}
            className="pressable pressable-cta inline-flex min-h-[40px] items-center gap-2 whitespace-nowrap rounded-full bg-[#f4f4f6] px-4 text-[14px] font-semibold text-[#09090b] max-sm:hidden"
          >
            <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
            <span>Download APK</span>
          </a>

          <button
            type="button"
            aria-label={open ? "Close menu" : "Open menu"}
            aria-expanded={open}
            aria-controls="mobile-nav"
            onClick={() => setOpen((v) => !v)}
            className="pressable pressable-ghost inline-flex h-11 w-11 items-center justify-center rounded-full border border-white/12 bg-white/[0.03] text-[#f4f4f6] lg:hidden"
          >
            {open ? (
              <X className="h-5 w-5" aria-hidden="true" />
            ) : (
              <Menu className="h-5 w-5" aria-hidden="true" />
            )}
          </button>
        </div>
      </div>

      {/* Opaque mobile drawer */}
      <div
        id="mobile-nav"
        data-open={open}
        className="mobile-drawer absolute inset-x-0 top-full border-b border-white/[0.12] bg-[#09090b] px-4 pb-5 pt-3 shadow-[0_24px_48px_rgba(0,0,0,0.85)] lg:hidden"
      >
        <nav aria-label="Mobile" className="flex flex-col gap-1">
          {NAV_LINKS.map((item) => {
            const active = activeHref === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                scroll={false}
                aria-current={pathname === item.href ? "page" : undefined}
                onClick={() => handleNavClick(item.href)}
                className={cn(
                  "pressable flex min-h-[44px] items-center rounded-xl px-3.5 text-[15px] font-medium",
                  active ? "bg-[#f4f4f6] text-[#09090b]" : "text-[#c4c8ce]",
                )}
              >
                {item.label}
              </Link>
            );
          })}
          <a
            href={REPO_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="pressable flex min-h-[44px] items-center rounded-xl px-3.5 text-[15px] font-medium text-[#c4c8ce]"
          >
            GitHub
          </a>
          <a
            href={primaryHref}
            className="pressable mt-2 flex min-h-[46px] items-center justify-center gap-2 rounded-full bg-[#f4f4f6] px-4 text-[15px] font-semibold text-[#09090b]"
          >
            <Download className="h-4 w-4" aria-hidden="true" />
            <span>Download {latestVersion} APK</span>
          </a>
        </nav>
      </div>
    </header>
  );
}
