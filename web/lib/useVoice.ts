"use client";
import { useCallback, useEffect, useRef, useState } from "react";
import { clipId } from "@/convex/say";

export const clipUrl = (text: string) => `/voice/${clipId(text)}.mp3`;

/** Backup only: the browser's own voice, used if a recording can't be loaded. */
function browserVoice(text: string): Promise<boolean> {
  const synth = window.speechSynthesis;
  const voice = synth?.getVoices().find((v) => v.lang.startsWith("en"));
  if (!synth || !voice) return Promise.resolve(false);
  return new Promise((done) => {
    const u = new SpeechSynthesisUtterance(text);
    u.voice = voice; u.lang = voice.lang; u.rate = 0.9; u.pitch = 1.1;
    const t = setTimeout(() => { synth.cancel(); done(false); }, 2500 + text.length * 130);
    u.onend = () => { clearTimeout(t); done(true); };
    u.onerror = () => { clearTimeout(t); done(false); };
    synth.speak(u);
  });
}

/** Plays Tara's recorded lines one after another. `line` is the index being spoken, or -1. */
export function useVoice() {
  const [line, setLine] = useState(-1);
  const [failed, setFailed] = useState(false);
  const audio = useRef<HTMLAudioElement | null>(null);
  const run = useRef(0);

  const stop = useCallback(() => {
    run.current++;
    audio.current?.pause();
    if (typeof window !== "undefined") window.speechSynthesis?.cancel();
    setLine(-1);
  }, []);

  const say = useCallback(async (...texts: string[]) => {
    stop();
    const me = run.current;
    const el = (audio.current ??= new Audio());
    // Fetch the next lines early, so there's no gap between them.
    for (const t of texts.slice(1)) void fetch(clipUrl(t)).catch(() => {});
    for (let i = 0; i < texts.length; i++) {
      setLine(i);
      const played = await new Promise<boolean>((done) => {
        // If loading stalls, move on. Once playing, allow the clip's full length.
        let t = setTimeout(() => finish(false), 4000);
        const finish = (ok: boolean) => { clearTimeout(t); el.onended = el.onerror = el.onplaying = el.onpause = null; done(ok); };
        el.onplaying = () => { clearTimeout(t); t = setTimeout(() => finish(true), ((el.duration || 8) + 2) * 1000); };
        el.onended = () => finish(true);
        el.onerror = () => finish(false);
        el.onpause = () => { if (run.current !== me) finish(true); };
        el.src = clipUrl(texts[i]);
        el.play().catch(() => finish(false));
      });
      if (run.current !== me) return;
      if (!played) {
        el.pause();
        const ok = await browserVoice(texts[i]);
        if (run.current !== me) return;
        setFailed(!ok);
        if (!ok) break;
      } else setFailed(false);
    }
    if (run.current === me) setLine(-1);
  }, [stop]);

  useEffect(() => stop, [stop]);
  return { line, failed, say, stop };
}
