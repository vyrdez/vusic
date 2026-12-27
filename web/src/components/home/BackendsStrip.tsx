import { BACKENDS } from "@/data/vusic";

export function BackendsStrip() {
  return (
    <section
      aria-labelledby="backends-heading"
      className="border-b border-white/[0.08] bg-[#09090b] py-16 sm:py-20"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
          <div>
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8d929c]">
              Supported sources
            </p>
            <h2
              id="backends-heading"
              className="mt-2 font-semibold tracking-[-0.03em] text-[#f4f4f6]"
              style={{ fontSize: "clamp(1.55rem, 1.15rem + 1.4vw, 2.2rem)" }}
            >
              Five backends, one library view.
            </h2>
          </div>
          <p className="max-w-md text-[15px] text-[#9b9fa8]">
            Automatic failover switches between live server profiles after a 30 s circuit-breaker
            cooldown. Cross-server playlists combine tracks from any source.
          </p>
        </div>

        {/* Hairline-divided architectural ledger instead of generic floating icon boxes */}
        <div className="mt-10 grid grid-cols-1 divide-y divide-white/[0.09] border-y border-white/[0.09] sm:grid-cols-2 lg:grid-cols-5 lg:divide-x lg:divide-y-0">
          {BACKENDS.map((backend, idx) => (
            <article
              key={backend.name}
              className="flex min-w-0 flex-col py-6 sm:px-5 sm:first:pl-0 lg:px-6 lg:first:pl-0 lg:last:pr-0"
            >
              <span className="font-mono text-[12px] text-[#787d87] tabular-nums">
                {String(idx + 1).padStart(2, "0")}
              </span>
              <h3 className="mt-2 text-[17px] font-semibold text-[#f4f4f6]">{backend.name}</h3>
              <p className="mt-1 font-mono text-[11px] text-[#9b9fa8]">{backend.badge}</p>
              <p className="mt-3 text-[14px] leading-relaxed text-[#a7abb4]">
                {backend.description}
              </p>
            </article>
          ))}
        </div>
      </div>
    </section>
  );
}
