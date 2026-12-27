"use client";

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
  { href: "/#features", label: "Features", isRoute: false },
  { href: "/docs", label: "Docs", isRoute: true },
  { href: "/changelog", label: "Changelog", isRoute: true },
  { href: "/privacy", label: "Privacy", isRoute: true },
];

export function Navbar({ latestVersion, downloadUrl }: NavbarProps) {
  const pathname = usePathname();
  const [open, setOpen] = useState(false);

  useEffect(() => {
    setOpen(false);
  }, [pathname]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  const primaryHref = downloadUrl ?? RELEASES_URL;

  return (
    <header className="sticky top-0 z-50 border-b border-white/[0.08] bg-[#08080a]/80 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-7xl items-center justify-between px-4 sm:px-6 lg:px-8">
        <div className="flex items-center gap-3">
          <Link
            href="/"
            className="pressable inline-flex min-h-[44px] items-center gap-2.5 rounded-full pr-2 text-[#f5f5f7]"
            aria-label="Vusic home"
          >
            <Image
              src="/vusic-icon.svg"
              alt=""
              width={28}
              height={28}
              className="rounded-lg border border-white/15"
              priority
            />
            <span className="text-[16px] font-semibold tracking-[-0.02em]">Vusic</span>
          </Link>
          <Link
            href="/changelog"
            className="pressable hidden rounded-full border border-white/10 bg-white/[0.04] px-2.5 py-0.5 font-mono text-[11px] font-medium text-[#9aa0a6] sm:inline-flex"
          >
            {latestVersion}
          </Link>
        </div>

        <nav aria-label="Primary" className="hidden items-center gap-1 md:flex">
          {NAV_LINKS.map((item) => {
            const active = item.isRoute && pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={active ? "page" : undefined}
                className={cn(
                  "nav-link pressable inline-flex min-h-[44px] items-center rounded-full px-3.5 text-[14px] font-medium",
                  active ? "text-[#f5f5f7]" : "text-[#9aa0a6]",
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
            className="nav-link pressable inline-flex min-h-[44px] items-center rounded-full px-3.5 text-[14px] font-medium text-[#9aa0a6]"
          >
            GitHub
          </a>
        </nav>

        <div className="flex items-center gap-2">
          <a
            href={primaryHref}
            className="pressable pressable-accent hidden min-h-[40px] items-center gap-2 rounded-full px-4 text-[14px] font-semibold sm:inline-flex"
            style={{
              backgroundColor: "var(--accent)",
              color: "var(--accent-on)",
            }}
          >
            <Download className="h-4 w-4" aria-hidden="true" />
            <span>Download APK</span>
          </a>

          <button
            type="button"
            aria-label={open ? "Close menu" : "Open menu"}
            aria-expanded={open}
            aria-controls="mobile-nav"
            onClick={() => setOpen((v) => !v)}
            className="pressable pressable-ghost inline-flex h-11 w-11 items-center justify-center rounded-full border border-white/10 bg-white/[0.03] text-[#f5f5f7] md:hidden"
          >
            {open ? <X className="h-5 w-5" aria-hidden="true" /> : <Menu className="h-5 w-5" aria-hidden="true" />}
          </button>
        </div>
      </div>

      {/* Mobile drawer */}
      <div
        id="mobile-nav"
        data-open={open}
        className="mobile-drawer absolute inset-x-0 top-16 border-b border-white/[0.12] bg-[#08080a] px-4 pb-5 pt-3 shadow-[0_24px_48px_rgba(0,0,0,0.85)] md:hidden"
      >
        <nav aria-label="Mobile" className="flex flex-col gap-1">
          {NAV_LINKS.map((item) => {
            const active = item.isRoute && pathname === item.href;
            return (
              <Link
                key={item.href}
                href={item.href}
                aria-current={active ? "page" : undefined}
                onClick={() => setOpen(false)}
                className={cn(
                  "pressable flex min-h-[44px] items-center rounded-xl px-3.5 text-[15px] font-medium",
                  active
                    ? "bg-white/[0.08] text-[#f5f5f7]"
                    : "text-[#c4c8ce]",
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
            className="pressable mt-2 flex min-h-[46px] items-center justify-center gap-2 rounded-full px-4 text-[15px] font-semibold"
            style={{
              backgroundColor: "var(--accent)",
              color: "var(--accent-on)",
            }}
          >
            <Download className="h-4 w-4" aria-hidden="true" />
            <span>Download {latestVersion} APK</span>
          </a>
        </nav>
      </div>
    </header>
  );
}
