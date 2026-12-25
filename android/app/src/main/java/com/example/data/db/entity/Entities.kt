package com.example.data.db.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "children")
data class ChildProfileEntity(
    @PrimaryKey val id: String,
    val nickname: String,
    val avatarId: Int,
    val age: Int,
    val birthYear: Int = 0,
    val birthMonth: Int = 0,
    val classLevel: Int,
    val learningLanguage: String, // "en" or "hi"
    val weakSubjectsCsv: String,  // e.g. "MATHS,HINDI"
    val topicsCsv: String,        // e.g. "MUL,FRA"
    val skillsCsv: String,        // e.g. "READING_ALOUD,MATHS_FACTS"
    val mainUsesCsv: String,      // e.g. "CARTOONS,GAMES"
    val parentCanHelp: Boolean,
    val dailyEstimate: String,    // UNDER_1H, H1_2, H2_4, OVER_4H
    val createdAt: Long,
    val assent: String? = null,   // YES, NO, or null if not asked yet
    val observationStart: String? = null, // yyyy-MM-dd
    val observationSkipped: Boolean = false,
    val currentLevel: String = "YELLOW",  // GREEN, YELLOW, ORANGE, RED
    val currentScore: Double = 0.0,
    val isProvisional: Boolean = true,
    val levelSince: String? = null,       // yyyy-MM-dd
    val nextRecheckAt: String? = null,    // yyyy-MM-dd
    val baselineFunMinutes: Double = 120.0,
    val parentGapAdjust: Int = 0,
    val nightRestOn: Boolean = false,
    val nightStart: String = "20:00",
    val nightEnd: String = "06:00",
    val funBudgetOn: Boolean = false,
    val extraBudgetMinutesDate: String? = null,
    val extraBudgetMinutes: Int = 0,
    val breakCounter: Int = 0,
    val lastReadAloudLang: String? = null,
    val syncedAt: Long? = null
)

@Entity(tableName = "checklists", indices = [Index("childId")])
data class ChecklistResponseEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val answersCsv: String, // 10 integers 0..3
    val score: Int,
    val takenAt: Long,
    val syncedAt: Long? = null
)

@Entity(tableName = "levels", indices = [Index("childId")])
data class LevelRecordEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val level: String,
    val score: Double,
    val subScoresJson: String,
    val isProvisional: Boolean,
    val windowStart: String,
    val windowEnd: String,
    val computedAt: Long,
    val reason: String, // PROVISIONAL, FIRST, RECHECK, DEMO
    val syncedAt: Long? = null
)

@Entity(tableName = "app_rules")
data class AppRuleEntity(
    @PrimaryKey val packageName: String,
    val label: String,
    val rule: String, // FUN, LEARNING, BLOCKED
    val updatedAt: Long
)

@Entity(tableName = "kid_sessions", indices = [Index("childId")])
data class KidSessionEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val startAt: Long,
    val endAt: Long? = null,
    val endReason: String? = null, // PARENT_STOP, REBOOT_CLOSED, DELETED
    val observation: Boolean = true,
    val syncedAt: Long? = null
)

@Entity(
    tableName = "usage_hourly",
    primaryKeys = ["childId", "date", "hour", "packageName"]
)
data class UsageHourlyEntity(
    val childId: String,
    val date: String, // yyyy-MM-dd
    val hour: Int,    // 0..23
    val packageName: String,
    val category: String, // FUN, LEARNING, BLOCKED, OTHER
    val seconds: Int
)

@Entity(tableName = "break_events", indices = [Index("childId"), Index("sessionId")])
data class BreakEventEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val sessionId: String,
    val source: String, // BREAK, PRACTICE
    val kind: String,   // QUIZ, PUZZLE, READ_ALOUD
    val format: String, // MCQ, NUMBER, PATTERN, ODD_ONE_OUT, SEQUENCE, READ_ALOUD
    val itemId: String,
    val subject: String,
    val classLevel: Int,
    val difficulty: Int,
    val isReview: Boolean,
    val triggeredAt: Long,
    val completedAt: Long? = null,
    val tries: Int = 0,
    val outcome: String? = null, // CORRECT, FAILED_PAUSED, NO_AUDIO, DISMISSED
    val stars: Int = 0,
    val mediaNotPaused: Boolean = false,
    val configVersion: Int = 1,
    val syncedAt: Long? = null
)

@Entity(tableName = "attempts", indices = [Index("breakId")])
data class AttemptEntity(
    @PrimaryKey val id: String,
    val breakId: String,
    val tryNo: Int,
    val answer: String,
    val correct: Boolean,
    val inputMode: String, // TAP, KEYPAD, VOICE
    val responseMs: Long
)

@Entity(tableName = "read_aloud_results", indices = [Index("breakId")])
data class ReadAloudResultEntity(
    @PrimaryKey val id: String,
    val breakId: String,
    val itemId: String,
    val attemptNo: Int,
    val accuracy: Double,
    val missedWordsCsv: String,
    val recognizer: String, // ON_DEVICE, ONLINE
    val syncedAt: Long? = null
)

@Entity(tableName = "review_queue", primaryKeys = ["childId", "itemId"])
data class ReviewQueueEntity(
    val childId: String,
    val itemId: String,
    val firstBreakNo: Int,
    val nextDueBreakNo: Int,
    val remaining: Int
)

@Entity(tableName = "subject_skills", primaryKeys = ["childId", "subject"])
data class SubjectSkillEntity(
    val childId: String,
    val subject: String, // MATHS, ENGLISH, HINDI, EVS, READING
    val difficulty: Int,
    val firstTryStreak: Int,
    val struggleStreak: Int
)

@Entity(tableName = "star_ledger", indices = [Index("childId")])
data class StarLedgerEntity(
    @PrimaryKey val id: String,
    val childId: String,
    val date: String,
    val at: Long,
    val delta: Int,
    val reason: String // BREAK, PRACTICE, READ_ALOUD
)

@Entity(tableName = "blocked_attempts", primaryKeys = ["childId", "date", "packageName"])
data class BlockedAttemptEntity(
    val childId: String,
    val date: String,
    val packageName: String,
    val count: Int
)

@Entity(tableName = "parent_checkins")
data class ParentCheckinEntity(
    @PrimaryKey val id: String,
    val weekStart: String,
    val fights: Int,
    val sleep: Int,
    val outdoorPlay: Int,
    val at: Long,
    val syncedAt: Long? = null
)

@Entity(tableName = "consent_records")
data class ConsentRecordEntity(
    @PrimaryKey val id: String,
    val version: Int,
    val parentName: String,
    val relationship: String,
    val itemsCsv: String,
    val acceptedAt: Long,
    val withdrawnAt: Long? = null
)

@Entity(tableName = "content_items", indices = [Index("classLevel", "kind", "lang")])
data class ContentItemEntity(
    @PrimaryKey val id: String,
    val kind: String,
    val format: String,
    val subject: String,
    val classLevel: Int,
    val lang: String,
    val topic: String,
    val difficulty: Int,
    val prompt: String,
    val ttsText: String?,
    val optionsJson: String, // JSON array string
    val answer: String,
    val hint: String?,
    val explanation: String?,
    val speakable: Boolean,
    val reviewed: Boolean,
    val text: String?,
    val source: String,
    val packVersion: Int
)

@Entity(tableName = "day_stats", primaryKeys = ["childId", "date"])
data class DayStatEntity(
    val childId: String,
    val date: String,
    val trackingGapSeconds: Int = 0,
    val mediaNotPausedCount: Int = 0
)
