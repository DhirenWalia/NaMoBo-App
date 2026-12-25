import { ConvexError, v } from "convex/values";
import { internalMutation } from "./_generated/server";
import type { QueryCtx } from "./_generated/server";
import { checkSecret, sha256 } from "./lib";

async function requireDevice(ctx: QueryCtx, token: string) {
  const tokenHash = await sha256(token);
  const d = await ctx.db.query("devices").withIndex("by_token", (q) => q.eq("tokenHash", tokenHash)).unique();
  if (!d) throw new ConvexError("NOT_PAIRED");
  return d;
}

export const pair = internalMutation({
  args: { code: v.string(), deviceToken: v.string() },
  handler: async (ctx, a) => {
    checkSecret(a.deviceToken);
    const codeHash = await sha256(a.code.toUpperCase());
    const c = await ctx.db.query("pairCodes").withIndex("by_code", (q) => q.eq("codeHash", codeHash)).unique();
    if (!c || c.expiresAt < Date.now()) throw new ConvexError("BAD_CODE");
    await ctx.db.delete(c._id);
    const now = Date.now();
    await ctx.db.insert("devices", { familyId: c.familyId, tokenHash: await sha256(a.deviceToken), pairedAt: now, lastSeenAt: now });
    const fam = (await ctx.db.get(c.familyId))!;
    return { gapMinutes: fam.gapMinutes };
  },
});

export const dayRow = v.object({
  slot: v.number(), classLevel: v.number(), day: v.string(),
  funMinutes: v.number(), learningMinutes: v.number(), blockedAttempts: v.number(),
  breaksDone: v.number(), firstTryCorrect: v.number(), stars: v.number(),
});

export const sync = internalMutation({
  args: { deviceToken: v.string(), days: v.array(dayRow) },
  handler: async (ctx, a) => {
    const device = await requireDevice(ctx, a.deviceToken);
    if (a.days.length > 31) throw new ConvexError("TOO_MANY_DAYS");
    for (const d of a.days) {
      const nums = [d.funMinutes, d.learningMinutes, d.blockedAttempts, d.breaksDone, d.firstTryCorrect, d.stars];
      if (nums.some((n) => !Number.isInteger(n) || n < 0 || n > 5000) || !/^\d{4}-\d{2}-\d{2}$/.test(d.day) || ![1, 2, 3].includes(d.slot)) throw new ConvexError("BAD_DAY");
      let child = await ctx.db.query("children").withIndex("by_family", (q) => q.eq("familyId", device.familyId).eq("slot", d.slot)).unique();
      if (!child) {
        const classLevel = Math.min(5, Math.max(1, Math.round(d.classLevel)));
        const id = await ctx.db.insert("children", { familyId: device.familyId, slot: d.slot, avatar: ["star", "mango", "peacock"][d.slot - 1], classLevel, stars: 0 });
        child = (await ctx.db.get(id))!;
      }
      const { slot: _s, classLevel: _c, ...values } = d;
      const old = await ctx.db.query("phoneDays").withIndex("by_device_child_day", (q) => q.eq("deviceId", device._id).eq("childId", child._id).eq("day", d.day)).unique();
      if (old) await ctx.db.patch(old._id, values);
      else await ctx.db.insert("phoneDays", { ...values, familyId: device.familyId, childId: child._id, deviceId: device._id });
      // Add only the difference, so a repeated sync never gives stars twice.
      await ctx.db.patch(child._id, { stars: Math.max(0, child.stars + d.stars - (old?.stars ?? 0)) });
    }
    await ctx.db.patch(device._id, { lastSeenAt: Date.now() });
    const fam = (await ctx.db.get(device.familyId))!;
    const children = await ctx.db.query("children").withIndex("by_family", (q) => q.eq("familyId", fam._id)).collect();
    return { gapMinutes: fam.gapMinutes, children: children.map((c) => ({ slot: c.slot, stars: c.stars, focusSubject: c.focusSubject ?? null })) };
  },
});
