package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.browser.InternalUrls
import com.example.data.ExtensionStoreCatalog
import com.example.data.InstalledExtensionEntity
import com.example.data.StoreExtensionListing
import com.example.ui.components.extensionIconFor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrowserTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoreScreen(
    installedExtensions: List<InstalledExtensionEntity>,
    popularCwsEntries: List<com.example.browser.crx.WebStoreSearchResult>,
    onInstallExtension: (StoreExtensionListing) -> Unit,
    onInstallFromCws: (String) -> Unit,
    onSearchCws: (String) -> Unit,
    onImportLocalCrx: () -> Unit,
    onUninstallExtension: (String, String) -> Unit,
    onToggleExtension: (String, Boolean) -> Unit,
    onCreateCustomExtension: (String, String, String, String) -> Unit,
    onOpenUrl: (String) -> Unit,
) {
    val theme = LocalBrowserTheme.current
    var selectedCategory by remember { mutableStateOf("Tất cả") }
    var showCustomDialog by remember { mutableStateOf(false) }
    var cwsQuery by remember { mutableStateOf("") }

    val filtered = remember(selectedCategory) {
        if (selectedCategory == "Tất cả") ExtensionStoreCatalog.listings
        else ExtensionStoreCatalog.listings.filter { it.category == selectedCategory }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(theme.tabStripBg)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // Hero Banner
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .border(1.dp, theme.borderColor, RoundedCornerShape(22.dp)),
            ) {
                val bannerPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_store_banner_1798157740162)
                } else null
                AsyncImage(
                    model = R.drawable.img_store_banner_1798157740162,
                    contentDescription = "Banner cửa hàng QuestChrome",
                    placeholder = bannerPainter,
                    error = bannerPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color(0xF00B1220),
                                    Color(0xC00B1220),
                                    Color(0x300B1220),
                                )
                            )
                        ),
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        "Cửa hàng Tiện ích & Chrome Web Store",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tìm kiếm, tải gói .CRX3 trực tiếp từ Chrome Web Store, kiểm tra tương thích VR và cài đặt mượt mà trên Meta Quest 3S.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCBD5E1),
                        modifier = Modifier.widthIn(max = 580.dp),
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = { onOpenUrl("https://chromewebstore.google.com") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryAccent,
                                contentColor = theme.onPrimary,
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_open_chrome_webstore"),
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Duyệt Chrome Web Store")
                        }
                        OutlinedButton(
                            onClick = onImportLocalCrx,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_import_local_crx"),
                        ) {
                            Text("Nhập .CRX / .ZIP", color = Color.White)
                        }
                        OutlinedButton(
                            onClick = { onOpenUrl(InternalUrls.THEMES) },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Palette, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Chủ đề", color = Color.White)
                        }
                    }
                }
            }

            // Direct Chrome Web Store Search & CRX3 URL/ID Installer Card
            Surface(
                color = theme.surfaceCard,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        "Tìm & Cài trực tiếp từ Chrome Web Store (CRX3)",
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                    )
                    Text(
                        "Nhập từ khóa để tìm trên Chrome Web Store, hoặc dán URL trang tiện ích / mã ID 32 ký tự để tải gói CRX3, giải nén và cài thẳng vào QuestChrome.",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = cwsQuery,
                            onValueChange = { cwsQuery = it },
                            label = { Text("Từ khóa, URL Chrome Web Store hoặc ID 32 ký tự") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_cws_query"),
                        )
                        Button(
                            onClick = { onSearchCws(cwsQuery) },
                            enabled = cwsQuery.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = theme.primaryAccent,
                                contentColor = theme.onPrimary,
                            ),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 52.dp)
                                .testTag("btn_cws_go"),
                        ) {
                            Text("Tìm / Cài đặt")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = { showCustomDialog = true },
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("btn_add_custom_script"),
                        ) {
                            Icon(Icons.Rounded.Code, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Thêm Script JS/CSS")
                        }
                        Text(
                            "Hỗ trợ polyfill chrome.storage • chrome.runtime • chrome.i18n • chrome.tabs",
                            style = MaterialTheme.typography.labelSmall,
                            color = theme.textSecondary,
                        )
                    }
                }
            }

            // Real Chrome Web Store One-Tap Downloads
            Text(
                "Extension thật phổ biến trên Chrome Web Store",
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                popularCwsEntries.forEach { entry ->
                    val alreadyInstalled = installedExtensions.any { it.id == entry.extensionId }
                    Surface(
                        color = theme.surfaceCard,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (alreadyInstalled) theme.successColor.copy(alpha = 0.55f) else theme.borderColor,
                        ),
                        modifier = Modifier.widthIn(min = 250.dp, max = 358.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text(entry.title, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Surface(color = theme.primaryAccent.copy(alpha = 0.14f), shape = RoundedCornerShape(6.dp)) {
                                    Text(entry.categoryHint, style = MaterialTheme.typography.labelSmall, color = theme.primaryAccent, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                }
                            }
                            Text(entry.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { onInstallFromCws(entry.extensionId) },
                                    enabled = !alreadyInstalled,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = theme.primaryAccent,
                                        contentColor = theme.onPrimary,
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .defaultMinSize(minHeight = 48.dp)
                                        .testTag("btn_install_cws_${entry.extensionId}"),
                                ) {
                                    Text(if (alreadyInstalled) "Đã cài" else "Tải & Cài CRX")
                                }
                                OutlinedButton(
                                    onClick = { onOpenUrl(entry.storeUrl) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = "Mở trang cửa hàng", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Built-in QuestChrome Optimized Modules
            Text(
                "Module tối ưu sẵn cho Meta Quest 3S",
                style = MaterialTheme.typography.titleLarge,
                color = theme.textPrimary,
            )

            // Category Filter Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExtensionStoreCatalog.categories.forEach { cat ->
                    val selected = cat == selectedCategory
                    FilterChip(
                        selected = selected,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = theme.primaryAccent.copy(alpha = 0.22f),
                            selectedLabelColor = theme.primaryAccent,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }

            // Extension Cards Grid
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                filtered.forEach { listing ->
                    val installed = installedExtensions.firstOrNull { it.id == listing.id }
                    StoreExtensionCard(
                        listing = listing,
                        installedEntity = installed,
                        onInstall = { onInstallExtension(listing) },
                        onToggle = { enabled -> onToggleExtension(listing.id, enabled) },
                        onUninstall = { onUninstallExtension(listing.id, listing.name) },
                        modifier = Modifier.widthIn(min = 290.dp, max = 358.dp),
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        CustomExtensionDialog(
            onDismiss = { showCustomDialog = false },
            onSave = { name, desc, js, css ->
                onCreateCustomExtension(name, desc, js, css)
                showCustomDialog = false
            },
        )
    }
}

@Composable
private fun StoreExtensionCard(
    listing: StoreExtensionListing,
    installedEntity: InstalledExtensionEntity?,
    onInstall: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onUninstall: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    val accent = Color(listing.accentColorHex)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = theme.surfaceCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (installedEntity != null) accent.copy(alpha = 0.55f) else theme.borderColor,
        ),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(accent.copy(alpha = 0.18f))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(14.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = extensionIconFor(listing.iconKey),
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = listing.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${listing.author} • v${listing.version}",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                    )
                }
            }

            Text(
                text = listing.shortDesc,
                style = MaterialTheme.typography.bodyMedium,
                color = theme.textPrimary.copy(alpha = 0.9f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Rounded.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                    Text(listing.rating, style = MaterialTheme.typography.labelSmall, color = theme.textPrimary)
                }
                Text("•", color = theme.textSecondary)
                Text(listing.usersLabel, style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                Spacer(Modifier.weight(1f))
                Surface(
                    color = accent.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                ) {
                    Text(
                        listing.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }

            if (installedEntity == null) {
                Button(
                    onClick = onInstall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = theme.primaryAccent,
                        contentColor = theme.onPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("install_ext_${listing.id}"),
                ) {
                    Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Thêm vào QuestChrome")
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = theme.successColor, modifier = Modifier.size(18.dp))
                        Text("Đã cài đặt", style = MaterialTheme.typography.labelMedium, color = theme.successColor)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Switch(checked = installedEntity.enabled, onCheckedChange = onToggle)
                        OutlinedButton(
                            onClick = onUninstall,
                            border = BorderStroke(1.dp, theme.dangerColor.copy(alpha = 0.5f)),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Gỡ", tint = theme.dangerColor, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CustomExtensionDialog(
    onDismiss: () -> Unit,
    onSave: (name: String, description: String, jsCode: String, cssCode: String) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var css by remember { mutableStateOf("/* Ví dụ: body { font-size: 18px !important; } */") }
    var js by remember { mutableStateOf("// Ví dụ: console.log('Xin chào từ module tùy chỉnh!');") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thêm Script / Module tùy chỉnh") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Tên tiện ích") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Mô tả ngắn") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = css,
                    onValueChange = { css = it },
                    label = { Text("Mã CSS (tự động chèn)") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = js,
                    onValueChange = { js = it },
                    label = { Text("Mã JavaScript (Userscript)") },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim(), desc.trim(), js, css) },
                enabled = name.isNotBlank() || js.isNotBlank() || css.isNotBlank(),
            ) {
                Text("Cài đặt")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Hủy") }
        },
    )
}
