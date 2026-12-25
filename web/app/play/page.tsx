"use client";
import { useQuery } from "convex/react";
import Link from "next/link";
import { useState } from "react";
import { AVATAR, Stars, Tara } from "@/components/Art";
import { Break } from "@/components/Break";
import { api } from "@/convex/_generated/api";
import type { Id } from "@/convex/_generated/dataModel";
import { Kolam, petalsLeft } from "@/components/Kolam";
import { useChildName, useFamily } from "@/lib/family";

export default function Play() {
  const family = useFamily();
  const home = useQuery(api.families.home, family ? { familyKey: family.key } : "skip");
  const name = useChildName();
  const [childId, setChildId] = useState<Id<"children"> | null>(null);
  const [round, setRound] = useState(0);
  if (family === null) return <main className="page narrow center"><Tara size={140} /><h1>Let’s get started</h1><p>A parent needs to set up first.</p><div className="row"><Link className="btn primary" href="/setup">Set up my family</Link><Link className="btn" href="/try">Try it first</Link></div></main>;
  if (!home) return <main className="page narrow center"><Tara mood="think" /></main>;
  const child = home.children.find((c) => c.id === childId);

  if (child && round > 0) return (
    <main className="kid"><div className="kid-bar"><button className="link" onClick={() => setRound(0)}>← Back</button><Stars n={child.stars} /></div>
      <Break key={round} familyKey={family!.key} childId={child.id} total={child.stars} doneLabel="Next question" onDone={() => setRound(round + 1)} />
    </main>
  );
  // Asks for this week's plan in the background. The server ignores it if there is one, and play never waits for it.
  const plan = (id: Id<"children">) => { if (!family!.demo) void fetch("/api/plan", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ familyKey: family!.key, childId: id }) }).catch(() => {}); };
  const total = home.children.reduce((s, c) => s + c.stars, 0);
  return (
    <main className="page narrow center">
      <Tara size={130} mood="joy" />
      <h1>Who’s playing?</h1>
      <div className="kids">
        {home.children.map((c) => (
          <button key={c.id} className="card kid-card" onClick={() => { setChildId(c.id); setRound(1); plan(c.id); }}>
            <Kolam stars={c.stars} size={150} /><strong><span aria-hidden="true">{AVATAR[c.avatar]}</span> {name(c.slot)}</strong><Stars n={c.stars} /><small>{petalsLeft(c.stars)}</small>
          </button>
        ))}
      </div>
      {home.children.length > 1 && <p className="jar">Family star jar: <Stars n={total} /></p>}
      <Link href="/parent">Parent page</Link>
    </main>
  );
}
