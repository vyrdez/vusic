import type { Metadata, Viewport } from "next";
import { Bricolage_Grotesque, DM_Sans, JetBrains_Mono } from "next/font/google";
import { DynamicThemeProvider } from "@/components/DynamicThemeProvider";
import { Footer } from "@/components/Footer";
import { Navbar } from "@/components/Navbar";
import { PageTransition } from "@/components/PageTransition";
import { SmoothScroll } from "@/components/SmoothScroll";
import { SITE_URL } from "@/data/vusic";
import { getLatestRelease } from "@/lib/github";
import "./globals.css";

const bricolage = Bricolage_Grotesque({
  subsets: ["latin"],
  weight: ["500", "600", "700"],
  variable: "--font-display",
  display: "swap",
});

const dmSans = DM_Sans({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  variable: "--font-sans",
  display: "swap",
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin"],
  weight: ["400", "500"],
  variable: "--font-mono",
  display: "swap",
});

export const viewport: Viewport = {
  themeColor: "#09090b",
  width: "device-width",
  initialScale: 1,
  viewportFit: "cover",
};

export const metadata: Metadata = {
  metadataBase: new URL(SITE_URL),
  title: {
    default: "Vusic — Personal Android Music Player",
    template: "%s — Vusic",
  },
  description:
    "Open-source Android music player for Navidrome, OpenSubsonic, Jellyfin, read-only Google Drive libraries, and local device files. Artwork-tinted dynamic themes, 9-provider synced lyrics, offline caching, and Android Auto.",
  applicationName: "Vusic",
  authors: [{ name: "vyrdez", url: "https://github.com/vyrdez" }],
  keywords: [
    "Vusic",
    "Android music player",
    "Navidrome",
    "OpenSubsonic",
    "Jellyfin",
    "Google Drive music player",
    "Jetpack Compose",
    "synced lyrics",
    "open source",
    "GPL-3.0",
  ],
  alternates: {
    canonical: "/",
  },
  openGraph: {
    type: "website",
    url: SITE_URL,
    siteName: "Vusic",
    title: "Vusic — Personal Android Music Player",
    description:
      "Stream and cache music from Navidrome, OpenSubsonic, Jellyfin, Google Drive (read-only), and local files with artwork-tinted Material 3 dynamic themes and synced lyrics.",
    locale: "en_US",
  },
  twitter: {
    card: "summary_large_image",
    title: "Vusic — Personal Android Music Player",
    description:
      "Open-source Android player for Navidrome, OpenSubsonic, Jellyfin, Google Drive, and local device files.",
  },
  verification: process.env.NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION
    ? { google: process.env.NEXT_PUBLIC_GOOGLE_SITE_VERIFICATION }
    : undefined,
};

export default async function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  const latest = await getLatestRelease();

  return (
    <html
      lang="en"
      className={`${bricolage.variable} ${dmSans.variable} ${jetbrainsMono.variable}`}
    >
      <body className="min-h-dvh bg-[#09090b] text-[#f4f4f6] antialiased">
        <DynamicThemeProvider>
          <SmoothScroll />
          <a href="#main-content" className="skip-link">
            Skip to content
          </a>
          <Navbar latestVersion={latest.tagName} downloadUrl={latest.arm64Apk?.url} />
          <main id="main-content" className="min-h-[calc(100dvh-160px)]">
            <PageTransition>{children}</PageTransition>
          </main>
          <Footer latestVersion={latest.tagName} />
        </DynamicThemeProvider>
      </body>
    </html>
  );
}
