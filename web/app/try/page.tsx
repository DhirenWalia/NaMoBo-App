"use client";
import { useMutation, useQuery } from "convex/react";
import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { Stars, Tara } from "@/components/Art";
import { Break } from "@/components/Break";
import { Kolam } from "@/components/Kolam";
import { Toon } from "@/components/Toon";
import { api } from "@/convex/_generated/api";
import { LINES } from "@/convex/say";
import { useVoice } from "@/lib/useVoice";
import { newSecret, saveFamily, useFamily } from "@/lib/family";

const WATCH_SECONDS = 8;
type Screen = "home" | "video" | "break" | "blocked";
export default function Try() {
  const family = useFamily();
  const create = useMutation(api.families.create);
  const [key, setKey] = useState<string | null>(null);
  const phone = useRef<HTMLDivElement>(null);
  const { line, say, stop } = useVoice();
  const [screen, setScreen] = useState<Screen>("home");
  const [left, setLeft] = useState(WATCH_SECONDS);
  const [did, setDid] = useState({ break: false, blocked: false });
  const [round, setRound] = useState(0);
  const [error, setError] = useState(false);
  const [busy, setBusy] = useState(false);
  const home = useQuery(api.families.home, key ? { familyKey: key } : "skip");
  const child = home?.children[0];

  useEffect(() => {
    if (screen !== "video") return;
    if (left <= 0) { setRound((r) => r + 1); setScreen("break"); return; }
    const id = setTimeout(() => setLeft(left - 1), 1000);
    return () => clearTimeout(id);
  }, [screen, left]);

  async function begin() {
    setBusy(true); setError(false);
    void say(LINES.hello); // Runs inside the tap, which also lets the browser play sound later.
    const k = newSecret();
    try {
      await create({ familyKey: k, pin: "1234", demo: true, children: [{ classLevel: 2 }, { classLevel: 4 }] });
      // Never replace a real family that's saved in this browser.
      if (!family || family.demo) saveFamily({ key: k, demo: true, names: { 1: "Asha", 2: "Kabir" } });
      setKey(k);
      // On a small screen the phone sits below the text.
      phone.current?.scrollIntoView({ behavior: "smooth", block: "nearest" });
    } catch { setError(true); }
    setBusy(false);
  }
  const both = did.break && did.blocked;
  const keepsReal = family && !family.demo;

  return (
    <main className="page try">
      <div className="try-text">
        <Link href="/">← Back</Link>
        <h1>Hold the phone like a child would</h1>
        {!key ? <>
          <p>This is a pretend phone with a real NaMoBo break inside it. Turn your sound on first.</p>
          <button className="btn sun-btn" disabled={busy || family === undefined} onClick={begin}>Start the demo</button>
          {error && <p className="error" role="alert">The trial couldn’t start. Check your connection and try again.</p>}
        </> : <>
          <ul className="todo">
            <li className={did.break ? "done" : ""}>Open Toon Time and watch until the break appears</li>
            <li className={did.blocked ? "done" : ""}>Try to open Shop Fast</li>
          </ul>
          {both && !keepsReal && <div className="card"><h3>Now see what the parent sees</h3><p>It opens with a sample week. The demo PIN is <b>1234</b>.</p><Link className="btn primary" href="/parent">Open the parent page</Link></div>}
          {both && keepsReal && <p>That’s the whole loop. Your own family’s data wasn’t touched.</p>}
          <p className="muted">On a real phone, the Android app does this over the child’s actual apps. <Link href="/#app">Get the app</Link></p>
        </>}
      </div>
      <div className="phone" ref={phone}>
        <div className="screen">
          {screen === "home" && <div className="phone-home">
            <div className="kid-bar"><span>{key ? "Hi! What shall we do?" : "NaMoBo"}</span>{child && <Stars n={child.stars} />}</div>
            {child && <Kolam stars={child.stars} size={170} />}
            <Tara size={child ? 100 : 150} talking={line >= 0} />
            <div className="apps">
              <button disabled={!child} onClick={() => { stop(); setLeft(WATCH_SECONDS); setScreen("video"); }}><span className="ico fun">▶</span>Toon Time</button>
              <button disabled={!child} onClick={() => { stop(); setLeft(WATCH_SECONDS); setScreen("break"); setRound(round + 1); }}><span className="ico learn-i">Aa</span>Story Books</button>
              <button disabled={!child} onClick={() => { setDid((d) => ({ ...d, blocked: true })); void say(LINES.blocked); setScreen("blocked"); }}><span className="ico no">₹</span>Shop Fast</button>
            </div>
          </div>}
          {screen === "video" && <Toon progress={(WATCH_SECONDS - left) / WATCH_SECONDS} />}
          {screen === "break" && child && <Break key={round} familyKey={key!} childId={child.id} total={child.stars} doneLabel={left > 0 ? "Go home" : "Back to my video"} onDone={() => { if (left <= 0) setDid((d) => ({ ...d, break: true })); setScreen("home"); }} />}
          {screen === "blocked" && <div className="break center"><Tara size={130} mood="think" talking={line >= 0} /><h2 role="status">Not in Kid Mode</h2><p>This app isn’t on your list. Pick another one!</p><button className="btn primary wide" onClick={() => { stop(); setScreen("home"); }}>Go home</button></div>}
        </div>
      </div>
    </main>
  );
}
