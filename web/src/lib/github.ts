import {
  FALLBACK_RELEASES,
  FRIENDLY_RELEASE_NOTES,
  type ReleaseAsset,
  type VusicRelease,
} from "@/data/vusic";

interface GitHubAsset {
  name: string;
  size: number;
  browser_download_url: string;
  digest?: string | null;
}

interface GitHubRelease {
  tag_name: string;
  name: string | null;
  published_at: string;
  html_url: string;
  body: string | null;
  draft: boolean;
  prerelease: boolean;
  assets: GitHubAsset[];
}

function toAsset(asset: GitHubAsset | undefined): ReleaseAsset | undefined {
  if (!asset) return undefined;
  const rawDigest = asset.digest ?? undefined;
  return {
    name: asset.name,
    size: asset.size,
    url: asset.browser_download_url,
    digest: rawDigest ? rawDigest.replace(/^sha256:/i, "") : undefined,
  };
}

const SKIP_DEV_LINE =
  /^(verification|version bump|checksums|assets|build)\b|unit tests|lint errors|apksigner|assembleRelease|assembleDebug|proguard|MIGRATION_|sha-?256.*table/i;

function sanitizeBullet(raw: string): string | null {
  if (SKIP_DEV_LINE.test(raw)) return null;
  const cleaned = raw
    .replace(/\*\*/g, "")
    .replace(/`/g, "")
    .replace(/\s*\(Phase\s+[\d.]+\)/gi, "")
    .replace(/\s*\(P\d+(?:\.\d+)?-[A-Z0-9.,\s`]+\)/gi, "")
    .replace(/\s*\b[0-9a-f]{7,40}\b/gi, "")
    .replace(/\s{2,}/g, " ")
    .replace(/\s*:\s*$/, "")
    .trim();

  if (!cleaned || cleaned.length < 12) return null;
  return cleaned;
}

function parseHighlights(body: string | null): VusicRelease["highlights"] {
  if (!body || !body.trim()) return [];
  const groups: VusicRelease["highlights"] = [];
  let currentGroup: "Added" | "Fixed" | "Notes" = "Notes";
  let items: string[] = [];

  const flush = () => {
    if (items.length > 0) {
      groups.push({ group: currentGroup, items });
      items = [];
    }
  };

  for (const rawLine of body.split(/\r?\n/)) {
    const line = rawLine.trim();
    if (!line || line.startsWith("|")) continue;
    if (/^#{1,4}\s+(checksums|assets)/i.test(line)) {
      flush();
      break;
    }
    if (/^#{1,4}\s+added/i.test(line)) {
      flush();
      currentGroup = "Added";
      continue;
    }
    if (/^#{1,4}\s+fixed/i.test(line)) {
      flush();
      currentGroup = "Fixed";
      continue;
    }
    if (/^#{1,4}\s+/.test(line)) {
      flush();
      currentGroup = "Notes";
      continue;
    }
    if (/^[-*]\s+/.test(line)) {
      const clean = sanitizeBullet(line.replace(/^[-*]\s+/, "").trim());
      if (clean && items.length < 6) {
        items.push(clean);
      }
    }
  }
  flush();
  return groups;
}

function mapRelease(release: GitHubRelease, index: number): VusicRelease {
  const arm64Apk = toAsset(release.assets.find((a) => a.name.endsWith("arm64-v8a.apk")));
  const arm64Sha = toAsset(release.assets.find((a) => a.name.endsWith("arm64-v8a.apk.sha256")));
  const x86Apk = toAsset(release.assets.find((a) => a.name.endsWith("x86_64.apk")));
  const x86Sha = toAsset(release.assets.find((a) => a.name.endsWith("x86_64.apk.sha256")));
  const bundled = FALLBACK_RELEASES.find((r) => r.tagName === release.tag_name);
  const friendly = FRIENDLY_RELEASE_NOTES[release.tag_name];
  const highlights = friendly ?? parseHighlights(release.body);

  return {
    tagName: release.tag_name,
    name: release.name || release.tag_name,
    publishedAt: release.published_at,
    htmlUrl: release.html_url,
    isLatest: index === 0,
    arm64Apk: arm64Apk ?? bundled?.arm64Apk,
    arm64Sha: arm64Sha ?? bundled?.arm64Sha,
    x86Apk: x86Apk ?? bundled?.x86Apk,
    x86Sha: x86Sha ?? bundled?.x86Sha,
    highlights:
      highlights.length > 0
        ? highlights
        : [{ group: "Notes", items: ["Bug fixes and general improvements."] }],
  };
}

export async function getReleases(): Promise<VusicRelease[]> {
  try {
    const res = await fetch("https://api.github.com/repos/vyrdez/vusic/releases?per_page=8", {
      headers: {
        Accept: "application/vnd.github+json",
        "User-Agent": "vusic-web",
      },
      next: { revalidate: 3600 },
    });

    if (!res.ok) {
      return FALLBACK_RELEASES;
    }

    const data = (await res.json()) as GitHubRelease[];
    const published = data.filter((r) => !r.draft && !r.prerelease);
    if (published.length === 0) {
      return FALLBACK_RELEASES;
    }

    return published.map(mapRelease);
  } catch {
    return FALLBACK_RELEASES;
  }
}

export async function getLatestRelease(): Promise<VusicRelease> {
  const releases = await getReleases();
  return releases[0] ?? FALLBACK_RELEASES[0];
}
