import Link from "next/link";
import { Cpu, FileWarning, ShieldCheck } from "lucide-react";

export function EngineeringTrust() {
  return (
    <section
      aria-labelledby="engineering-heading"
      className="border-y border-white/[0.06] bg-[#0a0a0d] py-20 sm:py-24"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="max-w-2xl">
          <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
            Engineering &amp; transparency
          </p>
          <h2
            id="engineering-heading"
            className="mt-2 text-[clamp(1.7rem,3.2vw,2.4rem)] font-semibold tracking-[-0.03em] text-[#f5f5f7]"
          >
            Built to respect your device and your data.
          </h2>
        </div>

        <div className="mt-10 grid gap-5 md:grid-cols-3">
          <article className="surface-card flex flex-col rounded-2xl p-6">
            <ShieldCheck className="h-5 w-5 text-[#7ce8b9]" aria-hidden="true" />
            <h3 className="mt-4 text-[17px] font-semibold text-[#f5f5f7]">Privacy &amp; security</h3>
            <ul className="mt-3 space-y-2 text-[14px] leading-relaxed text-[#a8aeb6]">
              <li>Credentials stored in EncryptedSharedPreferences (AES-256, Android Keystore).</li>
              <li>Zero developer backend, zero ads, zero analytics, zero crash trackers.</li>
              <li>All HTTP logging compiled out of release builds; debug builds redact tokens.</li>
              <li>Read-only Google Drive access (drive.readonly) with android:allowBackup=&quot;false&quot;.</li>
            </ul>
            <div className="mt-auto pt-5">
              <Link
                href="/privacy"
                className="text-[13px] font-medium text-[#f5f5f7] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                Read Privacy Policy &amp; Limited Use
              </Link>
            </div>
          </article>

          <article className="surface-card flex flex-col rounded-2xl p-6">
            <Cpu className="h-5 w-5" style={{ color: "var(--accent)" }} aria-hidden="true" />
            <h3 className="mt-4 text-[17px] font-semibold text-[#f5f5f7]">Native architecture</h3>
            <ul className="mt-3 space-y-2 text-[14px] leading-relaxed text-[#a8aeb6]">
              <li>Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, and Media3.</li>
              <li>Hand-written Baseline Profile packaged into R8-minified release builds.</li>
              <li>ABI-split APKs (arm64-v8a for phones, x86_64 for emulators).</li>
              <li>1,173 unit tests across 150 suites passing on v1.5.4 with zero lint errors.</li>
            </ul>
            <div className="mt-auto pt-5">
              <Link
                href="/changelog"
                className="text-[13px] font-medium text-[#f5f5f7] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                View full release changelog
              </Link>
            </div>
          </article>

          <article className="surface-card flex flex-col rounded-2xl p-6">
            <FileWarning className="h-5 w-5 text-[#f6b48f]" aria-hidden="true" />
            <h3 className="mt-4 text-[17px] font-semibold text-[#f5f5f7]">Honest trade-offs</h3>
            <ul className="mt-3 space-y-2 text-[14px] leading-relaxed text-[#a8aeb6]">
              <li>Crossfade is a volume ramp, not dual-player overlap, to protect gapless playback.</li>
              <li>ReplayGain is peak-limited and never boosts above unity to prevent clipping.</li>
              <li>Gapless toggle is applied at player construction rather than live mid-track.</li>
              <li>English-only resources; Android Auto art needs trusted TLS certs.</li>
            </ul>
            <div className="mt-auto pt-5">
              <Link
                href="/docs#tls"
                className="text-[13px] font-medium text-[#f5f5f7] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                Check setup caveats in Docs
              </Link>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}
