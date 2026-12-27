"use client";

const STORAGE_KEY = "vusic-route-scroll-v2";
const memoryMap = new Map<string, number>();
let hydrated = false;
let restoring = false;

function hydrate() {
  if (hydrated || typeof window === "undefined") return;
  hydrated = true;
  try {
    const raw = window.sessionStorage.getItem(STORAGE_KEY);
    if (!raw) return;
    const obj = JSON.parse(raw) as Record<string, number>;
    for (const [k, v] of Object.entries(obj)) {
      if (typeof v === "number" && Number.isFinite(v) && v >= 0) {
        memoryMap.set(k, Math.round(v));
      }
    }
  } catch {
    // Ignore storage access errors
  }
}

function flush() {
  if (typeof window === "undefined") return;
  try {
    const obj: Record<string, number> = {};
    memoryMap.forEach((v, k) => {
      obj[k] = v;
    });
    window.sessionStorage.setItem(STORAGE_KEY, JSON.stringify(obj));
  } catch {
    // Ignore quota errors
  }
}

export function isRestoringScroll(): boolean {
  return restoring;
}

export function setRestoringScroll(value: boolean) {
  restoring = value;
}

export function saveRouteScroll(pathname: string, value?: number) {
  if (typeof window === "undefined") return;
  hydrate();
  const y = Math.max(0, Math.round(typeof value === "number" ? value : window.scrollY));
  memoryMap.set(pathname, y);
  flush();
}

export function readRouteScroll(pathname: string): number {
  if (typeof window === "undefined") return 0;
  hydrate();
  return memoryMap.get(pathname) ?? 0;
}
