import type { Metadata } from "next";
import Link from "next/link";
import { CodeBlock, DocsShell, type DocSection } from "@/components/docs/DocsShell";
import { RELEASES_URL, REPO_URL, SIGNING_CERT_SHA256 } from "@/data/vusic";
import { getLatestRelease } from "@/lib/github";

export const metadata: Metadata = {
  title: "Setup & Documentation",
  description:
    "Install Vusic on Android, verify APK checksums, and connect Navidrome, OpenSubsonic, Jellyfin, read-only Google Drive libraries, self-signed TLS servers, or local device files.",
  alternates: { canonical: "/docs" },
};

const SECTIONS: DocSection[] = [
  { id: "install", label: "Install & verify APK" },
  { id: "navidrome", label: "Navidrome & OpenSubsonic" },
  { id: "jellyfin", label: "Jellyfin" },
  { id: "google-drive", label: "Google Drive" },
  { id: "tls", label: "Self-signed TLS" },
  { id: "device-files", label: "Device files & .m3u" },
  { id: "build", label: "Build from source" },
];

export const revalidate = 3600;

export default async function DocsPage() {
  const latest = await getLatestRelease();
  const apkName =
    latest.arm64Apk?.name ?? `Vusic-${latest.tagName.replace(/^v/, "")}-arm64-v8a.apk`;

  return (
    <DocsShell sections={SECTIONS}>
      <header className="border-b border-white/[0.08] pb-8">
        <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
          Documentation
        </p>
        <h1 className="mt-2 text-[clamp(2rem,4vw,3rem)] font-bold tracking-[-0.03em] text-[#f5f5f7]">
          Set up Vusic in minutes.
        </h1>
        <p className="mt-3 text-[17px] leading-relaxed text-[#a8aeb6]">
          Everything you need to verify a release, connect self-hosted servers or Google Drive,
          and build Vusic from source.
        </p>
      </header>

      <div className="space-y-14 pt-10 text-[15px] leading-[1.7] text-[#b4b9c0]">
        {/* 1. Install */}
        <section id="install" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            1. Install &amp; verify APK
          </h2>
          <ol className="mt-4 list-decimal space-y-2.5 pl-5">
            <li>
              Download <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#f5f5f7]">{apkName}</code> from the{" "}
              <a
                href={RELEASES_URL}
                target="_blank"
                rel="noopener noreferrer"
                className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
              >
                GitHub Releases page
              </a>
              . Use <code className="font-mono text-[#e5e7eb]">x86_64</code> for emulators only.
            </li>
            <li>
              On Android 8.0+ (API 26), allow installs from your browser or file manager under{" "}
              <strong className="text-[#f5f5f7]">
                Settings → Apps → Special app access → Install unknown apps
              </strong>
              .
            </li>
            <li>Verify the SHA-256 checksum against the published <code className="font-mono text-[#e5e7eb]">.sha256</code> file before installing.</li>
          </ol>
          <CodeBlock
            label="PowerShell"
            code={`Get-FileHash .\\${apkName} -Algorithm SHA256`}
          />
          <CodeBlock
            label="macOS / Linux"
            code={`shasum -a 256 ./${apkName}`}
          />
          <p className="mt-3 text-[14px] text-[#9aa0a6]">
            Official release signing certificate fingerprint (check via{" "}
            <code className="font-mono text-[#e5e7eb]">apksigner verify --print-certs</code>):
          </p>
          <CodeBlock label="SHA-256 Certificate Fingerprint" code={SIGNING_CERT_SHA256} />
        </section>

        {/* 2. Navidrome */}
        <section id="navidrome" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            2. Navidrome &amp; OpenSubsonic
          </h2>
          <p className="mt-3">
            Vusic connects directly to Navidrome and any server implementing OpenSubsonic /
            Subsonic API v1.16+ (such as Gonic or Ampache).
          </p>
          <ol className="mt-4 list-decimal space-y-2.5 pl-5">
            <li>Open Vusic and tap <strong className="text-[#f5f5f7]">Add server</strong> (or go to <strong className="text-[#f5f5f7]">Settings → Server &amp; Account</strong>).</li>
            <li>Select <strong className="text-[#f5f5f7]">Navidrome</strong> or <strong className="text-[#f5f5f7]">OpenSubsonic</strong>.</li>
            <li>Enter an optional display name, your full server URL (for example <code className="font-mono text-[#e5e7eb]">https://music.example.com</code> or <code className="font-mono text-[#e5e7eb]">http://192.168.1.20:4533</code>), username, and password.</li>
            <li>Credentials are encrypted on device with Android Keystore AES-256 (<code className="font-mono text-[#e5e7eb]">EncryptedSharedPreferences</code>).</li>
          </ol>
          <p className="mt-3 text-[14px] text-[#9aa0a6]">
            Tip: Add a second profile to enable two-stage automatic failover (switches from #1 to
            #2 after a 30 s circuit-breaker cooldown when a server is unreachable or returns
            401/403/5xx).
          </p>
        </section>

        {/* 3. Jellyfin */}
        <section id="jellyfin" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            3. Jellyfin
          </h2>
          <p className="mt-3">
            Choose <strong className="text-[#f5f5f7]">Jellyfin</strong> in the Add server screen to
            stream audio directly alongside Subsonic or Google Drive profiles. Track-level{" "}
            <code className="font-mono text-[#e5e7eb]">InstantMix</code> feeds directly into
            Vusic&apos;s quota-balanced radio mixer.
          </p>
        </section>

        {/* 4. Google Drive */}
        <section id="google-drive" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            4. Google Drive (read-only)
          </h2>
          <p className="mt-3">
            Vusic can index and stream music folders stored in your Google Drive using Google
            Credential Manager and <code className="font-mono text-[#e5e7eb]">AuthorizationClient</code>{" "}
            with the read-only scope{" "}
            <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#7ce8b9]">
              https://www.googleapis.com/auth/drive.readonly
            </code>
            .
          </p>
          <ul className="mt-4 list-disc space-y-2 pl-5">
            <li>Multi-account support lets you pick which Google account to link each time.</li>
            <li>HTTP Range metadata parsing reads embedded ID3/MP4 tags (including 64-bit M4A tail <code className="font-mono text-[#e5e7eb]">moov</code> atoms), embedded cover art (&lt;= 2 MB), and embedded lyrics without downloading entire files during scanning.</li>
            <li>Local radio, cross-server playlists, and offline caching work directly with Drive tracks.</li>
            <li>Vusic never creates, modifies, shares, or deletes files in your Google Drive.</li>
          </ul>
          <p className="mt-3 text-[14px] text-[#9aa0a6]">
            To disconnect or revoke access at any time, follow the steps in{" "}
            <Link
              href="/data-deletion"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              Data Deletion &amp; Google Revocation
            </Link>
            .
          </p>
        </section>

        {/* 5. Self-signed TLS */}
        <section id="tls" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            5. Self-signed certificates &amp; home-lab TLS
          </h2>
          <p className="mt-3">
            If your home-lab server uses a self-signed certificate, turn on{" "}
            <strong className="text-[#f5f5f7]">Allow self-signed certificate</strong> for that
            profile in Add server or Connectivity settings. Cleartext HTTP is permitted so local
            LAN addresses work without extra proxies.
          </p>
          <div className="mt-4 rounded-2xl border border-[#f6b48f]/25 bg-[#f6b48f]/[0.06] p-4 text-[14px] text-[#f1dfd3]">
            <strong className="text-[#f6b48f]">Android Auto caveat:</strong> When your server uses
            a self-signed certificate, Android Auto head units may fail to render browse cover art
            because the car&apos;s image loader does not share Vusic&apos;s custom TLS trust store.
            Use a publicly trusted certificate (such as Let&apos;s Encrypt) for full artwork in
            Android Auto.
          </div>
        </section>

        {/* 6. Device files */}
        <section id="device-files" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            6. Device files &amp; cross-server .m3u playlists
          </h2>
          <p className="mt-3">
            No server account is required. Choose <strong className="text-[#f5f5f7]">Device files only</strong>{" "}
            to browse local Songs, Albums, and Artists stored on your device. Local cross-server
            playlists (<code className="font-mono text-[#e5e7eb]">local_pl:*</code>) combine tracks
            from any connected backend and support importing standard <code className="font-mono text-[#e5e7eb]">.m3u</code> / <code className="font-mono text-[#e5e7eb]">.m3u8</code> files
            with automatic 2x2 collage artwork.
          </p>
        </section>

        {/* 7. Build from source */}
        <section id="build" className="scroll-mt-24">
          <h2 className="text-[24px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            7. Build from source
          </h2>
          <p className="mt-3">
            Prerequisites: <strong className="text-[#f5f5f7]">JDK 17</strong>, Android SDK{" "}
            <strong className="text-[#f5f5f7]">platform 34</strong>,{" "}
            <strong className="text-[#f5f5f7]">build-tools 34.0.0</strong>, and{" "}
            <strong className="text-[#f5f5f7]">platform-tools</strong>.
          </p>
          <CodeBlock
            label="Clone & assemble debug APK"
            code={`git clone ${REPO_URL}.git\ncd vusic\n./gradlew assembleDebug`}
          />
          <CodeBlock
            label="Tests, lint & release build"
            code={`./gradlew testDebugUnitTest\n./gradlew lint\n./gradlew assembleRelease`}
          />
          <p className="text-[14px] text-[#9aa0a6]">
            Release signing keys are kept local only and never committed. Without{" "}
            <code className="font-mono text-[#e5e7eb]">keystore/keystore.properties</code>,{" "}
            <code className="font-mono text-[#e5e7eb]">assembleRelease</code> outputs unsigned APKs.
          </p>
        </section>
      </div>
    </DocsShell>
  );
}
