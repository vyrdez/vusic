import type { Metadata } from "next";
import { Download, ExternalLink, Tag } from "lucide-react";
import { RELEASES_URL } from "@/data/vusic";
import { getReleases } from "@/lib/github";
import { formatBytes, formatReleaseDate } from "@/lib/utils";

export const metadata: Metadata = {
  title: "Changelog",
  description:
    "Easy-to-read release notes and direct APK downloads for every Vusic Android update.",
  alternates: { canonical: "/changelog" },
};

const GROUP_LABELS: Record<"Added" | "Fixed" | "Notes", string> = {
  Added: "New",
  Fixed: "Improved & fixed",
  Notes: "Summary",
};

export const revalidate = 3600;

export default async function ChangelogPage() {
  const releases = await getReleases();

  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 lg:py-16">
      <header className="border-b border-white/[0.08] pb-8">
        <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
          Release feed
        </p>
        <h1 className="mt-2 text-[clamp(2rem,4vw,3rem)] font-bold tracking-[-0.03em] text-[#f5f5f7]">
          Changelog
        </h1>
        <p className="mt-3 text-[16px] leading-relaxed text-[#a8aeb6] sm:text-[17px]">
          What&apos;s new in each release. Full technical notes live on{" "}
          <a
            href={RELEASES_URL}
            target="_blank"
            rel="noopener noreferrer"
            className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
          >
            GitHub
          </a>
          .
        </p>
      </header>

      <div className="mt-10 space-y-8">
        {releases.map((release) => (
          <article
            key={release.tagName}
            className="surface-card rounded-3xl p-6 sm:p-8"
          >
            <div className="flex flex-wrap items-center justify-between gap-4 border-b border-white/[0.07] pb-5">
              <div className="flex flex-wrap items-center gap-3">
                <span className="inline-flex items-center gap-1.5 rounded-full border border-white/14 bg-white/[0.06] px-3 py-1 font-mono text-[13px] font-medium text-[#f5f5f7]">
                  <Tag className="h-3.5 w-3.5" style={{ color: "var(--accent)" }} aria-hidden="true" />
                  {release.tagName}
                </span>
                {release.isLatest ? (
                  <span
                    className="rounded-full px-2.5 py-0.5 text-[11px] font-semibold"
                    style={{
                      backgroundColor: "var(--accent-soft)",
                      color: "var(--accent)",
                    }}
                  >
                    Latest
                  </span>
                ) : null}
                <time
                  dateTime={release.publishedAt}
                  className="font-mono text-[13px] text-[#8f969e]"
                >
                  {formatReleaseDate(release.publishedAt)}
                </time>
              </div>

              <a
                href={release.htmlUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="pressable inline-flex min-h-[36px] items-center gap-1.5 rounded-full border border-white/10 px-3 text-[13px] font-medium text-[#c4c8ce] hover:text-[#f5f5f7]"
              >
                <span>GitHub</span>
                <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
              </a>
            </div>

            {release.highlights.length > 0 ? (
              <div className="mt-5 space-y-5">
                {release.highlights.map((group) => (
                  <div key={group.group}>
                    <h2 className="font-mono text-[12px] font-semibold uppercase tracking-[0.06em] text-[#9aa0a6]">
                      {GROUP_LABELS[group.group]}
                    </h2>
                    <ul className="mt-2.5 space-y-2 text-[15px] leading-relaxed text-[#cfd3d9]">
                      {group.items.map((item) => (
                        <li key={item} className="flex min-w-0 items-start gap-2.5">
                          <span
                            className="mt-2.5 h-1.5 w-1.5 shrink-0 rounded-full"
                            style={{ backgroundColor: "var(--accent)" }}
                            aria-hidden="true"
                          />
                          <span className="min-w-0 [overflow-wrap:anywhere]">{item}</span>
                        </li>
                      ))}
                    </ul>
                  </div>
                ))}
              </div>
            ) : null}

            <div className="mt-6 flex flex-wrap items-center gap-2.5 border-t border-white/[0.07] pt-5">
              {release.arm64Apk ? (
                <a
                  href={release.arm64Apk.url}
                  className="pressable pressable-accent inline-flex min-h-[40px] items-center gap-2 rounded-full px-4 text-[13px] font-semibold"
                  style={
                    release.isLatest
                      ? { backgroundColor: "var(--accent)", color: "var(--accent-on)" }
                      : { backgroundColor: "rgba(255,255,255,0.1)", color: "#f5f5f7" }
                  }
                >
                  <Download className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>arm64-v8a APK</span>
                  <span className="font-mono text-[11px] opacity-80">
                    {formatBytes(release.arm64Apk.size)}
                  </span>
                </a>
              ) : null}

              {release.arm64Sha ? (
                <a
                  href={release.arm64Sha.url}
                  className="pressable pressable-ghost inline-flex min-h-[40px] items-center rounded-full border border-white/10 px-3.5 font-mono text-[12px] text-[#b4b9c0]"
                >
                  arm64 .sha256
                </a>
              ) : null}

              {release.x86Apk ? (
                <a
                  href={release.x86Apk.url}
                  className="pressable pressable-ghost inline-flex min-h-[40px] items-center gap-1.5 rounded-full border border-white/10 px-3.5 text-[13px] text-[#b4b9c0]"
                >
                  <span>x86_64 APK</span>
                  <span className="font-mono text-[11px] text-[#8f969e]">
                    {formatBytes(release.x86Apk.size)}
                  </span>
                </a>
              ) : null}
            </div>
          </article>
        ))}
      </div>
    </div>
  );
}
