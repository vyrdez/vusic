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
    <section id="download" className="border-t border-white/[0.08] py-20 sm:py-28">
      <div className="mx-auto max-w-5xl px-4 sm:px-6 lg:px-8">
        <div className="rounded-[28px] border border-white/[0.12] bg-[#111114] p-6 sm:p-10 lg:p-12">
          <div>
            <p className="inline-flex flex-wrap items-center gap-x-2 gap-y-1 font-mono text-[12px] text-[#9b9fa8]">
              <span className="text-[#f4f4f6]">Latest release · {release.tagName}</span>
              <span aria-hidden="true">·</span>
              <span>{formatReleaseDate(release.publishedAt)}</span>
            </p>
            <h2
              className="mt-3 font-semibold leading-[1.1] tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.75rem, 1.25rem + 1.8vw, 2.65rem)" }}
            >
              Download Vusic for Android.
            </h2>
            <p className="mt-3 max-w-xl text-[15px] leading-relaxed text-[#a7abb4]">
              Signed APK releases published directly from GitHub. Requires Android 8.0 (API 26) or
              newer. Use{" "}
              <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f4f4f6]">
                arm64-v8a
              </code>{" "}
              on phones and{" "}
              <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f4f4f6]">
                x86_64
              </code>{" "}
              on emulators only.
            </p>
          </div>

          {/* Primary download actions */}
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <a
              href={arm64?.url ?? RELEASES_URL}
              className="pressable pressable-cta inline-flex min-h-[52px] items-center gap-2.5 rounded-full bg-[#f4f4f6] px-6 text-[15px] font-semibold text-[#09090b]"
            >
              <Download className="h-4.5 w-4.5 shrink-0" aria-hidden="true" />
              <span className="break-all sm:break-normal">{apkName}</span>
              {arm64 ? (
                <span className="shrink-0 rounded-full bg-black/10 px-2 py-0.5 font-mono text-[12px]">
                  {formatBytes(arm64.size)}
                </span>
              ) : null}
            </a>

            {x86 ? (
              <a
                href={x86.url}
                className="pressable pressable-ghost inline-flex min-h-[52px] items-center gap-2 rounded-full border border-white/[0.15] px-5 text-[14px] font-medium text-[#e5e7eb]"
              >
                <span>x86_64 Emulator</span>
                <span className="font-mono text-[12px] text-[#9b9fa8]">
                  {formatBytes(x86.size)}
                </span>
              </a>
            ) : null}

            <a
              href={release.htmlUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="pressable pressable-ghost inline-flex min-h-[52px] items-center gap-1.5 rounded-full border border-white/[0.1] px-4 text-[14px] font-medium text-[#c9cdd4]"
            >
              <span>Release notes</span>
              <ExternalLink className="h-3.5 w-3.5 shrink-0" aria-hidden="true" />
            </a>
          </div>

          {/* Verification panel */}
          <div className="mt-8 grid gap-4 border-t border-white/[0.09] pt-7 md:grid-cols-2">
            <div className="min-w-0 rounded-2xl border border-white/[0.09] bg-[#09090b] p-4">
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
                        : "text-[#8d929c]",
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
                        : "text-[#8d929c]",
                    )}
                  >
                    macOS / Linux
                  </button>
                </div>
              </div>

              <div className="mt-3 flex items-center justify-between gap-2 rounded-xl border border-white/[0.08] bg-[#111114] px-3 py-2.5">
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

            <div className="min-w-0 rounded-2xl border border-white/[0.09] bg-[#09090b] p-4">
              <div className="flex items-center justify-between gap-2">
                <div className="flex items-center gap-2 text-[13px] font-semibold text-[#f4f4f6]">
                  <Shield className="h-4 w-4 text-[#f4f4f6]" aria-hidden="true" />
                  <span>Signing certificate fingerprint</span>
                </div>
                <CopyButton text={SIGNING_CERT_SHA256} label="Copy" />
              </div>
              <p className="mt-3 break-all rounded-xl border border-white/[0.08] bg-[#111114] px-3 py-2.5 font-mono text-[12px] leading-relaxed text-[#d4d7dc] tabular-nums">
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
      </div>
    </section>
  );
}
