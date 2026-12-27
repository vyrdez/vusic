import type { ShowcaseTrack } from "@/data/tracks";
import { cn } from "@/lib/utils";

interface TrackArtworkProps {
  variant: ShowcaseTrack["artworkVariant"];
  className?: string;
}

export function TrackArtwork({ variant, className }: TrackArtworkProps) {
  if (variant === "starlight") {
    return (
      <div
        className={cn(
          "relative aspect-square w-full overflow-hidden rounded-[22px] border border-white/15 bg-[#0f1638]",
          className,
        )}
        aria-hidden="true"
      >
        <div
          className="absolute inset-0"
          style={{
            background:
              "radial-gradient(85% 65% at 50% 92%, #fde8a6 0%, #6d8bff 34%, #182356 70%, #090d22 100%)",
          }}
        />
        <svg viewBox="0 0 320 320" className="absolute inset-0 h-full w-full">
          <defs>
            <linearGradient id="sl-beam" x1="0" y1="0" x2="0" y2="1">
              <stop offset="0%" stopColor="#d9e4ff" stopOpacity="0.9" />
              <stop offset="100%" stopColor="#6d8bff" stopOpacity="0" />
            </linearGradient>
          </defs>
          <rect x="64" y="18" width="2" height="120" fill="url(#sl-beam)" opacity="0.6" />
          <rect x="118" y="34" width="3" height="142" fill="url(#sl-beam)" opacity="0.85" />
          <rect x="172" y="10" width="2" height="156" fill="url(#sl-beam)" opacity="0.7" />
          <rect x="224" y="42" width="3" height="132" fill="url(#sl-beam)" opacity="0.9" />
          <rect x="256" y="24" width="2" height="110" fill="url(#sl-beam)" opacity="0.55" />
          <circle cx="88" cy="72" r="2" fill="#ffffff" opacity="0.9" />
          <circle cx="144" cy="54" r="1.5" fill="#e5edff" opacity="0.8" />
          <circle cx="204" cy="86" r="2.2" fill="#ffffff" opacity="0.95" />
          <circle cx="242" cy="112" r="1.5" fill="#d9e4ff" opacity="0.75" />
          <path
            d="M0 248 Q80 232 160 246 T320 240 L320 320 L0 320 Z"
            fill="#1f2d6d"
            opacity="0.78"
          />
          <circle cx="160" cy="240" r="26" fill="#fff7d6" opacity="0.45" />
          <path
            d="M153 248 C153 230 156 218 160 218 C164 218 167 230 167 248 Z"
            fill="#141830"
          />
          <circle cx="160" cy="211" r="6" fill="#141830" />
        </svg>
      </div>
    );
  }

  if (variant === "hourglass") {
    return (
      <div
        className={cn(
          "relative aspect-square w-full overflow-hidden rounded-[22px] border border-white/15 bg-[#12332a]",
          className,
        )}
        aria-hidden="true"
      >
        <div
          className="absolute inset-0"
          style={{
            background:
              "radial-gradient(90% 80% at 50% 25%, #9de7ca 0%, #3a8b74 48%, #102a23 100%)",
          }}
        />
        <svg viewBox="0 0 320 320" className="absolute inset-0 h-full w-full">
          <circle cx="160" cy="160" r="110" fill="none" stroke="#e4fff3" strokeOpacity="0.18" strokeWidth="1.5" />
          <path
            d="M108 70 H212 C212 126 168 148 168 160 C168 172 212 194 212 250 H108 C108 194 152 172 152 160 C152 148 108 126 108 70 Z"
            fill="#e6fff4"
            fillOpacity="0.22"
            stroke="#e6fff4"
            strokeOpacity="0.7"
            strokeWidth="2.5"
          />
          <path d="M126 116 Q160 128 194 116 L160 152 Z" fill="#fef3c7" fillOpacity="0.82" />
          <line x1="160" y1="158" x2="160" y2="232" stroke="#fef3c7" strokeOpacity="0.8" strokeWidth="2" strokeDasharray="3 4" />
          <path d="M122 246 Q160 206 198 246 Z" fill="#fef3c7" fillOpacity="0.85" />
          <rect x="98" y="64" width="124" height="8" rx="4" fill="#d9f9ec" fillOpacity="0.85" />
          <rect x="98" y="248" width="124" height="8" rx="4" fill="#d9f9ec" fillOpacity="0.85" />
        </svg>
      </div>
    );
  }

  if (variant === "lantern") {
    return (
      <div
        className={cn(
          "relative aspect-square w-full overflow-hidden rounded-[22px] border border-white/15 bg-[#2a1510]",
          className,
        )}
        aria-hidden="true"
      >
        <div
          className="absolute inset-0"
          style={{
            background:
              "radial-gradient(80% 70% at 50% 42%, #ffcfb0 0%, #c86442 40%, #3b1c18 78%, #160c0a 100%)",
          }}
        />
        <svg viewBox="0 0 320 320" className="absolute inset-0 h-full w-full">
          <circle cx="160" cy="138" r="56" fill="#ffe7cf" fillOpacity="0.9" />
          <circle cx="160" cy="138" r="88" fill="#ffb085" fillOpacity="0.22" />
          <path d="M0 206 Q92 182 186 210 T320 198 L320 320 L0 320 Z" fill="#2d1412" />
          <path d="M0 246 Q110 226 210 248 T320 236 L320 320 L0 320 Z" fill="#180a09" />
          <rect x="148" y="220" width="24" height="6" rx="3" fill="#ffd9be" fillOpacity="0.6" />
          <rect x="136" y="238" width="48" height="4" rx="2" fill="#f6b48f" fillOpacity="0.35" />
        </svg>
      </div>
    );
  }

  return (
    <div
      className={cn(
        "relative aspect-square w-full overflow-hidden rounded-[22px] border border-white/15 bg-[#0a1520]",
        className,
      )}
      aria-hidden="true"
    >
      <div
        className="absolute inset-0"
        style={{
          background:
            "radial-gradient(90% 65% at 24% 24%, #7dd3fc 0%, #1c4e6c 44%, #0a1722 86%)",
        }}
      />
      <svg viewBox="0 0 320 320" className="absolute inset-0 h-full w-full">
        <circle cx="96" cy="108" r="56" fill="#e0f2fe" fillOpacity="0.18" />
        <line x1="0" y1="168" x2="320" y2="168" stroke="#bae6fd" strokeOpacity="0.35" strokeWidth="1" />
        <path d="M0 198 Q80 176 160 196 T320 190 L320 320 L0 320 Z" fill="#0d2638" fillOpacity="0.72" />
        <path d="M0 234 Q90 214 185 236 T320 226 L320 320 L0 320 Z" fill="#081622" fillOpacity="0.9" />
        <rect x="64" y="182" width="192" height="2" rx="1" fill="#7dd3fc" fillOpacity="0.55" />
        <rect x="96" y="204" width="128" height="2" rx="1" fill="#bae6fd" fillOpacity="0.3" />
      </svg>
    </div>
  );
}
