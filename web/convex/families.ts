import { ConvexError, v } from "convex/values";
import { internalMutation, mutation, query } from "./_generated/server";
import { checkSecret, dayOf, DAY_MS, deleteFamilyData, requireFamily, sha256 } from "./lib";
import { SUBJECTS } from "./questions";

const AVATARS = ["star", "mango", "peacock"];
const MAX_TRIES = 5;

export const create = mutation({
  args: {
    familyKey: v.string(),
    pin: v.string(),
    demo: v.boolean(),
    children: v.array(v.object({ classLevel: v.number() })),
  },
  handler: async (ctx, a) => {
    checkSecret(a.familyKey);
    if (!/^\d{4,6}$/.test(a.pin)) throw new ConvexError("BAD_PIN");
    if (a.children.length < 1 || a.children.length > 3) throw new ConvexError("BAD_CHILDREN");
    if (a.children.some((c) => !Number.isInteger(c.classLevel) || c.classLevel < 1 || c.classLevel > 5)) throw new ConvexError("BAD_CLASS");
    const keyHash = await sha256(a.familyKey);
    const clash = await ctx.db.query("families").withIndex("by_key", (q) => q.eq("keyHash", keyHash)).unique();
    if (clash) throw new ConvexError("BAD_SECRET");
    const now = Date.now();
    const pinSalt = keyHash.slice(0, 32);
    const familyId = await ctx.db.insert("families", {
      keyHash, demo: a.demo, pinSalt, pinHash: await sha256(`${pinSalt}:${a.pin}`),
      pinFails: 0, pinLockedUntil: 0, gapMinutes: 10, createdAt: now,
    });
    for (const [i, c] of a.children.entries()) {
      const childId = await ctx.db.insert("children", { familyId, slot: i + 1, avatar: AVATARS[i], classLevel: c.classLevel, stars: 0 });
      if (!a.demo) continue;
      // Demo families start with a sample week so the parent page has something to show.
      let stars = 0;
      for (let d = 6; d >= 1; d--) {
        for (let n = 0; n < 5; n++) {
          const subject = SUBJECTS[(d + n) % 3];
          const firstTry = subject === "MATHS" ? (d * 2 + n + i) % 5 < 2 : (d * 2 + n + i) % 5 !== 0;
          const startedAt = now - d * DAY_MS + n * 60_000;
          const won = firstTry ? 5 : 3;
          stars += won;
          await ctx.db.insert("breaks", {
            familyId, childId, subject, level: c.classLevel, prompt: `Sample ${d}-${n}`, options: ["A", "B"], answer: "A",
            hint: "", tried: firstTry ? ["A"] : ["B", "A"], outcome: "CORRECT", stars: won, startedAt, completedAt: startedAt + 20_000, day: dayOf(startedAt),
          });
        }
      }
      await ctx.db.patch(childId, { stars });
    }
  },
});

/** What the child's screen may see: no answers, no accuracy, no parent data. */
export const home = query({
  args: { familyKey: v.string() },
  handler: async (ctx, { familyKey }) => {
    const fam = await requireFamily(ctx, familyKey);
    const children = await ctx.db.query("children").withIndex("by_family", (q) => q.eq("familyId", fam._id)).collect();
    return {
      demo: fam.demo,
      gapMinutes: fam.gapMinutes,
      children: children.map((c) => ({ id: c._id, slot: c.slot, avatar: c.avatar, classLevel: c.classLevel, stars: c.stars })),
    };
  },
});

export const unlock = mutation({
  args: { familyKey: v.string(), pin: v.string(), parentToken: v.string() },
  handler: async (ctx, a) => {
    checkSecret(a.parentToken);
    const fam = await requireFamily(ctx, a.familyKey);
    const now = Date.now();
    if (fam.pinLockedUntil > now) return { ok: false as const, triesLeft: 0, waitSeconds: Math.ceil((fam.pinLockedUntil - now) / 1000) };
    if ((await sha256(`${fam.pinSalt}:${a.pin}`)) !== fam.pinHash) {
      const fails = fam.pinFails + 1;
      const lockNow = fails % MAX_TRIES === 0;
      // 1, 2, 4, 8, then 15 minutes.
      const lockMs = lockNow ? Math.min(60_000 * 2 ** (fails / MAX_TRIES - 1), 15 * 60_000) : 0;
      await ctx.db.patch(fam._id, { pinFails: fails, pinLockedUntil: lockNow ? now + lockMs : 0 });
      return { ok: false as const, triesLeft: lockNow ? 0 : MAX_TRIES - (fails % MAX_TRIES), waitSeconds: lockMs / 1000 };
    }
    await ctx.db.patch(fam._id, { pinFails: 0, pinLockedUntil: 0 });
    await ctx.db.insert("parentSessions", { familyId: fam._id, tokenHash: await sha256(a.parentToken), expiresAt: now + 30 * 60_000 });
    return { ok: true as const };
  },
});

export const cleanup = internalMutation({
  args: {},
  handler: async (ctx) => {
    const now = Date.now();
    for (const table of ["parentSessions", "pairCodes"] as const) {
      const old = await ctx.db.query(table).withIndex("by_expiry", (q) => q.lt("expiresAt", now)).take(200);
      for (const row of old) await ctx.db.delete(row._id);
    }
    const demos = await ctx.db.query("families").withIndex("by_demo", (q) => q.eq("demo", true).lt("createdAt", now - 2 * DAY_MS)).take(20);
    for (const f of demos) await deleteFamilyData(ctx, f._id);
  },
});
