package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

private val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `downloads` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `downloadManagerId` INTEGER NOT NULL,
                `fileName` TEXT NOT NULL,
                `url` TEXT NOT NULL,
                `mimeType` TEXT NOT NULL,
                `status` TEXT NOT NULL,
                `localUri` TEXT,
                `bytesTotal` INTEGER NOT NULL,
                `createdAt` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

private val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS `site_overrides` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `name` TEXT NOT NULL,
                `hostPattern` TEXT NOT NULL,
                `kind` TEXT NOT NULL,
                `content` TEXT NOT NULL,
                `enabled` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL
            )
            """.trimIndent(),
        )
    }
}

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        SavedExtractEntity::class,
        DownloadEntity::class,
        SiteOverrideEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class BloodDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun savedExtractDao(): SavedExtractDao
    abstract fun downloadDao(): DownloadDao
    abstract fun siteOverrideDao(): SiteOverrideDao

    companion object {
        @Volatile
        private var instance: BloodDatabase? = null

        fun getInstance(context: Context): BloodDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BloodDatabase::class.java,
                    "blood_browser.db",
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
