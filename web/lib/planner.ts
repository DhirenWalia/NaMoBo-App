import { Agent } from "@mastra/core/agent";
import { createTool } from "@mastra/core/tools";
import { z } from "zod";
import { type Profile, TOPIC_IDS } from "../convex/plan";
import { askAgent, whyRules, type Model } from "./coach";

const share = z.number().describe("Percent of questions. The three shares add up to 100");
const level = z.enum(["easier", "same", "harder"]);
export const planSchema = z.object({
  mathsShare: share, englishShare: share, evsShare: share,
  mathsLevel: level, englishLevel: level, evsLevel: level,
  topics: z.array(z.enum(TOPIC_IDS as [string, ...string[]])).describe("One to three topic ids to practise most"),
  reason: z.string().describe("One or two short sentences telling the parent why, without any numbers"),
});

export function makePlanner(profile: Profile, model: Model) {
  const getProfile = createTool({
    id: "get-child-profile",
    description: "Returns this child's class, age, phone use, results by subject, and the topics to choose from with any results so far.",
    inputSchema: z.object({}),
    // Only topics that can be chosen, and results only where there are some, to keep the request small.
    execute: async () => ({ ...profile, topics: profile.topics.filter((t) => t.available > 0).map(({ topic, subject, questions, firstTry }) => (questions ? { topic, subject, questions, firstTry } : { topic, subject })) }),
  });
  return new Agent({
    id: "question-planner",
    name: "Question planner",
    model,
    tools: { "get-child-profile": getProfile },
    instructions: `You plan next week's learning-break questions for one primary-school child in India.
Always call the get-child-profile tool first, and use only what it returns.
You never write questions. The app picks random ones from a checked bank to match your plan.
Decide what percent of questions each of Maths, English and EVS gets, whether each subject should be easier, the same or harder, and one to three topics to practise most.
Give more to subjects and topics with a low share of first-try answers, but keep every subject in the plan. If a subject has fewer than 4 answers, keep its level the same. Don't make a subject easier when most of its first tries are right, unless phoneUse is HEAVY or the child is young for the class.
Only choose topics from the list.
If phoneUse is HEAVY, breaks come often, so prefer easier questions that feel quick and kind. Never make them harder.
A child usually starts Class 1 at age 6. If the child is younger than usual for the class, prefer easier.
If parentFocus is set, give that subject the largest share.
Give the reason in simple English, for the parent. Be warm, never blame, never diagnose, never use the word "addiction", and use no numbers. Call the child "your child".`,
  });
}

const STEP = { easier: -1, same: 0, harder: 1 } as const;

/** Null means the built-in rules should write the plan. */
export async function writePlan(profile: Profile) {
  const model = process.env.COACH_MODEL?.trim();
  if (!model) return { plan: null, reason: "MODEL_NOT_SET" };
  try {
    const p = await askAgent(makePlanner(profile, model as Model), "Plan this child's questions for the week.", planSchema, model);
    return { plan: {
      mix: { MATHS: p.mathsShare, ENGLISH: p.englishShare, EVS: p.evsShare },
      step: { MATHS: STEP[p.mathsLevel], ENGLISH: STEP[p.englishLevel], EVS: STEP[p.evsLevel] },
      topics: p.topics, reason: p.reason,
    } };
  } catch (error) {
    return { plan: null, reason: whyRules(error), error };
  }
}
