package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.example.data.db.dao.*
import com.example.data.db.entity.*

@Database(
    entities = [
        ChildProfileEntity::class,
        ChecklistResponseEntity::class,
        LevelRecordEntity::class,
        AppRuleEntity::class,
        KidSessionEntity::class,
        UsageHourlyEntity::class,
        BreakEventEntity::class,
        AttemptEntity::class,
        ReadAloudResultEntity::class,
        ReviewQueueEntity::class,
        SubjectSkillEntity::class,
        StarLedgerEntity::class,
        BlockedAttemptEntity::class,
        ParentCheckinEntity::class,
        ConsentRecordEntity::class,
        ContentItemEntity::class,
        DayStatEntity::class
    ],
    version = 2,
    exportSchema = true
)
abstract class NamoboDatabase : RoomDatabase() {
    abstract fun childDao(): ChildDao
    abstract fun appRuleDao(): AppRuleDao
    abstract fun usageDao(): UsageDao
    abstract fun learningDao(): LearningDao
    abstract fun parentDao(): ParentDao

    companion object {
        @Volatile
        private var INSTANCE: NamoboDatabase? = null

        private val MIGRATION_1_2 = object : androidx.room.migration.Migration(1, 2) {
            override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE children ADD COLUMN birthYear INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE children ADD COLUMN birthMonth INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): NamoboDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    NamoboDatabase::class.java,
                    "namobo.db"
                ).addMigrations(MIGRATION_1_2)
                    .fallbackToDestructiveMigration(dropAllTables = false)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
