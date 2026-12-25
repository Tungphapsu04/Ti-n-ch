package com.example.browser

import com.example.data.InstalledExtensionEntity
import org.json.JSONObject

object ExtensionInjector {
    private const val FORCE_DARK_STYLE_ID = "__qc_force_dark_mode"

    fun buildInjectionScript(
        extensions: List<InstalledExtensionEntity>,
        forceWebDarkMode: Boolean,
    ): String {
        val sb = StringBuilder()
        sb.append("(function(){")
        sb.append("window.__qcInstalledCount = ${extensions.count { it.enabled }};")

        // Force dark mode CSS if globally enabled and Dark Reader isn't already active
        val hasDarkReader = extensions.any { it.id == "dark_reader_pro" && it.enabled }
        if (forceWebDarkMode && !hasDarkReader) {
            val cssJson = JSONObject.quote(
                "html{filter:invert(0.92) hue-rotate(180deg)!important;background:#111318!important;}" +
                    "img,video,picture,canvas,iframe{filter:invert(1) hue-rotate(180deg)!important;}"
            )
            sb.append(styleUpsertSnippet(FORCE_DARK_STYLE_ID, cssJson))
        } else {
            sb.append(styleRemoveSnippet(FORCE_DARK_STYLE_ID))
        }

        // Remove disabled styles if previously injected
        extensions.filter { !it.enabled }.forEach { ext ->
            val styleId = sanitizeId(ext.id)
            sb.append(styleRemoveSnippet("__qc_ext_css_$styleId"))
        }

        // Inject enabled extensions
        extensions.filter { it.enabled }.forEach { ext ->
            val safeId = sanitizeId(ext.id)
            if (ext.sourceType == "CWS_CRX" || ext.sourceType == "LOCAL_CRX") {
                val polyfill = com.example.browser.crx.ExtensionCompatibilityEngine
                    .buildChromePolyfillScript(ext.id, ext.name)
                sb.append("try{").append(polyfill).append("}catch(_){}")
            }
            if (ext.cssCode.isNotBlank()) {
                val cssJson = JSONObject.quote(ext.cssCode)
                sb.append(styleUpsertSnippet("__qc_ext_css_$safeId", cssJson))
            }
            if (ext.jsCode.isNotBlank()) {
                val nameJson = JSONObject.quote(ext.name)
                sb.append("try{")
                sb.append(ext.jsCode)
                sb.append("}catch(__qcErr){console.warn('[QuestChrome Ext ' + $nameJson + '] ' + __qcErr);}")
            }
        }
        sb.append("})();")
        return sb.toString()
    }

    fun buildRemoveExtensionScript(extensionId: String): String {
        val safeId = sanitizeId(extensionId)
        val extraCleanup = when (extensionId) {
            "vr_scroll_paddle" -> "document.getElementById('__qc_scroll_pad')?.remove();"
            "fps_webxr_hud" -> "document.getElementById('__qc_fps_hud')?.remove();"
            "cinema_video_enhancer" -> "document.getElementById('__qc_cinema_btn')?.remove();document.body?.classList?.remove('__qc_cinema');"
            "quick_translate_vi" -> "document.getElementById('__qc_translate_btn')?.remove();"
            else -> ""
        }
        return "(function(){${styleRemoveSnippet("__qc_ext_css_$safeId")}$extraCleanup})();"
    }

    fun buildDomInfoScript(): String {
        return """
            (function(){
                return JSON.stringify({
                    title: document.title,
                    url: location.href,
                    links: document.querySelectorAll('a').length,
                    images: document.querySelectorAll('img').length,
                    videos: document.querySelectorAll('video').length,
                    scripts: document.querySelectorAll('script').length,
                    viewport: window.innerWidth + 'x' + window.innerHeight,
                    webxr: !!navigator.xr,
                    cookies: document.cookie ? document.cookie.split(';').length : 0
                });
            })();
        """.trimIndent()
    }

    private fun styleUpsertSnippet(elementId: String, quotedCss: String): String {
        return """
            (function(){
                var s=document.getElementById('$elementId');
                if(!s){s=document.createElement('style');s.id='$elementId';(document.head||document.documentElement).appendChild(s);}
                s.textContent=$quotedCss;
            })();
        """.trimIndent()
    }

    private fun styleRemoveSnippet(elementId: String): String {
        return "var _r=document.getElementById('$elementId');if(_r)_r.remove();"
    }

    private fun sanitizeId(raw: String): String =
        raw.replace(Regex("[^a-zA-Z0-9_]"), "_")
}
