import { ConvexError, v } from "convex/values";
import { mutation, query } from "./_generated/server";
import { deleteFamilyData, requireChild, requireParent, sha256 } from "./lib";
import { currentPlan } from "./plans";
import { subject } from "./schema";
import { weekStats } from "./stats";

export const overview = query({
  args: { parentToken: v.string() },
  handler: async (ctx, { parentToken }) => {
    const fam = await requireParent(ctx, parentToken);
    const children = await ctx.db.query("children").withIndex("by_family", (q) => q.eq("familyId", fam._id)).collect();
    const devices = await ctx.db.query("devices").withIndex("by_family", (q) => q.eq("familyId", fam._id)).collect();
    return {
      demo: fam.demo,
      gapMinutes: fam.gapMinutes,
      devices: devices.map((d) => ({ id: d._id, pairedAt: d.pairedAt, lastSeenAt: d.lastSeenAt })),
      children: await Promise.all(children.map(async (c) => {
        const r = await ctx.db.query("reports").withIndex("by_child", (q) => q.eq("childId", c._id)).order("desc").first();
        const p = await currentPlan(ctx, c);
        return {
          id: c._id, slot: c.slot, avatar: c.avatar, classLevel: c.classLevel, age: c.age ?? null, stars: c.stars, focusSubject: c.focusSubject ?? null,
          week: await weekStats(ctx, c),
          plan: p ? { ...p.plan!, source: p.source! } : null,
          report: r && r.status === "READY" ? { summary: r.summary!, win: r.win!, tip: r.tip!, focusSubject: r.focusSubject ?? null, source: r.source!, createdAt: r.createdAt } : null,
        };
      })),
    };
  },
});

export const updateChild = mutation({
  args: { parentToken: v.string(), childId: v.id("children"), classLevel: v.optional(v.number()), age: v.optional(v.union(v.number(), v.null())), focusSubject: v.optional(v.union(subject, v.null())) },
  handler: async (ctx, a) => {
    const fam = await requireParent(ctx, a.parentToken);
    await requireChild(ctx, fam._id, a.childId);
    if (a.classLevel !== undefined) {
      if (!Number.isInteger(a.classLevel) || a.classLevel < 1 || a.classLevel > 5) throw new ConvexError("BAD_CLASS");
      await ctx.db.patch(a.childId, { classLevel: a.classLevel });
    }
    if (a.age !== undefined) {
      if (a.age !== null && (!Number.isInteger(a.age) || a.age < 4 || a.age > 13)) throw new ConvexError("BAD_AGE");
      await ctx.db.patch(a.childId, { age: a.age ?? undefined });
    }
    if (a.focusSubject !== undefined) await ctx.db.patch(a.childId, { focusSubject: a.focusSubject ?? undefined });
  },
});

export const setGap = mutation({
  args: { parentToken: v.string(), minutes: v.number() },
  handler: async (ctx, a) => {
    const fam = await requireParent(ctx, a.parentToken);
    if (![5, 10, 15, 20, 30].includes(a.minutes)) throw new ConvexError("BAD_GAP");
    await ctx.db.patch(fam._id, { gapMinutes: a.minutes });
  },
});

export const createPairCode = mutation({
  args: { parentToken: v.string(), code: v.string() },
  handler: async (ctx, a) => {
    const fam = await requireParent(ctx, a.parentToken);
    if (!/^[A-HJ-NP-Z2-9]{8}$/.test(a.code)) throw new ConvexError("BAD_CODE");
    const old = await ctx.db.query("pairCodes").withIndex("by_family", (q) => q.eq("familyId", fam._id)).collect();
    for (const c of old) await ctx.db.delete(c._id);
    const expiresAt = Date.now() + 10 * 60_000;
    await ctx.db.insert("pairCodes", { familyId: fam._id, codeHash: await sha256(a.code), expiresAt });
    return { expiresAt };
  },
});

export const unpair = mutation({
  args: { parentToken: v.string(), deviceId: v.id("devices") },
  handler: async (ctx, a) => {
    const fam = await requireParent(ctx, a.parentToken);
    const d = await ctx.db.get(a.deviceId);
    if (!d || d.familyId !== fam._id) throw new ConvexError("NO_DEVICE");
    await ctx.db.delete(d._id);
  },
});

export const lock = mutation({
  args: { parentToken: v.string() },
  handler: async (ctx, a) => {
    const tokenHash = await sha256(a.parentToken);
    const s = await ctx.db.query("parentSessions").withIndex("by_token", (q) => q.eq("tokenHash", tokenHash)).unique();
    if (s) await ctx.db.delete(s._id);
  },
});

export const deleteEverything = mutation({
  args: { parentToken: v.string() },
  handler: async (ctx, a) => deleteFamilyData(ctx, (await requireParent(ctx, a.parentToken))._id),
});
