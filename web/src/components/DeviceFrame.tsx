import Image from "next/image";
import { cn } from "@/lib/utils";

interface DeviceFrameProps {
  src: string;
  alt: string;
  width: number;
  height: number;
  className?: string;
  caption?: string;
  priority?: boolean;
}

export function DeviceFrame({
  src,
  alt,
  width,
  height,
  className,
  caption,
  priority = false,
}: DeviceFrameProps) {
  return (
    <figure className={cn("flex flex-col items-center", className)}>
      <div
        className="relative w-full overflow-hidden rounded-[36px] border border-white/[0.14] bg-[#0a0a0d] p-[7px]"
        style={{
          boxShadow:
            "0 30px 70px -24px rgba(0, 0, 0, 0.85), inset 0 1px 0 rgba(255, 255, 255, 0.14)",
        }}
      >
        <div className="relative overflow-hidden rounded-[29px] bg-[#0e0e12]">
          <Image
            src={src}
            alt={alt}
            width={width}
            height={height}
            priority={priority}
            sizes="(max-width: 768px) 82vw, 320px"
            className="block h-auto w-full object-cover"
          />
        </div>
      </div>
      {caption ? (
        <figcaption className="mt-3 text-center text-[13px] font-medium text-[#9aa0a6]">
          {caption}
        </figcaption>
      ) : null}
    </figure>
  );
}
