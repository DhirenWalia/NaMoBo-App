"use client";
import { useMutation } from "convex/react";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api } from "@/convex/_generated/api";
import { newSecret, saveFamily, useFamily } from "@/lib/family";

type Kid = { name: string; classLevel: number };

export default function Setup() {
  const family = useFamily();
  const create = useMutation(api.families.create);
  const router = useRouter();
  const [kids, setKids] = useState<Kid[]>([{ name: "", classLevel: 1 }]);
  const [pin, setPin] = useState("");
  const [again, setAgain] = useState("");
  const [consent, setConsent] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const edit = (i: number, p: Partial<Kid>) => setKids(kids.map((k, j) => (j === i ? { ...k, ...p } : k)));

  async function submit(e: React.FormEvent) {
    e.preventDefault();
    if (!/^\d{4,6}$/.test(pin)) return setError("Choose a PIN with 4 to 6 digits.");
    if (pin !== again) return setError("The two PINs don’t match.");
    setBusy(true); setError("");
    const key = newSecret();
    try {
      await create({ familyKey: key, pin, demo: false, children: kids.map(({ classLevel }) => ({ classLevel })) });
      saveFamily({ key, demo: false, names: Object.fromEntries(kids.map((k, i) => [i + 1, k.name.trim()])) });
      router.push("/parent");
    } catch { setError("We couldn’t save that. Check your connection and try again."); setBusy(false); }
  }

  if (family && !family.demo && !busy) return <main className="page narrow"><h1>You’re already set up</h1><p>This browser has a family saved. To start again, delete it from the parent page.</p><div className="row"><Link className="btn primary" href="/parent">Open the parent page</Link></div></main>;
  return (
    <main className="page narrow">
      <Link href="/">← Back</Link>
      <h1>Set up your family</h1>
      <form onSubmit={submit}>
        {kids.map((k, i) => (
          <fieldset className="card" key={i}>
            <legend>Child {i + 1}</legend>
            <label>Nickname<input value={k.name} maxLength={20} required onChange={(e) => edit(i, { name: e.target.value })} /><small>Stays on this device. We never see it.</small></label>
            <label>School class<select value={k.classLevel} onChange={(e) => edit(i, { classLevel: Number(e.target.value) })}>{[1, 2, 3, 4, 5].map((c) => <option key={c} value={c}>Class {c}</option>)}</select></label>
          </fieldset>
        ))}
        <div className="row">
          {kids.length < 3 && <button type="button" className="btn small" onClick={() => setKids([...kids, { name: "", classLevel: 1 }])}>Add another child</button>}
          {kids.length > 1 && <button type="button" className="btn small" onClick={() => setKids(kids.slice(0, -1))}>Remove last child</button>}
        </div>
        <fieldset className="card">
          <legend>Parent PIN</legend>
          <label>PIN (4 to 6 digits)<input type="password" inputMode="numeric" autoComplete="new-password" value={pin} onChange={(e) => setPin(e.target.value.replace(/\D/g, "").slice(0, 6))} /></label>
          <label>PIN again<input type="password" inputMode="numeric" autoComplete="new-password" value={again} onChange={(e) => setAgain(e.target.value.replace(/\D/g, "").slice(0, 6))} /></label>
          <small>There’s no way to reset it yet, so pick one you’ll remember.</small>
        </fieldset>
        <label className="check"><input type="checkbox" checked={consent} onChange={(e) => setConsent(e.target.checked)} /> I’m the parent or guardian. I agree that NaMoBo saves my child’s class, answers, stars and daily minutes, without a name.</label>
        {error && <p className="error" role="alert">{error}</p>}
        <button className="btn primary wide" disabled={!consent || busy}>{busy ? "Saving…" : "Finish"}</button>
      </form>
    </main>
  );
}
