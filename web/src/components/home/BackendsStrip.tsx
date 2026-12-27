import { Cloud, FolderOpen, HardDrive, Radio, Server } from "lucide-react";
import { BACKENDS } from "@/data/vusic";

const ICONS = [Server, Radio, HardDrive, Cloud, FolderOpen];

export function BackendsStrip() {
  return (
    <section
      aria-labelledby="backends-heading"
      className="border-b border-white/[0.06] bg-[#0a0a0d] py-16 sm:py-20"
    >
      <div className="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
        <div className="flex flex-col justify-between gap-4 md:flex-row md:items-end">
          <div>
            <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
              Multi-backend federation
            </p>
            <h2
              id="backends-heading"
              className="mt-2 text-[clamp(1.65rem,3vw,2.25rem)] font-semibold tracking-[-0.03em] text-[#f5f5f7]"
            >
              One player for every library you own.
            </h2>
          </div>
          <p className="max-w-md text-[15px] text-[#9aa0a6]">
            Two-stage automatic failover switches between live server profiles after a 30 s
            circuit-breaker cooldown. Cross-server playlists combine tracks from any source.
          </p>
        </div>

        <div className="mt-10 grid gap-4 sm:grid-cols-2 lg:grid-cols-5">
          {BACKENDS.map((backend, idx) => {
            const Icon = ICONS[idx] ?? Server;
            const isDrive = backend.name === "Google Drive";
            return (
              <article
                key={backend.name}
                className="surface-card hover-lift flex flex-col rounded-2xl p-5"
              >
                <div className="flex items-center justify-between gap-2">
                  <span
                    className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-white/[0.04]"
                    style={{ color: isDrive ? "#7ce8b9" : "var(--accent)" }}
                  >
                    <Icon className="h-5 w-5" aria-hidden="true" />
                  </span>
                </div>
                <h3 className="mt-4 text-[16px] font-semibold text-[#f5f5f7]">{backend.name}</h3>
                <p className="mt-1 font-mono text-[11px] text-[#9aa0a6]">{backend.badge}</p>
                <p className="mt-3 text-[14px] leading-relaxed text-[#a8aeb6]">
                  {backend.description}
                </p>
              </article>
            );
          })}
        </div>
      </div>
    </section>
  );
}
