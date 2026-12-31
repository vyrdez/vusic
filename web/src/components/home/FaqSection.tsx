"use client";

import { useState } from "react";
import { ChevronDown } from "lucide-react";
import { FAQ_ITEMS } from "@/data/vusic";
import { cn } from "@/lib/utils";

export function FaqSection() {
  const [openIdx, setOpenIdx] = useState<number | null>(0);

  const jsonLd = {
    "@context": "https://schema.org",
    "@type": "FAQPage",
    mainEntity: FAQ_ITEMS.map((item) => ({
      "@type": "Question",
      name: item.question,
      acceptedAnswer: {
        "@type": "Answer",
        text: item.answer,
      },
    })),
  };

  return (
    <section
      aria-labelledby="faq-heading"
      className="border-t border-white/[0.06] bg-[#0a0a0d] py-20 sm:py-24"
    >
      <script
        type="application/ld+json"
        dangerouslySetInnerHTML={{ __html: JSON.stringify(jsonLd) }}
      />
      <div className="mx-auto max-w-3xl px-4 sm:px-6 lg:px-8">
        <p className="font-mono text-[12px] uppercase tracking-[0.08em] text-[#8f969e]">
          FAQ
        </p>
        <h2
          id="faq-heading"
          className="mt-2 text-[clamp(1.7rem,3vw,2.25rem)] font-semibold tracking-[-0.03em] text-[#f5f5f7]"
        >
          Common questions.
        </h2>

        <div className="mt-8 divide-y divide-white/[0.08] border-y border-white/[0.08]">
          {FAQ_ITEMS.map((item, idx) => {
            const isOpen = openIdx === idx;
            const panelId = `faq-panel-${idx}`;
            return (
              <div key={item.question}>
                <button
                  type="button"
                  aria-expanded={isOpen}
                  aria-controls={panelId}
                  onClick={() => setOpenIdx(isOpen ? null : idx)}
                  className="pressable flex min-h-[60px] w-full items-center justify-between gap-4 py-4 text-left"
                >
                  <span className="text-[16px] font-medium text-[#f5f5f7]">
                    {item.question}
                  </span>
                  <ChevronDown
                    className={cn(
                      "h-5 w-5 shrink-0 text-[#9aa0a6] transition-transform duration-200",
                      isOpen && "rotate-180 text-[#f5f5f7]",
                    )}
                    aria-hidden="true"
                  />
                </button>
                <div id={panelId} data-open={isOpen} className="disclosure-body">
                  <div className="disclosure-inner">
                    <p className="pb-5 pr-2 text-[15px] leading-[1.65] text-[#a8aeb6] sm:pr-8">
                      {item.answer}
                    </p>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
