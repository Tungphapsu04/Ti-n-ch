package com.example.browser

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.view.View
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.QuestChromeApp
import com.example.browser.crx.ChromeWebStoreClient
import com.example.browser.crx.CompatibilityTier
import com.example.browser.crx.CrxPackageParser
import com.example.browser.crx.ParsedChromeManifest
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.DownloadEntity
import com.example.data.ExtensionStoreCatalog
import com.example.data.HistoryEntity
import com.example.data.InstalledExtensionEntity
import com.example.data.SavedTabEntity
import com.example.data.StoreExtensionListing
import com.example.ui.theme.BrowserThemes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream

data class CrxInstallState(
    val isInstalling: Boolean = false,
    val statusText: String = "",
    val errorText: String? = null,
    val lastReport: InstalledExtensionEntity? = null,
)

data class BrowserUiState(
    val tabs: List<BrowserTab> = listOf(BrowserTab()),
    val activeTabId: String = "",
    val omniboxText: String = "",
    val isOmniboxFocused: Boolean = false,
    val suggestions: List<OmniboxSuggestion> = emptyList(),
    val findInPage: FindInPageState = FindInPageState(),
    val isDevToolsOpen: Boolean = false,
    val isVrControlPanelOpen: Boolean = false,
    val isFullscreenWeb: Boolean = false,
    val consoleLogs: List<ConsoleLogEntry> = emptyList(),
    val activeExtensionPopupId: String? = null,
    val toastMessage: String? = null,
    val domSnapshotJson: String = "",
    val closedTabs: List<ClosedTabRecord> = emptyList(),
    val crxInstall: CrxInstallState = CrxInstallState(),
) {
    val activeTab: BrowserTab
        get() = tabs.firstOrNull { it.id == activeTabId } ?: tabs.first()
}

class BrowserViewModel(application: Application) : AndroidViewModel(application), WebViewHostCallbacks {
    private val repository = (application as QuestChromeApp).repository
    private val httpClient = OkHttpClient()
    val chromeWebStoreClient = ChromeWebStoreClient()
    val spatialController = com.example.browser.vr.VrSpatialController()

    fun spatialScrollBy(deltaY: Float) {
        spatialController.dispatchSmoothScroll(webViewPool.get(_uiState.value.activeTabId), deltaY)
    }

    fun spatialClickAt(x: Float, y: Float) {
        spatialController.dispatchSyntheticClick(webViewPool.get(_uiState.value.activeTabId), x, y)
    }

    private val _uiState = MutableStateFlow(BrowserUiState())
    val uiState: StateFlow<BrowserUiState> = _uiState.asStateFlow()

    val bookmarks: StateFlow<List<BookmarkEntity>> = repository.bookmarks
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val history: StateFlow<List<HistoryEntity>> = repository.history
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val downloads: StateFlow<List<DownloadEntity>> = repository.downloads
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val installedExtensions: StateFlow<List<InstalledExtensionEntity>> = repository.extensions
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val settings: StateFlow<BrowserSettings> = repository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, BrowserSettings())

    private var fullscreenView: View? = null
    private var fullscreenCallback: WebChromeClient.CustomViewCallback? = null
    private var pendingFileChooser: ValueCallback<Array<Uri>>? = null

    val onFullscreenViewChanged = MutableStateFlow<View?>(null)
    val onOpenFileChooserEvent = MutableStateFlow(0)

    val webViewPool = WebViewPool(application.applicationContext, this)

    init {
        val initialTab = BrowserTab()
        _uiState.update { it.copy(tabs = listOf(initialTab), activeTabId = initialTab.id) }

        viewModelScope.launch {
            repository.seedDefaultsIfNeeded()
            val saved = repository.loadSavedTabs()
            if (saved.isNotEmpty()) {
                val restored = saved.map {
                    BrowserTab(
                        id = it.id,
                        title = it.title,
                        url = it.url,
                        isPinned = it.isPinned,
                        groupColorHex = it.groupColorHex,
                        faviconLetter = UrlResolver.faviconLetterOf(it.title, it.url),
                    )
                }
                val activeId = saved.firstOrNull { it.isActive }?.id ?: restored.first().id
                _uiState.update { state ->
                    val active = restored.firstOrNull { it.id == activeId } ?: restored.first()
                    state.copy(
                        tabs = restored,
                        activeTabId = active.id,
                        omniboxText = displayUrlForOmnibox(active.url),
                    )
                }
            }
        }

        // Apply settings changes live to all WebViews
        viewModelScope.launch {
            settings.collect { current ->
                webViewPool.applySettingsToAll(current)
            }
        }

        // Re-inject extensions whenever the installed list changes
        viewModelScope.launch {
            installedExtensions.collect {
                webViewPool.reinjectAll()
            }
        }
    }

    private fun displayUrlForOmnibox(url: String): String =
        if (url == InternalUrls.NEW_TAB) "" else url

    private fun persistTabs() {
        val current = _uiState.value
        val toSave = current.tabs
            .filter { !it.isIncognito }
            .mapIndexed { idx, tab ->
                SavedTabEntity(
                    id = tab.id,
                    title = tab.title,
                    url = tab.url,
                    sortOrder = idx,
                    isPinned = tab.isPinned,
                    isActive = tab.id == current.activeTabId,
                    groupColorHex = tab.groupColorHex,
                )
            }
        if (toSave.isNotEmpty()) {
            viewModelScope.launch { repository.saveTabs(toSave) }
        }
    }

    // --- Tabs ---
    fun newTab(url: String = InternalUrls.NEW_TAB, isIncognito: Boolean = false, select: Boolean = true) {
        val title = InternalUrls.titleFor(url).takeIf { InternalUrls.isInternal(url) } ?: UrlResolver.hostOf(url)
        val tab = BrowserTab(
            title = title,
            url = url,
            isIncognito = isIncognito,
            zoomPercent = settings.value.defaultZoomPercent,
            isDesktopMode = true,
            faviconLetter = UrlResolver.faviconLetterOf(title, url),
        )
        _uiState.update { state ->
            val updatedTabs = state.tabs + tab
            if (select) {
                state.copy(
                    tabs = updatedTabs,
                    activeTabId = tab.id,
                    omniboxText = displayUrlForOmnibox(url),
                    isOmniboxFocused = url == InternalUrls.NEW_TAB,
                    findInPage = FindInPageState(),
                )
            } else {
                state.copy(tabs = updatedTabs)
            }
        }
        persistTabs()
    }

    fun selectTab(tabId: String) {
        val tab = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        _uiState.update {
            it.copy(
                activeTabId = tab.id,
                omniboxText = displayUrlForOmnibox(tab.url),
                isOmniboxFocused = false,
                suggestions = emptyList(),
                findInPage = FindInPageState(),
                activeExtensionPopupId = null,
            )
        }
        persistTabs()
    }

    fun closeTab(tabId: String) {
        val state = _uiState.value
        val target = state.tabs.firstOrNull { it.id == tabId } ?: return
        val closedRecord = if (!target.isIncognito && target.url != InternalUrls.NEW_TAB) {
            ClosedTabRecord(target.title, target.url, false)
        } else {
            null
        }
        webViewPool.destroyTab(tabId)
        val remaining = state.tabs.filterNot { it.id == tabId }
        if (remaining.isEmpty()) {
            val fresh = BrowserTab()
            _uiState.update {
                it.copy(
                    tabs = listOf(fresh),
                    activeTabId = fresh.id,
                    omniboxText = "",
                    closedTabs = (listOfNotNull(closedRecord) + it.closedTabs).take(15),
                )
            }
        } else {
            val nextActive = if (state.activeTabId == tabId) {
                val oldIdx = state.tabs.indexOfFirst { it.id == tabId }.coerceAtLeast(0)
                remaining.getOrElse(oldIdx.coerceAtMost(remaining.lastIndex)) { remaining.last() }
            } else {
                remaining.firstOrNull { it.id == state.activeTabId } ?: remaining.last()
            }
            _uiState.update {
                it.copy(
                    tabs = remaining,
                    activeTabId = nextActive.id,
                    omniboxText = displayUrlForOmnibox(nextActive.url),
                    closedTabs = (listOfNotNull(closedRecord) + it.closedTabs).take(15),
                )
            }
        }
        persistTabs()
    }

    fun reopenClosedTab() {
        val last = _uiState.value.closedTabs.firstOrNull() ?: return
        _uiState.update { it.copy(closedTabs = it.closedTabs.drop(1)) }
        newTab(url = last.url, isIncognito = last.isIncognito, select = true)
    }

    fun duplicateTab(tabId: String) {
        val source = _uiState.value.tabs.firstOrNull { it.id == tabId } ?: return
        newTab(url = source.url, isIncognito = source.isIncognito, select = true)
    }

    fun togglePinTab(tabId: String) {
        _uiState.update { state ->
            val updated = state.tabs.map { if (it.id == tabId) it.copy(isPinned = !it.isPinned) else it }
                .sortedByDescending { it.isPinned }
            state.copy(tabs = updated)
        }
        persistTabs()
    }

    fun toggleMuteTab(tabId: String) {
        _uiState.update { state ->
            val updated = state.tabs.map {
                if (it.id == tabId) {
                    val muted = !it.isMuted
                    webViewPool.evaluateJs(
                        tabId,
                        "document.querySelectorAll('video,audio').forEach(m => m.muted = $muted);",
                    ) {}
                    it.copy(isMuted = muted)
                } else {
                    it
                }
            }
            state.copy(tabs = updated)
        }
    }

    fun closeOtherTabs(keepTabId: String) {
        val state = _uiState.value
        val toClose = state.tabs.filter { it.id != keepTabId && !it.isPinned }
        toClose.forEach { webViewPool.destroyTab(it.id) }
        val kept = state.tabs.filter { it.id == keepTabId || it.isPinned }
        _uiState.update { it.copy(tabs = kept, activeTabId = keepTabId) }
        persistTabs()
    }

    fun openInternalPage(url: String) {
        val existing = _uiState.value.tabs.firstOrNull { it.url == url && !it.isIncognito }
        if (existing != null) {
            selectTab(existing.id)
        } else {
            newTab(url = url, isIncognito = false, select = true)
        }
    }

    // --- Navigation ---
    fun submitOmnibox(rawInput: String) {
        val resolved = UrlResolver.resolve(rawInput, settings.value.searchEngine)
        navigateActiveTab(resolved)
    }

    fun navigateActiveTab(url: String) {
        val active = _uiState.value.activeTab
        val isInternal = InternalUrls.isInternal(url)
        val newTitle = if (isInternal) InternalUrls.titleFor(url) else UrlResolver.hostOf(url)
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == active.id) {
                        it.copy(
                            url = url,
                            title = newTitle,
                            isLoading = !isInternal,
                            progress = if (isInternal) 100 else 10,
                            faviconLetter = UrlResolver.faviconLetterOf(newTitle, url),
                        )
                    } else {
                        it
                    }
                },
                omniboxText = displayUrlForOmnibox(url),
                isOmniboxFocused = false,
                suggestions = emptyList(),
            )
        }
        if (!isInternal) {
            webViewPool.loadUrl(active.id, url)
        }
        persistTabs()
    }

    fun updateOmniboxText(text: String) {
        _uiState.update { it.copy(omniboxText = text) }
        computeSuggestions(text)
    }

    fun setOmniboxFocused(focused: Boolean) {
        _uiState.update {
            it.copy(
                isOmniboxFocused = focused,
                omniboxText = if (focused) displayUrlForOmnibox(it.activeTab.url) else displayUrlForOmnibox(it.activeTab.url),
            )
        }
        if (focused) {
            computeSuggestions(_uiState.value.omniboxText)
        } else {
            _uiState.update { it.copy(suggestions = emptyList()) }
        }
    }

    private fun computeSuggestions(rawQuery: String) {
        val query = rawQuery.trim()
        val lower = query.lowercase()
        val items = mutableListOf<OmniboxSuggestion>()

        if (query.isNotEmpty()) {
            val isUrlLike = !query.contains(' ') && query.contains('.')
            if (isUrlLike) {
                items.add(
                    OmniboxSuggestion(
                        title = query,
                        subtitle = "Mở địa chỉ web",
                        targetUrl = UrlResolver.resolve(query, settings.value.searchEngine),
                        kind = SuggestionKind.URL,
                    )
                )
            }
            items.add(
                OmniboxSuggestion(
                    title = query,
                    subtitle = "Tìm kiếm bằng ${settings.value.searchEngine.label}",
                    targetUrl = settings.value.searchEngine.searchUrlPrefix + Uri.encode(query),
                    kind = SuggestionKind.SEARCH,
                )
            )
        }

        // Internal Chrome pages
        val internalList = listOf(
            InternalUrls.STORE to "Cửa hàng tiện ích & chủ đề",
            InternalUrls.THEMES to "Chủ đề giao diện",
            InternalUrls.EXTENSIONS to "Quản lý tiện ích mở rộng",
            InternalUrls.HISTORY to "Lịch sử duyệt web",
            InternalUrls.BOOKMARKS to "Dấu trang đã lưu",
            InternalUrls.DOWNLOADS to "Tệp đã tải xuống",
            InternalUrls.SETTINGS to "Cài đặt trình duyệt",
        )
        internalList
            .filter { query.isEmpty() || it.first.contains(lower) || it.second.lowercase().contains(lower) }
            .take(if (query.isEmpty()) 4 else 2)
            .forEach { (url, label) ->
                items.add(OmniboxSuggestion(label, url, url, SuggestionKind.INTERNAL))
            }

        bookmarks.value
            .filter { query.isEmpty() || it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower) }
            .take(3)
            .forEach {
                items.add(OmniboxSuggestion(it.title, it.url, it.url, SuggestionKind.BOOKMARK))
            }

        if (query.isNotEmpty()) {
            history.value
                .filter { it.title.lowercase().contains(lower) || it.url.lowercase().contains(lower) }
                .distinctBy { it.url }
                .take(4)
                .forEach {
                    items.add(OmniboxSuggestion(it.title, it.url, it.url, SuggestionKind.HISTORY))
                }
        }

        _uiState.update { it.copy(suggestions = items.take(8)) }
    }

    fun goBack() = webViewPool.goBack(_uiState.value.activeTabId)
    fun goForward() = webViewPool.goForward(_uiState.value.activeTabId)
    fun reloadOrStop() {
        val active = _uiState.value.activeTab
        if (InternalUrls.isInternal(active.url)) return
        if (active.isLoading) {
            webViewPool.stopLoading(active.id)
        } else {
            webViewPool.reload(active.id)
        }
    }
    fun goHome() = navigateActiveTab(settings.value.homeUrl)

    fun toggleDesktopMode() {
        val active = _uiState.value.activeTab
        val next = !active.isDesktopMode
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == active.id) it.copy(isDesktopMode = next) else it })
        }
        webViewPool.get(active.id)?.let { wv ->
            webViewPool.applySettings(wv, settings.value, active.isIncognito, next, active.zoomPercent)
            if (!InternalUrls.isInternal(active.url)) wv.reload()
        }
        showToast(if (next) "Đã bật chế độ trang web PC" else "Đã chuyển sang chế độ Di động")
    }

    fun adjustZoom(delta: Int) {
        val active = _uiState.value.activeTab
        val next = (active.zoomPercent + delta).coerceIn(50, 250)
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == active.id) it.copy(zoomPercent = next) else it })
        }
        webViewPool.setZoom(active.id, next)
    }

    fun resetZoom() {
        val active = _uiState.value.activeTab
        _uiState.update { state ->
            state.copy(tabs = state.tabs.map { if (it.id == active.id) it.copy(zoomPercent = 100) else it })
        }
        webViewPool.setZoom(active.id, 100)
    }

    // --- VR Scroll Controls ---
    fun scrollActiveUp() = webViewPool.scrollByFraction(_uiState.value.activeTabId, -0.72f)
    fun scrollActiveDown() = webViewPool.scrollByFraction(_uiState.value.activeTabId, 0.72f)
    fun scrollActiveTop() = webViewPool.scrollToTop(_uiState.value.activeTabId)
    fun scrollActiveBottom() = webViewPool.scrollToBottom(_uiState.value.activeTabId)

    // --- Bookmarks ---
    fun toggleBookmarkCurrentPage() {
        val active = _uiState.value.activeTab
        if (InternalUrls.isInternal(active.url)) {
            showToast("Không thể đánh dấu trang nội bộ.")
            return
        }
        viewModelScope.launch {
            val isSaved = bookmarks.value.any { it.url == active.url }
            if (isSaved) {
                repository.removeBookmarkByUrl(active.url)
                showToast("Đã bỏ dấu trang.")
            } else {
                repository.addBookmark(active.title, active.url)
                showToast("Đã thêm vào thanh dấu trang.")
            }
        }
    }

    fun addBookmark(title: String, url: String, folder: String = "Thanh dấu trang") {
        viewModelScope.launch {
            repository.addBookmark(title, UrlResolver.resolve(url, settings.value.searchEngine), folder)
            showToast("Đã lưu dấu trang.")
        }
    }

    fun removeBookmark(id: Long) {
        viewModelScope.launch { repository.removeBookmarkById(id) }
    }

    // --- History & Downloads ---
    fun deleteHistoryItem(id: Long) = viewModelScope.launch { repository.deleteHistoryItem(id) }
    fun clearHistory() = viewModelScope.launch {
        repository.clearHistory()
        showToast("Đã xóa toàn bộ lịch sử duyệt web.")
    }

    fun deleteDownload(item: DownloadEntity) = viewModelScope.launch {
        runCatching { if (item.filePath.isNotBlank()) File(item.filePath).delete() }
        repository.deleteDownload(item.id)
    }

    fun clearDownloads() = viewModelScope.launch {
        repository.clearDownloads()
        showToast("Đã dọn danh sách tệp tải xuống.")
    }

    fun clearAllBrowsingData(clearHistory: Boolean, clearCookies: Boolean, clearCache: Boolean) {
        viewModelScope.launch {
            if (clearHistory) repository.clearHistory()
            webViewPool.clearBrowsingData(clearCookies, clearCache)
            showToast("Đã xóa dữ liệu duyệt web.")
        }
    }

    // --- Find in Page ---
    fun toggleFindInPage(open: Boolean) {
        _uiState.update {
            it.copy(findInPage = if (open) FindInPageState(isOpen = true) else FindInPageState(isOpen = false))
        }
        if (!open) {
            webViewPool.get(_uiState.value.activeTabId)?.clearMatches()
        }
    }

    fun updateFindQuery(query: String) {
        val activeId = _uiState.value.activeTabId
        _uiState.update { it.copy(findInPage = it.findInPage.copy(query = query)) }
        val wv = webViewPool.get(activeId) ?: return
        if (query.isBlank()) {
            wv.clearMatches()
            _uiState.update { it.copy(findInPage = it.findInPage.copy(activeMatch = 0, totalMatches = 0)) }
        } else {
            wv.setFindListener { activeOrdinal, numberOfMatches, _ ->
                _uiState.update {
                    it.copy(
                        findInPage = it.findInPage.copy(
                            activeMatch = if (numberOfMatches > 0) activeOrdinal + 1 else 0,
                            totalMatches = numberOfMatches,
                        )
                    )
                }
            }
            wv.findAllAsync(query)
        }
    }

    fun findNext(forward: Boolean) {
        webViewPool.get(_uiState.value.activeTabId)?.findNext(forward)
    }

    // --- Extensions & Themes ---
    fun installStoreExtension(listing: StoreExtensionListing) {
        viewModelScope.launch {
            repository.installExtension(ExtensionStoreCatalog.toEntity(listing))
            showToast("Đã cài đặt tiện ích \"${listing.name}\"!")
        }
    }

    fun installCustomExtension(name: String, description: String, jsCode: String, cssCode: String) {
        viewModelScope.launch {
            val id = "custom_${System.currentTimeMillis()}"
            repository.installExtension(
                InstalledExtensionEntity(
                    id = id,
                    name = name.ifBlank { "Tiện ích tùy chỉnh" },
                    description = description.ifBlank { "Script JS/CSS tự nhập bởi người dùng." },
                    version = "1.0.0",
                    category = "Tùy chỉnh",
                    author = "Bạn",
                    jsCode = jsCode,
                    cssCode = cssCode,
                    enabled = true,
                    isPinned = true,
                    isCustom = true,
                    iconKey = "code",
                    accentColorHex = 0xFF38BDF8,
                )
            )
            showToast("Đã cài đặt module tùy chỉnh.")
        }
    }

    fun setExtensionEnabled(id: String, enabled: Boolean) {
        viewModelScope.launch {
            repository.setExtensionEnabled(id, enabled)
            if (!enabled) {
                webViewPool.removeExtensionFromAll(id)
            } else {
                webViewPool.reinjectAll()
            }
        }
    }

    fun setExtensionPinned(id: String, pinned: Boolean) {
        viewModelScope.launch { repository.setExtensionPinned(id, pinned) }
    }

    fun uninstallExtension(id: String, name: String) {
        viewModelScope.launch {
            webViewPool.removeExtensionFromAll(id)
            val ext = installedExtensions.value.firstOrNull { it.id == id }
            if (ext != null && ext.extractedDirPath.isNotBlank()) {
                runCatching { File(ext.extractedDirPath).deleteRecursively() }
            }
            repository.uninstallExtension(id)
            showToast("Đã gỡ cài đặt \"$name\".")
        }
    }

    fun detectChromeWebStoreId(url: String): String? =
        chromeWebStoreClient.extractExtensionId(url)

    fun searchChromeWebStore(query: String) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return
        val extractedId = chromeWebStoreClient.extractExtensionId(trimmed)
        if (extractedId != null) {
            installFromChromeWebStore(extractedId)
        } else {
            newTab(url = chromeWebStoreClient.buildStoreSearchUrl(trimmed), select = true)
        }
    }

    fun installFromChromeWebStore(urlOrId: String) {
        if (_uiState.value.crxInstall.isInstalling) return
        val extId = chromeWebStoreClient.extractExtensionId(urlOrId)
        if (extId == null) {
            _uiState.update {
                it.copy(
                    crxInstall = CrxInstallState(
                        isInstalling = false,
                        errorText = "Hãy dán URL trang Chrome Web Store (dạng .../detail/.../id32kýtự) hoặc mã ID 32 ký tự.",
                    )
                )
            }
            return
        }

        _uiState.update {
            it.copy(
                crxInstall = CrxInstallState(
                    isInstalling = true,
                    statusText = "Đang tải gói CRX từ Chrome Web Store ($extId)...",
                    errorText = null,
                )
            )
        }

        viewModelScope.launch {
            try {
                val payload = chromeWebStoreClient.downloadExtensionCrx(extId)
                _uiState.update {
                    it.copy(
                        crxInstall = it.crxInstall.copy(
                            statusText = "Đang giải nén CRX3 (${payload.sizeBytes / 1024} KB) & kiểm tra tương thích VR...",
                        )
                    )
                }
                val parsed = withContext(Dispatchers.IO) {
                    val rootDir = File(getApplication<Application>().filesDir, "extensions")
                    rootDir.mkdirs()
                    CrxPackageParser.unpackAndParse(
                        extensionId = payload.extensionId,
                        rawBytes = payload.rawBytes,
                        targetRootDir = rootDir,
                        fallbackTitle = payload.fallbackTitle,
                        fallbackDescription = payload.fallbackDescription,
                    )
                }
                val entity = persistParsedManifest(
                    parsed = parsed,
                    sourceType = "CWS_CRX",
                    storeUrl = "https://chromewebstore.google.com/detail/${parsed.id}",
                )
                _uiState.update {
                    it.copy(
                        crxInstall = CrxInstallState(
                            isInstalling = false,
                            statusText = "Đã cài xong ${entity.name}",
                            lastReport = entity,
                        )
                    )
                }
                showToast("Đã cài \"${entity.name}\" (${entity.compatibilityScore}% tương thích)!")
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        crxInstall = CrxInstallState(
                            isInstalling = false,
                            errorText = e.message ?: "Không thể tải hoặc giải nén gói extension.",
                        )
                    )
                }
            }
        }
    }

    fun installLocalCrxUri(uri: Uri) {
        if (_uiState.value.crxInstall.isInstalling) return
        _uiState.update {
            it.copy(
                crxInstall = CrxInstallState(
                    isInstalling = true,
                    statusText = "Đang đọc và giải nén tệp .CRX/.ZIP nội bộ...",
                    errorText = null,
                )
            )
        }
        viewModelScope.launch {
            try {
                val parsed = withContext(Dispatchers.IO) {
                    val rawBytes = CrxThemeApplier.readBytesFromUri(getApplication(), uri)
                    val rootDir = File(getApplication<Application>().filesDir, "extensions")
                    rootDir.mkdirs()
                    val tempId = "local_${System.currentTimeMillis()}"
                    CrxPackageParser.unpackAndParse(
                        extensionId = tempId,
                        rawBytes = rawBytes,
                        targetRootDir = rootDir,
                        fallbackTitle = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.'),
                    )
                }
                val entity = persistParsedManifest(
                    parsed = parsed,
                    sourceType = "LOCAL_CRX",
                    storeUrl = "",
                )
                _uiState.update {
                    it.copy(
                        crxInstall = CrxInstallState(
                            isInstalling = false,
                            statusText = "Đã cài gói cục bộ ${entity.name}",
                            lastReport = entity,
                        )
                    )
                }
                showToast("Đã cài gói cục bộ \"${entity.name}\"!")
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        crxInstall = CrxInstallState(
                            isInstalling = false,
                            errorText = e.message ?: "Không thể đọc gói .CRX/.ZIP.",
                        )
                    )
                }
            }
        }
    }

    private suspend fun persistParsedManifest(
        parsed: ParsedChromeManifest,
        sourceType: String,
        storeUrl: String,
    ): InstalledExtensionEntity {
        val accentHex = when (parsed.compatibilityTier) {
            CompatibilityTier.FULL -> 0xFF10B981
            CompatibilityTier.THEME -> 0xFFF472B6
            CompatibilityTier.PARTIAL -> 0xFFF59E0B
            CompatibilityTier.LIMITED -> 0xFFF87171
        }
        val iconKey = when {
            parsed.isTheme -> "dark_mode"
            parsed.name.contains("ad", true) || parsed.name.contains("ublock", true) -> "shield"
            parsed.name.contains("dark", true) -> "dark_mode"
            parsed.name.contains("translate", true) -> "translate"
            parsed.name.contains("youtube", true) || parsed.name.contains("video", true) -> "movie"
            else -> "extension"
        }
        val themeNote = if (parsed.isTheme) {
            CrxThemeApplier.summarizeThemeColors(parsed.themeColorsJson)
        } else ""
        val supported = (parsed.supportedFeatures + listOfNotNull(themeNote.takeIf { it.isNotBlank() }))
            .joinToString("\n• ", prefix = if (parsed.supportedFeatures.isNotEmpty()) "• " else "")
        val unsupported = parsed.unsupportedApis
            .joinToString("\n• ", prefix = if (parsed.unsupportedApis.isNotEmpty()) "• " else "")

        val entity = InstalledExtensionEntity(
            id = parsed.id,
            name = parsed.name,
            description = parsed.description,
            version = parsed.version,
            category = if (parsed.isTheme) "Chủ đề CWS" else "Chrome Web Store",
            author = parsed.author,
            jsCode = parsed.combinedJs,
            cssCode = parsed.combinedCss,
            enabled = true,
            isPinned = true,
            isCustom = false,
            iconKey = iconKey,
            accentColorHex = accentHex,
            sourceType = sourceType,
            manifestVersion = parsed.manifestVersion,
            compatibilityTier = parsed.compatibilityTier.name,
            compatibilityScore = parsed.compatibilityScore,
            supportedSummary = supported,
            unsupportedSummary = unsupported,
            permissionsSummary = parsed.permissions.joinToString(", "),
            extractedDirPath = parsed.extractedDir.absolutePath,
            popupFile = parsed.popupFile.orEmpty(),
            storeUrl = storeUrl,
        )
        repository.installExtension(entity)
        return entity
    }

    fun dismissCrxInstallDialog() {
        _uiState.update { it.copy(crxInstall = CrxInstallState()) }
    }

    fun applyTheme(themeId: String) {
        viewModelScope.launch {
            repository.updateTheme(themeId)
            val themeName = BrowserThemes.firstOrNull { it.id == themeId }?.name ?: themeId
            showToast("Đã áp dụng chủ đề \"$themeName\".")
        }
    }

    fun setActiveExtensionPopup(extId: String?) {
        _uiState.update { it.copy(activeExtensionPopupId = if (it.activeExtensionPopupId == extId) null else extId) }
    }

    // --- DevTools ---
    fun toggleDevTools(open: Boolean) {
        _uiState.update { it.copy(isDevToolsOpen = open) }
        if (open) refreshDomSnapshot()
    }

    fun refreshDomSnapshot() {
        val activeId = _uiState.value.activeTabId
        webViewPool.evaluateJs(activeId, ExtensionInjector.buildDomInfoScript()) { json ->
            _uiState.update { it.copy(domSnapshotJson = json) }
        }
    }

    fun runConsoleCommand(code: String) {
        if (code.isBlank()) return
        onConsoleMessage(ConsoleLogEntry(level = ConsoleLevel.INFO, message = "> $code", source = "Console"))
        webViewPool.evaluateJs(_uiState.value.activeTabId, code) { result ->
            onConsoleMessage(ConsoleLogEntry(level = ConsoleLevel.LOG, message = result, source = "Kết quả"))
        }
    }

    fun clearConsole() {
        _uiState.update { it.copy(consoleLogs = emptyList()) }
    }

    // --- VR Controls & Settings ---
    fun toggleVrControlPanel(open: Boolean) {
        _uiState.update { it.copy(isVrControlPanelOpen = open) }
    }

    fun updateSearchEngine(engineId: String) = viewModelScope.launch { repository.updateSearchEngine(engineId) }
    fun updateUserAgent(uaId: String) = viewModelScope.launch {
        repository.updateUserAgent(uaId)
        showToast("Đã đổi User-Agent trình duyệt.")
    }
    fun updateHomeUrl(url: String) = viewModelScope.launch { repository.updateHomeUrl(url) }
    fun setShowBookmarksBar(show: Boolean) = viewModelScope.launch { repository.setShowBookmarksBar(show) }
    fun setVrTheaterMode(enabled: Boolean) = viewModelScope.launch { repository.setVrTheaterMode(enabled) }
    fun setVrHandScrollControls(enabled: Boolean) = viewModelScope.launch { repository.setVrHandScrollControls(enabled) }
    fun setVrCurvedGlow(enabled: Boolean) = viewModelScope.launch { repository.setVrCurvedGlow(enabled) }
    fun setUiScale(scale: Float) = viewModelScope.launch { repository.setUiScale(scale) }
    fun setDefaultZoom(zoom: Int) = viewModelScope.launch { repository.setDefaultZoom(zoom) }
    fun setJavaScriptEnabled(enabled: Boolean) = viewModelScope.launch { repository.setJavaScriptEnabled(enabled) }
    fun setBlockPopups(enabled: Boolean) = viewModelScope.launch { repository.setBlockPopups(enabled) }
    fun setBlockTrackers(enabled: Boolean) = viewModelScope.launch { repository.setBlockTrackers(enabled) }
    fun setThirdPartyCookies(enabled: Boolean) = viewModelScope.launch { repository.setThirdPartyCookies(enabled) }
    fun setForceWebDarkMode(enabled: Boolean) = viewModelScope.launch { repository.setForceWebDarkMode(enabled) }

    fun copyUrlToClipboard(url: String) {
        val cm = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText("URL", url))
        showToast("Đã sao chép liên kết.")
    }

    fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    fun clearToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun handleFileChooserResult(uris: Array<Uri>?) {
        pendingFileChooser?.onReceiveValue(uris)
        pendingFileChooser = null
    }

    // --- WebViewHostCallbacks ---
    override fun onTabMetaUpdated(
        tabId: String,
        title: String?,
        url: String?,
        isLoading: Boolean?,
        progress: Int?,
        canGoBack: Boolean?,
        canGoForward: Boolean?,
        isSecure: Boolean?,
        hasSslWarning: Boolean?,
    ) {
        _uiState.update { state ->
            val updated = state.tabs.map { tab ->
                if (tab.id != tabId) return@map tab
                val nextUrl = url ?: tab.url
                val nextTitle = title ?: tab.title
                tab.copy(
                    title = nextTitle,
                    url = nextUrl,
                    isLoading = isLoading ?: tab.isLoading,
                    progress = progress ?: tab.progress,
                    canGoBack = canGoBack ?: tab.canGoBack,
                    canGoForward = canGoForward ?: tab.canGoForward,
                    isSecure = isSecure ?: tab.isSecure,
                    hasSslWarning = hasSslWarning ?: tab.hasSslWarning,
                    faviconLetter = UrlResolver.faviconLetterOf(nextTitle, nextUrl),
                    lastUpdated = System.currentTimeMillis(),
                )
            }
            val nextOmnibox = if (tabId == state.activeTabId && !state.isOmniboxFocused && url != null) {
                displayUrlForOmnibox(url)
            } else {
                state.omniboxText
            }
            state.copy(tabs = updated, omniboxText = nextOmnibox)
        }
    }

    override fun onRequestNewTab(url: String, isIncognito: Boolean) {
        newTab(url = url, isIncognito = isIncognito, select = true)
    }

    override fun onBlockedRequest(tabId: String) {
        _uiState.update { state ->
            state.copy(
                tabs = state.tabs.map {
                    if (it.id == tabId) it.copy(blockedCount = it.blockedCount + 1) else it
                }
            )
        }
    }

    override fun onConsoleMessage(entry: ConsoleLogEntry) {
        _uiState.update { state ->
            state.copy(consoleLogs = (state.consoleLogs + entry).takeLast(120))
        }
    }

    override fun onDownloadRequested(
        url: String,
        userAgent: String,
        contentDisposition: String,
        mimeType: String,
        contentLength: Long,
    ) {
        val guessedName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            .ifBlank { "download_${System.currentTimeMillis()}" }
        showToast("Đang tải xuống \"$guessedName\"...")

        viewModelScope.launch(Dispatchers.IO) {
            val id = repository.insertDownload(
                DownloadEntity(
                    fileName = guessedName,
                    url = url,
                    filePath = "",
                    mimeType = mimeType,
                    bytesTotal = contentLength,
                    status = "DOWNLOADING",
                )
            )
            try {
                val req = Request.Builder().url(url).header("User-Agent", userAgent).build()
                httpClient.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("HTTP ${resp.code}")
                    val dir = getApplication<Application>().getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS)
                        ?: getApplication<Application>().filesDir
                    if (!dir.exists()) dir.mkdirs()
                    val file = File(dir, guessedName)
                    var total = 0L
                    resp.body?.byteStream()?.use { input ->
                        FileOutputStream(file).use { output ->
                            val buf = ByteArray(8192)
                            var read: Int
                            while (input.read(buf).also { read = it } != -1) {
                                output.write(buf, 0, read)
                                total += read
                            }
                        }
                    }
                    repository.updateDownloadStatus(id, "COMPLETED", total, file.absolutePath)
                    withContext(Dispatchers.Main) {
                        showToast("Đã tải xong \"$guessedName\"")
                    }
                }
            } catch (_: Exception) {
                repository.updateDownloadStatus(id, "FAILED", 0, "")
                withContext(Dispatchers.Main) {
                    showToast("Tải xuống thất bại: $guessedName")
                }
            }
        }
    }

    override fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback) {
        fullscreenView = view
        fullscreenCallback = callback
        onFullscreenViewChanged.value = view
        _uiState.update { it.copy(isFullscreenWeb = true) }
    }

    override fun onExitFullscreen() {
        fullscreenView = null
        fullscreenCallback?.onCustomViewHidden()
        fullscreenCallback = null
        onFullscreenViewChanged.value = null
        _uiState.update { it.copy(isFullscreenWeb = false) }
    }

    override fun onFileChooserRequested(callback: ValueCallback<Array<Uri>>) {
        pendingFileChooser?.onReceiveValue(null)
        pendingFileChooser = callback
        onOpenFileChooserEvent.update { it + 1 }
    }

    override fun onPageCommitted(tabId: String, title: String, url: String, isIncognito: Boolean) {
        if (!isIncognito && !InternalUrls.isInternal(url)) {
            viewModelScope.launch { repository.recordHistory(title, url) }
        }
        persistTabs()
    }

    override fun getCurrentSettings(): BrowserSettings = settings.value
    override fun getInstalledExtensions(): List<InstalledExtensionEntity> = installedExtensions.value
    override fun isTabIncognito(tabId: String): Boolean =
        _uiState.value.tabs.firstOrNull { it.id == tabId }?.isIncognito ?: false
    override fun isTabDesktopMode(tabId: String): Boolean =
        _uiState.value.tabs.firstOrNull { it.id == tabId }?.isDesktopMode ?: true

    override fun onCleared() {
        super.onCleared()
        webViewPool.destroyAll()
    }
}
