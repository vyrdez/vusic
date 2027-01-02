import Image from "next/image";
import Link from "next/link";
import { FooterColophon } from "@/components/FooterColophon";
import {
  CONTACT_EMAIL,
  ISSUES_URL,
  LICENSE_URL,
  PACKAGE_ID,
  RELEASES_URL,
  REPO_URL,
  SECURITY_URL,
} from "@/data/vusic";

interface FooterProps {
  latestVersion: string;
}

export function Footer({ latestVersion }: FooterProps) {
  return (
    <footer className="border-t border-white/[0.08] bg-[#060608]">
      <div className="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <div className="grid gap-10 md:grid-cols-12">
          <div className="md:col-span-5">
            <Link href="/" className="inline-flex items-center gap-2.5 text-[#f5f5f7]">
              <Image
                src="/vusic-icon.svg"
                alt=""
                width={26}
                height={26}
                className="rounded-md border border-white/15"
              />
              <span className="text-[16px] font-semibold tracking-[-0.02em]">Vusic</span>
              <span className="rounded-full border border-white/10 bg-white/[0.04] px-2 py-0.5 font-mono text-[11px] text-[#9aa0a6]">
                {latestVersion}
              </span>
            </Link>
            <p className="mt-4 max-w-sm text-[14px] leading-relaxed text-[#9aa0a6]">
              Open-source Android music player for your servers, Google Drive, and local files.
            </p>
            <p className="mt-3 font-mono text-[12px] text-[#787e86]">
              Package ID: {PACKAGE_ID} · GPL-3.0-only
            </p>
          </div>

          <div className="grid grid-cols-2 gap-8 sm:grid-cols-3 md:col-span-7">
            <div>
              <h2 className="text-[13px] font-semibold tracking-wide text-[#f5f5f7]">Product</h2>
              <ul className="mt-3.5 space-y-2.5 text-[14px] text-[#9aa0a6]">
                <li>
                  <Link href="/#features" className="nav-link inline-flex min-h-[28px] items-center">
                    Features
                  </Link>
                </li>
                <li>
                  <Link href="/docs" className="nav-link inline-flex min-h-[28px] items-center">
                    Setup Docs
                  </Link>
                </li>
                <li>
                  <Link href="/changelog" className="nav-link inline-flex min-h-[28px] items-center">
                    Changelog
                  </Link>
                </li>
                <li>
                  <a
                    href={RELEASES_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="nav-link inline-flex min-h-[28px] items-center"
                  >
                    GitHub Releases
                  </a>
                </li>
              </ul>
            </div>

            <div>
              <h2 className="text-[13px] font-semibold tracking-wide text-[#f5f5f7]">Legal</h2>
              <ul className="mt-3.5 space-y-2.5 text-[14px] text-[#9aa0a6]">
                <li>
                  <Link href="/privacy" className="nav-link inline-flex min-h-[28px] items-center">
                    Privacy Policy
                  </Link>
                </li>
                <li>
                  <Link href="/terms" className="nav-link inline-flex min-h-[28px] items-center">
                    Terms of Service
                  </Link>
                </li>
                <li>
                  <Link
                    href="/data-deletion"
                    className="nav-link inline-flex min-h-[28px] items-center"
                  >
                    Data Deletion
                  </Link>
                </li>
                <li>
                  <a
                    href={LICENSE_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="nav-link inline-flex min-h-[28px] items-center"
                  >
                    GPL-3.0 License
                  </a>
                </li>
              </ul>
            </div>

            <div className="col-span-2 sm:col-span-1">
              <h2 className="text-[13px] font-semibold tracking-wide text-[#f5f5f7]">Support</h2>
              <ul className="mt-3.5 grid grid-cols-2 gap-x-8 gap-y-2.5 text-[14px] text-[#9aa0a6] sm:block sm:space-y-2.5">
                <li>
                  <a
                    href={`mailto:${CONTACT_EMAIL}`}
                    className="nav-link inline-flex min-h-[28px] items-center break-all"
                  >
                    {CONTACT_EMAIL}
                  </a>
                </li>
                <li>
                  <a
                    href={REPO_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="nav-link inline-flex min-h-[28px] items-center"
                  >
                    Source Code
                  </a>
                </li>
                <li>
                  <a
                    href={ISSUES_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="nav-link inline-flex min-h-[28px] items-center"
                  >
                    GitHub Issues
                  </a>
                </li>
                <li>
                  <a
                    href={SECURITY_URL}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="nav-link inline-flex min-h-[28px] items-center"
                  >
                    Report Vulnerability
                  </a>
                </li>
              </ul>
            </div>
          </div>
        </div>

      </div>

      <FooterColophon />

      <div className="mx-auto max-w-7xl px-4 pb-10 pt-6 sm:px-6 lg:px-8">
        <div className="border-t border-white/[0.08] pt-6 text-[13px] leading-relaxed text-[#787e86]">
          <p>
            Vusic is an independent, unofficial open-source project by vyrdez. It is not affiliated
            with, endorsed by, or supported by Google LLC, Google Drive, Navidrome, Subsonic,
            OpenSubsonic, Jellyfin, or the Feishin project. Google Drive is a trademark of Google
            LLC.
          </p>
          <p className="mt-2">
            Your music, your server, your data. Vusic&apos;s use of information received from Google
            APIs adheres to the{" "}
            <a
              href="https://developers.google.com/workspace/workspace-api-user-data-policy"
              target="_blank"
              rel="noopener noreferrer"
              className="text-[#9aa0a6] underline decoration-white/25 underline-offset-2 hover:text-[#f5f5f7]"
            >
              Google API Services User Data Policy
            </a>
            , including the Limited Use requirements.
          </p>
        </div>
      </div>
    </footer>
  );
}
