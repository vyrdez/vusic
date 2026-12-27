import type { Metadata } from "next";
import Link from "next/link";
import { ShieldCheck } from "lucide-react";
import {
  ANDROID_PERMISSIONS,
  CONTACT_EMAIL,
  EFFECTIVE_DATE,
  PACKAGE_ID,
  SECURITY_URL,
  SITE_URL,
} from "@/data/vusic";

export const metadata: Metadata = {
  title: "Privacy Policy",
  description:
    "Vusic Privacy Policy covering Google Play Store requirements, Google API Services User Data Policy (Limited Use) for drive.readonly, on-device storage, Android permissions, and data deletion.",
  alternates: { canonical: "/privacy" },
};

export default function PrivacyPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 lg:py-16">
      <header className="border-b border-white/[0.08] pb-8">
        <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
          Legal &amp; Compliance
        </p>
        <h1 className="mt-2 text-[clamp(2rem,4vw,3rem)] font-bold tracking-[-0.03em] text-[#f5f5f7]">
          Privacy Policy
        </h1>
        <p className="mt-3 text-[15px] text-[#9aa0a6]">
          Application: <strong className="text-[#f5f5f7]">Vusic</strong> ({PACKAGE_ID}) ·
          Developer: <strong className="text-[#f5f5f7]">vyrdez</strong> · Effective date:{" "}
          <strong className="text-[#f5f5f7]">{EFFECTIVE_DATE}</strong>
        </p>
      </header>

      <article className="mt-10 space-y-10 text-[15px] leading-[1.75] text-[#c4c8ce]">
        <section>
          <p>
            Vusic is a free, open-source personal Android music player operated by an independent
            developer (vyrdez). Vusic does <strong className="text-[#f5f5f7]">not</strong> operate
            a backend server, does not display advertisements, does not sell or rent personal
            information, and includes no analytics, telemetry, or crash-reporting SDKs. This
            Privacy Policy applies to the Vusic Android application ({PACKAGE_ID}) and the website
            at{" "}
            <a href={SITE_URL} className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2">
              {SITE_URL}
            </a>
            .
          </p>
        </section>

        {/* Verbatim Google API Services Limited Use Disclosure */}
        <section
          aria-labelledby="google-limited-use"
          className="rounded-3xl border border-[#7ce8b9]/25 bg-[#7ce8b9]/[0.05] p-6 sm:p-7"
        >
          <div className="flex items-center gap-2.5 text-[#7ce8b9]">
            <ShieldCheck className="h-5 w-5 shrink-0" aria-hidden="true" />
            <h2 id="google-limited-use" className="text-[19px] font-semibold text-[#f5f5f7]">
              Google API Services User Data Policy — Limited Use
            </h2>
          </div>
          <p className="mt-3 text-[#d9e5df]">
            Vusic&apos;s use and transfer to any other app of information received from Google APIs
            will adhere to the{" "}
            <a
              href="https://developers.google.com/workspace/workspace-api-user-data-policy"
              target="_blank"
              rel="noopener noreferrer"
              className="text-white underline decoration-white/40 underline-offset-2"
            >
              Google API Services User Data Policy
            </a>
            , including the Limited Use requirements.
          </p>
          <p className="mt-3 text-[#d9e5df]">
            In addition, Vusic explicitly confirms that data obtained through Google Workspace /
            Google Drive APIs is <strong className="text-white">never</strong> used to develop,
            improve, or train generalized artificial intelligence (AI) or machine learning (ML)
            models, is never transferred to third-party servers operated by the developer, and is
            never used for advertising, profiling, or data brokering.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            1. Data accessed and how it is used
          </h2>
          <div className="mt-4 space-y-5">
            <div>
              <h3 className="text-[16px] font-semibold text-[#f5f5f7]">
                Google Drive integration (optional)
              </h3>
              <p className="mt-1.5">
                If you choose to connect a Google Drive profile, Vusic uses Google Credential
                Manager and <code className="font-mono text-[13px] text-[#e5e7eb]">AuthorizationClient</code>{" "}
                to request the following access:
              </p>
              <ul className="mt-2 list-disc space-y-1.5 pl-5">
                <li>
                  <code className="rounded bg-white/[0.08] px-1.5 py-0.5 font-mono text-[13px] text-[#7ce8b9]">
                    https://www.googleapis.com/auth/drive.readonly
                  </code>{" "}
                  — Read-only access used strictly to list audio folders you choose, read audio
                  file metadata/tags/embedded cover art via HTTP Range requests, stream playback,
                  and cache tracks locally for offline listening. Vusic cannot create, edit, share,
                  move, or delete files in your Google Drive.
                </li>
                <li>
                  <strong className="text-[#f5f5f7]">Account email &amp; display name</strong> —
                  Read via the Drive <code className="font-mono text-[13px] text-[#e5e7eb]">about</code>{" "}
                  endpoint and Google Sign-In solely to label your profile locally and refresh
                  your OAuth access token on device.
                </li>
              </ul>
            </div>

            <div>
              <h3 className="text-[16px] font-semibold text-[#f5f5f7]">
                Self-hosted server credentials (optional)
              </h3>
              <p className="mt-1.5">
                When you configure Navidrome, OpenSubsonic, or Jellyfin servers, your server URL,
                username, password/token, and TLS preference are transmitted only directly between
                your Android device and the server you entered.
              </p>
            </div>

            <div>
              <h3 className="text-[16px] font-semibold text-[#f5f5f7]">
                Local device audio files (optional)
              </h3>
              <p className="mt-1.5">
                In Device Files mode, Vusic reads local audio metadata and files directly on your
                phone for playback and playlist management. Local files and paths never leave your
                device.
              </p>
            </div>

            <div>
              <h3 className="text-[16px] font-semibold text-[#f5f5f7]">
                Online lyrics lookups (optional &amp; user-controlled)
              </h3>
              <p className="mt-1.5">
                When online lyrics providers (<code className="font-mono text-[13px] text-[#e5e7eb]">BetterLyrics</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">Unison</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">BiniLyrics</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">Lyprio</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">lrc.red</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">Musixmatch</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">LRCLIB</code>,{" "}
                <code className="font-mono text-[13px] text-[#e5e7eb]">KuGou</code>) are enabled,
                Vusic sends only the current song&apos;s <strong className="text-[#f5f5f7]">title, artist, album name, and duration</strong>.
                Your server URL, username, internal IDs, Google tokens, and file paths are never
                sent. External providers see the IP address originating the HTTP request, as with
                any standard web request. You can disable any or all online providers in{" "}
                <strong className="text-[#f5f5f7]">Settings → Appearance &amp; Layout → Lyrics sources</strong>,
                or enable Offline mode. Lyrics romanization runs entirely on device.
              </p>
            </div>
          </div>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            2. Data storage, protection, and sharing
          </h2>
          <ul className="mt-3 list-disc space-y-2 pl-5">
            <li>
              <strong className="text-[#f5f5f7]">100% on-device storage:</strong> Indexed track
              metadata, local playlists, favorites, play history, offline scrobbles, and cached
              audio files are stored locally in Android&apos;s private app sandbox (Room SQLite,
              DataStore, and Media3 caches).
            </li>
            <li>
              <strong className="text-[#f5f5f7]">Encryption at rest:</strong> Server passwords,
              profile metadata, and tokens are stored inside{" "}
              <code className="font-mono text-[13px] text-[#e5e7eb]">EncryptedSharedPreferences</code>{" "}
              using AES-256 encryption with keys protected by the Android Keystore.
            </li>
            <li>
              <strong className="text-[#f5f5f7]">No cloud backups:</strong>{" "}
              <code className="font-mono text-[13px] text-[#e5e7eb]">android:allowBackup=&quot;false&quot;</code>{" "}
              is explicitly set in the manifest so credentials and local caches are not backed up
              automatically to third-party cloud backup services.
            </li>
            <li>
              <strong className="text-[#f5f5f7]">Network logging disabled in release:</strong> All
              HTTP request logging is compiled out of release builds; debug builds redact API
              authentication parameters (<code className="font-mono text-[13px] text-[#e5e7eb]">u</code>,{" "}
              <code className="font-mono text-[13px] text-[#e5e7eb]">t</code>,{" "}
              <code className="font-mono text-[13px] text-[#e5e7eb]">s</code>).
            </li>
            <li>
              <strong className="text-[#f5f5f7]">Zero data sharing or sale:</strong> Because Vusic
              does not collect or transmit user data to developer servers, your data is never sold,
              shared with data brokers, or disclosed to advertisers.
            </li>
          </ul>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            3. Android permissions used
          </h2>
          <p className="mt-2">
            Every permission declared in <code className="font-mono text-[13px] text-[#e5e7eb]">AndroidManifest.xml</code>{" "}
            serves a direct audio playback, offline download, or library feature:
          </p>
          <div
            className="mt-4 overflow-x-auto rounded-2xl border border-white/[0.08]"
            tabIndex={0}
            role="region"
            aria-label="Android permissions table"
          >
            <table className="w-full min-w-[560px] text-left text-[13px]">
              <thead className="border-b border-white/[0.08] bg-white/[0.03] text-[#f5f5f7]">
                <tr>
                  <th className="px-4 py-3 font-semibold">Permission</th>
                  <th className="px-4 py-3 font-semibold">Purpose</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-white/[0.06]">
                {ANDROID_PERMISSIONS.map((row) => (
                  <tr key={row.permission}>
                    <td className="whitespace-nowrap px-4 py-3 align-top font-mono text-[12px] text-[#e5e7eb]">
                      {row.permission}
                    </td>
                    <td className="px-4 py-3 text-[#b4b9c0]">{row.purpose}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </section>

        <section id="data-deletion" className="scroll-mt-24">
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            4. Data retention, deletion, and Google revocation
          </h2>
          <p className="mt-3">
            Because Vusic stores all user data locally on your device and operates no remote user
            accounts database, you retain complete control over retention and deletion:
          </p>
          <ol className="mt-3 list-decimal space-y-2 pl-5">
            <li>
              <strong className="text-[#f5f5f7]">Remove a profile in Vusic:</strong> Open{" "}
              <strong className="text-[#f5f5f7]">Settings → Server &amp; Account</strong> and log
              out or remove any server or Google Drive profile (you may choose whether to keep or
              delete offline downloads).
            </li>
            <li>
              <strong className="text-[#f5f5f7]">Erase all app data:</strong> Clear storage in{" "}
              <strong className="text-[#f5f5f7]">Android Settings → Apps → Vusic → Storage</strong>{" "}
              or uninstall the app to permanently remove all credentials, caches, databases, and
              offline downloads.
            </li>
            <li>
              <strong className="text-[#f5f5f7]">Revoke Google Drive access:</strong> Visit{" "}
              <a
                href="https://myaccount.google.com/permissions"
                target="_blank"
                rel="noopener noreferrer"
                className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
              >
                myaccount.google.com/permissions
              </a>
              , select <strong className="text-[#f5f5f7]">Vusic</strong>, and remove access.
            </li>
          </ol>
          <p className="mt-3">
            See the dedicated{" "}
            <Link
              href="/data-deletion"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              Data Deletion &amp; Revocation guide
            </Link>{" "}
            for full instructions.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            5. Children&apos;s privacy
          </h2>
          <p className="mt-2">
            Vusic is not directed to children under 13 (or the applicable minimum age in your
            jurisdiction) and does not knowingly collect personal information from children.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            6. Changes to this policy
          </h2>
          <p className="mt-2">
            If Vusic&apos;s data handling practices change, this page will be updated with a new
            effective date at the top of the document. Material changes affecting Google API data
            will be reflected prior to rollout.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            7. Contact and security reporting
          </h2>
          <p className="mt-2">
            For privacy questions, Google API verification inquiries, or data deletion
            confirmations, email{" "}
            <a
              href={`mailto:${CONTACT_EMAIL}`}
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              {CONTACT_EMAIL}
            </a>
            . To report a security vulnerability privately, use{" "}
            <a
              href={SECURITY_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              GitHub Security Advisories
            </a>
            .
          </p>
        </section>
      </article>
    </div>
  );
}
