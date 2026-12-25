package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdsClick
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.OpenInFull
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwipeVertical
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.browser.vr.HandGestureMode
import com.example.browser.vr.SpatialWindowState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalBrowserTheme
import kotlin.math.roundToInt

/**
 * Subtle 3D horizon spatial floor grid & ambient glow behind the floating browser panel.
 */
@Composable
fun VrSpatialHorizonBackground(
    glowColor: Color,
    isTheaterMode: Boolean,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseTop = if (isTheaterMode) Color(0xFF020408) else Color(0xFF090F1A)
        val baseMid = if (isTheaterMode) Color(0xFF060B14) else Color(0xFF0F1929)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(baseTop, baseMid, Color(0xFF010204))
            )
        )
        // Soft radial horizon aura
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(glowColor.copy(alpha = 0.14f), Color.Transparent),
                center = Offset(w / 2f, h * 0.56f),
                radius = w.coerceAtLeast(h) * 0.58f,
            ),
            radius = w.coerceAtLeast(h) * 0.58f,
            center = Offset(w / 2f, h * 0.56f),
        )
        // Subtle 3D spatial perspective grid floor lines
        val horizonY = h * 0.62f
        val lineColor = glowColor.copy(alpha = 0.08f)
        val verticalLines = 14
        for (i in 0..verticalLines) {
            val t = i.toFloat() / verticalLines
            val bottomX = -w * 0.35f + (w * 1.7f) * t
            val topX = w * 0.5f + (bottomX - w * 0.5f) * 0.12f
            drawLine(
                color = lineColor,
                start = Offset(topX, horizonY),
                end = Offset(bottomX, h),
                strokeWidth = 1.2f,
            )
        }
        val rows = 6
        for (r in 1..rows) {
            val ratio = (r.toFloat() / rows)
            val y = horizonY + (h - horizonY) * (ratio * ratio)
            drawLine(
                color = lineColor.copy(alpha = 0.04f + 0.07f * ratio),
                start = Offset(0f, y),
                end = Offset(w, y),
                strokeWidth = 1.2f,
            )
        }
    }
}

/**
 * Meta Quest Horizon OS-style top spatial grab bar to reposition/tilt the 3D browser panel.
 */
@Composable
fun VrWindowGrabBar(
    spatialState: SpatialWindowState,
    onDragDelta: (Offset) -> Unit,
    onDoubleTapReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .defaultMinSize(minWidth = 220.dp, minHeight = 32.dp)
                .clip(RoundedCornerShape(16.dp))
                .pointerInput(Unit) {
                    detectTapGestures(onDoubleTap = { onDoubleTapReset() })
                }
                .pointerInput(Unit) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        onDragDelta(dragAmount)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(120.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(
                            if (spatialState.isPinching) theme.vrGlowColor else theme.textSecondary.copy(alpha = 0.45f)
                        ),
                )
            }
        }
    }
}

/**
 * Bottom-right and bottom-left corner pinch-drag handles for smooth 3D window scaling.
 */
@Composable
fun VrCornerResizeHandle(
    isRight: Boolean,
    onScaleDelta: (Float) -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    Box(
        modifier = modifier
            .size(48.dp)
            .pointerInput(isRight) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    val signed = if (isRight) (dragAmount.x + dragAmount.y) else (-dragAmount.x + dragAmount.y)
                    onScaleDelta(signed * 0.0018f)
                }
            },
        contentAlignment = if (isRight) Alignment.BottomEnd else Alignment.BottomStart,
    ) {
        Canvas(modifier = Modifier.size(28.dp).padding(4.dp)) {
            val stroke = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
            val color = theme.vrGlowColor.copy(alpha = 0.78f)
            if (isRight) {
                drawLine(color, Offset(size.width * 0.2f, size.height), Offset(size.width, size.height), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(size.width, size.height * 0.2f), Offset(size.width, size.height), stroke.width, StrokeCap.Round)
            } else {
                drawLine(color, Offset(0f, size.height), Offset(size.width * 0.8f, size.height), stroke.width, StrokeCap.Round)
                drawLine(color, Offset(0f, size.height * 0.2f), Offset(0f, size.height), stroke.width, StrokeCap.Round)
            }
        }
    }
}

/**
 * Floating translucent Meta Quest 3S Horizon Dock controlling Hand Tracking modes,
 * 3D window zoom/recenter, Dwell-Click, and the Hand Gesture Guide.
 */
@Composable
fun VrHorizonFloatingDock(
    spatialState: SpatialWindowState,
    onSelectMode: (HandGestureMode) -> Unit,
    onScaleDelta: (Float) -> Unit,
    onReset3D: () -> Unit,
    onToggleDwell: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val theme = LocalBrowserTheme.current
    Surface(
        modifier = modifier
            .border(1.dp, theme.vrGlowColor.copy(alpha = 0.42f), RoundedCornerShape(28.dp)),
        shape = RoundedCornerShape(28.dp),
        color = theme.surfaceElevated.copy(alpha = 0.9f),
        tonalElevation = 12.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            DockModeButton(
                icon = Icons.Rounded.PanToolAlt,
                label = "Click",
                selected = spatialState.gestureMode == HandGestureMode.POINTER,
                onClick = { onSelectMode(HandGestureMode.POINTER) },
                testTag = "dock_mode_pointer",
            )
            DockModeButton(
                icon = Icons.Rounded.SwipeVertical,
                label = "Cuộn",
                selected = spatialState.gestureMode == HandGestureMode.SCROLL,
                onClick = { onSelectMode(HandGestureMode.SCROLL) },
                testTag = "dock_mode_scroll",
            )
            DockModeButton(
                icon = Icons.Rounded.OpenInFull,
                label = "3D",
                selected = spatialState.gestureMode == HandGestureMode.RESIZE_3D,
                onClick = { onSelectMode(HandGestureMode.RESIZE_3D) },
                testTag = "dock_mode_resize",
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 4.dp)
                    .width(1.dp)
                    .height(26.dp)
                    .background(theme.borderColor),
            )

            VrIconButton(
                icon = Icons.Rounded.Remove,
                contentDescription = "Thu nhỏ cửa sổ 3D",
                onClick = { onScaleDelta(-0.08f) },
                iconSize = 18.dp,
                testTag = "dock_zoom_out",
            )
            Text(
                text = "${(spatialState.windowScale3D * 100).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = theme.vrGlowColor,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onReset3D() }
                    .padding(horizontal = 6.dp, vertical = 6.dp),
            )
            VrIconButton(
                icon = Icons.Rounded.Add,
                contentDescription = "Phóng to cửa sổ 3D",
                onClick = { onScaleDelta(0.08f) },
                iconSize = 18.dp,
                testTag = "dock_zoom_in",
            )

            VrIconButton(
                icon = Icons.Rounded.CenterFocusStrong,
                contentDescription = "Căn giữa cửa sổ 3D",
                onClick = onReset3D,
                iconSize = 18.dp,
                testTag = "dock_recenter",
            )
            VrIconButton(
                icon = Icons.Rounded.AdsClick,
                contentDescription = "Tự động Click khi giữ con trỏ",
                tint = if (spatialState.dwellClickEnabled) theme.successColor else theme.textSecondary,
                activeBg = if (spatialState.dwellClickEnabled) theme.successColor.copy(alpha = 0.2f) else null,
                onClick = onToggleDwell,
                iconSize = 18.dp,
                testTag = "dock_dwell_toggle",
            )
            VrIconButton(
                icon = Icons.Rounded.BackHand,
                contentDescription = "Cài đặt & Hướng dẫn cử chỉ tay",
                tint = theme.primaryAccent,
                onClick = onOpenGuide,
                iconSize = 18.dp,
                testTag = "dock_gesture_guide",
            )
        }
    }
}

@Composable
private fun DockModeButton(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
) {
    val theme = LocalBrowserTheme.current
    val bg by animateColorAsState(
        if (selected) theme.vrGlowColor.copy(alpha = 0.24f) else Color.Transparent,
        label = "dockModeBg",
    )
    Row(
        modifier = Modifier
            .defaultMinSize(minHeight = 48.dp)
            .testTag(testTag)
            .clip(RoundedCornerShape(20.dp))
            .background(bg)
            .then(
                if (selected) Modifier.border(1.dp, theme.vrGlowColor.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
                else Modifier
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) theme.vrGlowColor else theme.textSecondary,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            ),
            color = if (selected) theme.textPrimary else theme.textSecondary,
        )
    }
}

/**
 * Custom animated 3D spatial hand-tracking reticle that renders pinch feedback,
 * dwell-click circular progress ring, scroll indicator, and 3D resize brackets.
 */
@Composable
fun VrHandReticleOverlay(
    spatialState: SpatialWindowState,
    modifier: Modifier = Modifier,
) {
    if (!spatialState.handTrackingEnabled || !spatialState.isCursorVisible) return

    val theme = LocalBrowserTheme.current
    val reticleSize by animateDpAsState(
        targetValue = if (spatialState.isPinching) 20.dp else 32.dp,
        label = "reticleSize",
    )
    val ringColor = when {
        spatialState.isPinching -> theme.successColor
        spatialState.gestureMode == HandGestureMode.SCROLL -> Color(0xFFFBBF24)
        spatialState.gestureMode == HandGestureMode.RESIZE_3D -> Color(0xFFE879F9)
        else -> theme.vrGlowColor
    }

    Box(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .offset {
                    val half = reticleSize.toPx() / 2f
                    IntOffset(
                        x = (spatialState.cursorPos.x - half).roundToInt(),
                        y = (spatialState.cursorPos.y - half).roundToInt(),
                    )
                }
                .size(reticleSize),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 2.dp.toPx()

                // Soft outer halo
                drawCircle(
                    color = ringColor.copy(alpha = if (spatialState.isPinching) 0.35f else 0.16f),
                    radius = radius + 4.dp.toPx(),
                    center = center,
                )
                // Crisp tracking ring
                drawCircle(
                    color = ringColor,
                    radius = radius,
                    center = center,
                    style = Stroke(width = if (spatialState.isPinching) 3.dp.toPx() else 2.dp.toPx()),
                )
                // Dwell progress arc
                if (spatialState.dwellProgress > 0.02f) {
                    drawArc(
                        color = theme.successColor,
                        startAngle = -90f,
                        sweepAngle = 360f * spatialState.dwellProgress,
                        useCenter = false,
                        topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
                        size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
                        style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round),
                    )
                }
                // Center pinch dot
                drawCircle(
                    color = if (spatialState.isPinching) Color.White else ringColor,
                    radius = if (spatialState.isPinching) 4.5.dp.toPx() else 2.5.dp.toPx(),
                    center = center,
                )
            }
        }
    }
}

/**
 * Interactive Hand Tracking Gesture Guide, Live Telemetry, VR Spatial toggles,
 * and a live Gesture Test Sandbox pad for Meta Quest 3S calibration.
 */
@Composable
fun VrGestureGuideDialog(
    spatialState: SpatialWindowState,
    onToggleSpatialMode: (Boolean) -> Unit,
    onToggleHandTracking: (Boolean) -> Unit,
    onToggleDwellClick: (Boolean) -> Unit,
    onToggleGyroParallax: (Boolean) -> Unit,
    onReset3D: () -> Unit,
    onSandboxScaleDelta: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val theme = LocalBrowserTheme.current
    var sandboxZoom by remember { mutableFloatStateOf(1f) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = theme.surfaceElevated,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Rounded.BackHand, null, tint = theme.vrGlowColor)
                Text("Cử chỉ tay & Không gian 3D (Quest 3S)", color = theme.textPrimary)
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .widthIn(max = 520.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Live telemetry pill
                Surface(
                    color = theme.surfaceCard,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, theme.vrGlowColor.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("Trạng thái cử chỉ", style = MaterialTheme.typography.labelSmall, color = theme.textSecondary)
                            Text(spatialState.lastGesture.label, style = MaterialTheme.typography.titleSmall, color = theme.vrGlowColor)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                "Tỷ lệ ${(spatialState.windowScale3D * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = theme.textPrimary,
                            )
                            Text(
                                "Yaw ${spatialState.panelYawDeg.roundToInt()}° • Pitch ${spatialState.panelPitchDeg.roundToInt()}°",
                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = theme.textSecondary,
                            )
                        }
                    }
                }

                // Toggles
                GestureSwitchRow("Không gian nổi 3D", "Hiển thị khung kính cong trên lưới không gian VR", spatialState.spatialModeEnabled, onToggleSpatialMode)
                GestureSwitchRow("Con trỏ Hand Tracking", "Hiển thị tâm ngắm phản hồi khi chụm tay", spatialState.handTrackingEnabled, onToggleHandTracking)
                GestureSwitchRow("Tự Click khi giữ tâm (Dwell)", "Giữ con trỏ 1 giây để tự động nhấn chuột", spatialState.dwellClickEnabled, onToggleDwellClick)
                GestureSwitchRow("Hiệu ứng chiều sâu Parallax", "Nghiêng nhẹ bảng theo chuyển động đầu/cảm biến", spatialState.gyroParallaxEnabled, onToggleGyroParallax)

                HorizontalDivider(color = theme.borderColor.copy(alpha = 0.5f))

                Text("Bảng cử chỉ Meta Quest 3S", style = MaterialTheme.typography.titleSmall, color = theme.textPrimary)
                GestureGuideRow(Icons.Rounded.TouchApp, "Chụm ngón trỏ + cái", "Click chuột / mở liên kết / nhấn nút")
                GestureGuideRow(Icons.Rounded.SwipeVertical, "Chế độ Cuộn + Kéo dọc", "Cuộn mượt trang web bằng chuyển động tay")
                GestureGuideRow(Icons.Rounded.OpenInFull, "Chụm 2 tay / Kéo 2 góc dưới", "Phóng to hoặc thu nhỏ cửa sổ trong không gian 3D")
                GestureGuideRow(Icons.Rounded.ViewInAr, "Kéo thanh ngang đỉnh cửa sổ", "Di chuyển & xoay nghiêng bảng trình duyệt 3D")

                // Interactive Gesture Test Pad
                Surface(
                    color = theme.omniboxBg,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, theme.primaryAccent.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoom, _ ->
                                if (zoom != 1f) {
                                    sandboxZoom = (sandboxZoom * zoom).coerceIn(0.65f, 1.35f)
                                    onSandboxScaleDelta((zoom - 1f) * 0.45f)
                                }
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "Vùng thử cử chỉ Zoom 2 ngón / 2 tay",
                                style = MaterialTheme.typography.labelMedium,
                                color = theme.primaryAccent,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Thử chụm/mở rộng để thay đổi kích thước 3D trực tiếp (${(sandboxZoom * 100).roundToInt()}%)",
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = theme.textSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = theme.primaryAccent, contentColor = theme.onPrimary),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Hoàn tất")
            }
        },
        dismissButton = {
            Button(
                onClick = onReset3D,
                colors = ButtonDefaults.buttonColors(containerColor = theme.surfaceCard, contentColor = theme.textPrimary),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text("Căn giữa 3D")
            }
        },
    )
}

@Composable
private fun GestureSwitchRow(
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
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, color = theme.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun GestureGuideRow(
    icon: ImageVector,
    title: String,
    description: String,
) {
    val theme = LocalBrowserTheme.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(theme.vrGlowColor.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = theme.vrGlowColor, modifier = Modifier.size(18.dp))
        }
        Column {
            Text(title, style = MaterialTheme.typography.labelLarge, color = theme.textPrimary)
            Text(description, style = MaterialTheme.typography.bodySmall, color = theme.textSecondary)
        }
    }
}
