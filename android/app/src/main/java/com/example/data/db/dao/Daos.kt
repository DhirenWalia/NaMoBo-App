package com.example.data.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.data.db.entity.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ChildDao {
    @Query("SELECT * FROM children ORDER BY createdAt ASC")
    fun observeAll(): Flow<List<ChildProfileEntity>>

    @Query("SELECT * FROM children ORDER BY createdAt ASC")
    suspend fun getAll(): List<ChildProfileEntity>

    @Query("SELECT * FROM children WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ChildProfileEntity?

    @Query("SELECT * FROM children WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ChildProfileEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(child: ChildProfileEntity)

    @Query("DELETE FROM children WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("SELECT * FROM checklists WHERE childId = :childId ORDER BY takenAt DESC LIMIT 1")
    suspend fun getLatestChecklist(childId: String): ChecklistResponseEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChecklist(item: ChecklistResponseEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLevel(record: LevelRecordEntity)

    @Query("SELECT * FROM levels WHERE childId = :childId ORDER BY computedAt DESC")
    fun observeLevels(childId: String): Flow<List<LevelRecordEntity>>

    @Query("SELECT * FROM levels WHERE childId = :childId ORDER BY computedAt DESC LIMIT 1")
    suspend fun getLatestLevel(childId: String): LevelRecordEntity?
}

@Dao
interface AppRuleDao {
    @Query("SELECT * FROM app_rules ORDER BY label ASC")
    fun observeAll(): Flow<List<AppRuleEntity>>

    @Query("SELECT * FROM app_rules")
    suspend fun getAll(): List<AppRuleEntity>

    @Query("SELECT * FROM app_rules WHERE packageName = :pkg LIMIT 1")
    suspend fun getByPackage(pkg: String): AppRuleEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(rules: List<AppRuleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: AppRuleEntity)
}

@Dao
interface UsageDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: KidSessionEntity)

    @Query("SELECT * FROM kid_sessions WHERE id = :id LIMIT 1")
    suspend fun getSession(id: String): KidSessionEntity?

    @Query("SELECT * FROM kid_sessions WHERE childId = :childId ORDER BY startAt DESC")
    fun observeSessions(childId: String): Flow<List<KidSessionEntity>>

    @Query("SELECT * FROM kid_sessions WHERE childId = :childId AND startAt >= :fromMs ORDER BY startAt ASC")
    suspend fun getSessionsSince(childId: String, fromMs: Long): List<KidSessionEntity>

    @Query("SELECT * FROM kid_sessions WHERE childId = :childId AND startAt >= :fromMs AND startAt <= :toMs ORDER BY startAt ASC")
    suspend fun getSessionsInWindow(childId: String, fromMs: Long, toMs: Long): List<KidSessionEntity>

    @Query("SELECT * FROM usage_hourly WHERE childId = :childId AND date = :date")
    fun observeUsageForDate(childId: String, date: String): Flow<List<UsageHourlyEntity>>

    @Query("SELECT * FROM usage_hourly WHERE childId = :childId AND date >= :fromDate AND date <= :toDate")
    suspend fun getUsageInRange(childId: String, fromDate: String, toDate: String): List<UsageHourlyEntity>

    @Query("SELECT * FROM usage_hourly WHERE childId = :childId AND date = :date AND hour = :hour AND packageName = :pkg LIMIT 1")
    suspend fun getHourlyEntry(childId: String, date: String, hour: Int, pkg: String): UsageHourlyEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHourly(entry: UsageHourlyEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHourlyAll(entries: List<UsageHourlyEntity>)

    @Query("SELECT * FROM blocked_attempts WHERE childId = :childId AND date = :date AND packageName = :pkg LIMIT 1")
    suspend fun getBlockedAttempt(childId: String, date: String, pkg: String): BlockedAttemptEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBlockedAttempt(entity: BlockedAttemptEntity)

    @Query("SELECT COALESCE(SUM(count), 0) FROM blocked_attempts WHERE childId = :childId AND date = :date")
    suspend fun getBlockedCountForDate(childId: String, date: String): Int

    @Query("SELECT * FROM day_stats WHERE childId = :childId AND date = :date LIMIT 1")
    suspend fun getDayStat(childId: String, date: String): DayStatEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDayStat(stat: DayStatEntity)

    @Query("DELETE FROM usage_hourly WHERE childId = :childId AND date >= :fromDate AND date <= :toDate")
    suspend fun deleteUsageInRange(childId: String, fromDate: String, toDate: String)
}

@Dao
interface LearningDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertContentAll(items: List<ContentItemEntity>)

    @Query("DELETE FROM content_items")
    suspend fun deleteAllContent()

    @Query("SELECT COUNT(*) FROM content_items")
    suspend fun getContentCount(): Int

    @Query("SELECT MAX(packVersion) FROM content_items")
    suspend fun getMaxPackVersion(): Int?

    @Query("SELECT * FROM content_items")
    suspend fun getAllContent(): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE kind = :kind AND classLevel IN (:classes)")
    suspend fun getContentByKindAndClasses(kind: String, classes: List<Int>): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE kind = :kind")
    suspend fun getContentByKind(kind: String): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE kind = :kind AND lang = :lang AND classLevel IN (:classes)")
    suspend fun getContentByKindLangAndClasses(kind: String, lang: String, classes: List<Int>): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE kind = :kind AND lang = :lang")
    suspend fun getContentByKindAndLang(kind: String, lang: String): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE kind = :kind AND subject = :subject AND classLevel IN (:classes)")
    suspend fun getContentByKindSubjectAndClasses(kind: String, subject: String, classes: List<Int>): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE kind = :kind AND subject = :subject")
    suspend fun getContentByKindSubject(kind: String, subject: String): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE id IN (:ids)")
    suspend fun getContentByIds(ids: List<String>): List<ContentItemEntity>

    @Query("SELECT * FROM content_items WHERE id = :id LIMIT 1")
    suspend fun getContentById(id: String): ContentItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBreak(event: BreakEventEntity)

    @Query("SELECT * FROM break_events WHERE id = :id LIMIT 1")
    suspend fun getBreak(id: String): BreakEventEntity?

    @Query("SELECT * FROM break_events WHERE sessionId = :sessionId")
    suspend fun getBreaksForSession(sessionId: String): List<BreakEventEntity>

    @Query("SELECT * FROM break_events WHERE childId = :childId ORDER BY triggeredAt DESC LIMIT :limit")
    suspend fun getRecentBreaks(childId: String, limit: Int): List<BreakEventEntity>

    @Query("SELECT * FROM break_events WHERE childId = :childId AND triggeredAt >= :fromMs AND triggeredAt <= :toMs")
    suspend fun getBreaksInWindow(childId: String, fromMs: Long, toMs: Long): List<BreakEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAttempt(attempt: AttemptEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadAloudResult(result: ReadAloudResultEntity)

    @Query("SELECT * FROM read_aloud_results WHERE breakId IN (SELECT id FROM break_events WHERE childId = :childId AND triggeredAt >= :fromMs AND triggeredAt <= :toMs)")
    suspend fun getReadAloudInWindow(childId: String, fromMs: Long, toMs: Long): List<ReadAloudResultEntity>

    @Query("SELECT * FROM review_queue WHERE childId = :childId AND remaining > 0")
    suspend fun getPendingReviews(childId: String): List<ReviewQueueEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReview(entry: ReviewQueueEntity)

    @Query("DELETE FROM review_queue WHERE childId = :childId AND itemId = :itemId")
    suspend fun deleteReview(childId: String, itemId: String)

    @Query("SELECT * FROM subject_skills WHERE childId = :childId")
    suspend fun getSkills(childId: String): List<SubjectSkillEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertSkill(skill: SubjectSkillEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertStar(entry: StarLedgerEntity)

    @Query("SELECT COALESCE(SUM(delta), 0) FROM star_ledger WHERE childId = :childId")
    fun observeTotalStars(childId: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(delta), 0) FROM star_ledger WHERE childId = :childId AND date = :date")
    fun observeTodayStars(childId: String, date: String): Flow<Int>

    @Query("SELECT COALESCE(SUM(delta), 0) FROM star_ledger WHERE childId = :childId AND date = :date AND reason IN ('PRACTICE', 'READ_ALOUD')")
    suspend fun getPracticeStarsToday(childId: String, date: String): Int

    @Query("SELECT COALESCE(SUM(delta), 0) FROM star_ledger WHERE childId = :childId AND date = :date")
    suspend fun getStarsForDate(childId: String, date: String): Int
}

@Dao
interface ParentDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheckin(checkin: ParentCheckinEntity)

    @Query("SELECT * FROM parent_checkins ORDER BY at DESC")
    fun observeCheckins(): Flow<List<ParentCheckinEntity>>

    @Query("SELECT * FROM parent_checkins ORDER BY at DESC LIMIT 1")
    suspend fun getLatestCheckin(): ParentCheckinEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsent(record: ConsentRecordEntity)

    @Query("SELECT * FROM consent_records ORDER BY acceptedAt DESC LIMIT 1")
    suspend fun getLatestConsent(): ConsentRecordEntity?

    @Query("SELECT * FROM consent_records ORDER BY acceptedAt DESC LIMIT 1")
    fun observeLatestConsent(): Flow<ConsentRecordEntity?>
}
