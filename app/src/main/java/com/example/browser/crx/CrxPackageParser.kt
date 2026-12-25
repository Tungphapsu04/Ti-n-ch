package com.example.browser.crx

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.zip.ZipInputStream

data class ContentScriptRule(
    val matches: List<String>,
    val jsFiles: List<String>,
    val cssFiles: List<String>,
    val runAt: String,
)

data class ParsedChromeManifest(
    val id: String,
    val name: String,
    val description: String,
    val version: String,
    val manifestVersion: Int,
    val author: String,
    val permissions: List<String>,
    val hostPermissions: List<String>,
    val contentScripts: List<ContentScriptRule>,
    val hasBackground: Boolean,
    val popupFile: String?,
    val iconFile: String?,
    val isTheme: Boolean,
    val themeColorsJson: String?,
    val compatibilityTier: CompatibilityTier,
    val compatibilityScore: Int,
    val supportedFeatures: List<String>,
    val unsupportedApis: List<String>,
    val extractedDir: File,
    val combinedJs: String,
    val combinedCss: String,
)

enum class CompatibilityTier(val label: String) {
    FULL("Tương thích cao"),
    PARTIAL("Tương thích một phần"),
    THEME("Chủ đề Chrome"),
    LIMITED("Giới hạn trên WebView"),
}

object CrxPackageParser {
    private const val MAX_EXTRACTED_BYTES = 45L * 1024L * 1024L // 45 MB safety cap
    private const val MAX_ENTRIES = 2500
    private const val MAX_COMBINED_SCRIPT_CHARS = 350_000

    /**
     * Strips CRX2/CRX3 binary header if present and returns raw ZIP bytes.
     * Supports plain ZIP archives directly as well.
     */
    fun stripCrxHeader(rawBytes: ByteArray): ByteArray {
        if (rawBytes.size < 16) error("Gói extension quá nhỏ hoặc không hợp lệ.")
        // Check ZIP signature PK\x03\x04
        if (rawBytes[0] == 0x50.toByte() && rawBytes[1] == 0x4B.toByte()) {
            return rawBytes
        }
        // Check CRX magic "Cr24"
        if (rawBytes[0] != 0x43.toByte() || rawBytes[1] != 0x72.toByte() ||
            rawBytes[2] != 0x32.toByte() || rawBytes[3] != 0x34.toByte()
        ) {
            error("Tệp không phải định dạng .CRX hoặc .ZIP hợp lệ.")
        }

        val buffer = ByteBuffer.wrap(rawBytes).order(ByteOrder.LITTLE_ENDIAN)
        buffer.position(4)
        val version = buffer.int

        val zipOffset = when (version) {
            3 -> {
                val headerSize = buffer.int
                if (headerSize < 0 || 12 + headerSize >= rawBytes.size) {
                    error("Header CRX3 bị hỏng.")
                }
                12 + headerSize
            }
            2 -> {
                val pubKeyLen = buffer.int
                val sigLen = buffer.int
                val offset = 16 + pubKeyLen + sigLen
                if (pubKeyLen < 0 || sigLen < 0 || offset >= rawBytes.size) {
                    error("Header CRX2 bị hỏng.")
                }
                offset
            }
            else -> error("Phiên bản CRX không được hỗ trợ: v$version")
        }

        // Verify ZIP starts at computed offset (scan a few bytes safely only if needed)
        val actualOffset = if (rawBytes[zipOffset] == 0x50.toByte() && rawBytes[zipOffset + 1] == 0x4B.toByte()) {
            zipOffset
        } else {
            val found = findZipSignature(rawBytes, zipOffset)
            if (found < 0) error("Không tìm thấy dữ liệu ZIP bên trong gói CRX.")
            found
        }

        return rawBytes.copyOfRange(actualOffset, rawBytes.size)
    }

    private fun findZipSignature(data: ByteArray, startFrom: Int): Int {
        val end = (data.size - 4).coerceAtMost(startFrom + 2048)
        for (i in startFrom..end) {
            if (data[i] == 0x50.toByte() && data[i + 1] == 0x4B.toByte() &&
                data[i + 2] == 0x03.toByte() && data[i + 3] == 0x04.toByte()
            ) {
                return i
            }
        }
        return -1
    }

    /**
     * Safely unpacks a CRX/ZIP archive into [targetDir] with Zip-Slip protection
     * and parses manifest.json, _locales, content scripts, and compatibility score.
     */
    fun unpackAndParse(
        extensionId: String,
        rawBytes: ByteArray,
        targetRootDir: File,
        fallbackTitle: String? = null,
        fallbackDescription: String? = null,
    ): ParsedChromeManifest {
        val zipBytes = stripCrxHeader(rawBytes)
        val safeFolderId = extensionId.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val extDir = File(targetRootDir, safeFolderId)
        if (extDir.exists()) extDir.deleteRecursively()
        extDir.mkdirs()

        val canonicalRoot = extDir.canonicalPath + File.separator
        var totalBytes = 0L
        var entryCount = 0

        ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                entryCount++
                if (entryCount > MAX_ENTRIES) {
                    error("Gói extension vượt quá số lượng tệp cho phép.")
                }
                val cleanName = entry.name.replace('\\', '/').trimStart('/')
                if (cleanName.isNotEmpty() && !cleanName.contains("../")) {
                    val outFile = File(extDir, cleanName)
                    val canonicalTarget = outFile.canonicalPath
                    if (!canonicalTarget.startsWith(canonicalRoot) && canonicalTarget != extDir.canonicalPath) {
                        error("Phát hiện đường dẫn tệp không an toàn trong gói extension.")
                    }
                    if (entry.isDirectory) {
                        outFile.mkdirs()
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            val buf = ByteArray(8192)
                            var read: Int
                            while (zis.read(buf).also { read = it } != -1) {
                                totalBytes += read
                                if (totalBytes > MAX_EXTRACTED_BYTES) {
                                    error("Dung lượng extension sau giải nén vượt giới hạn 45MB.")
                                }
                                fos.write(buf, 0, read)
                            }
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }

        val manifestFile = File(extDir, "manifest.json")
        if (!manifestFile.exists()) {
            error("Không tìm thấy tệp manifest.json trong gói extension.")
        }

        val manifestJson = JSONObject(manifestFile.readText(Charsets.UTF_8))
        val localeMessages = loadLocaleMessages(extDir, manifestJson.optString("default_locale", "en"))

        fun resolveMsg(raw: String): String {
            if (!raw.startsWith("__MSG_") || !raw.endsWith("__")) return raw
            val key = raw.removePrefix("__MSG_").removeSuffix("__")
            return localeMessages[key.lowercase()] ?: raw
        }

        val name = resolveMsg(manifestJson.optString("name", "")).ifBlank { fallbackTitle ?: extensionId }
        val description = resolveMsg(manifestJson.optString("description", ""))
            .ifBlank { fallbackDescription ?: "Tiện ích mở rộng tải từ Chrome Web Store." }
        val version = manifestJson.optString("version", "1.0.0")
        val manifestVersion = manifestJson.optInt("manifest_version", 2)
        val author = resolveMsg(manifestJson.optString("author", "Chrome Web Store"))

        val permissions = manifestJson.optJSONArray("permissions").toStringList()
        val hostPermissions = manifestJson.optJSONArray("host_permissions").toStringList()

        // Content scripts
        val rules = mutableListOf<ContentScriptRule>()
        val csArr = manifestJson.optJSONArray("content_scripts")
        if (csArr != null) {
            for (i in 0 until csArr.length()) {
                val obj = csArr.optJSONObject(i) ?: continue
                rules.add(
                    ContentScriptRule(
                        matches = obj.optJSONArray("matches").toStringList(),
                        jsFiles = obj.optJSONArray("js").toStringList(),
                        cssFiles = obj.optJSONArray("css").toStringList(),
                        runAt = obj.optString("run_at", "document_idle"),
                    )
                )
            }
        }

        // Background
        val bgObj = manifestJson.optJSONObject("background")
        val hasBackground = bgObj != null && (
            bgObj.has("service_worker") ||
                (bgObj.optJSONArray("scripts")?.length() ?: 0) > 0
            )

        // Popup
        val popupFile = manifestJson.optJSONObject("action")?.optString("default_popup")?.takeIf { it.isNotBlank() }
            ?: manifestJson.optJSONObject("browser_action")?.optString("default_popup")?.takeIf { it.isNotBlank() }

        // Icon (pick largest available)
        val iconsObj = manifestJson.optJSONObject("icons")
        val iconFile = iconsObj?.let { obj ->
            listOf("128", "96", "64", "48", "32", "16")
                .firstNotNullOfOrNull { k -> obj.optString(k).takeIf { it.isNotBlank() } }
        }

        // Theme detection
        val themeObj = manifestJson.optJSONObject("theme")
        val isTheme = themeObj != null
        val themeColorsJson = themeObj?.optJSONObject("colors")?.toString()

        // Combine JS/CSS from content_scripts with safe URL match guard wrapper
        val jsBuilder = StringBuilder()
        val cssBuilder = StringBuilder()
        var loadedJsCount = 0
        var loadedCssCount = 0

        rules.forEach { rule ->
            val ruleCss = rule.cssFiles.mapNotNull { rel ->
                readAssetSafely(extDir, rel)
            }.joinToString("\n")
            if (ruleCss.isNotBlank() && cssBuilder.length + ruleCss.length < MAX_COMBINED_SCRIPT_CHARS) {
                cssBuilder.append(ruleCss).append("\n")
                loadedCssCount += rule.cssFiles.size
            }

            val ruleJs = rule.jsFiles.mapNotNull { rel ->
                readAssetSafely(extDir, rel)
            }.joinToString("\n;\n")
            if (ruleJs.isNotBlank() && jsBuilder.length + ruleJs.length < MAX_COMBINED_SCRIPT_CHARS) {
                val matchGuard = buildMatchGuardExpression(rule.matches)
                jsBuilder.append("if ($matchGuard) {\n")
                jsBuilder.append(ruleJs)
                jsBuilder.append("\n}\n")
                loadedJsCount += rule.jsFiles.size
            }
        }

        // Compatibility evaluation
        val analysis = ExtensionCompatibilityEngine.analyze(
            manifestVersion = manifestVersion,
            permissions = permissions,
            hostPermissions = hostPermissions,
            contentScripts = rules,
            hasBackground = hasBackground,
            isTheme = isTheme,
            loadedJsCount = loadedJsCount,
            loadedCssCount = loadedCssCount,
        )

        return ParsedChromeManifest(
            id = extensionId,
            name = name,
            description = description,
            version = version,
            manifestVersion = manifestVersion,
            author = author,
            permissions = permissions,
            hostPermissions = hostPermissions,
            contentScripts = rules,
            hasBackground = hasBackground,
            popupFile = popupFile,
            iconFile = iconFile,
            isTheme = isTheme,
            themeColorsJson = themeColorsJson,
            compatibilityTier = analysis.tier,
            compatibilityScore = analysis.score,
            supportedFeatures = analysis.supported,
            unsupportedApis = analysis.unsupported,
            extractedDir = extDir,
            combinedJs = jsBuilder.toString(),
            combinedCss = cssBuilder.toString(),
        )
    }

    private fun readAssetSafely(extDir: File, relativePath: String): String? {
        return try {
            val clean = relativePath.replace('\\', '/').trimStart('/')
            val file = File(extDir, clean)
            if (file.canonicalPath.startsWith(extDir.canonicalPath + File.separator) && file.isFile) {
                file.readText(Charsets.UTF_8)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    private fun loadLocaleMessages(extDir: File, defaultLocale: String): Map<String, String> {
        val localesDir = File(extDir, "_locales")
        if (!localesDir.isDirectory) return emptyMap()
        val candidates = listOf("vi", defaultLocale, "en", "en_US", "en_GB")
        val chosenDir = candidates.firstNotNullOfOrNull { code ->
            File(localesDir, code).takeIf { File(it, "messages.json").isFile }
        } ?: localesDir.listFiles()?.firstOrNull { File(it, "messages.json").isFile }
        ?: return emptyMap()

        return try {
            val json = JSONObject(File(chosenDir, "messages.json").readText(Charsets.UTF_8))
            val map = mutableMapOf<String, String>()
            val keys = json.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val msg = json.optJSONObject(k)?.optString("message").orEmpty()
                if (msg.isNotBlank()) map[k.lowercase()] = msg
            }
            map
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun buildMatchGuardExpression(patterns: List<String>): String {
        if (patterns.isEmpty() || patterns.any { it == "<all_urls>" || it == "*://*/*" || it == "http://*/*" || it == "https://*/*" }) {
            return "true"
        }
        val checks = patterns.take(25).map { pattern ->
            val regexStr = patternToRegexString(pattern)
            val quoted = JSONObject.quote(regexStr)
            "new RegExp($quoted,'i').test(location.href)"
        }
        return checks.joinToString(" || ").ifBlank { "true" }
    }

    private fun patternToRegexString(pattern: String): String {
        val sb = StringBuilder("^")
        pattern.forEach { ch ->
            when (ch) {
                '*' -> sb.append(".*")
                '.', '?', '+', '^', '$', '{', '}', '(', ')', '|', '[', ']', '\\' -> sb.append('\\').append(ch)
                else -> sb.append(ch)
            }
        }
        sb.append('$')
        return sb.toString()
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        val list = mutableListOf<String>()
        for (i in 0 until length()) {
            val value = optString(i)
            if (value.isNotBlank()) list.add(value)
        }
        return list
    }
}
