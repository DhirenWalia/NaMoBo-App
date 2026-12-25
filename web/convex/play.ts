import { ConvexError, v } from "convex/values";
import { mutation } from "./_generated/server";
import { dayOf, requireChild, requireFamily } from "./lib";
import { currentPlan } from "./plans";
import { adaptLevel, chooseQuestion, chooseSubject, planLevel, starsForTry } from "./questions";

const DAILY_STAR_CAP = 100;

export const start = mutation({
  args: { familyKey: v.string(), childId: v.id("children") },
  handler: async (ctx, a) => {
    const fam = await requireFamily(ctx, a.familyKey);
    const child = await requireChild(ctx, fam._id, a.childId);
    const recent = await ctx.db.query("breaks").withIndex("by_child", (q) => q.eq("childId", child._id)).order("desc").take(40);
    // Reopen an unanswered question, so refreshing the page can't be used to skip a hard one.
    let row = recent[0]?.outcome === "OPEN" ? recent[0] : null;
    if (!row) {
      const plan = (await currentPlan(ctx, child))?.plan;
      const subject = chooseSubject(Math.random, child.focusSubject, plan?.mix);
      const history = recent.filter((b) => b.subject === subject && b.outcome !== "OPEN").map((b) => b.outcome === "CORRECT" && b.tried.length === 1);
      const q = chooseQuestion(Math.random, subject, planLevel(child.classLevel, adaptLevel(child.classLevel, history), plan?.step[subject] ?? 0), recent.map((b) => b.prompt), plan);
      const now = Date.now();
      const id = await ctx.db.insert("breaks", { ...q, familyId: fam._id, childId: child._id, tried: [], outcome: "OPEN", stars: 0, startedAt: now, day: dayOf(now) });
      row = (await ctx.db.get(id))!;
    }
    return { id: row._id, subject: row.subject, prompt: row.prompt, options: row.options, tried: row.tried };
  },
});

export const answer = mutation({
  args: { familyKey: v.string(), breakId: v.id("breaks"), choice: v.string() },
  handler: async (ctx, a) => {
    const fam = await requireFamily(ctx, a.familyKey);
    const b = await ctx.db.get(a.breakId);
    if (!b || b.familyId !== fam._id) throw new ConvexError("NO_BREAK");
    if (b.outcome !== "OPEN") throw new ConvexError("ALREADY_DONE");
    if (!b.options.includes(a.choice) || b.tried.includes(a.choice)) throw new ConvexError("BAD_CHOICE");
    const tried = [...b.tried, a.choice];
    const correct = a.choice === b.answer;
    if (!correct && tried.length < 3) {
      await ctx.db.patch(b._id, { tried });
      return { done: false as const, hint: tried.length === 2 ? b.hint : null };
    }
    const today = await ctx.db.query("breaks").withIndex("by_child", (q) => q.eq("childId", b.childId)).order("desc").take(200);
    const now = Date.now();
    const earned = today.filter((x) => x.day === dayOf(now)).reduce((s, x) => s + x.stars, 0);
    const stars = Math.max(0, Math.min(correct ? starsForTry(tried.length) : 1, DAILY_STAR_CAP - earned));
    await ctx.db.patch(b._id, { tried, stars, outcome: correct ? "CORRECT" : "LEARNED", completedAt: now, day: dayOf(now) });
    const child = (await ctx.db.get(b.childId))!;
    await ctx.db.patch(child._id, { stars: child.stars + stars });
    return { done: true as const, correct, stars, answer: b.answer, hint: b.hint, firstTry: correct && tried.length === 1 };
  },
});
