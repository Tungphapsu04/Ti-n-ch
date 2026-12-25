package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val folder: String = "Thanh dấu trang",
    val accentColorHex: Long = 0xFF38BDF8,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "history")
data class HistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val url: String,
    val visitedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "downloads")
data class DownloadEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileName: String,
    val url: String,
    val filePath: String,
    val mimeType: String,
    val bytesTotal: Long,
    val status: String, // "DOWNLOADING", "COMPLETED", "FAILED"
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "installed_extensions")
data class InstalledExtensionEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val version: String,
    val category: String,
    val author: String,
    val jsCode: String,
    val cssCode: String,
    val enabled: Boolean = true,
    val isPinned: Boolean = true,
    val isCustom: Boolean = false,
    val iconKey: String = "extension",
    val accentColorHex: Long = 0xFF38BDF8,
    val installedAt: Long = System.currentTimeMillis(),
    val sourceType: String = "STORE", // "STORE", "CWS_CRX", "LOCAL_CRX", "CUSTOM"
    val manifestVersion: Int = 3,
    val compatibilityTier: String = "FULL", // "FULL", "PARTIAL", "THEME", "LIMITED"
    val compatibilityScore: Int = 95,
    val supportedSummary: String = "Chạy trực tiếp CSS/JS trên WebView",
    val unsupportedSummary: String = "",
    val permissionsSummary: String = "",
    val extractedDirPath: String = "",
    val popupFile: String = "",
    val storeUrl: String = "",
)

@Entity(tableName = "saved_tabs")
data class SavedTabEntity(
    @PrimaryKey val id: String,
    val title: String,
    val url: String,
    val sortOrder: Int,
    val isPinned: Boolean = false,
    val isActive: Boolean = false,
    val groupColorHex: Long? = null,
)
