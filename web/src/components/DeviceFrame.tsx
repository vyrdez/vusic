import Image from "next/image";
import { cn } from "@/lib/utils";

export type DeviceTilt =
  | "none"
  | "left-fan"
  | "center-hero"
  | "right-fan"
  | "secondary-left"
  | "primary-right"
  | "single";

interface DeviceFrameProps {
  src: string;
  alt: string;
  width: number;
  height: number;
  className?: string;
  caption?: string;
  priority?: boolean;
  tilt?: DeviceTilt;
}

const TILT_MAP: Record<DeviceTilt, string> = {
  none: "",
  "left-fan": "phone-tilt-left-fan",
  "center-hero": "phone-tilt-center-hero",
  "right-fan": "phone-tilt-right-fan",
  "secondary-left": "phone-tilt-secondary-left",
  "primary-right": "phone-tilt-primary-right",
  single: "phone-tilt-single",
};

export function DeviceFrame({
  src,
  alt,
  width,
  height,
  className,
  caption,
  priority = false,
  tilt = "none",
}: DeviceFrameProps) {
  return (
    <figure className={cn("phone-stage flex flex-col items-center", className)}>
      <div
        className={cn(
          "phone-tilt relative w-full overflow-hidden rounded-[34px] border border-white/[0.14] bg-[#0a0a0d] p-[6px]",
          TILT_MAP[tilt],
        )}
      >
        <div className="relative overflow-hidden rounded-[28px] bg-[#0e0e12]">
          <Image
            src={src}
            alt={alt}
            width={width}
            height={height}
            priority={priority}
            sizes="(max-width: 640px) 74vw, 320px"
            className="block h-auto w-full object-cover"
          />
        </div>
      </div>
      {caption ? (
        <figcaption className="mt-3.5 text-center text-[13px] font-medium text-[#9aa0a6]">
          {caption}
        </figcaption>
      ) : null}
    </figure>
  );
}
