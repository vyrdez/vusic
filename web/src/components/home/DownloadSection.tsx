"use client";

import { useState } from "react";
import { Download, ExternalLink, FileCheck2, Shield } from "lucide-react";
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

  const verifyCmd =
    shellTab === "powershell"
      ? `Get-FileHash .\\${apkName} -Algorithm SHA256`
      : `shasum -a 256 ./${apkName}`;

  return (
    <section id="download" className="py-20 sm:py-28">
      <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8">
        <div
          className="theme-surface relative overflow-hidden rounded-[32px] border border-white/[0.12] p-6 sm:p-10 lg:p-12"
          style={{
            background:
              "radial-gradient(85% 70% at 85% 15%, var(--accent-soft) 0%, #111115 58%, #0c0c10 100%)",
          }}
        >
          <div className="flex flex-col justify-between gap-6 md:flex-row md:items-start">
            <div>
              <span className="inline-flex items-center gap-2 rounded-full border border-white/12 bg-white/[0.05] px-3 py-1 font-mono text-[12px] text-[#d4d7dc]">
                <span>Latest release · {release.tagName}</span>
                <span className="text-white/25" aria-hidden="true">·</span>
                <span>{formatReleaseDate(release.publishedAt)}</span>
              </span>
              <h2 className="mt-4 text-[clamp(1.85rem,3.6vw,2.7rem)] font-semibold leading-[1.1] tracking-[-0.03em] text-[#f5f5f7]">
                Download Vusic for Android.
              </h2>
              <p className="mt-3 max-w-xl text-[15px] leading-relaxed text-[#a8aeb6]">
                Signed APK releases published directly from GitHub. Requires Android 8.0 (API 26)
                or newer. Use <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f5f5f7]">arm64-v8a</code> on phones and <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f5f5f7]">x86_64</code> on emulators only.
              </p>
            </div>
          </div>

          {/* Primary download actions */}
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <a
              href={arm64?.url ?? RELEASES_URL}
              className="accent-pill-glow pressable pressable-accent inline-flex min-h-[52px] items-center gap-2.5 rounded-full px-6 text-[15px] font-semibold"
              style={{
                backgroundColor: "var(--accent)",
                color: "var(--accent-on)",
              }}
            >
              <Download className="h-4.5 w-4.5" aria-hidden="true" />
              <span>{apkName}</span>
              {arm64 ? (
                <span className="rounded-full bg-black/15 px-2 py-0.5 font-mono text-[12px]">
                  {formatBytes(arm64.size)}
                </span>
              ) : null}
            </a>

            {x86 ? (
              <a
                href={x86.url}
                className="pressable pressable-ghost inline-flex min-h-[52px] items-center gap-2 rounded-full border border-white/14 bg-white/[0.04] px-5 text-[14px] font-medium text-[#e5e7eb]"
              >
                <span>x86_64 Emulator</span>
                <span className="font-mono text-[12px] text-[#9aa0a6]">
                  {formatBytes(x86.size)}
                </span>
              </a>
            ) : null}

            <a
              href={release.htmlUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="pressable pressable-ghost inline-flex min-h-[52px] items-center gap-1.5 rounded-full border border-white/10 px-4 text-[14px] font-medium text-[#c4c8ce]"
            >
              <span>Release notes</span>
              <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </div>

          {/* Verification panel */}
          <div className="mt-8 grid gap-4 border-t border-white/[0.08] pt-7 md:grid-cols-2">
            <div className="rounded-2xl border border-white/[0.08] bg-black/35 p-4">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 text-[13px] font-semibold text-[#f5f5f7]">
                  <FileCheck2 className="h-4 w-4 text-[#7ce8b9]" aria-hidden="true" />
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
                        ? "bg-white/[0.14] text-[#f5f5f7]"
                        : "text-[#8f969e]",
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
                        ? "bg-white/[0.14] text-[#f5f5f7]"
                        : "text-[#8f969e]",
                    )}
                  >
                    macOS / Linux
                  </button>
                </div>
              </div>

              <div className="mt-3 flex items-center justify-between gap-2 rounded-xl border border-white/[0.07] bg-[#09090c] px-3 py-2.5">
                <code className="overflow-x-auto whitespace-nowrap font-mono text-[12px] text-[#d4d7dc]">
                  {verifyCmd}
                </code>
                <CopyButton text={verifyCmd} label="Copy" />
              </div>

              {arm64?.digest ? (
                <div className="mt-2.5 flex items-center justify-between gap-2 text-[11px] text-[#9aa0a6]">
                  <span className="truncate font-mono tabular-nums">
                    Expected: {arm64.digest}
                  </span>
                  <CopyButton text={arm64.digest} label="Hash" className="min-h-[28px] px-2 text-[11px]" />
                </div>
              ) : null}
            </div>

            <div className="rounded-2xl border border-white/[0.08] bg-black/35 p-4">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 text-[13px] font-semibold text-[#f5f5f7]">
                  <Shield className="h-4 w-4" style={{ color: "var(--accent)" }} aria-hidden="true" />
                  <span>Signing certificate fingerprint</span>
                </div>
                <CopyButton text={SIGNING_CERT_SHA256} label="Copy" />
              </div>
              <p className="mt-3 break-all rounded-xl border border-white/[0.07] bg-[#09090c] px-3 py-2.5 font-mono text-[12px] leading-relaxed text-[#d4d7dc] tabular-nums">
                {SIGNING_CERT_SHA256}
              </p>
              <p className="mt-2.5 text-[12px] text-[#8f969e]">
                Confirm with <code className="font-mono text-[#c4c8ce]">apksigner verify --print-certs</code> to verify authenticity.
              </p>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
