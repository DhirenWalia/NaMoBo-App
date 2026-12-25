// @vitest-environment edge-runtime
import { convexTest } from "convex-test";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { api, internal } from "../convex/_generated/api";
import schema from "../convex/schema";

const modules = import.meta.glob("../convex/**/*.ts");
const key = (c: string) => c.repeat(64);
const setup = () => convexTest(schema, modules);
async function family(t: any, k = key("a"), demo = false) {
  await t.mutation(api.families.create, { familyKey: k, pin: "4321", demo, children: [{ classLevel: 2 }] });
  const home = await t.query(api.families.home, { familyKey: k });
  return { k, childId: home.children[0].id };
}
async function parent(t: any, k = key("a"), token = key("b")) {
  expect((await t.mutation(api.families.unlock, { familyKey: k, pin: "4321", parentToken: token })).ok).toBe(true);
  return token;
}
const answerOf = (t: any, id: any) => t.run(async (ctx: any) => (await ctx.db.get(id)));
beforeEach(() => { vi.useFakeTimers(); vi.setSystemTime(new Date("2026-12-25T10:00:00Z")); });
afterEach(() => vi.useRealTimers());

describe("playing", () => {
  it("never sends the answer, and gives 5 stars first time", async () => {
    const t = setup(); const { k, childId } = await family(t);
    const q = await t.mutation(api.play.start, { familyKey: k, childId });
    expect(q).not.toHaveProperty("answer"); expect(q).not.toHaveProperty("hint");
    const { answer } = await answerOf(t, q.id);
    expect(await t.mutation(api.play.answer, { familyKey: k, breakId: q.id, choice: answer })).toMatchObject({ done: true, correct: true, stars: 5 });
    await expect(t.mutation(api.play.answer, { familyKey: k, breakId: q.id, choice: answer })).rejects.toThrow("ALREADY_DONE");
    expect((await t.query(api.families.home, { familyKey: k })).children[0].stars).toBe(5);
  });
  it("hints on the second miss and teaches on the third", async () => {
    const t = setup(); const { k, childId } = await family(t);
    const q = await t.mutation(api.play.start, { familyKey: k, childId });
    const { answer } = await answerOf(t, q.id);
    const wrong = q.options.filter((o: string) => o !== answer);
    expect(await t.mutation(api.play.answer, { familyKey: k, breakId: q.id, choice: wrong[0] })).toEqual({ done: false, hint: null });
    expect((await t.mutation(api.play.answer, { familyKey: k, breakId: q.id, choice: wrong[1] })) as any).toMatchObject({ done: false, hint: expect.any(String) });
    expect(await t.mutation(api.play.answer, { familyKey: k, breakId: q.id, choice: wrong[2] })).toMatchObject({ done: true, correct: false, stars: 1, answer });
  });
  it("can't skip a question by reloading", async () => {
    const t = setup(); const { k, childId } = await family(t);
    const a = await t.mutation(api.play.start, { familyKey: k, childId });
    expect((await t.mutation(api.play.start, { familyKey: k, childId })).id).toBe(a.id);
  });
  it("keeps families apart", async () => {
    const t = setup(); const a = await family(t); await family(t, key("c"));
    await expect(t.mutation(api.play.start, { familyKey: key("c"), childId: a.childId })).rejects.toThrow("NO_CHILD");
    await expect(t.query(api.families.home, { familyKey: key("d") })).rejects.toThrow("NO_FAMILY");
  });
});
describe("parent PIN", () => {
  it("locks after 5 wrong tries, even for the right PIN, then opens", async () => {
    const t = setup(); await family(t);
    const go = (pin: string) => t.mutation(api.families.unlock, { familyKey: key("a"), pin, parentToken: key("b") });
    for (let i = 0; i < 5; i++) expect((await go("0000")).ok).toBe(false);
    expect(await go("4321")).toMatchObject({ ok: false, waitSeconds: 60 });
    vi.advanceTimersByTime(61_000);
    expect((await go("4321")).ok).toBe(true);
  });
  it("expires after 30 minutes, and the family key alone can't open reports", async () => {
    const t = setup(); await family(t); const p = await parent(t);
    expect((await t.query(api.parent.overview, { parentToken: p })).children).toHaveLength(1);
    await expect(t.query(api.parent.overview, { parentToken: key("a") })).rejects.toThrow("PARENT_LOCKED");
    vi.advanceTimersByTime(31 * 60_000);
    await expect(t.query(api.parent.overview, { parentToken: p })).rejects.toThrow("PARENT_LOCKED");
  });
});
describe("phone link", () => {
  const post = (t: any, path: string, body: unknown, token?: string) => t.fetch(path, { method: "POST", body: JSON.stringify(body), headers: token ? { Authorization: `Bearer ${token}` } : {} });
  const day = { slot: 1, classLevel: 2, day: "2026-12-25", funMinutes: 30, learningMinutes: 5, blockedAttempts: 2, breaksDone: 3, firstTryCorrect: 2, stars: 12 };
  it("pairs once, syncs without double counting, and can be unlinked", async () => {
    const t = setup(); await family(t); const p = await parent(t);
    await t.mutation(api.parent.createPairCode, { parentToken: p, code: "ABCD2345" });
    expect((await post(t, "/phone/pair", { code: "abcd2345", deviceToken: key("e") })).status).toBe(200);
    expect((await post(t, "/phone/pair", { code: "ABCD2345", deviceToken: key("f") })).status).toBe(400);
    for (let i = 0; i < 2; i++) expect((await post(t, "/phone/sync", { days: [day] }, key("e"))).status).toBe(200);
    const o = await t.query(api.parent.overview, { parentToken: p });
    expect(o.children[0].stars).toBe(12);
    expect(o.children[0].week).toMatchObject({ funMinutes: 30, questions: 3, blockedAttempts: 2 });
    await t.mutation(api.parent.unpair, { parentToken: p, deviceId: o.devices[0].id });
    expect((await post(t, "/phone/sync", { days: [day] }, key("e"))).status).toBe(401);
  });
  it("rejects expired codes, bad data and extra fields such as a nickname", async () => {
    const t = setup(); await family(t); const p = await parent(t);
    await t.mutation(api.parent.createPairCode, { parentToken: p, code: "ABCD2345" });
    vi.advanceTimersByTime(11 * 60_000);
    expect((await post(t, "/phone/pair", { code: "ABCD2345", deviceToken: key("e") })).status).toBe(400);
    const p2 = await parent(t, key("a"), key("9"));
    await t.mutation(api.parent.createPairCode, { parentToken: p2, code: "WXYZ2345" });
    await post(t, "/phone/pair", { code: "WXYZ2345", deviceToken: key("e") });
    expect((await post(t, "/phone/sync", { days: [{ ...day, funMinutes: -1 }] }, key("e"))).status).toBe(400);
    expect((await post(t, "/phone/sync", { days: [{ ...day, nickname: "x" }] }, key("e"))).status).toBe(400);
  });
});
describe("question plan", () => {
  const mix = { MATHS: 0, ENGLISH: 0, EVS: 100 }, flat = { MATHS: 0, ENGLISH: 0, EVS: 0 };
  it("waits a week when the child plays and a day when the parent asks, and keeps families apart", async () => {
    const t = setup(); const { k, childId } = await family(t, key("a"), true); const p = await parent(t);
    const b = await t.mutation(api.plans.begin, { familyKey: k, childId });
    if (!b.ok) throw new Error("no plan");
    expect(b.skipAi).toBe(null);
    expect(b.profile).toMatchObject({ classLevel: 2, age: null, phoneUse: "UNKNOWN" });
    await family(t, key("c"));
    await expect(t.mutation(api.plans.save, { familyKey: key("c"), planId: b.planId, plan: null })).rejects.toThrow("NO_PLAN");
    await expect(t.mutation(api.plans.begin, { familyKey: key("c"), childId })).rejects.toThrow("NO_CHILD");
    await expect(t.mutation(api.plans.begin, { familyKey: key("c"), childId, parentToken: p })).rejects.toThrow("PARENT_LOCKED");
    await t.mutation(api.plans.save, { familyKey: k, planId: b.planId, plan: { mix, step: flat, topics: ["ANIMALS", "NOPE"], reason: "Animals are fun." } });
    expect((await t.query(api.parent.overview, { parentToken: p })).children[0].plan).toMatchObject({ source: "agent", mix: { MATHS: 15, ENGLISH: 15, EVS: 70 }, topics: ["ANIMALS"], reason: "Animals are fun." });
    vi.advanceTimersByTime(25 * 3_600_000);
    expect((await t.mutation(api.plans.begin, { familyKey: k, childId })).ok).toBe(false);
    const p2 = await parent(t, k, key("9"));
    expect((await t.mutation(api.plans.begin, { familyKey: k, childId, parentToken: p2 })).ok).toBe(true);
  });
  it("skips the AI for a new child, and play follows the plan", async () => {
    const t = setup(); const { k, childId } = await family(t);
    const b = await t.mutation(api.plans.begin, { familyKey: k, childId });
    if (!b.ok) throw new Error("no plan");
    expect(b.skipAi).toBe("NOT_ENOUGH_ANSWERS");
    await t.mutation(api.plans.save, { familyKey: k, planId: b.planId, plan: null });
    await t.run(async (ctx: any) => { const r = await ctx.db.get(b.planId); await ctx.db.patch(b.planId, { plan: { ...r.plan, mix, step: { ...flat, EVS: -1 } } }); });
    for (let i = 0; i < 4; i++) {
      const q = await t.mutation(api.play.start, { familyKey: k, childId });
      const row = await answerOf(t, q.id);
      expect(row).toMatchObject({ subject: "EVS", level: 1 });
      await t.mutation(api.play.answer, { familyKey: k, breakId: q.id, choice: row.answer });
    }
  });
  it("accepts a sensible age and lets the parent clear it", async () => {
    const t = setup(); const { childId } = await family(t); const p = await parent(t);
    const age = async () => (await t.query(api.parent.overview, { parentToken: p })).children[0].age;
    await t.mutation(api.parent.updateChild, { parentToken: p, childId, age: 7 }); expect(await age()).toBe(7);
    await expect(t.mutation(api.parent.updateChild, { parentToken: p, childId, age: 40 })).rejects.toThrow("BAD_AGE");
    await t.mutation(api.parent.updateChild, { parentToken: p, childId, age: null }); expect(await age()).toBe(null);
  });
});
describe("data care", () => {
  it("limits coach notes and deletes everything on request", async () => {
    const t = setup(); const { childId } = await family(t, key("a"), true); const p = await parent(t);
    const r = await t.mutation(api.coach.begin, { parentToken: p, childId });
    expect(r.ok).toBe(true);
    expect((await t.mutation(api.coach.begin, { parentToken: p, childId })).ok).toBe(false);
    // A rules note can be replaced after a minute; an AI note only after a day.
    const note = { parentToken: p, summary: "s", win: "w", tip: "t", focusSubject: null };
    if (r.ok) await t.mutation(api.coach.save, { ...note, reportId: r.reportId, source: "rules" });
    expect((await t.mutation(api.coach.begin, { parentToken: p, childId })).ok).toBe(false);
    vi.advanceTimersByTime(61_000);
    const again = await t.mutation(api.coach.begin, { parentToken: p, childId });
    expect(again.ok).toBe(true);
    if (again.ok) await t.mutation(api.coach.save, { ...note, reportId: again.reportId, source: "agent" });
    vi.advanceTimersByTime(61_000);
    expect((await t.mutation(api.coach.begin, { parentToken: p, childId })).ok).toBe(false);
    await t.mutation(api.plans.begin, { familyKey: key("a"), childId });
    await t.mutation(api.parent.deleteEverything, { parentToken: p });
    const left = await t.run(async (ctx: any) => (await Promise.all(Object.keys(schema.tables).map((x) => ctx.db.query(x).collect()))).flat().length);
    expect(left).toBe(0);
  });
  it("removes demo families after two days but keeps real ones", async () => {
    const t = setup(); await family(t, key("a"), true); await family(t, key("c"), false);
    vi.advanceTimersByTime(49 * 3_600_000);
    await t.mutation(internal.families.cleanup, {});
    await expect(t.query(api.families.home, { familyKey: key("a") })).rejects.toThrow("NO_FAMILY");
    expect((await t.query(api.families.home, { familyKey: key("c") })).children).toHaveLength(1);
  });
});
