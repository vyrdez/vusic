import Link from "next/link";

export function EngineeringTrust() {
  return (
    <section
      aria-labelledby="engineering-heading"
      className="border-t border-white/[0.08] bg-[#0b0b0e] py-20 sm:py-24"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="max-w-xl">
          <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
            Engineering
          </p>
          <h2
            id="engineering-heading"
            className="mt-2 font-semibold tracking-[-0.03em] text-[#f4f4f6]"
            style={{ fontSize: "clamp(1.65rem, 1.2rem + 1.5vw, 2.35rem)" }}
          >
            Built to respect your device.
          </h2>
        </div>

        <div className="mt-10 grid divide-y divide-white/[0.09] border-y border-white/[0.09] md:grid-cols-3 md:divide-x md:divide-y-0">
          <article className="flex flex-col py-6 md:pr-8">
            <h3 className="text-[16px] font-semibold text-[#f4f4f6]">Privacy &amp; security</h3>
            <ul className="mt-3 space-y-2 text-[14px] text-[#a7abb4]">
              <li>Encrypted credentials (Android Keystore AES-256).</li>
              <li>No ads, telemetry, or developer backend.</li>
              <li>Read-only Google Drive access; backups disabled.</li>
            </ul>
            <div className="mt-auto pt-5">
              <Link
                href="/privacy"
                className="text-[13px] font-medium text-[#f4f4f6] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                Privacy Policy
              </Link>
            </div>
          </article>

          <article className="flex flex-col py-6 md:px-8">
            <h3 className="text-[16px] font-semibold text-[#f4f4f6]">Native stack</h3>
            <ul className="mt-3 space-y-2 text-[14px] text-[#a7abb4]">
              <li>Kotlin, Jetpack Compose, Material 3, and Media3.</li>
              <li>R8-minified with packaged Baseline Profile.</li>
              <li>1,173 passing unit tests across 150 suites.</li>
            </ul>
            <div className="mt-auto pt-5">
              <Link
                href="/changelog"
                className="text-[13px] font-medium text-[#f4f4f6] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                Changelog
              </Link>
            </div>
          </article>

          <article className="flex flex-col py-6 md:pl-8">
            <h3 className="text-[16px] font-semibold text-[#f4f4f6]">Trade-offs</h3>
            <ul className="mt-3 space-y-2 text-[14px] text-[#a7abb4]">
              <li>Volume-ramp crossfade (not dual-player overlap).</li>
              <li>Peak-limited ReplayGain (no boost above unity).</li>
              <li>English only; Auto art needs trusted TLS certs.</li>
            </ul>
            <div className="mt-auto pt-5">
              <Link
                href="/docs#tls"
                className="text-[13px] font-medium text-[#f4f4f6] underline decoration-white/30 underline-offset-4 hover:decoration-white"
              >
                Setup caveats
              </Link>
            </div>
          </article>
        </div>
      </div>
    </section>
  );
}
