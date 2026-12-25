import { defineSchema, defineTable } from "convex/server";
import { v } from "convex/values";
import { TOPIC_IDS } from "./plan";

export const subject = v.union(
  v.literal("MATHS"),
  v.literal("ENGLISH"),
  v.literal("EVS"),
);

const step = v.union(v.literal(-1), v.literal(0), v.literal(1));
const topic = v.union(...TOPIC_IDS.map((t) => v.literal(t)));

// Privacy rule: no names, voices, transcripts or contact details are ever stored here.
// A child is a slot number, an avatar, a school class and, if the parent adds it, an age. Nicknames stay in the browser or phone.
export default defineSchema({
  families: defineTable({
    keyHash: v.string(),
    demo: v.boolean(),
    pinSalt: v.string(),
    pinHash: v.string(),
    pinFails: v.number(),
    pinLockedUntil: v.number(),
    gapMinutes: v.number(),
    createdAt: v.number(),
  })
    .index("by_key", ["keyHash"])
    .index("by_demo", ["demo", "createdAt"]),

  children: defineTable({
    familyId: v.id("families"),
    slot: v.number(),
    avatar: v.string(),
    classLevel: v.number(),
    age: v.optional(v.number()),
    stars: v.number(),
    focusSubject: v.optional(subject),
  }).index("by_family", ["familyId", "slot"]),

  breaks: defineTable({
    familyId: v.id("families"),
    childId: v.id("children"),
    subject,
    level: v.number(),
    prompt: v.string(),
    options: v.array(v.string()),
    answer: v.string(),
    hint: v.string(),
    tried: v.array(v.string()),
    outcome: v.union(v.literal("OPEN"), v.literal("CORRECT"), v.literal("LEARNED")),
    stars: v.number(),
    startedAt: v.number(),
    completedAt: v.optional(v.number()),
    day: v.string(),
  })
    .index("by_child", ["childId", "startedAt"])
    .index("by_family", ["familyId"]),

  parentSessions: defineTable({
    familyId: v.id("families"),
    tokenHash: v.string(),
    expiresAt: v.number(),
  })
    .index("by_token", ["tokenHash"])
    .index("by_family", ["familyId"])
    .index("by_expiry", ["expiresAt"]),

  pairCodes: defineTable({
    familyId: v.id("families"),
    codeHash: v.string(),
    expiresAt: v.number(),
  })
    .index("by_code", ["codeHash"])
    .index("by_family", ["familyId"])
    .index("by_expiry", ["expiresAt"]),

  devices: defineTable({
    familyId: v.id("families"),
    tokenHash: v.string(),
    pairedAt: v.number(),
    lastSeenAt: v.number(),
  })
    .index("by_token", ["tokenHash"])
    .index("by_family", ["familyId"]),

  // One row per child, device and day. The phone resends whole days, so syncing twice is harmless.
  phoneDays: defineTable({
    familyId: v.id("families"),
    childId: v.id("children"),
    deviceId: v.id("devices"),
    day: v.string(),
    funMinutes: v.number(),
    learningMinutes: v.number(),
    blockedAttempts: v.number(),
    breaksDone: v.number(),
    firstTryCorrect: v.number(),
    stars: v.number(),
  })
    .index("by_child_day", ["childId", "day"])
    .index("by_device_child_day", ["deviceId", "childId", "day"])
    .index("by_family", ["familyId"]),

  // What to ask each child this week. `plan` is missing while it is being written.
  plans: defineTable({
    familyId: v.id("families"),
    childId: v.id("children"),
    source: v.optional(v.union(v.literal("agent"), v.literal("rules"))),
    plan: v.optional(v.object({
      mix: v.object({ MATHS: v.number(), ENGLISH: v.number(), EVS: v.number() }),
      step: v.object({ MATHS: step, ENGLISH: step, EVS: step }),
      topics: v.array(topic),
      short: v.boolean(),
      reason: v.string(),
    })),
    createdAt: v.number(),
  })
    .index("by_child", ["childId", "createdAt"])
    .index("by_family", ["familyId"])
    .index("by_time", ["createdAt"]),

  reports: defineTable({
    familyId: v.id("families"),
    childId: v.id("children"),
    status: v.union(v.literal("WRITING"), v.literal("READY")),
    source: v.optional(v.union(v.literal("agent"), v.literal("rules"))),
    summary: v.optional(v.string()),
    win: v.optional(v.string()),
    tip: v.optional(v.string()),
    focusSubject: v.optional(subject),
    createdAt: v.number(),
  })
    .index("by_child", ["childId", "createdAt"])
    .index("by_family", ["familyId"])
    .index("by_time", ["createdAt"]),
});
