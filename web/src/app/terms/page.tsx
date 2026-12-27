import type { Metadata } from "next";
import Link from "next/link";
import {
  CONTACT_EMAIL,
  EFFECTIVE_DATE,
  LICENSE_URL,
  PACKAGE_ID,
  REPO_URL,
  SITE_URL,
} from "@/data/vusic";

export const metadata: Metadata = {
  title: "Terms of Service",
  description:
    "Terms of Service and license conditions governing use of the Vusic Android application and website.",
  alternates: { canonical: "/terms" },
};

export default function TermsPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 lg:py-16">
      <header className="border-b border-white/[0.08] pb-8">
        <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
          Legal &amp; Compliance
        </p>
        <h1 className="mt-2 text-[clamp(2rem,4vw,3rem)] font-bold tracking-[-0.03em] text-[#f5f5f7]">
          Terms of Service
        </h1>
        <p className="mt-3 text-[15px] text-[#9aa0a6]">
          Application: <strong className="text-[#f5f5f7]">Vusic</strong> ({PACKAGE_ID}) ·
          Developer: <strong className="text-[#f5f5f7]">vyrdez</strong> · Effective date:{" "}
          <strong className="text-[#f5f5f7]">{EFFECTIVE_DATE}</strong>
        </p>
      </header>

      <article className="mt-10 space-y-9 text-[15px] leading-[1.75] text-[#c4c8ce]">
        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            1. Acceptance of terms
          </h2>
          <p className="mt-2">
            By downloading, installing, or using the Vusic Android application or accessing{" "}
            <a href={SITE_URL} className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2">
              {SITE_URL}
            </a>
            , you agree to these Terms of Service and our{" "}
            <Link
              href="/privacy"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              Privacy Policy
            </Link>
            . If you do not agree, do not install or use Vusic.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            2. Description of the software
          </h2>
          <p className="mt-2">
            Vusic is a client-side Android music player that allows you to browse, stream, cache,
            and play audio files from servers and storage locations that you own or are authorized
            to access—including Navidrome, OpenSubsonic, Jellyfin, read-only Google Drive folders,
            and local device storage. Vusic does not host, sell, distribute, or provide music
            content.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            3. Open-source license (GPL-3.0-only)
          </h2>
          <p className="mt-2">
            Vusic&apos;s source code is licensed under the GNU General Public License v3.0
            (GPL-3.0-only). Your rights to view, modify, and redistribute the software are governed
            by the full license text available at{" "}
            <a
              href={LICENSE_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              {LICENSE_URL}
            </a>{" "}
            and the source repository at{" "}
            <a
              href={REPO_URL}
              target="_blank"
              rel="noopener noreferrer"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              {REPO_URL}
            </a>
            .
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            4. User content and server responsibility
          </h2>
          <p className="mt-2">
            You retain all ownership and responsibility for the audio files, playlists, servers,
            and accounts you connect to Vusic. You agree to connect only content and services that
            you legally own or have authorization to stream and cache. You are responsible for
            securing your self-hosted servers, credentials, and network configuration (including
            deciding whether to enable self-signed TLS certificates or cleartext HTTP on trusted
            local networks).
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            5. Third-party services and non-affiliation
          </h2>
          <p className="mt-2">
            When you connect external services such as Google Drive, Navidrome, Jellyfin,
            OpenSubsonic servers, or optional online lyrics providers, your use of those services
            remains subject to their respective terms and privacy policies. Vusic is an independent
            project and is <strong className="text-[#f5f5f7]">not</strong> affiliated with,
            endorsed by, or supported by Google LLC, Navidrome, Subsonic, OpenSubsonic, Jellyfin,
            or Feishin.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            6. Acceptable use
          </h2>
          <p className="mt-2">You agree not to use Vusic to:</p>
          <ul className="mt-2 list-disc space-y-1.5 pl-5">
            <li>Violate copyright, intellectual property, or applicable local laws.</li>
            <li>Attempt unauthorized access to servers, Google accounts, or third-party APIs.</li>
            <li>Abuse, scrape, or overload optional third-party lyrics endpoints.</li>
          </ul>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            7. Disclaimer of warranties
          </h2>
          <p className="mt-2">
            Vusic is provided <strong className="text-[#f5f5f7]">&quot;AS IS&quot;</strong> and{" "}
            <strong className="text-[#f5f5f7]">&quot;AS AVAILABLE&quot;</strong> without warranty
            of any kind, express or implied, including but not limited to merchantability, fitness
            for a particular purpose, uninterrupted playback, compatibility with third-party
            servers, or availability of optional lyrics providers.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            8. Limitation of liability
          </h2>
          <p className="mt-2">
            To the maximum extent permitted by applicable law, the developer and contributors of
            Vusic shall not be liable for any indirect, incidental, special, consequential, or
            punitive damages, including data loss, service interruption, or mobile data charges
            resulting from streaming or downloading audio.
          </p>
        </section>

        <section>
          <h2 className="text-[22px] font-semibold tracking-[-0.02em] text-[#f5f5f7]">
            9. Changes and contact
          </h2>
          <p className="mt-2">
            These Terms may be updated occasionally; continued use after updates take effect
            constitutes acceptance of the revised Terms. Questions may be sent to{" "}
            <a
              href={`mailto:${CONTACT_EMAIL}`}
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              {CONTACT_EMAIL}
            </a>
            .
          </p>
        </section>
      </article>
    </div>
  );
}
