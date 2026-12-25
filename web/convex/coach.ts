import { ConvexError, v } from "convex/values";
import { mutation } from "./_generated/server";
import { requireChild, requireParent } from "./lib";
import { subject } from "./schema";
import { weekStats } from "./stats";

const WAIT_MS = 24 * 3_600_000;
/** A note from the built-in rules costs nothing, so the parent can soon try the AI coach again. */
const RETRY_MS = 60_000;
/** Across the whole site. Past this, notes come from the free built-in rules until the next day. */
const AI_NOTES_PER_DAY = 100;

/** Reserves one note per child per day. Together with the site-wide cap, this keeps AI costs tiny and predictable. */
export const begin = mutation({
  args: { parentToken: v.string(), childId: v.id("children") },
  handler: async (ctx, a) => {
    const fam = await requireParent(ctx, a.parentToken);
    const child = await requireChild(ctx, fam._id, a.childId);
    const last = await ctx.db.query("reports").withIndex("by_child", (q) => q.eq("childId", child._id)).order("desc").first();
    const now = Date.now();
    const wait = last?.source === "rules" ? RETRY_MS : WAIT_MS;
    if (last && now - last.createdAt < wait) return { ok: false as const, waitSeconds: Math.ceil((wait - (now - last.createdAt)) / 1000) };
    const today = await ctx.db.query("reports").withIndex("by_time", (q) => q.gt("createdAt", now - WAIT_MS)).take(AI_NOTES_PER_DAY);
    const reportId = await ctx.db.insert("reports", { familyId: fam._id, childId: child._id, status: "WRITING", createdAt: now });
    return { ok: true as const, reportId, useAi: today.length < AI_NOTES_PER_DAY, stats: await weekStats(ctx, child) };
  },
});

export const save = mutation({
  args: {
    parentToken: v.string(), reportId: v.id("reports"), source: v.union(v.literal("agent"), v.literal("rules")),
    summary: v.string(), win: v.string(), tip: v.string(), focusSubject: v.union(subject, v.null()),
  },
  handler: async (ctx, a) => {
    const fam = await requireParent(ctx, a.parentToken);
    const r = await ctx.db.get(a.reportId);
    if (!r || r.familyId !== fam._id || r.status !== "WRITING") throw new ConvexError("NO_REPORT");
    const cut = (s: string) => s.slice(0, 600);
    await ctx.db.patch(r._id, { status: "READY", source: a.source, summary: cut(a.summary), win: cut(a.win), tip: cut(a.tip), focusSubject: a.focusSubject ?? undefined });
  },
});
