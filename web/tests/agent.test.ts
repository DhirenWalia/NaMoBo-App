import { createServer } from "node:http";
import type { AddressInfo } from "node:net";
import { expect, it } from "vitest";
import { makeCoach, noteOptions } from "../lib/coach";
import type { WeekStats } from "../convex/stats";

const stats: WeekStats = { classLevel: 2, hasPhoneData: false, questions: 10, firstTry: 4, funMinutes: 0, learningMinutes: 0, blockedAttempts: 0, byDay: [], bySubject: [{ subject: "MATHS", questions: 10, firstTry: 4 }] };
const note = { summary: "Ten questions this week.", win: "Kept trying.", tip: "Count steps together.", focusSubject: "MATHS" };

// A stand-in for the model provider, so the real Mastra agent, tool call and schema are exercised without a key.
it.each(["openai/any", "groq/any"])("runs the Mastra agent for %s: calls the stats tool, then returns a valid note", async (name) => {
  const requests: any[] = [];
  const server = createServer((req, res) => {
    let raw = ""; req.on("data", (d) => (raw += d)); req.on("end", () => {
      const body = JSON.parse(raw); requests.push(body);
      const first = !body.messages.some((m: any) => m.role === "tool");
      // Like the real model, use the tool name written in the instructions. Like Groq, refuse one that isn't in the list.
      const tool = /call the (\S+) tool/.exec(JSON.stringify(body.messages[0].content))?.[1];
      if (!body.tools?.some((t: any) => t.function.name === tool)) { res.writeHead(400, { "Content-Type": "application/json" }); return res.end(JSON.stringify({ error: { message: `${tool} was not in request.tools` } })); }
      const message = first ? { role: "assistant", content: null, tool_calls: [{ id: "c1", type: "function", function: { name: tool, arguments: "{}" } }] } : { role: "assistant", content: JSON.stringify(note) };
      res.writeHead(200, { "Content-Type": "application/json" });
      res.end(JSON.stringify({ id: "x", object: "chat.completion", created: 1, model: "fake", choices: [{ index: 0, message, finish_reason: first ? "tool_calls" : "stop" }], usage: { prompt_tokens: 1, completion_tokens: 1, total_tokens: 2 } }));
    });
  });
  await new Promise<void>((r) => server.listen(0, "127.0.0.1", r));
  try {
    const url = `http://127.0.0.1:${(server.address() as AddressInfo).port}/v1`;
    const res = await makeCoach(stats, { id: "test/fake", url, apiKey: "none" } as never).generate("Write this week's note.", noteOptions(name));
    expect(res.object).toEqual(note);
    expect(requests).toHaveLength(2);
    // Groq refuses a request that has both tools and a response format.
    expect(requests.some((r) => r.response_format)).toBe(!name.startsWith("groq/"));
    const toolReply = requests[1].messages.find((m: any) => m.role === "tool");
    expect(JSON.stringify(toolReply)).toContain("suggestedFocus");
  } finally { server.close(); }
}, 20_000);
