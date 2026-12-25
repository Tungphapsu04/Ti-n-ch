package com.example.browser

import android.net.Uri
import android.webkit.URLUtil
import com.example.data.SearchEngine
import java.util.UUID

object InternalUrls {
    const val NEW_TAB = "chrome://newtab"
    const val STORE = "chrome://store"
    const val THEMES = "chrome://themes"
    const val EXTENSIONS = "chrome://extensions"
    const val HISTORY = "chrome://history"
    const val BOOKMARKS = "chrome://bookmarks"
    const val DOWNLOADS = "chrome://downloads"
    const val SETTINGS = "chrome://settings"

    fun isInternal(url: String): Boolean = url.startsWith("chrome://")

    fun titleFor(url: String): String = when {
        url == NEW_TAB -> "Thẻ mới"
        url == STORE -> "Cửa hàng QuestChrome"
        url == THEMES -> "Chủ đề trình duyệt"
        url == EXTENSIONS -> "Tiện ích mở rộng"
        url == HISTORY -> "Lịch sử duyệt web"
        url == BOOKMARKS -> "Trình quản lý dấu trang"
        url == DOWNLOADS -> "Tệp đã tải xuống"
        url == SETTINGS -> "Cài đặt"
        else -> url
    }
}

data class BrowserTab(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "Thẻ mới",
    val url: String = InternalUrls.NEW_TAB,
    val isIncognito: Boolean = false,
    val isPinned: Boolean = false,
    val isLoading: Boolean = false,
    val progress: Int = 0,
    val canGoBack: Boolean = false,
    val canGoForward: Boolean = false,
    val isSecure: Boolean = true,
    val hasSslWarning: Boolean = false,
    val zoomPercent: Int = 100,
    val blockedCount: Int = 0,
    val groupName: String? = null,
    val groupColorHex: Long? = null,
    val isMuted: Boolean = false,
    val isDesktopMode: Boolean = true,
    val faviconLetter: String = "Q",
    val lastUpdated: Long = System.currentTimeMillis(),
)

enum class ConsoleLevel { LOG, WARN, ERROR, INFO }

data class ConsoleLogEntry(
    val id: String = UUID.randomUUID().toString(),
    val level: ConsoleLevel,
    val message: String,
    val source: String,
    val timestamp: Long = System.currentTimeMillis(),
)

data class FindInPageState(
    val isOpen: Boolean = false,
    val query: String = "",
    val activeMatch: Int = 0,
    val totalMatches: Int = 0,
)

enum class SuggestionKind { SEARCH, URL, BOOKMARK, HISTORY, INTERNAL }

data class OmniboxSuggestion(
    val title: String,
    val subtitle: String,
    val targetUrl: String,
    val kind: SuggestionKind,
)

data class ClosedTabRecord(
    val title: String,
    val url: String,
    val isIncognito: Boolean,
)

object UrlResolver {
    private val internalAliases = mapOf(
        "chrome://newtab" to InternalUrls.NEW_TAB,
        "chrome://store" to InternalUrls.STORE,
        "chrome://themes" to InternalUrls.THEMES,
        "chrome://extensions" to InternalUrls.EXTENSIONS,
        "chrome://history" to InternalUrls.HISTORY,
        "chrome://bookmarks" to InternalUrls.BOOKMARKS,
        "chrome://downloads" to InternalUrls.DOWNLOADS,
        "chrome://settings" to InternalUrls.SETTINGS,
        "chrome://webstore" to InternalUrls.STORE,
    )

    fun resolve(rawInput: String, searchEngine: SearchEngine): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return InternalUrls.NEW_TAB

        val lower = trimmed.lowercase()
        internalAliases[lower]?.let { return it }
        if (lower.startsWith("http://") || lower.startsWith("https://")) {
            return trimmed
        }
        if (lower.startsWith("about:") || lower.startsWith("file:") || lower.startsWith("data:")) {
            return trimmed
        }

        // Check if input looks like a domain / IP / localhost
        val hasSpaces = trimmed.contains(' ')
        val looksLikeDomain = !hasSpaces && (
            lower == "localhost" ||
                lower.startsWith("localhost:") ||
                trimmed.contains('.') && !trimmed.startsWith('.') && !trimmed.endsWith('.')
            )

        return if (looksLikeDomain) {
            URLUtil.guessUrl(trimmed)
        } else {
            searchEngine.searchUrlPrefix + Uri.encode(trimmed)
        }
    }

    fun hostOf(url: String): String {
        return try {
            if (InternalUrls.isInternal(url)) return "QuestChrome"
            val host = Uri.parse(url).host.orEmpty()
            host.removePrefix("www.").ifBlank { url }
        } catch (_: Exception) {
            url
        }
    }

    fun faviconLetterOf(title: String, url: String): String {
        if (url == InternalUrls.NEW_TAB) return "Q"
        if (url == InternalUrls.STORE) return "S"
        if (url == InternalUrls.THEMES) return "T"
        if (url == InternalUrls.EXTENSIONS) return "E"
        val host = hostOf(url)
        val candidate = if (host.isNotBlank() && host != "QuestChrome") host else title
        return candidate.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar()?.toString() ?: "W"
    }

    fun isSafeExternalScheme(scheme: String?): Boolean {
        return scheme in setOf("mailto", "tel", "market", "intent", "geo")
    }
}
