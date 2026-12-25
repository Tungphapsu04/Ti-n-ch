package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.browser.CrxInstallState
import com.example.data.InstalledExtensionEntity
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrowserTheme

/**
 * Slides up over the WebView whenever the user visits a Chrome Web Store extension detail URL,
 * enabling smooth one-tap CRX3 download and installation directly inside Meta Quest 3S.
 */
@Composable
fun ChromeWebStoreInstallBanner(
    detectedExtensionId: String?,
    isAlreadyInstalled: Boolean,
    isInstalling: Boolean,
    onInstallClick: (String) -> Unit,
    onManageClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    AnimatedVisibility(
        visible = detectedExtensionId != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = modifier,
    ) {
        val extId = detectedExtensionId ?: return@AnimatedVisibility
        Surface(
            color = theme.surfaceElevated.copy(alpha = 0.96f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, theme.primaryAccent.copy(alpha = 0.65f)),
            tonalElevation = 10.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(theme.primaryAccent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Rounded.Extension, null, tint = theme.primaryAccent, modifier = Modifier.size(22.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isAlreadyInstalled) "Tiện ích này đã có trên QuestChrome" else "Phát hiện tiện ích Chrome Web Store",
                        style = MaterialTheme.typography.titleSmall,
                        color = theme.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "ID: $extId",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                        color = theme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isAlreadyInstalled) {
                    OutlinedButton(
                        onClick = onManageClick,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Quản lý")
                    }
                } else {
                    Button(
                        onClick = { onInstallClick(extId) },
                        enabled = !isInstalling,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryAccent,
                            contentColor = theme.onPrimary,
                        ),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("btn_cws_banner_install"),
                    ) {
                        if (isInstalling) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = theme.onPrimary,
                            )
                        } else {
                            Icon(Icons.Rounded.Download, null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(if (isInstalling) "Đang cài..." else "Cài vào QuestChrome")
                    }
                }
            }
        }
    }
}

@Composable
fun CrxInstallStatusDialog(
    state: CrxInstallState,
    onDismiss: () -> Unit,
    onOpenExtensions: () -> Unit,
) {
    val show = state.isInstalling || state.errorText != null || state.lastReport != null
    if (!show) return

    val theme = LocalBrowserTheme.current
    val report = state.lastReport

    AlertDialog(
        onDismissRequest = { if (!state.isInstalling) onDismiss() },
        containerColor = theme.surfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    state.isInstalling -> CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp, color = theme.primaryAccent)
                    state.errorText != null -> Icon(Icons.Rounded.ErrorOutline, null, tint = theme.dangerColor)
                    report != null -> Icon(Icons.Rounded.CheckCircle, null, tint = theme.successColor)
                }
                Text(
                    when {
                        state.isInstalling -> "Đang cài đặt Extension"
                        state.errorText != null -> "Không thể cài đặt"
                        else -> "Báo cáo tương thích VR"
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = theme.textPrimary,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when {
                    state.isInstalling -> {
                        Text(state.statusText, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
                        Text(
                            "QuestChrome đang tải gói CRX3 gốc, giải nén an toàn, đọc manifest.json và tạo lớp tương thích chrome.* cho WebView.",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.textSecondary,
                        )
                    }
                    state.errorText != null -> {
                        Text(state.errorText, style = MaterialTheme.typography.bodyMedium, color = theme.dangerColor)
                    }
                    report != null -> {
                        CompatibilityReportBody(entity = report)
                    }
                }
            }
        },
        confirmButton = {
            if (!state.isInstalling) {
                if (report != null) {
                    Button(
                        onClick = {
                            onDismiss()
                            onOpenExtensions()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.primaryAccent,
                            contentColor = theme.onPrimary,
                        ),
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Text("Xem trình quản lý")
                    }
                } else {
                    Button(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                        Text("Đóng")
                    }
                }
            }
        },
        dismissButton = {
            if (!state.isInstalling && report != null) {
                TextButton(onClick = onDismiss) { Text("Tiếp tục duyệt") }
            }
        },
    )
}

@Composable
fun CompatibilityReportDialog(
    entity: InstalledExtensionEntity,
    onDismiss: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.surfaceElevated,
        title = { Text("Tương thích: ${entity.name}", color = theme.textPrimary) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                CompatibilityReportBody(entity = entity)
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.defaultMinSize(minHeight = 48.dp)) {
                Text("Đóng")
            }
        },
    )
}

@Composable
private fun CompatibilityReportBody(entity: InstalledExtensionEntity) {
    val theme = LocalBrowserTheme.current
    val scoreColor = when {
        entity.compatibilityScore >= 75 -> theme.successColor
        entity.compatibilityScore >= 45 -> Color(0xFFF59E0B)
        else -> theme.dangerColor
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Surface(
            color = theme.surfaceCard,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, scoreColor.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entity.name, style = MaterialTheme.typography.titleMedium, color = theme.textPrimary)
                    Text(
                        "v${entity.version} • Manifest V${entity.manifestVersion} • ${entity.category}",
                        style = MaterialTheme.typography.bodySmall,
                        color = theme.textSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(color = scoreColor.copy(alpha = 0.18f), shape = RoundedCornerShape(10.dp)) {
                    Text(
                        "${entity.compatibilityScore}%",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = scoreColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                }
            }
        }

        if (entity.supportedSummary.isNotBlank()) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.Info, null, tint = theme.successColor, modifier = Modifier.size(16.dp))
                Text("Tính năng chạy được trên Quest 3S", style = MaterialTheme.typography.labelMedium, color = theme.successColor)
            }
            Text(entity.supportedSummary, style = MaterialTheme.typography.bodySmall, color = theme.textPrimary)
        }

        if (entity.unsupportedSummary.isNotBlank()) {
            HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icon(Icons.Rounded.WarningAmber, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(16.dp))
                Text("API Desktop bị giới hạn trên Android WebView", style = MaterialTheme.typography.labelMedium, color = Color(0xFFF59E0B))
            }
            Text(entity.unsupportedSummary, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }

        if (entity.permissionsSummary.isNotBlank()) {
            Spacer(Modifier.height(2.dp))
            Text(
                "Quyền yêu cầu: ${entity.permissionsSummary}",
                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                color = theme.textSecondary,
            )
        }
    }
}
