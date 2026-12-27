import type { Metadata } from "next";
import Link from "next/link";
import { ExternalLink, ShieldOff, Smartphone, Trash2 } from "lucide-react";
import { CONTACT_EMAIL, EFFECTIVE_DATE, PACKAGE_ID } from "@/data/vusic";

export const metadata: Metadata = {
  title: "Data Deletion & Google Access Revocation",
  description:
    "How to delete all Vusic app data on Android and revoke Google Drive OAuth permissions.",
  alternates: { canonical: "/data-deletion" },
};

export default function DataDeletionPage() {
  return (
    <div className="mx-auto max-w-4xl px-4 py-12 sm:px-6 lg:px-8 lg:py-16">
      <header className="border-b border-white/[0.08] pb-8">
        <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
          Google Play &amp; OAuth Data Controls
        </p>
        <h1 className="mt-2 text-[clamp(2rem,4vw,3rem)] font-bold tracking-[-0.03em] text-[#f5f5f7]">
          Data deletion &amp; revocation
        </h1>
        <p className="mt-3 text-[15px] text-[#9aa0a6]">
          Application: <strong className="text-[#f5f5f7]">Vusic</strong> ({PACKAGE_ID}) · Last
          updated: <strong className="text-[#f5f5f7]">{EFFECTIVE_DATE}</strong>
        </p>
      </header>

      <div className="mt-10 space-y-8 text-[15px] leading-[1.7] text-[#c4c8ce]">
        <div className="rounded-3xl border border-white/[0.1] bg-white/[0.03] p-6">
          <p>
            Vusic does <strong className="text-[#f5f5f7]">not</strong> store user accounts, audio
            files, or Google Drive data on any developer-operated server. Every credential, token,
            cached file, local playlist, and index lives strictly on your Android device inside
            private encrypted/sandboxed app storage.
          </p>
        </div>

        <div className="grid gap-5 md:grid-cols-3">
          <section className="surface-card rounded-2xl p-6">
            <Smartphone className="h-5 w-5" style={{ color: "var(--accent)" }} aria-hidden="true" />
            <h2 className="mt-4 text-[17px] font-semibold text-[#f5f5f7]">
              Step 1 · Remove profile in app
            </h2>
            <p className="mt-2 text-[14px] leading-relaxed text-[#a8aeb6]">
              Open Vusic → <strong className="text-[#f5f5f7]">Settings → Server &amp; Account</strong>.
              Log out or remove any Navidrome, OpenSubsonic, Jellyfin, or Google Drive profile.
              Choose whether to delete or keep offline downloads.
            </p>
          </section>

          <section className="surface-card rounded-2xl p-6">
            <Trash2 className="h-5 w-5 text-[#f6b48f]" aria-hidden="true" />
            <h2 className="mt-4 text-[17px] font-semibold text-[#f5f5f7]">
              Step 2 · Clear storage or uninstall
            </h2>
            <p className="mt-2 text-[14px] leading-relaxed text-[#a8aeb6]">
              Go to <strong className="text-[#f5f5f7]">Android Settings → Apps → Vusic → Storage</strong>{" "}
              and tap <strong className="text-[#f5f5f7]">Clear storage</strong>, or uninstall Vusic.
              This permanently erases EncryptedSharedPreferences, Room databases, lyrics caches, and
              all downloaded tracks.
            </p>
          </section>

          <section className="surface-card rounded-2xl p-6">
            <ShieldOff className="h-5 w-5 text-[#7ce8b9]" aria-hidden="true" />
            <h2 className="mt-4 text-[17px] font-semibold text-[#f5f5f7]">
              Step 3 · Revoke Google access
            </h2>
            <p className="mt-2 text-[14px] leading-relaxed text-[#a8aeb6]">
              If you linked Google Drive, revoke Vusic&apos;s read-only OAuth grant directly from
              your Google Account permissions page.
            </p>
            <a
              href="https://myaccount.google.com/permissions"
              target="_blank"
              rel="noopener noreferrer"
              className="pressable mt-4 inline-flex min-h-[38px] items-center gap-1.5 rounded-full border border-white/14 bg-white/[0.05] px-3.5 text-[13px] font-medium text-[#f5f5f7]"
            >
              <span>Google Permissions</span>
              <ExternalLink className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </section>
        </div>

        <section className="border-t border-white/[0.08] pt-8">
          <h2 className="text-[20px] font-semibold text-[#f5f5f7]">Need confirmation or help?</h2>
          <p className="mt-2">
            Because Vusic has no remote database, no server-side deletion ticket is required once
            you clear app storage or uninstall. If you still have questions or want written
            confirmation regarding Google Play Store or OAuth verification, contact{" "}
            <a
              href={`mailto:${CONTACT_EMAIL}?subject=Vusic%20Data%20Deletion%20Inquiry`}
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              {CONTACT_EMAIL}
            </a>
            . For full details on data handling, read our{" "}
            <Link
              href="/privacy"
              className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
            >
              Privacy Policy
            </Link>
            .
          </p>
        </section>
      </div>
    </div>
  );
}
