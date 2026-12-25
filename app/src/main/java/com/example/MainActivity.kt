package com.example

import android.content.Intent
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.browser.BrowserViewModel
import com.example.browser.InternalUrls
import com.example.browser.vr.DetectedGestureType
import com.example.browser.vr.HandGestureMode
import com.example.browser.vr.VrHeadParallaxSensor
import com.example.ui.components.ChromeTopBar
import com.example.ui.components.ChromeWebStoreInstallBanner
import com.example.ui.components.CrxInstallStatusDialog
import com.example.ui.components.DevToolsDrawer
import com.example.ui.components.FloatingVrScrollControls
import com.example.ui.components.FullscreenWebHost
import com.example.ui.components.PersistentWebViewHost
import com.example.ui.components.VrComfortSidePanel
import com.example.ui.components.VrCornerResizeHandle
import com.example.ui.components.VrGestureGuideDialog
import com.example.ui.components.VrHandReticleOverlay
import com.example.ui.components.VrHorizonFloatingDock
import com.example.ui.components.VrSpatialHorizonBackground
import com.example.ui.components.VrWindowGrabBar
import kotlinx.coroutines.delay
import com.example.ui.screens.BookmarksScreen
import com.example.ui.screens.DownloadsScreen
import com.example.ui.screens.ExtensionsManagerScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.NewTabScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StoreScreen
import com.example.ui.screens.ThemesScreen
import com.example.ui.theme.IncognitoThemeSpec
import com.example.ui.theme.QuestChromeTheme
import com.example.ui.theme.findThemeById

class MainActivity : ComponentActivity() {
    private val viewModel: BrowserViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleExternalIntent(intent)

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val activeTheme = if (uiState.activeTab.isIncognito) {
                IncognitoThemeSpec
            } else {
                findThemeById(settings.themeId)
            }

            // Apply user-selected VR UI Scale seamlessly across the browser shell
            val baseDensity = LocalDensity.current
            val scaledDensity = remember(baseDensity, settings.uiScale) {
                Density(
                    density = baseDensity.density * settings.uiScale,
                    fontScale = baseDensity.fontScale,
                )
            }

            CompositionLocalProvider(LocalDensity provides scaledDensity) {
                QuestChromeTheme(themeSpec = activeTheme) {
                    QuestChromeBrowserApp(
                        viewModel = viewModel,
                        activeThemeBorderGlow = activeTheme.vrGlowColor,
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleExternalIntent(intent)
    }

    private fun handleExternalIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val dataUrl = intent.dataString
            if (!dataUrl.isNullOrBlank() && (dataUrl.startsWith("http://") || dataUrl.startsWith("https://"))) {
                viewModel.newTab(url = dataUrl, isIncognito = false, select = true)
            }
        }
    }

    /**
     * Full PC-style keyboard shortcut support for desktop mode & Meta Quest 3S Bluetooth keyboards.
     */
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            val ctrl = event.isCtrlPressed
            val shift = event.isShiftPressed
            val alt = event.isAltPressed

            when {
                ctrl && shift && event.keyCode == KeyEvent.KEYCODE_N -> {
                    viewModel.newTab(isIncognito = true); return true
                }
                ctrl && shift && event.keyCode == KeyEvent.KEYCODE_T -> {
                    viewModel.reopenClosedTab(); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_T -> {
                    viewModel.newTab(); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_W -> {
                    viewModel.closeTab(viewModel.uiState.value.activeTabId); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_R || event.keyCode == KeyEvent.KEYCODE_F5 -> {
                    viewModel.reloadOrStop(); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_F -> {
                    viewModel.toggleFindInPage(true); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_H -> {
                    viewModel.openInternalPage(InternalUrls.HISTORY); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_J -> {
                    viewModel.openInternalPage(InternalUrls.DOWNLOADS); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_B -> {
                    viewModel.setShowBookmarksBar(!viewModel.settings.value.showBookmarksBar); return true
                }
                ctrl && (event.keyCode == KeyEvent.KEYCODE_EQUALS || event.keyCode == KeyEvent.KEYCODE_NUMPAD_ADD) -> {
                    viewModel.adjustZoom(15); return true
                }
                ctrl && (event.keyCode == KeyEvent.KEYCODE_MINUS || event.keyCode == KeyEvent.KEYCODE_NUMPAD_SUBTRACT) -> {
                    viewModel.adjustZoom(-15); return true
                }
                ctrl && event.keyCode == KeyEvent.KEYCODE_0 -> {
                    viewModel.resetZoom(); return true
                }
                alt && event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT -> {
                    viewModel.goBack(); return true
                }
                alt && event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT -> {
                    viewModel.goForward(); return true
                }
            }
        }
        return super.dispatchKeyEvent(event)
    }
}

@Composable
private fun QuestChromeBrowserApp(
    viewModel: BrowserViewModel,
    activeThemeBorderGlow: Color,
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val downloads by viewModel.downloads.collectAsStateWithLifecycle()
    val extensions by viewModel.installedExtensions.collectAsStateWithLifecycle()
    val spatialState by viewModel.spatialController.state.collectAsStateWithLifecycle()
    val fullscreenView by viewModel.onFullscreenViewChanged.collectAsStateWithLifecycle()
    val fileChooserEvent by viewModel.onOpenFileChooserEvent.collectAsStateWithLifecycle()

    // Start/stop real rotation-vector parallax sensor for subtle 3D window depth
    val parallaxSensor = remember(context) {
        VrHeadParallaxSensor(context) { yaw, pitch ->
            viewModel.spatialController.updateSensorParallax(yaw, pitch)
        }
    }
    DisposableEffect(spatialState.gyroParallaxEnabled, spatialState.spatialModeEnabled) {
        if (spatialState.gyroParallaxEnabled && spatialState.spatialModeEnabled) {
            parallaxSensor.start()
        }
        onDispose { parallaxSensor.stop() }
    }

    // Dwell auto-click timer (holds pointer steadily for 1.0s to trigger pinch-click)
    var lastMovedAnchor by remember { mutableStateOf(Offset.Zero) }
    var lastMovedTimeMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(
        spatialState.dwellClickEnabled,
        spatialState.isCursorVisible,
        spatialState.cursorPos,
        spatialState.isPinching,
    ) {
        if (!spatialState.dwellClickEnabled || !spatialState.isCursorVisible || spatialState.isPinching) {
            viewModel.spatialController.updateDwellProgress(0f)
            return@LaunchedEffect
        }
        val dx = spatialState.cursorPos.x - lastMovedAnchor.x
        val dy = spatialState.cursorPos.y - lastMovedAnchor.y
        if (dx * dx + dy * dy > 196f) {
            lastMovedAnchor = spatialState.cursorPos
            lastMovedTimeMs = System.currentTimeMillis()
            viewModel.spatialController.updateDwellProgress(0f)
        }
        val start = lastMovedTimeMs
        while (spatialState.dwellClickEnabled && !spatialState.isPinching) {
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(0L)
            val p = (elapsed / 1000f).coerceIn(0f, 1f)
            viewModel.spatialController.updateDwellProgress(p)
            if (p >= 1f) {
                viewModel.spatialClickAt(spatialState.cursorPos.x, spatialState.cursorPos.y)
                lastMovedTimeMs = System.currentTimeMillis() + 400L
                break
            }
            delay(45L)
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        viewModel.handleFileChooserResult(if (uris.isEmpty()) null else uris.toTypedArray())
    }

    val crxPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.installLocalCrxUri(uri)
        }
    }

    LaunchedEffect(fileChooserEvent) {
        if (fileChooserEvent > 0) {
            filePickerLauncher.launch(arrayOf("*/*"))
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    val activeTab = uiState.activeTab
    val isInternal = InternalUrls.isInternal(activeTab.url)

    // Handle Android Back button / Quest controller Back gesture gracefully
    BackHandler(
        enabled = uiState.isFullscreenWeb ||
            spatialState.isGestureGuideOpen ||
            uiState.isVrControlPanelOpen ||
            uiState.isDevToolsOpen ||
            uiState.findInPage.isOpen ||
            uiState.isOmniboxFocused ||
            (!isInternal && activeTab.canGoBack) ||
            (!isInternal && !activeTab.canGoBack),
    ) {
        when {
            uiState.isFullscreenWeb -> viewModel.onExitFullscreen()
            spatialState.isGestureGuideOpen -> viewModel.spatialController.toggleGestureGuide(false)
            uiState.isVrControlPanelOpen -> viewModel.toggleVrControlPanel(false)
            uiState.isDevToolsOpen -> viewModel.toggleDevTools(false)
            uiState.findInPage.isOpen -> viewModel.toggleFindInPage(false)
            uiState.isOmniboxFocused -> viewModel.setOmniboxFocused(false)
            !isInternal && activeTab.canGoBack -> viewModel.goBack()
            !isInternal -> viewModel.navigateActiveTab(InternalUrls.NEW_TAB)
        }
    }

    if (fullscreenView != null) {
        FullscreenWebHost(fullscreenView = fullscreenView!!)
        return
    }

    val animScale by animateFloatAsState(
        targetValue = if (spatialState.spatialModeEnabled) spatialState.windowScale3D else 1f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = 260f),
        label = "spatialScale",
    )
    val animYaw by animateFloatAsState(
        targetValue = if (spatialState.spatialModeEnabled) spatialState.panelYawDeg + spatialState.sensorYawBias else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 200f),
        label = "spatialYaw",
    )
    val animPitch by animateFloatAsState(
        targetValue = if (spatialState.spatialModeEnabled) spatialState.panelPitchDeg + spatialState.sensorPitchBias else 0f,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 200f),
        label = "spatialPitch",
    )
    val panelShape = if (settings.vrCurvedGlow || spatialState.spatialModeEnabled) {
        RoundedCornerShape(18.dp)
    } else {
        RoundedCornerShape(0.dp)
    }

    val densityPx = LocalDensity.current.density

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF020408))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            // Global pointer hover / pinch tracking for custom hand-tracking reticle
            .pointerInput(spatialState.handTrackingEnabled) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull() ?: continue
                        when (event.type) {
                            PointerEventType.Move,
                            PointerEventType.Enter,
                            -> viewModel.spatialController.onPointerMoved(change.position)
                            PointerEventType.Press -> {
                                viewModel.spatialController.onPointerMoved(change.position)
                                viewModel.spatialController.onPinchStateChanged(true, DetectedGestureType.PINCH_CLICK)
                            }
                            PointerEventType.Release -> {
                                viewModel.spatialController.onPinchStateChanged(false)
                            }
                            PointerEventType.Exit -> {
                                viewModel.spatialController.onPointerExit()
                            }
                        }
                    }
                }
            },
    ) {
        // 3D Horizon spatial grid background behind the floating browser panel
        if (spatialState.spatialModeEnabled) {
            VrSpatialHorizonBackground(
                glowColor = activeThemeBorderGlow,
                isTheaterMode = settings.vrTheaterMode,
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = if (spatialState.spatialModeEnabled) 10.dp else 0.dp,
                    end = if (spatialState.spatialModeEnabled) 10.dp else 0.dp,
                    top = if (spatialState.spatialModeEnabled) 4.dp else 0.dp,
                    bottom = if (spatialState.spatialModeEnabled) 66.dp else 0.dp,
                )
                .graphicsLayer {
                    scaleX = animScale
                    scaleY = animScale
                    rotationY = animYaw
                    rotationX = animPitch
                    translationX = if (spatialState.spatialModeEnabled) spatialState.offsetX else 0f
                    translationY = if (spatialState.spatialModeEnabled) spatialState.offsetY else 0f
                    cameraDistance = 16f * densityPx
                }
                .clip(panelShape)
                .then(
                    if (settings.vrCurvedGlow || spatialState.spatialModeEnabled) {
                        Modifier.border(
                            width = 1.5.dp,
                            color = activeThemeBorderGlow.copy(alpha = 0.42f),
                            shape = panelShape,
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            val compactMode = maxWidth < 680.dp

            Column(modifier = Modifier.fillMaxSize()) {
                // Horizon OS top 3D spatial grab handle bar
                if (spatialState.spatialModeEnabled && !compactMode) {
                    VrWindowGrabBar(
                        spatialState = spatialState,
                        onDragDelta = viewModel.spatialController::applyWindowDrag,
                        onDoubleTapReset = {
                            parallaxSensor.recenter()
                            viewModel.spatialController.resetSpatialWindow()
                        },
                        modifier = Modifier.background(MaterialTheme.colorScheme.background),
                    )
                }
                ChromeTopBar(
                    uiState = uiState,
                    settings = settings,
                    bookmarks = bookmarks,
                    extensions = extensions,
                    onSelectTab = viewModel::selectTab,
                    onCloseTab = viewModel::closeTab,
                    onNewTab = { inc -> viewModel.newTab(isIncognito = inc) },
                    onReopenClosedTab = viewModel::reopenClosedTab,
                    onDuplicateTab = viewModel::duplicateTab,
                    onTogglePinTab = viewModel::togglePinTab,
                    onToggleMuteTab = viewModel::toggleMuteTab,
                    onCloseOtherTabs = viewModel::closeOtherTabs,
                    onBack = viewModel::goBack,
                    onForward = viewModel::goForward,
                    onReloadOrStop = viewModel::reloadOrStop,
                    onHome = viewModel::goHome,
                    onOmniboxChange = viewModel::updateOmniboxText,
                    onOmniboxFocus = viewModel::setOmniboxFocused,
                    onOmniboxSubmit = viewModel::submitOmnibox,
                    onToggleBookmark = viewModel::toggleBookmarkCurrentPage,
                    onToggleDesktopMode = viewModel::toggleDesktopMode,
                    onAdjustZoom = viewModel::adjustZoom,
                    onResetZoom = viewModel::resetZoom,
                    onOpenInternal = viewModel::openInternalPage,
                    onNavigateBookmark = viewModel::navigateActiveTab,
                    onToggleExtensionPopup = viewModel::setActiveExtensionPopup,
                    onToggleExtensionEnabled = viewModel::setExtensionEnabled,
                    onOpenVrPanel = { viewModel.toggleVrControlPanel(!uiState.isVrControlPanelOpen) },
                    onToggleFindInPage = viewModel::toggleFindInPage,
                    onFindQueryChange = viewModel::updateFindQuery,
                    onFindNext = viewModel::findNext,
                    onToggleDevTools = { viewModel.toggleDevTools(!uiState.isDevToolsOpen) },
                    onShareUrl = { url ->
                        if (!InternalUrls.isInternal(url)) {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_TEXT, url)
                            }
                            runCatching { context.startActivity(Intent.createChooser(shareIntent, "Chia sẻ liên kết")) }
                        }
                    },
                    onCopyUrl = viewModel::copyUrlToClipboard,
                    onClearDataQuick = {
                        viewModel.clearAllBrowsingData(clearHistory = true, clearCookies = true, clearCache = true)
                    },
                    compactMode = compactMode,
                )

                // Content viewport + Overlays
                Box(modifier = Modifier.weight(1f)) {
                    when (activeTab.url) {
                        InternalUrls.NEW_TAB -> NewTabScreen(
                            isIncognito = activeTab.isIncognito,
                            settings = settings,
                            bookmarks = bookmarks,
                            installedExtensionCount = extensions.size,
                            onSearch = viewModel::submitOmnibox,
                            onOpenUrl = viewModel::navigateActiveTab,
                            onSelectTheme = viewModel::applyTheme,
                            onOpenVrPanel = { viewModel.toggleVrControlPanel(true) },
                        )

                        InternalUrls.STORE -> StoreScreen(
                            installedExtensions = extensions,
                            popularCwsEntries = viewModel.chromeWebStoreClient.popularStoreEntries,
                            onInstallExtension = viewModel::installStoreExtension,
                            onInstallFromCws = viewModel::installFromChromeWebStore,
                            onSearchCws = viewModel::searchChromeWebStore,
                            onImportLocalCrx = {
                                crxPickerLauncher.launch(arrayOf("*/*"))
                            },
                            onUninstallExtension = viewModel::uninstallExtension,
                            onToggleExtension = viewModel::setExtensionEnabled,
                            onCreateCustomExtension = viewModel::installCustomExtension,
                            onOpenUrl = viewModel::navigateActiveTab,
                        )

                        InternalUrls.THEMES -> ThemesScreen(
                            activeThemeId = settings.themeId,
                            onApplyTheme = viewModel::applyTheme,
                        )

                        InternalUrls.EXTENSIONS -> ExtensionsManagerScreen(
                            extensions = extensions,
                            onToggleEnabled = viewModel::setExtensionEnabled,
                            onTogglePinned = viewModel::setExtensionPinned,
                            onUninstall = viewModel::uninstallExtension,
                            onCreateCustom = viewModel::installCustomExtension,
                            onImportLocalCrx = {
                                crxPickerLauncher.launch(arrayOf("*/*"))
                            },
                            onOpenStore = { viewModel.openInternalPage(InternalUrls.STORE) },
                        )

                        InternalUrls.HISTORY -> HistoryScreen(
                            history = history,
                            onOpenUrl = { url -> viewModel.navigateActiveTab(url) },
                            onDeleteItem = viewModel::deleteHistoryItem,
                            onClearAll = viewModel::clearHistory,
                        )

                        InternalUrls.BOOKMARKS -> BookmarksScreen(
                            bookmarks = bookmarks,
                            onOpenUrl = { url -> viewModel.navigateActiveTab(url) },
                            onAddBookmark = { title, url -> viewModel.addBookmark(title, url) },
                            onRemoveBookmark = viewModel::removeBookmark,
                        )

                        InternalUrls.DOWNLOADS -> DownloadsScreen(
                            downloads = downloads,
                            onDelete = viewModel::deleteDownload,
                            onClearAll = viewModel::clearDownloads,
                        )

                        InternalUrls.SETTINGS -> SettingsScreen(
                            settings = settings,
                            onUpdateSearchEngine = viewModel::updateSearchEngine,
                            onUpdateUserAgent = viewModel::updateUserAgent,
                            onSetBookmarksBar = viewModel::setShowBookmarksBar,
                            onSetVrTheater = viewModel::setVrTheaterMode,
                            onSetVrGlow = viewModel::setVrCurvedGlow,
                            onSetVrScroll = viewModel::setVrHandScrollControls,
                            onSetJsEnabled = viewModel::setJavaScriptEnabled,
                            onSetBlockPopups = viewModel::setBlockPopups,
                            onSetBlockTrackers = viewModel::setBlockTrackers,
                            onSetThirdPartyCookies = viewModel::setThirdPartyCookies,
                            onSetForceDark = viewModel::setForceWebDarkMode,
                            onOpenThemes = { viewModel.openInternalPage(InternalUrls.THEMES) },
                            onClearAllData = {
                                viewModel.clearAllBrowsingData(clearHistory = true, clearCookies = true, clearCache = true)
                            },
                        )

                        else -> PersistentWebViewHost(
                            tab = activeTab,
                            webViewPool = viewModel.webViewPool,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }

                    // Dedicated Hand-Tracking Gesture Layer for Scroll or 3D Resize modes
                    if (spatialState.gestureMode == HandGestureMode.SCROLL && !isInternal) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectDragGestures { change, dragAmount ->
                                        change.consume()
                                        viewModel.spatialScrollBy(dragAmount.y * 1.45f)
                                    }
                                },
                        )
                    } else if (spatialState.gestureMode == HandGestureMode.RESIZE_3D) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(Unit) {
                                    detectTransformGestures { _, pan, zoom, _ ->
                                        if (zoom != 1f) {
                                            viewModel.spatialController.adjustWindowScale((zoom - 1f) * 0.65f)
                                        }
                                        if (pan != Offset.Zero) {
                                            viewModel.spatialController.applyWindowDrag(pan * 0.85f)
                                        }
                                    }
                                },
                        )
                    }

                    // Bottom-left & bottom-right 3D pinch-drag resize corner handles
                    if (spatialState.spatialModeEnabled) {
                        VrCornerResizeHandle(
                            isRight = false,
                            onScaleDelta = viewModel.spatialController::adjustWindowScale,
                            modifier = Modifier.align(Alignment.BottomStart),
                        )
                        VrCornerResizeHandle(
                            isRight = true,
                            onScaleDelta = viewModel.spatialController::adjustWindowScale,
                            modifier = Modifier.align(Alignment.BottomEnd),
                        )
                    }

                    // Live Chrome Web Store one-tap install banner over WebView
                    val detectedCwsId = remember(activeTab.url) {
                        viewModel.detectChromeWebStoreId(activeTab.url)
                    }
                    ChromeWebStoreInstallBanner(
                        detectedExtensionId = if (!isInternal) detectedCwsId else null,
                        isAlreadyInstalled = detectedCwsId != null && extensions.any { it.id == detectedCwsId },
                        isInstalling = uiState.crxInstall.isInstalling,
                        onInstallClick = viewModel::installFromChromeWebStore,
                        onManageClick = { viewModel.openInternalPage(InternalUrls.EXTENSIONS) },
                        modifier = Modifier.align(Alignment.TopCenter),
                    )

                    // Optional VR Hand-Tracking Scroll Paddle
                    androidx.compose.animation.AnimatedVisibility(
                        visible = settings.vrHandScrollControls && !isInternal,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp),
                    ) {
                        FloatingVrScrollControls(
                            onTop = viewModel::scrollActiveTop,
                            onUp = viewModel::scrollActiveUp,
                            onDown = viewModel::scrollActiveDown,
                            onBottom = viewModel::scrollActiveBottom,
                        )
                    }

                    // VR Comfort Side Panel
                    VrComfortSidePanel(
                        visible = uiState.isVrControlPanelOpen,
                        settings = settings,
                        currentZoom = activeTab.zoomPercent,
                        onDismiss = { viewModel.toggleVrControlPanel(false) },
                        onToggleTheater = viewModel::setVrTheaterMode,
                        onToggleGlow = viewModel::setVrCurvedGlow,
                        onToggleHandScroll = viewModel::setVrHandScrollControls,
                        onSelectUiScale = viewModel::setUiScale,
                        onAdjustZoom = viewModel::adjustZoom,
                        onResetZoom = viewModel::resetZoom,
                        onSelectUserAgent = viewModel::updateUserAgent,
                        onToggleForceDark = viewModel::setForceWebDarkMode,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }

                // Bottom DevTools Drawer
                DevToolsDrawer(
                    visible = uiState.isDevToolsOpen,
                    logs = uiState.consoleLogs,
                    domSnapshot = uiState.domSnapshotJson,
                    onRefreshDom = viewModel::refreshDomSnapshot,
                    onRunCommand = viewModel::runConsoleCommand,
                    onClearLogs = viewModel::clearConsole,
                    onClose = { viewModel.toggleDevTools(false) },
                )
            }

            // Chrome Web Store CRX installation & compatibility report dialog
            CrxInstallStatusDialog(
                state = uiState.crxInstall,
                onDismiss = viewModel::dismissCrxInstallDialog,
                onOpenExtensions = { viewModel.openInternalPage(InternalUrls.EXTENSIONS) },
            )

            // Floating Toast / Snackbar feedback
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp),
            ) { data ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    tonalElevation = 8.dp,
                    modifier = Modifier.border(
                        1.dp,
                        MaterialTheme.colorScheme.outline.copy(alpha = 0.6f),
                        RoundedCornerShape(14.dp),
                    ),
                ) {
                    Text(
                        text = data.visuals.message,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                    )
                }
            }
        }

        // Meta Quest Horizon-style Floating Spatial Control Dock below the 3D window
        if (spatialState.spatialModeEnabled) {
            VrHorizonFloatingDock(
                spatialState = spatialState,
                onSelectMode = { mode ->
                    viewModel.spatialController.setGestureMode(mode)
                    val tip = when (mode) {
                        HandGestureMode.POINTER -> "Chế độ Click: chạm/chụm tay để chọn liên kết."
                        HandGestureMode.SCROLL -> "Chế độ Cuộn: kéo dọc màn hình để cuộn trang mượt."
                        HandGestureMode.RESIZE_3D -> "Chế độ 3D: chụm 2 ngón/2 tay để phóng to, kéo để xoay."
                    }
                    viewModel.showToast(tip)
                },
                onScaleDelta = viewModel.spatialController::adjustWindowScale,
                onReset3D = {
                    parallaxSensor.recenter()
                    viewModel.spatialController.resetSpatialWindow()
                },
                onToggleDwell = {
                    val next = !spatialState.dwellClickEnabled
                    viewModel.spatialController.setDwellClickEnabled(next)
                    viewModel.showToast(if (next) "Đã bật Tự động Click khi giữ tâm 1 giây." else "Đã tắt Tự động Click.")
                },
                onOpenGuide = { viewModel.spatialController.toggleGestureGuide(true) },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 8.dp),
            )
        }

        // Animated Hand-Tracking Reticle Cursor Layer
        VrHandReticleOverlay(spatialState = spatialState)

        // Interactive Hand Tracking Guide & Calibration Dialog
        if (spatialState.isGestureGuideOpen) {
            VrGestureGuideDialog(
                spatialState = spatialState,
                onToggleSpatialMode = viewModel.spatialController::setSpatialMode,
                onToggleHandTracking = viewModel.spatialController::setHandTrackingEnabled,
                onToggleDwellClick = viewModel.spatialController::setDwellClickEnabled,
                onToggleGyroParallax = viewModel.spatialController::setGyroParallaxEnabled,
                onReset3D = {
                    parallaxSensor.recenter()
                    viewModel.spatialController.resetSpatialWindow()
                },
                onSandboxScaleDelta = viewModel.spatialController::adjustWindowScale,
                onDismiss = { viewModel.spatialController.toggleGestureGuide(false) },
            )
        }
    }
}
