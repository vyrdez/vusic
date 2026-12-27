"use client";

import { motion } from "motion/react";
import Image from "next/image";
import Link from "next/link";
import { usePathname } from "next/navigation";
import { useEffect, useState } from "react";
import { Download, Menu, X } from "lucide-react";
import { RELEASES_URL, REPO_URL } from "@/data/vusic";
import { cn } from "@/lib/utils";

interface NavbarProps {
  latestVersion: string;
  downloadUrl?: string;
}

const NAV_LINKS = [
  { href: "/#features", id: "features", label: "Features", isRoute: false },
  { href: "/docs", id: "docs", label: "Docs", isRoute: true },
  { href: "/changelog", id: "changelog", label: "Changelog", isRoute: true },
  { href: "/privacy", id: "privacy", label: "Privacy", isRoute: true },
];

export function Navbar({ latestVersion, downloadUrl }: NavbarProps) {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);
  const [hash, setHash] = useState("");

  useEffect(() => {
    setOpen(false);
    setHash(typeof window !== "undefined" ? window.location.hash : "");
  }, [pathname]);

  useEffect(() => {
    const syncHash = () => setHash(window.location.hash);
    window.addEventListener("hashchange", syncHash);
    return () => window.removeEventListener("hashchange", syncHash);
  }, []);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  const activeNavId =
    pathname === "/docs"
      ? "docs"
      : pathname === "/changelog"
        ? "changelog"
        : pathname === "/privacy"
          ? "privacy"
          : pathname === "/" && hash === "#features"
            ? "features"
            : null;

  const primaryHref = downloadUrl ?? RELEASES_URL;

  return (
    <header
      className="sticky top-0 z-50 border-b border-white/[0.09] bg-[#09090b]/90 backdrop-blur-md"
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
            onClick={() => setHash("")}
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
            className="pressable hidden shrink-0 rounded-full border border-white/10 bg-white/[0.03] px-2.5 py-0.5 font-mono text-[11px] font-medium text-[#9b9fa8] sm:inline-flex"
          >
            {latestVersion}
          </Link>
        </div>

        <nav aria-label="Primary" className="hidden items-center gap-1 lg:flex">
          {NAV_LINKS.map((item) => {
            const active = activeNavId === item.id;
            return (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => {
                  if (item.id === "features") setHash("#features");
                }}
                aria-current={item.isRoute && active ? "page" : undefined}
                className={cn(
                  "pressable relative inline-flex min-h-[40px] shrink-0 items-center whitespace-nowrap rounded-full px-4 text-[14px] font-medium",
                  active ? "text-[#09090b]" : "nav-link text-[#9b9fa8]",
                )}
              >
                {active ? (
                  <motion.span
                    layoutId="nav-active-pill"
                    transition={{ type: "spring", stiffness: 420, damping: 34, mass: 0.8 }}
                    className="absolute inset-0 z-0 rounded-full bg-[#f4f4f6]"
                    aria-hidden="true"
                  />
                ) : null}
                <span className="relative z-10">{item.label}</span>
              </Link>
            );
          })}
          <a
            href={REPO_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="nav-link pressable inline-flex min-h-[40px] shrink-0 items-center whitespace-nowrap rounded-full px-4 text-[14px] font-medium text-[#9b9fa8]"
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
            const active = activeNavId === item.id;
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={item.isRoute && active ? "page" : undefined}
                onClick={() => setOpen(false)}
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
