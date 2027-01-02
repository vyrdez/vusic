"use client";

import { useState } from "react";
import {
  Cpu,
  Download,
  ExternalLink,
  FileCheck2,
  Shield,
  Smartphone,
} from "lucide-react";
import { CopyButton } from "@/components/CopyButton";
import {
  RELEASES_URL,
  SIGNING_CERT_SHA256,
  type VusicRelease,
} from "@/data/vusic";
import { cn, formatBytes, formatReleaseDate } from "@/lib/utils";

interface DownloadSectionProps {
  release: VusicRelease;
}

export function DownloadSection({ release }: DownloadSectionProps) {
  const [shellTab, setShellTab] = useState<"powershell" | "unix">("powershell");

  const arm64 = release.arm64Apk;
  const x86 = release.x86Apk;
  const apkName = arm64?.name ?? `Vusic-${release.tagName.replace(/^v/, "")}-arm64-v8a.apk`;

  function handleCardSpotlight(e: React.PointerEvent<HTMLAnchorElement>) {
    if (e.pointerType !== "mouse") return;
    const rect = e.currentTarget.getBoundingClientRect();
    e.currentTarget.style.setProperty("--dlx", `${e.clientX - rect.left}px`);
    e.currentTarget.style.setProperty("--dly", `${e.clientY - rect.top}px`);
  }

  const verifyCmd =
    shellTab === "powershell"
      ? `Get-FileHash .\\${apkName} -Algorithm SHA256`
      : `shasum -a 256 ./${apkName}`;

  return (
    <section id="download" className="border-t border-white/[0.08] bg-[#09090b] py-16 sm:py-24 lg:py-28">
      <div className="mx-auto max-w-6xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
          <div>
            <p className="inline-flex flex-wrap items-center gap-x-2 gap-y-1 font-mono text-[12px] text-[#9b9fa8]">
              <span className="text-[#f4f4f6]">Latest release · {release.tagName}</span>
              <span aria-hidden="true">·</span>
              <span>{formatReleaseDate(release.publishedAt)}</span>
            </p>
            <h2
              className="mt-2 font-display font-bold leading-[1.03] tracking-[-0.035em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(2rem, 1.35rem + 2.2vw, 3.1rem)" }}
            >
              Install Vusic.
            </h2>
          </div>

          <a
            href={release.htmlUrl}
            target="_blank"
            rel="noopener noreferrer"
            className="pressable pressable-ghost inline-flex min-h-[44px] w-fit items-center gap-1.5 rounded-full border border-white/[0.14] px-4 text-[14px] font-medium text-[#d4d7dc]"
          >
            <span>Release notes</span>
            <ExternalLink className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
          </a>
        </div>

        {/* Cursor-spotlight release cards */}
        <div className="mt-8 grid gap-4 md:grid-cols-2">
          <a
            href={arm64?.url ?? RELEASES_URL}
            onPointerMove={handleCardSpotlight}
            className="dl-card group flex min-h-[208px] flex-col justify-between rounded-[24px] border border-white/[0.12] bg-[#111114] p-6 sm:p-8"
          >
            <div className="relative z-10 flex items-start justify-between gap-4">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-[0.08em] text-[#9b9fa8]">
                  Recommended · Android 8.0+
                </p>
                <h3 className="mt-2 font-display text-[26px] font-bold tracking-[-0.03em] text-[#f4f4f6]">
                  Phone (arm64-v8a)
                </h3>
                <p className="mt-1 font-mono text-[12px] text-[#9b9fa8]">{apkName}</p>
              </div>
              <span className="dl-card-badge inline-flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-white/15 bg-white/[0.06] text-[#f4f4f6]">
                <Smartphone className="h-6 w-6" aria-hidden="true" />
              </span>
            </div>

            <div className="relative z-10 mt-8 flex flex-wrap items-center justify-between gap-3">
              <span className="dl-card-pill inline-flex min-h-[44px] items-center gap-2 rounded-full bg-[#f4f4f6] px-5 text-[14px] font-semibold text-[#09090b]">
                <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>Download APK</span>
              </span>
              {arm64 ? (
                <span className="font-mono text-[13px] text-[#9b9fa8] tabular-nums">
                  {formatBytes(arm64.size)}
                </span>
              ) : null}
            </div>
          </a>

          <a
            href={x86?.url ?? RELEASES_URL}
            onPointerMove={handleCardSpotlight}
            className="dl-card group flex min-h-[208px] flex-col justify-between rounded-[24px] border border-white/[0.12] bg-[#111114] p-6 sm:p-8"
            style={{ "--card-accent": "#a8b7ff" } as React.CSSProperties}
          >
            <div className="relative z-10 flex items-start justify-between gap-4">
              <div>
                <p className="font-mono text-[11px] uppercase tracking-[0.08em] text-[#9b9fa8]">
                  Desktop testing · Android 8.0+
                </p>
                <h3 className="mt-2 font-display text-[26px] font-bold tracking-[-0.03em] text-[#f4f4f6]">
                  Emulator (x86_64)
                </h3>
                <p className="mt-1 font-mono text-[12px] text-[#9b9fa8]">
                  {x86?.name ?? `Vusic-${release.tagName.replace(/^v/, "")}-x86_64.apk`}
                </p>
              </div>
              <span className="dl-card-badge inline-flex h-12 w-12 shrink-0 items-center justify-center rounded-2xl border border-white/15 bg-white/[0.06] text-[#f4f4f6]">
                <Cpu className="h-6 w-6" aria-hidden="true" />
              </span>
            </div>

            <div className="relative z-10 mt-8 flex flex-wrap items-center justify-between gap-3">
              <span className="dl-card-pill inline-flex min-h-[44px] items-center gap-2 rounded-full border border-white/[0.16] bg-white/[0.06] px-5 text-[14px] font-semibold text-[#f4f4f6]">
                <Download className="h-4 w-4 shrink-0" aria-hidden="true" />
                <span>{x86 ? "Download x86_64" : "Browse Releases"}</span>
              </span>
              {x86 ? (
                <span className="font-mono text-[13px] text-[#9b9fa8] tabular-nums">
                  {formatBytes(x86.size)}
                </span>
              ) : null}
            </div>
          </a>
        </div>

        {/* Verification panel */}
        <div className="mt-6 grid gap-4 md:grid-cols-2">
          <div className="min-w-0 rounded-2xl border border-white/[0.09] bg-[#111114] p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-[13px] font-semibold text-[#f4f4f6]">
                <FileCheck2 className="h-4 w-4 text-[#9adbb9]" aria-hidden="true" />
                <span>Verify APK SHA-256</span>
              </div>
              <div className="inline-flex rounded-full border border-white/10 bg-white/[0.03] p-0.5">
                <button
                  type="button"
                  aria-pressed={shellTab === "powershell"}
                  onClick={() => setShellTab("powershell")}
                  className={cn(
                    "pressable rounded-full px-2.5 py-1 text-[11px] font-medium",
                    shellTab === "powershell"
                      ? "bg-white/[0.14] text-[#f4f4f6]"
                      : "text-[#8d929c] hover:text-[#f4f4f6]",
                  )}
                >
                  PowerShell
                </button>
                <button
                  type="button"
                  aria-pressed={shellTab === "unix"}
                  onClick={() => setShellTab("unix")}
                  className={cn(
                    "pressable rounded-full px-2.5 py-1 text-[11px] font-medium",
                    shellTab === "unix"
                      ? "bg-white/[0.14] text-[#f4f4f6]"
                      : "text-[#8d929c] hover:text-[#f4f4f6]",
                  )}
                >
                  macOS / Linux
                </button>
              </div>
            </div>

            <div className="mt-3 flex items-center justify-between gap-2 rounded-xl border border-white/[0.08] bg-[#09090b] px-3 py-2.5">
              <code className="min-w-0 overflow-x-auto whitespace-nowrap font-mono text-[12px] text-[#d4d7dc]">
                {verifyCmd}
              </code>
              <CopyButton text={verifyCmd} label="Copy" />
            </div>

            {arm64?.digest ? (
              <div className="mt-2.5 flex items-center justify-between gap-2 text-[11px] text-[#9b9fa8]">
                <span className="min-w-0 truncate font-mono tabular-nums">
                  Expected: {arm64.digest}
                </span>
                <CopyButton
                  text={arm64.digest}
                  label="Hash"
                  className="min-h-[28px] px-2 text-[11px]"
                />
              </div>
            ) : null}
          </div>

          <div className="min-w-0 rounded-2xl border border-white/[0.09] bg-[#111114] p-5">
            <div className="flex items-center justify-between gap-2">
              <div className="flex items-center gap-2 text-[13px] font-semibold text-[#f4f4f6]">
                <Shield className="h-4 w-4 text-[#f4f4f6]" aria-hidden="true" />
                <span>Signing certificate fingerprint</span>
              </div>
              <CopyButton text={SIGNING_CERT_SHA256} label="Copy" />
            </div>
            <p className="mt-3 break-all rounded-xl border border-white/[0.08] bg-[#09090b] px-3 py-2.5 font-mono text-[12px] leading-relaxed text-[#d4d7dc] tabular-nums">
              {SIGNING_CERT_SHA256}
            </p>
            <p className="mt-2.5 text-[12px] text-[#8d929c]">
              Confirm with{" "}
              <code className="font-mono text-[#c9cdd4]">apksigner verify --print-certs</code> to
              verify authenticity.
            </p>
          </div>
        </div>
      </div>
    </section>
  );
}
