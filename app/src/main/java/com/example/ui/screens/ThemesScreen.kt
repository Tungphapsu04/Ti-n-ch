package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.BrowserThemeSpec
import com.example.ui.theme.BrowserThemes
import com.example.ui.theme.LocalBrowserTheme

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemesScreen(
    activeThemeId: String,
    onApplyTheme: (String) -> Unit,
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
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 1120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(theme.primaryAccent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Palette, null, tint = theme.primaryAccent, modifier = Modifier.size(26.dp))
                }
                Column {
                    Text("Chủ đề Trình duyệt", style = MaterialTheme.typography.headlineMedium, color = theme.textPrimary)
                    Text(
                        "Tùy biến toàn bộ màu thanh thẻ, thanh địa chỉ, hình nền thẻ mới và ánh sáng viền VR tức thì.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = theme.textSecondary,
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                BrowserThemes.forEach { spec ->
                    ThemePreviewCard(
                        spec = spec,
                        isActive = spec.id == activeThemeId,
                        onApply = { onApplyTheme(spec.id) },
                        modifier = Modifier.widthIn(min = 290.dp, max = 358.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewCard(
    spec: BrowserThemeSpec,
    isActive: Boolean,
    onApply: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val activeUiTheme = LocalBrowserTheme.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onApply),
        color = activeUiTheme.surfaceCard,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            if (isActive) 2.dp else 1.dp,
            if (isActive) spec.primaryAccent else activeUiTheme.borderColor,
        ),
    ) {
        Column {
            // Miniature Chrome PC Browser Mockup Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(spec.tabStripBg),
            ) {
                val wp = spec.wallpaperRes
                if (wp != null) {
                    val previewPainter = if (LocalInspectionMode.current) painterResource(wp) else null
                    AsyncImage(
                        model = wp,
                        contentDescription = spec.name,
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 46.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 46.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(spec.tabStripBg.copy(alpha = 0.25f), spec.tabStripBg.copy(alpha = 0.7f))
                            )
                        ),
                )
                // Mini tab strip
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(spec.tabStripBg)
                        .padding(start = 10.dp, end = 10.dp, top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Box(
                        modifier = Modifier
                            .width(86.dp)
                            .height(20.dp)
                            .clip(RoundedCornerShape(topStart = 7.dp, topEnd = 7.dp))
                            .background(spec.activeTabBg),
                    )
                    Box(
                        modifier = Modifier
                            .width(64.dp)
                            .height(16.dp)
                            .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                            .background(spec.inactiveTabHoverBg),
                    )
                }
                // Mini omnibox toolbar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 28.dp)
                        .height(26.dp)
                        .background(spec.toolbarBg)
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(spec.primaryAccent))
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(14.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(spec.omniboxBg)
                            .border(0.75.dp, spec.borderColor, RoundedCornerShape(7.dp)),
                    )
                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(spec.secondaryAccent))
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        spec.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = activeUiTheme.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (isActive) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = spec.primaryAccent, modifier = Modifier.size(18.dp))
                            Text("Đang dùng", style = MaterialTheme.typography.labelSmall, color = spec.primaryAccent)
                        }
                    }
                }
                Text(
                    spec.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = activeUiTheme.textSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(spec.tabStripBg, spec.toolbarBg, spec.primaryAccent, spec.secondaryAccent).forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(1.dp, activeUiTheme.borderColor, CircleShape),
                            )
                        }
                    }
                    Button(
                        onClick = onApply,
                        enabled = !isActive,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = spec.primaryAccent,
                            contentColor = spec.onPrimary,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text(if (isActive) "Đã áp dụng" else "Áp dụng", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
