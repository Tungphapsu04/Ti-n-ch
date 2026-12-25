package com.example.browser.crx

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import java.util.regex.Pattern

data class WebStoreSearchResult(
    val extensionId: String,
    val title: String,
    val description: String,
    val storeUrl: String,
    val categoryHint: String,
)

data class DownloadedCrxPayload(
    val extensionId: String,
    val rawBytes: ByteArray,
    val fallbackTitle: String?,
    val fallbackDescription: String?,
    val sizeBytes: Long,
)

class ChromeWebStoreClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val desktopUa =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    private val extIdPattern = Pattern.compile("([a-p]{32})")

    /**
     * Extracts a 32-character Chrome Web Store extension ID from a URL or raw ID.
     */
    fun extractExtensionId(input: String?): String? {
        if (input.isNullOrBlank()) return null
        val trimmed = input.trim()
        if (trimmed.matches(Regex("^[a-p]{32}$"))) return trimmed

        if (trimmed.contains("chromewebstore.google.com/detail/") ||
            trimmed.contains("chrome.google.com/webstore/detail/")
        ) {
            val pathPart = trimmed.substringBefore('?').substringBefore('#')
            val matcher = extIdPattern.matcher(pathPart)
            var lastMatch: String? = null
            while (matcher.find()) {
                lastMatch = matcher.group(1)
            }
            return lastMatch
        }
        return null
    }

    /**
     * Builds the official Google Chrome Web Store search URL for exploring extensions directly.
     */
    fun buildStoreSearchUrl(query: String): String {
        val encoded = URLEncoder.encode(query.trim(), "UTF-8")
        return "https://chromewebstore.google.com/search/$encoded"
    }

    /**
     * Curated popular real Chrome Web Store extension IDs for quick one-tap download & testing
     * alongside live Chrome Web Store search and arbitrary URL/ID installation.
     */
    val popularStoreEntries: List<WebStoreSearchResult> = listOf(
        WebStoreSearchResult(
            extensionId = "eimadpbcbfnmbkopoojfekhnkhdbieeh",
            title = "Dark Reader",
            description = "Chế độ tối cho mọi trang web, giảm mỏi mắt trong kính VR.",
            storeUrl = "https://chromewebstore.google.com/detail/dark-reader/eimadpbcbfnmbkopoojfekhnkhdbieeh",
            categoryHint = "Giao diện",
        ),
        WebStoreSearchResult(
            extensionId = "clngdbkpkpeebahjckkjfobafhncgmne",
            title = "Stylus",
            description = "Tùy biến giao diện CSS cho mọi website theo sở thích.",
            storeUrl = "https://chromewebstore.google.com/detail/stylus/clngdbkpkpeebahjckkjfobafhncgmne",
            categoryHint = "Giao diện",
        ),
        WebStoreSearchResult(
            extensionId = "aapbdbdomjkkjkaonfhkkikfgjllcleb",
            title = "Google Translate",
            description = "Dịch nhanh trang web và đoạn văn bản bằng Google Dịch.",
            storeUrl = "https://chromewebstore.google.com/detail/google-translate/aapbdbdomjkkjkaonfhkkikfgjllcleb",
            categoryHint = "Năng suất",
        ),
        WebStoreSearchResult(
            extensionId = "nngceckbapebfimnlniiiahkandclblb",
            title = "Bitwarden",
            description = "Trình quản lý mật khẩu mã nguồn mở (tương thích một phần).",
            storeUrl = "https://chromewebstore.google.com/detail/bitwarden/nngceckbapebfimnlniiiahkandclblb",
            categoryHint = "Bảo mật",
        ),
        WebStoreSearchResult(
            extensionId = "cjpalhdlnbpafiamejdnhcphjbkeiagm",
            title = "uBlock Origin",
            description = "Bộ lọc quảng cáo mạnh mẽ (chủ yếu chạy bằng content_scripts & CSS).",
            storeUrl = "https://chromewebstore.google.com/detail/ublock-origin/cjpalhdlnbpafiamejdnhcphjbkeiagm",
            categoryHint = "Chặn quảng cáo",
        ),
        WebStoreSearchResult(
            extensionId = "dhdgffkkebhmkfjojejmpbldmpobfkfo",
            title = "Tampermonkey",
            description = "Quản lý userscript JavaScript tùy chỉnh trên trình duyệt.",
            storeUrl = "https://chromewebstore.google.com/detail/tampermonkey/dhdgffkkebhmkfjojejmpbldmpobfkfo",
            categoryHint = "Lập trình",
        ),
        WebStoreSearchResult(
            extensionId = "bnomihfieiccainjcjblhegjgglakjdd",
            title = "Improve YouTube!",
            description = "Tối ưu trải nghiệm xem video YouTube kiểu rạp chiếu trên PC/VR.",
            storeUrl = "https://chromewebstore.google.com/detail/improve-youtube/bnomihfieiccainjcjblhegjgglakjdd",
            categoryHint = "Đa phương tiện",
        ),
        WebStoreSearchResult(
            extensionId = "gighmmpiobklfepjocnamgkkbiglidom",
            title = "AdBlock",
            description = "Chặn quảng cáo phổ biến trên YouTube, báo chí và mạng xã hội.",
            storeUrl = "https://chromewebstore.google.com/detail/adblock/gighmmpiobklfepjocnamgkkbiglidom",
            categoryHint = "Chặn quảng cáo",
        ),
    )

    /**
     * Fetches the real CRX3 package from Google's official Chrome extension update server
     * and enriches metadata from the store detail page if reachable.
     */
    suspend fun downloadExtensionCrx(extensionId: String): DownloadedCrxPayload =
        withContext(Dispatchers.IO) {
            val cleanId = extractExtensionId(extensionId)
                ?: error("Mã ID extension không hợp lệ (cần đúng 32 ký tự a-p hoặc URL Chrome Web Store).")

            val crxUrl = "https://clients2.google.com/service/update2/crx" +
                "?response=redirect&prodversion=131.0.6778.204&acceptformat=crx2,crx3" +
                "&x=id%3D$cleanId%26installsource%3Dondemand%26uc"

            val request = Request.Builder()
                .url(crxUrl)
                .header("User-Agent", desktopUa)
                .build()

            val bytes = client.newCall(request).execute().use { resp ->
                if (!resp.isSuccessful) {
                    error("Không thể tải gói CRX (HTTP ${resp.code}). Vui lòng kiểm tra ID hoặc kết nối mạng.")
                }
                val bodyBytes = resp.body?.bytes()
                    ?: error("Máy chủ Chrome Web Store trả về dữ liệu trống.")
                if (bodyBytes.size < 32) {
                    error("Extension này không cho phép tải trực tiếp hoặc ID không tồn tại.")
                }
                bodyBytes
            }

            val meta = fetchOpenGraphMeta(cleanId)
            DownloadedCrxPayload(
                extensionId = cleanId,
                rawBytes = bytes,
                fallbackTitle = meta.first,
                fallbackDescription = meta.second,
                sizeBytes = bytes.size.toLong(),
            )
        }

    private fun fetchOpenGraphMeta(extensionId: String): Pair<String?, String?> {
        return try {
            val req = Request.Builder()
                .url("https://chromewebstore.google.com/detail/$extensionId")
                .header("User-Agent", desktopUa)
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null to null
                val html = resp.body?.string().orEmpty().take(120_000)
                val title = Regex("""<meta\s+property=["']og:title["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)
                    ?.replace(" - Chrome Web Store", "")
                    ?.trim()
                val desc = Regex("""<meta\s+property=["']og:description["']\s+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                    .find(html)?.groupValues?.getOrNull(1)
                    ?.trim()
                title to desc
            }
        } catch (_: Exception) {
            null to null
        }
    }
}
