package com.example.browser.vr

import android.os.SystemClock
import android.view.MotionEvent
import android.webkit.WebView
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlin.math.abs

enum class HandGestureMode(val label: String, val shortLabel: String) {
    POINTER("Con trỏ chọn", "Click"),
    SCROLL("Cuộn cử chỉ", "Cuộn"),
    RESIZE_3D("Phóng to 3D", "3D"),
}

enum class DetectedGestureType(val label: String) {
    IDLE("Sẵn sàng"),
    HOVER("Đang trỏ"),
    PINCH_CLICK("Chụm để Click"),
    PINCH_SCROLL("Vuốt / Cuộn trang"),
    TWO_HAND_SCALE("Phóng to / Thu nhỏ 3D"),
    WINDOW_MOVE("Di chuyển cửa sổ 3D"),
    DWELL_ARMED("Giữ để tự Click"),
}

data class SpatialWindowState(
    val spatialModeEnabled: Boolean = true,
    val handTrackingEnabled: Boolean = true,
    val dwellClickEnabled: Boolean = false,
    val gyroParallaxEnabled: Boolean = true,
    val gestureMode: HandGestureMode = HandGestureMode.POINTER,
    val windowScale3D: Float = 1.0f, // 0.65f .. 1.35f
    val panelYawDeg: Float = 0f,     // -22f .. +22f
    val panelPitchDeg: Float = 0f,   // -16f .. +16f
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val cursorPos: Offset = Offset.Zero,
    val isCursorVisible: Boolean = false,
    val isPinching: Boolean = false,
    val dwellProgress: Float = 0f,   // 0f .. 1f
    val lastGesture: DetectedGestureType = DetectedGestureType.IDLE,
    val gestureCount: Int = 0,
    val isGestureGuideOpen: Boolean = false,
    val sensorYawBias: Float = 0f,
    val sensorPitchBias: Float = 0f,
)

class VrSpatialController {
    private val _state = MutableStateFlow(SpatialWindowState())
    val state: StateFlow<SpatialWindowState> = _state.asStateFlow()

    fun setSpatialMode(enabled: Boolean) {
        _state.update {
            it.copy(
                spatialModeEnabled = enabled,
                windowScale3D = if (!enabled) 1.0f else it.windowScale3D,
                panelYawDeg = if (!enabled) 0f else it.panelYawDeg,
                panelPitchDeg = if (!enabled) 0f else it.panelPitchDeg,
                offsetX = if (!enabled) 0f else it.offsetX,
                offsetY = if (!enabled) 0f else it.offsetY,
            )
        }
    }

    fun setHandTrackingEnabled(enabled: Boolean) {
        _state.update {
            it.copy(
                handTrackingEnabled = enabled,
                isCursorVisible = if (!enabled) false else it.isCursorVisible,
                lastGesture = if (enabled) DetectedGestureType.IDLE else DetectedGestureType.IDLE,
            )
        }
    }

    fun setDwellClickEnabled(enabled: Boolean) {
        _state.update { it.copy(dwellClickEnabled = enabled, dwellProgress = 0f) }
    }

    fun setGyroParallaxEnabled(enabled: Boolean) {
        _state.update {
            it.copy(
                gyroParallaxEnabled = enabled,
                sensorYawBias = if (!enabled) 0f else it.sensorYawBias,
                sensorPitchBias = if (!enabled) 0f else it.sensorPitchBias,
            )
        }
    }

    fun setGestureMode(mode: HandGestureMode) {
        _state.update {
            it.copy(
                gestureMode = mode,
                lastGesture = when (mode) {
                    HandGestureMode.POINTER -> DetectedGestureType.HOVER
                    HandGestureMode.SCROLL -> DetectedGestureType.PINCH_SCROLL
                    HandGestureMode.RESIZE_3D -> DetectedGestureType.TWO_HAND_SCALE
                },
            )
        }
    }

    fun toggleGestureGuide(open: Boolean) {
        _state.update { it.copy(isGestureGuideOpen = open) }
    }

    fun adjustWindowScale(delta: Float) {
        _state.update {
            it.copy(
                windowScale3D = (it.windowScale3D + delta).coerceIn(0.65f, 1.35f),
                lastGesture = DetectedGestureType.TWO_HAND_SCALE,
                gestureCount = it.gestureCount + 1,
            )
        }
    }

    fun setWindowScale(scale: Float) {
        _state.update {
            it.copy(
                windowScale3D = scale.coerceIn(0.65f, 1.35f),
                lastGesture = DetectedGestureType.TWO_HAND_SCALE,
            )
        }
    }

    fun applyWindowDrag(dragDelta: Offset) {
        _state.update {
            val nextX = (it.offsetX + dragDelta.x).coerceIn(-360f, 360f)
            val nextY = (it.offsetY + dragDelta.y).coerceIn(-220f, 220f)
            val yaw = (nextX / 24f).coerceIn(-18f, 18f)
            val pitch = (-nextY / 28f).coerceIn(-12f, 12f)
            it.copy(
                offsetX = nextX,
                offsetY = nextY,
                panelYawDeg = yaw,
                panelPitchDeg = pitch,
                lastGesture = DetectedGestureType.WINDOW_MOVE,
            )
        }
    }

    fun applyTiltAdjust(yawDelta: Float, pitchDelta: Float) {
        _state.update {
            it.copy(
                panelYawDeg = (it.panelYawDeg + yawDelta).coerceIn(-22f, 22f),
                panelPitchDeg = (it.panelPitchDeg + pitchDelta).coerceIn(-16f, 16f),
            )
        }
    }

    fun updateSensorParallax(yawDeg: Float, pitchDeg: Float) {
        val current = _state.value
        if (!current.gyroParallaxEnabled || !current.spatialModeEnabled) return
        val clampedYaw = yawDeg.coerceIn(-9f, 9f)
        val clampedPitch = pitchDeg.coerceIn(-6f, 6f)
        if (abs(current.sensorYawBias - clampedYaw) > 0.15f || abs(current.sensorPitchBias - clampedPitch) > 0.15f) {
            _state.update { it.copy(sensorYawBias = clampedYaw, sensorPitchBias = clampedPitch) }
        }
    }

    fun resetSpatialWindow() {
        _state.update {
            it.copy(
                windowScale3D = 1.0f,
                panelYawDeg = 0f,
                panelPitchDeg = 0f,
                offsetX = 0f,
                offsetY = 0f,
                sensorYawBias = 0f,
                sensorPitchBias = 0f,
                gestureMode = HandGestureMode.POINTER,
                lastGesture = DetectedGestureType.IDLE,
            )
        }
    }

    fun onPointerMoved(position: Offset) {
        _state.update {
            it.copy(
                cursorPos = position,
                isCursorVisible = it.handTrackingEnabled,
                lastGesture = if (!it.isPinching && it.lastGesture != DetectedGestureType.TWO_HAND_SCALE) {
                    DetectedGestureType.HOVER
                } else it.lastGesture,
            )
        }
    }

    fun onPointerExit() {
        _state.update { it.copy(isCursorVisible = false, isPinching = false, dwellProgress = 0f) }
    }

    fun onPinchStateChanged(pinching: Boolean, gestureType: DetectedGestureType? = null) {
        _state.update {
            it.copy(
                isPinching = pinching,
                lastGesture = gestureType ?: if (pinching) DetectedGestureType.PINCH_CLICK else DetectedGestureType.HOVER,
                gestureCount = if (pinching && !it.isPinching) it.gestureCount + 1 else it.gestureCount,
                dwellProgress = if (pinching) 0f else it.dwellProgress,
            )
        }
    }

    fun updateDwellProgress(progress: Float) {
        _state.update {
            it.copy(
                dwellProgress = progress.coerceIn(0f, 1f),
                lastGesture = if (progress > 0.08f) DetectedGestureType.DWELL_ARMED else it.lastGesture,
            )
        }
    }

    /**
     * Dispatches a real synthetic click (pinch-to-click) into the active WebView
     * so hand tracking dwell-clicks and pinch gestures interact genuinely with web content.
     */
    fun dispatchSyntheticClick(webView: WebView?, x: Float, y: Float) {
        if (webView == null) return
        val loc = IntArray(2)
        webView.getLocationOnScreen(loc)
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0)
        val up = MotionEvent.obtain(downTime, downTime + 45, MotionEvent.ACTION_UP, x, y, 0)
        webView.dispatchTouchEvent(down)
        webView.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
        _state.update {
            it.copy(
                lastGesture = DetectedGestureType.PINCH_CLICK,
                gestureCount = it.gestureCount + 1,
                dwellProgress = 0f,
            )
        }
    }

    /**
     * Smoothly scrolls the active WebView using hand gesture drag velocity.
     */
    fun dispatchSmoothScroll(webView: WebView?, deltaY: Float) {
        if (webView == null) return
        val px = (-deltaY).toInt()
        if (abs(px) < 1) return
        webView.evaluateJavascript("window.scrollBy(0, $px);", null)
        _state.update { it.copy(lastGesture = DetectedGestureType.PINCH_SCROLL) }
    }
}
