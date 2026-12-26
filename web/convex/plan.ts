import type { Question, Subject } from "./questions";

/** Topics the planner may choose from. Every question in the bank belongs to one. */
export const TOPICS = {
  ADDING: "Adding", SUBTRACTING: "Taking away", PATTERNS: "Number patterns", TIMES: "Times tables", DIVIDING: "Sharing equally",
  OPPOSITES: "Opposites", SOUNDS: "Rhymes and sounds", PLURALS: "One and many", SAME_MEANING: "Same meaning", WORD_USE: "Using words",
  BODY: "Body and daily life", ANIMALS: "Animals", NATURE: "Plants and weather", WORLD: "Our world", SCIENCE: "How things work",
} as const;
export type Topic = keyof typeof TOPICS;
export const TOPIC_IDS = Object.keys(TOPICS) as Topic[];
export const SUBJECT_NAMES = { MATHS: "Maths", ENGLISH: "English", EVS: "EVS" } as const;

const EVS_TOPICS: Partial<Record<Topic, string[]>> = {
  BODY: ["Eyes", "Shoes", "Before eating", "7", "Doctor", "Heart"],
  ANIMALS: ["4", "Cow", "Parrot", "Frog", "Peacock", "Butterfly", "Honey"],
  NATURE: ["Root", "Rain", "Sunlight"],
  WORLD: ["New Delhi", "Earth", "Cloth bag"],
  SCIENCE: ["Steam", "Oxygen", "Gravity", "Wind"],
};

/** Null for the demo family's sample answers, which aren't real questions. */
export function topicOf(q: Pick<Question, "subject" | "prompt" | "answer">): Topic | null {
  const p = q.prompt;
  if (p.startsWith("Sample ")) return null;
  if (q.subject === "MATHS") return p.includes("+") ? "ADDING" : p.includes("×") ? "TIMES" : p.includes("÷") ? "DIVIDING" : p.includes(" - ") ? "SUBTRACTING" : "PATTERNS";
  if (q.subject === "ENGLISH") return /opposite/.test(p) ? "OPPOSITES" : /rhymes|same sound/.test(p) ? "SOUNDS" : /more than one/.test(p) ? "PLURALS" : /means the same/.test(p) ? "SAME_MEANING" : "WORD_USE";
  return (Object.keys(EVS_TOPICS) as Topic[]).find((t) => EVS_TOPICS[t]!.includes(q.answer)) ?? null;
}

export type PhoneUse = "UNKNOWN" | "LIGHT" | "MEDIUM" | "HEAVY";
/** `perDay` is the average fun-app minutes on days the phone sent totals. */
export const phoneUse = (perDay: number | null): PhoneUse => (perDay === null ? "UNKNOWN" : perDay >= 120 ? "HEAVY" : perDay >= 60 ? "MEDIUM" : "LIGHT");

/** All the planner sees about a child: class, age and totals. Never a name, id or answer. */
export type Profile = {
  classLevel: number;
  age: number | null;
  phoneUse: PhoneUse;
  parentFocus: Subject | null;
  subjects: { subject: Subject; questions: number; firstTry: number }[];
  topics: { topic: Topic; subject: Subject; available: number; questions: number; firstTry: number }[];
};
export type Step = -1 | 0 | 1;
export type Plan = { mix: Record<Subject, number>; step: Record<Subject, Step>; topics: Topic[]; short: boolean; reason: string };

export const MIN_ANSWERS = 4;
const answered = (p: Profile) => p.subjects.reduce((n, s) => n + s.questions, 0);
export const enoughToPlan = (p: Profile) => answered(p) >= MIN_ANSWERS;
/** Class 1 children in India are usually 6. */
const isYoung = (p: Profile) => p.age !== null && p.age < p.classLevel + 5;
const rate = (s: { questions: number; firstTry: number }) => s.firstTry / s.questions;

/** The plan used when there is no AI, and the safe answer when the AI's plan breaks a rule. */
export function rulesPlan(p: Profile): Plan {
  const weak = p.subjects.filter((s) => s.questions >= MIN_ANSWERS && rate(s) < 0.7).sort((a, b) => rate(a) - rate(b))[0]?.subject;
  const heavy = p.phoneUse === "HEAVY", young = isYoung(p), step: Step = heavy || young ? -1 : 0;
  const share = (s: Subject) => (weak ? (s === weak ? 50 : 25) : s === "MATHS" ? 34 : 33);
  const topics = p.topics.filter((t) => t.available > 0 && t.questions >= 3 && rate(t) < 0.6).sort((a, b) => rate(a) - rate(b)).slice(0, 3).map((t) => t.topic);
  const reason = [
    !enoughToPlan(p) ? "An even mix until there are more answers to go on." : weak ? `More ${SUBJECT_NAMES[weak]} this week, as it needs the most practice.` : "An even mix, as no subject needs extra help right now.",
    heavy ? "Questions are short and a little easier after a lot of app time." : young ? "Questions are a little easier, to suit your child's age." : "",
  ].filter(Boolean).join(" ");
  return { mix: { MATHS: share("MATHS"), ENGLISH: share("ENGLISH"), EVS: share("EVS") }, step: { MATHS: step, ENGLISH: step, EVS: step }, topics, short: heavy, reason };
}

/** Keeps any plan within limits, whoever wrote it: every subject stays in, and nothing gets harder or easier when it shouldn't. */
export function safePlan(raw: { mix: Record<Subject, number>; step: Record<Subject, number>; topics: string[]; reason: string }, p: Profile): Plan {
  const subjects = p.subjects.map((s) => s.subject);
  const part = subjects.map((s) => (Number.isFinite(raw.mix[s]) ? Math.max(0, raw.mix[s]) : 0));
  const sum = part.reduce((a, b) => a + b, 0);
  // 15% each, and the plan shares out the rest.
  const mix = Object.fromEntries(subjects.map((s, i) => [s, Math.round(15 + 55 * (sum ? part[i] / sum : 1 / subjects.length))])) as Plan["mix"];
  mix[subjects[0]] += 100 - subjects.reduce((n, s) => n + mix[s], 0);
  const gentle = p.phoneUse === "HEAVY" || isYoung(p);
  let changed = false;
  const step = Object.fromEntries(p.subjects.map((s) => {
    const want = Math.sign(raw.step[s.subject] || 0);
    // A subject going well may get harder, never easier, unless the child needs gentler questions all round.
    const strong = !gentle && s.questions >= MIN_ANSWERS && rate(s) >= 0.7;
    const got = (want > 0 && !strong) || (want < 0 && strong) ? 0 : want;
    if (got !== want) changed = true;
    return [s.subject, got as Step];
  })) as Plan["step"];
  const allowed = new Set<string>(p.topics.filter((t) => t.available > 0).map((t) => t.topic));
  const topics = [...new Set(raw.topics)].filter((t): t is Topic => allowed.has(t)).slice(0, 3);
  // Parents read the reason, so numbers (which can be made up) and labels for the child aren't let through.
  const text = raw.reason.trim();
  const reason = changed || !text || text.length > 260 || /\d|addict|diagnos|disorder/i.test(text) ? rulesPlan(p).reason : text;
  return { mix, step, topics, short: p.phoneUse === "HEAVY", reason };
}
