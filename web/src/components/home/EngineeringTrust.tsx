import Link from "next/link";

export function EngineeringTrust() {
  return (
    <section
      aria-labelledby="engineering-heading"
      className="border-t border-white/[0.08] bg-[#0b0b0e] py-20 sm:py-24"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="max-w-2xl">
          <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
            Engineering &amp; transparency
          </p>
          <h2
            id="engineering-heading"
            className="mt-2 font-semibold tracking-[-0.03em] text-[#f4f4f6]"
            style={{ fontSize: "clamp(1.65rem, 1.2rem + 1.5vw, 2.35rem)" }}
          >
            Built to respect your device and your data.
          </h2>
        </div>

        <div className="mt-10 grid divide-y divide-white/[0.09] border-y border-white/[0.09] md:grid-cols-3 md:divide-x md:divide-y-0">
          <article className="flex flex-col py-7 md:pr-8">
            <h3 className="text-[17px] font-semibold text-[#f4f4f6]">Privacy &amp; security</h3>
            <ul className="mt-4 space-y-2.5 text-[14px] leading-relaxed text-[#a7abb4]">
              <li>Credentials stored in EncryptedSharedPreferences (AES-256, Android Keystore).</li>
              <li>Zero developer backend, zero ads, zero analytics, zero crash trackers.</li>
              <li>All HTTP logging compiled out of release builds; debug builds redact tokens.</li>
              <li>Read-only Google Drive access (drive.readonly) with android:allowBackup=&quot;false&quot;.</li>
            </ul>
            <div className="mt-auto pt-6">
              <Link
                href="/privacy"
                className="text-[13px] font-medium text-[#f4f4f6] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                Read Privacy Policy &amp; Limited Use
              </Link>
            </div>
          </article>

          <article className="flex flex-col py-7 md:px-8">
            <h3 className="text-[17px] font-semibold text-[#f4f4f6]">Native architecture</h3>
            <ul className="mt-4 space-y-2.5 text-[14px] leading-relaxed text-[#a7abb4]">
              <li>Kotlin, Jetpack Compose, Material 3, Hilt, Room, DataStore, and Media3.</li>
              <li>Hand-written Baseline Profile packaged into R8-minified release builds.</li>
              <li>ABI-split APKs (arm64-v8a for phones, x86_64 for emulators).</li>
              <li>1,173 unit tests across 150 suites passing on v1.5.4 with zero lint errors.</li>
            </ul>
            <div className="mt-auto pt-6">
              <Link
                href="/changelog"
                className="text-[13px] font-medium text-[#f4f4f6] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                View full release changelog
              </Link>
            </div>
          </article>

          <article className="flex flex-col py-7 md:pl-8">
            <h3 className="text-[17px] font-semibold text-[#f4f4f6]">Honest trade-offs</h3>
            <ul className="mt-4 space-y-2.5 text-[14px] leading-relaxed text-[#a7abb4]">
              <li>Crossfade is a volume ramp, not dual-player overlap, to protect gapless playback.</li>
              <li>ReplayGain is peak-limited and never boosts above unity to prevent clipping.</li>
              <li>Gapless toggle is applied at player construction rather than live mid-track.</li>
              <li>English-only resources; Android Auto art needs trusted TLS certs.</li>
            </ul>
            <div className="mt-auto pt-6">
              <Link
                href="/docs#tls"
                className="text-[13px] font-medium text-[#f4f4f6] underline decoration-white/30 underline-offset-4 hover:decoration-white"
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
