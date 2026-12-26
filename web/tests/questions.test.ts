import { existsSync, readdirSync, readFileSync, statSync } from "node:fs";
import { describe, expect, it } from "vitest";
import { adaptLevel, BANK, chooseQuestion, SUBJECTS } from "../convex/questions";
import { allLines, clipId, sayQuestion } from "../convex/say";

const digits = (s: string) => s.match(/\d+/g) ?? [];
function evaluate(p: string) {
  const m = p.match(/^(\d+) ([+\-×÷]) (\d+) = \?$/);
  if (m) { const a = +m[1], b = +m[3]; return { "+": a + b, "-": a - b, "×": a * b, "÷": a / b }[m[2]]; }
  const s = digits(p).map(Number); return s[3] + (s[1] - s[0]);
}
describe("question bank", () => {
  it("is well formed, with one right answer and 4 different options", () => {
    expect(new Set(BANK.map((q) => q.prompt)).size).toBe(BANK.length);
    for (const q of BANK) {
      expect(new Set(q.options.map((o) => o.toLowerCase())).size, q.prompt).toBe(4);
      expect(q.options).toContain(q.answer);
      if (q.subject === "MATHS") expect(Number(q.answer), q.prompt).toBe(evaluate(q.prompt));
    }
  });
  it("has at least 4 questions for every subject and class, with answers in every position", () => {
    for (const s of SUBJECTS) for (let c = 1; c <= 5; c++) expect(BANK.filter((q) => q.subject === s && q.level === c).length).toBeGreaterThanOrEqual(4);
    for (let i = 0; i < 4; i++) expect(BANK.filter((q) => q.options[i] === q.answer).length).toBeGreaterThan(BANK.length * 0.15);
  });
  it("avoids recent questions, and still works when all have been seen", () => {
    const seen: string[] = [];
    for (let i = 0; i < 12; i++) { const q = chooseQuestion(Math.random, "ENGLISH", 2, seen); expect(seen).not.toContain(q.prompt); seen.unshift(q.prompt); }
    const all = BANK.filter((q) => q.subject === "EVS").map((q) => q.prompt);
    expect(all.indexOf(chooseQuestion(Math.random, "EVS", 1, all).prompt)).toBeGreaterThan(5);
  });
});
describe("voice", () => {
  it("says the same numbers that are on screen", () => {
    for (const q of BANK.filter((x) => x.subject === "MATHS")) expect(digits(sayQuestion(q.prompt))).toEqual(digits(q.prompt));
    expect(sayQuestion("17 + 6 = ?")).toBe("What is 17 plus 6?");
  });
  it("has no silent recordings, on the website or in the app", () => {
    // A silent MP3 is almost all zero bytes; one with sound has very few.
    for (const dir of ["public/voice", "../android/app/src/main/assets/voice"]) {
      const files = readdirSync(dir).filter((f) => f.endsWith(".mp3"));
      expect(files.length).toBeGreaterThan(400);
      expect(files.filter((f) => { let zeros = 0; const b = readFileSync(`${dir}/${f}`); for (let i = 0; i < b.length; i += 4) if (b[i] === 0) zeros++; return zeros > b.length / 8; })).toEqual([]);
    }
  }, 30_000);
  it("has a recording for every line, and no leftovers", () => {
    const want = new Set(allLines(BANK).map((l) => `${clipId(l)}.mp3`));
    expect(want.size).toBe(allLines(BANK).length);
    const missing = [...want].filter((f) => !existsSync(`public/voice/${f}`) || statSync(`public/voice/${f}`).size < 2000);
    expect(missing).toEqual([]);
    expect(readdirSync("public/voice").filter((f) => !want.has(f))).toEqual([]);
  });
});
it("adapts one step at a time and stays in Classes 1 to 5", () => {
  expect(adaptLevel(2, [true, true, true])).toBe(2);
  expect(adaptLevel(2, [true, true, true, true])).toBe(3);
  expect(adaptLevel(5, [true, true, true, true, true])).toBe(5);
  expect(adaptLevel(1, [false, false, false, false])).toBe(1);
});
