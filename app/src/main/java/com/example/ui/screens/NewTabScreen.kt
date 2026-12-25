package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.Vrpano
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.browser.InternalUrls
import com.example.data.BookmarkEntity
import com.example.data.BrowserSettings
import com.example.ui.theme.BrowserThemes
import com.example.ui.theme.LocalBrowserTheme
import com.example.ui.theme.SpaceGroteskFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewTabScreen(
    isIncognito: Boolean,
    settings: BrowserSettings,
    bookmarks: List<BookmarkEntity>,
    installedExtensionCount: Int,
    onSearch: (String) -> Unit,
    onOpenUrl: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpenVrPanel: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    var query by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                if (isIncognito) {
                    Color(0xFF0E1116)
                } else if (settings.vrTheaterMode) {
                    Color(0xFF070B12)
                } else {
                    theme.tabStripBg
                }
            ),
    ) {
        // Wallpaper backdrop
        val wallpaper = theme.wallpaperRes
        if (!isIncognito && wallpaper != null) {
            val previewPainter = if (LocalInspectionMode.current) painterResource(wallpaper) else null
            AsyncImage(
                model = wallpaper,
                contentDescription = "Hình nền thẻ mới",
                placeholder = previewPainter,
                error = previewPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            // Legibility gradient scrim
            val scrimAlphaTop = if (theme.isDark) 0.56f else 0.72f
            val scrimAlphaBottom = if (theme.isDark) 0.86f else 0.88f
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                theme.tabStripBg.copy(alpha = scrimAlphaTop),
                                theme.tabStripBg.copy(alpha = if (theme.isDark) 0.64f else 0.78f),
                                theme.tabStripBg.copy(alpha = scrimAlphaBottom),
                            )
                        )
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Top subtle status pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = theme.surfaceCard.copy(alpha = 0.76f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, theme.vrGlowColor.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 48.dp)
                        .clickable { onOpenVrPanel() },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Vrpano, null, tint = theme.vrGlowColor, modifier = Modifier.size(18.dp))
                        Text(
                            if (settings.vrTheaterMode) "Meta Quest 3S • Rạp OLED" else "Chế độ VR Panel",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textPrimary,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTopChip(
                        icon = Icons.Rounded.Storefront,
                        label = "Cửa hàng",
                        onClick = { onOpenUrl(InternalUrls.STORE) },
                    )
                    QuickTopChip(
                        icon = Icons.Rounded.Extension,
                        label = "$installedExtensionCount tiện ích",
                        onClick = { onOpenUrl(InternalUrls.EXTENSIONS) },
                    )
                    QuickTopChip(
                        icon = Icons.Rounded.Palette,
                        label = "Chủ đề",
                        onClick = { onOpenUrl(InternalUrls.THEMES) },
                    )
                }
            }

            Spacer(Modifier.height(44.dp))

            if (isIncognito) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(theme.surfaceElevated),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.VisibilityOff, null, tint = theme.primaryAccent, modifier = Modifier.size(36.dp))
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Bạn đang ở chế độ Ẩn danh",
                    style = MaterialTheme.typography.displaySmall,
                    color = theme.textPrimary,
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "QuestChrome sẽ không lưu lịch sử duyệt web, cookie hoặc dữ liệu biểu mẫu của thẻ này.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = theme.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.widthIn(max = 560.dp),
                )
            } else {
                // Brand Display Wordmark
                Text(
                    text = "QuestChrome",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontSize = 46.sp,
                        letterSpacing = (-1.2).sp,
                    ),
                    color = theme.textPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Trình duyệt máy tính tối ưu cho kính Meta Quest 3S",
                    style = MaterialTheme.typography.bodyMedium,
                    color = theme.textSecondary,
                    textAlign = TextAlign.Center,
                )

                Spacer(Modifier.height(26.dp))

                // Centered Chrome-style Search Box
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = theme.surfaceElevated.copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.85f)),
                    tonalElevation = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .defaultMinSize(minHeight = 56.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.Search,
                            contentDescription = "Tìm kiếm",
                            tint = theme.primaryAccent,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(12.dp))
                        Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                            if (query.isEmpty()) {
                                Text(
                                    "Tìm kiếm trên ${settings.searchEngine.label} hoặc nhập URL...",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = theme.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = theme.textPrimary),
                                cursorBrush = SolidColor(theme.primaryAccent),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        if (query.isNotBlank()) onSearch(query)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("ntp_search_input"),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(34.dp))

                // Shortcut Grid (Bookmarks + Store)
                FlowRow(
                    modifier = Modifier.widthIn(max = 760.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    bookmarks.take(6).forEach { bm ->
                        ShortcutTile(
                            label = bm.title,
                            letter = bm.title.firstOrNull()?.uppercaseChar()?.toString() ?: "W",
                            accentColor = Color(bm.accentColorHex),
                            onClick = { onOpenUrl(bm.url) },
                        )
                    }
                    ShortcutTile(
                        label = "Cửa hàng",
                        letter = "+",
                        accentColor = theme.primaryAccent,
                        icon = Icons.Rounded.Storefront,
                        onClick = { onOpenUrl(InternalUrls.STORE) },
                    )
                    ShortcutTile(
                        label = "Chủ đề",
                        letter = "T",
                        accentColor = Color(0xFFF472B6),
                        icon = Icons.Rounded.Palette,
                        onClick = { onOpenUrl(InternalUrls.THEMES) },
                    )
                }

                Spacer(Modifier.height(42.dp))

                // Quick Theme Switcher Strip
                Surface(
                    color = theme.surfaceCard.copy(alpha = 0.78f),
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.65f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            "Đổi nhanh chủ đề:",
                            style = MaterialTheme.typography.labelMedium,
                            color = theme.textSecondary,
                            modifier = Modifier.padding(end = 4.dp),
                        )
                        BrowserThemes.take(6).forEach { t ->
                            val selected = t.id == settings.themeId
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .clickable { onSelectTheme(t.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(listOf(t.tabStripBg, t.primaryAccent))
                                        )
                                        .border(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) theme.textPrimary else theme.borderColor,
                                            shape = CircleShape,
                                        ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickTopChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    Surface(
        color = theme.surfaceCard.copy(alpha = 0.78f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, theme.borderColor.copy(alpha = 0.7f)),
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(icon, null, tint = theme.primaryAccent, modifier = Modifier.size(16.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, color = theme.textPrimary)
        }
    }
}

@Composable
private fun ShortcutTile(
    label: String,
    letter: String,
    accentColor: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()

    Column(
        modifier = Modifier
            .width(104.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (isHovered) theme.surfaceElevated.copy(alpha = 0.88f)
                else theme.surfaceCard.copy(alpha = 0.68f)
            )
            .border(
                1.dp,
                if (isHovered) theme.primaryAccent.copy(alpha = 0.6f) else theme.borderColor.copy(alpha = 0.5f),
                RoundedCornerShape(16.dp),
            )
            .hoverable(interactionSource)
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick)
            .padding(vertical = 14.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(46.dp)
                .clip(CircleShape)
                .background(accentColor.copy(alpha = 0.22f))
                .border(1.dp, accentColor.copy(alpha = 0.45f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            if (icon != null) {
                Icon(icon, null, tint = accentColor, modifier = Modifier.size(22.dp))
            } else {
                Text(
                    text = letter,
                    style = MaterialTheme.typography.titleLarge,
                    color = accentColor,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = theme.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}
