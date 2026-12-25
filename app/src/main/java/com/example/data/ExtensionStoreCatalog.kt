package com.example.data

data class StoreExtensionListing(
    val id: String,
    val name: String,
    val shortDesc: String,
    val fullDesc: String,
    val version: String,
    val category: String,
    val author: String,
    val rating: String,
    val usersLabel: String,
    val iconKey: String,
    val accentColorHex: Long,
    val jsCode: String,
    val cssCode: String,
    val highlights: List<String>,
)

object ExtensionStoreCatalog {
    val categories = listOf(
        "Tất cả",
        "Tối ưu VR",
        "Chặn quảng cáo",
        "Giao diện web",
        "Năng suất",
        "Đa phương tiện",
        "Lập trình",
    )

    val listings: List<StoreExtensionListing> = listOf(
        StoreExtensionListing(
            id = "ad_tracker_shield",
            name = "Ad & Tracker Shield",
            shortDesc = "Chặn quảng cáo, banner gây nhiễu và trình theo dõi ở cấp mạng.",
            fullDesc = "Hoạt động trực tiếp trên bộ lọc yêu cầu mạng của QuestChrome kết hợp ẩn vùng quảng cáo bằng CSS. Tăng tốc tải trang và bảo vệ quyền riêng tư khi duyệt web trên Meta Quest 3S.",
            version = "3.4.1",
            category = "Chặn quảng cáo",
            author = "QuestGuard Labs",
            rating = "4.9",
            usersLabel = "12M+ lượt cài",
            iconKey = "shield",
            accentColorHex = 0xFF10B981,
            highlights = listOf(
                "Chặn host quảng cáo & analytics trực tiếp",
                "Ẩn khung banner, popup & placeholder trống",
                "Báo cáo số yêu cầu đã chặn theo thời gian thực",
            ),
            cssCode = """
                [id*="google_ads"], [class*="adsbygoogle"], [class*="ad-banner"],
                [class*="ad-container"], [id*="ad_container"], iframe[src*="doubleclick"],
                iframe[src*="googlesyndication"], .sponsored-ad, .taboola-widget,
                .outbrain-widget, div[data-ad-slot] {
                    display: none !important;
                    visibility: hidden !important;
                    height: 0 !important;
                    min-height: 0 !important;
                }
            """.trimIndent(),
            jsCode = """
                (function() {
                    if (window.__qcAdShieldActive) return;
                    window.__qcAdShieldActive = true;
                    const selectors = ['[id*="google_ads"]','ins.adsbygoogle','.ad-banner','div[data-ad-slot]','.sponsored-content'];
                    const sweep = () => {
                        selectors.forEach(s => document.querySelectorAll(s).forEach(el => el.remove()));
                    };
                    sweep();
                    new MutationObserver(sweep).observe(document.documentElement, {childList: true, subtree: true});
                    console.log('[Ad & Tracker Shield] Đang bảo vệ trang.');
                })();
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "dark_reader_pro",
            name = "Dark Reader Pro",
            shortDesc = "Chuyển mọi trang web sáng sang chế độ tối dịu mắt trong kính VR.",
            fullDesc = "Tự động đảo tông nền sáng gắt sang nền tối tương phản êm dịu cho ống kính pancake của Meta Quest 3S, đồng thời giữ nguyên màu gốc của ảnh và video.",
            version = "4.9.8",
            category = "Giao diện web",
            author = "Optics Dark Team",
            rating = "4.8",
            usersLabel = "9M+ lượt cài",
            iconKey = "dark_mode",
            accentColorHex = 0xFF6366F1,
            highlights = listOf(
                "Đảo màu thông minh cho trang web nền trắng",
                "Bảo toàn màu thật cho ảnh, video và canvas",
                "Giảm mỏi mắt đáng kể khi dùng VR ban đêm",
            ),
            cssCode = """
                html {
                    filter: invert(0.92) hue-rotate(180deg) !important;
                    background: #111318 !important;
                }
                img, video, picture, canvas, iframe, svg image, [style*="background-image"] {
                    filter: invert(1) hue-rotate(180deg) !important;
                }
            """.trimIndent(),
            jsCode = """
                console.log('[Dark Reader Pro] Đã bật chế độ tối cho trang hiện tại.');
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "vr_reading_comfort",
            name = "VR Reading Comfort",
            shortDesc = "Phóng to chữ, tăng khoảng cách dòng và tối ưu cột đọc cho VR.",
            fullDesc = "Tối ưu riêng cho khoảng cách đọc trong không gian 3D: mở rộng cỡ chữ, nới khoảng cách dòng, căn độ rộng văn bản hợp lý và tăng độ tương phản sắc nét.",
            version = "2.2.0",
            category = "Tối ưu VR",
            author = "Horizon Optics",
            rating = "4.9",
            usersLabel = "840K+ lượt cài",
            iconKey = "visibility",
            accentColorHex = 0xFF22D3EE,
            highlights = listOf(
                "Chữ sắc nét hơn với line-height 1.75",
                "Hạn chế chữ quá nhỏ gây nhòe trong VR",
                "Làm mềm độ tương phản gắt khi đọc bài dài",
            ),
            cssCode = """
                body, p, li, article, dd, dt {
                    font-size: max(18px, 1.08em) !important;
                    line-height: 1.72 !important;
                    letter-spacing: 0.015em !important;
                }
                article, main {
                    max-width: 960px !important;
                    margin-left: auto !important;
                    margin-right: auto !important;
                }
                p { margin-bottom: 1.1em !important; }
            """.trimIndent(),
            jsCode = """
                console.log('[VR Reading Comfort] Đã tối ưu văn bản cho kính VR.');
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "cinema_video_enhancer",
            name = "Video Theater Enhancer",
            shortDesc = "Chế độ rạp chiếu phim tối nền, phóng rộng khung video trên web.",
            fullDesc = "Giúp xem YouTube và các trang phát video trên Quest 3S đã mắt hơn: ẩn bớt thanh gợi ý rối mắt, tối nền xung quanh video và làm mượt thanh điều khiển.",
            version = "3.1.4",
            category = "Đa phương tiện",
            author = "CinemaVR Tools",
            rating = "4.8",
            usersLabel = "3.4M+ lượt cài",
            iconKey = "movie",
            accentColorHex = 0xFFF43F5E,
            highlights = listOf(
                "Nút nổi bật/tắt rạp chiếu ngay trên góc video",
                "Làm tối vùng xung quanh khung phát video",
                "Hoạt động tốt với YouTube, Twitch và HTML5 video",
            ),
            cssCode = """
                body.__qc_cinema {
                    background: #030407 !important;
                }
                body.__qc_cinema #secondary,
                body.__qc_cinema #comments,
                body.__qc_cinema #masthead-container {
                    opacity: 0.14 !important;
                    transition: opacity 0.25s ease !important;
                }
                body.__qc_cinema #masthead-container:hover,
                body.__qc_cinema #secondary:hover {
                    opacity: 1 !important;
                }
                video {
                    border-radius: 10px !important;
                }
            """.trimIndent(),
            jsCode = """
                (function() {
                    if (document.getElementById('__qc_cinema_btn')) return;
                    const hasVideo = () => document.querySelector('video') !== null;
                    if (!hasVideo()) return;
                    const btn = document.createElement('button');
                    btn.id = '__qc_cinema_btn';
                    btn.textContent = '🎬 Rạp VR';
                    Object.assign(btn.style, {
                        position: 'fixed', bottom: '18px', right: '18px', zIndex: '2147483645',
                        padding: '10px 16px', borderRadius: '999px', border: '1px solid rgba(56,189,248,0.6)',
                        background: 'rgba(10,15,28,0.88)', color: '#E0F2FE', fontSize: '14px',
                        fontWeight: '600', cursor: 'pointer', backdropFilter: 'blur(8px)',
                        boxShadow: '0 8px 24px rgba(0,0,0,0.45)'
                    });
                    btn.onclick = () => {
                        document.body.classList.toggle('__qc_cinema');
                        const active = document.body.classList.contains('__qc_cinema');
                        btn.textContent = active ? '☀ Thoát rạp' : '🎬 Rạp VR';
                    };
                    document.body.appendChild(btn);
                })();
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "vr_scroll_paddle",
            name = "VR Hand-Scroll Paddle",
            shortDesc = "Thanh cuộn nổi lên/xuống mượt mà cho tay cầm & cử chỉ tay VR.",
            fullDesc = "Bổ sung bộ nút cuộn trang lớn ở cạnh phải (Lên đầu, Cuộn lên, Cuộn xuống, Xuống cuối) giúp lướt web cực dễ mà không cần kéo thanh cuộn nhỏ.",
            version = "1.5.2",
            category = "Tối ưu VR",
            author = "QuestChrome Studio",
            rating = "4.9",
            usersLabel = "620K+ lượt cài",
            iconKey = "swap_vert",
            accentColorHex = 0xFF38BDF8,
            highlights = listOf(
                "Bốn nút lớn dễ bấm bằng tia laser tay cầm",
                "Cuộn mượt 75% chiều cao màn hình mỗi lần chạm",
                "Thiết kế kính mờ không che nội dung chính",
            ),
            cssCode = "",
            jsCode = """
                (function() {
                    if (document.getElementById('__qc_scroll_pad')) return;
                    const wrap = document.createElement('div');
                    wrap.id = '__qc_scroll_pad';
                    Object.assign(wrap.style, {
                        position: 'fixed', right: '14px', top: '50%', transform: 'translateY(-50%)',
                        zIndex: '2147483644', display: 'flex', flexDirection: 'column', gap: '8px',
                        padding: '6px', borderRadius: '18px', background: 'rgba(11,17,30,0.72)',
                        border: '1px solid rgba(56,189,248,0.35)', backdropFilter: 'blur(10px)'
                    });
                    const mk = (label, fn) => {
                        const b = document.createElement('button');
                        b.textContent = label;
                        Object.assign(b.style, {
                            width: '44px', height: '44px', borderRadius: '14px', border: 'none',
                            background: 'rgba(30,41,59,0.9)', color: '#E2E8F0', fontSize: '18px',
                            fontWeight: '700', cursor: 'pointer'
                        });
                        b.onclick = fn;
                        return b;
                    };
                    wrap.appendChild(mk('⤒', () => window.scrollTo({top: 0, behavior: 'smooth'})));
                    wrap.appendChild(mk('▲', () => window.scrollBy({top: -window.innerHeight * 0.72, behavior: 'smooth'})));
                    wrap.appendChild(mk('▼', () => window.scrollBy({top: window.innerHeight * 0.72, behavior: 'smooth'})));
                    wrap.appendChild(mk('⤓', () => window.scrollTo({top: document.body.scrollHeight, behavior: 'smooth'})));
                    document.body.appendChild(wrap);
                })();
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "fps_webxr_hud",
            name = "FPS & WebXR Monitor",
            shortDesc = "Hiển thị tốc độ khung hình FPS, kích thước khung và WebXR live.",
            fullDesc = "Công cụ hữu ích cho nhà phát triển và người chơi WebXR trên Meta Quest 3S. Theo dõi FPS thực tế, độ phân giải khung nhìn và khả năng hỗ trợ navigator.xr.",
            version = "1.8.0",
            category = "Lập trình",
            author = "XR DevKit",
            rating = "4.7",
            usersLabel = "310K+ lượt cài",
            iconKey = "speed",
            accentColorHex = 0xFFF59E0B,
            highlights = listOf(
                "Đo FPS liên tục bằng requestAnimationFrame",
                "Hiển thị viewport CSS thực & tỷ lệ DPR",
                "Tự phát hiện hỗ trợ WebXR trên trình duyệt",
            ),
            cssCode = "",
            jsCode = """
                (function() {
                    if (document.getElementById('__qc_fps_hud')) return;
                    const hud = document.createElement('div');
                    hud.id = '__qc_fps_hud';
                    Object.assign(hud.style, {
                        position: 'fixed', top: '10px', left: '10px', zIndex: '2147483646',
                        padding: '6px 12px', borderRadius: '10px', fontFamily: 'monospace',
                        fontSize: '12px', color: '#67E8F9', background: 'rgba(8,12,20,0.82)',
                        border: '1px solid rgba(34,211,238,0.4)', pointerEvents: 'none'
                    });
                    document.body.appendChild(hud);
                    let frames = 0, last = performance.now();
                    const xrOk = !!navigator.xr;
                    function tick(now) {
                        frames++;
                        if (now - last >= 700) {
                            const fps = Math.round(frames * 1000 / (now - last));
                            hud.textContent = fps + ' FPS  |  ' + window.innerWidth + '×' + window.innerHeight + '  |  XR:' + (xrOk ? 'ON' : 'OFF');
                            frames = 0; last = now;
                        }
                        if (document.getElementById('__qc_fps_hud')) requestAnimationFrame(tick);
                    }
                    requestAnimationFrame(tick);
                })();
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "quick_translate_vi",
            name = "Dịch nhanh Tiếng Việt",
            shortDesc = "Thêm nút dịch trang hiện tại sang Tiếng Việt chỉ bằng 1 chạm.",
            fullDesc = "Đặt một nút dịch gọn nhẹ ở góc trái dưới để mở bản dịch Google Translate tiếng Việt của bất kỳ trang web nước ngoài nào bạn đang xem.",
            version = "2.4.0",
            category = "Năng suất",
            author = "VietWeb Extensions",
            rating = "4.8",
            usersLabel = "1.9M+ lượt cài",
            iconKey = "translate",
            accentColorHex = 0xFF0EA5E9,
            highlights = listOf(
                "Dịch toàn bộ trang web sang Tiếng Việt tức thì",
                "Không tự động chạy khi đang ở Google Translate",
                "Nhẹ, gần như không tốn bộ nhớ",
            ),
            cssCode = "",
            jsCode = """
                (function() {
                    if (location.hostname.includes('translate.google')) return;
                    if (document.getElementById('__qc_translate_btn')) return;
                    const btn = document.createElement('button');
                    btn.id = '__qc_translate_btn';
                    btn.textContent = '🌐 Dịch VI';
                    Object.assign(btn.style, {
                        position: 'fixed', bottom: '18px', left: '18px', zIndex: '2147483644',
                        padding: '8px 14px', borderRadius: '999px', border: '1px solid rgba(14,165,233,0.55)',
                        background: 'rgba(12,22,38,0.88)', color: '#BAE6FD', fontSize: '13px',
                        fontWeight: '600', cursor: 'pointer', boxShadow: '0 6px 18px rgba(0,0,0,0.4)'
                    });
                    btn.onclick = () => {
                        const target = 'https://translate.google.com/translate?sl=auto&tl=vi&u=' + encodeURIComponent(location.href);
                        location.href = target;
                    };
                    document.body.appendChild(btn);
                })();
            """.trimIndent(),
        ),
        StoreExtensionListing(
            id = "focus_cookie_cleaner",
            name = "Cookie Banner Cleaner",
            shortDesc = "Tự động ẩn các hộp thông báo cookie & popup chắn tầm nhìn.",
            fullDesc = "Loại bỏ các banner xin quyền cookie cồng kềnh thường che mất nội dung trên các website hiện đại, giúp giao diện thoáng hơn trên màn hình VR.",
            version = "1.9.3",
            category = "Chặn quảng cáo",
            author = "CleanWeb Org",
            rating = "4.7",
            usersLabel = "2.1M+ lượt cài",
            iconKey = "cleaning_services",
            accentColorHex = 0xFFA855F7,
            highlights = listOf(
                "Tự ẩn banner cookie phổ biến (OneTrust, Cookiebot...)",
                "Mở khóa cuộn trang nếu bị hộp popup khóa overflow",
                "Không ảnh hưởng chức năng đăng nhập chính",
            ),
            cssCode = """
                #onetrust-banner-sdk, #CybotCookiebotDialog, .cookie-banner,
                .cookie-consent, .cc-window, [id*="cookie-notice"], [class*="cookie-popup"] {
                    display: none !important;
                }
                html, body {
                    overflow: auto !important;
                }
            """.trimIndent(),
            jsCode = """
                console.log('[Cookie Banner Cleaner] Đã làm sạch các hộp cookie chắn màn hình.');
            """.trimIndent(),
        ),
    )

    fun toEntity(listing: StoreExtensionListing): InstalledExtensionEntity =
        InstalledExtensionEntity(
            id = listing.id,
            name = listing.name,
            description = listing.shortDesc,
            version = listing.version,
            category = listing.category,
            author = listing.author,
            jsCode = listing.jsCode,
            cssCode = listing.cssCode,
            enabled = true,
            isPinned = true,
            isCustom = false,
            iconKey = listing.iconKey,
            accentColorHex = listing.accentColorHex,
        )
}

object AdBlockHostList {
    private val blockedHosts = setOf(
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "adservice.google.com",
        "pagead2.googlesyndication.com",
        "taboola.com",
        "outbrain.com",
        "scorecardresearch.com",
        "criteo.com",
        "criteo.net",
        "adnxs.com",
        "rubiconproject.com",
        "pubmatic.com",
        "openx.net",
        "adsafeprotected.com",
        "moatads.com",
        "quantserve.com",
        "popads.net",
        "propellerads.com",
        "amazon-adsystem.com",
        "advertising.com",
        "media.net",
        "mgid.com",
    )

    fun shouldBlock(host: String?): Boolean {
        if (host.isNullOrBlank()) return false
        val normalized = host.lowercase()
        return blockedHosts.any { normalized == it || normalized.endsWith(".$it") }
    }
}
