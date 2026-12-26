import { afterEach, expect, it, vi } from "vitest";
import { writeReport } from "../lib/coach";
import { writePlan } from "../lib/planner";
import type { Profile } from "../convex/plan";
import type { WeekStats } from "../convex/stats";

const stats: WeekStats = { classLevel: 2, hasPhoneData: false, questions: 10, firstTry: 4, funMinutes: 0, learningMinutes: 0, blockedAttempts: 0, byDay: [], bySubject: [{ subject: "MATHS", questions: 10, firstTry: 4 }] };
const note = { summary: "Ten questions this week.", win: "Kept trying.", tip: "Count steps together.", focusSubject: "MATHS" };

afterEach(() => { vi.unstubAllGlobals(); vi.unstubAllEnvs(); });

// A stand-in for the provider, so the real Mastra agent, tool call and schema run without a key. It is as strict as Groq.
function fakeGroq(final: object) {
  vi.stubEnv("COACH_MODEL", "groq/openai/gpt-oss-120b"); vi.stubEnv("GROQ_API_KEY", "none");
  const requests: any[] = [];
  const reply = (status: number, body: object) => new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });
  const real = globalThis.fetch;
  vi.stubGlobal("fetch", async (input: any, init: any) => {
    if (!String(input?.url ?? input).startsWith("https://api.groq.com/")) return real(input, init);
    const body = JSON.parse(init.body); requests.push(body);
    if (body.tools?.length && body.response_format) return reply(400, { error: { message: "tools with a response format" } });
    let message: object;
    if (body.tools?.length && !body.messages.some((m: any) => m.role === "tool")) {
      // Like the real model, use the tool name written in the instructions.
      const tool = /call the (\S+) tool/.exec(JSON.stringify(body.messages[0].content))?.[1];
      if (!body.tools.some((t: any) => t.function.name === tool)) return reply(400, { error: { message: `${tool} was not in request.tools` } });
      message = { role: "assistant", content: null, tool_calls: [{ id: "c1", type: "function", function: { name: tool, arguments: "{}" } }] };
    } else if (body.tools?.length) {
      if (JSON.stringify(body.messages[0].content).includes("JSON schema")) return reply(400, { error: { message: "json was not in request.tools" } });
      message = { role: "assistant", content: "Ten questions this week. Kept trying. Count steps together. Focus: Maths." };
    } else message = { role: "assistant", content: JSON.stringify(final) };
    const finish_reason = "tool_calls" in message ? "tool_calls" : "stop";
    if (body.stream) {
      const chunk = (delta: object, reason: string | null) => `data: ${JSON.stringify({ id: "x", object: "chat.completion.chunk", created: 1, model: "fake", choices: [{ index: 0, delta, finish_reason: reason }] })}\n\n`;
      return new Response(chunk(message, null) + chunk({}, finish_reason) + "data: [DONE]\n\n", { headers: { "Content-Type": "text/event-stream" } });
    }
    return reply(200, { id: "x", object: "chat.completion", created: 1, model: "fake", choices: [{ index: 0, message, finish_reason }], usage: { prompt_tokens: 1, completion_tokens: 1, total_tokens: 2 } });
  });
  return requests;
}

it("runs the Mastra planner on Groq: reads the profile with a tool, then formats the plan", async () => {
  const profile: Profile = { classLevel: 2, age: 7, phoneUse: "HEAVY", parentFocus: null, subjects: [{ subject: "MATHS", questions: 10, firstTry: 4 }], topics: [{ topic: "ADDING", subject: "MATHS", available: 5, questions: 4, firstTry: 1 }, { topic: "TIMES", subject: "MATHS", available: 0, questions: 0, firstTry: 0 }] };
  const requests = fakeGroq({ mathsShare: 50, englishShare: 30, evsShare: 20, mathsLevel: "easier", englishLevel: "same", evsLevel: "harder", topics: ["ADDING"], reason: "Adding needs practice." });
  expect(await writePlan(profile)).toEqual({ plan: { mix: { MATHS: 50, ENGLISH: 30, EVS: 20 }, step: { MATHS: -1, ENGLISH: 0, EVS: 1 }, topics: ["ADDING"], reason: "Adding needs practice." } });
  expect(JSON.stringify(requests[1].messages.find((m: any) => m.role === "tool"))).toContain("HEAVY");
  expect(JSON.stringify(requests[1].messages.find((m: any) => m.role === "tool"))).not.toContain("TIMES");
  expect(requests.map((r) => r.reasoning_effort)).toEqual(["low", "low", "low"]);
  fakeGroq({ mathsShare: "lots" });
  expect((await writePlan(profile)).plan).toBe(null);
}, 20_000);
it("runs the Mastra agent on Groq: reads the stats with a tool, then formats the note without one", async () => {
  const requests = fakeGroq(note);
  const res = await writeReport(stats);
  expect(res).toEqual({ report: note, source: "agent" });
  expect(requests).toHaveLength(3);
  expect(JSON.stringify(requests[1].messages.find((m: any) => m.role === "tool"))).toContain("suggestedFocus");
  expect(requests[2].tools ?? []).toHaveLength(0);
}, 20_000);
