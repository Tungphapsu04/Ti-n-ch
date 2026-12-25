package com.example.data

import kotlinx.coroutines.flow.Flow

class BrowserRepository(
    private val db: BrowserDatabase,
    private val preferences: BrowserPreferences,
) {
    val bookmarks: Flow<List<BookmarkEntity>> = db.bookmarkDao().observeAll()
    val history: Flow<List<HistoryEntity>> = db.historyDao().observeAll()
    val downloads: Flow<List<DownloadEntity>> = db.downloadDao().observeAll()
    val extensions: Flow<List<InstalledExtensionEntity>> = db.extensionDao().observeAll()
    val settings: Flow<BrowserSettings> = preferences.settingsFlow

    suspend fun seedDefaultsIfNeeded() {
        if (db.bookmarkDao().count() == 0) {
            val defaults = listOf(
                BookmarkEntity(
                    title = "Google",
                    url = "https://www.google.com",
                    accentColorHex = 0xFF4285F4,
                ),
                BookmarkEntity(
                    title = "YouTube",
                    url = "https://www.youtube.com",
                    accentColorHex = 0xFFFF0000,
                ),
                BookmarkEntity(
                    title = "Wikipedia",
                    url = "https://vi.wikipedia.org",
                    accentColorHex = 0xFF64748B,
                ),
                BookmarkEntity(
                    title = "GitHub",
                    url = "https://github.com",
                    accentColorHex = 0xFF8B5CF6,
                ),
                BookmarkEntity(
                    title = "Chrome Web Store",
                    url = "https://chromewebstore.google.com",
                    accentColorHex = 0xFF0EA5E9,
                ),
                BookmarkEntity(
                    title = "WebXR Samples",
                    url = "https://immersive-web.github.io/webxr-samples/",
                    accentColorHex = 0xFF14B8A6,
                ),
            )
            defaults.forEach { db.bookmarkDao().insert(it) }
        }
    }

    suspend fun addBookmark(title: String, url: String, folder: String = "Thanh dấu trang", colorHex: Long = 0xFF38BDF8) {
        val existing = db.bookmarkDao().findByUrl(url)
        if (existing != null) {
            db.bookmarkDao().update(existing.copy(title = title.ifBlank { existing.title }, folder = folder))
        } else {
            db.bookmarkDao().insert(
                BookmarkEntity(
                    title = title.ifBlank { url },
                    url = url,
                    folder = folder,
                    accentColorHex = colorHex,
                )
            )
        }
    }

    suspend fun removeBookmarkByUrl(url: String) = db.bookmarkDao().deleteByUrl(url)
    suspend fun removeBookmarkById(id: Long) = db.bookmarkDao().deleteById(id)

    suspend fun recordHistory(title: String, url: String) {
        if (url.startsWith("chrome://") || url.isBlank()) return
        db.historyDao().insert(
            HistoryEntity(
                title = title.ifBlank { url },
                url = url,
                visitedAt = System.currentTimeMillis(),
            )
        )
    }

    suspend fun searchHistory(query: String): List<HistoryEntity> = db.historyDao().search(query)
    suspend fun deleteHistoryItem(id: Long) = db.historyDao().deleteById(id)
    suspend fun clearHistory() = db.historyDao().clearAll()

    suspend fun insertDownload(item: DownloadEntity): Long = db.downloadDao().insert(item)
    suspend fun updateDownloadStatus(id: Long, status: String, bytesTotal: Long, filePath: String) =
        db.downloadDao().updateStatus(id, status, bytesTotal, filePath)
    suspend fun deleteDownload(id: Long) = db.downloadDao().deleteById(id)
    suspend fun clearDownloads() = db.downloadDao().clearAll()

    suspend fun installExtension(entity: InstalledExtensionEntity) = db.extensionDao().upsert(entity)
    suspend fun setExtensionEnabled(id: String, enabled: Boolean) = db.extensionDao().setEnabled(id, enabled)
    suspend fun setExtensionPinned(id: String, pinned: Boolean) = db.extensionDao().setPinned(id, pinned)
    suspend fun uninstallExtension(id: String) = db.extensionDao().deleteById(id)

    suspend fun saveTabs(tabs: List<SavedTabEntity>) {
        db.savedTabDao().clearAll()
        db.savedTabDao().insertAll(tabs)
    }

    suspend fun loadSavedTabs(): List<SavedTabEntity> = db.savedTabDao().getAll()

    // Preferences delegates
    suspend fun updateTheme(themeId: String) = preferences.updateTheme(themeId)
    suspend fun updateSearchEngine(engineId: String) = preferences.updateSearchEngine(engineId)
    suspend fun updateUserAgent(uaId: String) = preferences.updateUserAgent(uaId)
    suspend fun updateHomeUrl(url: String) = preferences.updateHomeUrl(url)
    suspend fun setShowBookmarksBar(show: Boolean) = preferences.setShowBookmarksBar(show)
    suspend fun setVrTheaterMode(enabled: Boolean) = preferences.setVrTheaterMode(enabled)
    suspend fun setVrHandScrollControls(enabled: Boolean) = preferences.setVrHandScrollControls(enabled)
    suspend fun setVrCurvedGlow(enabled: Boolean) = preferences.setVrCurvedGlow(enabled)
    suspend fun setUiScale(scale: Float) = preferences.setUiScale(scale)
    suspend fun setDefaultZoom(zoom: Int) = preferences.setDefaultZoom(zoom)
    suspend fun setJavaScriptEnabled(enabled: Boolean) = preferences.setJavaScriptEnabled(enabled)
    suspend fun setBlockPopups(enabled: Boolean) = preferences.setBlockPopups(enabled)
    suspend fun setBlockTrackers(enabled: Boolean) = preferences.setBlockTrackers(enabled)
    suspend fun setThirdPartyCookies(enabled: Boolean) = preferences.setThirdPartyCookies(enabled)
    suspend fun setForceWebDarkMode(enabled: Boolean) = preferences.setForceWebDarkMode(enabled)
}
