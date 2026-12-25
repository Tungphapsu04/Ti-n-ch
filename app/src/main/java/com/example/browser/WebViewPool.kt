package com.example.browser

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Message
import android.view.View
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.SslErrorHandler
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import com.example.data.AdBlockHostList
import com.example.data.BrowserSettings
import com.example.data.InstalledExtensionEntity
import com.example.data.UserAgentProfile
import java.io.ByteArrayInputStream

interface WebViewHostCallbacks {
    fun onTabMetaUpdated(
        tabId: String,
        title: String? = null,
        url: String? = null,
        isLoading: Boolean? = null,
        progress: Int? = null,
        canGoBack: Boolean? = null,
        canGoForward: Boolean? = null,
        isSecure: Boolean? = null,
        hasSslWarning: Boolean? = null,
    )
    fun onRequestNewTab(url: String, isIncognito: Boolean)
    fun onBlockedRequest(tabId: String)
    fun onConsoleMessage(entry: ConsoleLogEntry)
    fun onDownloadRequested(url: String, userAgent: String, contentDisposition: String, mimeType: String, contentLength: Long)
    fun onEnterFullscreen(view: View, callback: WebChromeClient.CustomViewCallback)
    fun onExitFullscreen()
    fun onFileChooserRequested(callback: ValueCallback<Array<Uri>>)
    fun onPageCommitted(tabId: String, title: String, url: String, isIncognito: Boolean)
    fun getCurrentSettings(): BrowserSettings
    fun getInstalledExtensions(): List<InstalledExtensionEntity>
    fun isTabIncognito(tabId: String): Boolean
    fun isTabDesktopMode(tabId: String): Boolean
}

class WebViewPool(
    private val context: Context,
    private val callbacks: WebViewHostCallbacks,
) {
    private val webViews = mutableMapOf<String, WebView>()

    @SuppressLint("SetJavaScriptEnabled")
    fun getOrCreate(tab: BrowserTab): WebView {
        webViews[tab.id]?.let { return it }

        val webView = WebView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT,
            )
            setLayerType(View.LAYER_TYPE_HARDWARE, null)
            isFocusable = true
            isFocusableInTouchMode = true

            val initialSettings = callbacks.getCurrentSettings()
            applySettings(this, initialSettings, tab.isIncognito, tab.isDesktopMode, tab.zoomPercent)

            addJavascriptInterface(
                QuestChromeJsBridge { targetUrl ->
                    post { callbacks.onRequestNewTab(targetUrl, callbacks.isTabIncognito(tab.id)) }
                },
                "QuestChromeBridge",
            )

            setDownloadListener { url, userAgent, contentDisposition, mimeType, contentLength ->
                callbacks.onDownloadRequested(url, userAgent, contentDisposition, mimeType, contentLength)
            }

            webViewClient = object : WebViewClient() {
                override fun shouldInterceptRequest(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): WebResourceResponse? {
                    val host = request?.url?.host
                    val currentSettings = callbacks.getCurrentSettings()
                    val adShieldEnabled = callbacks.getInstalledExtensions().any {
                        it.id == "ad_tracker_shield" && it.enabled
                    }
                    if ((currentSettings.blockTrackersGlobal || adShieldEnabled) && AdBlockHostList.shouldBlock(host)) {
                        callbacks.onBlockedRequest(tab.id)
                        return WebResourceResponse("text/plain", "utf-8", ByteArrayInputStream(ByteArray(0)))
                    }
                    return super.shouldInterceptRequest(view, request)
                }

                override fun shouldOverrideUrlLoading(
                    view: WebView?,
                    request: WebResourceRequest?,
                ): Boolean {
                    val uri = request?.url ?: return false
                    val scheme = uri.scheme?.lowercase()
                    if (scheme == "http" || scheme == "https" || scheme == "about" || scheme == "data" || scheme == "blob") {
                        return false
                    }
                    if (UrlResolver.isSafeExternalScheme(scheme)) {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // No external handler installed (common on Meta Quest 3S)
                        }
                        return true
                    }
                    return true
                }

                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    val safeUrl = url.orEmpty()
                    callbacks.onTabMetaUpdated(
                        tabId = tab.id,
                        url = safeUrl,
                        isLoading = true,
                        progress = 12,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true,
                        isSecure = safeUrl.startsWith("https://"),
                        hasSslWarning = false,
                    )
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    if (view == null) return
                    val safeUrl = url.orEmpty()
                    val safeTitle = view.title?.takeIf { it.isNotBlank() } ?: UrlResolver.hostOf(safeUrl)
                    callbacks.onTabMetaUpdated(
                        tabId = tab.id,
                        title = safeTitle,
                        url = safeUrl,
                        isLoading = false,
                        progress = 100,
                        canGoBack = view.canGoBack(),
                        canGoForward = view.canGoForward(),
                        isSecure = safeUrl.startsWith("https://"),
                    )
                    callbacks.onPageCommitted(tab.id, safeTitle, safeUrl, callbacks.isTabIncognito(tab.id))
                    injectExtensionsInto(view)
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    callbacks.onTabMetaUpdated(
                        tabId = tab.id,
                        isSecure = false,
                        hasSslWarning = true,
                    )
                    // Secure-by-default: cancel unsafe SSL connections rather than bypassing
                    handler?.cancel()
                    callbacks.onConsoleMessage(
                        ConsoleLogEntry(
                            level = ConsoleLevel.ERROR,
                            message = "Đã chặn chứng chỉ SSL không hợp lệ: ${error?.url ?: ""}",
                            source = "Security",
                        )
                    )
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    callbacks.onTabMetaUpdated(
                        tabId = tab.id,
                        progress = newProgress,
                        isLoading = newProgress < 100,
                        canGoBack = view?.canGoBack() == true,
                        canGoForward = view?.canGoForward() == true,
                    )
                }

                override fun onReceivedTitle(view: WebView?, title: String?) {
                    if (!title.isNullOrBlank()) {
                        callbacks.onTabMetaUpdated(tabId = tab.id, title = title)
                    }
                }

                override fun onConsoleMessage(consoleMessage: ConsoleMessage?): Boolean {
                    if (consoleMessage != null) {
                        val level = when (consoleMessage.messageLevel()) {
                            ConsoleMessage.MessageLevel.ERROR -> ConsoleLevel.ERROR
                            ConsoleMessage.MessageLevel.WARNING -> ConsoleLevel.WARN
                            ConsoleMessage.MessageLevel.TIP,
                            ConsoleMessage.MessageLevel.LOG,
                            -> ConsoleLevel.LOG
                            else -> ConsoleLevel.INFO
                        }
                        callbacks.onConsoleMessage(
                            ConsoleLogEntry(
                                level = level,
                                message = consoleMessage.message().orEmpty(),
                                source = "${consoleMessage.sourceId().orEmpty().substringAfterLast('/')}:${consoleMessage.lineNumber()}",
                            )
                        )
                    }
                    return true
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    if (callbacks.getCurrentSettings().blockPopups && !isUserGesture) {
                        return false
                    }
                    val hit = view?.hitTestResult
                    val extraUrl = hit?.extra
                    if (!extraUrl.isNullOrBlank() && URLUtil.isValidUrl(extraUrl)) {
                        callbacks.onRequestNewTab(extraUrl, callbacks.isTabIncognito(tab.id))
                        return false
                    }
                    return false
                }

                override fun onPermissionRequest(request: PermissionRequest?) {
                    // Grant protected WebRTC/audio/video resources only for HTTPS origins
                    if (request != null && request.origin?.scheme == "https") {
                        request.grant(request.resources)
                    } else {
                        request?.deny()
                    }
                }

                override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                    if (view != null && callback != null) {
                        callbacks.onEnterFullscreen(view, callback)
                    }
                }

                override fun onHideCustomView() {
                    callbacks.onExitFullscreen()
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    if (filePathCallback == null) return false
                    callbacks.onFileChooserRequested(filePathCallback)
                    return true
                }
            }
        }

        webViews[tab.id] = webView
        if (!InternalUrls.isInternal(tab.url)) {
            webView.loadUrl(tab.url)
        }
        return webView
    }

    @SuppressLint("SetJavaScriptEnabled")
    fun applySettings(
        webView: WebView,
        settings: BrowserSettings,
        isIncognito: Boolean,
        isDesktopMode: Boolean,
        zoomPercent: Int,
    ) {
        val ws = webView.settings
        ws.javaScriptEnabled = settings.javaScriptEnabled
        ws.domStorageEnabled = true
        ws.databaseEnabled = !isIncognito
        ws.useWideViewPort = isDesktopMode
        ws.loadWithOverviewMode = isDesktopMode
        ws.builtInZoomControls = true
        ws.displayZoomControls = false
        ws.setSupportZoom(true)
        ws.mediaPlaybackRequiresUserGesture = false
        ws.setSupportMultipleWindows(true)
        ws.javaScriptCanOpenWindowsAutomatically = !settings.blockPopups
        ws.allowFileAccess = false
        ws.allowContentAccess = true
        ws.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
        ws.textZoom = zoomPercent.coerceIn(50, 250)
        ws.cacheMode = if (isIncognito) WebSettings.LOAD_NO_CACHE else WebSettings.LOAD_DEFAULT
        ws.userAgentString = if (isDesktopMode) {
            if (settings.userAgentProfile == UserAgentProfile.MOBILE_ANDROID) {
                UserAgentProfile.DESKTOP_WIN.userAgent
            } else {
                settings.userAgentProfile.userAgent
            }
        } else {
            UserAgentProfile.MOBILE_ANDROID.userAgent
        }
        CookieManager.getInstance().setAcceptCookie(!isIncognito)
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, !isIncognito && settings.thirdPartyCookies)
    }

    fun get(tabId: String): WebView? = webViews[tabId]

    fun loadUrl(tabId: String, url: String) {
        val view = webViews[tabId] ?: return
        if (!InternalUrls.isInternal(url)) {
            view.loadUrl(url)
        }
    }

    fun goBack(tabId: String) = webViews[tabId]?.takeIf { it.canGoBack() }?.goBack()
    fun goForward(tabId: String) = webViews[tabId]?.takeIf { it.canGoForward() }?.goForward()
    fun reload(tabId: String) = webViews[tabId]?.reload()
    fun stopLoading(tabId: String) = webViews[tabId]?.stopLoading()

    fun setZoom(tabId: String, zoomPercent: Int) {
        webViews[tabId]?.settings?.textZoom = zoomPercent.coerceIn(50, 250)
    }

    fun scrollByFraction(tabId: String, fraction: Float) {
        val view = webViews[tabId] ?: return
        val delta = (view.height * fraction).toInt()
        view.smoothScrollByCompat(delta)
    }

    fun scrollToTop(tabId: String) {
        webViews[tabId]?.evaluateJavascript("window.scrollTo({top:0,behavior:'smooth'});", null)
    }

    fun scrollToBottom(tabId: String) {
        webViews[tabId]?.evaluateJavascript("window.scrollTo({top:document.body.scrollHeight,behavior:'smooth'});", null)
    }

    private fun WebView.smoothScrollByCompat(deltaY: Int) {
        evaluateJavascript("window.scrollBy({top:$deltaY,behavior:'smooth'});", null)
    }

    fun injectExtensionsInto(webView: WebView) {
        val script = ExtensionInjector.buildInjectionScript(
            extensions = callbacks.getInstalledExtensions(),
            forceWebDarkMode = callbacks.getCurrentSettings().forceWebDarkMode,
        )
        webView.evaluateJavascript(script, null)
    }

    fun reinjectAll() {
        webViews.values.forEach { injectExtensionsInto(it) }
    }

    fun removeExtensionFromAll(extensionId: String) {
        val script = ExtensionInjector.buildRemoveExtensionScript(extensionId)
        webViews.values.forEach { it.evaluateJavascript(script, null) }
    }

    fun applySettingsToAll(settings: BrowserSettings) {
        webViews.forEach { (tabId, webView) ->
            applySettings(
                webView = webView,
                settings = settings,
                isIncognito = callbacks.isTabIncognito(tabId),
                isDesktopMode = callbacks.isTabDesktopMode(tabId),
                zoomPercent = webView.settings.textZoom,
            )
        }
        reinjectAll()
    }

    fun evaluateJs(tabId: String, script: String, onResult: (String) -> Unit) {
        val view = webViews[tabId]
        if (view == null) {
            onResult("Không có trang web đang hoạt động.")
            return
        }
        view.evaluateJavascript(script) { result ->
            onResult(result ?: "undefined")
        }
    }

    fun destroyTab(tabId: String) {
        webViews.remove(tabId)?.apply {
            stopLoading()
            loadUrl("about:blank")
            removeAllViews()
            destroy()
        }
    }

    fun clearBrowsingData(clearCookies: Boolean, clearCache: Boolean) {
        if (clearCache) {
            webViews.values.forEach { it.clearCache(true) }
        }
        if (clearCookies) {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
        }
        android.webkit.WebStorage.getInstance().deleteAllData()
    }

    fun destroyAll() {
        webViews.values.forEach {
            it.stopLoading()
            it.destroy()
        }
        webViews.clear()
    }
}
