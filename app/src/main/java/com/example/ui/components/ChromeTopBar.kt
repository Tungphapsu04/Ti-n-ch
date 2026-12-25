package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Vrpano
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.BrowserTab
import com.example.browser.BrowserUiState
import com.example.browser.InternalUrls
import com.example.browser.OmniboxSuggestion
import com.example.browser.SuggestionKind
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.data.InstalledExtensionEntity
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrowserTheme

@Composable
fun ChromeTopBar(
    uiState: BrowserUiState,
    settings: BrowserSettings,
    bookmarks: List<BookmarkEntity>,
    extensions: List<InstalledExtensionEntity>,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: (Boolean) -> Unit,
    onReopenClosedTab: () -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit,
    onToggleMuteTab: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReloadOrStop: () -> Unit,
    onHome: () -> Unit,
    onOmniboxChange: (String) -> Unit,
    onOmniboxFocus: (Boolean) -> Unit,
    onOmniboxSubmit: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onOpenInternal: (String) -> Unit,
    onNavigateBookmark: (String) -> Unit,
    onToggleExtensionPopup: (String?) -> Unit,
    onToggleExtensionEnabled: (String, Boolean) -> Unit,
    onOpenVrPanel: () -> Unit,
    onToggleFindInPage: (Boolean) -> Unit,
    onFindQueryChange: (String) -> Unit,
    onFindNext: (Boolean) -> Unit,
    onToggleDevTools: () -> Unit,
    onShareUrl: (String) -> Unit,
    onCopyUrl: (String) -> Unit,
    onClearDataQuick: () -> Unit,
    compactMode: Boolean,
) {
    val theme = LocalBrowserTheme.current
    val activeTab = uiState.activeTab
    val isBookmarked = remember(bookmarks, activeTab.url) {
        bookmarks.any { it.url == activeTab.url }
    }
    var showOverflowMenu by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.tabStripBg),
    ) {
        // 1. Desktop Chrome Tab Strip
        ChromeTabStrip(
            tabs = uiState.tabs,
            activeTabId = uiState.activeTabId,
            hasClosedTabs = uiState.closedTabs.isNotEmpty(),
            isVrTheater = settings.vrTheaterMode,
            onSelectTab = onSelectTab,
            onCloseTab = onCloseTab,
            onNewTab = { onNewTab(false) },
            onNewIncognitoTab = { onNewTab(true) },
            onReopenClosedTab = onReopenClosedTab,
            onDuplicateTab = onDuplicateTab,
            onTogglePinTab = onTogglePinTab,
            onToggleMuteTab = onToggleMuteTab,
            onCloseOtherTabs = onCloseOtherTabs,
        )

        // 2. Chrome PC Omnibox Toolbar
        Surface(
            color = theme.toolbarBg,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    VrIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Quay lại",
                        enabled = activeTab.canGoBack,
                        onClick = onBack,
                        testTag = "btn_back",
                    )
                    VrIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = "Tiến tới",
                        enabled = activeTab.canGoForward,
                        onClick = onForward,
                        testTag = "btn_forward",
                    )
                    VrIconButton(
                        icon = if (activeTab.isLoading) Icons.Rounded.Close else Icons.Rounded.Refresh,
                        contentDescription = if (activeTab.isLoading) "Dừng" else "Tải lại",
                        onClick = onReloadOrStop,
                        testTag = "btn_reload",
                    )
                    if (!compactMode) {
                        VrIconButton(
                            icon = Icons.Rounded.Home,
                            contentDescription = "Trang chủ",
                            onClick = onHome,
                            testTag = "btn_home",
                        )
                    }

                    // Omnibox pill
                    OmniboxField(
                        text = uiState.omniboxText,
                        activeTab = activeTab,
                        isFocused = uiState.isOmniboxFocused,
                        isBookmarked = isBookmarked,
                        compactMode = compactMode,
                        onTextChange = onOmniboxChange,
                        onFocusChange = onOmniboxFocus,
                        onSubmit = onOmniboxSubmit,
                        onToggleBookmark = onToggleBookmark,
                        onToggleDesktopMode = onToggleDesktopMode,
                        onResetZoom = onResetZoom,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 4.dp),
                    )

                    // Pinned Extensions Toolbar Icons (visible on PC/VR wide screens)
                    if (!compactMode) {
                        val pinnedExts = extensions.filter { it.isPinned }.take(4)
                        pinnedExts.forEach { ext ->
                            Box {
                                VrIconButton(
                                    icon = extensionIconFor(ext.iconKey),
                                    contentDescription = ext.name,
                                    tint = if (ext.enabled) Color(ext.accentColorHex) else theme.textSecondary.copy(alpha = 0.45f),
                                    onClick = { onToggleExtensionPopup(ext.id) },
                                    testTag = "btn_ext_${ext.id}",
                                )
                                DropdownMenu(
                                    expanded = uiState.activeExtensionPopupId == ext.id,
                                    onDismissRequest = { onToggleExtensionPopup(null) },
                                    containerColor = theme.surfaceElevated,
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .width(260.dp)
                                            .padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                imageVector = extensionIconFor(ext.iconKey),
                                                contentDescription = null,
                                                tint = Color(ext.accentColorHex),
                                                modifier = Modifier.size(22.dp),
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(ext.name, style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                                                Text("v${ext.version} • ${ext.category}", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                            }
                                            Switch(
                                                checked = ext.enabled,
                                                onCheckedChange = { onToggleExtensionEnabled(ext.id, it) },
                                            )
                                        }
                                        Text(ext.description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                                        Surface(
                                            color = theme.surfaceCard,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .minimumInteractiveComponentSize()
                                                .clickable {
                                                    onToggleExtensionPopup(null)
                                                    onOpenInternal(InternalUrls.EXTENSIONS)
                                                },
                                        ) {
                                            Text(
                                                "Quản lý tiện ích mở rộng",
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = theme.primaryAccent,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Extensions Store puzzle button
                        VrIconButton(
                            icon = Icons.Rounded.Extension,
                            contentDescription = "Cửa hàng tiện ích",
                            tint = theme.textPrimary,
                            onClick = { onOpenInternal(InternalUrls.EXTENSIONS) },
                            testTag = "btn_extensions",
                        )
                    }

                    // VR Comfort button
                    VrIconButton(
                        icon = Icons.Rounded.Vrpano,
                        contentDescription = "Tùy chỉnh VR Meta Quest 3S",
                        tint = if (settings.vrTheaterMode || uiState.isVrControlPanelOpen) theme.vrGlowColor else theme.textPrimary,
                        activeBg = if (uiState.isVrControlPanelOpen) theme.vrGlowColor.copy(alpha = 0.2f) else null,
                        onClick = onOpenVrPanel,
                        testTag = "btn_vr_mode",
                    )

                    // Overflow Chrome PC Menu
                    Box {
                        VrIconButton(
                            icon = Icons.Rounded.MoreVert,
                            contentDescription = "Menu trình duyệt",
                            onClick = { showOverflowMenu = true },
                            testTag = "btn_overflow_menu",
                        )
                        ChromeOverflowMenu(
                            expanded = showOverflowMenu,
                            activeTab = activeTab,
                            settings = settings,
                            onDismiss = { showOverflowMenu = false },
                            onNewTab = { showOverflowMenu = false; onNewTab(false) },
                            onNewIncognito = { showOverflowMenu = false; onNewTab(true) },
                            onOpenInternal = { showOverflowMenu = false; onOpenInternal(it) },
                            onToggleDesktop = { showOverflowMenu = false; onToggleDesktopMode() },
                            onAdjustZoom = onAdjustZoom,
                            onResetZoom = onResetZoom,
                            onFindInPage = { showOverflowMenu = false; onToggleFindInPage(true) },
                            onToggleDevTools = { showOverflowMenu = false; onToggleDevTools() },
                            onShare = { showOverflowMenu = false; onShareUrl(activeTab.url) },
                            onCopyUrl = { showOverflowMenu = false; onCopyUrl(activeTab.url) },
                            onClearData = { showOverflowMenu = false; onClearDataQuick() },
                        )
                    }
                }

                // Omnibox Autocomplete Dropdown
                AnimatedVisibility(visible = uiState.isOmniboxFocused && uiState.suggestions.isNotEmpty()) {
                    OmniboxSuggestionsList(
                        suggestions = uiState.suggestions,
                        onSelect = { onOmniboxSubmit(it.targetUrl) },
                    )
                }

                // 3. Bookmarks Bar (Chrome PC signature strip)
                if (settings.showBookmarksBar && !compactMode) {
                    BookmarksBar(
                        bookmarks = bookmarks,
                        onOpenBookmark = onNavigateBookmark,
                        onOpenStore = { onOpenInternal(InternalUrls.STORE) },
                        onOpenThemes = { onOpenInternal(InternalUrls.THEMES) },
                    )
                }

                // 4. Find in Page bar
                AnimatedVisibility(visible = uiState.findInPage.isOpen) {
                    FindInPageBar(
                        query = uiState.findInPage.query,
                        activeMatch = uiState.findInPage.activeMatch,
                        totalMatches = uiState.findInPage.totalMatches,
                        onQueryChange = onFindQueryChange,
                        onPrev = { onFindNext(false) },
                        onNext = { onFindNext(true) },
                        onClose = { onToggleFindInPage(false) },
                    )
                }

                // Progress indicator line
                if (activeTab.isLoading && !InternalUrls.isInternal(activeTab.url)) {
                    LinearProgressIndicator(
                        progress = { (activeTab.progress / 100f).coerceIn(0.05f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(2.5.dp),
                        color = theme.primaryAccent,
                        trackColor = Color.Transparent,
                    )
                } else {
                    HorizontalDivider(color = theme.borderColor.copy(alpha = 0.65f), thickness = 1.dp)
                }
            }
        }
    }
}

@Composable
private fun ChromeTabStrip(
    tabs: List<BrowserTab>,
    activeTabId: String,
    hasClosedTabs: Boolean,
    isVrTheater: Boolean,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onNewTab: () -> Unit,
    onNewIncognitoTab: () -> Unit,
    onReopenClosedTab: () -> Unit,
    onDuplicateTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit,
    onToggleMuteTab: (String) -> Unit,
    onCloseOtherTabs: (String) -> Unit,
) {
    val theme = LocalBrowserTheme.current
    val scrollState = rememberScrollState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.tabStripBg)
            .padding(start = 8.dp, end = 6.dp, top = 6.dp),
        verticalAlignment = Alignment.Bottom,
    ) {
        // Brand / Quest VR badge pill
        Row(
            modifier = Modifier
                .padding(end = 6.dp, bottom = 6.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (isVrTheater) theme.vrGlowColor.copy(alpha = 0.16f) else theme.surfaceCard)
                .border(1.dp, if (isVrTheater) theme.vrGlowColor.copy(alpha = 0.4f) else theme.borderColor, RoundedCornerShape(8.dp))
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Vrpano,
                contentDescription = null,
                tint = theme.vrGlowColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Quest",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = theme.textPrimary,
            )
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(scrollState),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom,
        ) {
            tabs.forEach { tab ->
                val isActive = tab.id == activeTabId
                ChromeTabItem(
                    tab = tab,
                    isActive = isActive,
                    onClick = { onSelectTab(tab.id) },
                    onClose = { onCloseTab(tab.id) },
                    onDuplicate = { onDuplicateTab(tab.id) },
                    onTogglePin = { onTogglePinTab(tab.id) },
                    onToggleMute = { onToggleMuteTab(tab.id) },
                    onCloseOthers = { onCloseOtherTabs(tab.id) },
                )
            }
        }

        VrIconButton(
            icon = Icons.Rounded.Add,
            contentDescription = "Thẻ mới",
            onClick = onNewTab,
            testTag = "btn_new_tab",
        )
        if (hasClosedTabs) {
            VrIconButton(
                icon = Icons.Rounded.Restore,
                contentDescription = "Mở lại thẻ vừa đóng",
                onClick = onReopenClosedTab,
                iconSize = 18.dp,
            )
        }
        VrIconButton(
            icon = Icons.Rounded.VisibilityOff,
            contentDescription = "Thẻ ẩn danh mới",
            onClick = onNewIncognitoTab,
            iconSize = 18.dp,
            testTag = "btn_new_incognito",
        )
    }
}

@Composable
private fun ChromeTabItem(
    tab: BrowserTab,
    isActive: Boolean,
    onClick: () -> Unit,
    onClose: () -> Unit,
    onDuplicate: () -> Unit,
    onTogglePin: () -> Unit,
    onToggleMute: () -> Unit,
    onCloseOthers: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    var showTabMenu by remember { mutableStateOf(false) }

    val bg = when {
        isActive -> theme.activeTabBg
        isHovered -> theme.inactiveTabHoverBg
        else -> Color.Transparent
    }
    val shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp)

    Box {
        Row(
            modifier = Modifier
                .defaultMinSize(minHeight = 48.dp)
                .then(
                    if (tab.isPinned) Modifier.width(64.dp) else Modifier.widthIn(min = 148.dp, max = 236.dp)
                )
                .clip(shape)
                .background(bg)
                .then(
                    if (isActive) {
                        Modifier.border(BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.6f)), shape)
                    } else {
                        Modifier
                    }
                )
                .hoverable(interactionSource)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable(onClick = onClick)
                .padding(start = 10.dp, end = if (tab.isPinned) 6.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Favicon pill
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            tab.isIncognito -> Color(0xFF475569)
                            tab.url == InternalUrls.STORE -> theme.primaryAccent.copy(alpha = 0.25f)
                            tab.url == InternalUrls.THEMES -> Color(0xFFF472B6).copy(alpha = 0.25f)
                            else -> theme.primaryAccent.copy(alpha = 0.18f)
                        }
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (tab.isIncognito) {
                    Icon(Icons.Rounded.VisibilityOff, null, tint = Color.White, modifier = Modifier.size(12.dp))
                } else if (tab.isPinned) {
                    Icon(Icons.Rounded.PushPin, null, tint = theme.primaryAccent, modifier = Modifier.size(12.dp))
                } else {
                    Text(
                        text = tab.faviconLetter,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = theme.primaryAccent,
                    )
                }
            }

            if (!tab.isPinned) {
                Spacer(Modifier.width(8.dp))
                Text(
                    text = tab.title.ifBlank { "Thẻ mới" },
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = if (isActive) theme.textPrimary else theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (tab.isMuted) {
                    Icon(
                        Icons.Rounded.VolumeOff,
                        contentDescription = "Đã tắt tiếng",
                        tint = theme.textSecondary,
                        modifier = Modifier
                            .padding(end = 2.dp)
                            .size(14.dp),
                    )
                }
                VrIconButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Đóng thẻ",
                    onClick = onClose,
                    iconSize = 15.dp,
                    tint = if (isActive) theme.textPrimary else theme.textSecondary,
                )
            }
        }

        DropdownMenu(
            expanded = showTabMenu,
            onDismissRequest = { showTabMenu = false },
            containerColor = theme.surfaceElevated,
        ) {
            DropdownMenuItem(text = { Text("Nhân bản thẻ") }, onClick = { showTabMenu = false; onDuplicate() })
            DropdownMenuItem(
                text = { Text(if (tab.isPinned) "Bỏ ghim thẻ" else "Ghim thẻ") },
                onClick = { showTabMenu = false; onTogglePin() },
            )
            DropdownMenuItem(
                text = { Text(if (tab.isMuted) "Bật âm thanh thẻ" else "Tắt tiếng thẻ") },
                leadingIcon = { Icon(if (tab.isMuted) Icons.Rounded.VolumeUp else Icons.Rounded.VolumeOff, null) },
                onClick = { showTabMenu = false; onToggleMute() },
            )
            DropdownMenuItem(text = { Text("Đóng các thẻ khác") }, onClick = { showTabMenu = false; onCloseOthers() })
        }
    }
}

@Composable
private fun OmniboxField(
    text: String,
    activeTab: BrowserTab,
    isFocused: Boolean,
    isBookmarked: Boolean,
    compactMode: Boolean,
    onTextChange: (String) -> Unit,
    onFocusChange: (Boolean) -> Unit,
    onSubmit: (String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onResetZoom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    val focusManager = LocalFocusManager.current
    val bgColor = if (isFocused) theme.omniboxFocusedBg else theme.omniboxBg
    val borderColor = if (isFocused) theme.primaryAccent else theme.borderColor.copy(alpha = 0.7f)

    Row(
        modifier = modifier
            .defaultMinSize(minHeight = 48.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(bgColor)
            .border(if (isFocused) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Security / Page Type Icon
        val securityIcon = when {
            activeTab.isIncognito -> Icons.Rounded.VisibilityOff
            activeTab.hasSslWarning -> Icons.Rounded.Warning
            InternalUrls.isInternal(activeTab.url) -> Icons.Rounded.Search
            activeTab.isSecure -> Icons.Rounded.Lock
            else -> Icons.Rounded.LockOpen
        }
        val securityTint = when {
            activeTab.hasSslWarning -> theme.dangerColor
            activeTab.isSecure && !InternalUrls.isInternal(activeTab.url) -> theme.successColor
            else -> theme.textSecondary
        }
        Icon(
            imageVector = securityIcon,
            contentDescription = "Trạng thái bảo mật",
            tint = securityTint,
            modifier = Modifier.size(18.dp),
        )
        Spacer(Modifier.width(10.dp))

        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
            if (text.isEmpty() && !isFocused) {
                Text(
                    text = "Tìm kiếm Google hoặc nhập địa chỉ web...",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = onTextChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = theme.textPrimary,
                    fontFamily = if (text.startsWith("http") || text.startsWith("chrome://")) JetBrainsMonoFontFamily else MaterialTheme.typography.bodyMedium.fontFamily,
                    fontSize = 14.sp,
                ),
                cursorBrush = SolidColor(theme.primaryAccent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                keyboardActions = KeyboardActions(
                    onGo = {
                        onSubmit(text)
                        focusManager.clearFocus()
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("omnibox_input")
                    .onFocusChanged { onFocusChange(it.isFocused) },
            )
        }

        if (isFocused && text.isNotEmpty()) {
            VrIconButton(
                icon = Icons.Rounded.Close,
                contentDescription = "Xóa địa chỉ",
                iconSize = 16.dp,
                onClick = { onTextChange("") },
            )
        } else {
            // Ad-block shield count chip
            if (activeTab.blockedCount > 0 && !compactMode) {
                Row(
                    modifier = Modifier
                        .padding(end = 2.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(theme.successColor.copy(alpha = 0.16f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(Icons.Rounded.Shield, null, tint = theme.successColor, modifier = Modifier.size(13.dp))
                    Text("${activeTab.blockedCount}", style = MaterialTheme.typography.labelSmall, color = theme.successColor)
                }
            }
            // Zoom pill if not 100%
            if (activeTab.zoomPercent != 100) {
                Surface(
                    color = theme.surfaceElevated,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { onResetZoom() }
                        .padding(horizontal = 2.dp),
                ) {
                    Text(
                        "${activeTab.zoomPercent}%",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = theme.primaryAccent,
                    )
                }
            }
            if (!compactMode) {
                VrIconButton(
                    icon = if (activeTab.isDesktopMode) Icons.Rounded.Computer else Icons.Rounded.Smartphone,
                    contentDescription = if (activeTab.isDesktopMode) "Đang xem bản PC" else "Đang xem bản Di động",
                    tint = if (activeTab.isDesktopMode) theme.primaryAccent else theme.textSecondary,
                    iconSize = 18.dp,
                    onClick = onToggleDesktopMode,
                    testTag = "btn_desktop_toggle",
                )
            }
            VrIconButton(
                icon = if (isBookmarked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                contentDescription = if (isBookmarked) "Bỏ dấu trang" else "Lưu dấu trang",
                tint = if (isBookmarked) Color(0xFFFBBF24) else theme.textSecondary,
                iconSize = 19.dp,
                onClick = onToggleBookmark,
                testTag = "btn_bookmark_star",
            )
        }
    }
}

@Composable
private fun OmniboxSuggestionsList(
    suggestions: List<OmniboxSuggestion>,
    onSelect: (OmniboxSuggestion) -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(theme.surfaceElevated)
            .border(1.dp, theme.borderColor, RoundedCornerShape(16.dp)),
    ) {
        suggestions.forEachIndexed { idx, item ->
            val icon = when (item.kind) {
                SuggestionKind.SEARCH -> Icons.Rounded.Search
                SuggestionKind.URL -> Icons.Rounded.Public
                SuggestionKind.BOOKMARK -> Icons.Rounded.Bookmark
                SuggestionKind.HISTORY -> Icons.Rounded.History
                SuggestionKind.INTERNAL -> Icons.Rounded.Storefront
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .clickable { onSelect(item) }
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(icon, null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            if (idx != suggestions.lastIndex) {
                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.4f))
            }
        }
    }
}

@Composable
private fun BookmarksBar(
    bookmarks: List<BookmarkEntity>,
    onOpenBookmark: (String) -> Unit,
    onOpenStore: () -> Unit,
    onOpenThemes: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 2.dp)
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BookmarkPill(
            label = "Cửa hàng Chrome",
            dotColor = theme.primaryAccent,
            icon = Icons.Rounded.Storefront,
            onClick = onOpenStore,
        )
        BookmarkPill(
            label = "Chủ đề",
            dotColor = Color(0xFFF472B6),
            icon = Icons.Rounded.Palette,
            onClick = onOpenThemes,
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height(20.dp)
                .background(theme.borderColor),
        )
        bookmarks.take(10).forEach { bm ->
            BookmarkPill(
                label = bm.title,
                dotColor = Color(bm.accentColorHex),
                icon = null,
                onClick = { onOpenBookmark(bm.url) },
            )
        }
    }
}

@Composable
private fun BookmarkPill(
    label: String,
    dotColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Row(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isHovered) theme.textPrimary.copy(alpha = 0.1f) else Color.Transparent)
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            Icon(icon, null, tint = dotColor, modifier = Modifier.size(14.dp))
        } else {
            Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(dotColor))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = theme.textPrimary.copy(alpha = 0.9f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.widthIn(max = 140.dp),
        )
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    activeMatch: Int,
    totalMatches: Int,
    onQueryChange: (String) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(theme.surfaceCard)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(Icons.Rounded.FindInPage, null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
        BasicTextField(
            value = query,
            onValueChange = onQueryChange,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = theme.textPrimary),
            cursorBrush = SolidColor(theme.primaryAccent),
            modifier = Modifier
                .weight(1f)
                .clip(RoundedCornerShape(10.dp))
                .background(theme.omniboxBg)
                .border(1.dp, theme.borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp),
        )
        Text(
            text = if (query.isEmpty()) "0/0" else "$activeMatch/$totalMatches",
            style = MaterialTheme.typography.labelSmall,
            color = theme.textSecondary,
        )
        VrIconButton(Icons.Rounded.KeyboardArrowUp, "Kết quả trước", onClick = onPrev)
        VrIconButton(Icons.Rounded.KeyboardArrowDown, "Kết quả tiếp", onClick = onNext)
        VrIconButton(Icons.Rounded.Close, "Đóng tìm kiếm", onClick = onClose)
    }
}

@Composable
private fun ChromeOverflowMenu(
    expanded: Boolean,
    activeTab: BrowserTab,
    settings: BrowserSettings,
    onDismiss: () -> Unit,
    onNewTab: () -> Unit,
    onNewIncognito: () -> Unit,
    onOpenInternal: (String) -> Unit,
    onToggleDesktop: () -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onFindInPage: () -> Unit,
    onToggleDevTools: () -> Unit,
    onShare: () -> Unit,
    onCopyUrl: () -> Unit,
    onClearData: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    DropdownMenu(
        expanded = expanded,
        onDismissRequest = onDismiss,
        containerColor = theme.surfaceElevated,
        modifier = Modifier.width(270.dp),
    ) {
        DropdownMenuItem(
            text = { Text("Thẻ mới") },
            leadingIcon = { Icon(Icons.Rounded.Add, null) },
            trailingIcon = { Text("Ctrl+T", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary) },
            onClick = onNewTab,
        )
        DropdownMenuItem(
            text = { Text("Cửa sổ ẩn danh mới") },
            leadingIcon = { Icon(Icons.Rounded.VisibilityOff, null) },
            trailingIcon = { Text("Ctrl+⇧+N", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary) },
            onClick = onNewIncognito,
        )
        HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))
        DropdownMenuItem(
            text = { Text("Lịch sử") },
            leadingIcon = { Icon(Icons.Rounded.History, null) },
            onClick = { onOpenInternal(InternalUrls.HISTORY) },
        )
        DropdownMenuItem(
            text = { Text("Tệp đã tải xuống") },
            leadingIcon = { Icon(Icons.Rounded.Download, null) },
            onClick = { onOpenInternal(InternalUrls.DOWNLOADS) },
        )
        DropdownMenuItem(
            text = { Text("Dấu trang") },
            leadingIcon = { Icon(Icons.Rounded.BookmarkBorder, null) },
            onClick = { onOpenInternal(InternalUrls.BOOKMARKS) },
        )
        HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))
        DropdownMenuItem(
            text = { Text("Cửa hàng tiện ích & chủ đề") },
            leadingIcon = { Icon(Icons.Rounded.Storefront, null, tint = theme.primaryAccent) },
            onClick = { onOpenInternal(InternalUrls.STORE) },
        )
        DropdownMenuItem(
            text = { Text("Tiện ích mở rộng") },
            leadingIcon = { Icon(Icons.Rounded.Extension, null) },
            onClick = { onOpenInternal(InternalUrls.EXTENSIONS) },
        )
        DropdownMenuItem(
            text = { Text("Chủ đề giao diện") },
            leadingIcon = { Icon(Icons.Rounded.Palette, null) },
            onClick = { onOpenInternal(InternalUrls.THEMES) },
        )
        HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))
        // Zoom controls row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text("Thu phóng", style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                VrIconButton(Icons.Rounded.ZoomOut, "Thu nhỏ", onClick = { onAdjustZoom(-15) }, iconSize = 18.dp)
                Text(
                    "${activeTab.zoomPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = theme.textPrimary,
                    modifier = Modifier.clickable { onResetZoom() }.padding(horizontal = 4.dp),
                )
                VrIconButton(Icons.Rounded.ZoomIn, "Phóng to", onClick = { onAdjustZoom(15) }, iconSize = 18.dp)
            }
        }
        DropdownMenuItem(
            text = { Text(if (activeTab.isDesktopMode) "Chuyển sang bản Di động" else "Chuyển sang bản PC") },
            leadingIcon = { Icon(if (activeTab.isDesktopMode) Icons.Rounded.Smartphone else Icons.Rounded.Computer, null) },
            onClick = onToggleDesktop,
        )
        DropdownMenuItem(
            text = { Text("Tìm trong trang") },
            leadingIcon = { Icon(Icons.Rounded.FindInPage, null) },
            onClick = onFindInPage,
        )
        DropdownMenuItem(
            text = { Text("DevTools (Console & DOM)") },
            leadingIcon = { Icon(Icons.Rounded.Terminal, null) },
            onClick = onToggleDevTools,
        )
        if (!InternalUrls.isInternal(activeTab.url)) {
            DropdownMenuItem(
                text = { Text("Chia sẻ / Sao chép URL") },
                leadingIcon = { Icon(Icons.Rounded.Share, null) },
                onClick = onShare,
            )
            DropdownMenuItem(
                text = { Text("Sao chép liên kết") },
                leadingIcon = { Icon(Icons.Rounded.Public, null) },
                onClick = onCopyUrl,
            )
        }
        HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))
        DropdownMenuItem(
            text = { Text("Xóa dữ liệu duyệt web") },
            leadingIcon = { Icon(Icons.Rounded.DeleteOutline, null, tint = theme.dangerColor) },
            onClick = onClearData,
        )
        DropdownMenuItem(
            text = { Text("Cài đặt") },
            leadingIcon = { Icon(Icons.Rounded.Settings, null) },
            onClick = { onOpenInternal(InternalUrls.SETTINGS) },
        )
        if (settings.forceWebDarkMode) {
            DropdownMenuItem(
                text = { Text("Chế độ tối web đang bật", style = MaterialTheme.typography.bodySmall, color = theme.successColor) },
                leadingIcon = { Icon(Icons.Rounded.DarkMode, null, tint = theme.successColor) },
                onClick = { onOpenInternal(InternalUrls.SETTINGS) },
            )
        }
    }
}
