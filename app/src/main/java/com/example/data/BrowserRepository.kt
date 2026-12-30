package com.example.data

import com.example.data.local.BookmarkDao
import com.example.data.local.BookmarkEntity
import com.example.data.local.DownloadDao
import com.example.data.local.DownloadEntity
import com.example.data.local.HistoryDao
import com.example.data.local.HistoryEntity
import com.example.data.local.SavedExtractDao
import com.example.data.local.SavedExtractEntity
import com.example.data.local.SettingsDataStore
import com.example.data.local.SiteOverrideDao
import com.example.data.local.SiteOverrideEntity
import com.example.model.BrowserSettings
import com.example.model.OutputMode
import com.example.model.SearchEngine
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow

class BrowserRepository(
    private val bookmarkDao: BookmarkDao,
    private val historyDao: HistoryDao,
    private val savedExtractDao: SavedExtractDao,
    private val downloadDao: DownloadDao,
    private val siteOverrideDao: SiteOverrideDao,
    private val settingsDataStore: SettingsDataStore,
) {
    val bookmarks: Flow<List<BookmarkEntity>> = bookmarkDao.observeAll()
    val history: Flow<List<HistoryEntity>> = historyDao.observeAll()
    val recentHistory: Flow<List<HistoryEntity>> = historyDao.observeRecent()
    val savedExtracts: Flow<List<SavedExtractEntity>> = savedExtractDao.observeAll()
    val downloads: Flow<List<DownloadEntity>> = downloadDao.observeAll()
    val siteOverrides: Flow<List<SiteOverrideEntity>> = siteOverrideDao.observeAll()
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

    suspend fun recordDownload(
        dmId: Long,
        fileName: String,
        url: String,
        mimeType: String,
    ) {
        downloadDao.insert(
            DownloadEntity(
                downloadManagerId = dmId,
                fileName = fileName,
                url = url,
                mimeType = mimeType,
                status = "RUNNING",
            ),
        )
    }

    suspend fun updateDownloadStatus(dmId: Long, status: String, localUri: String?, bytesTotal: Long) {
        downloadDao.updateStatus(dmId, status, localUri, bytesTotal)
    }

    suspend fun deleteDownload(id: Long) = downloadDao.deleteById(id)

    suspend fun clearDownloads() = downloadDao.clearAll()

    suspend fun upsertSiteOverride(
        id: Long = 0,
        name: String,
        hostPattern: String,
        kind: String,
        content: String,
        enabled: Boolean = true,
    ): Long = siteOverrideDao.upsert(
        SiteOverrideEntity(
            id = id,
            name = name.ifBlank { "Untitled Override" },
            hostPattern = hostPattern.trim().lowercase().ifBlank { "*" },
            kind = if (kind.equals("JS", true)) "JS" else "CSS",
            content = content,
            enabled = enabled,
            updatedAt = System.currentTimeMillis(),
        ),
    )

    suspend fun getEnabledSiteOverrides(): List<SiteOverrideEntity> = siteOverrideDao.getAllEnabled()

    suspend fun setSiteOverrideEnabled(id: Long, enabled: Boolean) = siteOverrideDao.setEnabled(id, enabled)

    suspend fun deleteSiteOverride(id: Long) = siteOverrideDao.deleteById(id)

    suspend fun setSearchEngine(engine: SearchEngine) = settingsDataStore.setSearchEngine(engine)
    suspend fun setThemeMode(mode: ThemeMode) = settingsDataStore.setThemeMode(mode)
    suspend fun setTrackerShield(enabled: Boolean) = settingsDataStore.setTrackerShield(enabled)
    suspend fun setJavaScript(enabled: Boolean) = settingsDataStore.setJavaScript(enabled)
    suspend fun setForceDarkWebPages(enabled: Boolean) = settingsDataStore.setForceDarkWebPages(enabled)
    suspend fun setDefaultDesktopMode(enabled: Boolean) = settingsDataStore.setDefaultDesktopMode(enabled)
    suspend fun setBlockThirdPartyCookies(enabled: Boolean) = settingsDataStore.setBlockThirdPartyCookies(enabled)
    suspend fun setTextZoomPercent(percent: Int) = settingsDataStore.setTextZoomPercent(percent)
    suspend fun setCosmeticAdBlock(enabled: Boolean) = settingsDataStore.setCosmeticAdBlock(enabled)
    suspend fun addCustomBlockedDomain(domain: String) = settingsDataStore.addCustomBlockedDomain(domain)
    suspend fun removeCustomBlockedDomain(domain: String) = settingsDataStore.removeCustomBlockedDomain(domain)
    suspend fun toggleAllowlistHost(host: String): Boolean = settingsDataStore.toggleAllowlistHost(host)
}
