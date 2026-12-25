import { httpRouter } from "convex/server";
import { ConvexError } from "convex/values";
import { internal } from "./_generated/api";
import { httpAction } from "./_generated/server";

const http = httpRouter();
const json = (body: unknown, status = 200) => new Response(JSON.stringify(body), { status, headers: { "Content-Type": "application/json" } });

function failure(e: unknown) {
  if (e instanceof ConvexError) return json({ error: e.data }, e.data === "NOT_PAIRED" ? 401 : 400);
  // Wrong shapes fail Convex's argument validation; don't echo details back.
  return json({ error: "BAD_REQUEST" }, 400);
}

http.route({
  path: "/phone/pair", method: "POST",
  handler: httpAction(async (ctx, req) => {
    try {
      const b = await req.json();
      return json(await ctx.runMutation(internal.devices.pair, { code: b.code, deviceToken: b.deviceToken }));
    } catch (e) { return failure(e); }
  }),
});

http.route({
  path: "/phone/sync", method: "POST",
  handler: httpAction(async (ctx, req) => {
    try {
      const deviceToken = (req.headers.get("Authorization") ?? "").replace(/^Bearer /, "");
      const b = await req.json();
      return json(await ctx.runMutation(internal.devices.sync, { deviceToken, days: b.days }));
    } catch (e) { return failure(e); }
  }),
});

export default http;
