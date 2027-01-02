import { BackendsStrip } from "@/components/home/BackendsStrip";
import { DownloadSection } from "@/components/home/DownloadSection";
import { EngineeringTrust } from "@/components/home/EngineeringTrust";
import { FaqSection } from "@/components/home/FaqSection";
import { FeatureShowcase } from "@/components/home/FeatureShowcase";
import { LyricsStrip } from "@/components/home/LyricsStrip";
import { PaletteDeck } from "@/components/home/PaletteDeck";
import { PlayerPlayground } from "@/components/home/PlayerPlayground";
import { StageHero } from "@/components/home/StageHero";
import { getLatestRelease } from "@/lib/github";

export const revalidate = 3600;

export default async function HomePage() {
  const latest = await getLatestRelease();

  return (
    <>
      <StageHero
        latestVersion={latest.tagName}
        downloadUrl={latest.arm64Apk?.url}
        apkSizeBytes={latest.arm64Apk?.size}
      />
      <PaletteDeck />
      <PlayerPlayground />
      <BackendsStrip />
      <LyricsStrip />
      <FeatureShowcase />
      <EngineeringTrust />
      <DownloadSection release={latest} />
      <FaqSection />
    </>
  );
}
