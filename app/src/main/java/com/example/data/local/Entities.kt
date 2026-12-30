package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bookmarks",
    indices = [Index(value = ["url"], unique = true)],
)
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "saved_extracts")
data class SavedExtractEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val url: String,
    val title: String,
    val modeName: String,
    val content: String,
    val byteSize: Int,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val downloadManagerId: Long,
    val fileName: String,
    val url: String,
    val mimeType: String,
    val status: String = "RUNNING",
    val localUri: String? = null,
    val bytesTotal: Long = -1L,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "site_overrides")
data class SiteOverrideEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val hostPattern: String, // e.g. "example.com" or "*" for all sites
    val kind: String, // "CSS" or "JS"
    val content: String,
    val enabled: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
)
