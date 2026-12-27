"use client";

import {
  createContext,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from "react";
import { SHOWCASE_TRACKS, type PlayerBgStyle, type ShowcaseTrack } from "@/data/tracks";

interface DynamicThemeContextValue {
  activeTrack: ShowcaseTrack;
  activeTrackId: string;
  setActiveTrackId: (id: string) => void;
  nextTrack: () => void;
  prevTrack: () => void;
  bgStyle: PlayerBgStyle;
  setBgStyle: (style: PlayerBgStyle) => void;
}

const DynamicThemeContext = createContext<DynamicThemeContextValue | null>(null);

export function DynamicThemeProvider({ children }: { children: ReactNode }) {
  const [activeTrackId, setActiveTrackId] = useState<string>(SHOWCASE_TRACKS[0].id);
  const [bgStyle, setBgStyle] = useState<PlayerBgStyle>("blur");

  const activeTrack = useMemo(
    () => SHOWCASE_TRACKS.find((t) => t.id === activeTrackId) ?? SHOWCASE_TRACKS[0],
    [activeTrackId],
  );

  useEffect(() => {
    const root = document.documentElement;
    root.style.setProperty("--player-accent", activeTrack.theme.accent);
    root.style.setProperty("--player-accent-soft", activeTrack.theme.accentSoft);
    root.style.setProperty("--player-accent-glow", activeTrack.theme.accentGlow);
    root.style.setProperty("--player-surface", activeTrack.theme.accentSurface);
    root.style.setProperty("--player-deep", activeTrack.theme.accentDeep);
    root.style.setProperty("--player-accent-on", activeTrack.theme.accentOn);
  }, [activeTrack]);

  const value = useMemo<DynamicThemeContextValue>(() => {
    const idx = SHOWCASE_TRACKS.findIndex((t) => t.id === activeTrack.id);
    return {
      activeTrack,
      activeTrackId: activeTrack.id,
      setActiveTrackId,
      nextTrack: () => {
        const next = SHOWCASE_TRACKS[(idx + 1) % SHOWCASE_TRACKS.length];
        setActiveTrackId(next.id);
      },
      prevTrack: () => {
        const prev = SHOWCASE_TRACKS[(idx - 1 + SHOWCASE_TRACKS.length) % SHOWCASE_TRACKS.length];
        setActiveTrackId(prev.id);
      },
      bgStyle,
      setBgStyle,
    };
  }, [activeTrack, bgStyle]);

  return (
    <DynamicThemeContext.Provider value={value}>
      {children}
    </DynamicThemeContext.Provider>
  );
}

export function useDynamicTheme() {
  const ctx = useContext(DynamicThemeContext);
  if (!ctx) {
    throw new Error("useDynamicTheme must be used inside DynamicThemeProvider");
  }
  return ctx;
}
