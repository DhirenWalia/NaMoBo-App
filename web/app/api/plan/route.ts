import * as Sentry from "@sentry/nextjs";
import { ConvexHttpClient } from "convex/browser";
import { ConvexError } from "convex/values";
import { z } from "zod";
import { api } from "@/convex/_generated/api";
import type { Id } from "@/convex/_generated/dataModel";
import { writePlan } from "@/lib/planner";

export const runtime = "nodejs";
export const maxDuration = 45;

const body = z.object({ familyKey: z.string().length(64), childId: z.string().max(64), parentToken: z.string().length(64).optional() });

export async function POST(req: Request) {
  const parsed = body.safeParse(await req.json().catch(() => null));
  if (!parsed.success) return Response.json({ error: "BAD_REQUEST" }, { status: 400 });
  const { familyKey, childId, parentToken } = parsed.data;
  const convex = new ConvexHttpClient(process.env.NEXT_PUBLIC_CONVEX_URL!);
  try {
    // Convex checks the family and the limits before any model is called.
    const start = await convex.mutation(api.plans.begin, { familyKey, childId: childId as Id<"children">, parentToken });
    if (!start.ok) return Response.json({ error: "WAIT", waitSeconds: start.waitSeconds }, { status: 429 });
    const { plan, reason, error } = start.skipAi ? { plan: null, reason: start.skipAi, error: undefined } : await writePlan(start.profile);
    if (error) {
      console.error("Planner used the built-in rules:", reason, (error as Error).message);
      Sentry.captureException(error);
    }
    await convex.mutation(api.plans.save, { familyKey, planId: start.planId, plan });
    return Response.json({ ok: true, source: plan ? "agent" : "rules", reason });
  } catch (e) {
    if (e instanceof ConvexError) return Response.json({ error: e.data }, { status: e.data === "PARENT_LOCKED" ? 401 : 400 });
    Sentry.captureException(e);
    return Response.json({ error: "FAILED" }, { status: 500 });
  } finally {
    // A serverless function can stop right after it answers, so send any error report first.
    await Sentry.flush(2000);
  }
}
