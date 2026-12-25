"use client";
import { useCallback, useSyncExternalStore } from "react";

export type LocalFamily = { key: string; demo: boolean; names: Record<number, string> };
const KEY = "namobo.family";
const EVENT = "namobo-family";

export function newSecret(): string {
  return [...crypto.getRandomValues(new Uint8Array(32))].map((b) => b.toString(16).padStart(2, "0")).join("");
}
export function newPairCode(): string {
  const abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"; // 32 letters, so % adds no bias
  return [...crypto.getRandomValues(new Uint8Array(8))].map((b) => abc[b % 32]).join("");
}
function subscribe(cb: () => void) {
  window.addEventListener(EVENT, cb);
  window.addEventListener("storage", cb);
  return () => { window.removeEventListener(EVENT, cb); window.removeEventListener("storage", cb); };
}
export function saveFamily(f: LocalFamily | null) {
  if (f) localStorage.setItem(KEY, JSON.stringify(f));
  else localStorage.removeItem(KEY);
  window.dispatchEvent(new Event(EVENT));
}
/** undefined while loading, null when this browser has no family. Nicknames live only here. */
export function useFamily(): LocalFamily | null | undefined {
  const raw = useSyncExternalStore(subscribe, () => localStorage.getItem(KEY) ?? "", () => undefined);
  if (raw === undefined) return undefined;
  if (!raw) return null;
  try { return JSON.parse(raw) as LocalFamily; } catch { return null; }
}
export function useChildName() {
  const fam = useFamily();
  return useCallback((slot: number) => fam?.names[slot] || `Child ${slot}`, [fam]);
}
