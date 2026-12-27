"use client";

import { MotionConfig } from "motion/react";
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useRef,
  useState,
  type ReactNode,
} from "react";
import { SHOWCASE_TRACKS, type ShowcaseTrack } from "@/data/tracks";

const STORAGE_KEY = "vusic-playground-state-v1";

interface PersistedState {
  activeTrackId: string;
  tab: "song" | "lyrics";
  playing: boolean;
  elapsedByTrack: Record<string, number>;
  favorites: Record<string, boolean>;
  saved: Record<string, boolean>;
  downloaded: Record<string, boolean>;
  shuffleOn: boolean;
  repeatOn: boolean;
}

const DEFAULT_ELAPSED: Record<string, number> = Object.fromEntries(
  SHOWCASE_TRACKS.map((t) => [t.id, t.initialTimeSec]),
);

const DEFAULT_STATE: PersistedState = {
  activeTrackId: SHOWCASE_TRACKS[0].id,
  tab: "song",
  playing: true,
  elapsedByTrack: DEFAULT_ELAPSED,
  favorites: { "pine-and-static": true },
  saved: {},
  downloaded: { "pine-and-static": true },
  shuffleOn: false,
  repeatOn: false,
};

interface DynamicThemeContextValue {
  activeTrack: ShowcaseTrack;
  activeTrackId: string;
  setActiveTrackId: (id: string) => void;
  nextTrack: () => void;
  prevTrack: () => void;
  tab: "song" | "lyrics";
  setTab: (tab: "song" | "lyrics") => void;
  playing: boolean;
  setPlaying: (value: boolean | ((prev: boolean) => boolean)) => void;
  elapsed: number;
  setElapsed: (sec: number) => void;
  favorites: Record<string, boolean>;
  toggleFavorite: (id: string) => void;
  saved: Record<string, boolean>;
  toggleSaved: (id: string) => void;
  downloaded: Record<string, boolean>;
  toggleDownloaded: (id: string) => void;
  shuffleOn: boolean;
  toggleShuffle: () => void;
  repeatOn: boolean;
  toggleRepeat: () => void;
  setPlaygroundInView: (visible: boolean) => void;
}

const DynamicThemeContext = createContext<DynamicThemeContextValue | null>(null);

export function DynamicThemeProvider({ children }: { children: ReactNode }) {
  const [state, setState] = useState<PersistedState>(DEFAULT_STATE);
  const [hydrated, setHydrated] = useState(false);
  const [tabVisible, setTabVisible] = useState(true);
  const [playgroundInView, setPlaygroundInView] = useState(true);
  const lastTickRef = useRef<number>(Date.now());

  // Restore saved state once after mount so SSR HTML stays 100% deterministic
  useEffect(() => {
    try {
      const raw = window.sessionStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw) as Partial<PersistedState>;
        const validTrack = SHOWCASE_TRACKS.some((t) => t.id === parsed.activeTrackId);
        setState((prev) => ({
          activeTrackId: validTrack && parsed.activeTrackId ? parsed.activeTrackId : prev.activeTrackId,
          tab: parsed.tab === "lyrics" ? "lyrics" : "song",
          playing: typeof parsed.playing === "boolean" ? parsed.playing : prev.playing,
          elapsedByTrack: { ...DEFAULT_ELAPSED, ...(parsed.elapsedByTrack ?? {}) },
          favorites: parsed.favorites ?? prev.favorites,
          saved: parsed.saved ?? prev.saved,
          downloaded: parsed.downloaded ?? prev.downloaded,
          shuffleOn: typeof parsed.shuffleOn === "boolean" ? parsed.shuffleOn : prev.shuffleOn,
          repeatOn: typeof parsed.repeatOn === "boolean" ? parsed.repeatOn : prev.repeatOn,
        }));
      }
    } catch {
      // Ignore storage errors
    }
    setHydrated(true);
  }, []);

  // Persist every state change to sessionStorage
  useEffect(() => {
    if (!hydrated) return;
    try {
      window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch {
      // Ignore quota errors
    }
  }, [state, hydrated]);

  // Pause accurately when browser tab is hidden; resume cleanly where left off
  useEffect(() => {
    const onVisibility = () => {
      const visible = document.visibilityState === "visible";
      setTabVisible(visible);
      if (visible) {
        lastTickRef.current = Date.now();
      }
    };
    onVisibility();
    document.addEventListener("visibilitychange", onVisibility);
    return () => document.removeEventListener("visibilitychange", onVisibility);
  }, []);

  const activeTrack = useMemo(
    () => SHOWCASE_TRACKS.find((t) => t.id === state.activeTrackId) ?? SHOWCASE_TRACKS[0],
    [state.activeTrackId],
  );

  // Sync dynamic theme CSS variables on <html>
  useEffect(() => {
    const root = document.documentElement;
    root.style.setProperty("--player-accent", activeTrack.theme.accent);
    root.style.setProperty("--player-accent-soft", activeTrack.theme.accentSoft);
    root.style.setProperty("--player-accent-glow", activeTrack.theme.accentGlow);
    root.style.setProperty("--player-surface", activeTrack.theme.accentSurface);
    root.style.setProperty("--player-deep", activeTrack.theme.accentDeep);
    root.style.setProperty("--player-accent-on", activeTrack.theme.accentOn);
  }, [activeTrack]);

  // Exact monotonic playback ticker — pauses when hidden or scrolled off-screen
  useEffect(() => {
    if (!hydrated || !state.playing || !tabVisible || !playgroundInView) return;
    lastTickRef.current = Date.now();
    const id = window.setInterval(() => {
      const now = Date.now();
      const delta = Math.max(0, Math.floor((now - lastTickRef.current) / 1000));
      if (delta === 0) return;
      lastTickRef.current = now;
      setState((prev) => {
        const track = SHOWCASE_TRACKS.find((t) => t.id === prev.activeTrackId) ?? SHOWCASE_TRACKS[0];
        const current = prev.elapsedByTrack[track.id] ?? track.initialTimeSec;
        const next = current + delta;
        if (next >= track.durationSec) {
          if (prev.repeatOn) {
            return {
              ...prev,
              elapsedByTrack: { ...prev.elapsedByTrack, [track.id]: 0 },
            };
          }
          const idx = SHOWCASE_TRACKS.findIndex((t) => t.id === track.id);
          const nextTrackObj = SHOWCASE_TRACKS[(idx + 1) % SHOWCASE_TRACKS.length];
          return {
            ...prev,
            activeTrackId: nextTrackObj.id,
            elapsedByTrack: {
              ...prev.elapsedByTrack,
              [track.id]: 0,
            },
          };
        }
        return {
          ...prev,
          elapsedByTrack: { ...prev.elapsedByTrack, [track.id]: next },
        };
      });
    }, 500);
    return () => window.clearInterval(id);
  }, [hydrated, state.playing, tabVisible, playgroundInView]);

  const setActiveTrackId = useCallback((id: string) => {
    setState((prev) => ({ ...prev, activeTrackId: id }));
  }, []);

  const nextTrack = useCallback(() => {
    setState((prev) => {
      const idx = SHOWCASE_TRACKS.findIndex((t) => t.id === prev.activeTrackId);
      const next = SHOWCASE_TRACKS[(idx + 1) % SHOWCASE_TRACKS.length];
      return { ...prev, activeTrackId: next.id };
    });
  }, []);

  const prevTrack = useCallback(() => {
    setState((prev) => {
      const idx = SHOWCASE_TRACKS.findIndex((t) => t.id === prev.activeTrackId);
      const prevT = SHOWCASE_TRACKS[(idx - 1 + SHOWCASE_TRACKS.length) % SHOWCASE_TRACKS.length];
      return { ...prev, activeTrackId: prevT.id };
    });
  }, []);

  const setTab = useCallback((tab: "song" | "lyrics") => {
    setState((prev) => ({ ...prev, tab }));
  }, []);

  const setPlaying = useCallback((value: boolean | ((prev: boolean) => boolean)) => {
    setState((prev) => ({
      ...prev,
      playing: typeof value === "function" ? value(prev.playing) : value,
    }));
  }, []);

  const setElapsed = useCallback((sec: number) => {
    setState((prev) => {
      const track = SHOWCASE_TRACKS.find((t) => t.id === prev.activeTrackId) ?? SHOWCASE_TRACKS[0];
      const clamped = Math.max(0, Math.min(track.durationSec, Math.floor(sec)));
      return {
        ...prev,
        elapsedByTrack: { ...prev.elapsedByTrack, [track.id]: clamped },
      };
    });
  }, []);

  const toggleFavorite = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      favorites: { ...prev.favorites, [id]: !prev.favorites[id] },
    }));
  }, []);

  const toggleSaved = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      saved: { ...prev.saved, [id]: !prev.saved[id] },
    }));
  }, []);

  const toggleDownloaded = useCallback((id: string) => {
    setState((prev) => ({
      ...prev,
      downloaded: { ...prev.downloaded, [id]: !prev.downloaded[id] },
    }));
  }, []);

  const toggleShuffle = useCallback(() => {
    setState((prev) => ({ ...prev, shuffleOn: !prev.shuffleOn }));
  }, []);

  const toggleRepeat = useCallback(() => {
    setState((prev) => ({ ...prev, repeatOn: !prev.repeatOn }));
  }, []);

  const elapsed = state.elapsedByTrack[activeTrack.id] ?? activeTrack.initialTimeSec;

  const value = useMemo<DynamicThemeContextValue>(
    () => ({
      activeTrack,
      activeTrackId: activeTrack.id,
      setActiveTrackId,
      nextTrack,
      prevTrack,
      tab: state.tab,
      setTab,
      playing: state.playing,
      setPlaying,
      elapsed,
      setElapsed,
      favorites: state.favorites,
      toggleFavorite,
      saved: state.saved,
      toggleSaved,
      downloaded: state.downloaded,
      toggleDownloaded,
      shuffleOn: state.shuffleOn,
      toggleShuffle,
      repeatOn: state.repeatOn,
      toggleRepeat,
      setPlaygroundInView,
    }),
    [
      activeTrack,
      setActiveTrackId,
      nextTrack,
      prevTrack,
      state.tab,
      setTab,
      state.playing,
      setPlaying,
      elapsed,
      setElapsed,
      state.favorites,
      toggleFavorite,
      state.saved,
      toggleSaved,
      state.downloaded,
      toggleDownloaded,
      state.shuffleOn,
      toggleShuffle,
      state.repeatOn,
      toggleRepeat,
    ],
  );

  return (
    <MotionConfig reducedMotion="user">
      <DynamicThemeContext.Provider value={value}>
        {children}
      </DynamicThemeContext.Provider>
    </MotionConfig>
  );
}

export function useDynamicTheme() {
  const ctx = useContext(DynamicThemeContext);
  if (!ctx) {
    throw new Error("useDynamicTheme must be used inside DynamicThemeProvider");
  }
  return ctx;
}
