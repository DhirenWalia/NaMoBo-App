"use client";
import Link from "next/link";
import { useState } from "react";
import { LINES, sayChoices, sayHint, sayQuestion } from "@/convex/say";
import { useVoice } from "@/lib/useVoice";
import { Confetti, Tara } from "./Art";
import { Toon } from "./Toon";

type Props = { prompt: string; options: string[]; answer: string; hint: string };
/** One playable question on the home page. It runs in the browser only and saves nothing. */
export function HeroPhone({ prompt, options, answer, hint }: Props) {
  const { line, say, stop } = useVoice();
  const [tried, setTried] = useState<string[]>([]);
  const won = tried.includes(answer);
  function choose(o: string) {
    setTried([...tried, o]);
    if (o === answer) void say(tried.length ? LINES.kept : LINES.great[0]);
    else void say(LINES.almost[1], sayHint(hint));
  }
  return (
    <div className="phone hero-phone"><div className="screen">
      <Toon />
      <div className="popup">
        {won && <Confetti />}
        <div className="popup-tara"><Tara size={84} mood={won ? "joy" : "happy"} talking={line >= 0} /></div>
        {won ? <><h2 role="status">You got it!</h2><p>Your video carries on, and you’ve earned stars.</p><Link className="btn sun-btn wide" href="/try">Play the full demo</Link><button className="link" onClick={() => { stop(); setTried([]); }}>Again</button></> : <>
          <h2>{prompt}</h2>
          <button className="btn small" onClick={() => say(sayQuestion(prompt), sayChoices(options))}>🔊 Hear Tara</button>
          <p className="status" role="status">{tried.length ? `Almost! ${hint}` : "Tap your answer"}</p>
          <div className="options grid">{options.map((o) => <button key={o} className={`option${tried.includes(o) ? " wrong" : ""}`} disabled={tried.includes(o)} onClick={() => choose(o)}>{o}</button>)}</div>
        </>}
      </div>
    </div></div>
  );
}
