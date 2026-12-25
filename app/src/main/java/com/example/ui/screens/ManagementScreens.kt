package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.InternalUrls
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.DownloadEntity
import com.example.data.HistoryEntity
import com.example.data.InstalledExtensionEntity
import com.example.data.SearchEngine
import com.example.data.UserAgentProfile
import com.example.ui.components.VrIconButton
import com.example.ui.components.extensionIconFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrowserTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatTime(timestamp: Long): String {
    return SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()).format(Date(timestamp))
}

private fun formatBytes(bytes: Long): String {
    if (bytes <= 0) return "—"
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        else -> String.format(Locale.US, "%.1f MB", bytes / (1024f * 1024f))
    }
}

@Composable
private fun ManagementHeader(
    icon: ImageVector,
    title: String,
    subtitle: String,
    actions: @Composable () -> Unit = {},
) {
    val theme = LocalBrowserTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(theme.primaryAccent.copy(alpha = 0.2f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = theme.primaryAccent, modifier = Modifier.size(24.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
        actions()
    }
}

@Composable
fun ExtensionsManagerScreen(
    extensions: List<InstalledExtensionEntity>,
    onToggleEnabled: (String, Boolean) -> Unit,
    onTogglePinned: (String, Boolean) -> Unit,
    onUninstall: (String, String) -> Unit,
    onCreateCustom: (String, String, String, String) -> Unit,
    onImportLocalCrx: () -> Unit,
    onOpenStore: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    var showAddDialog by remember { mutableStateOf(false) }
    var inspectingEntity by remember { mutableStateOf<InstalledExtensionEntity?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.tabStripBg)
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().widthIn(max = 1040.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            ManagementHeader(
                icon = Icons.Rounded.Extension,
                title = "Tiện ích mở rộng đã cài",
                subtitle = "${extensions.count { it.enabled }} / ${extensions.size} tiện ích đang hoạt động • Có hỗ trợ CRX3",
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onImportLocalCrx,
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Text("Nhập .CRX")
                        }
                        OutlinedButton(
                            onClick = { showAddDialog = true },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Code, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Script mới")
                        }
                        Button(
                            onClick = onOpenStore,
                            colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent, contentColor = theme.onPrimary),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Storefront, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Cửa hàng")
                        }
                    }
                },
            )

            if (extensions.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.Extension,
                    title = "Chưa có tiện ích nào được cài đặt",
                    description = "Tìm & tải gói .CRX3 từ Chrome Web Store, cài gói tối ưu cho Quest 3S hoặc thêm script JS/CSS tùy chỉnh.",
                    actionLabel = "Khám phá Cửa hàng",
                    onAction = onOpenStore,
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(extensions, key = { it.id }) { ext ->
                        val accent = Color(ext.accentColorHex)
                        val sourceLabel = when (ext.sourceType) {
                            "CWS_CRX" -> "CWS CRX"
                            "LOCAL_CRX" -> "Tệp CRX"
                            "CUSTOM" -> "Script"
                            else -> "QuestChrome"
                        }
                        val scoreColor = when {
                            ext.compatibilityScore >= 75 -> theme.successColor
                            ext.compatibilityScore >= 45 -> Color(0xFFF59E0B)
                            else -> theme.dangerColor
                        }
                        Surface(
                            color = theme.surfaceCard,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, if (ext.enabled) accent.copy(alpha = 0.45f) else theme.borderColor),
                            modifier = Modifier.fillMaxWidth().clickable { inspectingEntity = ext },
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(accent.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(extensionIconFor(ext.iconKey), null, tint = accent, modifier = Modifier.size(22.dp))
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("${ext.name}  v${ext.version}", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                                        Surface(color = scoreColor.copy(alpha = 0.16f), shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                "MV${ext.manifestVersion} • ${ext.compatibilityScore}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = scoreColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                        Surface(color = theme.surfaceElevated, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                sourceLabel,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = theme.textSecondary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                    Text(ext.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                                VrIconButton(
                                    icon = Icons.Rounded.PushPin,
                                    contentDescription = if (ext.isPinned) "Bỏ ghim trên thanh công cụ" else "Ghim lên thanh công cụ",
                                    tint = if (ext.isPinned) theme.primaryAccent else theme.textSecondary.copy(alpha = 0.45f),
                                    onClick = { onTogglePinned(ext.id, !ext.isPinned) },
                                )
                                Switch(checked = ext.enabled, onCheckedChange = { onToggleEnabled(ext.id, it) })
                                VrIconButton(
                                    icon = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Gỡ cài đặt",
                                    tint = theme.dangerColor,
                                    onClick = { onUninstall(ext.id, ext.name) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        CustomExtensionDialog(
            onDismiss = { showAddDialog = false },
            onSave = { n, d, js, css ->
                onCreateCustom(n, d, js, css)
                showAddDialog = false
            },
        )
    }

    inspectingEntity?.let { entity ->
        com.example.ui.components.CompatibilityReportDialog(
            entity = entity,
            onDismiss = { inspectingEntity = null },
        )
    }
}

@Composable
fun HistoryScreen(
    history: List<HistoryEntity>,
    onOpenUrl: (String) -> Unit,
    onDeleteItem: (Long) -> Unit,
    onClearAll: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    var search by remember { mutableStateOf("") }
    val filtered = remember(history, search) {
        if (search.isBlank()) history
        else history.filter { it.title.contains(search, true) || it.url.contains(search, true) }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(theme.tabStripBg).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 960.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ManagementHeader(
                icon = Icons.Rounded.History,
                title = "Lịch sử duyệt web",
                subtitle = "${history.size} mục đã ghi nhận",
                actions = {
                    if (history.isNotEmpty()) {
                        OutlinedButton(onClick = onClearAll, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Icon(Icons.Rounded.DeleteOutline, null, tint = theme.dangerColor, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Xóa tất cả", color = theme.dangerColor)
                        }
                    }
                },
            )
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                label = { Text("Tìm trong lịch sử") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            if (filtered.isEmpty()) {
                EmptyStateCard(Icons.Rounded.History, "Chưa có lịch sử duyệt web", "Các trang web bạn truy cập ở chế độ thường sẽ hiển thị tại đây.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filtered, key = { it.id }) { item ->
                        Surface(
                            color = theme.surfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(item.url) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(formatTime(item.visitedAt), style = MaterialTheme.typography.labelSmall, color = theme.textSecondary, modifier = Modifier.width(86.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(item.url, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                VrIconButton(Icons.Rounded.DeleteOutline, "Xóa mục", onClick = { onDeleteItem(item.id) }, tint = theme.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BookmarksScreen(
    bookmarks: List<BookmarkEntity>,
    onOpenUrl: (String) -> Unit,
    onAddBookmark: (String, String) -> Unit,
    onRemoveBookmark: (Long) -> Unit,
) {
    val theme = LocalBrowserTheme.current
    var showAdd by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().background(theme.tabStripBg).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 960.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ManagementHeader(
                icon = Icons.Rounded.Bookmark,
                title = "Trình quản lý Dấu trang",
                subtitle = "${bookmarks.size} trang đã lưu",
                actions = {
                    Button(
                        onClick = { showAdd = true },
                        colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent, contentColor = theme.onPrimary),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Thêm mới")
                    }
                },
            )
            if (bookmarks.isEmpty()) {
                EmptyStateCard(Icons.Rounded.Bookmark, "Chưa có dấu trang nào", "Nhấn biểu tượng ngôi sao trên thanh địa chỉ để lưu trang yêu thích.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(bookmarks, key = { it.id }) { bm ->
                        Surface(
                            color = theme.surfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth().clickable { onOpenUrl(bm.url) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(bm.accentColorHex)))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(bm.title, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(bm.url, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                VrIconButton(Icons.Rounded.DeleteOutline, "Xóa dấu trang", onClick = { onRemoveBookmark(bm.id) }, tint = theme.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        var title by remember { mutableStateOf("") }
        var url by remember { mutableStateOf("https://") }
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Thêm dấu trang") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Tên hiển thị") }, singleLine = true)
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("Địa chỉ URL") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = { onAddBookmark(title.trim(), url.trim()); showAdd = false },
                    enabled = url.isNotBlank(),
                ) { Text("Lưu") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Hủy") } },
        )
    }
}

@Composable
fun DownloadsScreen(
    downloads: List<DownloadEntity>,
    onDelete: (DownloadEntity) -> Unit,
    onClearAll: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Column(
        modifier = Modifier.fillMaxSize().background(theme.tabStripBg).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 960.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            ManagementHeader(
                icon = Icons.Rounded.Download,
                title = "Tệp đã tải xuống",
                subtitle = "${downloads.size} tệp được lưu trong bộ nhớ ứng dụng",
                actions = {
                    if (downloads.isNotEmpty()) {
                        OutlinedButton(onClick = onClearAll, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                            Text("Dọn danh sách")
                        }
                    }
                },
            )
            if (downloads.isEmpty()) {
                EmptyStateCard(Icons.Rounded.Download, "Chưa có tệp tải xuống", "Mọi tệp bạn tải về từ trình duyệt sẽ được liệt kê an toàn tại đây.")
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(downloads, key = { it.id }) { item ->
                        val statusLabel = when (item.status) {
                            "COMPLETED" -> "Hoàn tất"
                            "DOWNLOADING" -> "Đang tải..."
                            else -> "Thất bại"
                        }
                        val statusColor = when (item.status) {
                            "COMPLETED" -> theme.successColor
                            "DOWNLOADING" -> theme.primaryAccent
                            else -> theme.dangerColor
                        }
                        Surface(
                            color = theme.surfaceCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.6f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Icon(Icons.Rounded.Download, null, tint = statusColor)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.fileName, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("$statusLabel • ${formatBytes(item.bytesTotal)} • ${formatTime(item.createdAt)}", style = MaterialTheme.typography.bodySmall, color = statusColor)
                                }
                                VrIconButton(Icons.Rounded.DeleteOutline, "Xóa", onClick = { onDelete(item) }, tint = theme.textSecondary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    settings: BrowserSettings,
    onUpdateSearchEngine: (String) -> Unit,
    onUpdateUserAgent: (String) -> Unit,
    onSetBookmarksBar: (Boolean) -> Unit,
    onSetVrTheater: (Boolean) -> Unit,
    onSetVrGlow: (Boolean) -> Unit,
    onSetVrScroll: (Boolean) -> Unit,
    onSetJsEnabled: (Boolean) -> Unit,
    onSetBlockPopups: (Boolean) -> Unit,
    onSetBlockTrackers: (Boolean) -> Unit,
    onSetThirdPartyCookies: (Boolean) -> Unit,
    onSetForceDark: (Boolean) -> Unit,
    onOpenThemes: () -> Unit,
    onClearAllData: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.tabStripBg)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(modifier = Modifier.fillMaxWidth().widthIn(max = 880.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            ManagementHeader(
                icon = Icons.Rounded.Settings,
                title = "Cài đặt QuestChrome",
                subtitle = "Công cụ tìm kiếm, quyền riêng tư, User-Agent PC và tùy chỉnh VR",
                actions = {
                    OutlinedButton(onClick = onOpenThemes, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Chủ đề")
                    }
                },
            )

            SettingsSectionCard(title = "Công cụ tìm kiếm") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SearchEngine.entries.forEach { engine ->
                        FilterChip(
                            selected = settings.searchEngineId == engine.id,
                            onClick = { onUpdateSearchEngine(engine.id) },
                            label = { Text(engine.label) },
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }
            }

            SettingsSectionCard(title = "Nhận diện trình duyệt (User-Agent)") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserAgentProfile.entries.forEach { ua ->
                        val selected = settings.userAgentId == ua.id
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) theme.primaryAccent.copy(alpha = 0.14f) else Color.Transparent)
                                .clickable { onUpdateUserAgent(ua.id) }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ua.label, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal), color = if (selected) theme.primaryAccent else theme.textPrimary)
                                Text(ua.userAgent, style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily), color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            SettingsSectionCard(title = "Giao diện & Trải nghiệm Meta Quest 3S") {
                SettingSwitchRow("Hiển thị thanh dấu trang", "Giống thanh Bookmarks trên Chrome PC", settings.showBookmarksBar, onSetBookmarksBar)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Chế độ rạp chiếu OLED", "Giảm chói tối đa trong kính VR", settings.vrTheaterMode, onSetVrTheater)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Viền sáng không gian VR", "Tạo chiều sâu khi mở cửa sổ nổi", settings.vrCurvedGlow, onSetVrGlow)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Cụm nút cuộn cử chỉ tay", "Nút Lên/Xuống lớn bên phải màn hình", settings.vrHandScrollControls, onSetVrScroll)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Ép chế độ tối mọi trang web", "Tự làm dịu nền trắng gắt", settings.forceWebDarkMode, onSetForceDark)
            }

            SettingsSectionCard(title = "Quyền riêng tư & Bảo mật") {
                SettingSwitchRow("Chặn quảng cáo & trình theo dõi", "Lọc trực tiếp tên miền theo dõi phổ biến", settings.blockTrackersGlobal, onSetBlockTrackers)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Chặn cửa sổ bật lên (Popups)", "Ngăn trang tự mở tab quảng cáo", settings.blockPopups, onSetBlockPopups)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Cho phép JavaScript", "Cần thiết cho phần lớn trang web hiện đại", settings.javaScriptEnabled, onSetJsEnabled)
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
                SettingSwitchRow("Cookie bên thứ ba", "Tắt để tăng bảo mật, bật nếu cần đăng nhập nhúng", settings.thirdPartyCookies, onSetThirdPartyCookies)
                Spacer(Modifier.height(10.dp))
                OutlinedButton(
                    onClick = onClearAllData,
                    border = BorderStroke(1.dp, theme.dangerColor.copy(alpha = 0.5f)),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = theme.dangerColor)
                    Spacer(Modifier.width(8.dp))
                    Text("Xóa lịch sử, cookie & bộ nhớ đệm", color = theme.dangerColor)
                }
            }
        }
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Surface(
        color = theme.surfaceCard,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, theme.borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = theme.primaryAccent)
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun EmptyStateCard(
    icon: ImageVector,
    title: String,
    description: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val theme = LocalBrowserTheme.current
    Surface(
        color = theme.surfaceCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, theme.borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(icon, null, tint = theme.primaryAccent.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
            Text(description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(4.dp))
                Button(onClick = onAction, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                    Text(actionLabel)
                }
            }
        }
    }
}
