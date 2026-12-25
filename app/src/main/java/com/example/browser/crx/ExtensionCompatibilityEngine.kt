package com.example.browser.crx

data class CompatibilityAnalysis(
    val tier: CompatibilityTier,
    val score: Int,
    val supported: List<String>,
    val unsupported: List<String>,
)

object ExtensionCompatibilityEngine {
    private val polyfilledPermissions = setOf(
        "storage",
        "activeTab",
        "tabs",
        "scripting",
        "i18n",
        "contextMenus",
        "clipboardWrite",
        "notifications",
    )

    private val limitedDesktopApis = setOf(
        "webRequestBlocking",
        "declarativeNetRequest",
        "declarativeNetRequestWithHostAccess",
        "nativeMessaging",
        "debugger",
        "proxy",
        "vpnProvider",
        "management",
        "system.cpu",
        "system.memory",
        "desktopCapture",
        "tabCapture",
        "offscreen",
        "cookies",
        "downloads",
        "webNavigation",
    )

    fun analyze(
        manifestVersion: Int,
        permissions: List<String>,
        hostPermissions: List<String>,
        contentScripts: List<ContentScriptRule>,
        hasBackground: Boolean,
        isTheme: Boolean,
        loadedJsCount: Int,
        loadedCssCount: Int,
    ): CompatibilityAnalysis {
        if (isTheme) {
            return CompatibilityAnalysis(
                tier = CompatibilityTier.THEME,
                score = 98,
                supported = listOf(
                    "Áp dụng bảng màu chủ đề Chrome trực tiếp lên giao diện",
                    "Tối ưu thanh thẻ & Omnibox trên Meta Quest 3S",
                ),
                unsupported = emptyList(),
            )
        }

        val supported = mutableListOf<String>()
        val unsupported = mutableListOf<String>()
        var score = 40

        if (contentScripts.isNotEmpty() || loadedJsCount > 0 || loadedCssCount > 0) {
            score += 40
            supported.add("Chạy content_scripts thực tế ($loadedJsCount JS, $loadedCssCount CSS)")
        }
        if (permissions.any { it in polyfilledPermissions }) {
            score += 10
            supported.add("Lớp giả lập chrome.storage / chrome.runtime / chrome.i18n / chrome.tabs")
        }
        if (hostPermissions.isNotEmpty()) {
            supported.add("Kiểm soát khớp URL theo matches (${hostPermissions.size} mẫu)")
        }
        supported.add("Manifest V$manifestVersion đã được phân tích")

        permissions.forEach { perm ->
            if (perm in limitedDesktopApis) {
                unsupported.add("chrome.$perm")
                score -= 10
            }
        }
        if (hasBackground) {
            unsupported.add("Background Service Worker (chạy giới hạn trên WebView)")
            score -= 12
        }
        if (contentScripts.isEmpty() && loadedJsCount == 0 && loadedCssCount == 0) {
            score -= 25
            unsupported.add("Không chứa content_scripts để tiêm trực tiếp vào trang web")
        }

        val finalScore = score.coerceIn(15, 100)
        val tier = when {
            finalScore >= 75 && unsupported.size <= 1 -> CompatibilityTier.FULL
            finalScore >= 45 -> CompatibilityTier.PARTIAL
            else -> CompatibilityTier.LIMITED
        }

        return CompatibilityAnalysis(
            tier = tier,
            score = finalScore,
            supported = supported,
            unsupported = unsupported,
        )
    }

    /**
     * Generates a real JavaScript polyfill shim providing basic Chrome Extension APIs
     * (storage.local, storage.sync, runtime, i18n, tabs.create) inside Android WebView.
     */
    fun buildChromePolyfillScript(extensionId: String, extensionName: String): String {
        val safeId = extensionId.replace(Regex("[^a-zA-Z0-9_]"), "_")
        val quotedId = org.json.JSONObject.quote(extensionId)
        val quotedName = org.json.JSONObject.quote(extensionName)
        return """
            (function(){
                if (typeof window.chrome === 'undefined') window.chrome = {};
                if (!window.chrome.__qcPolyfilled) {
                    window.chrome.__qcPolyfilled = true;
                    const makeStorage = (prefix) => ({
                        get: function(keys, cb) {
                            const out = {};
                            try {
                                const list = Array.isArray(keys) ? keys : (typeof keys === 'string' ? [keys] : Object.keys(keys || {}));
                                list.forEach(k => {
                                    const raw = localStorage.getItem(prefix + k);
                                    if (raw !== null) {
                                        try { out[k] = JSON.parse(raw); } catch(_) { out[k] = raw; }
                                    } else if (keys && typeof keys === 'object' && !Array.isArray(keys) && k in keys) {
                                        out[k] = keys[k];
                                    }
                                });
                            } catch(_) {}
                            if (typeof cb === 'function') cb(out);
                            return Promise.resolve(out);
                        },
                        set: function(items, cb) {
                            try {
                                Object.keys(items || {}).forEach(k => {
                                    localStorage.setItem(prefix + k, JSON.stringify(items[k]));
                                });
                            } catch(_) {}
                            if (typeof cb === 'function') cb();
                            return Promise.resolve();
                        },
                        remove: function(keys, cb) {
                            try {
                                const list = Array.isArray(keys) ? keys : [keys];
                                list.forEach(k => localStorage.removeItem(prefix + k));
                            } catch(_) {}
                            if (typeof cb === 'function') cb();
                            return Promise.resolve();
                        },
                        clear: function(cb) {
                            if (typeof cb === 'function') cb();
                            return Promise.resolve();
                        }
                    });
                    if (!window.chrome.storage) {
                        window.chrome.storage = {
                            local: makeStorage('__qc_store_local_${safeId}_'),
                            sync: makeStorage('__qc_store_sync_${safeId}_'),
                            onChanged: { addListener: function(){}, removeListener: function(){} }
                        };
                    }
                    if (!window.chrome.runtime) {
                        window.chrome.runtime = {
                            id: $quotedId,
                            getManifest: () => ({ name: $quotedName, manifest_version: 3 }),
                            getURL: (p) => p || '',
                            sendMessage: (msg, cb) => { if (typeof cb === 'function') cb(null); return Promise.resolve(null); },
                            onMessage: { addListener: function(){}, removeListener: function(){} },
                            onInstalled: { addListener: function(){} },
                            lastError: null
                        };
                    }
                    if (!window.chrome.i18n) {
                        window.chrome.i18n = {
                            getMessage: (k) => k || '',
                            getUILanguage: () => (navigator.language || 'vi')
                        };
                    }
                    if (!window.chrome.tabs) {
                        window.chrome.tabs = {
                            create: (opts) => {
                                if (opts && opts.url) {
                                    if (window.QuestChromeBridge && window.QuestChromeBridge.openNewTab) {
                                        window.QuestChromeBridge.openNewTab(opts.url);
                                    } else {
                                        window.open(opts.url, '_blank');
                                    }
                                }
                                return Promise.resolve({});
                            },
                            query: (_, cb) => {
                                const cur = [{ id: 1, active: true, url: location.href, title: document.title }];
                                if (typeof cb === 'function') cb(cur);
                                return Promise.resolve(cur);
                            }
                        };
                    }
                    if (!window.chrome.extension) {
                        window.chrome.extension = { getURL: (p) => p || '' };
                    }
                }
            })();
        """.trimIndent()
    }
}
