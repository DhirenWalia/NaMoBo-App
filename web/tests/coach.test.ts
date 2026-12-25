import { expect, it } from "vitest";
import { rulesReport, weakest, whyRules, writeReport } from "../lib/coach";
import type { WeekStats } from "../convex/stats";
import { scrub } from "../lib/sentry";

const stats = (maths: [number, number]): WeekStats => ({
  classLevel: 2, hasPhoneData: false, questions: maths[0] + 8, firstTry: maths[1] + 7, funMinutes: 0, learningMinutes: 0, blockedAttempts: 0, byDay: [],
  bySubject: [{ subject: "MATHS", questions: maths[0], firstTry: maths[1] }, { subject: "ENGLISH", questions: 8, firstTry: 7 }, { subject: "EVS", questions: 0, firstTry: 0 }],
});
it("only calls a subject weak when there are enough answers", () => {
  expect(weakest(stats([10, 3]))).toBe("MATHS");
  expect(weakest(stats([3, 0]))).toBe(null);
  expect(weakest(stats([10, 9]))).toBe(null);
});
it("writes a rules note, clearly labelled, when no model is set", async () => {
  delete process.env.COACH_MODEL;
  const r = await writeReport(stats([10, 3]));
  expect(r.source).toBe("rules");
  expect(r.report).toEqual(rulesReport(stats([10, 3])));
  expect(r.report.summary).toContain("18 questions");
});
it("strips personal context from error reports", () => {
  const e = scrub({ type: undefined, user: { id: "1" }, request: { url: "x" }, breadcrumbs: [{}], extra: { a: 1 }, message: "boom" });
  expect(e).toEqual({ type: undefined, message: "boom" });
});
it("stops using the paid model once the daily cap is reached", async () => {
  process.env.COACH_MODEL = "test/never-called";
  expect((await writeReport(stats([10, 3]), false)).source).toBe("rules");
  delete process.env.COACH_MODEL;
});
it("says why the rules were used, without leaking the provider's message", async () => {
  expect(whyRules(Object.assign(new Error("Invalid API Key gsk_secret"), { statusCode: 401 }))).toBe("PROVIDER_401");
  process.env.COACH_MODEL = " groq/openai/gpt-oss-120b "; delete process.env.GROQ_API_KEY;
  expect((await writeReport(stats([10, 3]))).reason).toBe("KEY_MISSING");
  delete process.env.COACH_MODEL;
  expect((await writeReport(stats([10, 3]))).reason).toBe("MODEL_NOT_SET");
});
