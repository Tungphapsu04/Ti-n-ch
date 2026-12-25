package com.example.ui.components

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.VerticalAlignBottom
import androidx.compose.material.icons.rounded.VerticalAlignTop
import androidx.compose.material.icons.rounded.Vrpano
import androidx.compose.material.icons.rounded.ZoomIn
import androidx.compose.material.icons.rounded.ZoomOut
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.browser.BrowserTab
import com.example.browser.ConsoleLevel
import com.example.browser.ConsoleLogEntry
import com.example.browser.WebViewPool
import com.example.data.BrowserSettings
import com.example.data.UserAgentProfile
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrowserTheme

/**
 * Renders the active tab's persistent WebView instance cleanly without destroying
 * or reloading it when the user switches tabs.
 */
@Composable
fun PersistentWebViewHost(
    tab: BrowserTab,
    webViewPool: WebViewPool,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier.fillMaxSize(),
        factory = { context ->
            FrameLayout(context).apply {
                layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT,
                )
            }
        },
        update = { container ->
            val target = webViewPool.getOrCreate(tab)
            val currentChild = if (container.childCount > 0) container.getChildAt(0) else null
            if (currentChild !== target) {
                container.removeAllViews()
                (target.parent as? ViewGroup)?.removeView(target)
                container.addView(
                    target,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
        },
    )
}

@Composable
fun FullscreenWebHost(
    fullscreenView: View,
    modifier: Modifier = Modifier,
) {
    AndroidView(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
        factory = { context -> FrameLayout(context) },
        update = { container ->
            val currentChild = if (container.childCount > 0) container.getChildAt(0) else null
            if (currentChild !== fullscreenView) {
                container.removeAllViews()
                (fullscreenView.parent as? ViewGroup)?.removeView(fullscreenView)
                container.addView(
                    fullscreenView,
                    FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    ),
                )
            }
        },
    )
}

@Composable
fun FloatingVrScrollControls(
    onTop: () -> Unit,
    onUp: () -> Unit,
    onDown: () -> Unit,
    onBottom: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    Surface(
        modifier = modifier
            .border(1.dp, theme.vrGlowColor.copy(alpha = 0.45f), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = theme.surfaceElevated.copy(alpha = 0.9f),
        tonalElevation = 8.dp,
    ) {
        Column(
            modifier = Modifier.padding(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            VrIconButton(Icons.Rounded.VerticalAlignTop, "Lên đầu trang", onClick = onTop)
            VrIconButton(Icons.Rounded.KeyboardArrowUp, "Cuộn lên", onClick = onUp)
            VrIconButton(Icons.Rounded.KeyboardArrowDown, "Cuộn xuống", onClick = onDown)
            VrIconButton(Icons.Rounded.VerticalAlignBottom, "Xuống cuối trang", onClick = onBottom)
        }
    }
}

@Composable
fun VrComfortSidePanel(
    visible: Boolean,
    settings: BrowserSettings,
    currentZoom: Int,
    onDismiss: () -> Unit,
    onToggleTheater: (Boolean) -> Unit,
    onToggleGlow: (Boolean) -> Unit,
    onToggleHandScroll: (Boolean) -> Unit,
    onSelectUiScale: (Float) -> Unit,
    onAdjustZoom: (Int) -> Unit,
    onResetZoom: () -> Unit,
    onSelectUserAgent: (String) -> Unit,
    onToggleForceDark: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    AnimatedVisibility(
        visible = visible,
        enter = slideInHorizontally(initialOffsetX = { it }) + fadeIn(),
        exit = slideOutHorizontally(targetOffsetX = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(min = 290.dp, max = 360.dp)
                .border(1.dp, theme.vrGlowColor.copy(alpha = 0.38f), RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp)),
            color = theme.surfaceCard.copy(alpha = 0.97f),
            shape = RoundedCornerShape(topStart = 20.dp, bottomStart = 20.dp),
            tonalElevation = 10.dp,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Vrpano, null, tint = theme.vrGlowColor, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Chế độ VR Meta Quest 3S", style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                        Text("Tối ưu không gian & ống kính pancake", style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
                    }
                    VrIconButton(Icons.Rounded.Close, "Đóng bảng VR", onClick = onDismiss)
                }

                HorizontalDivider(color = theme.borderColor)

                VrToggleRow(
                    title = "Chế độ Rạp chiếu OLED",
                    subtitle = "Nền đen sâu giảm chói trong kính VR",
                    checked = settings.vrTheaterMode,
                    onCheckedChange = onToggleTheater,
                )
                VrToggleRow(
                    title = "Viền sáng không gian",
                    subtitle = "Phân tách khung trình duyệt khỏi môi trường VR",
                    checked = settings.vrCurvedGlow,
                    onCheckedChange = onToggleGlow,
                )
                VrToggleRow(
                    title = "Nút cuộn cho cử chỉ tay",
                    subtitle = "Hiện cụm nút lớn Lên/Xuống ở cạnh phải",
                    checked = settings.vrHandScrollControls,
                    onCheckedChange = onToggleHandScroll,
                )
                VrToggleRow(
                    title = "Ép chế độ tối mọi trang web",
                    subtitle = "Đảo màu thông minh cho trang nền trắng",
                    checked = settings.forceWebDarkMode,
                    onCheckedChange = onToggleForceDark,
                )

                HorizontalDivider(color = theme.borderColor)

                Text("Tỷ lệ giao diện VR", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(0.9f to "90%", 1.0f to "100%", 1.15f to "115%", 1.25f to "125%").forEach { (scale, label) ->
                        val selected = kotlin.math.abs(settings.uiScale - scale) < 0.03f
                        FilterChip(
                            selected = selected,
                            onClick = { onSelectUiScale(scale) },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = theme.primaryAccent.copy(alpha = 0.22f),
                                selectedLabelColor = theme.primaryAccent,
                            ),
                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                        )
                    }
                }

                Text("Thu phóng trang web", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(theme.omniboxBg)
                        .border(1.dp, theme.borderColor, RoundedCornerShape(12.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    VrIconButton(Icons.Rounded.ZoomOut, "Thu nhỏ", onClick = { onAdjustZoom(-15) })
                    Text(
                        "$currentZoom%",
                        style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = theme.primaryAccent,
                        modifier = Modifier.clickable { onResetZoom() }.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                    VrIconButton(Icons.Rounded.ZoomIn, "Phóng to", onClick = { onAdjustZoom(15) })
                }

                HorizontalDivider(color = theme.borderColor)

                Text("Hồ sơ User-Agent", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    UserAgentProfile.entries.forEach { ua ->
                        val selected = settings.userAgentId == ua.id
                        Surface(
                            color = if (selected) theme.primaryAccent.copy(alpha = 0.16f) else theme.omniboxBg,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) theme.primaryAccent else theme.borderColor,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 48.dp)
                                .clickable { onSelectUserAgent(ua.id) },
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    ua.label,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    color = if (selected) theme.primaryAccent else theme.textPrimary,
                                    modifier = Modifier.weight(1f),
                                )
                                if (selected) {
                                    Text("Đang dùng", style = MaterialTheme.typography.labelSmall, color = theme.primaryAccent)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VrToggleRow(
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
            .clickable { onCheckedChange(!checked) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium), color = theme.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun DevToolsDrawer(
    visible: Boolean,
    logs: List<ConsoleLogEntry>,
    domSnapshot: String,
    onRefreshDom: () -> Unit,
    onRunCommand: (String) -> Unit,
    onClearLogs: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    var command by remember { mutableStateOf("") }

    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(270.dp)
                .border(1.dp, theme.borderColor),
            color = Color(0xFF0B0E14),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF141923))
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Terminal, null, tint = theme.primaryAccent, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("DevTools Console & Inspector", style = MaterialTheme.typography.titleSmall, color = Color(0xFFE2E8F0))
                    Spacer(Modifier.weight(1f))
                    VrIconButton(Icons.Rounded.Refresh, "Làm mới DOM", onClick = onRefreshDom, tint = Color(0xFF94A3B8))
                    VrIconButton(Icons.Rounded.DeleteSweep, "Xóa log", onClick = onClearLogs, tint = Color(0xFF94A3B8))
                    VrIconButton(Icons.Rounded.Close, "Đóng DevTools", onClick = onClose, tint = Color(0xFF94A3B8))
                }

                if (domSnapshot.isNotBlank()) {
                    Text(
                        text = "DOM: $domSnapshot",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp),
                        color = Color(0xFF38BDF8),
                        maxLines = 2,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF0F141D))
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    if (logs.isEmpty()) {
                        item {
                            Text(
                                "Chưa có log console. Hãy nhập lệnh JS bên dưới (ví dụ: document.title hoặc navigator.xr).",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        }
                    } else {
                        items(logs, key = { it.id }) { entry ->
                            val color = when (entry.level) {
                                ConsoleLevel.ERROR -> Color(0xFFF87171)
                                ConsoleLevel.WARN -> Color(0xFFFBBF24)
                                ConsoleLevel.INFO -> Color(0xFF38BDF8)
                                ConsoleLevel.LOG -> Color(0xFFCBD5E1)
                            }
                            Text(
                                text = "[${entry.source}] ${entry.message}",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = color,
                            )
                        }
                    }
                }

                HorizontalDivider(color = Color(0xFF1E293B))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(">", color = Color(0xFF38BDF8), fontFamily = JetBrainsMonoFontFamily, modifier = Modifier.padding(end = 8.dp))
                    BasicTextField(
                        value = command,
                        onValueChange = { command = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.labelSmall.copy(
                            color = Color(0xFFF8FAFC),
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 13.sp,
                        ),
                        cursorBrush = SolidColor(Color(0xFF38BDF8)),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(
                            onSend = {
                                onRunCommand(command)
                                command = ""
                            }
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    VrIconButton(
                        icon = Icons.AutoMirrored.Rounded.Send,
                        contentDescription = "Chạy lệnh JavaScript",
                        tint = Color(0xFF38BDF8),
                        onClick = {
                            onRunCommand(command)
                            command = ""
                        },
                    )
                }
            }
        }
    }
}
