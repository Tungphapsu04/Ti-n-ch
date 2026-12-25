package com.example.browser

import android.content.Context
import android.net.Uri
import android.webkit.JavascriptInterface
import com.example.data.InstalledExtensionEntity
import org.json.JSONObject

class QuestChromeJsBridge(
    private val onOpenNewTab: (String) -> Unit,
) {
    @JavascriptInterface
    fun openNewTab(url: String) {
        if (url.startsWith("http://") || url.startsWith("https://")) {
            onOpenNewTab(url)
        }
    }
}

object CrxThemeApplier {
    /**
     * Extracts RGB accent/toolbar color overrides from a Chrome Web Store theme manifest.json
     * so users can see the theme info nicely when installed.
     */
    fun summarizeThemeColors(colorsJson: String?): String {
        if (colorsJson.isNullOrBlank()) return ""
        return try {
            val obj = JSONObject(colorsJson)
            val keys = listOf("frame", "toolbar", "ntp_background", "tab_text")
            keys.mapNotNull { k ->
                val arr = obj.optJSONArray(k) ?: return@mapNotNull null
                if (arr.length() >= 3) {
                    "$k: rgb(${arr.optInt(0)},${arr.optInt(1)},${arr.optInt(2)})"
                } else null
            }.joinToString(" • ")
        } catch (_: Exception) {
            ""
        }
    }

    fun readBytesFromUri(context: Context, uri: Uri): ByteArray {
        return context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: error("Không thể đọc tệp đã chọn.")
    }
}
