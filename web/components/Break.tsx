"use client";
import { useMutation } from "convex/react";
import { useCallback, useEffect, useRef, useState } from "react";
import { api } from "@/convex/_generated/api";
import type { Id } from "@/convex/_generated/dataModel";
import { LINES, sayAnswer, sayChoices, sayHint, sayQuestion } from "@/convex/say";
import { useVoice } from "@/lib/useVoice";
import { Confetti, Stars, Tara } from "./Art";
import { Kolam, petalsLeft } from "./Kolam";

type Q = { id: Id<"breaks">; subject: string; prompt: string; options: string[]; tried: string[] };
type Result = { correct: boolean; stars: number; answer: string; hint: string; firstTry: boolean };

const SUBJECT: Record<string, string> = { MATHS: "Maths", ENGLISH: "English", EVS: "EVS" };
const any = (xs: readonly string[]) => xs[Math.floor(Math.random() * xs.length)];

export function Break({ familyKey, childId, total, doneLabel, onDone }: { familyKey: string; childId: Id<"children">; total: number; doneLabel: string; onDone: () => void }) {
  const start = useMutation(api.play.start);
  const send = useMutation(api.play.answer);
  const { line, failed, say, stop } = useVoice();
  const [q, setQ] = useState<Q | null>(null);
  const [tried, setTried] = useState<string[]>([]);
  const [hint, setHint] = useState<string | null>(null);
  const [result, setResult] = useState<Result | null>(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState(false);
  const loaded = useRef(false);

  const readAll = useCallback((x: Q) => say(sayQuestion(x.prompt), sayChoices(x.options)), [say]);
  const load = useCallback(async () => {
    setError(false);
    try {
      const x = await start({ familyKey, childId });
      setQ(x); setTried(x.tried); void readAll(x);
    } catch { setError(true); }
  }, [start, familyKey, childId, readAll]);
  useEffect(() => { if (!loaded.current) { loaded.current = true; void load(); } }, [load]);

  async function choose(choice: string) {
    if (!q || busy) return;
    stop(); setBusy(true); setError(false);
    try {
      const r = await send({ familyKey, breakId: q.id, choice });
      if (r.done) {
        setResult(r);
        void (r.firstTry ? say(any(LINES.great)) : r.correct ? say(LINES.kept) : say(LINES.learn, sayAnswer(r.answer), sayHint(r.hint)));
      } else {
        setTried((x) => [...x, choice]);
        if (r.hint) setHint(r.hint);
        void (r.hint ? say(LINES.almost[1], sayHint(r.hint)) : say(LINES.almost[0]));
      }
    } catch { setError(true); } finally { setBusy(false); }
  }

  if (!q) return <div className="break center">{error ? <><p role="alert">That didn’t work. Try once more.</p><button className="btn" onClick={load}>Try again</button></> : <Tara mood="think" />}</div>;

  if (result) return (
    <div className="break center result">
      {result.correct && <Confetti />}
      <Tara size={result.correct ? 130 : 100} mood={result.correct ? "joy" : "think"} talking={line >= 0} />
      <h2 role="status">{result.correct ? "Great job!" : "Good try! Let’s learn it"}</h2>
      {result.correct ? <p>{result.firstTry ? "Right on the first try!" : "You kept trying. Well done!"}</p> : (
        <div className="card learn">
          <small>Correct answer</small><strong>{result.answer}</strong>
          <small className="accent">Easy way to remember</small><p>{result.hint}</p>
        </div>
      )}
      <div className="earned"><Kolam stars={total} size={110} /><div><Stars n={result.stars} plus /><p className="muted">{petalsLeft(total)}</p></div></div>
      <button className="btn primary wide" autoFocus onClick={() => { stop(); onDone(); }}>{doneLabel}</button>
    </div>
  );

  const locked = line === 0 && tried.length === 0;
  const short = q.options.every((o) => o.length <= 6);
  return (
    <div className={`break ${q.subject.toLowerCase()}`}>
      <div className="break-top"><span className="pill">{SUBJECT[q.subject]}</span><Tara size={72} mood="think" talking={line >= 0} /></div>
      <div className="card question">
        <h2>{q.prompt}</h2>
        <button className="btn" onClick={() => readAll(q)}>🔊 Listen</button>
      </div>
      <p className="status" role="status">{error ? "That didn’t work. Try once more." : tried.length ? "Almost! Try again." : locked ? "🔊 Listen to the question…" : failed ? "No sound right now. Read it together!" : "Tap your answer"}</p>
      {hint && <p className="hint"><b>Hint:</b> {hint}</p>}
      <div className={short ? "options grid" : "options"}>
        {q.options.map((o) => (
          <button key={o} className={`option${tried.includes(o) ? " wrong" : ""}`} disabled={locked || busy || tried.includes(o)} onClick={() => choose(o)}>
            {o}{tried.includes(o) && <span aria-label="tried"> ✕</span>}
          </button>
        ))}
      </div>
    </div>
  );
}
