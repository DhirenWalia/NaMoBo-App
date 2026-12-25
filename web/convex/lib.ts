import { ConvexError } from "convex/values";
import type { Doc, Id } from "./_generated/dataModel";
import type { MutationCtx, QueryCtx } from "./_generated/server";

export const DAY_MS = 86_400_000;
/** Families are in India, so a "day" is a calendar day in IST. */
export const dayOf = (ms: number) => new Date(ms + 5.5 * 3_600_000).toISOString().slice(0, 10);

export async function sha256(text: string): Promise<string> {
  const buf = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(text));
  return [...new Uint8Array(buf)].map((b) => b.toString(16).padStart(2, "0")).join("");
}

/** Secrets are generated on the client with a secure random source; only their hash is stored. */
export function checkSecret(s: string) {
  if (!/^[0-9a-f]{64}$/.test(s)) throw new ConvexError("BAD_SECRET");
}

export async function requireFamily(ctx: QueryCtx, familyKey: string): Promise<Doc<"families">> {
  const keyHash = await sha256(familyKey);
  const fam = await ctx.db.query("families").withIndex("by_key", (q) => q.eq("keyHash", keyHash)).unique();
  if (!fam) throw new ConvexError("NO_FAMILY");
  return fam;
}

export async function requireChild(ctx: QueryCtx, familyId: Id<"families">, childId: Id<"children">) {
  const child = await ctx.db.get(childId);
  if (!child || child.familyId !== familyId) throw new ConvexError("NO_CHILD");
  return child;
}

export async function requireParent(ctx: QueryCtx, parentToken: string): Promise<Doc<"families">> {
  const tokenHash = await sha256(parentToken);
  const s = await ctx.db.query("parentSessions").withIndex("by_token", (q) => q.eq("tokenHash", tokenHash)).unique();
  if (!s || s.expiresAt < Date.now()) throw new ConvexError("PARENT_LOCKED");
  const fam = await ctx.db.get(s.familyId);
  if (!fam) throw new ConvexError("PARENT_LOCKED");
  return fam;
}

export async function deleteFamilyData(ctx: MutationCtx, familyId: Id<"families">) {
  for (const table of ["reports", "plans", "phoneDays", "devices", "pairCodes", "parentSessions", "breaks", "children"] as const) {
    const rows = await ctx.db.query(table).withIndex("by_family", (q) => q.eq("familyId", familyId)).collect();
    for (const row of rows) await ctx.db.delete(row._id);
  }
  await ctx.db.delete(familyId);
}
