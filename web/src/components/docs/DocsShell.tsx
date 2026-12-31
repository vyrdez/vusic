import Link from "next/link";
import type { ReactNode } from "react";
import { CopyButton } from "@/components/CopyButton";

export interface DocSection {
  id: string;
  label: string;
}

export function CodeBlock({
  code,
  label,
}: {
  code: string;
  label?: string;
}) {
  return (
    <div className="my-4 max-w-full overflow-hidden rounded-2xl border border-white/[0.09] bg-[#0c0c10]">
      {label ? (
        <div className="flex items-center justify-between gap-2 border-b border-white/[0.07] bg-white/[0.025] px-4 py-2">
          <span className="truncate font-mono text-[11px] uppercase tracking-[0.06em] text-[#9aa0a6]">
            {label}
          </span>
          <CopyButton text={code} label="Copy" className="min-h-[30px] px-2.5 text-[11px]" />
        </div>
      ) : null}
      <div className="flex min-w-0 items-start justify-between gap-3 p-4">
        <pre className="min-w-0 flex-1 overflow-x-auto font-mono text-[13px] leading-relaxed text-[#e5e7eb]">
          <code>{code}</code>
        </pre>
        {!label ? (
          <CopyButton text={code} label="Copy" className="min-h-[30px] px-2.5 text-[11px]" />
        ) : null}
      </div>
    </div>
  );
}

export function DocsShell({
  sections,
  children,
}: {
  sections: DocSection[];
  children: ReactNode;
}) {
  return (
    <div className="mx-auto max-w-7xl px-4 py-10 sm:px-6 sm:py-12 lg:px-8 lg:py-16">
      {/* Mobile jump pills */}
      <nav
        aria-label="Documentation sections"
        className="no-scrollbar -mx-4 mb-8 flex gap-2 overflow-x-auto scroll-px-4 px-4 pb-2 lg:hidden"
      >
        {sections.map((s) => (
          <a
            key={s.id}
            href={`#${s.id}`}
            className="pressable shrink-0 rounded-full border border-white/10 bg-white/[0.04] px-3.5 py-2 text-[13px] font-medium text-[#d4d7dc]"
          >
            {s.label}
          </a>
        ))}
      </nav>

      <div className="grid gap-12 lg:grid-cols-12">
        {/* Desktop sticky sidebar */}
        <aside className="hidden lg:col-span-3 lg:block">
          <div className="sticky top-24">
            <p className="font-mono text-[11px] uppercase tracking-[0.08em] text-[#8f969e]">
              On this page
            </p>
            <nav aria-label="Documentation sections" className="mt-4 space-y-1">
              {sections.map((s) => (
                <a
                  key={s.id}
                  href={`#${s.id}`}
                  className="nav-link block rounded-lg px-3 py-2 text-[14px] text-[#9aa0a6] transition-colors hover:bg-white/[0.04]"
                >
                  {s.label}
                </a>
              ))}
            </nav>
            <div className="mt-8 rounded-2xl border border-white/[0.08] bg-white/[0.025] p-4 text-[13px] text-[#9aa0a6]">
              <p className="font-semibold text-[#f5f5f7]">Privacy &amp; OAuth</p>
              <p className="mt-1">
                Details in the{" "}
                <Link
                  href="/privacy"
                  className="text-[#f5f5f7] underline decoration-white/30 underline-offset-2"
                >
                  Privacy Policy
                </Link>
                .
              </p>
            </div>
          </div>
        </aside>

        <article className="min-w-0 max-w-3xl lg:col-span-9">{children}</article>
      </div>
    </div>
  );
}
