package com.example.data

import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntity
import com.example.data.local.SavedExtractDao
import com.example.data.local.SavedExtractEntity
import com.example.data.local.SettingsDataStore
import com.example.model.BrowserSettings
import com.example.model.OutputMode
import com.example.model.SearchEngine
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow

class BrowserRepository(
    private val bookmarkDao: BookmarkDao,
    private val historyDao: HistoryDao,
    private val savedExtractDao: SavedExtractDao,
    private val settingsDataStore: SettingsDataStore,
) {
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val recentHistory: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    val savedExtracts: Flow<List<SavedExtractEntity>> = savedExtractDao.observeAll()
    val settings: Flow<BrowserSettings> = settingsDataStore.settingsFlow

    suspend fun toggleBookmark(url: String, title: String): Boolean {
        return if (bookmarkDao.existsByUrl(url)) {
            bookmarkDao.deleteByUrl(url)
            false
        } else {
            bookmarkDao.insert(BookmarkEntity(url = url, title = title.ifBlank { url }))
            true
        }
    }

    suspend fun addBookmark(url: String, title: String) {
        bookmarkDao.insert(BookmarkEntity(url = url, title = title.ifBlank { url }))
    }

    suspend fun deleteBookmark(id: Long) = bookmarkDao.deleteById(id)

    suspend fun recordVisit(url: String, title: String) {
        if (url.isBlank() || url.startsWith("about:") || url.startsWith("data:")) return
        historyDao.insert(
            HistoryEntity(
                url = url,
                title = title.ifBlank { url },
                visitedAt = System.currentTimeMillis(),
            ),
        )
    }

    suspend fun deleteHistoryItem(id: Long) = historyDao.deleteById(id)

    suspend fun clearHistory() = historyDao.clearAll()

    suspend fun saveExtract(url: String, title: String, mode: OutputMode, content: String) {
        savedExtractDao.insert(
            SavedExtractEntity(
                url = url,
                title = title.ifBlank { url },
                modeName = mode.name,
                content = content,
                byteSize = content.toByteArray(Charsets.UTF_8).size,
            ),
        )
    }

    suspend fun deleteExtract(id: Long) = savedExtractDao.deleteById(id)

    suspend fun clearExtracts() = savedExtractDao.clearAll()

    suspend fun setSearchEngine(engine: SearchEngine) = settingsDataStore.setSearchEngine(engine)
    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)
    suspend fun setTrackerShield(enabled: Boolean) = settingsDataStore.setTrackerShield(enabled)
    suspend fun setJavaScript(enabled: Boolean) = settingsDataStore.setJavaScript(enabled)
    suspend fun setForceDarkWebPages(enabled: Boolean) = settingsDataStore.setForceDarkWebPages(enabled)
    suspend fun setDefaultDesktopMode(enabled: Boolean) = settingsDataStore.setDefaultDesktopMode(enabled)
    suspend fun setBlockThirdPartyCookies(enabled: Boolean) = settingsDataStore.setBlockThirdPartyCookies(enabled)
}
