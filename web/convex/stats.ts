import type { Doc } from "./_generated/dataModel";
import type { QueryCtx } from "./_generated/server";
import { dayOf, DAY_MS } from "./lib";
import { SUBJECTS } from "./questions";

/** The last 7 days for one child. This is also all the AI coach ever sees: totals, never identity. */
export async function weekStats(ctx: QueryCtx, child: Doc<"children">) {
  const now = Date.now();
  const days = [6, 5, 4, 3, 2, 1, 0].map((d) => dayOf(now - d * DAY_MS));
  const rows = await ctx.db.query("breaks").withIndex("by_child", (q) => q.eq("childId", child._id).gt("startedAt", now - 8 * DAY_MS)).collect();
  const done = rows.filter((b) => b.outcome !== "OPEN" && days.includes(b.day));
  const phone = await ctx.db.query("phoneDays").withIndex("by_child_day", (q) => q.eq("childId", child._id).gte("day", days[0])).collect();
  const isFirst = (b: Doc<"breaks">) => b.outcome === "CORRECT" && b.tried.length === 1;
  const sum = (xs: number[]) => xs.reduce((a, b) => a + b, 0);
  return {
    classLevel: child.classLevel,
    hasPhoneData: phone.length > 0,
    questions: done.length + sum(phone.map((p) => p.breaksDone)),
    firstTry: done.filter(isFirst).length + sum(phone.map((p) => p.firstTryCorrect)),
    funMinutes: sum(phone.map((p) => p.funMinutes)),
    learningMinutes: sum(phone.map((p) => p.learningMinutes)),
    blockedAttempts: sum(phone.map((p) => p.blockedAttempts)),
    bySubject: SUBJECTS.map((subject) => {
      const s = done.filter((b) => b.subject === subject);
      return { subject, questions: s.length, firstTry: s.filter(isFirst).length };
    }),
    byDay: days.map((day) => {
      const p = phone.filter((x) => x.day === day);
      return { day, questions: done.filter((b) => b.day === day).length + sum(p.map((x) => x.breaksDone)), funMinutes: sum(p.map((x) => x.funMinutes)) };
    }),
  };
}
export type WeekStats = Awaited<ReturnType<typeof weekStats>>;
