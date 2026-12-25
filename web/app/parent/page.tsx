"use client";
import { useMutation, useQuery } from "convex/react";
import type { FunctionReturnType } from "convex/server";
import Link from "next/link";
import { useEffect, useState } from "react";
import { AVATAR, Stars } from "@/components/Art";
import { Kolam } from "@/components/Kolam";
import { api } from "@/convex/_generated/api";
import { SUBJECT_NAMES, TOPICS } from "@/convex/plan";
import { APK_URL } from "@/lib/links";
import { newPairCode, newSecret, saveFamily, useChildName, useFamily } from "@/lib/family";

type Overview = FunctionReturnType<typeof api.parent.overview>;
type Child = Overview["children"][number];
const NAME = SUBJECT_NAMES;
const SUBJECT_IDS = Object.keys(NAME) as (keyof typeof NAME)[];

function Gate({ familyKey, demo, onOpen }: { familyKey: string; demo: boolean; onOpen: (t: string) => void }) {
  const unlock = useMutation(api.families.unlock);
  const [pin, setPin] = useState("");
  const [msg, setMsg] = useState("");
  const [busy, setBusy] = useState(false);
  async function submit(e: React.FormEvent) {
    e.preventDefault(); setBusy(true); setMsg("");
    const parentToken = newSecret();
    try {
      const r = await unlock({ familyKey, pin, parentToken });
      if (r.ok) return onOpen(parentToken);
      setMsg(r.waitSeconds > 0 ? `Too many tries. Wait ${r.waitSeconds} seconds.` : `That PIN isn’t right. ${r.triesLeft} ${r.triesLeft === 1 ? "try" : "tries"} left.`);
    } catch { setMsg("We couldn’t check the PIN. Check your connection."); }
    setPin(""); setBusy(false);
  }
  return <main className="page narrow"><Link href="/">← Home</Link><h1>Parents only</h1><form className="card" onSubmit={submit}><label>PIN<input autoFocus type="password" inputMode="numeric" autoComplete="off" value={pin} onChange={(e) => setPin(e.target.value.replace(/\D/g, "").slice(0, 6))} /></label>{demo && <small>Demo family: the PIN is 1234.</small>}{msg && <p className="error" role="alert">{msg}</p>}<button className="btn primary wide" disabled={busy || pin.length < 4}>Open</button></form></main>;
}

/** One plain sentence on the week, from subjects with at least 4 answers. */
function headline(week: Child["week"]) {
  if (!week.questions) return "No questions answered yet this week.";
  const r = week.bySubject.filter((s) => s.questions >= 4).map((s) => ({ n: NAME[s.subject], p: s.firstTry / s.questions })).sort((a, b) => b.p - a.p);
  if (r.length < 2) return "A few more questions will show what's going well.";
  const best = r[0], low = r[r.length - 1];
  if (best.p - low.p < 0.15) return "Doing about the same in every subject.";
  return `${best.n} is going best. ${low.n} ${low.p < 0.7 ? "needs a little help" : "is close behind"}.`;
}

function QuestionPlan({ c, token, familyKey }: { c: Child; token: string; familyKey: string }) {
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState("");
  const p = c.plan;
  const list = (step: number) => SUBJECT_IDS.filter((s) => p?.step[s] === step).map((s) => NAME[s]).join(", ");
  async function make() {
    setBusy(true); setMsg("");
    try {
      const res = await fetch("/api/plan", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ familyKey, parentToken: token, childId: c.id }) });
      const r = await res.json();
      if (!res.ok) setMsg(r.error === "WAIT" ? r.waitSeconds <= 60 ? "Please wait a minute, then try again." : `One plan a day. The next one can be made in ${Math.ceil(r.waitSeconds / 3600)} h.` : "The plan couldn’t be made. Try again later.");
      else if (r.reason === "NOT_ENOUGH_ANSWERS") setMsg("A few more answers are needed for a personal plan.");
      else if (r.source === "rules" && r.reason !== "MODEL_NOT_SET" && r.reason !== "DAILY_CAP") setMsg("The AI planner didn’t answer, so built-in rules made this one. You can try again in a minute.");
    } catch { setMsg("The plan couldn’t be made. Check your connection."); }
    setBusy(false);
  }
  return (
    <div className="coach">
      <h3>Question plan</h3>
      {p ? <><p>{p.reason}</p>
        <div className="mix" role="img" aria-label={SUBJECT_IDS.map((s) => `${NAME[s]} ${p.mix[s]}%`).join(", ")}>{SUBJECT_IDS.map((s) => <span key={s} style={{ flexGrow: p.mix[s] }}>{NAME[s]} {p.mix[s]}%</span>)}</div>
        {p.topics.length > 0 && <p><b>Practise most:</b> {p.topics.map((t) => TOPICS[t]).join(", ")}</p>}
        {list(-1) && <p><b>Easier:</b> {list(-1)}</p>}{list(1) && <p><b>Harder:</b> {list(1)}</p>}{p.short && <p><b>Length:</b> short questions</p>}
        <small>{p.source === "agent" ? "Planned by Mastra from class, age, answers and app time." : "Planned by built-in rules, without AI."} Questions are picked at random from our checked list to match. For now, only practice in the browser follows it.</small>
      </> : <p>Match questions to your child’s class, age, answers and app time.</p>}
      <div><button className="btn small" disabled={busy} onClick={make}>{busy ? "Planning…" : p ? "Plan again" : "Plan this week’s questions"}</button></div>
      {msg && <p role="status">{msg}</p>}
    </div>
  );
}

function ChildReport({ c, token, name, familyKey }: { c: Child; token: string; name: string; familyKey: string }) {
  const update = useMutation(api.parent.updateChild);
  const [busy, setBusy] = useState(false);
  const [msg, setMsg] = useState("");
  const max = Math.max(1, ...c.week.byDay.map((d) => d.questions));
  async function coach() {
    setBusy(true); setMsg("");
    try {
      const res = await fetch("/api/coach", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ parentToken: token, childId: c.id }) });
      const r = await res.json();
      if (!res.ok) setMsg(r.error === "WAIT" ? r.waitSeconds <= 60 ? "Please wait a minute, then try again." : `One note a day. The next one can be written in ${Math.ceil(r.waitSeconds / 3600)} h.` : "The note couldn’t be written. Try again later.");
      else if (r.source === "rules" && r.reason !== "MODEL_NOT_SET" && r.reason !== "DAILY_CAP") setMsg("The AI coach didn’t answer, so built-in rules wrote this one. You can try again in a minute.");
    } catch { setMsg("The note couldn’t be written. Check your connection."); }
    setBusy(false);
  }
  return (
    <section className="card child">
      <header className="child-head"><span className="avatar" aria-hidden="true">{AVATAR[c.avatar]}</span><h2>{name}</h2><Stars n={c.stars} /></header>
      <div className="finding"><Kolam stars={c.stars} size={120} /><p>{headline(c.week)}</p></div>
      <dl className="tiles">
        <div><dt>Questions this week</dt><dd>{c.week.questions}</dd></div>
        <div><dt>Right first time</dt><dd>{c.week.questions ? `${Math.round((c.week.firstTry / c.week.questions) * 100)}%` : "–"}</dd></div>
        <div><dt>Fun app minutes</dt><dd>{c.week.hasPhoneData ? c.week.funMinutes : "–"}</dd></div>
        <div><dt>Blocked app tries</dt><dd>{c.week.hasPhoneData ? c.week.blockedAttempts : "–"}</dd></div>
      </dl>
      {!c.week.hasPhoneData && <p className="muted">App minutes appear once the Android app is linked.</p>}
      <div className="two">
        <div><h3>Questions each day</h3><div className="bars" role="img" aria-label={c.week.byDay.map((d) => `${d.day}: ${d.questions}`).join(", ")}>{c.week.byDay.map((d) => <div key={d.day}><b>{d.questions}</b><i style={{ height: `${(d.questions / max) * 80}px` }} /><small>{new Date(`${d.day}T00:00:00Z`).toLocaleDateString("en-IN", { weekday: "short", timeZone: "UTC" })}</small></div>)}</div></div>
        <div><h3>Right first time, by subject</h3>{c.week.bySubject.map((s) => <div className="subject" key={s.subject}><span>{NAME[s.subject]}</span><div className="track"><i style={{ width: s.questions ? `${(s.firstTry / s.questions) * 100}%` : 0 }} /></div><span>{s.questions ? `${s.firstTry} of ${s.questions}` : "none yet"}</span></div>)}</div>
      </div>
      <div className="coach">
        <h3>Weekly note</h3>
        {c.report ? <div><p>{c.report.summary}</p><p><b>★</b> {c.report.win}</p><p><b>→</b> {c.report.tip}</p>
          <small>{c.report.source === "agent" ? "Written by the Mastra coach from weekly totals only." : "Written by built-in rules, without AI."}</small>
          {c.report.focusSubject && c.report.focusSubject !== c.focusSubject && <div><button className="btn small" onClick={() => update({ parentToken: token, childId: c.id, focusSubject: c.report!.focusSubject })}>Give more {NAME[c.report.focusSubject]} questions</button></div>}
        </div> : <p>Get a short note on what went well and what to practise.</p>}
        <button className="btn small" disabled={busy} onClick={coach}>{busy ? "Writing…" : c.report ? "Write a new note" : "Write this week’s note"}</button>
        {msg && <p role="status">{msg}</p>}
      </div>
      <QuestionPlan c={c} token={token} familyKey={familyKey} />
      <div className="row settings">
        <label>Class<select value={c.classLevel} onChange={(e) => update({ parentToken: token, childId: c.id, classLevel: Number(e.target.value) })}>{[1, 2, 3, 4, 5].map((n) => <option key={n}>{n}</option>)}</select></label>
        <label>Age<select value={c.age ?? ""} onChange={(e) => update({ parentToken: token, childId: c.id, age: e.target.value ? Number(e.target.value) : null })}><option value="">Not set</option>{[4, 5, 6, 7, 8, 9, 10, 11, 12, 13].map((n) => <option key={n}>{n}</option>)}</select></label>
        <label>Practise more<select value={c.focusSubject ?? ""} onChange={(e) => update({ parentToken: token, childId: c.id, focusSubject: (e.target.value || null) as Child["focusSubject"] })}><option value="">Even mix</option>{Object.entries(NAME).map(([k, v]) => <option key={k} value={k}>{v}</option>)}</select></label>
      </div>
    </section>
  );
}

function Dashboard({ token, familyKey, onClose }: { token: string; familyKey: string; onClose: () => void }) {
  const data = useQuery(api.parent.overview, { parentToken: token });
  const setGap = useMutation(api.parent.setGap);
  const makeCode = useMutation(api.parent.createPairCode);
  const unpair = useMutation(api.parent.unpair);
  const lock = useMutation(api.parent.lock);
  const wipe = useMutation(api.parent.deleteEverything);
  const name = useChildName();
  const [code, setCode] = useState("");
  const [confirming, setConfirming] = useState(false);
  if (!data) return <main className="page"><p>Loading…</p></main>;
  return (
    <main className="page">
      <header className="bar"><Link href="/">← Home</Link><button className="btn small" onClick={() => { onClose(); void lock({ parentToken: token }); }}>Lock</button></header>
      <h1>This week</h1>
      {data.demo && <p className="note">Demo family with a sample week. It’s deleted after two days.</p>}
      {data.children.map((c) => <ChildReport key={c.id} c={c} token={token} familyKey={familyKey} name={name(c.slot)} />)}
      <section className="card">
        <h2>Your child’s phone</h2>
        <p>{APK_URL ? <a href={APK_URL}>Download the Android app</a> : "The Android app is coming soon. You’ll link it here"}{APK_URL ? ", then link it with a code." : "."} Until then, your child can <Link href="/play">practise in this browser</Link>.</p>
        <label className="inline">Show a break after <select value={data.gapMinutes} onChange={(e) => setGap({ parentToken: token, minutes: Number(e.target.value) })}>{[5, 10, 15, 20, 30].map((m) => <option key={m} value={m}>{m} minutes</option>)}</select> of fun apps</label>
        {data.devices.map((d) => <p key={d.id}>Linked phone, last seen {new Date(d.lastSeenAt).toLocaleString("en-IN")} <button className="btn small" onClick={() => unpair({ parentToken: token, deviceId: d.id })}>Unlink</button></p>)}
        <button className="btn small" onClick={async () => { const c = newPairCode(); await makeCode({ parentToken: token, code: c }); setCode(c); }}>Link a phone</button>
        {code && <p>Type this code in the Android app within 10 minutes: <strong className="code">{code.slice(0, 4)} {code.slice(4)}</strong></p>}
      </section>
      <section className="card">
        <h2>Delete everything</h2>
        <p>Removes this family’s answers, stars and settings from our database for good.</p>
        {confirming ? <div className="row"><button className="btn danger" onClick={async () => { await wipe({ parentToken: token }); saveFamily(null); }}>Yes, delete for good</button><button className="btn" onClick={() => setConfirming(false)}>Keep it</button></div> : <button className="btn small" onClick={() => setConfirming(true)}>Delete our data</button>}
      </section>
    </main>
  );
}

export default function Parent() {
  const family = useFamily();
  const [token, setToken] = useState<string | null>(null);
  // Matches the 30-minute server session, so the page locks instead of showing an error.
  useEffect(() => { if (!token) return; const id = setTimeout(() => setToken(null), 29 * 60_000); return () => clearTimeout(id); }, [token]);
  if (family === undefined) return null;
  if (family === null) return <main className="page narrow center"><h1>No family here yet</h1><div className="row"><Link className="btn primary" href="/setup">Set up my family</Link><Link className="btn" href="/try">Try it first</Link></div></main>;
  return token ? <Dashboard token={token} familyKey={family.key} onClose={() => setToken(null)} /> : <Gate familyKey={family.key} demo={family.demo} onOpen={setToken} />;
}
