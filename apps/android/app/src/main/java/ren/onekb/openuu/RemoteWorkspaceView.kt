package ren.onekb.openuu

import android.content.Context
import android.content.res.Configuration
import android.graphics.SurfaceTexture
import android.os.Build
import android.os.SystemClock
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.InputDevice
import android.view.KeyEvent
import android.view.Surface
import android.view.TextureView
import android.view.inputmethod.BaseInputConnection
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.InputMethodManager
import android.widget.EditText
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DesktopMac
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.KeyboardHide
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.PanToolAlt
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.isPrimaryPressed
import androidx.compose.ui.input.pointer.isSecondaryPressed
import androidx.compose.ui.input.pointer.isTertiaryPressed
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val MOUSE_MOVE = 0
private const val MOUSE_DOWN = 1
private const val MOUSE_UP = 2
private const val MOUSE_DRAG = 3
private const val BUTTON_LEFT = 0
private const val BUTTON_RIGHT = 1
private const val BUTTON_MIDDLE = 2
private const val MIN_ZOOM = 1f
private const val MAX_ZOOM = 5f

private val WsBg = Color(0xFF09090B)
private val WsBarBg = Color(0xFF111114)
private val WsCardBg = Color(0xFF121215)
private val WsElevatedBg = Color(0xFF1A1A20)
private val WsActiveTabBg = Color(0xFF1E1E24)
private val WsKeycapBg = Color(0xFF222228)
private val WsBorder = Color(0xFF27272E)
private val WsDivider = Color(0xFF232329)
private val WsPopoverBorder = Color(0xFF3F3F46)
private val WsTextPrimary = Color(0xFFF4F4F6)
private val WsTextMuted = Color(0xFF8E8E98)
private val WsOnline = Color(0xFF30D158)
private val WsWarn = Color(0xFFFF9F0A)
private val WsDanger = Color(0xFFFF453A)

private enum class GestureSubMode {
    PENDING_SINGLE, SNUG_SINGLE_SCROLL, REMOTE_DRAG, VIEWPORT_PAN, TRACKPAD_MOVE,
    TWO_FINGER_PENDING, TWO_FINGER_PINCH, TWO_FINGER_SCROLL,
    THREE_FINGER, CONSUMED_WAIT_UP
}

private data class GestureVisualState(
    val persistentBadge: String? = null,
    val isDragging: Boolean = false,
    val isLongPressArmed: Boolean = false,
    val directTouchRingPos: Offset? = null
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemoteWorkspaceView(
    viewModel: OpenUUViewModel,
    isImmersiveFullscreen: Boolean = false,
    isLandscape: Boolean = false,
    onPickFile: () -> Unit,
    onOpenGlobalSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val connectionPhase by viewModel.connectionPhase.collectAsState()
    val isReconnectingInWorkspace by viewModel.isReconnectingInWorkspace.collectAsState()
    val reconnectErrorText by viewModel.reconnectErrorText.collectAsState()
    val reconnectAuthRejected by viewModel.reconnectAuthRejected.collectAsState()
    val reconnectingHostTitle by viewModel.reconnectingHostTitle.collectAsState()
    val connectingStartedElapsedMs by viewModel.connectingStartedElapsedMs.collectAsState()
    val statusMessage by viewModel.statusMessage.collectAsState()
    val linkBadge by viewModel.linkBadge.collectAsState()
    val linkRttMs by viewModel.linkRttMs.collectAsState()
    val remoteApps by viewModel.remoteApps.collectAsState()
    val appIcons by viewModel.appIcons.collectAsState()
    val normalWindows by viewModel.normalWindows.collectAsState()
    val activePopovers by viewModel.activePopovers.collectAsState()
    val popoverReadyIds by viewModel.popoverReadyIds.collectAsState()
    val selectedWindowId by viewModel.selectedWindowId.collectAsState()
    val windowSwitchNotice by viewModel.windowSwitchNotice.collectAsState()
    val proactiveTabRevealTick by viewModel.proactiveTabRevealTick.collectAsState()
    val pinLandscapeTabBar by viewModel.pinLandscapeTabBar.collectAsState()
    val showAppLauncher by viewModel.showAppLauncher.collectAsState()
    val showDebugHud by viewModel.showDebugHud.collectAsState()
    val remoteAudioEnabled by viewModel.remoteAudioEnabled.collectAsState()
    val muteHostAudio by viewModel.muteHostAudio.collectAsState()
    val touchMode by viewModel.touchMode.collectAsState()
    val windowLayoutMode by viewModel.windowLayoutMode.collectAsState()
    val windowDensityPercent by viewModel.windowDensityPercent.collectAsState()
    val layoutExcludedBundleIds by viewModel.layoutExcludedBundleIds.collectAsState()
    val remotePeerOs by viewModel.remotePeerOs.collectAsState()
    val densityPreset by viewModel.densityPreset.collectAsState()
    val appLibraryTab by viewModel.appLibraryTab.collectAsState()
    val pinnedAppBundleIds by viewModel.pinnedAppBundleIds.collectAsState()
    val currentFontZoomOffset by viewModel.currentFontZoomOffset.collectAsState()
    val videoFitMode by viewModel.videoFitMode.collectAsState()
    val streamQualityPreset by viewModel.streamQualityPreset.collectAsState()
    val manualFullscreen by viewModel.manualFullscreen.collectAsState()
    val cursorPos by viewModel.cursorPos.collectAsState()
    val cursorKind by viewModel.cursorKind.collectAsState()
    val cursorUpdateSeq by viewModel.cursorUpdateSeq.collectAsState()
    val autoImeOnIBeam by viewModel.autoImeOnIBeam.collectAsState()
    val stickyModifiers by viewModel.stickyModifiers.collectAsState()
    val lockedModifiers by viewModel.lockedModifiers.collectAsState()
    val hasShortcutModifiersActive =
        (stickyModifiers and (MacModifiers.COMMAND or MacModifiers.CONTROL or MacModifiers.OPTION)) != 0
    val videoTelemetry by viewModel.videoTelemetry.collectAsState()

    val hostName = (connectionPhase as? ConnectionPhase.Connected)?.hostName ?: "Mac"
    var showAuxKeyPanel by remember { mutableStateOf(false) }
    var auxOverlayHeightPx by remember { mutableStateOf(0) }
    var lastTapFocusNormY by remember(selectedWindowId) { mutableStateOf<Float?>(null) }
    var pendingAutoImeTapAtMs by remember(selectedWindowId) { mutableLongStateOf(0L) }
    var pendingAutoImeTapPreKind by remember(selectedWindowId) { mutableStateOf("arrow") }
    var pendingAutoImeTapSeq by remember(selectedWindowId) { mutableLongStateOf(0L) }
    var pendingAutoImeConfirmSeq by remember(selectedWindowId) { mutableLongStateOf(0L) }
    var imeSoftKeyboardRequested by remember { mutableStateOf(false) }
    var imeRequestSeq by remember { mutableLongStateOf(0L) }
    var hardwareFocusRequestSeq by remember { mutableLongStateOf(0L) }
    var imeComposingPreview by remember { mutableStateOf("") }
    var showSessionSheet by remember { mutableStateOf(false) }
    var showGestureGuide by remember { mutableStateOf(false) }
    var showLastWindowCloseSheet by remember { mutableStateOf(false) }
    var viewportLogicalSize by remember { mutableStateOf(Size(960f, 640f)) }

    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val hasHardwareKeyboard = configuration.keyboard != Configuration.KEYBOARD_NOKEYS &&
        configuration.hardKeyboardHidden != Configuration.HARDKEYBOARDHIDDEN_YES
    val isModalOverlayOpen = showSessionSheet ||
        showGestureGuide ||
        showLastWindowCloseSheet ||
        (showAppLauncher && selectedWindowId != 0)
    val hardwareCaptureActive = hasHardwareKeyboard && selectedWindowId != 0 && !isModalOverlayOpen
    val rawImeBottomPx = WindowInsets.ime.getBottom(density)
    val rawNavBottomPx = WindowInsets.navigationBars.getBottom(density)
    val isSystemImeVisible = rawImeBottomPx > 0
    val isSoftImeActive = imeSoftKeyboardRequested || (!hasHardwareKeyboard && isSystemImeVisible)
    val isKeyboardUiActive = showAuxKeyPanel || isSoftImeActive
    var sawImeVisibleForRequest by remember { mutableStateOf(false) }
    LaunchedEffect(isSystemImeVisible, imeRequestSeq) {
        if (isSystemImeVisible) {
            sawImeVisibleForRequest = true
        } else if (sawImeVisibleForRequest && imeSoftKeyboardRequested) {
            // User dismissed system IME via system Back or keyboard's hide chevron:
            // keep any open auxiliary shortcut panel untouched.
            sawImeVisibleForRequest = false
            imeSoftKeyboardRequested = false
            imeComposingPreview = ""
        }
    }
    LaunchedEffect(selectedWindowId) {
        if (selectedWindowId == 0) {
            showAuxKeyPanel = false
            auxOverlayHeightPx = 0
            imeSoftKeyboardRequested = false
            sawImeVisibleForRequest = false
            imeComposingPreview = ""
            pendingAutoImeTapAtMs = 0L
            pendingAutoImeConfirmSeq = 0L
        }
    }

    val openDirectIme: () -> Unit = {
        if (!(isSystemImeVisible && imeSoftKeyboardRequested)) {
            sawImeVisibleForRequest = false
            imeSoftKeyboardRequested = true
            imeRequestSeq++
        }
    }
    val closeAllKeyboardOverlays: () -> Unit = {
        imeSoftKeyboardRequested = false
        sawImeVisibleForRequest = false
        imeComposingPreview = ""
        showAuxKeyPanel = false
        auxOverlayHeightPx = 0
    }
    val toggleKeyboardDockAndIme: () -> Unit = {
        if (!isKeyboardUiActive) {
            if (hasHardwareKeyboard) {
                showAuxKeyPanel = true
            } else {
                openDirectIme()
            }
        } else {
            closeAllKeyboardOverlays()
        }
    }
    val toggleSystemImeOnly: () -> Unit = {
        if (isSystemImeVisible || imeSoftKeyboardRequested) {
            imeSoftKeyboardRequested = false
            sawImeVisibleForRequest = false
            imeComposingPreview = ""
        } else {
            openDirectIme()
        }
    }

    // Auto-open system IME directly when a single tap lands on a remote text input (I-beam cursor)
    LaunchedEffect(cursorUpdateSeq) {
        if (cursorUpdateSeq > 0L) {
            // Cancel any pending 75ms I-beam confirmation immediately if a non-text cursor update arrives.
            if (pendingAutoImeConfirmSeq > 0L && !isRemoteTextInputCursor(cursorKind)) {
                pendingAutoImeConfirmSeq = 0L
            }
            if (pendingAutoImeTapAtMs > 0L) {
                val elapsed = System.currentTimeMillis() - pendingAutoImeTapAtMs
                if (!autoImeOnIBeam || hasHardwareKeyboard || selectedWindowId == 0 || isModalOverlayOpen || remotePeerOs == "android") {
                    pendingAutoImeTapAtMs = 0L
                    pendingAutoImeConfirmSeq = 0L
                    return@LaunchedEffect
                }
                when (evaluateAutoImeCursorReceipt(cursorKind, elapsed)) {
                    "OPEN" -> {
                        pendingAutoImeTapAtMs = 0L
                        pendingAutoImeConfirmSeq++
                    }
                    "CANCEL" -> {
                        pendingAutoImeTapAtMs = 0L
                        pendingAutoImeConfirmSeq = 0L
                    }
                }
            }
        }
    }
    LaunchedEffect(pendingAutoImeConfirmSeq) {
        val seq = pendingAutoImeConfirmSeq
        if (seq > 0L) {
            delay(75L)
            if (pendingAutoImeConfirmSeq == seq &&
                isRemoteTextInputCursor(cursorKind) &&
                autoImeOnIBeam &&
                !hasHardwareKeyboard &&
                selectedWindowId != 0 &&
                !isModalOverlayOpen &&
                remotePeerOs != "android"
            ) {
                pendingAutoImeConfirmSeq = 0L
                openDirectIme()
            } else if (pendingAutoImeConfirmSeq == seq) {
                pendingAutoImeConfirmSeq = 0L
            }
        }
    }
    LaunchedEffect(pendingAutoImeTapSeq) {
        if (pendingAutoImeTapSeq > 0L && pendingAutoImeTapAtMs > 0L && isRemoteTextInputCursor(pendingAutoImeTapPreKind)) {
            val baselineSeq = cursorUpdateSeq
            val waitMs = (linkRttMs.coerceIn(15, 160) + 105).toLong()
            delay(waitMs)
            // Fallback for older Hosts that omit duplicate CursorUpdate("ibeam") when cursorKind didn't change
            if (pendingAutoImeTapAtMs > 0L &&
                cursorUpdateSeq == baselineSeq &&
                isRemoteTextInputCursor(cursorKind) &&
                autoImeOnIBeam &&
                !hasHardwareKeyboard &&
                selectedWindowId != 0 &&
                !isModalOverlayOpen &&
                remotePeerOs != "android"
            ) {
                pendingAutoImeTapAtMs = 0L
                openDirectIme()
            }
        }
    }

    var zoom by remember(selectedWindowId) { mutableFloatStateOf(1f) }
    var pan by remember(selectedWindowId) { mutableStateOf(Offset.Zero) }

    // Proactive 4s reveal of WindowTabStrip in immersive/landscape mode on new window opened
    var tabStripAutoRevealed by remember { mutableStateOf(false) }
    var manualTabStripRevealed by remember(isImmersiveFullscreen) { mutableStateOf(false) }
    LaunchedEffect(proactiveTabRevealTick) {
        if (proactiveTabRevealTick > 0L && isImmersiveFullscreen) {
            tabStripAutoRevealed = true
            delay(4000L)
            tabStripAutoRevealed = false
        }
    }

    var transientToast by remember { mutableStateOf<String?>(null) }
    var transientToastSeq by remember { mutableLongStateOf(0L) }
    fun showGestureToast(msg: String) {
        transientToast = msg
        transientToastSeq++
    }
    LaunchedEffect(transientToastSeq) {
        if (transientToast != null) {
            delay(1300L)
            transientToast = null
        }
    }

    val rttPillText = when {
        linkRttMs > 0 -> "${linkRttMs}ms"
        linkBadge.isNotBlank() -> linkBadge.substringBefore(" ")
        else -> tr("online.short")
    }

    val handleCloseTab: (Int) -> Unit = { winId ->
        if (normalWindows.size >= 2) {
            viewModel.closeRemoteWindowTab(winId)
        } else {
            showLastWindowCloseSheet = true
        }
    }

    val toggleTouch: () -> Unit = {
        val next = viewModel.cycleUserTouchMode()
        showGestureToast(L10n.t("ws.toast_mode", next.label))
    }

    val dockTabStrip = !isImmersiveFullscreen || pinLandscapeTabBar
    val overlayTabStripVisible = isImmersiveFullscreen && !pinLandscapeTabBar && (tabStripAutoRevealed || manualTabStripRevealed)
    val isWideWorkspaceBar = LocalConfiguration.current.screenWidthDp >= 600
    val haptic = LocalHapticFeedback.current

    val isFullDesktopActive = selectedWindowId == OpenUUConstants.FULL_DESKTOP_WINDOW_ID
    val activeBundleId = remember(selectedWindowId, remoteApps) {
        when {
            selectedWindowId == 0 -> ""
            selectedWindowId == OpenUUConstants.FULL_DESKTOP_WINDOW_ID -> OpenUUConstants.FULL_DESKTOP_BUNDLE_ID
            else -> remoteApps.firstOrNull { app -> app.windows.any { it.windowId == selectedWindowId } }?.bundleId.orEmpty()
        }
    }
    val activeAppIcon = if (activeBundleId.isNotEmpty()) appIcons[activeBundleId] else null
    val activeWindowTitle = remember(selectedWindowId, normalWindows, remoteApps) {
        when {
            selectedWindowId == 0 -> L10n.t("ws.apps")
            selectedWindowId == OpenUUConstants.FULL_DESKTOP_WINDOW_ID -> L10n.t("ws.full_desktop_title")
            else -> normalWindows.firstOrNull { it.windowId == selectedWindowId }?.displayTitle
                ?: remoteApps.firstOrNull { it.bundleId == activeBundleId }?.name
                ?: L10n.t("ws.current_window")
        }
    }
    val isCurrentAppExcluded = activeBundleId.isNotEmpty() && layoutExcludedBundleIds.contains(activeBundleId)
    val canFitWindowLayout = remotePeerOs != "android" && selectedWindowId != 0 && !isFullDesktopActive
    val effectiveAdaptiveLayout = remotePeerOs != "android" && !isFullDesktopActive &&
        windowLayoutMode == RemoteWindowLayoutMode.SNUG_ADAPTIVE && !isCurrentAppExcluded

    val handleStepBack: () -> Unit = {
        when {
            !connectionPhase.isConnected || isReconnectingInWorkspace -> viewModel.disconnect()
            showGestureGuide -> showGestureGuide = false
            showLastWindowCloseSheet -> showLastWindowCloseSheet = false
            showSessionSheet -> showSessionSheet = false
            showAppLauncher && selectedWindowId != 0 -> viewModel.setShowAppLauncher(false)
            overlayTabStripVisible -> {
                manualTabStripRevealed = false
                tabStripAutoRevealed = false
            }
            selectedWindowId != 0 && (isSystemImeVisible || imeSoftKeyboardRequested) -> {
                imeSoftKeyboardRequested = false
                sawImeVisibleForRequest = false
                imeComposingPreview = ""
            }
            selectedWindowId != 0 && showAuxKeyPanel -> closeAllKeyboardOverlays()
            selectedWindowId != 0 && activePopovers.isNotEmpty() -> {
                viewModel.dismissActivePopoversViaEsc()
                showGestureToast(L10n.t("ws.toast_close_ctx"))
            }
            selectedWindowId != 0 && manualFullscreen -> {
                viewModel.setManualFullscreen(false)
                showGestureToast(L10n.t("ws.toast_exit_fs"))
            }
            selectedWindowId != 0 && zoom > 1.02f -> {
                zoom = 1f
                pan = Offset.Zero
                showGestureToast(L10n.t("ws.toast_reset_zoom"))
            }
            selectedWindowId != 0 && viewModel.canNavigateBackWindow() -> {
                viewModel.navigateBackWindow()
            }
            selectedWindowId != 0 -> {
                viewModel.enterAppLauncherPage()
            }
            else -> {
                viewModel.selectTab(MainTab.CONNECT)
            }
        }
    }

    BackHandler(enabled = true, onBack = handleStepBack)

    val showPortraitBottomDock = selectedWindowId != 0 && dockTabStrip && !isWideWorkspaceBar
    val bottomDockHeightPx = if (showPortraitBottomDock) with(density) { 44.dp.toPx() } else 0f
    val imeOverRootBottomPx = (rawImeBottomPx - if (isImmersiveFullscreen) 0 else rawNavBottomPx).coerceAtLeast(0)
    val effectiveAuxHeightPx = if (showAuxKeyPanel) auxOverlayHeightPx else 0
    val canvasBottomOccludedPx = if (isKeyboardUiActive || isSystemImeVisible) {
        (imeOverRootBottomPx + effectiveAuxHeightPx - bottomDockHeightPx).coerceAtLeast(0f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(if (isImmersiveFullscreen) Color.Black else WsBg)
            .then(if (isImmersiveFullscreen) Modifier else Modifier.statusBarsPadding().navigationBarsPadding())
    ) {
        // Keep RemoteVideoCanvas in the exact same Column slot across orientation/fullscreen changes
        // so TextureView & hardware MediaCodec never re-initialize on rotation!
        Column(modifier = Modifier.fillMaxSize()) {
            if (dockTabStrip) {
                if (isWideWorkspaceBar) {
                    WindowTabStrip(
                        normalWindows = normalWindows,
                        selectedWindowId = selectedWindowId,
                        showAppLauncher = showAppLauncher,
                        touchMode = touchMode,
                        isAdaptiveLayout = effectiveAdaptiveLayout,
                        canFitLayout = canFitWindowLayout,
                        showKeyboardDock = isKeyboardUiActive,
                        rttText = rttPillText,
                        onStepBack = handleStepBack,
                        onOpenApps = {
                            if (selectedWindowId == 0) {
                                viewModel.refreshRemoteApps()
                            } else {
                                viewModel.setShowAppLauncher(!showAppLauncher)
                            }
                        },
                        onSelectWindow = { viewModel.selectRemoteWindow(it) },
                        onCloseWindow = handleCloseTab,
                        onToggleTouchMode = toggleTouch,
                        onToggleLayoutMode = { viewModel.toggleWindowLayoutMode() },
                        onToggleKeyboard = toggleKeyboardDockAndIme,
                        onOpenSessionMenu = { showSessionSheet = true }
                    )
                } else {
                    MobilePortraitTopNavBar(
                        activeTitle = activeWindowTitle,
                        activeIcon = activeAppIcon,
                        isFullDesktop = isFullDesktopActive,
                        windowCount = normalWindows.size,
                        selectedWindowId = selectedWindowId,
                        showAppLauncher = showAppLauncher,
                        rttText = rttPillText,
                        linkRttMs = linkRttMs,
                        onStepBack = handleStepBack,
                        onOpenSwitcher = {
                            if (selectedWindowId == 0) {
                                viewModel.refreshRemoteApps()
                            } else {
                                viewModel.setShowAppLauncher(!showAppLauncher)
                            }
                        },
                        onSwipeCycleWindow = { step ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.cycleActiveWindow(step)
                        },
                        onOpenSessionMenu = { showSessionSheet = true }
                    )
                }
            }

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val canvasWidthDp = maxWidth.value
                val canvasHeightDp = maxHeight.value
                val isTabletDevice = min(canvasWidthDp, canvasHeightDp) >= 580f
                val kbOpen = isKeyboardUiActive
                LaunchedEffect(canvasWidthDp, canvasHeightDp, density.density, kbOpen) {
                    viewModel.reportCanvasViewport(
                        widthDp = canvasWidthDp,
                        heightDp = canvasHeightDp,
                        densityScale = density.density,
                        isTablet = isTabletDevice,
                        isKeyboardOpen = kbOpen
                    )
                }

                if (selectedWindowId == 0) {
                    RemoteAppLauncherGrid(
                        apps = remoteApps,
                        appIcons = appIcons,
                        selectedWindowId = selectedWindowId,
                        isRemoteAndroidHost = remotePeerOs == "android",
                        appLibraryTab = appLibraryTab,
                        pinnedBundleIds = pinnedAppBundleIds,
                        onSelectTab = { viewModel.setAppLibraryTab(it) },
                        onRequestInstalledApps = { viewModel.requestAllInstalledAppsIfNeeded() },
                        onRefreshApps = { wantAll -> viewModel.refreshRemoteApps(includeInstalled = wantAll) },
                        onOpenFullDesktop = { viewModel.openFullDesktop() },
                        onOpenApp = { app, winId -> viewModel.openRemoteApp(app.bundleId, app.name, winId) },
                        onTogglePin = { viewModel.togglePinApp(it) },
                        onAppAction = { action, app, winId ->
                            viewModel.performRemoteAppAction(action, app.bundleId, app.pid, winId)
                        }
                    )
                } else {
                    RemoteVideoCanvas(
                        viewModel = viewModel,
                        activeWindowId = selectedWindowId,
                        activePopovers = activePopovers,
                        popoverReadyIds = popoverReadyIds,
                        touchMode = touchMode,
                        videoFitMode = videoFitMode,
                        zoom = zoom,
                        pan = pan,
                        onZoomPanChanged = { z, p -> zoom = z; pan = p },
                        cursorPos = cursorPos,
                        cursorKind = cursorKind,
                        telemetry = videoTelemetry,
                        linkBadge = linkBadge,
                        showDebugHud = showDebugHud,
                        transientToast = transientToast,
                        onTransientToast = ::showGestureToast,
                        onThreeFingerTap = {
                            toggleKeyboardDockAndIme()
                            showGestureToast(if (isKeyboardUiActive) L10n.t("ws.toast_kbd_open") else L10n.t("ws.toast_kbd_close"))
                        },
                        onThreeFingerVerticalSwipe = {
                            if (isImmersiveFullscreen && !pinLandscapeTabBar) {
                                manualTabStripRevealed = !manualTabStripRevealed
                                showGestureToast(if (manualTabStripRevealed) L10n.t("ws.toast_tab_open") else L10n.t("ws.toast_tab_close"))
                            } else {
                                viewModel.toggleManualFullscreen()
                                showGestureToast(L10n.t("ws.toast_toggle_fs"))
                            }
                        },
                        onViewportLogicalSizeChanged = { viewportLogicalSize = it },
                        onHardwareFocusRequested = {
                            if (hardwareCaptureActive) hardwareFocusRequestSeq++
                        },
                        imeBottomOccludedPx = canvasBottomOccludedPx,
                        focusTargetNormY = lastTapFocusNormY ?: cursorPos.y,
                        onSingleLeftTap = { tappedNorm ->
                            lastTapFocusNormY = tappedNorm.y.coerceIn(0f, 1f)
                            if (hardwareCaptureActive) {
                                hardwareFocusRequestSeq++
                            }
                            if (autoImeOnIBeam && !hasHardwareKeyboard && remotePeerOs != "android") {
                                pendingAutoImeConfirmSeq = 0L
                                pendingAutoImeTapAtMs = System.currentTimeMillis()
                                pendingAutoImeTapPreKind = cursorKind
                                pendingAutoImeTapSeq++
                            }
                        },
                        onCancelPendingTap = {
                            pendingAutoImeTapAtMs = 0L
                            pendingAutoImeConfirmSeq = 0L
                        }
                    )
                }

                if (selectedWindowId != 0) {
                    DirectRemoteImeHost(
                        imeRequested = imeSoftKeyboardRequested,
                        imeRequestSeq = imeRequestSeq,
                        hardwareCaptureActive = hardwareCaptureActive,
                        hardwareFocusRequestSeq = hardwareFocusRequestSeq,
                        isMacHost = isRemoteMacHost(remotePeerOs),
                        hasShortcutModifiersActive = hasShortcutModifiersActive,
                        onCommitText = { text -> viewModel.handleDirectImeInput(text) },
                        onBackspace = { isRepeat -> viewModel.sendKeyTap(MacKeyCodes.DELETE, null, isRepeat) },
                        onKeyTap = { keyCode, isRepeat -> viewModel.sendKeyTap(keyCode, null, isRepeat) },
                        onShortcutTap = { keyCode, mods -> viewModel.sendKeyTap(keyCode, mods, false) },
                        onKeyEvent = { keyCode, isDown, isRepeat, mods ->
                            viewModel.sendKeyEvent(keyCode, isDown, isRepeat, mods)
                        },
                        onComposingPreviewChanged = { imeComposingPreview = it },
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .size(1.dp)
                            .graphicsLayer { alpha = 0.01f }
                    )
                }

                RouteOptimizationBadge(
                    viewModel,
                    Modifier.align(Alignment.BottomStart)
                        .displayCutoutPadding()
                        .navigationBarsPadding()
                        .padding(12.dp)
                )
            }

            if (showPortraitBottomDock) {
                MobileBottomInputDock(
                    touchMode = touchMode,
                    isAdaptiveLayout = effectiveAdaptiveLayout,
                    canFitLayout = canFitWindowLayout,
                    showKeyboardDock = isKeyboardUiActive,
                    onToggleTouchMode = toggleTouch,
                    onToggleLayoutMode = { viewModel.toggleWindowLayoutMode() },
                    onToggleKeyboard = toggleKeyboardDockAndIme,
                    onRightClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        viewModel.triggerRightClickAtFocus()
                    },
                    onOpenSessionMenu = { showSessionSheet = true }
                )
            }
        }

        // Fullscreen Auto-Revealed / Manual Overlay Bar
        AnimatedVisibility(
            visible = overlayTabStripVisible,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (isWideWorkspaceBar) {
                    WindowTabStrip(
                        normalWindows = normalWindows,
                        selectedWindowId = selectedWindowId,
                        showAppLauncher = showAppLauncher,
                        touchMode = touchMode,
                        isAdaptiveLayout = effectiveAdaptiveLayout,
                        canFitLayout = canFitWindowLayout,
                        showKeyboardDock = isKeyboardUiActive,
                        rttText = rttPillText,
                        showCollapseBtn = true,
                        onCollapse = {
                            manualTabStripRevealed = false
                            tabStripAutoRevealed = false
                        },
                        onStepBack = {
                            manualTabStripRevealed = false
                            tabStripAutoRevealed = false
                            if (selectedWindowId != 0 && viewModel.canNavigateBackWindow()) {
                                viewModel.navigateBackWindow()
                            } else if (selectedWindowId != 0) {
                                viewModel.enterAppLauncherPage()
                            } else {
                                viewModel.selectTab(MainTab.CONNECT)
                            }
                        },
                        onOpenApps = {
                            manualTabStripRevealed = false
                            viewModel.setShowAppLauncher(true)
                        },
                        onSelectWindow = { viewModel.selectRemoteWindow(it) },
                        onCloseWindow = handleCloseTab,
                        onToggleTouchMode = toggleTouch,
                        onToggleLayoutMode = { viewModel.toggleWindowLayoutMode() },
                        onToggleKeyboard = {
                            manualTabStripRevealed = false
                            tabStripAutoRevealed = false
                            toggleKeyboardDockAndIme()
                        },
                        onOpenSessionMenu = {
                            manualTabStripRevealed = false
                            showSessionSheet = true
                        }
                    )
                } else {
                    MobilePortraitTopNavBar(
                        activeTitle = activeWindowTitle,
                        activeIcon = activeAppIcon,
                        isFullDesktop = isFullDesktopActive,
                        windowCount = normalWindows.size,
                        selectedWindowId = selectedWindowId,
                        showAppLauncher = showAppLauncher,
                        rttText = rttPillText,
                        linkRttMs = linkRttMs,
                        showCollapseBtn = true,
                        onCollapse = {
                            manualTabStripRevealed = false
                            tabStripAutoRevealed = false
                        },
                        onStepBack = {
                            manualTabStripRevealed = false
                            tabStripAutoRevealed = false
                            if (selectedWindowId != 0 && viewModel.canNavigateBackWindow()) {
                                viewModel.navigateBackWindow()
                            } else if (selectedWindowId != 0) {
                                viewModel.enterAppLauncherPage()
                            } else {
                                viewModel.selectTab(MainTab.CONNECT)
                            }
                        },
                        onOpenSwitcher = {
                            manualTabStripRevealed = false
                            viewModel.setShowAppLauncher(true)
                        },
                        onSwipeCycleWindow = { step ->
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            viewModel.cycleActiveWindow(step)
                        },
                        onOpenSessionMenu = {
                            manualTabStripRevealed = false
                            showSessionSheet = true
                        }
                    )
                    if (selectedWindowId != 0) {
                        MobileBottomInputDock(
                            touchMode = touchMode,
                            isAdaptiveLayout = effectiveAdaptiveLayout,
                            canFitLayout = canFitWindowLayout,
                            showKeyboardDock = isKeyboardUiActive,
                            onToggleTouchMode = toggleTouch,
                            onToggleLayoutMode = { viewModel.toggleWindowLayoutMode() },
                            onToggleKeyboard = {
                                manualTabStripRevealed = false
                                tabStripAutoRevealed = false
                                toggleKeyboardDockAndIme()
                            },
                            onRightClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.triggerRightClickAtFocus()
                            },
                            onOpenSessionMenu = {
                                manualTabStripRevealed = false
                                showSessionSheet = true
                            }
                        )
                    }
                }
            }
        }

        // Minimal Collapsed Fullscreen Edge Pill (Top-End)
        if (isImmersiveFullscreen && !pinLandscapeTabBar && !overlayTabStripVisible) {
            Surface(
                color = Color(0xCC16161A),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 8.dp, end = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.height(28.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .clickable { manualTabStripRevealed = true }
                            .padding(start = 10.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(WsOnline))
                        Text(
                            text = tr("ws.win_count", normalWindows.size),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = WsTextPrimary
                        )
                    }
                    Box(Modifier.width(0.5.dp).height(14.dp).background(WsBorder))
                    Text(
                        text = tr("ws.menu"),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = WsTextMuted,
                        modifier = Modifier
                            .clickable { showSessionSheet = true }
                            .padding(start = 8.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                    )
                }
            }
        }

        // Auto-Jump Top Notice Toast Pill when a new Mac window opens
        AnimatedVisibility(
            visible = windowSwitchNotice != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = if (dockTabStrip || overlayTabStripVisible) 44.dp else 10.dp)
        ) {
            windowSwitchNotice?.let { notice ->
                Surface(
                    color = Color(0xE616161A),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.5.dp, WsPopoverBorder),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(WsOnline))
                        Text(
                            text = notice,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = WsTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Decoupled Virtual Shortcut Overlay & Compact Bottom-Right Shortcuts Trigger (hovers above system IME without squashing video)
        val showCornerShortcutPill = selectedWindowId != 0 && !showAuxKeyPanel && (isSoftImeActive || isSystemImeVisible)
        val showFloatingSection = selectedWindowId != 0 && (showAuxKeyPanel || showCornerShortcutPill)
        val extraBottomClearance = if (!isSystemImeVisible && !imeSoftKeyboardRequested && showPortraitBottomDock) 48.dp else 6.dp
        AnimatedVisibility(
            visible = showFloatingSection,
            enter = slideInVertically { it / 2 } + fadeIn(tween(140)),
            exit = slideOutVertically { it / 2 } + fadeOut(tween(120)),
            modifier = Modifier
                .align(if (showAuxKeyPanel) Alignment.BottomCenter else Alignment.BottomEnd)
                .then(if (isImmersiveFullscreen) Modifier.navigationBarsPadding() else Modifier)
                .imePadding()
        ) {
            if (showAuxKeyPanel) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 640.dp)
                        .padding(start = 8.dp, end = 8.dp, bottom = extraBottomClearance)
                        .onSizeChanged { sz ->
                            auxOverlayHeightPx = sz.height
                        }
                ) {
                    Surface(
                        color = Color(0xF0141419),
                        shape = RoundedCornerShape(13.dp),
                        border = BorderStroke(0.75.dp, WsPopoverBorder),
                        shadowElevation = 10.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        MacKeyboardAndImeDock(
                            isImeActive = isSystemImeVisible || imeSoftKeyboardRequested,
                            composingPreview = imeComposingPreview,
                            stickyModifiers = stickyModifiers,
                            lockedModifiers = lockedModifiers,
                            onBeginModifierHold = { viewModel.beginModifierHold(it) },
                            onEndModifierHold = { viewModel.endModifierHold(it) },
                            onClearStickyModifiers = { viewModel.clearStickyModifiersIfNeeded() },
                            onSendKeyTap = { code, mods, isRepeat, preserveSticky ->
                                viewModel.sendKeyTap(code, mods, isRepeat, preserveSticky)
                            },
                            onToggleIme = toggleSystemImeOnly,
                            onCloseDock = {
                                viewModel.releaseAllModifiers()
                                showAuxKeyPanel = false
                                auxOverlayHeightPx = 0
                            }
                        )
                    }
                }
            } else if (showCornerShortcutPill) {
                FloatingShortcutTriggerPill(
                    onExpandShortcuts = { showAuxKeyPanel = true },
                    onDismissIme = {
                        imeSoftKeyboardRequested = false
                        sawImeVisibleForRequest = false
                        imeComposingPreview = ""
                    },
                    modifier = Modifier.padding(end = 10.dp, bottom = extraBottomClearance)
                )
            }
        }

        // Auto-Reconnect Loading Overlay (keeps user in remote workspace instead of jumping home)
        AnimatedVisibility(
            visible = !connectionPhase.isConnected || isReconnectingInWorkspace,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.fillMaxSize()
        ) {
            RemoteReconnectLoadingOverlay(
                hostTitle = reconnectingHostTitle,
                statusMessage = statusMessage,
                errorText = reconnectErrorText,
                isAuthRejected = reconnectAuthRejected,
                startedAtElapsedMs = connectingStartedElapsedMs,
                onRetryNow = { viewModel.retryReconnectNow() },
                onBackHome = { viewModel.disconnect() }
            )
        }
    }

    // Unified Window & App Switcher ModalBottomSheet over live video stream
    if (showAppLauncher && selectedWindowId != 0) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { viewModel.setShowAppLauncher(false) },
            sheetState = sheetState,
            containerColor = WsCardBg,
            contentColor = WsTextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 340.dp, max = 580.dp)
                    .padding(bottom = 16.dp)
            ) {
                if (normalWindows.isNotEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = tr("ws.opened_windows_sec"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WsTextMuted
                            )
                            if (normalWindows.size > 1) {
                                Text(
                                    text = tr("ws.swipe_switch_hint"),
                                    fontSize = 10.5.sp,
                                    color = WsTextMuted
                                )
                            }
                        }
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(normalWindows, key = { it.windowId }) { win ->
                                val active = win.windowId == selectedWindowId
                                Surface(
                                    onClick = {
                                        viewModel.selectRemoteWindow(win.windowId)
                                        viewModel.setShowAppLauncher(false)
                                    },
                                    color = if (active) WsActiveTabBg else WsElevatedBg,
                                    shape = RoundedCornerShape(9.dp),
                                    border = BorderStroke(0.5.dp, if (active) WsPopoverBorder else WsBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(
                                            start = 10.dp,
                                            end = if (normalWindows.size >= 2) 6.dp else 10.dp,
                                            top = 7.dp,
                                            bottom = 7.dp
                                        ),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Box(
                                            Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (active) WsOnline else WsTextMuted)
                                        )
                                        Text(
                                            text = win.displayTitle,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                            color = if (active) WsTextPrimary else WsTextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.widthIn(max = 176.dp)
                                        )
                                        if (normalWindows.size >= 2) {
                                            Box(
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(5.dp))
                                                    .clickable { viewModel.closeRemoteWindowTab(win.windowId) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Close,
                                                    contentDescription = tr("ws.a11y_close_win"),
                                                    tint = WsTextMuted,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    RemoteAppLauncherGrid(
                        apps = remoteApps,
                        appIcons = appIcons,
                        selectedWindowId = selectedWindowId,
                        isRemoteAndroidHost = remotePeerOs == "android",
                        appLibraryTab = appLibraryTab,
                        pinnedBundleIds = pinnedAppBundleIds,
                        onSelectTab = { viewModel.setAppLibraryTab(it) },
                        onRequestInstalledApps = { viewModel.requestAllInstalledAppsIfNeeded() },
                        onRefreshApps = { wantAll -> viewModel.refreshRemoteApps(includeInstalled = wantAll) },
                        onOpenFullDesktop = { viewModel.openFullDesktop() },
                        onOpenApp = { app, winId -> viewModel.openRemoteApp(app.bundleId, app.name, winId) },
                        onTogglePin = { viewModel.togglePinApp(it) },
                        onAppAction = { action, app, winId ->
                            viewModel.performRemoteAppAction(action, app.bundleId, app.pid, winId)
                        }
                    )
                }
            }
        }
    }

    // Session Control Sheet
    if (showSessionSheet) {
        SessionControlSheet(
            hostName = hostName,
            linkBadge = linkBadge,
            touchMode = touchMode,
            windowLayoutMode = windowLayoutMode,
            effectiveAdaptiveLayout = effectiveAdaptiveLayout,
            isFullDesktopActive = isFullDesktopActive,
            activeBundleId = activeBundleId,
            isCurrentAppExcluded = isCurrentAppExcluded,
            windowDensityPercent = windowDensityPercent,
            estimatedLogicalWidthDp = viewModel.estimatedRemoteLogicalWidthDp(),
            isRemoteAndroidHost = remotePeerOs == "android",
            fontZoomOffset = currentFontZoomOffset,
            streamQualityPreset = streamQualityPreset,
            videoTelemetry = videoTelemetry,
            videoFitMode = videoFitMode,
            zoom = zoom,
            pinLandscapeTabBar = pinLandscapeTabBar,
            autoImeOnIBeam = autoImeOnIBeam,
            showDebugHud = showDebugHud,
            remoteAudioEnabled = remoteAudioEnabled,
            muteHostAudio = muteHostAudio,
            isLandscape = isLandscape,
            manualFullscreen = manualFullscreen,
            hasActiveWindow = selectedWindowId != 0,
            onDismiss = { showSessionSheet = false },
            onSelectTouchMode = { mode ->
                viewModel.setTouchMode(mode)
                showGestureToast(L10n.t("ws.toast_mode", mode.label))
            },
            onSelectWindowLayoutMode = { mode ->
                viewModel.setWindowLayoutMode(mode)
            },
            onToggleExcludeCurrentApp = {
                viewModel.toggleExcludeCurrentAppFromAdaptive()
            },
            onSetDensityPercent = { pct ->
                viewModel.setWindowDensityPercent(pct)
            },
            onAdjustDensity = { delta ->
                viewModel.adjustWindowDensity(delta)
            },
            onForceRestoreAllWindows = {
                viewModel.forceRestoreAllHostWindows()
            },
            onFontZoomOut = { viewModel.adjustRemoteFontZoom(-1) },
            onFontZoomReset = { viewModel.resetRemoteFontZoom() },
            onFontZoomIn = { viewModel.adjustRemoteFontZoom(1) },
            onSelectQuality = { preset ->
                viewModel.setStreamQualityPreset(preset)
                showGestureToast(L10n.t("ws.toast_quality", preset.shortLabel))
            },
            onToggleFitMode = {
                viewModel.toggleVideoFitMode()
                if (zoom <= 1.01f) pan = Offset.Zero
            },
            onZoomOut = {
                val next = (zoom - 0.5f).coerceIn(MIN_ZOOM, MAX_ZOOM)
                zoom = next
                if (next <= 1.01f) pan = Offset.Zero
            },
            onZoomReset = { zoom = 1f; pan = Offset.Zero },
            onZoomIn = { zoom = (zoom + 0.5f).coerceIn(MIN_ZOOM, MAX_ZOOM) },
            onToggleRemoteAudio = { viewModel.toggleRemoteAudio() },
            onToggleMuteHostAudio = { viewModel.toggleMuteHostAudio() },
            onToggleAutoImeOnIBeam = { viewModel.toggleAutoImeOnIBeam() },
            onTogglePinLandscape = { viewModel.togglePinLandscapeTabBar() },
            onToggleManualFullscreen = { viewModel.toggleManualFullscreen() },
            onToggleDebugHud = { viewModel.toggleDebugHud() },
            onPickFile = { showSessionSheet = false; onPickFile() },
            onPushClipboard = {
                showSessionSheet = false
                viewModel.pushLocalClipboardToHost(silent = false)
                showGestureToast(L10n.t("ws.toast_clip_pushed"))
            },
            onRefreshKeyframe = {
                showSessionSheet = false
                viewModel.requestKeyframeNow()
                showGestureToast(L10n.t("ws.toast_keyframe"))
            },
            onResizeToViewport = {
                showSessionSheet = false
                val w = viewportLogicalSize.width.coerceIn(480f, 1920f)
                val h = viewportLogicalSize.height.coerceIn(360f, 1440f)
                viewModel.resizeActiveWindow(w, h)
            },
            onOpenGestureGuide = { showSessionSheet = false; showGestureGuide = true },
            onOpenGlobalSettings = { showSessionSheet = false; onOpenGlobalSettings() },
            onBackToHosts = { showSessionSheet = false; viewModel.selectTab(MainTab.CONNECT) },
            onDisconnect = { showSessionSheet = false; viewModel.disconnect() }
        )
    }

    // Unambiguous Last-Window Close Sheet
    if (showLastWindowCloseSheet) {
        val soleWindow = normalWindows.firstOrNull()
        LastWindowCloseSheet(
            windowTitle = soleWindow?.displayTitle ?: tr("ws.current_window"),
            hostName = hostName,
            onDismiss = { showLastWindowCloseSheet = false },
            onCloseRemoteWindow = {
                showLastWindowCloseSheet = false
                val targetId = soleWindow?.windowId ?: selectedWindowId
                if (targetId != 0) viewModel.closeRemoteWindowTab(targetId)
            },
            onSwitchApps = {
                showLastWindowCloseSheet = false
                viewModel.setShowAppLauncher(true)
            },
            onDisconnect = {
                showLastWindowCloseSheet = false
                viewModel.disconnect()
            }
        )
    }

    if (showGestureGuide) {
        GestureGuideDialog(onDismiss = { showGestureGuide = false })
    }
}

@Composable
private fun RouteOptimizationBadge(viewModel: OpenUUViewModel, modifier: Modifier) {
    val notice by viewModel.routeNotice.collectAsState()
    val state = notice ?: return
    val (label, tint) = when (state) {
        RouteNotice.OPTIMIZING -> tr("ws.route_optimizing") to WsTextPrimary
        RouteNotice.SUCCEEDED -> tr("ws.route_success") to WsOnline
        RouteNotice.TIMED_OUT -> tr("ws.route_failed") to Color(0xFFFF736B)
    }
    // Draw only. The user can still send taps and drags through this corner.
    Row(
        modifier = modifier
            .background(Color(0xEB121215), CircleShape)
            .border(0.5.dp, tint.copy(alpha = 0.24f), CircleShape)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (state == RouteNotice.OPTIMIZING) {
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 2.dp,
                color = Color(0xFF80C4FF)
            )
        } else {
            Icon(
                if (state == RouteNotice.SUCCEEDED) Icons.Rounded.CheckCircle else Icons.Rounded.Cancel,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(15.dp)
            )
        }
        Text(
            label,
            color = tint,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MobilePortraitTopNavBar(
    activeTitle: String,
    activeIcon: ImageBitmap?,
    isFullDesktop: Boolean,
    windowCount: Int,
    selectedWindowId: Int,
    showAppLauncher: Boolean,
    rttText: String,
    linkRttMs: Int,
    showCollapseBtn: Boolean = false,
    onCollapse: () -> Unit = {},
    onStepBack: () -> Unit,
    onOpenSwitcher: () -> Unit,
    onSwipeCycleWindow: (Int) -> Unit,
    onOpenSessionMenu: () -> Unit
) {
    val dotColor = when {
        linkRttMs >= 160 -> WsDanger
        linkRttMs >= 80 -> WsWarn
        else -> WsOnline
    }
    val swipeThresholdPx = with(LocalDensity.current) { 34.dp.toPx() }

    Column(modifier = Modifier.fillMaxWidth().background(WsBarBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Surface(
                onClick = onStepBack,
                color = WsElevatedBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, WsBorder)
            ) {
                Box(modifier = Modifier.size(width = 32.dp, height = 30.dp), contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = tr("ws.a11y_step_back"),
                        tint = WsTextPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Full-width Window & App Switcher Capsule (tap to open switcher; swipe horizontally to cycle windows)
            Surface(
                onClick = onOpenSwitcher,
                color = if (showAppLauncher && selectedWindowId != 0) WsActiveTabBg else WsElevatedBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(
                    0.5.dp,
                    if (showAppLauncher && selectedWindowId != 0) WsPopoverBorder else WsBorder
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(30.dp)
                    .pointerInput(windowCount) {
                        if (windowCount <= 1) return@pointerInput
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            var totalDx = 0f
                            var totalDy = 0f
                            var lastPos = down.position
                            while (true) {
                                val event = awaitPointerEvent()
                                val chg = event.changes.firstOrNull { it.id == down.id } ?: break
                                if (!chg.pressed) break
                                totalDx += chg.position.x - lastPos.x
                                totalDy += chg.position.y - lastPos.y
                                lastPos = chg.position
                            }
                            if (abs(totalDx) > swipeThresholdPx && abs(totalDy) < swipeThresholdPx) {
                                onSwipeCycleWindow(if (totalDx < 0f) 1 else -1)
                            }
                        }
                    }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (activeIcon != null) {
                        Image(
                            bitmap = activeIcon,
                            contentDescription = null,
                            modifier = Modifier
                                .size(16.dp)
                                .clip(RoundedCornerShape(3.5.dp))
                        )
                    } else {
                        Icon(
                            imageVector = when {
                                isFullDesktop -> Icons.Rounded.DesktopMac
                                selectedWindowId == 0 -> Icons.Rounded.Apps
                                else -> Icons.Rounded.AspectRatio
                            },
                            contentDescription = null,
                            tint = WsTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    Text(
                        text = activeTitle,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WsTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )

                    if (windowCount > 1 && selectedWindowId != 0) {
                        Surface(
                            color = WsKeycapBg,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = "$windowCount",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = WsTextPrimary,
                                modifier = Modifier.padding(horizontal = 5.5.dp, vertical = 1.dp)
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = WsTextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenSessionMenu,
                color = WsElevatedBg,
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, WsBorder)
            ) {
                Row(
                    modifier = Modifier
                        .height(30.dp)
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.5.dp)
                ) {
                    Box(Modifier.size(6.5.dp).clip(CircleShape).background(dotColor))
                    Text(
                        text = rttText,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 11.sp,
                        color = WsTextPrimary,
                        maxLines = 1
                    )
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = tr("ws.a11y_session_menu"),
                        tint = WsTextMuted,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }

            if (showCollapseBtn) {
                Box(
                    modifier = Modifier
                        .size(width = 26.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable(onClick = onCollapse),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = tr("ws.a11y_collapse_bar"),
                        tint = WsTextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
    }
}

@Composable
private fun MobileBottomInputDock(
    touchMode: TouchMode,
    isAdaptiveLayout: Boolean,
    canFitLayout: Boolean,
    showKeyboardDock: Boolean,
    onToggleTouchMode: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onRightClick: () -> Unit,
    onOpenSessionMenu: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(WsBarBg)) {
        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val modeIcon = when (touchMode) {
                TouchMode.SNUG_TOUCH -> Icons.Rounded.PanToolAlt
                TouchMode.TRACKPAD -> Icons.Rounded.Mouse
                TouchMode.DIRECT_TOUCH -> Icons.Rounded.TouchApp
            }
            DockActionPill(
                icon = modeIcon,
                title = touchMode.shortLabel,
                active = touchMode == TouchMode.SNUG_TOUCH,
                enabled = true,
                onClick = onToggleTouchMode,
                modifier = Modifier.weight(1f)
            )
            DockActionPill(
                icon = Icons.Rounded.AspectRatio,
                title = if (isAdaptiveLayout) tr("layout.adaptive_short") else tr("layout.preserve_short"),
                active = isAdaptiveLayout,
                enabled = canFitLayout,
                onClick = onToggleLayoutMode,
                modifier = Modifier.weight(1f)
            )
            DockActionPill(
                icon = Icons.Rounded.Keyboard,
                title = tr("dock.keyboard"),
                active = showKeyboardDock,
                highlightPrimary = showKeyboardDock,
                enabled = true,
                onClick = onToggleKeyboard,
                modifier = Modifier.weight(1f)
            )
            DockActionPill(
                icon = Icons.Rounded.TouchApp,
                title = tr("dock.right_click"),
                active = false,
                enabled = true,
                onClick = onRightClick,
                modifier = Modifier.weight(1f)
            )
            DockActionPill(
                icon = Icons.Rounded.MoreVert,
                title = tr("dock.more"),
                active = false,
                enabled = true,
                onClick = onOpenSessionMenu,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun DockActionPill(
    icon: ImageVector,
    title: String,
    active: Boolean,
    highlightPrimary: Boolean = false,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = when {
        highlightPrimary -> WsTextPrimary
        active -> WsActiveTabBg
        else -> WsElevatedBg
    }
    val borderColor = when {
        highlightPrimary -> WsTextPrimary
        active -> WsPopoverBorder
        else -> WsBorder
    }
    val fgColor = when {
        !enabled -> WsTextMuted
        highlightPrimary -> WsBg
        else -> WsTextPrimary
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        color = bgColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, borderColor),
        modifier = modifier.height(32.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = fgColor,
                modifier = Modifier.size(13.dp)
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = title,
                fontSize = 11.sp,
                fontWeight = if (active || highlightPrimary) FontWeight.SemiBold else FontWeight.Medium,
                color = fgColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun WindowTabStrip(
    normalWindows: List<WindowTopologyItem>,
    selectedWindowId: Int,
    showAppLauncher: Boolean,
    touchMode: TouchMode,
    isAdaptiveLayout: Boolean,
    canFitLayout: Boolean,
    showKeyboardDock: Boolean,
    rttText: String,
    showCollapseBtn: Boolean = false,
    onCollapse: () -> Unit = {},
    onStepBack: () -> Unit = {},
    onOpenApps: () -> Unit,
    onSelectWindow: (Int) -> Unit,
    onCloseWindow: (Int) -> Unit,
    onToggleTouchMode: () -> Unit,
    onToggleLayoutMode: () -> Unit,
    onToggleKeyboard: () -> Unit,
    onOpenSessionMenu: () -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().background(WsBarBg)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Zone 1: Navigation
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    onClick = onStepBack,
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, WsBorder)
                ) {
                    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = tr("ws.a11y_step_back"),
                            tint = WsTextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                if (selectedWindowId != 0) {
                    Surface(
                        onClick = onOpenApps,
                        color = if (showAppLauncher) WsTextPrimary else WsElevatedBg,
                        shape = RoundedCornerShape(7.dp),
                        border = BorderStroke(0.5.dp, if (showAppLauncher) WsTextPrimary else WsBorder)
                    ) {
                        Row(
                            modifier = Modifier.height(28.dp).padding(horizontal = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Apps,
                                contentDescription = tr("ws.apps"),
                                tint = if (showAppLauncher) WsBg else WsTextPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = tr("ws.apps"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (showAppLauncher) WsBg else WsTextPrimary
                            )
                        }
                    }
                }
            }

            Box(Modifier.width(0.5.dp).height(18.dp).background(WsDivider))

            // Zone 2: Scrollable window tabs (close button ONLY on active tab)
            LazyRow(
                modifier = Modifier.weight(1f).fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                items(normalWindows, key = { it.windowId }) { win ->
                    val active = win.windowId == selectedWindowId
                    Surface(
                        onClick = { onSelectWindow(win.windowId) },
                        color = if (active) WsActiveTabBg else Color.Transparent,
                        shape = RoundedCornerShape(7.dp),
                        border = if (active) BorderStroke(0.5.dp, WsPopoverBorder) else null
                    ) {
                        Row(
                            modifier = Modifier
                                .height(28.dp)
                                .padding(start = 9.dp, end = if (active) 5.dp else 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = win.displayTitle,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Normal,
                                color = if (active) WsTextPrimary else WsTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 156.dp)
                            )
                            if (active) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(RoundedCornerShape(4.dp))
                                        .clickable { onCloseWindow(win.windowId) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = tr("ws.a11y_close_win"),
                                        tint = WsTextMuted,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Box(Modifier.width(0.5.dp).height(18.dp).background(WsDivider))

            // Zone 3: Input & Layout Tools
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Surface(
                    onClick = onToggleTouchMode,
                    color = if (touchMode == TouchMode.SNUG_TOUCH) WsActiveTabBg else WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, if (touchMode == TouchMode.SNUG_TOUCH) WsPopoverBorder else WsBorder)
                ) {
                    Row(
                        modifier = Modifier.height(28.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        val modeIcon = when (touchMode) {
                            TouchMode.SNUG_TOUCH -> Icons.Rounded.PanToolAlt
                            TouchMode.TRACKPAD -> Icons.Rounded.Mouse
                            TouchMode.DIRECT_TOUCH -> Icons.Rounded.TouchApp
                        }
                        Icon(
                            imageVector = modeIcon,
                            contentDescription = touchMode.label,
                            tint = WsTextPrimary,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = touchMode.shortLabel,
                            fontSize = 11.sp,
                            color = WsTextPrimary
                        )
                    }
                }

                Surface(
                    onClick = onToggleLayoutMode,
                    enabled = canFitLayout,
                    color = if (isAdaptiveLayout) WsActiveTabBg else WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, if (isAdaptiveLayout) WsPopoverBorder else WsBorder)
                ) {
                    Row(
                        modifier = Modifier.height(28.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AspectRatio,
                            contentDescription = null,
                            tint = if (canFitLayout) WsTextPrimary else WsTextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (isAdaptiveLayout) tr("layout.adaptive_short") else tr("layout.preserve_short"),
                            fontSize = 11.sp,
                            color = if (canFitLayout) WsTextPrimary else WsTextMuted
                        )
                    }
                }

                Surface(
                    onClick = onToggleKeyboard,
                    color = if (showKeyboardDock) WsTextPrimary else WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, if (showKeyboardDock) WsTextPrimary else WsBorder)
                ) {
                    Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Keyboard,
                            contentDescription = tr("ws.a11y_keyboard"),
                            tint = if (showKeyboardDock) WsBg else WsTextPrimary,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                Surface(
                    onClick = onOpenSessionMenu,
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, WsBorder)
                ) {
                    Row(
                        modifier = Modifier.height(28.dp).padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(WsOnline))
                        Text(
                            text = rttText,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = WsTextPrimary,
                            maxLines = 1
                        )
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowDown,
                            contentDescription = tr("ws.a11y_session_menu"),
                            tint = WsTextMuted,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                }

                if (showCollapseBtn) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCollapse),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("ws.a11y_collapse_bar"),
                            tint = WsTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SessionControlSheet(
    hostName: String,
    linkBadge: String,
    touchMode: TouchMode,
    windowLayoutMode: RemoteWindowLayoutMode,
    effectiveAdaptiveLayout: Boolean,
    isFullDesktopActive: Boolean,
    activeBundleId: String,
    isCurrentAppExcluded: Boolean,
    windowDensityPercent: Int,
    estimatedLogicalWidthDp: Int,
    isRemoteAndroidHost: Boolean,
    fontZoomOffset: Int,
    streamQualityPreset: StreamQualityPreset,
    videoTelemetry: VideoTelemetry,
    videoFitMode: VideoFitMode,
    zoom: Float,
    pinLandscapeTabBar: Boolean,
    autoImeOnIBeam: Boolean,
    showDebugHud: Boolean,
    remoteAudioEnabled: Boolean,
    muteHostAudio: Boolean,
    isLandscape: Boolean,
    manualFullscreen: Boolean,
    hasActiveWindow: Boolean,
    onDismiss: () -> Unit,
    onSelectTouchMode: (TouchMode) -> Unit,
    onSelectWindowLayoutMode: (RemoteWindowLayoutMode) -> Unit,
    onToggleExcludeCurrentApp: () -> Unit,
    onSetDensityPercent: (Int) -> Unit,
    onAdjustDensity: (Int) -> Unit,
    onForceRestoreAllWindows: () -> Unit,
    onFontZoomOut: () -> Unit,
    onFontZoomReset: () -> Unit,
    onFontZoomIn: () -> Unit,
    onSelectQuality: (StreamQualityPreset) -> Unit,
    onToggleFitMode: () -> Unit,
    onZoomOut: () -> Unit,
    onZoomReset: () -> Unit,
    onZoomIn: () -> Unit,
    onToggleRemoteAudio: () -> Unit,
    onToggleMuteHostAudio: () -> Unit,
    onToggleAutoImeOnIBeam: () -> Unit,
    onTogglePinLandscape: () -> Unit,
    onToggleManualFullscreen: () -> Unit,
    onToggleDebugHud: () -> Unit,
    onPickFile: () -> Unit,
    onPushClipboard: () -> Unit,
    onRefreshKeyframe: () -> Unit,
    onResizeToViewport: () -> Unit,
    onOpenGestureGuide: () -> Unit,
    onOpenGlobalSettings: () -> Unit,
    onBackToHosts: () -> Unit,
    onDisconnect: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = WsCardBg,
        contentColor = WsTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(WsOnline))
                        Text(
                            hostName,
                            style = MaterialTheme.typography.titleMedium,
                            color = WsTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (linkBadge.isNotBlank()) {
                        Text(linkBadge, fontFamily = FontFamily.Monospace, fontSize = 11.5.sp, color = WsTextMuted)
                    }
                }
                Surface(
                    onClick = onOpenGlobalSettings,
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.5.dp, WsBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = tr("settings.title"),
                            tint = WsTextPrimary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = tr("settings.title"),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = WsTextPrimary,
                            maxLines = 1
                        )
                    }
                }
            }

            // Stream quality
            Surface(
                color = WsElevatedBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr("ws.quality_header"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                        val liveW = if (videoTelemetry.actualWidth > 0) videoTelemetry.actualWidth else videoTelemetry.width
                        val liveH = if (videoTelemetry.actualHeight > 0) videoTelemetry.actualHeight else videoTelemetry.height
                        if (hasActiveWindow && liveW > 0 && liveH > 0) {
                            Text(
                                text = String.format(
                                    Locale.US,
                                    "%s · %dx%d · %dfps · %.1fMbps",
                                    videoTelemetry.codec,
                                    liveW,
                                    liveH,
                                    videoTelemetry.fps,
                                    videoTelemetry.bitrateMbps
                                ),
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.5.sp,
                                color = WsOnline
                            )
                        }
                    }

                    StreamQualitySelector(
                        current = streamQualityPreset,
                        onSelect = onSelectQuality,
                        background = WsBarBg,
                        selection = WsKeycapBg,
                        border = WsPopoverBorder,
                        primary = WsTextPrimary,
                        secondary = WsTextMuted
                    )
                    Text(
                        text = streamQualityPreset.detailLabel,
                        fontSize = 11.sp,
                        color = WsTextMuted
                    )
                }
            }

            // Axis 1: Orthogonal Window Layout Mode (Preserve vs Snug In-Place Fit)
            if (!isRemoteAndroidHost) {
                Surface(
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(0.5.dp, WsBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(tr("layout.header"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                            if (effectiveAdaptiveLayout) {
                                Text(
                                    text = L10n.t("snug.density_width_hint", windowDensityPercent, estimatedLogicalWidthDp),
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.5.sp,
                                    color = WsOnline
                                )
                            }
                        }

                        if (isFullDesktopActive) {
                            Text(tr("layout.full_desktop_note"), fontSize = 11.5.sp, color = WsTextMuted)
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(WsBarBg)
                                    .padding(2.dp),
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                RemoteWindowLayoutMode.entries.forEach { mode ->
                                    val selected = windowLayoutMode == mode
                                    Surface(
                                        onClick = { onSelectWindowLayoutMode(mode) },
                                        color = if (selected) WsKeycapBg else Color.Transparent,
                                        shape = RoundedCornerShape(6.dp),
                                        border = if (selected) BorderStroke(0.5.dp, WsPopoverBorder) else null,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.label,
                                                fontSize = 12.sp,
                                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                color = if (selected) WsTextPrimary else WsTextMuted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            if (activeBundleId.isNotEmpty()) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = tr("layout.exclude_this_app"),
                                        fontSize = 12.5.sp,
                                        color = WsTextPrimary,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Switch(
                                        checked = isCurrentAppExcluded,
                                        onCheckedChange = { onToggleExcludeCurrentApp() }
                                    )
                                }
                            }

                            if (effectiveAdaptiveLayout) {
                                Text(tr("ws.touch_fit_desc"), fontSize = 11.sp, color = WsTextMuted)

                                // Density 3 presets + fine 5% stepper
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(tr("snug.density_label"), fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                                    Surface(
                                        color = WsKeycapBg,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.5.dp, WsBorder)
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "−",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (windowDensityPercent > 40) WsTextPrimary else WsTextMuted,
                                                modifier = Modifier
                                                    .clickable(enabled = windowDensityPercent > 40) { onAdjustDensity(-5) }
                                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                            Text(
                                                text = "$windowDensityPercent%",
                                                fontFamily = FontFamily.Monospace,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = WsTextPrimary,
                                                modifier = Modifier
                                                    .clickable { onSetDensityPercent(100) }
                                                    .padding(horizontal = 7.dp, vertical = 5.dp)
                                            )
                                            Text(
                                                text = "+",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (windowDensityPercent < 150) WsTextPrimary else WsTextMuted,
                                                modifier = Modifier
                                                    .clickable(enabled = windowDensityPercent < 150) { onAdjustDensity(5) }
                                                    .padding(horizontal = 11.dp, vertical = 5.dp)
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    listOf(
                                        60 to tr("snug.density_ultra"),
                                        85 to tr("snug.density_compact"),
                                        100 to tr("snug.density_standard"),
                                        125 to tr("snug.density_large")
                                    ).forEach { (pct, label) ->
                                        val selected = windowDensityPercent == pct
                                        Surface(
                                            onClick = { onSetDensityPercent(pct) },
                                            color = if (selected) WsActiveTabBg else WsBarBg,
                                            shape = RoundedCornerShape(7.dp),
                                            border = BorderStroke(0.5.dp, if (selected) WsPopoverBorder else WsBorder),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = label,
                                                    fontSize = 11.sp,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                                    color = if (selected) WsTextPrimary else WsTextMuted,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }

                                if (hasActiveWindow) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(tr("ws.font_zoom_label"), fontSize = 12.5.sp, color = WsTextPrimary)
                                        Surface(
                                            color = WsKeycapBg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(0.5.dp, WsBorder)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = "A−",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = WsTextPrimary,
                                                    modifier = Modifier
                                                        .clickable(onClick = onFontZoomOut)
                                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                                )
                                                val stepLabel = when {
                                                    fontZoomOffset == 0 -> tr("ws.font_zoom_reset")
                                                    fontZoomOffset > 0 -> "+$fontZoomOffset"
                                                    else -> "$fontZoomOffset"
                                                }
                                                Text(
                                                    text = stepLabel,
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = WsTextPrimary,
                                                    modifier = Modifier
                                                        .clickable(onClick = onFontZoomReset)
                                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                                )
                                                Text(
                                                    text = "A+",
                                                    fontSize = 12.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = WsTextPrimary,
                                                    modifier = Modifier
                                                        .clickable(onClick = onFontZoomIn)
                                                        .padding(horizontal = 11.dp, vertical = 6.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Surface(
                                onClick = onForceRestoreAllWindows,
                                color = WsKeycapBg,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.5.dp, WsBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = tr("layout.restore_now"),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = WsTextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Axis 2: Orthogonal Touch Gesture Mode
            Surface(
                color = WsElevatedBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(tr("ws.touch_picker"), fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                    val availableModes = if (isRemoteAndroidHost) {
                        listOf(TouchMode.DIRECT_TOUCH, TouchMode.TRACKPAD)
                    } else {
                        TouchMode.entries
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(WsBarBg)
                            .padding(2.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        availableModes.forEach { mode ->
                            val selected = touchMode == mode
                            Surface(
                                onClick = { onSelectTouchMode(mode) },
                                color = if (selected) WsKeycapBg else Color.Transparent,
                                shape = RoundedCornerShape(6.dp),
                                border = if (selected) BorderStroke(0.5.dp, WsPopoverBorder) else null,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                        color = if (selected) WsTextPrimary else WsTextMuted,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Fit/Fill + Zoom row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onToggleFitMode,
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.5.dp, WsBorder),
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(tr("ws.zoom_label"), fontSize = 13.sp, color = WsTextMuted)
                        Text(videoFitMode.label, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = WsTextPrimary)
                    }
                }

                Surface(
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.5.dp, WsBorder)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onZoomOut, enabled = zoom > MIN_ZOOM + 0.01f, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Remove, contentDescription = tr("ws.a11y_zoom_out"), tint = WsTextPrimary, modifier = Modifier.size(16.dp))
                        }
                        Text(
                            text = "${(zoom * 100).roundToInt()}%",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            color = WsTextPrimary,
                            modifier = Modifier
                                .clickable(onClick = onZoomReset)
                                .padding(horizontal = 6.dp, vertical = 8.dp)
                        )
                        IconButton(onClick = onZoomIn, enabled = zoom < MAX_ZOOM - 0.01f, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Add, contentDescription = tr("ws.a11y_zoom_in"), tint = WsTextPrimary, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            // Switches group
            Surface(
                color = WsElevatedBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SheetSwitchRow(tr("ws.toggle_audio"), remoteAudioEnabled, onToggleRemoteAudio)
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetSwitchRow(tr("ws.toggle_mute_host"), muteHostAudio, onToggleMuteHostAudio, enabled = remoteAudioEnabled)
                    if (!isRemoteAndroidHost) {
                        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                        SheetSwitchRow(tr("ws.toggle_auto_ime"), autoImeOnIBeam, onToggleAutoImeOnIBeam)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetSwitchRow(tr("ws.toggle_pin_bar"), pinLandscapeTabBar, onTogglePinLandscape)
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    if (!isLandscape && hasActiveWindow) {
                        SheetSwitchRow(tr("ws.toggle_fullscreen"), manualFullscreen, onToggleManualFullscreen)
                        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    }
                    SheetSwitchRow(tr("ws.toggle_hud"), showDebugHud, onToggleDebugHud)
                }
            }

            // Actions group
            Surface(
                color = WsElevatedBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SheetActionRow(Icons.Rounded.UploadFile, tr("ws.action_send_file"), onPickFile)
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetActionRow(Icons.Rounded.ContentPaste, tr("ws.action_push_clip"), onPushClipboard)
                    if (hasActiveWindow) {
                        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                        SheetActionRow(Icons.Rounded.AspectRatio, tr("ws.action_resize_win"), onResizeToViewport)
                        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                        SheetActionRow(Icons.Rounded.Refresh, tr("ws.action_keyframe"), onRefreshKeyframe)
                    }
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetActionRow(Icons.Rounded.Tune, tr("settings.title"), onOpenGlobalSettings)
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetActionRow(Icons.AutoMirrored.Rounded.HelpOutline, tr("ws.action_gestures"), onOpenGestureGuide)
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetActionRow(Icons.AutoMirrored.Rounded.ArrowBack, tr("ws.action_back_hosts"), onBackToHosts)
                }
            }

            // Separated destructive disconnect
            Surface(
                onClick = onDisconnect,
                color = Color(0xFF1F1214),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, Color(0xFF4C1D24)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = WsDanger, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(tr("ws.action_disconnect"), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = WsDanger)
                }
            }
        }
    }
}

@Composable
private fun SheetSwitchRow(label: String, checked: Boolean, onToggle: () -> Unit, enabled: Boolean = true) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontSize = 13.5.sp, color = if (enabled) WsTextPrimary else WsTextMuted)
        Switch(checked = checked, onCheckedChange = { onToggle() }, enabled = enabled)
    }
}

@Composable
private fun SheetActionRow(icon: ImageVector, label: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = WsTextMuted, modifier = Modifier.size(18.dp))
        Text(label, fontSize = 13.5.sp, color = WsTextPrimary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LastWindowCloseSheet(
    windowTitle: String,
    hostName: String,
    onDismiss: () -> Unit,
    onCloseRemoteWindow: () -> Unit,
    onSwitchApps: () -> Unit,
    onDisconnect: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = WsCardBg,
        contentColor = WsTextPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 26.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = tr("ws.close_dialog_title", windowTitle),
                style = MaterialTheme.typography.titleMedium,
                color = WsTextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = tr("ws.last_window_msg"),
                style = MaterialTheme.typography.bodySmall,
                color = WsTextMuted
            )

            Surface(
                color = WsElevatedBg,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    SheetActionRow(Icons.Rounded.Close, tr("ws.close_on_host"), onCloseRemoteWindow)
                    HorizontalDivider(thickness = 0.5.dp, color = WsDivider)
                    SheetActionRow(Icons.Rounded.Apps, tr("ws.switch_other_app"), onSwitchApps)
                }
            }

            Surface(
                onClick = onDisconnect,
                color = Color(0xFF1F1214),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(0.5.dp, Color(0xFF4C1D24)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(Icons.Rounded.PowerSettingsNew, contentDescription = null, tint = WsDanger, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(tr("ws.disconnect_host", hostName), fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = WsDanger)
                }
            }
        }
    }
}

private object AndroidPinyinMatcher {
    private val cache = LinkedHashMap<String, Pair<String, String>>(256, 0.75f, true)
    private val transliterator: Any? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                android.icu.text.Transliterator.getInstance("Han-Latin; Latin-ASCII")
            }.getOrNull()
        } else {
            null
        }
    }

    @Synchronized
    fun keys(text: String): Pair<String, String> {
        if (text.isBlank()) return "" to ""
        cache[text]?.let { return it }
        val latin = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && transliterator != null) {
            runCatching {
                (transliterator as android.icu.text.Transliterator).transliterate(text)
            }.getOrDefault(text)
        } else {
            text
        }.lowercase(Locale.ROOT)

        val parts = latin.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
        val full = parts.joinToString("")
        val initials = buildString(parts.size) {
            for (p in parts) append(p[0])
        }
        val pair = full to initials
        if (cache.size > 1200) {
            val firstKey = cache.keys.firstOrNull()
            if (firstKey != null) cache.remove(firstKey)
        }
        cache[text] = pair
        return pair
    }

    fun matches(app: RemoteAppSummary, rawQuery: String): Boolean {
        val q = rawQuery.lowercase(Locale.ROOT)
        if (app.name.lowercase(Locale.ROOT).contains(q) ||
            app.englishName.lowercase(Locale.ROOT).contains(q) ||
            app.bundleId.lowercase(Locale.ROOT).contains(q)
        ) {
            return true
        }
        val (full, initials) = keys(app.name)
        if (full.contains(q) || initials.contains(q)) return true
        for (win in app.windows) {
            if (win.title.isBlank()) continue
            if (win.title.lowercase(Locale.ROOT).contains(q)) return true
            val (wf, wi) = keys(win.title)
            if (wf.contains(q) || wi.contains(q)) return true
        }
        return false
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RemoteAppLauncherGrid(
    apps: List<RemoteAppSummary>,
    appIcons: Map<String, ImageBitmap>,
    selectedWindowId: Int,
    isRemoteAndroidHost: Boolean,
    appLibraryTab: RemoteAppLibraryTab,
    pinnedBundleIds: List<String>,
    onSelectTab: (RemoteAppLibraryTab) -> Unit,
    onRequestInstalledApps: () -> Unit,
    onRefreshApps: (Boolean) -> Unit,
    onOpenFullDesktop: () -> Unit,
    onOpenApp: (RemoteAppSummary, Int) -> Unit,
    onTogglePin: (String) -> Unit,
    onAppAction: (Int, RemoteAppSummary, Int) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val cleanQuery = searchQuery.trim()

    val regularApps = remember(apps) {
        apps.filter { it.bundleId != OpenUUConstants.FULL_DESKTOP_BUNDLE_ID }
    }
    val runningSorted = remember(regularApps) {
        regularApps
            .filter { !it.isInstalledOnly }
            .sortedWith(
                compareBy<RemoteAppSummary> { if (it.mruRank <= 0) Int.MAX_VALUE else it.mruRank }
                    .thenByDescending { it.windowCount }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.name }
            )
    }
    val pinnedApps = remember(regularApps, pinnedBundleIds) {
        val grouped = regularApps.groupBy { it.bundleId }
        pinnedBundleIds.mapNotNull { bid ->
            val list = grouped[bid] ?: return@mapNotNull null
            list.firstOrNull { !it.isInstalledOnly } ?: list.firstOrNull()
        }
    }
    val unpinnedRunning = remember(runningSorted, pinnedBundleIds) {
        val pinSet = pinnedBundleIds.toHashSet()
        runningSorted.filterNot { it.bundleId in pinSet }
    }
    val allSorted = remember(regularApps, pinnedBundleIds) {
        regularApps.sortedWith { a, b ->
            val pa = pinnedBundleIds.indexOf(a.bundleId)
            val pb = pinnedBundleIds.indexOf(b.bundleId)
            when {
                pa >= 0 && pb >= 0 -> pa.compareTo(pb)
                pa >= 0 -> -1
                pb >= 0 -> 1
                a.isInstalledOnly != b.isInstalledOnly -> if (!a.isInstalledOnly) -1 else 1
                else -> a.name.compareTo(b.name, ignoreCase = true)
            }
        }
    }
    val searchedApps = remember(allSorted, cleanQuery) {
        if (cleanQuery.isEmpty()) emptyList()
        else allSorted.filter { AndroidPinyinMatcher.matches(it, cleanQuery) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val twoColumnCards = maxWidth >= 560.dp
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isNotBlank()) onRequestInstalledApps()
                    },
                    placeholder = { Text(tr("ws.search_apps_pinyin"), style = MaterialTheme.typography.bodySmall, color = WsTextMuted) },
                    leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = WsTextMuted, modifier = Modifier.size(18.dp)) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                Icon(Icons.Rounded.Close, contentDescription = tr("a11y.clear"), tint = WsTextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = WsElevatedBg,
                        unfocusedContainerColor = WsElevatedBg,
                        focusedBorderColor = WsPopoverBorder,
                        unfocusedBorderColor = WsBorder,
                        focusedTextColor = WsTextPrimary,
                        unfocusedTextColor = WsTextPrimary
                    )
                )
                Surface(
                    onClick = { onRefreshApps(appLibraryTab == RemoteAppLibraryTab.ALL || cleanQuery.isNotEmpty()) },
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(9.dp),
                    border = BorderStroke(0.5.dp, WsBorder)
                ) {
                    Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr("ws.a11y_refresh_apps"), tint = WsTextPrimary, modifier = Modifier.size(19.dp))
                    }
                }
            }

            if (cleanQuery.isEmpty() && !isRemoteAndroidHost) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(WsBarBg)
                        .padding(2.dp),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    RemoteAppLibraryTab.entries.forEach { tab ->
                        val selected = appLibraryTab == tab
                        val title = if (tab == RemoteAppLibraryTab.RUNNING) {
                            "${tab.label} (${runningSorted.size})"
                        } else {
                            tab.label
                        }
                        Surface(
                            onClick = { onSelectTab(tab) },
                            color = if (selected) WsKeycapBg else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = if (selected) BorderStroke(0.5.dp, WsPopoverBorder) else null,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier.padding(vertical = 6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = title,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) WsTextPrimary else WsTextMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            val showCardsMode = cleanQuery.isNotEmpty() || appLibraryTab == RemoteAppLibraryTab.RUNNING || isRemoteAndroidHost
            if (showCardsMode) {
                val cols = if (twoColumnCards) GridCells.Fixed(2) else GridCells.Fixed(1)
                LazyVerticalGrid(
                    columns = cols,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = OpenUUConstants.FULL_DESKTOP_BUNDLE_ID) {
                        FullDesktopLauncherRow(onOpenFullDesktop)
                    }

                    if (cleanQuery.isNotEmpty()) {
                        if (searchedApps.isEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                EmptyAppsHint(apps.isEmpty())
                            }
                        } else {
                            items(searchedApps, key = { "s_${it.bundleId}_${it.pid}" }) { app ->
                                RunningAppLibraryCard(
                                    app = app,
                                    icon = appIcons[app.bundleId],
                                    isPinned = app.bundleId in pinnedBundleIds,
                                    selectedWindowId = selectedWindowId,
                                    isRemoteAndroidHost = isRemoteAndroidHost,
                                    onOpenApp = onOpenApp,
                                    onTogglePin = onTogglePin,
                                    onAppAction = onAppAction
                                )
                            }
                        }
                    } else if (pinnedApps.isEmpty() && unpinnedRunning.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyAppsHint(apps.isEmpty())
                        }
                    } else {
                        if (pinnedApps.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }, key = "__hdr_pinned__") {
                                Text(
                                    text = tr("ws.section_pinned"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WsTextMuted,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                            items(pinnedApps, key = { "pin_${it.bundleId}_${it.pid}" }) { app ->
                                RunningAppLibraryCard(
                                    app = app,
                                    icon = appIcons[app.bundleId],
                                    isPinned = true,
                                    selectedWindowId = selectedWindowId,
                                    isRemoteAndroidHost = isRemoteAndroidHost,
                                    onOpenApp = onOpenApp,
                                    onTogglePin = onTogglePin,
                                    onAppAction = onAppAction
                                )
                            }
                        }
                        if (unpinnedRunning.isNotEmpty()) {
                            if (pinnedApps.isNotEmpty()) {
                                item(span = { GridItemSpan(maxLineSpan) }, key = "__hdr_mru__") {
                                    Text(
                                        text = tr("ws.section_mru"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = WsTextMuted,
                                        modifier = Modifier.padding(top = 2.dp)
                                    )
                                }
                            }
                            items(unpinnedRunning, key = { "mru_${it.bundleId}_${it.pid}" }) { app ->
                                RunningAppLibraryCard(
                                    app = app,
                                    icon = appIcons[app.bundleId],
                                    isPinned = false,
                                    selectedWindowId = selectedWindowId,
                                    isRemoteAndroidHost = isRemoteAndroidHost,
                                    onOpenApp = onOpenApp,
                                    onTogglePin = onTogglePin,
                                    onAppAction = onAppAction
                                )
                            }
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 94.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(bottom = 14.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item(span = { GridItemSpan(maxLineSpan) }, key = OpenUUConstants.FULL_DESKTOP_BUNDLE_ID) {
                        FullDesktopLauncherRow(onOpenFullDesktop)
                    }

                    if (allSorted.isEmpty()) {
                        item(span = { GridItemSpan(maxLineSpan) }) {
                            EmptyAppsHint(apps.isEmpty())
                        }
                    } else {
                        items(allSorted, key = { "all_${it.bundleId}_${it.pid}" }) { app ->
                            val isPinned = app.bundleId in pinnedBundleIds
                            var showMenu by remember { mutableStateOf(false) }
                            Box {
                                Surface(
                                    color = WsCardBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.5.dp, if (isPinned) WsPopoverBorder else WsBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .combinedClickable(
                                            onClick = { onOpenApp(app, 0) },
                                            onLongClick = { showMenu = true }
                                        )
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        AppIconBadge(app = app, icon = appIcons[app.bundleId], sizeDp = 44, isPinned = isPinned)
                                        Text(
                                            text = app.name.ifBlank { app.bundleId },
                                            fontSize = 12.sp,
                                            color = WsTextPrimary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                                DropdownMenu(
                                    expanded = showMenu,
                                    onDismissRequest = { showMenu = false },
                                    containerColor = WsElevatedBg
                                ) {
                                    DropdownMenuItem(
                                        text = { Text(if (isPinned) tr("ws.unpin_app") else tr("ws.pin_app"), color = WsTextPrimary) },
                                        onClick = {
                                            showMenu = false
                                            onTogglePin(app.bundleId)
                                        }
                                    )
                                    if (!app.isInstalledOnly && !isRemoteAndroidHost) {
                                        DropdownMenuItem(
                                            text = { Text(tr("ws.new_window"), color = WsTextPrimary) },
                                            onClick = {
                                                showMenu = false
                                                onAppAction(RemoteAppActionCode.NEW_WINDOW, app, 0)
                                            }
                                        )
                                        if (!app.cannotQuit) {
                                            DropdownMenuItem(
                                                text = { Text(tr("ws.quit_app"), color = WsDanger) },
                                                onClick = {
                                                    showMenu = false
                                                    onAppAction(RemoteAppActionCode.QUIT_APP, app, 0)
                                                }
                                            )
                                        }
                                    }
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
private fun FullDesktopLauncherRow(onOpenFullDesktop: () -> Unit) {
    Surface(
        onClick = onOpenFullDesktop,
        color = WsElevatedBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, WsPopoverBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).clip(RoundedCornerShape(8.dp)).background(WsKeycapBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.DesktopMac, contentDescription = null, tint = WsTextPrimary, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(tr("ws.full_desktop_title"), style = MaterialTheme.typography.titleSmall, color = WsTextPrimary)
                Text(tr("ws.full_desktop_sub"), style = MaterialTheme.typography.bodySmall, color = WsTextMuted)
            }
        }
    }
}

@Composable
private fun EmptyAppsHint(isLoading: Boolean) {
    Box(modifier = Modifier.fillMaxWidth().padding(vertical = 28.dp), contentAlignment = Alignment.Center) {
        Text(
            text = if (isLoading) tr("ws.loading_apps") else tr("ws.no_matching_apps"),
            style = MaterialTheme.typography.bodySmall,
            color = WsTextMuted
        )
    }
}

@Composable
private fun AppIconBadge(
    app: RemoteAppSummary,
    icon: ImageBitmap?,
    sizeDp: Int,
    isPinned: Boolean = false
) {
    Box(modifier = Modifier.size(sizeDp.dp)) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = app.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape((sizeDp * 0.22f).dp))
            )
        } else {
            Box(
                modifier = Modifier.fillMaxSize().clip(RoundedCornerShape((sizeDp * 0.22f).dp)).background(WsKeycapBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.name.firstOrNull()?.uppercase() ?: "A",
                    style = MaterialTheme.typography.titleSmall,
                    color = WsTextPrimary
                )
            }
        }
        if (!app.isInstalledOnly) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(WsOnline)
                    .border(1.5.dp, WsCardBg, CircleShape)
            )
        }
        if (isPinned && app.windowCount <= 1) {
            Icon(
                imageVector = Icons.Rounded.PushPin,
                contentDescription = null,
                tint = WsOnline,
                modifier = Modifier.align(Alignment.TopEnd).size(11.dp)
            )
        }
    }
}

@Composable
private fun RunningAppLibraryCard(
    app: RemoteAppSummary,
    icon: ImageBitmap?,
    isPinned: Boolean,
    selectedWindowId: Int,
    isRemoteAndroidHost: Boolean,
    onOpenApp: (RemoteAppSummary, Int) -> Unit,
    onTogglePin: (String) -> Unit,
    onAppAction: (Int, RemoteAppSummary, Int) -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }
    Surface(
        color = WsCardBg,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(0.5.dp, if (isPinned) WsPopoverBorder else WsBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(7.dp))
                        .clickable { onOpenApp(app, 0) }
                        .padding(vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    AppIconBadge(app = app, icon = icon, sizeDp = 38, isPinned = isPinned)
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = app.name.ifBlank { app.bundleId },
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = WsTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            if (app.windowCount > 0) {
                                Surface(color = WsKeycapBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "${app.windowCount}",
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = WsTextMuted,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                    )
                                }
                            }
                        }
                        if (app.englishName.isNotBlank() && !app.englishName.equals(app.name, ignoreCase = true)) {
                            Text(
                                text = app.englishName,
                                fontSize = 11.sp,
                                color = WsTextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (!app.isInstalledOnly && !isRemoteAndroidHost) {
                    Surface(
                        onClick = { onAppAction(RemoteAppActionCode.NEW_WINDOW, app, 0) },
                        color = WsKeycapBg,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Add, contentDescription = tr("ws.new_window"), tint = WsTextMuted, modifier = Modifier.size(16.dp))
                        }
                    }
                }

                Box {
                    Surface(
                        onClick = { menuOpen = true },
                        color = WsKeycapBg,
                        shape = RoundedCornerShape(7.dp)
                    ) {
                        Box(modifier = Modifier.size(28.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Rounded.MoreVert,
                                contentDescription = null,
                                tint = if (isPinned) WsOnline else WsTextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }

                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        containerColor = WsElevatedBg
                    ) {
                        DropdownMenuItem(
                            text = { Text(if (isPinned) tr("ws.unpin_app") else tr("ws.pin_app"), color = WsTextPrimary) },
                            onClick = {
                                menuOpen = false
                                onTogglePin(app.bundleId)
                            }
                        )
                        if (!app.isInstalledOnly && !isRemoteAndroidHost) {
                            DropdownMenuItem(
                                text = { Text(tr("ws.new_window"), color = WsTextPrimary) },
                                onClick = {
                                    menuOpen = false
                                    onAppAction(RemoteAppActionCode.NEW_WINDOW, app, 0)
                                }
                            )
                            if (!app.cannotQuit) {
                                DropdownMenuItem(
                                    text = { Text(tr("ws.quit_app"), color = WsDanger) },
                                    onClick = {
                                        menuOpen = false
                                        onAppAction(RemoteAppActionCode.QUIT_APP, app, 0)
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text(tr("ws.force_quit_app"), color = WsDanger) },
                                    onClick = {
                                        menuOpen = false
                                        onAppAction(RemoteAppActionCode.FORCE_QUIT_APP, app, 0)
                                    }
                                )
                            }
                        }
                    }
                }
            }

            if (app.windows.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (win in app.windows) {
                        val title = win.title.ifBlank { app.name.ifBlank { app.bundleId } }
                        val isSelected = win.windowId != 0 && win.windowId == selectedWindowId
                        Surface(
                            color = if (isSelected) WsActiveTabBg else WsElevatedBg,
                            shape = RoundedCornerShape(7.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenApp(app, win.windowId) }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = title,
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal,
                                        color = WsTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    val stateTag = when {
                                        win.isMinimized -> tr("ws.win_minimized")
                                        win.isFullscreen -> tr("ws.win_fullscreen")
                                        win.locationHint.isNotBlank() -> L10n.translateCoreMessage(win.locationHint)
                                        else -> ""
                                    }
                                    if (stateTag.isNotEmpty()) {
                                        Surface(color = WsKeycapBg, shape = RoundedCornerShape(999.dp)) {
                                            Text(
                                                text = stateTag,
                                                fontSize = 9.5.sp,
                                                color = WsTextMuted,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                }
                                if (win.windowId != 0) {
                                    Box(
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .clickable { onAppAction(RemoteAppActionCode.CLOSE_WINDOW, app, win.windowId) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Close, contentDescription = tr("ws.a11y_close_win"), tint = WsTextMuted, modifier = Modifier.size(12.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class PlacedPopoverVisual(
    val item: WindowTopologyItem,
    val leftPx: Float,
    val topPx: Float,
    val widthPx: Float,
    val heightPx: Float,
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val effRelX: Float,
    val effRelY: Float
)

@Composable
private fun RemoteVideoCanvas(
    viewModel: OpenUUViewModel,
    activeWindowId: Int,
    activePopovers: List<WindowTopologyItem>,
    popoverReadyIds: Set<Int>,
    touchMode: TouchMode,
    videoFitMode: VideoFitMode,
    zoom: Float,
    pan: Offset,
    onZoomPanChanged: (Float, Offset) -> Unit,
    cursorPos: Offset,
    cursorKind: String,
    telemetry: VideoTelemetry,
    linkBadge: String,
    showDebugHud: Boolean,
    transientToast: String?,
    onTransientToast: (String) -> Unit,
    onThreeFingerTap: () -> Unit,
    onThreeFingerVerticalSwipe: (Boolean) -> Unit,
    onViewportLogicalSizeChanged: (Size) -> Unit,
    onHardwareFocusRequested: () -> Unit = {},
    imeBottomOccludedPx: Float = 0f,
    focusTargetNormY: Float? = null,
    onSingleLeftTap: (Offset) -> Unit = {},
    onCancelPendingTap: () -> Unit = {}
) {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val onHardwareFocusRequestedLatest by rememberUpdatedState(onHardwareFocusRequested)
    val onSingleLeftTapLatest by rememberUpdatedState(onSingleLeftTap)
    val onCancelPendingTapLatest by rememberUpdatedState(onCancelPendingTap)
    val hoverPointerIcon = remember(cursorKind) { PointerIcon(resolveRemotePointerIconType(cursorKind)) }
    var gestureVisual by remember(activeWindowId) { mutableStateOf(GestureVisualState()) }

    DisposableEffect(Unit) {
        onDispose { viewModel.attachVideoSurface(null) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clipToBounds()
    ) {
        val containerW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val containerH = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        val logicalW = with(density) { (containerW / density.density) * 1.4f }.coerceIn(600f, 1600f)
        val logicalH = with(density) { (containerH / density.density) * 1.4f }.coerceIn(400f, 1200f)
        LaunchedEffect(logicalW, logicalH) { onViewportLogicalSizeChanged(Size(logicalW, logicalH)) }

        val (streamW, streamH) = if (telemetry.width > 0 && telemetry.height > 0) {
            telemetry.width.toFloat() to telemetry.height.toFloat()
        } else {
            viewModel.currentLogicalSize()
        }
        val aspect = (streamW / streamH.coerceAtLeast(1f)).coerceIn(0.35f, 3.5f)
        val containerAspect = containerW / containerH

        val fittedW: Float
        val fittedH: Float
        if (containerAspect > aspect) {
            fittedH = containerH
            fittedW = containerH * aspect
        } else {
            fittedW = containerW
            fittedH = containerW / aspect
        }
        val offsetX = (containerW - fittedW) / 2f
        val offsetY = (containerH - fittedH) / 2f
        val baseRect = Rect(offsetX, offsetY, offsetX + fittedW, offsetY + fittedH)

        val fillBaseScale = if (videoFitMode == VideoFitMode.FILL) {
            max(containerW / fittedW.coerceAtLeast(1f), containerH / fittedH.coerceAtLeast(1f))
        } else {
            1f
        }
        val effectiveScale = zoom * fillBaseScale
        val imeClearancePx = with(density) { 26.dp.toPx() }
        val targetImeLiftPx = computeImeCanvasLiftPx(
            containerHeightPx = containerH,
            videoTopPx = baseRect.top,
            videoHeightPx = baseRect.height,
            effectiveScale = effectiveScale,
            userPanY = pan.y,
            focusNormY = focusTargetNormY,
            bottomOccludedPx = imeBottomOccludedPx,
            clearancePx = imeClearancePx
        )
        val animatedImeLiftPx by animateFloatAsState(
            targetValue = targetImeLiftPx,
            animationSpec = tween(durationMillis = 170),
            label = "imeCanvasLift"
        )
        val effectivePan = Offset(pan.x, pan.y - animatedImeLiftPx)

        val (parentW, parentH) = viewModel.currentLogicalSize()
        val safeParentW = parentW.coerceAtLeast(1f)
        val safeParentH = parentH.coerceAtLeast(1f)

        val placedPopovers = remember(activePopovers, fittedW, fittedH, containerW, containerH, safeParentW, safeParentH) {
            activePopovers.mapNotNull { pop ->
                if (pop.width <= 1f || pop.height <= 1f) return@mapNotNull null
                val popWPx = ((pop.width / safeParentW) * fittedW).coerceIn(1f, containerW)
                val popHPx = ((pop.height / safeParentH) * fittedH).coerceIn(1f, containerH)
                val rawLeftPx = (pop.relX / safeParentW) * fittedW
                val rawTopPx = (pop.relY / safeParentH) * fittedH
                val clampedLeftPx = rawLeftPx.coerceIn(-offsetX, max(-offsetX, fittedW + offsetX - popWPx))
                val clampedTopPx = rawTopPx.coerceIn(-offsetY, max(-offsetY, fittedH + offsetY - popHPx))
                val safeFittedW = fittedW.coerceAtLeast(1f)
                val safeFittedH = fittedH.coerceAtLeast(1f)
                PlacedPopoverVisual(
                    item = pop,
                    leftPx = clampedLeftPx,
                    topPx = clampedTopPx,
                    widthPx = popWPx,
                    heightPx = popHPx,
                    normLeft = clampedLeftPx / safeFittedW,
                    normTop = clampedTopPx / safeFittedH,
                    normRight = (clampedLeftPx + popWPx) / safeFittedW,
                    normBottom = (clampedTopPx + popHPx) / safeFittedH,
                    effRelX = (clampedLeftPx / safeFittedW) * safeParentW,
                    effRelY = (clampedTopPx / safeFittedH) * safeParentH
                )
            }
        }

        val currentZoom by rememberUpdatedState(zoom)
        val currentPan by rememberUpdatedState(pan)
        val currentEffectivePan by rememberUpdatedState(effectivePan)
        val currentBaseRect by rememberUpdatedState(baseRect)
        val currentFillScale by rememberUpdatedState(fillBaseScale)
        val currentContainerSize by rememberUpdatedState(Size(containerW, containerH))
        val currentPlacedPopovers by rememberUpdatedState(placedPopovers)
        val onZoomPanLatest by rememberUpdatedState(onZoomPanChanged)
        val onTransientToastLatest by rememberUpdatedState(onTransientToast)
        val onThreeFingerTapLatest by rememberUpdatedState(onThreeFingerTap)
        val onThreeFingerSwipeLatest by rememberUpdatedState(onThreeFingerVerticalSwipe)
        val edgeMarginPx = with(density) { 64.dp.toPx() }

        fun clampPanFor(raw: Offset, targetZoom: Float): Offset {
            val rect = currentBaseRect
            val cSize = currentContainerSize
            val eff = targetZoom * currentFillScale
            val maxX = ((rect.width * eff - cSize.width) / 2f).coerceAtLeast(0f)
            val maxY = ((rect.height * eff - cSize.height) / 2f).coerceAtLeast(0f)
            return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
        }

        fun screenToNormalized(pt: Offset): Offset {
            val rect = currentBaseRect
            val eff = currentZoom * currentFillScale
            val cx = rect.center.x
            val cy = rect.center.y
            val ux = (pt.x - cx - currentEffectivePan.x) / eff + cx
            val uy = (pt.y - cy - currentEffectivePan.y) / eff + cy
            val rawNx = (ux - rect.left) / rect.width.coerceAtLeast(1f)
            val rawNy = (uy - rect.top) / rect.height.coerceAtLeast(1f)
            return if (currentPlacedPopovers.isNotEmpty()) {
                Offset(rawNx, rawNy)
            } else {
                Offset(rawNx.coerceIn(0f, 1f), rawNy.coerceIn(0f, 1f))
            }
        }

        var activePointerPopoverId by remember(activeWindowId) { mutableStateOf(0) }

        fun dispatchMouseEvent(n: Offset, eventType: Int, button: Int, clickCount: Int) {
            val popovers = currentPlacedPopovers
            val hit: PlacedPopoverVisual? = when (eventType) {
                MOUSE_DOWN -> {
                    val found = popovers.asReversed().firstOrNull { p ->
                        n.x >= p.normLeft && n.x <= p.normRight && n.y >= p.normTop && n.y <= p.normBottom
                    }
                    activePointerPopoverId = found?.item?.windowId ?: 0
                    found
                }
                MOUSE_DRAG, MOUSE_UP -> {
                    val lockedId = activePointerPopoverId
                    if (eventType == MOUSE_UP) {
                        activePointerPopoverId = 0
                    }
                    if (lockedId != 0) {
                        popovers.firstOrNull { it.item.windowId == lockedId }
                    } else {
                        popovers.asReversed().firstOrNull { p ->
                            n.x >= p.normLeft && n.x <= p.normRight && n.y >= p.normTop && n.y <= p.normBottom
                        }
                    }
                }
                else -> popovers.asReversed().firstOrNull { p ->
                    n.x >= p.normLeft && n.x <= p.normRight && n.y >= p.normTop && n.y <= p.normBottom
                }
            }
            if (hit != null) {
                val lx = (((n.x - hit.normLeft) / (hit.normRight - hit.normLeft).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)) * hit.item.width
                val ly = (((n.y - hit.normTop) / (hit.normBottom - hit.normTop).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)) * hit.item.height
                viewModel.sendPopoverMouseDirect(
                    popoverWindowId = hit.item.windowId,
                    lx = lx,
                    ly = ly,
                    effectiveRelX = hit.effRelX,
                    effectiveRelY = hit.effRelY,
                    eventType = eventType,
                    button = button,
                    clickCount = clickCount
                )
                return
            }
            viewModel.sendMouseNormalized(n.x, n.y, eventType, button, clickCount)
        }

        fun dispatchScrollEvent(
            n: Offset,
            dx: Float,
            dy: Float,
            scrollPhase: Int = 0,
            momentumPhase: Int = 0,
            isContinuous: Boolean = true
        ) {
            val hit = currentPlacedPopovers.asReversed().firstOrNull { p ->
                n.x >= p.normLeft && n.x <= p.normRight && n.y >= p.normTop && n.y <= p.normBottom
            }
            if (hit != null) {
                val lx = ((n.x - hit.normLeft) / (hit.normRight - hit.normLeft).coerceAtLeast(0.0001f)) * hit.item.width
                val ly = ((n.y - hit.normTop) / (hit.normBottom - hit.normTop).coerceAtLeast(0.0001f)) * hit.item.height
                viewModel.sendPopoverScrollDirect(
                    hit.item.windowId,
                    lx,
                    ly,
                    dx,
                    dy,
                    scrollPhase,
                    momentumPhase,
                    isContinuous
                )
                return
            }
            viewModel.sendScrollNormalized(n.x, n.y, dx, dy, scrollPhase, momentumPhase, isContinuous)
        }

        val gestureScope = rememberCoroutineScope()
        var momentumJob by remember(activeWindowId) { mutableStateOf<Job?>(null) }
        var momentumAnchorNorm by remember(activeWindowId) { mutableStateOf(Offset(0.5f, 0.5f)) }

        fun stopMomentum(emitEnd: Boolean): Boolean {
            val activeJob = momentumJob
            val wasRunning = activeJob?.isActive == true
            activeJob?.cancel()
            momentumJob = null
            if (wasRunning && emitEnd) {
                dispatchScrollEvent(momentumAnchorNorm, 0f, 0f, scrollPhase = 0, momentumPhase = 3)
            }
            return wasRunning
        }

        fun startMomentum(anchor: Offset, initialVx: Float, initialVy: Float) {
            stopMomentum(emitEnd = false)
            momentumAnchorNorm = anchor
            momentumJob = gestureScope.launch {
                var vx = initialVx.toDouble()
                var vy = initialVy.toDouble()
                var lastNanos = 0L
                var firstTick = true
                while (isActive) {
                    val nowNanos = withFrameNanos { it }
                    val dt = if (lastNanos == 0L) {
                        1.0 / 60.0
                    } else {
                        ((nowNanos - lastNanos) / 1_000_000_000.0).coerceIn(1.0 / 240.0, 0.05)
                    }
                    lastNanos = nowNanos
                    val decay = Math.pow(0.95, dt * 60.0)
                    vx *= decay
                    vy *= decay
                    if (hypot(vx, vy) < 26.0) {
                        dispatchScrollEvent(anchor, 0f, 0f, scrollPhase = 0, momentumPhase = 3)
                        break
                    }
                    val phase = if (firstTick) 1 else 2
                    firstTick = false
                    dispatchScrollEvent(
                        anchor,
                        (vx * dt).toFloat(),
                        (vy * dt).toFloat(),
                        scrollPhase = 0,
                        momentumPhase = phase
                    )
                }
                momentumJob = null
            }
        }

        DisposableEffect(activeWindowId, touchMode) {
            if (touchMode != TouchMode.SNUG_TOUCH) {
                stopMomentum(emitEnd = true)
            }
            onDispose {
                stopMomentum(emitEnd = false)
            }
        }

        fun autoPanForTrackpadCursor(nextCursor: Offset) {
            val z = currentZoom
            if (z <= 1.03f && currentFillScale <= 1.03f) return
            val rect = currentBaseRect
            val cSize = currentContainerSize
            val eff = z * currentFillScale
            val sx = (rect.left + nextCursor.x * rect.width - rect.center.x) * eff + rect.center.x + currentPan.x
            val sy = (rect.top + nextCursor.y * rect.height - rect.center.y) * eff + rect.center.y + currentPan.y
            val mx = min(cSize.width * 0.16f, edgeMarginPx)
            val my = min(cSize.height * 0.16f, edgeMarginPx)
            val dx = when {
                sx < mx -> mx - sx
                sx > cSize.width - mx -> (cSize.width - mx) - sx
                else -> 0f
            }
            val dy = when {
                sy < my -> my - sy
                sy > cSize.height - my -> (cSize.height - my) - sy
                else -> 0f
            }
            if (dx != 0f || dy != 0f) {
                val updated = clampPanFor(currentPan + Offset(dx, dy), z)
                if (updated != currentPan) onZoomPanLatest(z, updated)
            }
        }

        LaunchedEffect(containerW, containerH, videoFitMode, zoom) {
            val clamped = clampPanFor(pan, zoom)
            if (clamped != pan) onZoomPanChanged(zoom, clamped)
        }

        val fittedWDp = with(density) { fittedW.toDp() }
        val fittedHDp = with(density) { fittedH.toDp() }

        // Main GPU TextureView + Floating kind == 2 Right-Click Menu / Popover TextureView Overlays.
        // Rendering the main video via TextureView (rather than a window-hole-punching SurfaceView) keeps the
        // decoded frame inside the exact same Compose graphicsLayer RenderNode matrix as popovers and MacCursorOverlay
        // across all zoom/pan levels with zero SurfaceFlinger offset.
        Box(
            modifier = Modifier
                .align(Alignment.Center)
                .size(width = fittedWDp, height = fittedHDp)
                .graphicsLayer {
                    scaleX = effectiveScale
                    scaleY = effectiveScale
                    translationX = effectivePan.x
                    translationY = effectivePan.y
                }
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    TextureView(ctx).apply {
                        isOpaque = true
                        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                            private var boundSurface: Surface? = null

                            override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                boundSurface?.release()
                                val s = Surface(st)
                                boundSurface = s
                                viewModel.attachVideoSurface(s)
                            }

                            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                viewModel.attachVideoSurface(null)
                                boundSurface?.release()
                                boundSurface = null
                                return true
                            }

                            override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                        }
                    }
                }
            )

            // Floating Popover / Context Menu GPU TextureView overlays (kind == 2).
            for (placed in placedPopovers) {
                val pop = placed.item
                val isPopReady = pop.windowId in popoverReadyIds
                key(pop.windowId) {
                    val popDecoder = remember(pop.windowId) { viewModel.getOrCreatePopoverDecoder(pop.windowId) }
                    DisposableEffect(pop.windowId) {
                        onDispose { popDecoder.attachSurface(null) }
                    }
                    val popLeftDp = with(density) { placed.leftPx.toDp() }
                    val popTopDp = with(density) { placed.topPx.toDp() }
                    val popWDp = with(density) { placed.widthPx.toDp() }
                    val popHDp = with(density) { placed.heightPx.toDp() }
                    val popShape = RoundedCornerShape(6.dp)
                    Box(
                        modifier = Modifier
                            .offset(x = popLeftDp, y = popTopDp)
                            .size(width = popWDp, height = popHDp)
                            .graphicsLayer { alpha = if (isPopReady) 1f else 0f }
                            .shadow(if (isPopReady) 8.dp else 0.dp, popShape)
                            .clip(popShape)
                            .border(0.75.dp, WsPopoverBorder, popShape)
                    ) {
                        AndroidView(
                            modifier = Modifier.fillMaxSize(),
                            factory = { ctx ->
                                TextureView(ctx).apply {
                                    isOpaque = false
                                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                                        private var boundSurface: Surface? = null

                                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                                            boundSurface?.release()
                                            val s = Surface(st)
                                            boundSurface = s
                                            popDecoder.attachSurface(s)
                                        }

                                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) = Unit

                                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                                            popDecoder.attachSurface(null)
                                            boundSurface?.release()
                                            boundSurface = null
                                            return true
                                        }

                                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                                    }
                                }
                            }
                        )
                    }
                }
            }
        }

        // Unified Multi-Touch Gesture Overlay + Physical Mouse Wheel & Hover Input
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerHoverIcon(hoverPointerIcon, overrideDescendants = true)
                .pointerInput(touchMode, activeWindowId) {
                    coroutineScope {
                        val wheelAccumulator = MouseWheelScrollAccumulator()
                        var wheelFlushJob: Job? = null
                        var latestWheelAnchor = Offset(0.5f, 0.5f)
                        var lastHoverMoveMs = 0L
                        var activeMouseButton: Int? = null
                        var mouseClickCount = 1
                        var lastMouseDownMs = 0L
                        var lastMouseDownPos = Offset.Zero
                        var lastMouseDownButton = -1

                        awaitPointerEventScope {
                            while (true) {
                                val event = awaitPointerEvent()
                                when (event.type) {
                                    PointerEventType.Scroll -> {
                                        val firstChange = event.changes.firstOrNull() ?: continue
                                        stopMomentum(emitEnd = true)

                                        var rawDx = 0f
                                        var rawDy = 0f
                                        for (change in event.changes) {
                                            rawDx += change.scrollDelta.x
                                            rawDy += change.scrollDelta.y
                                            change.consume()
                                        }
                                        if (rawDx == 0f && rawDy == 0f) continue

                                        latestWheelAnchor = if (touchMode == TouchMode.TRACKPAD) {
                                            viewModel.cursorPos.value
                                        } else {
                                            screenToNormalized(firstChange.position)
                                        }

                                        val nowMs = System.currentTimeMillis()
                                        wheelAccumulator.add(rawDx, rawDy, nowMs)
                                        val ready = wheelAccumulator.drainReady(nowMs, force = false)
                                        if (ready != null) {
                                            wheelFlushJob?.cancel()
                                            wheelFlushJob = null
                                            dispatchScrollEvent(
                                                latestWheelAnchor,
                                                ready.deltaX,
                                                ready.deltaY,
                                                scrollPhase = 0,
                                                momentumPhase = 0,
                                                isContinuous = false
                                            )
                                        } else if (wheelAccumulator.hasWholeLinePending() && wheelFlushJob?.isActive != true) {
                                            val waitMs = wheelAccumulator.remainingFlushDelayMs(nowMs)
                                            wheelFlushJob = launch {
                                                if (waitMs > 0L) delay(waitMs)
                                                val flushNow = System.currentTimeMillis()
                                                val pending = wheelAccumulator.drainReady(flushNow, force = true)
                                                if (pending != null) {
                                                    dispatchScrollEvent(
                                                        latestWheelAnchor,
                                                        pending.deltaX,
                                                        pending.deltaY,
                                                        scrollPhase = 0,
                                                        momentumPhase = 0,
                                                        isContinuous = false
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    PointerEventType.Press -> {
                                        val mouseChange = event.changes.firstOrNull { it.type == PointerType.Mouse }
                                            ?: continue
                                        stopMomentum(emitEnd = true)
                                        onHardwareFocusRequestedLatest()
                                        event.changes.forEach { if (it.type == PointerType.Mouse) it.consume() }

                                        val button = when {
                                            event.buttons.isSecondaryPressed -> BUTTON_RIGHT
                                            event.buttons.isTertiaryPressed -> BUTTON_MIDDLE
                                            event.buttons.isPrimaryPressed -> BUTTON_LEFT
                                            else -> BUTTON_LEFT
                                        }
                                        val nowMs = System.currentTimeMillis()
                                        val dist = hypot(
                                            (mouseChange.position.x - lastMouseDownPos.x).toDouble(),
                                            (mouseChange.position.y - lastMouseDownPos.y).toDouble()
                                        )
                                        mouseClickCount = if (button == lastMouseDownButton && nowMs - lastMouseDownMs < 360L && dist < 18.0) {
                                            (mouseClickCount + 1).coerceAtMost(3)
                                        } else {
                                            1
                                        }
                                        lastMouseDownMs = nowMs
                                        lastMouseDownPos = mouseChange.position
                                        lastMouseDownButton = button
                                        activeMouseButton = button

                                        val n = screenToNormalized(mouseChange.position)
                                        if (touchMode == TouchMode.TRACKPAD) {
                                            viewModel.updateCursorPos(n)
                                            autoPanForTrackpadCursor(n)
                                        }
                                        dispatchMouseEvent(n, MOUSE_MOVE, button, 0)
                                        dispatchMouseEvent(n, MOUSE_DOWN, button, mouseClickCount)
                                    }

                                    PointerEventType.Move -> {
                                        val mouseChange = event.changes.firstOrNull { it.type == PointerType.Mouse }
                                            ?: continue
                                        if (activeMouseButton != null || mouseChange.pressed) {
                                            event.changes.forEach { if (it.type == PointerType.Mouse) it.consume() }
                                            val btn = activeMouseButton ?: BUTTON_LEFT
                                            val n = screenToNormalized(mouseChange.position)
                                            if (touchMode == TouchMode.TRACKPAD) {
                                                viewModel.updateCursorPos(n)
                                                autoPanForTrackpadCursor(n)
                                            }
                                            dispatchMouseEvent(n, MOUSE_DRAG, btn, mouseClickCount)
                                            continue
                                        }
                                        val nowMs = System.currentTimeMillis()
                                        if (nowMs - lastHoverMoveMs < 16L) continue
                                        lastHoverMoveMs = nowMs

                                        val n = screenToNormalized(mouseChange.position)
                                        if (touchMode == TouchMode.TRACKPAD) {
                                            viewModel.updateCursorPos(n)
                                            autoPanForTrackpadCursor(n)
                                        }
                                        dispatchMouseEvent(n, MOUSE_MOVE, BUTTON_LEFT, 0)
                                    }

                                    PointerEventType.Release -> {
                                        val mouseChange = event.changes.firstOrNull { it.type == PointerType.Mouse }
                                        val btn = activeMouseButton
                                        if (mouseChange == null && btn == null) continue
                                        event.changes.forEach { if (it.type == PointerType.Mouse) it.consume() }
                                        val targetPos = mouseChange?.position ?: lastMouseDownPos
                                        val n = screenToNormalized(targetPos)
                                        dispatchMouseEvent(n, MOUSE_UP, btn ?: BUTTON_LEFT, mouseClickCount)
                                        if ((btn ?: BUTTON_LEFT) == BUTTON_LEFT && mouseClickCount == 1) {
                                            onSingleLeftTapLatest(n)
                                        }
                                        activeMouseButton = null
                                    }

                                    else -> Unit
                                }
                            }
                        }
                    }
                }
                .pointerInput(touchMode, activeWindowId) {
                    detectRemoteWorkspaceGestures(
                        touchMode = touchMode,
                        haptic = haptic,
                        getBaseRect = { currentBaseRect },
                        getZoom = { currentZoom },
                        getFillScale = { currentFillScale },
                        getPan = { currentPan },
                        getCursor = { viewModel.cursorPos.value },
                        getLogicalSize = { viewModel.currentLogicalSize() },
                        screenToNormalized = ::screenToNormalized,
                        onBrakeMomentumIfCoasting = { stopMomentum(emitEnd = true) },
                        onStartMomentum = { anchor, vx, vy -> startMomentum(anchor, vx, vy) },
                        onUpdateZoomPan = { newZoom, newPan ->
                            val z = newZoom.coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val p = if (z <= 1.01f && currentFillScale <= 1.01f) Offset.Zero else clampPanFor(newPan, z)
                            onZoomPanLatest(z, p)
                        },
                        onUpdateCursorAndAutoPan = { next ->
                            viewModel.updateCursorPos(next)
                            autoPanForTrackpadCursor(next)
                        },
                        onMove = { n -> dispatchMouseEvent(n, MOUSE_MOVE, BUTTON_LEFT, 0) },
                        onLeftClick = { n, clicks ->
                            dispatchMouseEvent(n, MOUSE_MOVE, BUTTON_LEFT, 0)
                            dispatchMouseEvent(n, MOUSE_DOWN, BUTTON_LEFT, clicks)
                            dispatchMouseEvent(n, MOUSE_UP, BUTTON_LEFT, clicks)
                            if (clicks == 1) {
                                onSingleLeftTapLatest(n)
                            } else {
                                onCancelPendingTapLatest()
                            }
                        },
                        onRightClick = { n ->
                            onCancelPendingTapLatest()
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            dispatchMouseEvent(n, MOUSE_MOVE, BUTTON_RIGHT, 0)
                            dispatchMouseEvent(n, MOUSE_DOWN, BUTTON_RIGHT, 1)
                            dispatchMouseEvent(n, MOUSE_UP, BUTTON_RIGHT, 1)
                            onTransientToastLatest(L10n.t("ws.toast_right_click"))
                        },
                        onDragStart = { n ->
                            onCancelPendingTapLatest()
                            dispatchMouseEvent(n, MOUSE_MOVE, BUTTON_LEFT, 0)
                            dispatchMouseEvent(n, MOUSE_DOWN, BUTTON_LEFT, 1)
                        },
                        onDragMove = { n -> dispatchMouseEvent(n, MOUSE_DRAG, BUTTON_LEFT, 1) },
                        onDragEnd = { n -> dispatchMouseEvent(n, MOUSE_UP, BUTTON_LEFT, 1) },
                        onScroll = { n, dx, dy, sPhase, mPhase ->
                            onCancelPendingTapLatest()
                            dispatchScrollEvent(n, dx, dy, sPhase, mPhase)
                        },
                        onThreeFingerTap = { onThreeFingerTapLatest() },
                        onThreeFingerVerticalSwipe = { onThreeFingerSwipeLatest(it) },
                        onVisualStateChange = { gestureVisual = it }
                    )
                }
        )

        // Direct-Touch / Snug-Touch Drag & Long-Press Ring
        if (touchMode != TouchMode.TRACKPAD && gestureVisual.directTouchRingPos != null) {
            val ringPos = gestureVisual.directTouchRingPos!!
            val ringColor = if (gestureVisual.isDragging) WsOnline else WsWarn
            Canvas(modifier = Modifier.fillMaxSize()) {
                val outerR = 22.dp.toPx()
                drawCircle(ringColor.copy(alpha = 0.2f), radius = outerR, center = ringPos)
                drawCircle(ringColor, radius = outerR, center = ringPos, style = Stroke(width = 2.dp.toPx()))
                drawCircle(Color.White, radius = 6.dp.toPx(), center = ringPos)
            }
        }

        if (touchMode == TouchMode.TRACKPAD) {
            MacCursorOverlay(
                cursorPos = cursorPos,
                cursorKind = cursorKind,
                videoRect = baseRect,
                effectiveScale = effectiveScale,
                pan = effectivePan,
                isDragging = gestureVisual.isDragging,
                isLongPressArmed = gestureVisual.isLongPressArmed
            )
        }

        if (telemetry.decodedFrames == 0L) {
            Surface(
                color = Color(0xCC121215),
                shape = RoundedCornerShape(8.dp),
                border = BorderStroke(0.5.dp, WsBorder),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(
                    text = tr("ws.waiting_keyframe"),
                    style = MaterialTheme.typography.bodySmall,
                    color = WsTextPrimary,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                )
            }
        }

        // Gesture status / transient toast badge
        val badgeText = gestureVisual.persistentBadge ?: transientToast
        AnimatedVisibility(
            visible = badgeText != null,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp)
        ) {
            badgeText?.let { label ->
                val dotColor = when {
                    gestureVisual.isDragging -> WsOnline
                    gestureVisual.isLongPressArmed -> WsWarn
                    else -> WsTextPrimary
                }
                Surface(
                    color = Color(0xE0121215),
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(0.5.dp, WsPopoverBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(6.dp).clip(CircleShape).background(dotColor))
                        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                    }
                }
            }
        }

        // Reset zoom pill
        if (zoom > 1.02f) {
            Surface(
                onClick = { onZoomPanChanged(1f, Offset.Zero) },
                color = Color(0xE01A1A20),
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(0.5.dp, WsPopoverBorder),
                modifier = Modifier.align(Alignment.BottomEnd).padding(12.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.ZoomOutMap, contentDescription = tr("ws.a11y_reset_zoom"), tint = WsTextPrimary, modifier = Modifier.size(13.dp))
                    Text(tr("ws.zoom_reset_btn", zoom), fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = WsTextPrimary)
                }
            }
        }

        if (showDebugHud) {
            DebugTelemetryHud(
                telemetry = telemetry,
                linkBadge = linkBadge,
                touchMode = touchMode,
                videoFitMode = videoFitMode,
                zoom = zoom,
                modifier = Modifier.align(Alignment.TopStart).padding(10.dp)
            )
        }
    }
}

private data class SnugScrollVelocitySample(
    val timeMs: Long,
    val dx: Float,
    val dy: Float
)

private suspend fun PointerInputScope.detectRemoteWorkspaceGestures(
    touchMode: TouchMode,
    haptic: HapticFeedback,
    getBaseRect: () -> Rect,
    getZoom: () -> Float,
    getFillScale: () -> Float,
    getPan: () -> Offset,
    getCursor: () -> Offset,
    getLogicalSize: () -> Pair<Float, Float>,
    screenToNormalized: (Offset) -> Offset,
    onBrakeMomentumIfCoasting: () -> Boolean,
    onStartMomentum: (Offset, Float, Float) -> Unit,
    onUpdateZoomPan: (Float, Offset) -> Unit,
    onUpdateCursorAndAutoPan: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onLeftClick: (Offset, Int) -> Unit,
    onRightClick: (Offset) -> Unit,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: (Offset) -> Unit,
    onScroll: (Offset, Float, Float, Int, Int) -> Unit,
    onThreeFingerTap: () -> Unit,
    onThreeFingerVerticalSwipe: (Boolean) -> Unit,
    onVisualStateChange: (GestureVisualState) -> Unit
) {
    val touchSlop = viewConfiguration.touchSlop
    val longPressArmMs = 300L
    val longPressRightClickMs = 420L
    val doubleTapTimeoutMs = 300L
    val doubleTapSlopPx = max(60f, touchSlop * 3f)
    val twoFingerTapMaxMs = 350L
    val twoFingerTapMaxMovePx = touchSlop * 1.6f
    val pinchLockThresholdPx = 22f
    val threeFingerTapMaxMs = 350L
    val threeFingerSwipeThresholdPx = max(48f, touchSlop * 2.4f)
    val useDirectPoint = (touchMode != TouchMode.TRACKPAD)

    var lastSingleTapTimeMs = 0L
    var lastSingleTapPos = Offset.Zero

    fun trackpadNextCursor(delta: Offset): Offset {
        val rect = getBaseRect()
        val sens = 1.35f / (getZoom() * getFillScale()).coerceAtLeast(1f)
        val cur = getCursor()
        return Offset(
            (cur.x + (delta.x * sens) / rect.width.coerceAtLeast(1f)).coerceIn(0f, 1f),
            (cur.y + (delta.y * sens) / rect.height.coerceAtLeast(1f)).coerceIn(0f, 1f)
        )
    }

    fun remoteScrollDeltaFromPx(deltaPx: Offset): Pair<Float, Float> {
        val (parentW, parentH) = getLogicalSize()
        val eff = (getZoom() * getFillScale()).coerceAtLeast(1f)
        val rect = getBaseRect()
        val hostW = (rect.width * eff).coerceAtLeast(1f)
        val hostH = (rect.height * eff).coerceAtLeast(1f)
        return (deltaPx.x * (parentW.coerceAtLeast(320f) / hostW)) to
            (deltaPx.y * (parentH.coerceAtLeast(240f) / hostH))
    }

    awaitEachGesture {
        val firstDown = awaitFirstDown(requireUnconsumed = false)
        val brakedMomentum = onBrakeMomentumIfCoasting()
        val downTimeMs = System.currentTimeMillis()
        val downPos = firstDown.position
        val firstPointerId: PointerId = firstDown.id

        val isDoubleTapCandidate = if (brakedMomentum) {
            false
        } else if (useDirectPoint) {
            (downTimeMs - lastSingleTapTimeMs) <= doubleTapTimeoutMs &&
                hypot((downPos.x - lastSingleTapPos.x).toDouble(), (downPos.y - lastSingleTapPos.y).toDouble()).toFloat() <= doubleTapSlopPx
        } else {
            (downTimeMs - lastSingleTapTimeMs) <= doubleTapTimeoutMs
        }

        var mode = GestureSubMode.PENDING_SINGLE
        var longPressArmed = false
        var rightClickArmed = false
        var lastSinglePos = downPos
        var currentDragNorm = if (useDirectPoint) screenToNormalized(downPos) else getCursor()
        var snugScrollAnchor = currentDragNorm
        val scrollSamples = ArrayList<SnugScrollVelocitySample>(16)

        var twoFingerEntered = false
        var initialSpan = 0f
        var twoFingerStartTimeMs = 0L
        var twoFingerStartCentroid = Offset.Zero
        var twoFingerTotalCentroidMove = 0f
        var twoFingerScrollStarted = false
        var secondFingerId: PointerId? = null
        var secondFingerDownTimeMs = 0L
        var secondFingerDownPos = Offset.Zero
        var secondFingerMaxDisp = 0f
        var secondFingerRightClickFired = false

        var threeFingerStartTimeMs = 0L
        var threeFingerTotalDeltaY = 0f
        var threeFingerTotalMove = 0f
        var threeFingerSwipeTriggered = false

        fun clearVisual() = onVisualStateChange(GestureVisualState())

        fun recordScrollSample(nowMs: Long, rdx: Float, rdy: Float) {
            scrollSamples.add(SnugScrollVelocitySample(nowMs, rdx, rdy))
            if (scrollSamples.size > 6) {
                val cutoff = nowMs - 120L
                while (scrollSamples.isNotEmpty() && scrollSamples.first().timeMs < cutoff) {
                    scrollSamples.removeAt(0)
                }
            }
        }

        try {
            while (true) {
                val event = if (mode == GestureSubMode.PENDING_SINGLE && !rightClickArmed) {
                    val targetMs = if (!longPressArmed) longPressArmMs else longPressRightClickMs
                    val remaining = (targetMs - (System.currentTimeMillis() - downTimeMs)).coerceAtLeast(1L)
                    val awaited = withTimeoutOrNull(remaining) { awaitPointerEvent() }
                    if (awaited == null) {
                        if (!longPressArmed) {
                            longPressArmed = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onVisualStateChange(
                                GestureVisualState(
                                    persistentBadge = L10n.t("ws.badge_drag_ready"),
                                    isLongPressArmed = true,
                                    directTouchRingPos = if (useDirectPoint) lastSinglePos else null
                                )
                            )
                        } else {
                            rightClickArmed = true
                            onVisualStateChange(
                                GestureVisualState(
                                    persistentBadge = L10n.t("ws.badge_drag_or_right"),
                                    isLongPressArmed = true,
                                    directTouchRingPos = if (useDirectPoint) lastSinglePos else null
                                )
                            )
                        }
                        continue
                    }
                    awaited
                } else {
                    awaitPointerEvent()
                }

                val now = System.currentTimeMillis()
                val pressed = event.changes.filter { it.pressed && it.type != PointerType.Mouse && !it.isConsumed }

                if (pressed.isEmpty()) {
                    when (mode) {
                        GestureSubMode.SNUG_SINGLE_SCROLL -> {
                            onScroll(snugScrollAnchor, 0f, 0f, 4, 0)
                            val lastSample = scrollSamples.lastOrNull()
                            if (lastSample != null && (now - lastSample.timeMs) <= 68L) {
                                val recent = scrollSamples.filter { (now - it.timeMs) <= 105L }
                                val first = recent.firstOrNull()
                                if (first != null) {
                                    val spanSec = ((now - first.timeMs).coerceAtLeast(16L)) / 1000.0
                                    var vx = recent.sumOf { it.dx.toDouble() } / spanSec
                                    var vy = recent.sumOf { it.dy.toDouble() } / spanSec
                                    if (abs(vy) > abs(vx) * 2.6) vx = 0.0
                                    else if (abs(vx) > abs(vy) * 2.6) vy = 0.0
                                    val speed = hypot(vx, vy)
                                    if (speed >= 175.0) {
                                        val maxSpeed = 4200.0
                                        if (speed > maxSpeed) {
                                            val r = maxSpeed / speed
                                            vx *= r
                                            vy *= r
                                        }
                                        onStartMomentum(snugScrollAnchor, vx.toFloat(), vy.toFloat())
                                    }
                                }
                            }
                            scrollSamples.clear()
                            lastSingleTapTimeMs = 0L
                        }
                        GestureSubMode.REMOTE_DRAG -> {
                            onDragEnd(currentDragNorm)
                            lastSingleTapTimeMs = 0L
                        }
                        GestureSubMode.PENDING_SINGLE -> {
                            val heldMs = now - downTimeMs
                            val anchor = if (useDirectPoint) screenToNormalized(lastSinglePos) else getCursor()
                            when {
                                heldMs >= longPressRightClickMs -> { onRightClick(anchor); lastSingleTapTimeMs = 0L }
                                brakedMomentum -> { lastSingleTapTimeMs = 0L }
                                isDoubleTapCandidate -> { onLeftClick(anchor, 2); lastSingleTapTimeMs = 0L }
                                else -> { onLeftClick(anchor, 1); lastSingleTapTimeMs = now; lastSingleTapPos = lastSinglePos }
                            }
                        }
                        GestureSubMode.TWO_FINGER_PENDING -> {
                            val elapsed = now - twoFingerStartTimeMs
                            if (!secondFingerRightClickFired && elapsed <= twoFingerTapMaxMs && twoFingerTotalCentroidMove <= twoFingerTapMaxMovePx) {
                                val anchor = if (useDirectPoint) screenToNormalized(twoFingerStartCentroid) else getCursor()
                                onRightClick(anchor)
                            }
                        }
                        GestureSubMode.TWO_FINGER_SCROLL -> {
                            if (twoFingerScrollStarted) {
                                val anchor = if (useDirectPoint) screenToNormalized(twoFingerStartCentroid) else getCursor()
                                onScroll(anchor, 0f, 0f, 4, 0)
                            }
                        }
                        GestureSubMode.THREE_FINGER -> {
                            if (!threeFingerSwipeTriggered && (now - threeFingerStartTimeMs) <= threeFingerTapMaxMs && threeFingerTotalMove <= touchSlop * 2.4f) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onThreeFingerTap()
                            }
                        }
                        else -> Unit
                    }
                    clearVisual()
                    break
                }

                if (pressed.size >= 3) {
                    if (mode == GestureSubMode.REMOTE_DRAG) onDragEnd(currentDragNorm)
                    if (mode == GestureSubMode.SNUG_SINGLE_SCROLL) onScroll(snugScrollAnchor, 0f, 0f, 4, 0)
                    if (mode != GestureSubMode.THREE_FINGER) {
                        mode = GestureSubMode.THREE_FINGER
                        threeFingerStartTimeMs = now
                        threeFingerTotalDeltaY = 0f
                        threeFingerTotalMove = 0f
                        threeFingerSwipeTriggered = false
                        clearVisual()
                    } else {
                        val panChange = event.calculatePan()
                        threeFingerTotalDeltaY += panChange.y
                        threeFingerTotalMove += hypot(panChange.x.toDouble(), panChange.y.toDouble()).toFloat()
                        if (!threeFingerSwipeTriggered && abs(threeFingerTotalDeltaY) >= threeFingerSwipeThresholdPx) {
                            threeFingerSwipeTriggered = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            onThreeFingerVerticalSwipe(threeFingerTotalDeltaY > 0f)
                        }
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                    continue
                }

                if (mode == GestureSubMode.THREE_FINGER) {
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                    continue
                }

                if (pressed.size == 2) {
                    if (mode == GestureSubMode.REMOTE_DRAG) onDragEnd(currentDragNorm)
                    if (mode == GestureSubMode.SNUG_SINGLE_SCROLL) onScroll(snugScrollAnchor, 0f, 0f, 4, 0)
                    val p0 = pressed[0].position
                    val p1 = pressed[1].position
                    val span = hypot((p1.x - p0.x).toDouble(), (p1.y - p0.y).toDouble()).toFloat()
                    val centroid = Offset((p0.x + p1.x) / 2f, (p0.y + p1.y) / 2f)

                    if (!twoFingerEntered || (mode != GestureSubMode.TWO_FINGER_PENDING && mode != GestureSubMode.TWO_FINGER_PINCH && mode != GestureSubMode.TWO_FINGER_SCROLL)) {
                        twoFingerEntered = true
                        mode = GestureSubMode.TWO_FINGER_PENDING
                        initialSpan = span
                        twoFingerStartTimeMs = now
                        twoFingerStartCentroid = centroid
                        twoFingerTotalCentroidMove = 0f
                        twoFingerScrollStarted = false
                        secondFingerRightClickFired = false
                        val sec = pressed.firstOrNull { it.id != firstPointerId } ?: pressed[1]
                        secondFingerId = sec.id
                        secondFingerDownTimeMs = now
                        secondFingerDownPos = sec.position
                        secondFingerMaxDisp = 0f
                        clearVisual()
                        event.changes.forEach { if (it.positionChanged()) it.consume() }
                        continue
                    }

                    pressed.firstOrNull { it.id == secondFingerId }?.let { sec ->
                        val disp = hypot((sec.position.x - secondFingerDownPos.x).toDouble(), (sec.position.y - secondFingerDownPos.y).toDouble()).toFloat()
                        if (disp > secondFingerMaxDisp) secondFingerMaxDisp = disp
                    }

                    val zoomChange = event.calculateZoom()
                    val panChange = event.calculatePan()
                    twoFingerTotalCentroidMove += hypot(panChange.x.toDouble(), panChange.y.toDouble()).toFloat()
                    val spanDelta = abs(span - initialSpan)

                    if (mode == GestureSubMode.TWO_FINGER_PENDING) {
                        if (spanDelta > pinchLockThresholdPx) mode = GestureSubMode.TWO_FINGER_PINCH
                        else if (twoFingerTotalCentroidMove > touchSlop * 1.15f) mode = GestureSubMode.TWO_FINGER_SCROLL
                    }

                    when (mode) {
                        GestureSubMode.TWO_FINGER_PINCH -> {
                            val curZ = getZoom()
                            val nextZ = (curZ * zoomChange).coerceIn(MIN_ZOOM, MAX_ZOOM)
                            val ratio = if (curZ > 0f) nextZ / curZ else 1f
                            val rel = centroid - getBaseRect().center
                            onUpdateZoomPan(nextZ, (getPan() - rel) * ratio + rel + panChange)
                            onVisualStateChange(GestureVisualState(persistentBadge = L10n.t("ws.badge_zoom", nextZ)))
                        }
                        GestureSubMode.TWO_FINGER_SCROLL -> if (panChange != Offset.Zero) {
                            // Option A: in Touch Fit mode when zoomed in (> 1.03x), 2-finger pan pans viewport!
                            if (touchMode == TouchMode.SNUG_TOUCH && getZoom() > 1.03f) {
                                onUpdateZoomPan(getZoom(), getPan() + panChange)
                            } else {
                                val anchor = if (useDirectPoint) screenToNormalized(centroid) else getCursor()
                                val phase = if (!twoFingerScrollStarted) {
                                    twoFingerScrollStarted = true
                                    1
                                } else {
                                    2
                                }
                                onScroll(anchor, panChange.x * 0.75f, panChange.y * 0.75f, phase, 0)
                            }
                        }
                        else -> Unit
                    }
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                    continue
                }

                // 1 finger active
                val change = pressed.first()
                if (mode == GestureSubMode.TWO_FINGER_PENDING) {
                    if (change.id == firstPointerId && !secondFingerRightClickFired &&
                        (now - secondFingerDownTimeMs) <= twoFingerTapMaxMs &&
                        secondFingerMaxDisp <= twoFingerTapMaxMovePx
                    ) {
                        val anchor = if (useDirectPoint) screenToNormalized(change.position) else getCursor()
                        onRightClick(anchor)
                        secondFingerRightClickFired = true
                        mode = GestureSubMode.CONSUMED_WAIT_UP
                        clearVisual()
                    }
                    lastSinglePos = change.position
                    if (change.positionChanged()) change.consume()
                    continue
                }

                if (mode == GestureSubMode.TWO_FINGER_PINCH || mode == GestureSubMode.TWO_FINGER_SCROLL || mode == GestureSubMode.CONSUMED_WAIT_UP) {
                    if (mode == GestureSubMode.TWO_FINGER_SCROLL && twoFingerScrollStarted) {
                        val anchor = if (useDirectPoint) screenToNormalized(change.position) else getCursor()
                        onScroll(anchor, 0f, 0f, 4, 0)
                        twoFingerScrollStarted = false
                    }
                    mode = GestureSubMode.CONSUMED_WAIT_UP
                    clearVisual()
                    if (change.positionChanged()) change.consume()
                    continue
                }

                val curPos = change.position
                val delta = curPos - lastSinglePos
                lastSinglePos = curPos

                when (mode) {
                    GestureSubMode.PENDING_SINGLE -> {
                        val dist = hypot((curPos.x - downPos.x).toDouble(), (curPos.y - downPos.y).toDouble()).toFloat()
                        if (dist > touchSlop) {
                            val startDrag = longPressArmed || isDoubleTapCandidate || (touchMode == TouchMode.DIRECT_TOUCH && getZoom() <= 1.03f)
                            if (startDrag) {
                                mode = GestureSubMode.REMOTE_DRAG
                                if (!longPressArmed) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                if (useDirectPoint) {
                                    val startN = screenToNormalized(downPos)
                                    val moveN = screenToNormalized(curPos)
                                    currentDragNorm = moveN
                                    onDragStart(startN)
                                    onDragMove(moveN)
                                    onVisualStateChange(GestureVisualState(L10n.t("ws.badge_dragging"), isDragging = true, directTouchRingPos = curPos))
                                } else {
                                    val startC = getCursor()
                                    val nextC = trackpadNextCursor(curPos - downPos)
                                    currentDragNorm = nextC
                                    onDragStart(startC)
                                    onUpdateCursorAndAutoPan(nextC)
                                    onDragMove(nextC)
                                    onVisualStateChange(GestureVisualState(L10n.t("ws.badge_dragging"), isDragging = true))
                                }
                            } else if (touchMode == TouchMode.SNUG_TOUCH) {
                                mode = GestureSubMode.SNUG_SINGLE_SCROLL
                                clearVisual()
                                snugScrollAnchor = screenToNormalized(downPos)
                                scrollSamples.clear()
                                val (rdx, rdy) = remoteScrollDeltaFromPx(curPos - downPos)
                                recordScrollSample(now, rdx, rdy)
                                onMove(snugScrollAnchor)
                                onScroll(snugScrollAnchor, rdx, rdy, 1, 0)
                            } else if (touchMode == TouchMode.DIRECT_TOUCH) {
                                mode = GestureSubMode.VIEWPORT_PAN
                                clearVisual()
                                onUpdateZoomPan(getZoom(), getPan() + (curPos - downPos))
                            } else {
                                mode = GestureSubMode.TRACKPAD_MOVE
                                clearVisual()
                                val nextC = trackpadNextCursor(curPos - downPos)
                                onUpdateCursorAndAutoPan(nextC)
                                onMove(nextC)
                            }
                            change.consume()
                        }
                    }
                    GestureSubMode.SNUG_SINGLE_SCROLL -> if (delta != Offset.Zero) {
                        val (rdx, rdy) = remoteScrollDeltaFromPx(delta)
                        recordScrollSample(now, rdx, rdy)
                        onScroll(snugScrollAnchor, rdx, rdy, 2, 0)
                        change.consume()
                    }
                    GestureSubMode.REMOTE_DRAG -> if (delta != Offset.Zero) {
                        if (useDirectPoint) {
                            val nextN = screenToNormalized(curPos)
                            currentDragNorm = nextN
                            onDragMove(nextN)
                            onVisualStateChange(GestureVisualState(L10n.t("ws.badge_dragging"), isDragging = true, directTouchRingPos = curPos))
                        } else {
                            val nextC = trackpadNextCursor(delta)
                            currentDragNorm = nextC
                            onUpdateCursorAndAutoPan(nextC)
                            onDragMove(nextC)
                        }
                        change.consume()
                    }
                    GestureSubMode.VIEWPORT_PAN -> if (delta != Offset.Zero) {
                        onUpdateZoomPan(getZoom(), getPan() + delta)
                        change.consume()
                    }
                    GestureSubMode.TRACKPAD_MOVE -> if (delta != Offset.Zero) {
                        val nextC = trackpadNextCursor(delta)
                        onUpdateCursorAndAutoPan(nextC)
                        onMove(nextC)
                        change.consume()
                    }
                    else -> Unit
                }
            }
        } finally {
            clearVisual()
        }
    }
}

@Composable
private fun MacCursorOverlay(
    cursorPos: Offset,
    cursorKind: String,
    videoRect: Rect,
    effectiveScale: Float,
    pan: Offset,
    isDragging: Boolean = false,
    isLongPressArmed: Boolean = false
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val x = (videoRect.left + cursorPos.x * videoRect.width - videoRect.center.x) * effectiveScale + videoRect.center.x + pan.x
        val y = (videoRect.top + cursorPos.y * videoRect.height - videoRect.center.y) * effectiveScale + videoRect.center.y + pan.y

        if (isDragging || isLongPressArmed) {
            val halo = if (isDragging) WsOnline else WsWarn
            val r = 15.dp.toPx()
            drawCircle(halo.copy(alpha = 0.24f), radius = r, center = Offset(x, y))
            drawCircle(halo, radius = r, center = Offset(x, y), style = Stroke(width = 2.dp.toPx()))
        }

        when (cursorKind.lowercase()) {
            "ibeam", "text" -> {
                val h = 18.dp.toPx()
                val s = 4.dp.toPx()
                drawLine(Color.White, Offset(x, y - h / 2f), Offset(x, y + h / 2f), strokeWidth = 4.5f, cap = StrokeCap.Round)
                drawLine(Color.Black, Offset(x, y - h / 2f), Offset(x, y + h / 2f), strokeWidth = 2.2f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(x - s, y - h / 2f), Offset(x + s, y - h / 2f), strokeWidth = 4f)
                drawLine(Color.Black, Offset(x - s, y - h / 2f), Offset(x + s, y - h / 2f), strokeWidth = 2f)
                drawLine(Color.White, Offset(x - s, y + h / 2f), Offset(x + s, y + h / 2f), strokeWidth = 4f)
                drawLine(Color.Black, Offset(x - s, y + h / 2f), Offset(x + s, y + h / 2f), strokeWidth = 2f)
            }
            "pointing_hand", "hand", "pointer" -> {
                val s = 17.5.dp.toPx()
                val path = Path().apply {
                    moveTo(x, y)
                    lineTo(x, y + s)
                    lineTo(x + s * 0.32f, y + s * 0.72f)
                    lineTo(x + s * 0.56f, y + s * 1.08f)
                    lineTo(x + s * 0.74f, y + s * 0.96f)
                    lineTo(x + s * 0.50f, y + s * 0.62f)
                    lineTo(x + s * 0.85f, y + s * 0.58f)
                    close()
                }
                drawPath(path, Color.Black)
                drawPath(path, Color.White, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
                val dotR = 2.6.dp.toPx()
                drawCircle(Color.White, radius = dotR + 1.dp.toPx(), center = Offset(x, y))
                drawCircle(WsOnline, radius = dotR, center = Offset(x, y))
            }
            else -> {
                val s = 18.dp.toPx()
                val path = Path().apply {
                    moveTo(x, y)
                    lineTo(x, y + s)
                    lineTo(x + s * 0.32f, y + s * 0.72f)
                    lineTo(x + s * 0.56f, y + s * 1.08f)
                    lineTo(x + s * 0.74f, y + s * 0.96f)
                    lineTo(x + s * 0.50f, y + s * 0.62f)
                    lineTo(x + s * 0.85f, y + s * 0.58f)
                    close()
                }
                drawPath(path, Color.Black)
                drawPath(path, Color.White, style = Stroke(width = 2.2f, join = StrokeJoin.Round))
            }
        }
    }
}

@Composable
private fun DebugTelemetryHud(
    telemetry: VideoTelemetry,
    linkBadge: String,
    touchMode: TouchMode,
    videoFitMode: VideoFitMode,
    zoom: Float,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xCC121215),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(0.5.dp, WsPopoverBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val dispW = if (telemetry.actualWidth > 0) telemetry.actualWidth else telemetry.width
            val dispH = if (telemetry.actualHeight > 0) telemetry.actualHeight else telemetry.height
            Text(
                text = "${telemetry.codec}  ${dispW}×${dispH}  ${telemetry.fps} FPS",
                color = WsOnline,
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = tr("ws.hud_stats", telemetry.bitrateMbps, telemetry.decodedFrames, touchMode.label, videoFitMode.label),
                color = WsTextPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
            Text(
                text = buildString {
                    append(linkBadge.ifBlank { "Link: -" })
                    if (zoom > 1.01f) append(String.format(Locale.US, " · %.1fx", zoom))
                },
                color = WsTextMuted,
                fontFamily = FontFamily.Monospace,
                fontSize = 10.sp
            )
        }
    }
}

private const val IME_SENTINEL = "\u200B\u200B\u200B\u200B"

/**
 * Compact bottom-right floating pill hovering above the system soft keyboard for one-tap expansion
 * of the auxiliary shortcut panel (`Esc / Tab / ⌘ / F1–F12`) or dismissing the soft keyboard.
 */
@Composable
private fun FloatingShortcutTriggerPill(
    onExpandShortcuts: () -> Unit,
    onDismissIme: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xDC16161C),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(0.75.dp, WsPopoverBorder),
        shadowElevation = 8.dp,
        modifier = modifier.height(30.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onExpandShortcuts)
                    .padding(start = 9.dp, end = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Keyboard,
                    contentDescription = tr("kbd.a11y_toggle_aux"),
                    tint = WsTextPrimary,
                    modifier = Modifier.size(13.5.dp)
                )
                Text(
                    text = tr("kbd.shortcuts_pill"),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = WsTextPrimary,
                    maxLines = 1
                )
                Icon(
                    imageVector = Icons.Rounded.KeyboardArrowUp,
                    contentDescription = null,
                    tint = WsTextMuted,
                    modifier = Modifier.size(12.dp)
                )
            }

            Box(
                modifier = Modifier
                    .width(0.5.dp)
                    .height(14.dp)
                    .background(WsDivider)
            )

            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .clickable(onClick = onDismissIme)
                    .padding(horizontal = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.KeyboardHide,
                    contentDescription = tr("kbd.a11y_hide_ime"),
                    tint = WsTextMuted,
                    modifier = Modifier.size(14.5.dp)
                )
            }
        }
    }
}

/**
 * Invisible native EditText responder that connects directly to the system IME (Chinese Pinyin,
 * English, Emoji, Swipe, Voice) without displaying any text input box:
 * - Committed text is streamed immediately to the remote host.
 * - Pressing Backspace (⌫) even with no pending text deletes characters directly on the remote host
 *   by maintaining a 4-char zero-width-space sentinel buffer below any active IME composition.
 */
@Composable
private fun DirectRemoteImeHost(
    imeRequested: Boolean,
    imeRequestSeq: Long,
    hardwareCaptureActive: Boolean,
    hardwareFocusRequestSeq: Long,
    isMacHost: Boolean,
    hasShortcutModifiersActive: Boolean,
    onCommitText: (String) -> Unit,
    onBackspace: (isRepeat: Boolean) -> Unit,
    onKeyTap: (keyCode: Int, isRepeat: Boolean) -> Unit,
    onShortcutTap: (keyCode: Int, modifiers: Int) -> Unit,
    onKeyEvent: (keyCode: Int, isDown: Boolean, isRepeat: Boolean, explicitModifiers: Int?) -> Unit,
    onComposingPreviewChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnCommit by rememberUpdatedState(onCommitText)
    val currentOnBackspace by rememberUpdatedState(onBackspace)
    val currentOnKeyTap by rememberUpdatedState(onKeyTap)
    val currentOnShortcutTap by rememberUpdatedState(onShortcutTap)
    val currentOnKeyEvent by rememberUpdatedState(onKeyEvent)
    val currentOnComposing by rememberUpdatedState(onComposingPreviewChanged)

    var hostEditText by remember { mutableStateOf<DirectRemoteImeEditText?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            hostEditText?.let { et ->
                et.releaseAllActiveHardwarePresses()
                val imm = et.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                imm?.hideSoftInputFromWindow(et.windowToken, 0)
                et.clearFocus()
            }
            currentOnComposing("")
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            DirectRemoteImeEditText(ctx).apply {
                this.isMacHost = isMacHost
                this.hasShortcutModifiersActive = hasShortcutModifiersActive
                onCommitCallback = { currentOnCommit(it) }
                onBackspaceCallback = { currentOnBackspace(it) }
                onKeyTapCallback = { code, rep -> currentOnKeyTap(code, rep) }
                onShortcutTapCallback = { code, mods -> currentOnShortcutTap(code, mods) }
                onKeyEventCallback = { code, down, rep, mods -> currentOnKeyEvent(code, down, rep, mods) }
                onComposingCallback = { currentOnComposing(it) }
                hostEditText = this
            }
        },
        update = { et ->
            et.isMacHost = isMacHost
            et.hasShortcutModifiersActive = hasShortcutModifiersActive
            et.onCommitCallback = { currentOnCommit(it) }
            et.onBackspaceCallback = { currentOnBackspace(it) }
            et.onKeyTapCallback = { code, rep -> currentOnKeyTap(code, rep) }
            et.onShortcutTapCallback = { code, mods -> currentOnShortcutTap(code, mods) }
            et.onKeyEventCallback = { code, down, rep, mods -> currentOnKeyEvent(code, down, rep, mods) }
            et.onComposingCallback = { currentOnComposing(it) }

            if (imeRequested) {
                et.showSoftInputOnFocus = true
                if (et.lastShownSeq != imeRequestSeq || !et.hasFocus()) {
                    et.lastShownSeq = imeRequestSeq
                    et.wasRequested = true
                    et.post {
                        if (!et.hasFocus()) {
                            et.requestFocus()
                        }
                        et.ensureCursorAtEndIfIdle()
                        val imm = et.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.showSoftInput(et, 0)
                    }
                }
            } else if (hardwareCaptureActive) {
                et.showSoftInputOnFocus = false
                if (et.wasRequested) {
                    et.wasRequested = false
                    et.lastHardwareFocusSeq = hardwareFocusRequestSeq
                    et.post {
                        val imm = et.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                        imm?.hideSoftInputFromWindow(et.windowToken, 0)
                        if (!et.hasFocus()) {
                            et.requestFocus()
                        }
                        et.ensureCursorAtEndIfIdle()
                    }
                } else if (!et.hasFocus() || et.lastHardwareFocusSeq != hardwareFocusRequestSeq) {
                    et.lastHardwareFocusSeq = hardwareFocusRequestSeq
                    et.post {
                        if (!et.hasFocus()) {
                            et.requestFocus()
                        }
                        et.ensureCursorAtEndIfIdle()
                    }
                }
            } else if (et.wasRequested || et.hasFocus()) {
                et.wasRequested = false
                et.showSoftInputOnFocus = true
                et.post {
                    val imm = et.context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
                    imm?.hideSoftInputFromWindow(et.windowToken, 0)
                    et.clearFocus()
                }
            }
        }
    )
}

private class DirectRemoteImeEditText(context: Context) : EditText(context) {
    var isMacHost: Boolean = true
    var hasShortcutModifiersActive: Boolean = false
    var onCommitCallback: ((String) -> Unit)? = null
    var onBackspaceCallback: ((Boolean) -> Unit)? = null
    var onKeyTapCallback: ((Int, Boolean) -> Unit)? = null
    var onShortcutTapCallback: ((Int, Int) -> Unit)? = null
    var onKeyEventCallback: ((Int, Boolean, Boolean, Int?) -> Unit)? = null
    var onComposingCallback: ((String) -> Unit)? = null

    var lastShownSeq: Long = -1L
    var lastHardwareFocusSeq: Long = -1L
    var wasRequested: Boolean = false
    private var internalMutation: Boolean = false
    private var batchEditDepth: Int = 0
    private var committedPrefixLen: Int = 0
    private val activeHardwarePresses = mutableMapOf<Int, Pair<Int, Int>>()

    fun releaseAllActiveHardwarePresses() {
        if (activeHardwarePresses.isEmpty()) return
        val entries = activeHardwarePresses.values.toList()
        activeHardwarePresses.clear()
        for ((macCode, downMods) in entries) {
            onKeyEventCallback?.invoke(macCode, false, false, if (downMods != 0) downMods else null)
        }
    }

    private fun isComposingNow(): Boolean {
        val s = text ?: return false
        val cs = BaseInputConnection.getComposingSpanStart(s)
        val ce = BaseInputConnection.getComposingSpanEnd(s)
        return cs >= 0 && ce > cs
    }

    private fun extractMacModifiers(event: KeyEvent): Int = resolveHardwareMacModifiers(
        shiftPressed = event.isShiftPressed,
        ctrlPressed = event.isCtrlPressed,
        altPressed = event.isAltPressed,
        metaPressed = event.isMetaPressed,
        mapCtrlToMacCommand = isMacHost
    )

    private fun mapSpecialAndroidKeyCode(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_DEL -> MacKeyCodes.DELETE
        KeyEvent.KEYCODE_FORWARD_DEL -> MacKeyCodes.FORWARD_DELETE
        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> MacKeyCodes.RETURN
        KeyEvent.KEYCODE_SPACE -> MacKeyCodes.SPACE
        KeyEvent.KEYCODE_TAB -> MacKeyCodes.TAB
        KeyEvent.KEYCODE_ESCAPE -> MacKeyCodes.ESCAPE
        KeyEvent.KEYCODE_DPAD_LEFT -> MacKeyCodes.LEFT
        KeyEvent.KEYCODE_DPAD_RIGHT -> MacKeyCodes.RIGHT
        KeyEvent.KEYCODE_DPAD_UP -> MacKeyCodes.UP
        KeyEvent.KEYCODE_DPAD_DOWN -> MacKeyCodes.DOWN
        KeyEvent.KEYCODE_MOVE_HOME -> MacKeyCodes.HOME
        KeyEvent.KEYCODE_MOVE_END -> MacKeyCodes.END
        KeyEvent.KEYCODE_PAGE_UP -> MacKeyCodes.PAGE_UP
        KeyEvent.KEYCODE_PAGE_DOWN -> MacKeyCodes.PAGE_DOWN
        KeyEvent.KEYCODE_F1 -> MacKeyCodes.F1
        KeyEvent.KEYCODE_F2 -> MacKeyCodes.F2
        KeyEvent.KEYCODE_F3 -> MacKeyCodes.F3
        KeyEvent.KEYCODE_F4 -> MacKeyCodes.F4
        KeyEvent.KEYCODE_F5 -> MacKeyCodes.F5
        KeyEvent.KEYCODE_F6 -> MacKeyCodes.F6
        KeyEvent.KEYCODE_F7 -> MacKeyCodes.F7
        KeyEvent.KEYCODE_F8 -> MacKeyCodes.F8
        KeyEvent.KEYCODE_F9 -> MacKeyCodes.F9
        KeyEvent.KEYCODE_F10 -> MacKeyCodes.F10
        KeyEvent.KEYCODE_F11 -> MacKeyCodes.F11
        KeyEvent.KEYCODE_F12 -> MacKeyCodes.F12
        else -> null
    }

    private fun mapShortcutAndroidKeyCode(keyCode: Int): Int? = when (keyCode) {
        KeyEvent.KEYCODE_A -> MacKeyCodes.A
        KeyEvent.KEYCODE_B -> MacKeyCodes.B
        KeyEvent.KEYCODE_C -> MacKeyCodes.C
        KeyEvent.KEYCODE_D -> MacKeyCodes.D
        KeyEvent.KEYCODE_E -> MacKeyCodes.E
        KeyEvent.KEYCODE_F -> MacKeyCodes.F
        KeyEvent.KEYCODE_G -> MacKeyCodes.G
        KeyEvent.KEYCODE_H -> MacKeyCodes.H
        KeyEvent.KEYCODE_I -> MacKeyCodes.I
        KeyEvent.KEYCODE_J -> MacKeyCodes.J
        KeyEvent.KEYCODE_K -> MacKeyCodes.K
        KeyEvent.KEYCODE_L -> MacKeyCodes.L
        KeyEvent.KEYCODE_M -> MacKeyCodes.M
        KeyEvent.KEYCODE_N -> MacKeyCodes.N
        KeyEvent.KEYCODE_O -> MacKeyCodes.O
        KeyEvent.KEYCODE_P -> MacKeyCodes.P
        KeyEvent.KEYCODE_Q -> MacKeyCodes.Q
        KeyEvent.KEYCODE_R -> MacKeyCodes.R
        KeyEvent.KEYCODE_S -> MacKeyCodes.S
        KeyEvent.KEYCODE_T -> MacKeyCodes.T
        KeyEvent.KEYCODE_U -> MacKeyCodes.U
        KeyEvent.KEYCODE_V -> MacKeyCodes.V
        KeyEvent.KEYCODE_W -> MacKeyCodes.W
        KeyEvent.KEYCODE_X -> MacKeyCodes.X
        KeyEvent.KEYCODE_Y -> MacKeyCodes.Y
        KeyEvent.KEYCODE_Z -> MacKeyCodes.Z
        KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_NUMPAD_0 -> MacKeyCodes.NUM_0
        KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_NUMPAD_1 -> MacKeyCodes.NUM_1
        KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_NUMPAD_2 -> MacKeyCodes.NUM_2
        KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_NUMPAD_3 -> MacKeyCodes.NUM_3
        KeyEvent.KEYCODE_4, KeyEvent.KEYCODE_NUMPAD_4 -> MacKeyCodes.NUM_4
        KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_NUMPAD_5 -> MacKeyCodes.NUM_5
        KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_NUMPAD_6 -> MacKeyCodes.NUM_6
        KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_NUMPAD_7 -> MacKeyCodes.NUM_7
        KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_NUMPAD_8 -> MacKeyCodes.NUM_8
        KeyEvent.KEYCODE_9, KeyEvent.KEYCODE_NUMPAD_9 -> MacKeyCodes.NUM_9
        KeyEvent.KEYCODE_SPACE -> MacKeyCodes.SPACE
        KeyEvent.KEYCODE_MINUS, KeyEvent.KEYCODE_NUMPAD_SUBTRACT -> MacKeyCodes.MINUS
        KeyEvent.KEYCODE_EQUALS, KeyEvent.KEYCODE_NUMPAD_EQUALS -> MacKeyCodes.EQUAL
        KeyEvent.KEYCODE_LEFT_BRACKET -> MacKeyCodes.LEFT_BRACKET
        KeyEvent.KEYCODE_RIGHT_BRACKET -> MacKeyCodes.RIGHT_BRACKET
        KeyEvent.KEYCODE_BACKSLASH -> MacKeyCodes.BACKSLASH
        KeyEvent.KEYCODE_SEMICOLON -> MacKeyCodes.SEMICOLON
        KeyEvent.KEYCODE_APOSTROPHE -> MacKeyCodes.QUOTE
        KeyEvent.KEYCODE_GRAVE -> MacKeyCodes.GRAVE
        KeyEvent.KEYCODE_COMMA -> MacKeyCodes.COMMA
        KeyEvent.KEYCODE_PERIOD, KeyEvent.KEYCODE_NUMPAD_DOT -> MacKeyCodes.PERIOD
        KeyEvent.KEYCODE_SLASH, KeyEvent.KEYCODE_NUMPAD_DIVIDE -> MacKeyCodes.SLASH
        else -> null
    }

    private fun handlePhysicalKeyEvent(event: KeyEvent): Boolean {
        val action = event.action
        if (action != KeyEvent.ACTION_DOWN && action != KeyEvent.ACTION_UP) return false
        val isFromHardware = (event.device?.isVirtual == false) ||
            ((event.source and InputDevice.SOURCE_KEYBOARD) == InputDevice.SOURCE_KEYBOARD)
        if (!isFromHardware) return false

        val mods = extractMacModifiers(event)
        val hasCmdCtrlAlt = (mods and (MacModifiers.CONTROL or MacModifiers.OPTION or MacModifiers.COMMAND)) != 0
        if (isComposingNow() && !hasCmdCtrlAlt) {
            return false
        }

        val isDown = (action == KeyEvent.ACTION_DOWN)
        val isRepeat = event.repeatCount > 0
        val explicitMods: Int? = if (mods != 0) mods else null

        if (!isDown) {
            val tracked = activeHardwarePresses.remove(event.keyCode)
            if (tracked != null) {
                val (macCode, downMods) = tracked
                onKeyEventCallback?.invoke(macCode, false, false, if (downMods != 0) downMods else null)
                return true
            }
            // If ACTION_DOWN of a special key (e.g. Space, Backspace, Enter, Arrows, Tab, Esc) was
            // consumed by the Android IME to select/delete a candidate and the IME is now idle on
            // ACTION_UP, absorb the orphan ACTION_UP so focus never escapes and nothing leaks remotely.
            if (mapSpecialAndroidKeyCode(event.keyCode) != null) {
                return true
            }
            return false
        }

        val special = mapSpecialAndroidKeyCode(event.keyCode)
        if (special != null) {
            if (isDown) {
                resetToSentinel()
                activeHardwarePresses[event.keyCode] = special to mods
            }
            onKeyEventCallback?.invoke(special, isDown, isRepeat, explicitMods)
            return true
        }
        if (isDown && hasCmdCtrlAlt) {
            val code = mapShortcutAndroidKeyCode(event.keyCode)
            if (code != null) {
                resetToSentinel()
                activeHardwarePresses[event.keyCode] = code to mods
                onKeyEventCallback?.invoke(code, true, isRepeat, mods)
                return true
            }
        }
        return false
    }

    private fun dispatchContextMenuShortcut(id: Int): Boolean {
        val shortcut = resolveContextMenuShortcut(id, isMacHost) ?: return false
        resetToSentinel()
        onShortcutTapCallback?.invoke(shortcut.first, shortcut.second)
        return true
    }

    override fun dispatchKeyEventPreIme(event: KeyEvent): Boolean {
        // Never intercept ACTION_DOWN before the Android IME (`ImeInputStage`)! External-keyboard
        // Chinese IMEs hold uncommitted Pinyin inside their own candidate bar without a composing
        // span on EditText, so they must receive Space, Backspace, Enter, Esc, Arrows, and 1..9 first.
        // Only release keys here whose ACTION_DOWN was already declined by the IME and tracked.
        if (shouldReleaseTrackedKeyPreIme(event.action, activeHardwarePresses.containsKey(event.keyCode))) {
            val tracked = activeHardwarePresses.remove(event.keyCode)
            if (tracked != null) {
                val (macCode, downMods) = tracked
                onKeyEventCallback?.invoke(macCode, false, false, if (downMods != 0) downMods else null)
                return true
            }
        }
        return super.dispatchKeyEventPreIme(event)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (handlePhysicalKeyEvent(event)) {
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onTextContextMenuItem(id: Int): Boolean {
        if (dispatchContextMenuShortcut(id)) {
            return true
        }
        return super.onTextContextMenuItem(id)
    }

    init {
        background = null
        isCursorVisible = false
        setPadding(0, 0, 0, 0)
        textSize = 1f
        setTextColor(android.graphics.Color.TRANSPARENT)
        isFocusable = true
        isFocusableInTouchMode = true
        isSingleLine = false
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE
        imeOptions = EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_ACTION_NONE
        resetToSentinel()

        addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) = Unit
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) = Unit
            override fun afterTextChanged(s: Editable?) {
                flushCommittedTextIfIdle(s)
            }
        })
    }

    private fun flushCommittedTextIfIdle(s: Editable?) {
        if (internalMutation || batchEditDepth > 0 || s == null) return
        val compStart = BaseInputConnection.getComposingSpanStart(s)
        val compEnd = BaseInputConnection.getComposingSpanEnd(s)
        if (hasShortcutModifiersActive && compStart >= 0 && compEnd == compStart + 1 && compStart < s.length) {
            val ch = s[compStart]
            if (MacKeyCodes.shortcutKeyAndShift(ch) != null) {
                resetToSentinel()
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager)?.restartInput(this)
                onComposingCallback?.invoke("")
                onCommitCallback?.invoke(ch.toString())
                return
            }
        }
        val diff = evaluateSentinelBufferDiff(
            rawText = s.toString(),
            compStart = compStart,
            compEnd = compEnd,
            committedPrefixLen = committedPrefixLen,
            sentinelLen = IME_SENTINEL.length
        )
        committedPrefixLen = diff.nextCommittedPrefixLen
        onComposingCallback?.invoke(diff.composingPreview)

        if (diff.shouldResetToSentinel) {
            resetToSentinel()
        }
        if (diff.commitDelta.isNotEmpty()) {
            onCommitCallback?.invoke(diff.commitDelta)
        } else if (diff.backspaceCount > 0) {
            for (i in 0 until diff.backspaceCount) {
                onBackspaceCallback?.invoke(i > 0 || diff.backspaceCount > 1)
            }
        }
    }

    fun resetToSentinel() {
        internalMutation = true
        committedPrefixLen = 0
        try {
            val editable = text
            if (editable != null) {
                // Mutate the Editable in-place instead of calling setText(), which invokes
                // InputMethodManager.restartInput() and aborts active Android voice dictation.
                BaseInputConnection.removeComposingSpans(editable)
                if (editable.toString() != IME_SENTINEL) {
                    editable.replace(0, editable.length, IME_SENTINEL)
                }
                setSelection(IME_SENTINEL.length)
            } else {
                setText(IME_SENTINEL)
                setSelection(IME_SENTINEL.length)
            }
        } finally {
            internalMutation = false
        }
    }

    fun ensureCursorAtEndIfIdle() {
        val s = text ?: return
        val compStart = BaseInputConnection.getComposingSpanStart(s)
        if (compStart < 0 && selectionStart != s.length) {
            internalMutation = true
            try {
                setSelection(s.length)
            } finally {
                internalMutation = false
            }
        }
    }

    override fun onSelectionChanged(selStart: Int, selEnd: Int) {
        super.onSelectionChanged(selStart, selEnd)
        if (internalMutation) return
        val s = text ?: return
        val compStart = BaseInputConnection.getComposingSpanStart(s)
        if (compStart < 0 && (selStart != s.length || selEnd != s.length)) {
            internalMutation = true
            try {
                setSelection(s.length)
            } finally {
                internalMutation = false
            }
        }
    }

    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? {
        val base = super.onCreateInputConnection(outAttrs) ?: return null
        outAttrs.imeOptions = outAttrs.imeOptions or EditorInfo.IME_FLAG_NO_EXTRACT_UI or EditorInfo.IME_ACTION_NONE
        return object : InputConnectionWrapper(base, true) {
            override fun performContextMenuAction(id: Int): Boolean {
                if (dispatchContextMenuShortcut(id)) {
                    return true
                }
                return super.performContextMenuAction(id)
            }

            private fun isComposingNow(): Boolean {
                val s = text ?: return false
                val cs = BaseInputConnection.getComposingSpanStart(s)
                val ce = BaseInputConnection.getComposingSpanEnd(s)
                return cs >= 0 && ce > cs
            }

            override fun beginBatchEdit(): Boolean {
                val ok = super.beginBatchEdit()
                if (ok) batchEditDepth++
                return ok
            }

            override fun endBatchEdit(): Boolean {
                if (batchEditDepth > 0) batchEditDepth--
                val ok = super.endBatchEdit()
                if (batchEditDepth == 0) {
                    flushCommittedTextIfIdle(text)
                }
                return ok
            }

            override fun performEditorAction(editorAction: Int): Boolean {
                if (!isComposingNow()) {
                    flushCommittedTextIfIdle(text)
                    resetToSentinel()
                    onKeyTapCallback?.invoke(MacKeyCodes.RETURN, false)
                    return true
                }
                return super.performEditorAction(editorAction)
            }

            override fun finishComposingText(): Boolean {
                val result = super.finishComposingText()
                // Voice IMEs often stream via setComposingText() and finalize via finishComposingText(),
                // which strips the composing span without firing TextWatcher.afterTextChanged().
                flushCommittedTextIfIdle(text)
                return result
            }

            override fun commitText(textToCommit: CharSequence?, newCursorPosition: Int): Boolean {
                val result = super.commitText(textToCommit, newCursorPosition)
                flushCommittedTextIfIdle(text)
                return result
            }

            override fun sendKeyEvent(event: KeyEvent): Boolean {
                if (!isComposingNow()) {
                    val isRepeat = event.repeatCount > 0
                    when (event.keyCode) {
                        KeyEvent.KEYCODE_DEL -> {
                            if (event.action == KeyEvent.ACTION_DOWN) {
                                resetToSentinel()
                                onBackspaceCallback?.invoke(isRepeat)
                            }
                            return true
                        }
                        KeyEvent.KEYCODE_FORWARD_DEL -> {
                            if (event.action == KeyEvent.ACTION_DOWN) {
                                resetToSentinel()
                                onKeyTapCallback?.invoke(MacKeyCodes.FORWARD_DELETE, isRepeat)
                            }
                            return true
                        }
                        KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                            if (event.action == KeyEvent.ACTION_DOWN) {
                                resetToSentinel()
                                onKeyTapCallback?.invoke(MacKeyCodes.RETURN, isRepeat)
                            }
                            return true
                        }
                        KeyEvent.KEYCODE_SPACE -> {
                            if (event.action == KeyEvent.ACTION_DOWN) {
                                resetToSentinel()
                                onKeyTapCallback?.invoke(MacKeyCodes.SPACE, isRepeat)
                            }
                            return true
                        }
                        KeyEvent.KEYCODE_TAB -> {
                            if (event.action == KeyEvent.ACTION_DOWN) {
                                resetToSentinel()
                                onKeyTapCallback?.invoke(MacKeyCodes.TAB, isRepeat)
                            }
                            return true
                        }
                        KeyEvent.KEYCODE_ESCAPE -> {
                            if (event.action == KeyEvent.ACTION_DOWN) {
                                resetToSentinel()
                                onKeyTapCallback?.invoke(MacKeyCodes.ESCAPE, false)
                            }
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_LEFT -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.LEFT, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.RIGHT, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_UP -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.UP, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_DPAD_DOWN -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.DOWN, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_MOVE_HOME -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.HOME, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_MOVE_END -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.END, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_PAGE_UP -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.PAGE_UP, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_PAGE_DOWN -> {
                            if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.PAGE_DOWN, isRepeat)
                            return true
                        }
                        KeyEvent.KEYCODE_F1 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F1, false); return true }
                        KeyEvent.KEYCODE_F2 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F2, false); return true }
                        KeyEvent.KEYCODE_F3 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F3, false); return true }
                        KeyEvent.KEYCODE_F4 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F4, false); return true }
                        KeyEvent.KEYCODE_F5 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F5, false); return true }
                        KeyEvent.KEYCODE_F6 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F6, false); return true }
                        KeyEvent.KEYCODE_F7 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F7, false); return true }
                        KeyEvent.KEYCODE_F8 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F8, false); return true }
                        KeyEvent.KEYCODE_F9 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F9, false); return true }
                        KeyEvent.KEYCODE_F10 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F10, false); return true }
                        KeyEvent.KEYCODE_F11 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F11, false); return true }
                        KeyEvent.KEYCODE_F12 -> { if (event.action == KeyEvent.ACTION_DOWN) onKeyTapCallback?.invoke(MacKeyCodes.F12, false); return true }
                    }
                }
                return super.sendKeyEvent(event)
            }
        }
    }
}

private enum class SimKeyPage(private val labelKey: String?) {
    MAIN("kbd.page_main"),
    COMBOS("kbd.page_combos"),
    FKEYS(null);

    val label: String get() = labelKey?.let { L10n.t(it) } ?: "F1-F12"
}

private data class SimComboDef(
    val keyHint: String,
    val subtitleKey: String,
    val keyCode: Int,
    val modifiers: Int
)

private val SimComboRows: List<List<SimComboDef>> = listOf(
    listOf(
        SimComboDef("⌘A", "kbd.select_all", MacKeyCodes.A, MacModifiers.COMMAND),
        SimComboDef("⌘S", "kbd.save", MacKeyCodes.S, MacModifiers.COMMAND),
        SimComboDef("⌘F", "kbd.find", MacKeyCodes.F, MacModifiers.COMMAND),
        SimComboDef("⌘R", "kbd.refresh", MacKeyCodes.R, MacModifiers.COMMAND)
    ),
    listOf(
        SimComboDef("⌘T", "kbd.new_tab", MacKeyCodes.T, MacModifiers.COMMAND),
        SimComboDef("⌘W", "kbd.close_win", MacKeyCodes.W, MacModifiers.COMMAND),
        SimComboDef("⌘N", "kbd.new_doc", MacKeyCodes.N, MacModifiers.COMMAND),
        SimComboDef("⌘Space", "kbd.search", MacKeyCodes.SPACE, MacModifiers.COMMAND)
    ),
    listOf(
        SimComboDef("⌘Tab", "kbd.switch_app", MacKeyCodes.TAB, MacModifiers.COMMAND),
        SimComboDef("⌃←", "kbd.left_space", MacKeyCodes.LEFT, MacModifiers.CONTROL),
        SimComboDef("⌃→", "kbd.right_space", MacKeyCodes.RIGHT, MacModifiers.CONTROL),
        SimComboDef("⌃↑", "kbd.mission_ctrl", MacKeyCodes.UP, MacModifiers.CONTROL)
    )
)

@Composable
private fun MacKeyboardAndImeDock(
    isImeActive: Boolean,
    composingPreview: String,
    stickyModifiers: Int,
    lockedModifiers: Int,
    onBeginModifierHold: (Int) -> Unit,
    onEndModifierHold: (Int) -> Unit,
    onClearStickyModifiers: () -> Unit,
    onSendKeyTap: (keyCode: Int, explicitModifiers: Int?, isRepeat: Boolean, preserveSticky: Boolean) -> Unit,
    onToggleIme: () -> Unit,
    onCloseDock: () -> Unit
) {
    var isExpanded by rememberSaveable { mutableStateOf(true) }
    var activePage by rememberSaveable { mutableStateOf(SimKeyPage.MAIN) }

    Column(modifier = Modifier.fillMaxWidth().background(WsBarBg)) {
        HorizontalDivider(thickness = 0.5.dp, color = WsDivider)

        // Optional live Pinyin composition preview pill when collapsed
        if (!isExpanded && composingPreview.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = tr("kbd.composing", composingPreview),
                    fontSize = 11.5.sp,
                    color = WsOnline,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        if (!isExpanded) {
            // Collapsed compact 1-row quick bar (full-width, large tap targets, no scrolling needed)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                SimKeyCap(
                    label = "Esc",
                    modifier = Modifier.weight(1.05f),
                    height = 36.dp,
                    onTrigger = { rep -> onSendKeyTap(MacKeyCodes.ESCAPE, null, rep, false) }
                )
                SimKeyCap(
                    label = "Tab",
                    modifier = Modifier.weight(1.05f),
                    height = 36.dp,
                    onTrigger = { rep -> onSendKeyTap(MacKeyCodes.TAB, null, rep, false) }
                )
                SimKeyCap(
                    label = "⌘",
                    active = (stickyModifiers and MacModifiers.COMMAND) != 0,
                    locked = (lockedModifiers and MacModifiers.COMMAND) != 0,
                    modifier = Modifier.weight(0.95f),
                    height = 36.dp,
                    onRelease = { onEndModifierHold(MacModifiers.COMMAND) },
                    onTrigger = { onBeginModifierHold(MacModifiers.COMMAND) }
                )
                SimKeyCap(
                    label = "⌃",
                    active = (stickyModifiers and MacModifiers.CONTROL) != 0,
                    locked = (lockedModifiers and MacModifiers.CONTROL) != 0,
                    modifier = Modifier.weight(0.95f),
                    height = 36.dp,
                    onRelease = { onEndModifierHold(MacModifiers.CONTROL) },
                    onTrigger = { onBeginModifierHold(MacModifiers.CONTROL) }
                )
                SimKeyCap(
                    label = "⌥",
                    active = (stickyModifiers and MacModifiers.OPTION) != 0,
                    locked = (lockedModifiers and MacModifiers.OPTION) != 0,
                    modifier = Modifier.weight(0.95f),
                    height = 36.dp,
                    onRelease = { onEndModifierHold(MacModifiers.OPTION) },
                    onTrigger = { onBeginModifierHold(MacModifiers.OPTION) }
                )
                SimKeyCap(
                    label = "⇧",
                    active = (stickyModifiers and MacModifiers.SHIFT) != 0,
                    locked = (lockedModifiers and MacModifiers.SHIFT) != 0,
                    modifier = Modifier.weight(0.95f),
                    height = 36.dp,
                    onRelease = { onEndModifierHold(MacModifiers.SHIFT) },
                    onTrigger = { onBeginModifierHold(MacModifiers.SHIFT) }
                )
                SimKeyCap(
                    label = "⌫",
                    repeatable = true,
                    modifier = Modifier.weight(1.05f),
                    height = 36.dp,
                    onRelease = onClearStickyModifiers,
                    onTrigger = { rep -> onSendKeyTap(MacKeyCodes.DELETE, null, rep, true) }
                )
                // Toggle system soft keyboard up/down
                Surface(
                    onClick = onToggleIme,
                    color = if (isImeActive) WsTextPrimary else WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, if (isImeActive) WsTextPrimary else WsPopoverBorder),
                    modifier = Modifier.weight(1.05f).height(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isImeActive) Icons.Rounded.KeyboardHide else Icons.Rounded.Keyboard,
                            contentDescription = if (isImeActive) tr("kbd.a11y_hide_ime") else tr("kbd.a11y_show_ime"),
                            tint = if (isImeActive) WsBg else WsTextPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
                // Expand to multi-row dock
                Surface(
                    onClick = { isExpanded = true },
                    color = WsElevatedBg,
                    shape = RoundedCornerShape(7.dp),
                    border = BorderStroke(0.5.dp, WsPopoverBorder),
                    modifier = Modifier.weight(1.25f).height(36.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(tr("kbd.expand"), fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                        Icon(
                            imageVector = Icons.Rounded.KeyboardArrowUp,
                            contentDescription = tr("kbd.a11y_expand"),
                            tint = WsTextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        } else {
            // Expanded multi-row Mac auxiliary keyboard
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Header control bar: Page switcher + Pinyin preview + [输入法] + [收起] + [关闭]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    SimKeyPage.entries.forEach { page ->
                        val selected = (activePage == page)
                        Surface(
                            onClick = { activePage = page },
                            color = if (selected) WsActiveTabBg else Color.Transparent,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.5.dp, if (selected) WsPopoverBorder else WsBorder)
                        ) {
                            Text(
                                text = page.label,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (selected) WsTextPrimary else WsTextMuted,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    if (composingPreview.isNotBlank()) {
                        Text(
                            text = composingPreview,
                            fontSize = 11.sp,
                            color = WsOnline,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f).padding(horizontal = 4.dp)
                        )
                    } else {
                        Spacer(Modifier.weight(1f))
                    }

                    // System IME soft keyboard toggle
                    Surface(
                        onClick = onToggleIme,
                        color = if (isImeActive) WsTextPrimary else WsElevatedBg,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.5.dp, if (isImeActive) WsTextPrimary else WsPopoverBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = if (isImeActive) Icons.Rounded.KeyboardHide else Icons.Rounded.Keyboard,
                                contentDescription = null,
                                tint = if (isImeActive) WsBg else WsTextPrimary,
                                modifier = Modifier.size(13.5.dp)
                            )
                            Text(
                                text = if (isImeActive) tr("kbd.hide_ime_short") else tr("kbd.show_ime_short"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (isImeActive) WsBg else WsTextPrimary
                            )
                        }
                    }

                    // Collapse to 1-row
                    Surface(
                        onClick = { isExpanded = false },
                        color = WsElevatedBg,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(0.5.dp, WsBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(tr("kbd.collapse"), fontSize = 11.sp, color = WsTextPrimary)
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowDown,
                                contentDescription = tr("kbd.a11y_collapse"),
                                tint = WsTextMuted,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    // Close entire dock
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .clickable(onClick = onCloseDock),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = tr("kbd.a11y_close_dock"),
                            tint = WsTextMuted,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }

                when (activePage) {
                    SimKeyPage.MAIN -> {
                        // Row 1: Esc | Tab | Space | ⌫ | ⌦ | ⏎
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SimKeyCap(
                                label = "Esc",
                                modifier = Modifier.weight(1f),
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.ESCAPE, null, rep, false) }
                            )
                            SimKeyCap(
                                label = "Tab",
                                modifier = Modifier.weight(1f),
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.TAB, null, rep, false) }
                            )
                            SimKeyCap(
                                label = tr("kbd.space"),
                                repeatable = true,
                                modifier = Modifier.weight(1.85f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.SPACE, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "⌫",
                                repeatable = true,
                                modifier = Modifier.weight(1.1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.DELETE, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "⌦",
                                repeatable = true,
                                modifier = Modifier.weight(0.95f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.FORWARD_DELETE, null, rep, true) }
                            )
                            SimKeyCap(
                                label = tr("kbd.return"),
                                emphasized = true,
                                modifier = Modifier.weight(1.25f),
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.RETURN, null, rep, false) }
                            )
                        }

                        // Row 2: ⌘ | ⌃ | ⌥ | ⇧ | Home | PgUp | ↑ | End (8 equal columns)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SimKeyCap(
                                label = "⌘",
                                subtitle = "Cmd",
                                active = (stickyModifiers and MacModifiers.COMMAND) != 0,
                                locked = (lockedModifiers and MacModifiers.COMMAND) != 0,
                                modifier = Modifier.weight(1f),
                                onRelease = { onEndModifierHold(MacModifiers.COMMAND) },
                                onTrigger = { onBeginModifierHold(MacModifiers.COMMAND) }
                            )
                            SimKeyCap(
                                label = "⌃",
                                subtitle = "Ctrl",
                                active = (stickyModifiers and MacModifiers.CONTROL) != 0,
                                locked = (lockedModifiers and MacModifiers.CONTROL) != 0,
                                modifier = Modifier.weight(1f),
                                onRelease = { onEndModifierHold(MacModifiers.CONTROL) },
                                onTrigger = { onBeginModifierHold(MacModifiers.CONTROL) }
                            )
                            SimKeyCap(
                                label = "⌥",
                                subtitle = "Opt",
                                active = (stickyModifiers and MacModifiers.OPTION) != 0,
                                locked = (lockedModifiers and MacModifiers.OPTION) != 0,
                                modifier = Modifier.weight(1f),
                                onRelease = { onEndModifierHold(MacModifiers.OPTION) },
                                onTrigger = { onBeginModifierHold(MacModifiers.OPTION) }
                            )
                            SimKeyCap(
                                label = "⇧",
                                subtitle = "Shift",
                                active = (stickyModifiers and MacModifiers.SHIFT) != 0,
                                locked = (lockedModifiers and MacModifiers.SHIFT) != 0,
                                modifier = Modifier.weight(1f),
                                onRelease = { onEndModifierHold(MacModifiers.SHIFT) },
                                onTrigger = { onBeginModifierHold(MacModifiers.SHIFT) }
                            )
                            SimKeyCap(
                                label = "Home",
                                modifier = Modifier.weight(1f),
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.HOME, null, rep, false) }
                            )
                            SimKeyCap(
                                label = "PgUp",
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.PAGE_UP, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "↑",
                                emphasized = true,
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.UP, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "End",
                                modifier = Modifier.weight(1f),
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.END, null, rep, false) }
                            )
                        }

                        // Row 3: ⌘C | ⌘V | ⌘X | ⌘Z | PgDn | ← | ↓ | → (Inverted-T arrow cluster aligned with ↑ above!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SimKeyCap(
                                label = "⌘C",
                                subtitle = tr("kbd.copy"),
                                modifier = Modifier.weight(1f),
                                onTrigger = { onSendKeyTap(MacKeyCodes.C, MacModifiers.COMMAND, false, false) }
                            )
                            SimKeyCap(
                                label = "⌘V",
                                subtitle = tr("kbd.paste"),
                                modifier = Modifier.weight(1f),
                                onTrigger = { onSendKeyTap(MacKeyCodes.V, MacModifiers.COMMAND, false, false) }
                            )
                            SimKeyCap(
                                label = "⌘X",
                                subtitle = tr("kbd.cut"),
                                modifier = Modifier.weight(1f),
                                onTrigger = { onSendKeyTap(MacKeyCodes.X, MacModifiers.COMMAND, false, false) }
                            )
                            SimKeyCap(
                                label = "⌘Z",
                                subtitle = tr("kbd.undo"),
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.Z, MacModifiers.COMMAND, rep, false) }
                            )
                            SimKeyCap(
                                label = "PgDn",
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.PAGE_DOWN, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "←",
                                emphasized = true,
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.LEFT, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "↓",
                                emphasized = true,
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.DOWN, null, rep, true) }
                            )
                            SimKeyCap(
                                label = "→",
                                emphasized = true,
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onRelease = onClearStickyModifiers,
                                onTrigger = { rep -> onSendKeyTap(MacKeyCodes.RIGHT, null, rep, true) }
                            )
                        }
                    }

                    SimKeyPage.COMBOS -> {
                        SimComboRows.forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                rowItems.forEach { item ->
                                    SimKeyCap(
                                        label = item.keyHint,
                                        subtitle = tr(item.subtitleKey),
                                        modifier = Modifier.weight(1f),
                                        onTrigger = { onSendKeyTap(item.keyCode, item.modifiers, false, false) }
                                    )
                                }
                            }
                        }
                    }

                    SimKeyPage.FKEYS -> {
                        val fRow1 = listOf(
                            "F1" to MacKeyCodes.F1, "F2" to MacKeyCodes.F2, "F3" to MacKeyCodes.F3,
                            "F4" to MacKeyCodes.F4, "F5" to MacKeyCodes.F5, "F6" to MacKeyCodes.F6
                        )
                        val fRow2 = listOf(
                            "F7" to MacKeyCodes.F7, "F8" to MacKeyCodes.F8, "F9" to MacKeyCodes.F9,
                            "F10" to MacKeyCodes.F10, "F11" to MacKeyCodes.F11, "F12" to MacKeyCodes.F12
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            fRow1.forEach { (lbl, code) ->
                                SimKeyCap(
                                    label = lbl,
                                    modifier = Modifier.weight(1f),
                                    onTrigger = { onSendKeyTap(code, null, false, false) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            fRow2.forEach { (lbl, code) ->
                                SimKeyCap(
                                    label = lbl,
                                    modifier = Modifier.weight(1f),
                                    onTrigger = { onSendKeyTap(code, null, false, false) }
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            SimKeyCap(
                                label = "⌘[",
                                subtitle = tr("kbd.back"),
                                modifier = Modifier.weight(1f),
                                onTrigger = { onSendKeyTap(MacKeyCodes.LEFT_BRACKET, MacModifiers.COMMAND, false, false) }
                            )
                            SimKeyCap(
                                label = "⌘]",
                                subtitle = tr("kbd.forward"),
                                modifier = Modifier.weight(1f),
                                onTrigger = { onSendKeyTap(MacKeyCodes.RIGHT_BRACKET, MacModifiers.COMMAND, false, false) }
                            )
                            SimKeyCap(
                                label = "⌘⇧Z",
                                subtitle = tr("kbd.redo"),
                                repeatable = true,
                                modifier = Modifier.weight(1f),
                                onTrigger = { rep ->
                                    onSendKeyTap(MacKeyCodes.Z, MacModifiers.COMMAND or MacModifiers.SHIFT, rep, false)
                                }
                            )
                            SimKeyCap(
                                label = "⌘Q",
                                subtitle = tr("kbd.quit_app"),
                                modifier = Modifier.weight(1f),
                                onTrigger = { onSendKeyTap(MacKeyCodes.Q, MacModifiers.COMMAND, false, false) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SimKeyCap(
    label: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    active: Boolean = false,
    locked: Boolean = false,
    emphasized: Boolean = false,
    repeatable: Boolean = false,
    height: androidx.compose.ui.unit.Dp = 39.dp,
    onRelease: (() -> Unit)? = null,
    onTrigger: (isRepeat: Boolean) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    val repeatScope = rememberCoroutineScope()
    val currentOnTrigger by rememberUpdatedState(onTrigger)
    val currentOnRelease by rememberUpdatedState(onRelease)
    var isPressed by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (isPressed) {
                isPressed = false
                currentOnRelease?.invoke()
            }
        }
    }

    val bgColor = when {
        active -> WsTextPrimary
        isPressed -> Color(0xFF3A3A44)
        emphasized -> WsElevatedBg
        else -> WsKeycapBg
    }
    val borderColor = when {
        locked -> WsOnline
        active -> WsTextPrimary
        isPressed -> WsTextMuted
        emphasized -> WsPopoverBorder
        else -> Color(0xFF32323A)
    }
    val fgColor = if (active) WsBg else WsTextPrimary
    val subColor = if (active) WsBg.copy(alpha = 0.72f) else WsTextMuted

    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(7.dp))
            .background(bgColor)
            .border(if (locked) 1.25.dp else 0.5.dp, borderColor, RoundedCornerShape(7.dp))
            .pointerInput(repeatable) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    currentOnTrigger(false)
                    val repeatJob = if (repeatable) {
                        repeatScope.launch {
                            delay(360L)
                            while (true) {
                                currentOnTrigger(true)
                                delay(55L)
                            }
                        }
                    } else {
                        null
                    }
                    try {
                        // Track `down.id` directly until physical lift so slight thumb roll while holding ⌘/⌃/⌥/⇧
                        // never aborts the hold early via bounds-checking `waitForUpOrCancellation()`.
                        while (true) {
                            val event = awaitPointerEvent()
                            val tracked = event.changes.firstOrNull { it.id == down.id }
                            if (tracked == null || !tracked.pressed) break
                        }
                    } finally {
                        repeatJob?.cancel()
                        isPressed = false
                        currentOnRelease?.invoke()
                    }
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (locked) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(5.5.dp)
                    .clip(CircleShape)
                    .background(WsOnline)
            )
        }
        if (subtitle != null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = label,
                    fontSize = 11.5.sp,
                    lineHeight = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = fgColor,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    lineHeight = 10.sp,
                    color = subColor,
                    maxLines = 1
                )
            }
        } else {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = fgColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun GestureGuideDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = WsCardBg,
        title = { Text(tr("gesture.title"), style = MaterialTheme.typography.titleMedium, color = WsTextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val items = listOf(
                    tr("gesture.g1_t") to tr("gesture.g1_d"),
                    tr("gesture.g2_t") to tr("gesture.g2_d"),
                    tr("gesture.g3_t") to tr("gesture.g3_d"),
                    tr("gesture.g4_t") to tr("gesture.g4_d"),
                    tr("gesture.g5_t") to tr("gesture.g5_d"),
                    tr("gesture.g6_t") to tr("gesture.g6_d")
                )
                items.forEach { (gesture, desc) ->
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(gesture, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = WsTextPrimary)
                        Text(desc, fontSize = 12.sp, color = WsTextMuted)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("btn.got_it"), color = WsTextPrimary, fontWeight = FontWeight.SemiBold)
            }
        }
    )
}

@Composable
private fun RemoteReconnectLoadingOverlay(
    hostTitle: String,
    statusMessage: String,
    errorText: String?,
    isAuthRejected: Boolean,
    startedAtElapsedMs: Long,
    onRetryNow: () -> Unit,
    onBackHome: () -> Unit
) {
    var nowElapsedMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(startedAtElapsedMs) {
        while (true) {
            nowElapsedMs = SystemClock.elapsedRealtime()
            delay(1000L)
        }
    }
    val elapsedSec = if (startedAtElapsedMs > 0L) {
        ((nowElapsedMs - startedAtElapsedMs) / 1000L).coerceAtLeast(0L).toInt()
    } else {
        0
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xA6000000))
            .clickable(enabled = true, onClick = {}),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = Color(0xF51A1A20),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(0.75.dp, WsPopoverBorder),
            shadowElevation = 16.dp,
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 340.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                CircularProgressIndicator(
                    color = if (isAuthRejected) Color(0xFFFF9F0A) else WsTextPrimary,
                    strokeWidth = 2.6.dp,
                    modifier = Modifier.size(30.dp)
                )

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = tr("reconnect.title", hostTitle),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = WsTextPrimary,
                        textAlign = TextAlign.Center
                    )

                    val detail = when {
                        !errorText.isNullOrBlank() -> errorText
                        elapsedSec > 0 -> tr("reconnect.elapsed", elapsedSec)
                        else -> statusMessage
                    }
                    if (detail.isNotBlank()) {
                        Text(
                            text = detail,
                            fontSize = 12.5.sp,
                            color = if (isAuthRejected) Color(0xFFFF9F0A) else WsTextMuted,
                            textAlign = TextAlign.Center,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isAuthRejected || !errorText.isNullOrBlank() || elapsedSec >= 6) {
                        Surface(
                            onClick = onRetryNow,
                            color = WsTextPrimary,
                            shape = CircleShape
                        ) {
                            Text(
                                text = tr("reconnect.retry_now"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = onBackHome,
                        color = WsCardBg,
                        shape = CircleShape,
                        border = BorderStroke(0.75.dp, WsBorder)
                    ) {
                        Text(
                            text = tr("reconnect.back_home"),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = WsTextMuted,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                        )
                    }
                }
            }
        }
    }
}
