import { defineSchema, defineTable } from "convex/server";
import { v } from "convex/values";

export const subject = v.union(
  v.literal("MATHS"),
  v.literal("ENGLISH"),
  v.literal("EVS"),
);

// Privacy rule: no names, voices, transcripts or contact details are ever stored here.
// A child is a slot number, an avatar and a school class. Nicknames stay in the browser or phone.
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
