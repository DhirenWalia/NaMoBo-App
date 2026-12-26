import { Agent } from "@mastra/core/agent";
import { createTool } from "@mastra/core/tools";
import { z } from "zod";
import type { WeekStats } from "../convex/stats";

export const reportSchema = z.object({
  summary: z.string().describe("Two short sentences on how the week went"),
  win: z.string().describe("One specific thing that went well"),
  tip: z.string().describe("One small thing to try this week, doable in ten minutes"),
  focusSubject: z.enum(["MATHS", "ENGLISH", "EVS"]).nullable().describe("Subject that needs more practice, or null"),
});
export type Report = z.infer<typeof reportSchema>;

const NAMES = { MATHS: "Maths", ENGLISH: "English", EVS: "EVS" } as const;
const MIN_QUESTIONS = 4;

/** The subject with the lowest first-try rate, if there are enough answers to say so. */
export function weakest(stats: WeekStats): Report["focusSubject"] {
  const rated = stats.bySubject.filter((s) => s.questions >= MIN_QUESTIONS).map((s) => ({ s: s.subject, rate: s.firstTry / s.questions }));
  rated.sort((a, b) => a.rate - b.rate);
  return rated[0] && rated[0].rate < 0.7 ? rated[0].s : null;
}

export function rulesReport(stats: WeekStats): Report {
  if (stats.questions === 0) return { summary: "No questions answered yet this week.", win: "Today is a good day to start.", tip: "Sit together and try three questions.", focusSubject: null };
  const focus = weakest(stats);
  const best = stats.bySubject.filter((s) => s.questions >= MIN_QUESTIONS).sort((a, b) => b.firstTry / b.questions - a.firstTry / a.questions)[0];
  return {
    summary: `${stats.questions} questions answered this week, ${stats.firstTry} of them right on the first try.`,
    win: best ? `${NAMES[best.subject]} went best: ${best.firstTry} of ${best.questions} right first time.` : "Your child kept trying.",
    tip: focus ? `A little more ${NAMES[focus]} practice would help. Try two questions together each day.` : "Keep going, and ask what new thing they learned today.",
    focusSubject: focus,
  };
}

export function makeCoach(stats: WeekStats, model: ConstructorParameters<typeof Agent>[0]["model"]) {
  const weekStats = createTool({
    id: "get-week-stats",
    description: "Returns this child's anonymous totals for the last 7 days. Call this before writing.",
    inputSchema: z.object({}),
    execute: async () => ({ ...stats, suggestedFocus: weakest(stats) }),
  });
  return new Agent({
    id: "parent-coach",
    name: "Parent coach",
    model,
    // The key is the name the model sees, so it must match the instructions. Groq rejects any other name.
    tools: { "get-week-stats": weekStats },
    instructions: `You write a very short weekly note for the parent of a primary-school child in India.
Always call the get-week-stats tool first, and use only the numbers it returns. Never invent a number.
Write in simple English.
Be warm and practical. Never blame the parent or child, never diagnose, and never use the word "addiction".
If there are fewer than ${MIN_QUESTIONS} answers in a subject, do not judge that subject.
Use suggestedFocus for focusSubject. If hasPhoneData is false, do not mention screen time.
Call the child "your child".`,
  });
}

export type Model = ConstructorParameters<typeof Agent>[0]["model"];

/** Groq can't mix a tool and a JSON format, so there the agent answers first and a second request, without tools, formats it. */
export async function askAgent<T>(agent: Agent, prompt: string, schema: z.ZodType<T>, model: string): Promise<T> {
  const abortSignal = AbortSignal.timeout(35_000);
  // Long reasoning isn't needed here, and it uses up Groq's free per-minute allowance.
  const providerOptions = { groq: { reasoningEffort: "low" } };
  const structuredOutput = { schema, ...(model.startsWith("groq/") && { model: model as never, providerOptions }) };
  const ask = () => agent.generate(prompt, { maxSteps: 3, structuredOutput: structuredOutput as never, providerOptions, abortSignal });
  // Groq answers 400 when the model words a tool call badly. That varies from try to try, so ask once more.
  const res = await ask().catch((e) => { if (whyRules(e) === "PROVIDER_400") return ask(); throw e; });
  // Mastra returns an empty result when time runs out, instead of throwing.
  if (abortSignal.aborted) throw abortSignal.reason;
  return schema.parse((res as { object?: unknown }).object);
}

/** Why the built-in rules wrote the note. Safe to show: never contains the key or the provider's message. */
export function whyRules(error: unknown): string {
  const e = error as { name?: string; message?: string; statusCode?: number; cause?: { statusCode?: number } } | undefined;
  const status = e?.statusCode ?? e?.cause?.statusCode;
  if (/could not find api key/i.test(e?.message ?? "")) return "KEY_MISSING";
  if (status) return `PROVIDER_${status}`;
  if (e?.name === "TimeoutError" || e?.name === "AbortError") return "TIMEOUT";
  if (e?.name === "ZodError") return "BAD_NOTE";
  return "FAILED";
}

export async function writeReport(stats: WeekStats, useAi = true): Promise<{ report: Report; source: "agent" | "rules"; reason?: string; error?: unknown }> {
  const model = process.env.COACH_MODEL?.trim();
  if (!model) return { report: rulesReport(stats), source: "rules", reason: "MODEL_NOT_SET" };
  if (!useAi) return { report: rulesReport(stats), source: "rules", reason: "DAILY_CAP" };
  try {
    return { report: await askAgent(makeCoach(stats, model as Model) as unknown as Agent, "Write this week's note.", reportSchema, model), source: "agent" };
  } catch (error) {
    return { report: rulesReport(stats), source: "rules", reason: whyRules(error), error };
  }
}
