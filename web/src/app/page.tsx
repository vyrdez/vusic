import { BackendsStrip } from "@/components/home/BackendsStrip";
import { DownloadSection } from "@/components/home/DownloadSection";
import { EngineeringTrust } from "@/components/home/EngineeringTrust";
import { FaqSection } from "@/components/home/FaqSection";
import { FeatureShowcase } from "@/components/home/FeatureShowcase";
import { HeroPlayground } from "@/components/home/HeroPlayground";
import { getLatestRelease } from "@/lib/github";

export const revalidate = 3600;

export default async function HomePage() {
  const latest = await getLatestRelease();

  return (
    <>
      <HeroPlayground
        latestVersion={latest.tagName}
        downloadUrl={latest.arm64Apk?.url}
        apkSizeBytes={latest.arm64Apk?.size}
      />
      <BackendsStrip />
      <FeatureShowcase />
      <EngineeringTrust />
      <DownloadSection release={latest} />
      <FaqSection />
    </>
  );
}
