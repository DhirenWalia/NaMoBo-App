import { ConvexError, v } from "convex/values";
import type { Doc } from "./_generated/dataModel";
import { mutation, type QueryCtx } from "./_generated/server";
import { DAY_MS, requireChild, requireFamily, requireParent } from "./lib";
import { enoughToPlan, phoneUse, type Profile, rulesPlan, safePlan, TOPIC_IDS, topicOf } from "./plan";
import { BANK } from "./questions";
import { weekStats } from "./stats";

/** Across the whole site. Past this, plans come from the free built-in rules until the next day. */
const AI_PLANS_PER_DAY = 100;
/** An old plan no longer describes the child, so questions go back to the normal mix. */
const PLAN_LASTS_MS = 14 * DAY_MS;

async function profileOf(ctx: QueryCtx, child: Doc<"children">): Promise<Profile> {
  const week = await weekStats(ctx, child);
  const phoneDays = await ctx.db.query("phoneDays").withIndex("by_child_day", (q) => q.eq("childId", child._id).gte("day", week.byDay[0].day)).collect();
  const days = new Set(phoneDays.map((d) => d.day)).size;
  const recent = (await ctx.db.query("breaks").withIndex("by_child", (q) => q.eq("childId", child._id)).order("desc").take(60)).filter((b) => b.outcome !== "OPEN");
  return {
    classLevel: child.classLevel,
    age: child.age ?? null,
    phoneUse: phoneUse(days ? week.funMinutes / days : null),
    parentFocus: child.focusSubject ?? null,
    subjects: week.bySubject,
    topics: TOPIC_IDS.map((topic) => {
      const mine = recent.filter((b) => topicOf(b) === topic);
      return {
        topic,
        subject: BANK.find((q) => topicOf(q) === topic)!.subject,
        available: BANK.filter((q) => topicOf(q) === topic && Math.abs(q.level - child.classLevel) <= 1).length,
        questions: mine.length,
        firstTry: mine.filter((b) => b.outcome === "CORRECT" && b.tried.length === 1).length,
      };
    }),
  };
}

export async function currentPlan(ctx: QueryCtx, child: Doc<"children">) {
  const rows = await ctx.db.query("plans").withIndex("by_child", (q) => q.eq("childId", child._id).gt("createdAt", Date.now() - PLAN_LASTS_MS)).order("desc").take(5);
  return rows.find((r) => r.plan) ?? null;
}

/** Reserves one plan. Play asks weekly on its own; a parent, proved by their token, may ask again after a day. */
export const begin = mutation({
  args: { familyKey: v.string(), childId: v.id("children"), parentToken: v.optional(v.string()) },
  handler: async (ctx, a) => {
    const fam = await requireFamily(ctx, a.familyKey);
    if (a.parentToken && (await requireParent(ctx, a.parentToken))._id !== fam._id) throw new ConvexError("PARENT_LOCKED");
    const child = await requireChild(ctx, fam._id, a.childId);
    const now = Date.now();
    const last = await ctx.db.query("plans").withIndex("by_child", (q) => q.eq("childId", child._id)).order("desc").first();
    const wait = last?.source === "agent" ? (a.parentToken ? 1 : 7) * DAY_MS : a.parentToken ? 60_000 : DAY_MS;
    if (last && now - last.createdAt < wait) return { ok: false as const, waitSeconds: Math.ceil((wait - (now - last.createdAt)) / 1000) };
    const today = await ctx.db.query("plans").withIndex("by_time", (q) => q.gt("createdAt", now - DAY_MS)).take(AI_PLANS_PER_DAY);
    const profile = await profileOf(ctx, child);
    const planId = await ctx.db.insert("plans", { familyId: fam._id, childId: child._id, createdAt: now });
    return { ok: true as const, planId, profile, skipAi: !enoughToPlan(profile) ? ("NOT_ENOUGH_ANSWERS" as const) : today.length >= AI_PLANS_PER_DAY ? ("DAILY_CAP" as const) : null };
  },
});

const perSubject = v.object({ MATHS: v.number(), ENGLISH: v.number(), EVS: v.number() });
/** `plan` is null when the AI gave none, and then the built-in rules write it. Every plan is checked here, never trusted. */
export const save = mutation({
  args: { familyKey: v.string(), planId: v.id("plans"), plan: v.union(v.null(), v.object({ mix: perSubject, step: perSubject, topics: v.array(v.string()), reason: v.string() })) },
  handler: async (ctx, a) => {
    const fam = await requireFamily(ctx, a.familyKey);
    const row = await ctx.db.get(a.planId);
    if (!row || row.familyId !== fam._id || row.plan) throw new ConvexError("NO_PLAN");
    const profile = await profileOf(ctx, await requireChild(ctx, fam._id, row.childId));
    await ctx.db.patch(row._id, { source: a.plan ? "agent" : "rules", plan: a.plan ? safePlan(a.plan, profile) : rulesPlan(profile) });
  },
});
