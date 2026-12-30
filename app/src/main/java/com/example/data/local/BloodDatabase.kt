package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        BookmarkEntity::class,
        HistoryEntity::class,
        SavedExtractEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class BloodDatabase : RoomDatabase() {
    abstract fun bookmarkDao(): BookmarkDao
    abstract fun historyDao(): HistoryDao
    abstract fun savedExtractDao(): SavedExtractDao

    companion object {
        @Volatile
        private var instance: BloodDatabase? = null

        fun getInstance(context: Context): BloodDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    BloodDatabase::class.java,
                    "blood_browser.db",
                ).build().also { instance = it }
            }
        }
    }
}
