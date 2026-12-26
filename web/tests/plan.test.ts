import { expect, it } from "vitest";
import { type Profile, phoneUse, rulesPlan, safePlan, TOPIC_IDS, topicOf } from "../convex/plan";
import { BANK, chooseQuestion, chooseSubject, planLevel } from "../convex/questions";

const profile = (over: Partial<Profile> = {}): Profile => ({
  classLevel: 2, age: 7, phoneUse: "LIGHT", parentFocus: null,
  subjects: [{ subject: "MATHS", questions: 10, firstTry: 4 }, { subject: "ENGLISH", questions: 10, firstTry: 9 }, { subject: "EVS", questions: 2, firstTry: 2 }],
  topics: [{ topic: "ADDING", subject: "MATHS", available: 5, questions: 5, firstTry: 1 }, { topic: "DIVIDING", subject: "MATHS", available: 0, questions: 0, firstTry: 0 }],
  ...over,
});
const up = { mix: { MATHS: 90, ENGLISH: 10, EVS: 0 }, step: { MATHS: 1, ENGLISH: 1, EVS: 1 }, topics: ["DIVIDING", "ADDING", "ADDING", "x"], reason: "Your child is doing well." };
const total = (m: Record<string, number>) => Object.values(m).reduce((a, b) => a + b, 0);

it("puts every question in a topic, and every topic has questions", () => {
  const got = BANK.map(topicOf);
  expect(got).not.toContain(null);
  expect(new Set(got)).toEqual(new Set(TOPIC_IDS));
});
it("keeps every subject in, drops topics with no questions, and only gets harder when earned", () => {
  const p = safePlan(up, profile());
  expect(total(p.mix)).toBe(100);
  expect(Math.min(...Object.values(p.mix))).toBeGreaterThanOrEqual(14);
  expect(p.topics).toEqual(["ADDING"]);
  expect(p.step).toEqual({ MATHS: 0, ENGLISH: 1, EVS: 0 });
  expect(p.reason).toBe(rulesPlan(profile()).reason);
  expect(total(safePlan({ ...up, mix: { MATHS: NaN, ENGLISH: -5, EVS: 0 } }, profile()).mix)).toBe(100);
});
it("never makes a subject that is going well easier, unless the child needs gentler questions", () => {
  const down = { ...up, step: { MATHS: -1, ENGLISH: -1, EVS: 0 } };
  expect(safePlan(down, profile())).toMatchObject({ step: { MATHS: -1, ENGLISH: 0, EVS: 0 }, reason: rulesPlan(profile()).reason });
  expect(safePlan({ ...down, step: { MATHS: -1, ENGLISH: 0, EVS: 0 } }, profile()).reason).toBe(up.reason);
  for (const over of [{ phoneUse: "HEAVY" as const }, { age: 5 }]) expect(safePlan(down, profile(over)).step.ENGLISH).toBe(-1);
});
it("is gentler after heavy phone use or for a young child", () => {
  expect([phoneUse(null), phoneUse(20), phoneUse(60), phoneUse(120)]).toEqual(["UNKNOWN", "LIGHT", "MEDIUM", "HEAVY"]);
  for (const over of [{ phoneUse: "HEAVY" as const }, { age: 5 }]) {
    expect(Math.max(...Object.values(safePlan(up, profile(over)).step))).toBe(0);
    expect(rulesPlan(profile(over)).step.MATHS).toBe(-1);
  }
  expect(safePlan(up, profile({ phoneUse: "HEAVY" })).short).toBe(true);
});
it("shows the AI's reason only if it has no numbers or labels", () => {
  const ok = { ...up, step: { MATHS: 0, ENGLISH: 0, EVS: 0 } };
  expect(safePlan(ok, profile()).reason).toBe("Your child is doing well.");
  for (const reason of ["", "Got 80% right.", "Signs of addiction.", "x".repeat(300)]) expect(safePlan({ ...ok, reason }, profile()).reason).toBe(rulesPlan(profile()).reason);
});
it("rules give half the questions to a weak subject, and mix evenly without enough answers", () => {
  expect(rulesPlan(profile())).toMatchObject({ mix: { MATHS: 50, ENGLISH: 25, EVS: 25 }, topics: ["ADDING"] });
  const none = rulesPlan(profile({ subjects: [{ subject: "MATHS", questions: 0, firstTry: 0 }], topics: [] }));
  expect(total(none.mix)).toBe(100);
  expect(none.reason).toContain("until there are more answers");
});
it("picks at random, close to the plan", () => {
  const n = 4000, seen = { MATHS: 0, ENGLISH: 0, EVS: 0 };
  for (let i = 0; i < n; i++) seen[chooseSubject(Math.random, undefined, { MATHS: 60, ENGLISH: 25, EVS: 15 })]++;
  expect(seen.MATHS / n).toBeCloseTo(0.6, 1); expect(seen.EVS / n).toBeCloseTo(0.15, 1);
  const qs = Array.from({ length: 1000 }, () => chooseQuestion(Math.random, "ENGLISH", 2, [], { topics: ["PLURALS"] }));
  const share = qs.filter((q) => topicOf(q) === "PLURALS").length / qs.length;
  expect(share).toBeGreaterThan(0.6); expect(share).toBeLessThan(0.85);
  expect(new Set(qs.map((q) => q.prompt)).size).toBeGreaterThan(4);
  const avg = (short: boolean) => Array.from({ length: 500 }, () => chooseQuestion(Math.random, "EVS", 3, [], { short }).prompt.length).reduce((a, b) => a + b, 0) / 500;
  expect(avg(true)).toBeLessThan(avg(false));
  expect([planLevel(2, 3, 1), planLevel(2, 1, -1), planLevel(1, 1, -1), planLevel(5, 5, 1)]).toEqual([3, 1, 1, 5]);
});
