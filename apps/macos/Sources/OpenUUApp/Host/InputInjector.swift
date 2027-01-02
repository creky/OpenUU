import AppKit
import ApplicationServices
import CoreGraphics
import Foundation
@preconcurrency import ScreenCaptureKit

/// Injects remote mouse, scroll, keyboard, and Unicode IME text events into the target macOS window.
final class InputInjector: @unchecked Sendable {
    private var targetWindowID: CGWindowID = 0
    private var targetPID: pid_t = 0
    private var fallbackFrame: CGRect = .zero
    private var virtualDisplayID: CGDirectDisplayID = 0
    private var mobileOnlyVirtualDisplay: Bool = false
    private var mobileTargetWindowID: CGWindowID = 0
    private var scrollRemainderX: Double = 0
    private var scrollRemainderY: Double = 0
    private var lastScrollWindowID: CGWindowID = 0
    private var windowContentInsets: [CGWindowID: CGPoint] = [:]
    private var activePopoverWindowIDs: Set<CGWindowID> = []
    private let injectQueue = DispatchQueue(label: "ren.onekb.openuu.input", qos: .userInteractive)
    private let dragOutExtractQueue = DispatchQueue(label: "ren.onekb.openuu.dragout-extract", qos: .userInitiated)
    private let privateEventSource = CGEventSource(stateID: .privateState)
    /// Dedicated HID-system mouse event source (`stateID == .hidSystemState`, i.e. `1`) with zero post-warp
    /// suppression interval. AppKit's `+[NSEvent pressedMouseButtons]`, `NSThemeFrame` titlebar double-click zoom
    /// (`NSClickGestureRecognizer`), and WindowServer's `SLSDragWindowRelativeToMouse` all query
    /// `kCGEventSourceStateHIDSystemState`; using `.privateState` left HID button state at `0` and broke both
    /// remote window dragging and titlebar double-click zoom.
    private let mouseEventSource: CGEventSource? = {
        let src = CGEventSource(stateID: .hidSystemState)
        src?.localEventsSuppressionInterval = 0
        return src
    }()
    private var activeInjectedModifiers: CGEventFlags = []
    private var explicitHeldModifiers: CGEventFlags = []
    private var activeModifiersUsedHIDTap: Bool = false
    private var activeModifiersPID: pid_t = 0
    private var savedHostCursorPosition: CGPoint?
    private var lastKnownHostCursorPosition: CGPoint?
    private var pendingCursorRestore: DispatchWorkItem?
    private var remoteMouseButton: CGMouseButton?
    private var isRemoteMouseButtonDown: Bool { remoteMouseButton != nil }
    private var nextMouseEventNumber: Int64 = 0
    private var activeMouseEventNumber: Int64 = 0
    private var lastMouseDownPostedAt: CFAbsoluteTime = 0
    private var lastMouseDragPostedAt: CFAbsoluteTime = 0
    private var activeDragStepCount: Int = 0
    private var activePressStartPoint: CGPoint?
    private var lastMouseEventPoint: CGPoint?
    private var lastDragDeltaAnchorPoint: CGPoint?
    private var lastFullDesktopHoverPoint: CGPoint?
    private struct MultiClickHostAnchor {
        let windowID: CGWindowID
        let button: CGMouseButton
        let point: CGPoint
        var rawPressStart: CGPoint
        var activeClickCount: Int64
        var lastEventAt: CFAbsoluteTime
    }
    private var lastMultiClickAnchor: MultiClickHostAnchor?

    /// Post-click cursor restore delay must strictly exceed macOS's `NSEvent.doubleClickInterval` (~500ms) so
    /// silent-mode / Virtual Display cursor restoration never warps the cursor back into another part of the
    /// target window mid-double-click (which zeroes Qt 6 / WeChat's `mousePressButton` and fires `mouseExited`).
    static var postClickCursorRestoreDelayMs: Int {
        let intervalSec = max(0.50, min(NSEvent.doubleClickInterval, 1.2))
        return Int((intervalSec * 1000.0).rounded(.up)) + 80
    }
    static let multiClickCoalesceRadiusPt: CGFloat = 16.0
    static let postClickHoverDeadzonePt: CGFloat = 12.0
    private var dragPasteboardBaselineCount: Int = 0
    private var dragOutEmittedForCurrentDrag: Bool = false
    private var dragOutProbeWaveInFlight: Bool = false
    private var dragOutExtractInFlight: Bool = false
    private var lastLoggedUnsupportedDragPBCount: Int = -1
    private var dragSessionGeneration: UInt64 = 0
    private var suppressedCmdWKeyUpWindowID: CGWindowID = 0
    private var lastHoverTime: CFAbsoluteTime = 0
    private var lastDragCursorInspectTime: CFAbsoluteTime = 0
    private var lastContinuousInputNotifyAt: CFAbsoluteTime = 0
    private var lastCursorKind: String = ""
    private var mouseClickInspectGen: UInt64 = 0
    private var isHostCursorRestored: Bool = false
    private let clipboardCommitLock = NSLock()
    private let pendingClipboardGroup = DispatchGroup()
    private var pendingClipboardCount: Int = 0
    private var lastClipboardCommittedAt: CFAbsoluteTime = 0
    var silentMode: Bool = true
    var hoverCursorSync: Bool = true
    var onDebugLog: ((String) -> Void)?
    var onCursorKindChanged: ((String) -> Void)?
    var onWindowResized: ((UInt32) -> Void)?
    var onNormalWindowInteracted: ((UInt32) -> Void)?
    var onBeforeCloseWindow: ((CGWindowID) -> Void)?
    var onWindowLeftClickReleased: ((_ windowID: UInt32, _ relX: CGFloat, _ relY: CGFloat, _ winSize: CGSize) -> Void)?
    var onDragOutFilesDetected: (([URL]) -> Void)?
    var onUserInputActivity: (() -> Void)?
    var onWindowUserInput: ((UInt32) -> Void)?

    static func hasAccessibilityPermission(prompt: Bool = false) -> Bool {
        if prompt {
            let options = ["AXTrustedCheckOptionPrompt": true] as CFDictionary
            return AXIsProcessTrustedWithOptions(options)
        }
        return AXIsProcessTrusted()
    }

    func setVirtualDisplayID(_ displayID: CGDirectDisplayID) {
        injectQueue.async { [weak self] in
            self?.virtualDisplayID = displayID
        }
    }

    func setMobileViewportTarget(onlyMobileWindow: Bool, targetWindowID: CGWindowID) {
        injectQueue.async { [weak self] in
            self?.mobileOnlyVirtualDisplay = onlyMobileWindow
            self?.mobileTargetWindowID = targetWindowID
        }
    }

    func setContentInset(for windowID: CGWindowID, inset: CGPoint) {
        injectQueue.async { [weak self] in
            self?.windowContentInsets[windowID] = inset
        }
    }

    func setActivePopoverWindowIDs(_ popoverIDs: Set<CGWindowID>) {
        injectQueue.async { [weak self] in
            self?.activePopoverWindowIDs = popoverIDs
        }
    }

    func setTargetWindow(_ window: SCWindow?) {
        injectQueue.async { [weak self] in
            guard let self else { return }
            guard let window else {
                self.targetWindowID = 0
                self.targetPID = 0
                self.fallbackFrame = .zero
                return
            }
            self.targetWindowID = window.windowID
            self.targetPID = window.owningApplication?.processID ?? 0
            self.fallbackFrame = window.frame
        }
    }

    /// Dynamically resolve the owning PID, live screen-space frame, and window layer for ANY windowID.
    private func resolveWindowTarget(for windowID: CGWindowID) -> (pid: pid_t, frame: CGRect, layer: Int)? {
        let lookupID = windowID != 0 ? windowID : targetWindowID
        guard lookupID != 0,
              let infoList = CGWindowListCopyWindowInfo([.optionIncludingWindow], lookupID) as? [[String: Any]],
              let info = infoList.first,
              let boundsDict = info[kCGWindowBounds as String] as? NSDictionary,
              let rect = CGRect(dictionaryRepresentation: boundsDict) else {
            if targetPID != 0 {
                return (targetPID, fallbackFrame, 0)
            }
            return nil
        }
        let ownerPID = (info[kCGWindowOwnerPID as String] as? NSNumber)?.int32Value ?? targetPID
        if ownerPID == 0 { return nil }
        let layer = (info[kCGWindowLayer as String] as? NSNumber)?.intValue ?? 0
        return (pid_t(ownerPID), rect, layer)
    }

    private func activeVirtualDisplayBounds() -> CGRect? {
        guard virtualDisplayID != 0 else { return nil }
        let bounds = CGDisplayBounds(virtualDisplayID)
        guard bounds.width > 0, bounds.height > 0, CGDisplayCopyDisplayMode(virtualDisplayID) != nil else {
            return nil
        }
        return bounds
    }

    private func isPointOnVirtualDisplay(_ point: CGPoint) -> Bool {
        guard let vBounds = activeVirtualDisplayBounds() else { return false }
        return vBounds.contains(point)
    }

    private func captureHostCursorBeforeWarp() {
        pendingCursorRestore?.cancel()
        pendingCursorRestore = nil
        isHostCursorRestored = false

        if let cur = CGEvent(source: nil)?.location, !isPointOnVirtualDisplay(cur) {
            lastKnownHostCursorPosition = cur
            if savedHostCursorPosition == nil {
                savedHostCursorPosition = cur
            }
        } else if savedHostCursorPosition == nil {
            let main = CGDisplayBounds(CGMainDisplayID())
            savedHostCursorPosition = lastKnownHostCursorPosition ?? CGPoint(x: main.midX, y: main.midY)
        }
    }

    private func hasTrackedOnScreenPopover() -> Bool {
        guard !activePopoverWindowIDs.isEmpty else { return false }
        activePopoverWindowIDs = activePopoverWindowIDs.filter { AXWindowLookup.isWindowOnScreen($0) }
        return !activePopoverWindowIDs.isEmpty
    }

    private func isKnownPopoverWindow(_ windowID: CGWindowID, windowLayer: Int) -> Bool {
        if windowLayer > 25 { return true }
        if windowID != 0 && activePopoverWindowIDs.contains(windowID) { return true }
        return false
    }

    private func targetAppHasOpenFloatingPopover() -> Bool {
        if hasTrackedOnScreenPopover() {
            return true
        }
        guard targetPID != 0,
              let list = CGWindowListCopyWindowInfo([.optionOnScreenOnly, .excludeDesktopElements], kCGNullWindowID) as? [[String: Any]] else {
            return false
        }
        return list.contains { info in
            guard (info[kCGWindowOwnerPID as String] as? NSNumber)?.int32Value == targetPID else { return false }
            let layer = (info[kCGWindowLayer as String] as? NSNumber)?.intValue ?? 0
            guard layer > 0 && layer <= 1000 else { return false }
            if let alpha = (info[kCGWindowAlpha as String] as? NSNumber)?.doubleValue, alpha <= 0.01 {
                return false
            }
            guard let dict = info[kCGWindowBounds as String] as? NSDictionary,
                  let rect = CGRect(dictionaryRepresentation: dict) else { return false }
            if layer >= 100 {
                // Native NSMenu context menus (including single-item Copy/Paste ~52x26pt)
                return rect.width >= 42 && rect.height >= 22 && (rect.width >= 50 || rect.height >= 36)
            }
            // Custom app popovers (e.g. WeChat emoji picker / sticker hover preview); exclude tiny idle
            // placeholder overlays (~30x26pt content + ~48pt transparent Qt shadow = ~84x77pt uncropped)
            // kept permanently on-screen at layer 3 by WeChat!
            return rect.width >= 96 && rect.height >= 84
        }
    }

    private func shouldSuppressPostClickHoverMove(windowID: CGWindowID, point: CGPoint, now: CFAbsoluteTime) -> Bool {
        guard let anchor = lastMultiClickAnchor, anchor.windowID == windowID else { return false }
        let guardWindow = max(0.50, min(NSEvent.doubleClickInterval, 1.2))
        if (now - anchor.lastEventAt) <= guardWindow {
            if hypot(point.x - anchor.point.x, point.y - anchor.point.y) <= Self.postClickHoverDeadzonePt {
                return true
            }
            lastMultiClickAnchor = nil
        } else {
            lastMultiClickAnchor = nil
        }
        return false
    }

    private func resolveMultiClickAdjustedPoint(
        windowID: CGWindowID,
        button: CGMouseButton,
        type: Int32,
        clickCount: Int64,
        rawPoint: CGPoint
    ) -> CGPoint {
        let now = CFAbsoluteTimeGetCurrent()
        let maxInterval = max(0.55, min(NSEvent.doubleClickInterval, 1.5) + 0.12)
        if type == 1 {
            if clickCount >= 2,
               let anchor = lastMultiClickAnchor,
               anchor.windowID == windowID,
               anchor.button == button,
               (now - anchor.lastEventAt) <= maxInterval,
               hypot(rawPoint.x - anchor.point.x, rawPoint.y - anchor.point.y) <= Self.multiClickCoalesceRadiusPt {
                lastMultiClickAnchor?.rawPressStart = rawPoint
                lastMultiClickAnchor?.activeClickCount = clickCount
                lastMultiClickAnchor?.lastEventAt = now
                return anchor.point
            }
            lastMultiClickAnchor = MultiClickHostAnchor(
                windowID: windowID,
                button: button,
                point: rawPoint,
                rawPressStart: rawPoint,
                activeClickCount: max(1, clickCount),
                lastEventAt: now
            )
            return rawPoint
        } else if type == 2 {
            if let anchor = lastMultiClickAnchor,
               anchor.windowID == windowID,
               anchor.button == button,
               (now - anchor.lastEventAt) <= maxInterval,
               hypot(rawPoint.x - anchor.rawPressStart.x, rawPoint.y - anchor.rawPressStart.y) <= 4.0 {
                lastMultiClickAnchor?.lastEventAt = now
                return anchor.point
            }
            return rawPoint
        } else if type == 3 {
            if let anchor = lastMultiClickAnchor,
               anchor.windowID == windowID,
               anchor.button == button {
                if hypot(rawPoint.x - anchor.rawPressStart.x, rawPoint.y - anchor.rawPressStart.y) <= 4.0 {
                    if anchor.activeClickCount >= 2 {
                        return anchor.point
                    }
                    return rawPoint
                }
                lastMultiClickAnchor = nil
            }
            return rawPoint
        }
        return rawPoint
    }

    private func scheduleHostCursorRestore(delayMs: Int = 25, forceEvenIfPopoverOpen: Bool = false) {
        guard silentMode || activeVirtualDisplayBounds() != nil else {
            savedHostCursorPosition = nil
            return
        }
        pendingCursorRestore?.cancel()
        let item = DispatchWorkItem { [weak self] in
            guard let self else { return }
            self.pendingCursorRestore = nil
            guard !self.isRemoteMouseButtonDown, let target = self.savedHostCursorPosition else { return }
            // If a floating popover (e.g. WeChat emoji picker / sticker hover preview) is currently open,
            // do NOT warp the cursor away yet — warping off the virtual display sends `mouseExited` to the
            // popover and prevents or dismisses the sticker hover preview! Re-check until the popover closes.
            if !forceEvenIfPopoverOpen && self.targetAppHasOpenFloatingPopover() {
                self.scheduleHostCursorRestore(delayMs: 350, forceEvenIfPopoverOpen: false)
                return
            }
            self.savedHostCursorPosition = nil
            self.isHostCursorRestored = true
            CGWarpMouseCursorPosition(target)
            CGAssociateMouseAndMouseCursorPosition(1)
        }
        pendingCursorRestore = item
        injectQueue.asyncAfter(deadline: .now() + .milliseconds(delayMs), execute: item)
    }

    final class ClipboardCommitToken: @unchecked Sendable {
        private let onComplete: () -> Void
        private let lock = NSLock()
        private var completed = false

        init(_ onComplete: @escaping () -> Void) {
            self.onComplete = onComplete
        }

        func complete() {
            lock.lock()
            let shouldRun = !completed
            completed = true
            lock.unlock()
            if shouldRun {
                onComplete()
            }
        }
    }

    /// Registers an incoming `clipboard_sync` write before its main-actor task runs so any immediately
    /// following paste shortcut (`⌘V`) on `injectQueue` waits deterministically for `NSPasteboard` commit.
    func beginPendingClipboardCommit() -> ClipboardCommitToken {
        clipboardCommitLock.lock()
        pendingClipboardCount += 1
        pendingClipboardGroup.enter()
        clipboardCommitLock.unlock()
        return ClipboardCommitToken { [weak self] in
            guard let self else { return }
            self.clipboardCommitLock.lock()
            self.pendingClipboardCount = max(0, self.pendingClipboardCount - 1)
            self.lastClipboardCommittedAt = CFAbsoluteTimeGetCurrent()
            self.pendingClipboardGroup.leave()
            self.clipboardCommitLock.unlock()
        }
    }

    func awaitPendingClipboardCommits(timeoutMs: Int = 250) {
        clipboardCommitLock.lock()
        let hasPending = pendingClipboardCount > 0
        clipboardCommitLock.unlock()

        if hasPending {
            _ = pendingClipboardGroup.wait(timeout: .now() + .milliseconds(timeoutMs))
        }

        clipboardCommitLock.lock()
        let committedAt = lastClipboardCommittedAt
        clipboardCommitLock.unlock()

        if committedAt > 0 {
            let elapsed = CFAbsoluteTimeGetCurrent() - committedAt
            // Give macOS `pboard` daemon ~8ms after `NSPasteboard` write so target app reads the new generation.
            if elapsed >= 0 && elapsed < 0.008 {
                let remainUS = useconds_t(((0.008 - elapsed) * 1_000_000).rounded())
                if remainUS > 0 {
                    usleep(remainUS)
                }
            }
        }
    }

    // Only release input this injector owns. A retired session may never deliver its final up.
    func releaseSessionInput() {
        injectQueue.async { [weak self] in
            guard let self else { return }
            self.releaseHeldMouseButton()
            self.explicitHeldModifiers = []
            self.releaseAllInjectedModifiers()
        }
    }

    private func releaseHeldMouseButton() {
        guard let button = remoteMouseButton, let point = lastMouseEventPoint else { return }
        let type: CGEventType = button == .right ? .rightMouseUp : (button == .center ? .otherMouseUp : .leftMouseUp)
        if let event = makeInjectedMouseCGEvent(
            type: type,
            point: point,
            button: button,
            clickCount: 1,
            eventNumber: activeMouseEventNumber,
            flags: []
        ) {
            event.post(tap: .cghidEventTap)
        }
        remoteMouseButton = nil
        activeMouseEventNumber = 0
        activeDragStepCount = 0
        lastMouseDragPostedAt = 0
        activePressStartPoint = nil
        lastMouseEventPoint = nil
        lastDragDeltaAnchorPoint = nil
        lastFullDesktopHoverPoint = nil
        lastMultiClickAnchor = nil
        resetDragOutSessionState(captureBaseline: false)
    }

    private func resetDragOutSessionState(captureBaseline: Bool) {
        dragSessionGeneration &+= 1
        if captureBaseline {
            dragPasteboardBaselineCount = NSPasteboard(name: .drag).changeCount
        }
        dragOutEmittedForCurrentDrag = false
        dragOutProbeWaveInFlight = false
        dragOutExtractInFlight = false
        lastLoggedUnsupportedDragPBCount = -1
    }

    @discardableResult
    func allocateNextMouseEventNumber() -> Int64 {
        nextMouseEventNumber &+= 1
        if nextMouseEventNumber <= 0 {
            nextMouseEventNumber = 1
        }
        activeMouseEventNumber = nextMouseEventNumber
        return activeMouseEventNumber
    }

    func makeInjectedMouseCGEvent(
        type: CGEventType,
        point: CGPoint,
        button: CGMouseButton,
        clickCount: Int64 = 0,
        eventNumber: Int64 = 0,
        deltaX: Int64 = 0,
        deltaY: Int64 = 0,
        flags: CGEventFlags = []
    ) -> CGEvent? {
        guard let ev = CGEvent(
            mouseEventSource: mouseEventSource,
            mouseType: type,
            mouseCursorPosition: point,
            mouseButton: button
        ) else {
            return nil
        }
        ev.timestamp = CGEventTimestamp(ProcessInfo.processInfo.systemUptime * 1_000_000_000.0)
        let isDrag = type == .leftMouseDragged || type == .rightMouseDragged || type == .otherMouseDragged
        let isDown = type == .leftMouseDown || type == .rightMouseDown || type == .otherMouseDown
        ev.setDoubleValueField(.mouseEventPressure, value: (isDown || isDrag) ? 1.0 : 0.0)
        if clickCount > 0 {
            ev.setIntegerValueField(.mouseEventClickState, value: clickCount)
        }
        if eventNumber > 0 {
            ev.setIntegerValueField(.mouseEventNumber, value: eventNumber)
        }
        if deltaX != 0 || deltaY != 0 || isDrag {
            ev.setIntegerValueField(.mouseEventDeltaX, value: deltaX)
            ev.setIntegerValueField(.mouseEventDeltaY, value: deltaY)
        }
        Self.applyModifierFlags(flags, to: ev)
        return ev
    }

    private func beginMousePress(_ button: CGMouseButton, at point: CGPoint) {
        if isRemoteMouseButtonDown {
            releaseHeldMouseButton()
            releaseAllInjectedModifiers()
            usleep(10_000)
        }
        remoteMouseButton = button
        _ = allocateNextMouseEventNumber()
        activeDragStepCount = 0
        lastMouseDragPostedAt = 0
        activePressStartPoint = point
        lastMouseEventPoint = point
        lastDragDeltaAnchorPoint = point
        resetDragOutSessionState(captureBaseline: button == .left)
    }

    /// Ensures the target app's main runloop has at least one 60Hz frame (~22ms) to process `mouseDown`,
    /// hit-test draggable window regions (`NSThemeFrame` / Electron `-webkit-app-region: drag`), and attach
    /// `SLSDragWindowRelativeToMouse` before WAN/relay-burst `mouseDragged` deltas arrive on `injectQueue`.
    private func paceMouseDragStepAfterPress() {
        let now = CFAbsoluteTimeGetCurrent()
        if activeDragStepCount == 0 {
            let elapsedSinceDown = now - lastMouseDownPostedAt
            if elapsedSinceDown >= 0 && elapsedSinceDown < 0.022 {
                let remainUS = useconds_t(((0.022 - elapsedSinceDown) * 1_000_000).rounded())
                if remainUS > 0 {
                    usleep(remainUS)
                }
            }
        } else if activeDragStepCount < 3 {
            let elapsedSinceDrag = now - lastMouseDragPostedAt
            if elapsedSinceDrag >= 0 && elapsedSinceDrag < 0.006 {
                let remainUS = useconds_t(((0.006 - elapsedSinceDrag) * 1_000_000).rounded())
                if remainUS > 0 {
                    usleep(remainUS)
                }
            }
        }
        activeDragStepCount &+= 1
    }

    /// Computes integer `CGEvent` drag deltas while retaining sub-pixel movement remainders across 120Hz ticks
    /// so slow trackpad drags or scaled proxy windows (`< 0.5pt`/tick) never round to `0` on every event.
    static func computeSubpixelPreservingDragDelta(to target: CGPoint, anchor: inout CGPoint?) -> (dx: Int64, dy: Int64) {
        guard let prev = anchor else {
            anchor = target
            return (0, 0)
        }
        let dx = Int64((target.x - prev.x).rounded())
        let dy = Int64((target.y - prev.y).rounded())
        anchor = CGPoint(x: prev.x + CGFloat(dx), y: prev.y + CGFloat(dy))
        return (dx, dy)
    }

    func handleControlEvent(_ msg: ControlEventMessage) {
        injectQueue.async { [weak self] in
            self?.processControlEvent(msg)
        }
    }

    /// Pastes one or more received dropped files into the target window via NSPasteboard + Cmd+V.
    func pasteDroppedFiles(windowID: CGWindowID, fileURLs: [URL]) {
        guard !fileURLs.isEmpty else { return }
        injectQueue.async { [weak self] in
            guard let self, AXIsProcessTrusted() else { return }
            guard let resolved = self.resolveWindowTarget(for: windowID) else { return }
            self.targetWindowID = windowID
            self.targetPID = resolved.pid
            self.fallbackFrame = resolved.frame

            let switched = self.bringTargetWindowToFront(
                windowID: windowID,
                rawFrame: resolved.frame,
                windowLayer: resolved.layer,
                clickPoint: nil
            )
            if switched {
                usleep(70_000)
            } else {
                usleep(20_000)
            }

            if let down = CGEvent(keyboardEventSource: self.privateEventSource, virtualKey: 9 /* V */, keyDown: true),
               let up = CGEvent(keyboardEventSource: self.privateEventSource, virtualKey: 9 /* V */, keyDown: false) {
                let useHID = !self.silentMode
                self.transitionInjectedModifiers(to: .maskCommand, useHIDTap: useHID, pid: resolved.pid)
                Self.applyModifierFlags(.maskCommand, to: down)
                Self.applyModifierFlags(.maskCommand, to: up)
                if !useHID {
                    down.postToPid(resolved.pid)
                    usleep(12_000)
                    up.postToPid(resolved.pid)
                } else {
                    down.post(tap: .cghidEventTap)
                    usleep(12_000)
                    up.post(tap: .cghidEventTap)
                }
                self.releaseAllInjectedModifiers()
            }
            let names = fileURLs.map(\.lastPathComponent).joined(separator: ", ")
            self.onDebugLog?(L10n.f("log.input_pasted_files", names))
        }
    }

    private func processControlEvent(_ msg: ControlEventMessage) {
        let isMouse = (msg.type == "mouse")
        let mouseEventType = msg.event_type ?? 0
        let isContinuousPointerMotion = isMouse && (mouseEventType == 0 || mouseEventType == 3)
        let isMouseExited = isMouse && (mouseEventType == 4)
        let isUserInput = !isMouseExited && (isMouse || msg.type == "scroll" || msg.type == "key" || msg.type == "text_commit")
        let inputWinID = UInt32(msg.window_id ?? targetWindowID)
        let now = CFAbsoluteTimeGetCurrent()
        let shouldNotifyInputWakeup: Bool
        if !isUserInput {
            shouldNotifyInputWakeup = false
        } else if isContinuousPointerMotion {
            // Throttle wakeup/probe callbacks during 120Hz hover/drag streams so `@MainActor` and `captureQueue`
            // are not flooded with cancelled `SCScreenshotManager` work items while dragging inside a window.
            if now - lastContinuousInputNotifyAt >= 0.18 {
                lastContinuousInputNotifyAt = now
                shouldNotifyInputWakeup = true
            } else {
                shouldNotifyInputWakeup = false
            }
        } else {
            lastContinuousInputNotifyAt = now
            shouldNotifyInputWakeup = true
        }
        if shouldNotifyInputWakeup {
            onUserInputActivity?()
        }
        defer {
            if shouldNotifyInputWakeup {
                onWindowUserInput?(inputWinID)
            }
        }
        let trusted = AXIsProcessTrusted()
        if !trusted {
            onDebugLog?(L10n.t("log.input_no_ax"))
            return
        }

        let effectiveWinID = CGWindowID(msg.window_id ?? targetWindowID)
        if effectiveWinID == MultiWindowCaptureManager.fullDesktopWindowID {
            processFullDesktopControlEvent(msg)
            return
        }
        guard let resolved = resolveWindowTarget(for: effectiveWinID) else {
            onDebugLog?(L10n.f("log.input_window_missing", effectiveWinID))
            return
        }
        self.targetWindowID = effectiveWinID
        self.targetPID = resolved.pid
        self.fallbackFrame = resolved.frame
        let isKnownPopover = isKnownPopoverWindow(effectiveWinID, windowLayer: resolved.layer)
        // Do NOT trigger `onNormalWindowInteracted` (`syncAppWindows` AX queries) on 120Hz `event_type == 3`
        // drag ticks: synchronous AX IPC queries against the target app's main thread mid-`CoreDrag` stall
        // in-window drag target hit-testing (e.g. dragging an image from Conversation A to Conversation B in WeChat).
        if (isMouse && (mouseEventType == 1 || mouseEventType == 2)) ||
            msg.type == "scroll" || msg.type == "key" || msg.type == "text_commit" {
            let isInteractiveWindow = !isKnownPopover && (
                resolved.layer == 0 ||
                (resolved.layer <= 25 && resolved.frame.width >= 140 && resolved.frame.height >= 120)
            )
            onNormalWindowInteracted?(isInteractiveWindow ? effectiveWinID : 0)
        }
        let inset = windowContentInsets[effectiveWinID] ?? .zero

        switch msg.type {
        case "mouse":
            let relX = CGFloat(msg.x ?? 0)
            let relY = CGFloat(msg.y ?? 0)
            let eventType = msg.event_type ?? 0
            let button = msg.button ?? 0
            let clickCount = Int64(msg.click_count ?? 1)
            let flags = cgFlags(from: msg.modifiers ?? 0)
            injectMouse(
                windowID: effectiveWinID,
                rawFrame: resolved.frame,
                inset: inset,
                windowLayer: resolved.layer,
                relX: relX,
                relY: relY,
                type: eventType,
                button: button,
                clickCount: clickCount,
                flags: flags
            )

        case "scroll":
            let relX = CGFloat(msg.x ?? 0)
            let relY = CGFloat(msg.y ?? 0)
            let prepared = prepareWindowAndClickPoint(
                windowID: effectiveWinID,
                rawFrame: resolved.frame,
                inset: inset,
                windowLayer: resolved.layer,
                relX: relX,
                relY: relY,
                allowRelocate: true
            )
            let point = prepared.point
            let rawDx = Double(msg.delta_x ?? 0)
            let rawDy = Double(msg.delta_y ?? 0)
            let isContinuous = msg.is_continuous ?? true
            let scrollPhase = msg.scroll_phase ?? 0
            let momentumPhase = msg.momentum_phase ?? 0
            let units: CGScrollEventUnit = isContinuous ? .pixel : .line

            let wheelX: Int32
            let wheelY: Int32
            if isContinuous {
                if effectiveWinID != lastScrollWindowID || scrollPhase == 1 {
                    scrollRemainderX = 0
                    scrollRemainderY = 0
                    lastScrollWindowID = effectiveWinID
                }
                scrollRemainderX += rawDx
                scrollRemainderY += rawDy
                let wx = scrollRemainderX.rounded(.towardZero)
                let wy = scrollRemainderY.rounded(.towardZero)
                scrollRemainderX -= wx
                scrollRemainderY -= wy
                if scrollPhase == 4 || momentumPhase == 3 {
                    scrollRemainderX = 0
                    scrollRemainderY = 0
                }
                wheelX = Int32(clamping: Int(wx))
                wheelY = Int32(clamping: Int(wy))
            } else {
                wheelX = Int32(rawDx.rounded())
                wheelY = Int32(rawDy.rounded())
            }

            if wheelX == 0 && wheelY == 0 && scrollPhase == 0 && momentumPhase == 0 {
                return
            }

            captureHostCursorBeforeWarp()
            CGWarpMouseCursorPosition(point)
            CGAssociateMouseAndMouseCursorPosition(1)
            if let ev = CGEvent(scrollWheelEvent2Source: mouseEventSource, units: units, wheelCount: 2, wheel1: wheelY, wheel2: wheelX, wheel3: 0) {
                if isContinuous {
                    ev.setIntegerValueField(.scrollWheelEventIsContinuous, value: 1)
                    if scrollPhase != 0 || momentumPhase != 0 {
                        ev.setIntegerValueField(.scrollWheelEventScrollPhase, value: Int64(scrollPhase))
                        ev.setIntegerValueField(.scrollWheelEventMomentumPhase, value: Int64(momentumPhase))
                    }
                    ev.setDoubleValueField(.scrollWheelEventFixedPtDeltaAxis1, value: rawDy)
                    ev.setDoubleValueField(.scrollWheelEventFixedPtDeltaAxis2, value: rawDx)
                }
                Self.applyModifierFlags(cgFlags(from: msg.modifiers ?? 0), to: ev)
                ev.location = point
                ev.post(tap: .cghidEventTap)
            }
            scheduleHostCursorRestore(delayMs: 20)

        case "key":
            let rawModifiers = msg.modifiers ?? 0
            let flags = cgFlags(from: rawModifiers)
            let keyCode = Self.normalizedInjectedKeyCode(CGKeyCode(msg.key_code ?? 0), flags: flags)
            let isDown = msg.is_down ?? true
            let isRepeat = msg.is_repeat ?? false

            // 1. Explicit "Close Remote Window" button (HoverBar 「关对端窗」 / Dock / mobile tab close -> bit 256):
            //    Close ONLY `effectiveWinID` via its own AX Close button (never blindly sending ⌘W to WeChat's main window).
            if (rawModifiers & 256) != 0 && keyCode == 13 /* W */ {
                if isDown {
                    closeSpecificRemoteWindow(
                        windowID: effectiveWinID,
                        pid: resolved.pid,
                        rawFrame: resolved.frame,
                        windowLayer: resolved.layer
                    )
                }
                return
            }

            // 2. Keyboard `⌘W` (`keyCode == 13`, `.maskCommand` without Ctrl/Opt/Shift):
            //    Posting `⌘W` via `postToPid` while an app is inactive (`keyWindow == nil`) or while another window of
            //    the same app is focused causes AppKit/WeChat to route `performClose:` to `mainWindow` (closing WeChat's
            //    main window instead of the image viewer!). Ensure `effectiveWinID` is active & focused first; if a
            //    sibling window still holds focus, close `effectiveWinID` directly via AX Close / Esc instead of `⌘W`.
            let isPlainCmdW = keyCode == 13 /* W */ &&
                flags.contains(.maskCommand) &&
                !flags.contains(.maskShift) &&
                !flags.contains(.maskAlternate) &&
                !flags.contains(.maskControl)
            if isPlainCmdW {
                if !isDown {
                    if suppressedCmdWKeyUpWindowID == effectiveWinID {
                        suppressedCmdWKeyUpWindowID = 0
                        return
                    }
                } else {
                    let hasSibling = AXWindowLookup.hasOtherNormalOnScreenWindow(pid: resolved.pid, excluding: effectiveWinID)
                    let weChatDecision = AXWindowLookup.weChatCloseDecision(
                        windowID: effectiveWinID,
                        pid: resolved.pid,
                        rawFrame: resolved.frame,
                        windowLayer: resolved.layer,
                        hasSibling: hasSibling
                    )
                    if weChatDecision.shouldTryEscFirst {
                        suppressedCmdWKeyUpWindowID = effectiveWinID
                        closeSpecificRemoteWindow(
                            windowID: effectiveWinID,
                            pid: resolved.pid,
                            rawFrame: resolved.frame,
                            windowLayer: resolved.layer
                        )
                        return
                    }
                    let focusedOK = AXWindowLookup.activateAndFocusWindow(
                        windowID: effectiveWinID,
                        pid: resolved.pid,
                        rawFrame: resolved.frame,
                        windowLayer: resolved.layer
                    )
                    if hasSibling && !focusedOK {
                        suppressedCmdWKeyUpWindowID = effectiveWinID
                        closeSpecificRemoteWindow(
                            windowID: effectiveWinID,
                            pid: resolved.pid,
                            rawFrame: resolved.frame,
                            windowLayer: resolved.layer
                        )
                        return
                    }
                }
                postInjectedKeyEvent(
                    keyCode: keyCode,
                    isDown: isDown,
                    isRepeat: isRepeat,
                    flags: flags,
                    useHIDTap: true,
                    pid: resolved.pid
                )
                return
            }

            // Wait deterministically for any in-flight `clipboard_sync` main-thread commit before injecting `⌘V`.
            if isDown && keyCode == 9 /* V */ && flags.contains(.maskCommand) {
                awaitPendingClipboardCommits()
            }
            let isSystemGlobalShortcut =
                (flags.contains(.maskCommand) && (keyCode == 49 /* Space */ || keyCode == 48 /* Tab */)) ||
                (flags.contains(.maskControl) && (keyCode == 123 || keyCode == 124 || keyCode == 125 || keyCode == 126)) ||
                (flags.contains(.maskCommand) && flags.contains(.maskShift) && (keyCode == 20 || keyCode == 21 || keyCode == 23))
            let hasOpenPopover = isKnownPopover || targetAppHasOpenFloatingPopover()
            let isPopoverNavigationKey =
                keyCode == 53 /* Esc */ ||
                keyCode == 125 /* Down */ ||
                keyCode == 126 /* Up */ ||
                keyCode == 36 /* Return */ ||
                keyCode == 76 /* Keypad Enter */ ||
                keyCode == 48 /* Tab */
            let requiresHIDTap =
                isSystemGlobalShortcut ||
                (Self.isModifierKeyCode(keyCode) && activeModifiersUsedHIDTap) ||
                (keyCode == 53 && isRemoteMouseButtonDown) ||
                (isPopoverNavigationKey && hasOpenPopover)
            let useHIDTap = !silentMode || requiresHIDTap
            if !useHIDTap {
                if isDown && !isRepeat && !hasOpenPopover {
                    ensureWindowFocusedInsideApp(
                        windowID: effectiveWinID,
                        pid: resolved.pid,
                        rawFrame: resolved.frame,
                        windowLayer: resolved.layer
                    )
                }
            } else if !isRemoteMouseButtonDown && !isSystemGlobalShortcut {
                let changed = bringTargetWindowToFront(windowID: effectiveWinID, rawFrame: resolved.frame, windowLayer: resolved.layer, clickPoint: nil)
                if changed && isDown {
                    usleep(35_000)
                }
            }
            postInjectedKeyEvent(
                keyCode: keyCode,
                isDown: isDown,
                isRepeat: isRepeat,
                flags: flags,
                useHIDTap: useHIDTap,
                pid: targetPID
            )

        case "text_commit":
            guard let text = msg.text, !text.isEmpty else { return }
            onDebugLog?(L10n.f("log.input_injected_text", text))
            releaseAllInjectedModifiers()
            ensureWindowFocusedInsideApp(
                windowID: effectiveWinID,
                pid: resolved.pid,
                rawFrame: resolved.frame,
                windowLayer: resolved.layer
            )
            injectUnicodeText(text, windowLayer: resolved.layer)

        case "resize_window":
            guard let w = msg.width, let h = msg.height, w >= 80, h >= 80 else { return }
            resizeRemoteWindow(
                windowID: effectiveWinID,
                pid: resolved.pid,
                rawFrame: resolved.frame,
                windowLayer: resolved.layer,
                targetWidth: CGFloat(w),
                targetHeight: CGFloat(h)
            )

        default:
            break
        }
    }

    /// Direct full-screen desktop input injection (mouse, scroll, keyboard, Unicode IME) onto the Host main display.
    private func processFullDesktopControlEvent(_ msg: ControlEventMessage) {
        let mainBounds = CGDisplayBounds(CGMainDisplayID())
        let flags = cgFlags(from: msg.modifiers ?? 0)

        switch msg.type {
        case "mouse":
            let type = msg.event_type ?? 0
            if type == 4 {
                lastMultiClickAnchor = nil
                lastFullDesktopHoverPoint = nil
                return
            }
            let rawPoint = CGPoint(
                x: mainBounds.origin.x + CGFloat(msg.x ?? 0),
                y: mainBounds.origin.y + CGFloat(msg.y ?? 0)
            )
            let fullDesktopID = CGWindowID(MultiWindowCaptureManager.fullDesktopWindowID)
            // Full Desktop mode controls the Host main display directly; cancel any residual single-window
            // silent-mode cursor restoration so the desktop cursor never warps away after clicks.
            pendingCursorRestore?.cancel()
            pendingCursorRestore = nil
            savedHostCursorPosition = nil

            if type == 0 {
                let now = CFAbsoluteTimeGetCurrent()
                if shouldSuppressPostClickHoverMove(windowID: fullDesktopID, point: rawPoint, now: now) {
                    return
                }
                if now - lastHoverTime < 0.016 { return }
                lastHoverTime = now
                guard hoverCursorSync else { return }
                if let cur = CGEvent(source: nil)?.location, !mainBounds.contains(cur) {
                    CGWarpMouseCursorPosition(rawPoint)
                    CGAssociateMouseAndMouseCursorPosition(1)
                }
                let hoverDelta = Self.computeSubpixelPreservingDragDelta(to: rawPoint, anchor: &lastFullDesktopHoverPoint)
                if let move = makeInjectedMouseCGEvent(
                    type: .mouseMoved,
                    point: rawPoint,
                    button: .left,
                    deltaX: hoverDelta.dx,
                    deltaY: hoverDelta.dy,
                    flags: flags
                ) {
                    move.post(tap: .cghidEventTap)
                }
                inspectAndEmitCursorShape()
                return
            }
            let button = msg.button ?? 0
            let clickCount = max(1, Int64(msg.click_count ?? 1))
            let cgButton: CGMouseButton = button == 1 ? .right : (button == 2 ? .center : .left)
            let point = resolveMultiClickAdjustedPoint(
                windowID: fullDesktopID,
                button: cgButton,
                type: type,
                clickCount: clickCount,
                rawPoint: rawPoint
            )
            let cgType: CGEventType
            switch (type, cgButton) {
            case (0, _): cgType = .mouseMoved
            case (1, .right): cgType = .rightMouseDown
            case (2, .right): cgType = .rightMouseUp
            case (3, .right): cgType = .rightMouseDragged
            case (1, .center): cgType = .otherMouseDown
            case (2, .center): cgType = .otherMouseUp
            case (3, .center): cgType = .otherMouseDragged
            case (1, _): cgType = .leftMouseDown
            case (2, _): cgType = .leftMouseUp
            case (3, _): cgType = .leftMouseDragged
            default: cgType = .mouseMoved
            }
            var dx: Int64 = 0
            var dy: Int64 = 0
            var eventNumberForPost = activeMouseEventNumber
            if type == 1 {
                beginMousePress(cgButton, at: point)
                eventNumberForPost = activeMouseEventNumber
                lastFullDesktopHoverPoint = point
                let existingCur = CGEvent(source: nil)?.location
                let cursorWithinDeadzone: Bool = {
                    guard let cur = existingCur, mainBounds.contains(cur) else { return false }
                    return hypot(cur.x - point.x, cur.y - point.y) <= 1.5
                }()
                // Always pin WindowServer's hardware cursor to `point` on `clickCount == 1` (potential drag start)
                // so `SLSDragWindowRelativeToMouse` latches from the exact sub-point coordinate; only skip warp on
                // sequential multi-clicks (`clickCount >= 2`) when already parked at `point`.
                if !(clickCount >= 2 && cursorWithinDeadzone) {
                    CGWarpMouseCursorPosition(point)
                    CGAssociateMouseAndMouseCursorPosition(1)
                    if let move = makeInjectedMouseCGEvent(
                        type: .mouseMoved,
                        point: point,
                        button: cgButton,
                        flags: flags
                    ) {
                        move.post(tap: .cghidEventTap)
                    }
                    if !cursorWithinDeadzone {
                        usleep(8_000)
                    }
                }
            } else if type == 3 {
                paceMouseDragStepAfterPress()
                let delta = Self.computeSubpixelPreservingDragDelta(to: point, anchor: &lastDragDeltaAnchorPoint)
                dx = delta.dx
                dy = delta.dy
                lastMouseEventPoint = point
                lastFullDesktopHoverPoint = point
                if let cur = CGEvent(source: nil)?.location, !mainBounds.contains(cur) {
                    CGWarpMouseCursorPosition(point)
                    CGAssociateMouseAndMouseCursorPosition(1)
                }
            } else if type == 2 {
                if remoteMouseButton == cgButton {
                    eventNumberForPost = activeMouseEventNumber
                    remoteMouseButton = nil
                    activeMouseEventNumber = 0
                    activeDragStepCount = 0
                    lastMouseDragPostedAt = 0
                    activePressStartPoint = nil
                    lastMouseEventPoint = nil
                    lastDragDeltaAnchorPoint = nil
                }
                lastFullDesktopHoverPoint = point
                let elapsedSinceDown = CFAbsoluteTimeGetCurrent() - lastMouseDownPostedAt
                if elapsedSinceDown >= 0 && elapsedSinceDown < 0.016 {
                    let remainUS = useconds_t(((0.016 - elapsedSinceDown) * 1_000_000).rounded())
                    if remainUS > 0 {
                        usleep(remainUS)
                    }
                }
                if let cur = CGEvent(source: nil)?.location,
                   (!mainBounds.contains(cur) || hypot(cur.x - point.x, cur.y - point.y) > 2.0) {
                    CGWarpMouseCursorPosition(point)
                    CGAssociateMouseAndMouseCursorPosition(1)
                }
                if cgButton == .left, let top = topmostWindowAtPoint(point), top.windowID != 0 {
                    if top.layer == 0 || top.layer <= 25 {
                        onNormalWindowInteracted?(top.windowID)
                        if let winBounds = AXWindowLookup.cgBounds(of: top.windowID), winBounds.width >= 140, winBounds.height >= 120 {
                            onWindowLeftClickReleased?(
                                top.windowID,
                                point.x - winBounds.minX,
                                point.y - winBounds.minY,
                                winBounds.size
                            )
                        }
                    }
                }
            }
            if type == 1 && !flags.isEmpty {
                transitionInjectedModifiers(to: flags, useHIDTap: true, pid: 0)
            }
            if let ev = makeInjectedMouseCGEvent(
                type: cgType,
                point: point,
                button: cgButton,
                clickCount: clickCount,
                eventNumber: eventNumberForPost,
                deltaX: dx,
                deltaY: dy,
                flags: flags
            ) {
                ev.post(tap: .cghidEventTap)
                if type == 1 {
                    lastMouseDownPostedAt = CFAbsoluteTimeGetCurrent()
                } else if type == 3 {
                    lastMouseDragPostedAt = CFAbsoluteTimeGetCurrent()
                }
            }
            if type == 1 || type == 3 {
                mouseClickInspectGen &+= 1
                isHostCursorRestored = false
            }
            if type == 3, cgButton == .left {
                probeDragPasteboardDuringLeftDrag()
            } else if type == 2 {
                resetDragOutSessionState(captureBaseline: false)
            }
            if type == 2 && (!flags.isEmpty || !activeInjectedModifiers.isEmpty) {
                restoreOrReleaseModifiersAfterAction(useHIDTap: true, pid: 0)
            }
            if type == 2 {
                if cgButton == .left {
                    schedulePostClickCursorInspection()
                } else {
                    inspectAndEmitCursorShape()
                }
            }

        case "scroll":
            let fullDesktopID = CGWindowID(MultiWindowCaptureManager.fullDesktopWindowID)
            let point = CGPoint(
                x: mainBounds.origin.x + CGFloat(msg.x ?? 0),
                y: mainBounds.origin.y + CGFloat(msg.y ?? 0)
            )
            let rawDx = Double(msg.delta_x ?? 0)
            let rawDy = Double(msg.delta_y ?? 0)
            let isContinuous = msg.is_continuous ?? true
            let scrollPhase = msg.scroll_phase ?? 0
            let momentumPhase = msg.momentum_phase ?? 0
            let units: CGScrollEventUnit = isContinuous ? .pixel : .line

            let wheelX: Int32
            let wheelY: Int32
            if isContinuous {
                if fullDesktopID != lastScrollWindowID || scrollPhase == 1 {
                    scrollRemainderX = 0
                    scrollRemainderY = 0
                    lastScrollWindowID = fullDesktopID
                }
                scrollRemainderX += rawDx
                scrollRemainderY += rawDy
                let wx = scrollRemainderX.rounded(.towardZero)
                let wy = scrollRemainderY.rounded(.towardZero)
                scrollRemainderX -= wx
                scrollRemainderY -= wy
                if scrollPhase == 4 || momentumPhase == 3 {
                    scrollRemainderX = 0
                    scrollRemainderY = 0
                }
                wheelX = Int32(clamping: Int(wx))
                wheelY = Int32(clamping: Int(wy))
            } else {
                wheelX = Int32(rawDx.rounded())
                wheelY = Int32(rawDy.rounded())
            }

            if wheelX == 0 && wheelY == 0 && scrollPhase == 0 && momentumPhase == 0 {
                return
            }

            if let cur = CGEvent(source: nil)?.location,
               (!mainBounds.contains(cur) || hypot(cur.x - point.x, cur.y - point.y) > 2.0) {
                CGWarpMouseCursorPosition(point)
                CGAssociateMouseAndMouseCursorPosition(1)
            }
            lastFullDesktopHoverPoint = point
            if let ev = CGEvent(scrollWheelEvent2Source: mouseEventSource, units: units, wheelCount: 2, wheel1: wheelY, wheel2: wheelX, wheel3: 0) {
                if isContinuous {
                    ev.setIntegerValueField(.scrollWheelEventIsContinuous, value: 1)
                    if scrollPhase != 0 || momentumPhase != 0 {
                        ev.setIntegerValueField(.scrollWheelEventScrollPhase, value: Int64(scrollPhase))
                        ev.setIntegerValueField(.scrollWheelEventMomentumPhase, value: Int64(momentumPhase))
                    }
                    ev.setDoubleValueField(.scrollWheelEventFixedPtDeltaAxis1, value: rawDy)
                    ev.setDoubleValueField(.scrollWheelEventFixedPtDeltaAxis2, value: rawDx)
                }
                Self.applyModifierFlags(flags, to: ev)
                ev.location = point
                ev.post(tap: .cghidEventTap)
            }

        case "key":
            let keyCode = Self.normalizedInjectedKeyCode(CGKeyCode(msg.key_code ?? 0), flags: flags)
            let isDown = msg.is_down ?? true
            let isRepeat = msg.is_repeat ?? false
            if isDown && keyCode == 9 && flags.contains(.maskCommand) {
                awaitPendingClipboardCommits()
            }
            postInjectedKeyEvent(
                keyCode: keyCode,
                isDown: isDown,
                isRepeat: isRepeat,
                flags: flags,
                useHIDTap: true,
                pid: 0
            )

        case "text_commit":
            guard let text = msg.text, !text.isEmpty else { return }
            releaseAllInjectedModifiers()
            let utf16 = Array(text.utf16)
            var idx = 0
            while idx < utf16.count {
                let end = min(idx + 16, utf16.count)
                var slice = Array(utf16[idx..<end])
                if let down = CGEvent(keyboardEventSource: privateEventSource, virtualKey: 0, keyDown: true),
                   let up = CGEvent(keyboardEventSource: privateEventSource, virtualKey: 0, keyDown: false) {
                    Self.applyModifierFlags([], to: down)
                    Self.applyModifierFlags([], to: up)
                    down.keyboardSetUnicodeString(stringLength: slice.count, unicodeString: &slice)
                    up.keyboardSetUnicodeString(stringLength: slice.count, unicodeString: &slice)
                    down.post(tap: .cghidEventTap)
                    up.post(tap: .cghidEventTap)
                }
                idx = end
            }

        default:
            break
        }
    }

    private func resizeRemoteWindow(
        windowID: CGWindowID,
        pid: pid_t,
        rawFrame: CGRect,
        windowLayer: Int,
        targetWidth: CGFloat,
        targetHeight: CGFloat
    ) {
        guard windowLayer <= 25,
              let matched = AXWindowLookup.find(pid: pid, windowID: windowID, frame: rawFrame) else {
            return
        }
        var isSettable: DarwinBoolean = false
        if AXUIElementIsAttributeSettable(matched, kAXSizeAttribute as CFString, &isSettable) == .success,
           !isSettable.boolValue {
            return
        }

        let displayBounds = containingDisplayBounds(for: rawFrame)
        let maxW = max(200, displayBounds.width - 12)
        let maxH = max(160, displayBounds.height - 28)
        var desiredSize = CGSize(
            width: max(160, min(targetWidth, maxW)),
            height: max(120, min(targetHeight, maxH))
        )
        if abs(desiredSize.width - rawFrame.width) < 4 && abs(desiredSize.height - rawFrame.height) < 4 {
            return
        }

        // If growing would push the right/bottom edge outside the containing display (e.g. off Virtual Display
        // onto the main display), pull the window origin inside the display first.
        var desiredOrigin = rawFrame.origin
        var needsMove = false
        if desiredOrigin.x + desiredSize.width > displayBounds.maxX - 4 {
            desiredOrigin.x = max(displayBounds.minX + 4, displayBounds.maxX - desiredSize.width - 4)
            needsMove = true
        }
        if desiredOrigin.y + desiredSize.height > displayBounds.maxY - 4 {
            desiredOrigin.y = max(displayBounds.minY + 24, displayBounds.maxY - desiredSize.height - 4)
            needsMove = true
        }
        if needsMove, let posVal = AXValueCreate(.cgPoint, &desiredOrigin) {
            AXUIElementSetAttributeValue(matched, kAXPositionAttribute as CFString, posVal)
        }

        if let sizeVal = AXValueCreate(.cgSize, &desiredSize) {
            AXUIElementSetAttributeValue(matched, kAXSizeAttribute as CFString, sizeVal)
            onWindowResized?(windowID)
            injectQueue.asyncAfter(deadline: .now() + .milliseconds(45)) { [weak self] in
                self?.onWindowResized?(windowID)
            }
        }
    }

    private func containingDisplayBounds(for frame: CGRect) -> CGRect {
        let center = CGPoint(x: frame.midX, y: frame.midY)
        if let vBounds = activeVirtualDisplayBounds(), vBounds.contains(center) {
            return vBounds
        }
        var displayCount: UInt32 = 0
        CGGetActiveDisplayList(0, nil, &displayCount)
        if displayCount > 0 {
            var displays = [CGDirectDisplayID](repeating: 0, count: Int(displayCount))
            CGGetActiveDisplayList(displayCount, &displays, &displayCount)
            for id in displays.prefix(Int(displayCount)) {
                let b = CGDisplayBounds(id)
                if b.contains(center) {
                    return b
                }
            }
        }
        return CGDisplayBounds(CGMainDisplayID())
    }

    /// Ensures the target window lies inside the active Virtual Display (in Scheme C) or inside a reachable physical
    /// display (in Scheme A), then computes the global click point.
    private func prepareWindowAndClickPoint(
        windowID: CGWindowID,
        rawFrame: CGRect,
        inset: CGPoint,
        windowLayer: Int,
        relX: CGFloat,
        relY: CGFloat,
        allowRelocate: Bool
    ) -> (rawFrame: CGRect, contentFrame: CGRect, point: CGPoint) {
        var currentRaw = rawFrame

        let isRelocatableWindow = windowLayer == 0 || (windowLayer <= 25 && currentRaw.width >= 140 && currentRaw.height >= 120)
        let activeVDForThisWindow: CGRect? = {
            guard let vBounds = activeVirtualDisplayBounds() else { return nil }
            if !mobileOnlyVirtualDisplay {
                return vBounds
            }
            if windowID != 0 && windowID == mobileTargetWindowID {
                return vBounds
            }
            if vBounds.insetBy(dx: -8, dy: -8).contains(CGPoint(x: currentRaw.midX, y: currentRaw.midY)) {
                return vBounds
            }
            return nil
        }()
        if allowRelocate, let vBounds = activeVDForThisWindow {
            // Scheme C: normal windows MUST stay completely inside the virtual display so no part of the window
            // overflows onto the adjacent main display (where WindowServer clips it and clicks hit main-screen apps).
            if isRelocatableWindow && !vBounds.insetBy(dx: -2, dy: -2).contains(currentRaw) {
                currentRaw = relocateWindowIntoVirtualDisplay(windowID: windowID, currentRaw: currentRaw, vBounds: vBounds)
            }
        }

        var contentFrame = CGRect(
            x: currentRaw.origin.x + inset.x,
            y: currentRaw.origin.y + inset.y,
            width: currentRaw.width - inset.x,
            height: currentRaw.height - inset.y
        )
        var clickPoint = CGPoint(x: contentFrame.origin.x + relX, y: contentFrame.origin.y + relY)

        if let vBounds = activeVDForThisWindow {
            // Strictly clamp clickPoint inside the virtual display (and ≥2pt above bottom row so bottom Dock never moves).
            let safe = vBounds.insetBy(dx: 2, dy: 2)
            clickPoint.x = min(max(clickPoint.x, safe.minX), safe.maxX)
            clickPoint.y = min(max(clickPoint.y, safe.minY), safe.maxY)
        } else if allowRelocate && isRelocatableWindow && !isPointOnAnyDisplay(clickPoint) {
            let nudged = nudgeWindowIntoDisplayBounds(windowID: windowID, for: clickPoint, rawFrame: currentRaw)
            currentRaw = nudged.rawFrame
            contentFrame = CGRect(
                x: currentRaw.origin.x + inset.x,
                y: currentRaw.origin.y + inset.y,
                width: currentRaw.width - inset.x,
                height: currentRaw.height - inset.y
            )
            clickPoint = CGPoint(x: contentFrame.origin.x + relX, y: contentFrame.origin.y + relY)
        }

        return (currentRaw, contentFrame, clickPoint)
    }

    /// Clamps (and if necessary shrinks) a normal window so it lies completely inside the virtual display.
    private func relocateWindowIntoVirtualDisplay(windowID: CGWindowID, currentRaw: CGRect, vBounds: CGRect) -> CGRect {
        let topMargin: CGFloat = 40
        let sideMargin: CGFloat = 16
        let area = CGRect(
            x: vBounds.minX + sideMargin,
            y: vBounds.minY + topMargin,
            width: vBounds.width - sideMargin * 2,
            height: vBounds.height - topMargin - sideMargin
        )
        guard let axWin = AXWindowLookup.find(pid: targetPID, windowID: windowID, frame: currentRaw) else {
            return currentRaw
        }
        var size = currentRaw.size
        if size.width > area.width || size.height > area.height {
            size = CGSize(width: min(size.width, area.width), height: min(size.height, area.height))
            AXWindowLookup.setSize(axWin, size)
            if let actual = AXWindowLookup.frame(of: axWin)?.size {
                size = actual
            }
        }
        var origin = currentRaw.origin
        if !vBounds.contains(CGPoint(x: currentRaw.midX, y: currentRaw.midY)) {
            origin = CGPoint(x: area.minX + 44, y: area.minY + 20)
        }
        origin.x = min(max(origin.x, area.minX), area.maxX - size.width)
        origin.y = min(max(origin.y, area.minY), area.maxY - size.height)
        AXWindowLookup.setPosition(axWin, origin)
        usleep(35_000)
        return AXWindowLookup.cgBounds(of: windowID) ?? AXWindowLookup.frame(of: axWin) ?? CGRect(origin: origin, size: size)
    }

    /// Identifies macOS system click-through overlay layers (`layer >= 20`, such as Dock / Stage Manager /
    /// Notification Center / Control Center / Window Server) across both English and localized system languages
    /// (e.g. `"程序坞"`, `"通知中心"`, `"控制中心"` on Simplified Chinese macOS).
    static func isClickThroughSystemOverlayWindow(
        owner: String?,
        bundleID: String?,
        layer: Int,
        bounds: CGRect?
    ) -> Bool {
        guard layer >= 20 else { return false }
        if let bid = bundleID?.lowercased() {
            if bid == "com.apple.notificationcenterui" ||
                bid == "com.apple.controlcenter" ||
                bid == "com.apple.windowmanager" ||
                bid == "com.apple.universalcontrol" {
                return true
            }
            if bid == "com.apple.dock",
               let b = bounds,
               b.width >= 500 && b.height >= 400 {
                return true
            }
        }
        if let owner {
            if owner == "Window Server" ||
                owner == "Notification Center" || owner == "通知中心" ||
                owner == "Control Center" || owner == "控制中心" ||
                owner == "WindowManager" {
                return true
            }
            if (owner == "Dock" || owner == "程序坞"),
               let b = bounds,
               b.width >= 500 && b.height >= 400 {
                return true
            }
        }
        return false
    }

    /// Returns the topmost on-screen normal/popover window at `point` (front-to-back WindowServer Z-order).
    private func topmostWindowAtPoint(_ point: CGPoint) -> (windowID: CGWindowID, pid: pid_t, layer: Int)? {
        guard let list = CGWindowListCopyWindowInfo([.optionOnScreenOnly, .excludeDesktopElements], kCGNullWindowID) as? [[String: Any]] else {
            return nil
        }
        for info in list {
            let layer = (info[kCGWindowLayer as String] as? NSNumber)?.intValue ?? 0
            guard layer >= 0 && layer < 400 else { continue }
            if let alpha = (info[kCGWindowAlpha as String] as? NSNumber)?.doubleValue, alpha <= 0.01 {
                continue
            }
            guard let dict = info[kCGWindowBounds as String] as? NSDictionary,
                  let bounds = CGRect(dictionaryRepresentation: dict),
                  bounds.contains(point) else {
                continue
            }
            let pid = (info[kCGWindowOwnerPID as String] as? NSNumber)?.int32Value ?? 0
            if layer >= 20 {
                let owner = info[kCGWindowOwnerName as String] as? String
                let bundleID = pid != 0 ? NSRunningApplication(processIdentifier: pid)?.bundleIdentifier : nil
                if Self.isClickThroughSystemOverlayWindow(owner: owner, bundleID: bundleID, layer: layer, bounds: bounds) {
                    continue
                }
            }
            let wid = (info[kCGWindowNumber as String] as? NSNumber)?.uint32Value ?? 0
            if wid != 0 && pid != 0 {
                return (wid, pid_t(pid), layer)
            }
        }
        return nil
    }

    /// Brings the target app and specific captured window (`windowID`) to the front using Accessibility API.
    /// Returns `true` if WindowServer focus / Z-order was changed (so caller can wait briefly before clicking).
    @discardableResult
    private func bringTargetWindowToFront(windowID: CGWindowID, rawFrame: CGRect, windowLayer: Int, clickPoint: CGPoint?) -> Bool {
        let pid = targetPID
        let wasActive = NSRunningApplication(processIdentifier: pid)?.isActive ?? false
        let topAtPoint = clickPoint.flatMap { topmostWindowAtPoint($0) }
        let isPopoverTarget = isKnownPopoverWindow(windowID, windowLayer: windowLayer)

        // If the click point lands on an already-open floating popover/menu (including layer-0 frameless Qt popups)
        // of the target app, NEVER raise a layer-0 main window or set `kAXMainAttribute` on the transient popup
        // (doing so dismisses the popover right before the click lands!).
        if isPopoverTarget || (topAtPoint != nil && topAtPoint!.pid == pid && (topAtPoint!.layer > 0 || activePopoverWindowIDs.contains(topAtPoint!.windowID))) {
            if !wasActive {
                let focusID = topAtPoint?.pid == pid ? topAtPoint!.windowID : windowID
                AXWindowLookup.activateProcess(pid, windowID: focusID)
                return true
            }
            return false
        }

        // If the target app is already active AND the exact target window is already the topmost window at `clickPoint`,
        // do not re-raise (avoids dismissing open popovers/menus when clicking back inside the window).
        if wasActive, let top = topAtPoint, top.windowID == windowID {
            return false
        }

        // For keyboard / text injection (`clickPoint == nil`), never re-raise a layer-0 main window over an open
        // floating popover (e.g. WeChat `@` picker, inline sticker suggestion, or Emoji Picker search field), and avoid
        // redundant `kAXRaiseAction` calls on every keystroke when `windowID` already holds focus inside the active app.
        if clickPoint == nil {
            if isPopoverTarget || (windowLayer == 0 && (targetAppHasOpenFloatingPopover() || isFloatingPopoverFocusedInsideApp(pid: pid))) {
                if !wasActive {
                    AXWindowLookup.activateProcess(pid)
                    return true
                }
                return false
            }
            if wasActive && AXWindowLookup.focusedWindowID(pid: pid) == windowID {
                return false
            }
        }

        if !wasActive {
            AXWindowLookup.activateProcess(pid, windowID: windowID)
        }

        // Raise the exact AXWindow matching `windowID` (never blindly raising `windows[0]` when another windowID was clicked).
        var raisedWindow = false
        if !isPopoverTarget,
           windowLayer <= 25,
           let matched = AXWindowLookup.find(pid: pid, windowID: windowID, frame: rawFrame),
           (windowLayer == 0 || AXWindowLookup.isStandardOrDialogWindow(matched)) {
            AXUIElementSetAttributeValue(matched, kAXMinimizedAttribute as CFString, kCFBooleanFalse)
            AXUIElementSetAttributeValue(matched, kAXMainAttribute as CFString, kCFBooleanTrue)
            AXUIElementSetAttributeValue(matched, kAXFocusedAttribute as CFString, kCFBooleanTrue)
            AXUIElementPerformAction(matched, kAXRaiseAction as CFString)
            raisedWindow = true
        }

        return !wasActive || raisedWindow
    }

    private func isFloatingPopoverFocusedInsideApp(pid: pid_t) -> Bool {
        guard let focusedID = AXWindowLookup.focusedWindowID(pid: pid),
              focusedID != 0,
              let resolved = resolveWindowTarget(for: focusedID) else {
            return false
        }
        return resolved.pid == pid && resolved.layer > 0
    }

    /// Ensures `windowID` is the focused AX window inside `pid` (without stealing global foreground focus in `silentMode`)
    /// so `postToPid` keyboard events (`Esc`, `←/→`, `⌘C`, IME text) hit the right child/chat window rather than `windows[0]`.
    private func ensureWindowFocusedInsideApp(windowID: CGWindowID, pid: pid_t, rawFrame: CGRect, windowLayer: Int) {
        guard windowID != 0, windowLayer <= 25, !isKnownPopoverWindow(windowID, windowLayer: windowLayer) else { return }
        if AXWindowLookup.focusedWindowID(pid: pid) == windowID {
            return
        }
        // When an interactive floating popover of the same app (e.g. WeChat `@` picker or Emoji Picker search box)
        // is open or holds AX keyboard focus, keep focus intact instead of raising the layer-0 parent window.
        if windowLayer == 0 && (hasTrackedOnScreenPopover() || isFloatingPopoverFocusedInsideApp(pid: pid)) {
            return
        }
        if let matched = AXWindowLookup.find(pid: pid, windowID: windowID, frame: rawFrame),
           (windowLayer == 0 || AXWindowLookup.isStandardOrDialogWindow(matched)) {
            AXWindowLookup.raise(matched)
            usleep(25_000)
        }
    }

    /// Deterministically closes ONLY `windowID` via the unified `AXWindowLookup.closeWindowSafely` pipeline
    /// (with WeChat Esc-first protection and no-fallthrough guard for preview/frameless windows).
    private func closeSpecificRemoteWindow(windowID: CGWindowID, pid: pid_t, rawFrame: CGRect, windowLayer: Int) {
        onBeforeCloseWindow?(windowID)
        AXWindowLookup.closeWindowSafely(
            windowID: windowID,
            pid: pid,
            rawFrame: rawFrame,
            windowLayer: windowLayer,
            sendCmdW: { [weak self] in
                guard let self else { return }
                if let down = CGEvent(keyboardEventSource: self.privateEventSource, virtualKey: 13 /* W */, keyDown: true),
                   let up = CGEvent(keyboardEventSource: self.privateEventSource, virtualKey: 13 /* W */, keyDown: false) {
                    self.transitionInjectedModifiers(to: .maskCommand, useHIDTap: true, pid: 0)
                    Self.applyModifierFlags(.maskCommand, to: down)
                    Self.applyModifierFlags(.maskCommand, to: up)
                    down.post(tap: .cghidEventTap)
                    usleep(12_000)
                    up.post(tap: .cghidEventTap)
                    self.releaseAllInjectedModifiers()
                }
            },
            onLog: { [weak self] msg in
                self?.onDebugLog?(msg)
            }
        )
    }

    private func isPointOnAnyDisplay(_ point: CGPoint) -> Bool {
        var displayCount: UInt32 = 0
        CGGetActiveDisplayList(0, nil, &displayCount)
        guard displayCount > 0 else { return true }
        var displays = [CGDirectDisplayID](repeating: 0, count: Int(displayCount))
        CGGetActiveDisplayList(displayCount, &displays, &displayCount)
        return displays.prefix(Int(displayCount)).contains { id in
            CGDisplayBounds(id).contains(point)
        }
    }

    /// Shifts a partially off-screen window minimally into its display so the requested click point becomes reachable.
    private func nudgeWindowIntoDisplayBounds(windowID: CGWindowID, for point: CGPoint, rawFrame: CGRect) -> (rawFrame: CGRect, point: CGPoint) {
        let mainBounds = CGDisplayBounds(CGMainDisplayID()).insetBy(dx: 8, dy: 28)
        var dx: CGFloat = 0
        var dy: CGFloat = 0
        if point.x < mainBounds.minX { dx = mainBounds.minX - point.x }
        else if point.x > mainBounds.maxX { dx = mainBounds.maxX - point.x }
        if point.y < mainBounds.minY { dy = mainBounds.minY - point.y }
        else if point.y > mainBounds.maxY { dy = mainBounds.maxY - point.y }

        let newOrigin = CGPoint(x: rawFrame.origin.x + dx, y: rawFrame.origin.y + dy)
        if let matched = AXWindowLookup.find(pid: targetPID, windowID: windowID, frame: rawFrame) {
            AXWindowLookup.setPosition(matched, newOrigin)
            usleep(25_000)
        }
        let updated = AXWindowLookup.cgBounds(of: windowID) ?? CGRect(origin: newOrigin, size: rawFrame.size)
        return (updated, CGPoint(x: point.x + dx, y: point.y + dy))
    }

    private func injectMouse(
        windowID: CGWindowID,
        rawFrame: CGRect,
        inset: CGPoint,
        windowLayer: Int,
        relX: CGFloat,
        relY: CGFloat,
        type: Int32,
        button: UInt32,
        clickCount: Int64,
        flags: CGEventFlags
    ) {
        // Remote cursor exited the Client proxy window (type == 4).
        if type == 4 {
            lastMultiClickAnchor = nil
            if !targetAppHasOpenFloatingPopover() {
                scheduleHostCursorRestore(delayMs: 15, forceEvenIfPopoverOpen: true)
            }
            return
        }

        let isPopoverTarget = isKnownPopoverWindow(windowID, windowLayer: windowLayer)

        // Handle hover moves (type == 0) for live cursor-shape sync AND floating popover hover tracking
        // (e.g., highlighting `@他` in WeChat's avatar menu, `@` member rows, or emoji sticker hover previews).
        if type == 0 {
            let now = CFAbsoluteTimeGetCurrent()
            let approxPoint = CGPoint(
                x: rawFrame.origin.x + inset.x + relX,
                y: rawFrame.origin.y + inset.y + relY
            )
            if shouldSuppressPostClickHoverMove(windowID: windowID, point: approxPoint, now: now) {
                return
            }
            if now - lastHoverTime < (isPopoverTarget ? 0.016 : 0.03) { return }
            lastHoverTime = now

            let hasOpenPopover = isPopoverTarget || (windowLayer > 0) || targetAppHasOpenFloatingPopover()
            // When no floating popover is open, respect silentMode / Virtual Display cursor isolation so normal
            // mouse movements over the main window never pull the host user's physical cursor away.
            // As soon as a floating popover (like WeChat's emoji panel) IS open, we MUST warp & post `.mouseMoved`
            // so AppKit's `NSTrackingArea` delivers `mouseEntered`/`mouseMoved` to each sticker cell!
            guard hasOpenPopover || (hoverCursorSync && !silentMode && activeVirtualDisplayBounds() == nil) else {
                return
            }

            let isTargetActive = NSRunningApplication(processIdentifier: targetPID)?.isActive ?? false
            if !isTargetActive && hasOpenPopover {
                let appAX = AXUIElementCreateApplication(targetPID)
                AXUIElementSetAttributeValue(appAX, kAXFrontmostAttribute as CFString, kCFBooleanTrue)
                NSRunningApplication(processIdentifier: targetPID)?.activate()
            } else if !isTargetActive {
                return
            }

            let prepared = prepareWindowAndClickPoint(
                windowID: windowID,
                rawFrame: rawFrame,
                inset: inset,
                windowLayer: windowLayer,
                relX: relX,
                relY: relY,
                allowRelocate: false
            )
            if hasOpenPopover {
                captureHostCursorBeforeWarp()
            }
            CGWarpMouseCursorPosition(prepared.point)
            CGAssociateMouseAndMouseCursorPosition(1)
            if let move = makeInjectedMouseCGEvent(
                type: .mouseMoved,
                point: prepared.point,
                button: .left,
                flags: flags
            ) {
                move.post(tap: .cghidEventTap)
            }
            inspectAndEmitCursorShape()
            if hasOpenPopover {
                scheduleHostCursorRestore(delayMs: 350, forceEvenIfPopoverOpen: false)
            }
            return
        }

        let cgButton: CGMouseButton = button == 1 ? .right : (button == 2 ? .center : .left)
        let cgType: CGEventType
        switch (type, cgButton) {
        case (0, _): cgType = .mouseMoved
        case (1, .right): cgType = .rightMouseDown
        case (2, .right): cgType = .rightMouseUp
        case (3, .right): cgType = .rightMouseDragged
        case (1, .center): cgType = .otherMouseDown
        case (2, .center): cgType = .otherMouseUp
        case (3, .center): cgType = .otherMouseDragged
        case (1, _): cgType = .leftMouseDown
        case (2, _): cgType = .leftMouseUp
        case (3, _): cgType = .leftMouseDragged
        default: cgType = .mouseMoved
        }

        let prepared = prepareWindowAndClickPoint(
            windowID: windowID,
            rawFrame: rawFrame,
            inset: inset,
            windowLayer: windowLayer,
            relX: relX,
            relY: relY,
            allowRelocate: type == 1
        )
        let clickPoint = resolveMultiClickAdjustedPoint(
            windowID: windowID,
            button: cgButton,
            type: type,
            clickCount: clickCount,
            rawPoint: prepared.point
        )

        var dragDeltaX: Int64 = 0
        var dragDeltaY: Int64 = 0
        var eventNumberForPost = activeMouseEventNumber
        let normalizedClicks = max(1, clickCount)

        if type == 1 {
            beginMousePress(cgButton, at: clickPoint)
            eventNumberForPost = activeMouseEventNumber
            captureHostCursorBeforeWarp()

            let changedZOrder = bringTargetWindowToFront(
                windowID: windowID,
                rawFrame: prepared.rawFrame,
                windowLayer: windowLayer,
                clickPoint: clickPoint
            )
            onDebugLog?(L10n.f("log.input_injected_click", clickPoint.x, clickPoint.y, windowID))
            if changedZOrder {
                // Give WindowServer 55ms to commit frontmost activation / window raise before hit-testing the click.
                usleep(55_000)
            }
            if let topAfter = topmostWindowAtPoint(clickPoint), topAfter.pid != targetPID {
                AXWindowLookup.activateProcess(targetPID, windowID: windowID)
                if !isPopoverTarget,
                   windowLayer <= 25,
                   let matched = AXWindowLookup.find(pid: targetPID, windowID: windowID, frame: prepared.rawFrame) {
                    AXWindowLookup.raise(matched)
                }
                usleep(35_000)
                if let stillTop = topmostWindowAtPoint(clickPoint), stillTop.pid != targetPID {
                    OpenUULogger.shared.warn(
                        "INPUT",
                        "click (\(Int(clickPoint.x)),\(Int(clickPoint.y))) win=\(windowID) pid=\(targetPID) occluded by win=\(stillTop.windowID) pid=\(stillTop.pid) layer=\(stillTop.layer)"
                    )
                }
            }
            // Teleport cursor across display boundaries (required on macOS for secondary/virtual displays!).
            // On sequential multi-clicks (`clickCount >= 2`) where focus did not change and the cursor is already
            // parked at `clickPoint`, skip the redundant `.mouseMoved` + 8-16ms settle sleep so Click 2 lands promptly.
            let cursorAlreadyParkedAtClickPoint: Bool = {
                guard normalizedClicks >= 2, !changedZOrder, let cur = CGEvent(source: nil)?.location else { return false }
                return hypot(cur.x - clickPoint.x, cur.y - clickPoint.y) <= 1.5
            }()
            if !cursorAlreadyParkedAtClickPoint {
                CGWarpMouseCursorPosition(clickPoint)
                CGAssociateMouseAndMouseCursorPosition(1)
                if let move = makeInjectedMouseCGEvent(
                    type: .mouseMoved,
                    point: clickPoint,
                    button: cgButton,
                    flags: flags
                ) {
                    move.post(tap: .cghidEventTap)
                }
                // Give popovers/context menus (e.g. Qt QMenu / WeChat avatar right-click menu) a full 16ms 60Hz runloop
                // turn after `.mouseMoved` so `activeAction` highlights the hovered menu item before `leftMouseDown` lands.
                let preClickSettleUS: useconds_t = (isPopoverTarget || windowLayer > 0 || activeVirtualDisplayBounds() != nil) ? 16_000 : 8_000
                usleep(preClickSettleUS)
            }
        } else if type == 3 {
            pendingCursorRestore?.cancel()
            pendingCursorRestore = nil
            paceMouseDragStepAfterPress()
            let delta = Self.computeSubpixelPreservingDragDelta(to: clickPoint, anchor: &lastDragDeltaAnchorPoint)
            dragDeltaX = delta.dx
            dragDeltaY = delta.dy
            lastMouseEventPoint = clickPoint
            // Do NOT call CGWarpMouseCursorPosition on every drag tick (it suppresses drag deltas and breaks
            // AppKit/WeChat drag initiation on Virtual Displays!). Only warp if the cursor drifted off-display.
            if isPointOnVirtualDisplay(clickPoint),
               let cur = CGEvent(source: nil)?.location,
               !isPointOnVirtualDisplay(cur) {
                CGWarpMouseCursorPosition(clickPoint)
                CGAssociateMouseAndMouseCursorPosition(1)
            }
        } else if type == 2 {
            if remoteMouseButton == cgButton {
                eventNumberForPost = activeMouseEventNumber
                remoteMouseButton = nil
                activeMouseEventNumber = 0
                activeDragStepCount = 0
                lastMouseDragPostedAt = 0
                activePressStartPoint = nil
                lastMouseEventPoint = nil
                lastDragDeltaAnchorPoint = nil
            }
            pendingCursorRestore?.cancel()
            pendingCursorRestore = nil
            // When `mouseDown` slept 55ms+ to activate/raise the window, `mouseUp` is often already queued on
            // `injectQueue` <0.1ms behind it; enforce at least one 16ms runloop turn between down and up so
            // draggable items (such as WeChat image bubbles and web link cards) reliably complete click hit-testing.
            let elapsedSinceDown = CFAbsoluteTimeGetCurrent() - lastMouseDownPostedAt
            if elapsedSinceDown >= 0 && elapsedSinceDown < 0.016 {
                let remainUS = useconds_t(((0.016 - elapsedSinceDown) * 1_000_000).rounded())
                if remainUS > 0 {
                    usleep(remainUS)
                }
            }
            // Only re-warp before mouseUp if the host physical mouse actually drifted away from clickPoint.
            if let cur = CGEvent(source: nil)?.location,
               hypot(cur.x - clickPoint.x, cur.y - clickPoint.y) > 2.0 {
                CGWarpMouseCursorPosition(clickPoint)
                CGAssociateMouseAndMouseCursorPosition(1)
            }
        }

        if type == 1 && !flags.isEmpty {
            transitionInjectedModifiers(to: flags, useHIDTap: true, pid: 0)
        }
        if let ev = makeInjectedMouseCGEvent(
            type: cgType,
            point: clickPoint,
            button: cgButton,
            clickCount: normalizedClicks,
            eventNumber: eventNumberForPost,
            deltaX: dragDeltaX,
            deltaY: dragDeltaY,
            flags: flags
        ) {
            ev.post(tap: .cghidEventTap)
            if type == 1 {
                lastMouseDownPostedAt = CFAbsoluteTimeGetCurrent()
            } else if type == 3 {
                lastMouseDragPostedAt = CFAbsoluteTimeGetCurrent()
            }
        }
        if type == 2 && (!flags.isEmpty || !activeInjectedModifiers.isEmpty) {
            restoreOrReleaseModifiersAfterAction(useHIDTap: true, pid: 0)
        }

        // Proactively detect when the remote app (e.g. WeChat) populates macOS's `.drag` pasteboard as soon as
        // a drag starts so the Client can immediately render an in-window drag follower ("跟着走") and have the
        // transfer pre-staged for instant native NSDraggingSession handoff when crossing the proxy window border.
        if type == 3, cgButton == .left {
            probeDragPasteboardDuringLeftDrag()
        } else if type == 2 {
            resetDragOutSessionState(captureBaseline: false)
        }

        if type == 1 || type == 3 {
            mouseClickInspectGen &+= 1
            isHostCursorRestored = false
        }

        if type == 2 && cgButton == .left {
            schedulePostClickCursorInspection()
        } else if type == 2 {
            inspectAndEmitCursorShape()
        }

        if type == 2 {
            if cgButton == .left {
                onWindowLeftClickReleased?(windowID, relX, relY, prepared.contentFrame.size)
            }
            // Wait past `NSEvent.doubleClickInterval` (~580ms) AFTER mouseUp before restoring the Host cursor so
            // sequential double/triple clicks never experience an intermediate cursor warp back into the target window.
            scheduleHostCursorRestore(delayMs: Self.postClickCursorRestoreDelayMs)
        }
    }

    private func schedulePostClickCursorInspection() {
        mouseClickInspectGen &+= 1
        let gen = mouseClickInspectGen
        isHostCursorRestored = false
        // Sample after +50ms (forceEmit) and +110ms once AppKit / WebKit / Electron has processed the click
        // at the warped coordinates (avoiding transient 0ms stale I-beam readings from a prior focused field).
        for (delayMs, shouldForce) in [(50, true), (110, false)] {
            injectQueue.asyncAfter(deadline: .now() + .milliseconds(delayMs)) { [weak self] in
                guard let self,
                      self.mouseClickInspectGen == gen,
                      !self.isRemoteMouseButtonDown,
                      !self.isHostCursorRestored else { return }
                self.inspectAndEmitCursorShape(forceEmit: shouldForce)
            }
        }
    }

    private func inspectAndEmitCursorShape(forceEmit: Bool = false) {
        DispatchQueue.main.async { [weak self] in
            guard let self else { return }
            let kind = Self.classifySystemCursor()
            if forceEmit || kind != self.lastCursorKind {
                self.lastCursorKind = kind
                self.onCursorKindChanged?(kind)
            }
        }
    }

    @MainActor
    private static func classifySystemCursor() -> String {
        guard let current = NSCursor.currentSystem,
              let curData = current.image.tiffRepresentation else {
            return "arrow"
        }
        let candidates: [(String, NSCursor)] = [
            ("ibeam", .iBeam),
            ("pointing_hand", .pointingHand),
            ("resize_lr", .resizeLeftRight),
            ("resize_ud", .resizeUpDown),
            ("resize_left", .resizeLeft),
            ("resize_right", .resizeRight),
            ("resize_up", .resizeUp),
            ("resize_down", .resizeDown),
            ("open_hand", .openHand),
            ("closed_hand", .closedHand),
            ("crosshair", .crosshair),
            ("drag_copy", .dragCopy),
            ("drag_link", .dragLink),
            ("not_allowed", .operationNotAllowed),
            ("arrow", .arrow),
        ]
        for (name, cursor) in candidates {
            if cursor.image.tiffRepresentation == curData {
                return name
            }
        }
        if isSlenderIBeamGlyph(current.image, hotSpot: current.hotSpot) {
            return "ibeam"
        }
        return "arrow"
    }

    /// Rasterizes `image` into a 32x32 alpha buffer to distinguish genuine custom I-beam cursors
    /// (tall, slender vertical stem with centered hotspot) from square centered-hotspot cursors
    /// (`openHand`, `closedHand`, `crosshair`, `resizeUpDown`, etc.) whose WindowServer single-scale
    /// TIFF representation does not byte-match multi-representation `NSCursor` system constants.
    @MainActor
    private static func isSlenderIBeamGlyph(_ image: NSImage, hotSpot: NSPoint) -> Bool {
        let sz = image.size
        guard sz.width > 0, sz.height > 0 else { return false }
        let hsNormX = Double(hotSpot.x / sz.width)
        let hsNormY = Double(hotSpot.y / sz.height)
        guard abs(hsNormX - 0.5) <= 0.20 && abs(hsNormY - 0.5) <= 0.24 else {
            return false
        }

        let grid = 32
        var buf = [UInt8](repeating: 0, count: grid * grid * 4)
        let colorSpace = CGColorSpaceCreateDeviceRGB()
        guard let ctx = CGContext(
            data: &buf,
            width: grid,
            height: grid,
            bitsPerComponent: 8,
            bytesPerRow: grid * 4,
            space: colorSpace,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
        ) else {
            return false
        }

        NSGraphicsContext.saveGraphicsState()
        NSGraphicsContext.current = NSGraphicsContext(cgContext: ctx, flipped: false)
        image.draw(in: CGRect(x: 0, y: 0, width: grid, height: grid), from: .zero, operation: .copy, fraction: 1.0)
        NSGraphicsContext.restoreGraphicsState()

        var minX = grid
        var maxX = -1
        var minY = grid
        var maxY = -1
        var thinRows = 0
        var activeRows = 0

        for y in 0..<grid {
            var rowMinX = grid
            var rowMaxX = -1
            for x in 0..<grid {
                if buf[(y * grid + x) * 4 + 3] >= 36 {
                    if x < minX { minX = x }
                    if x > maxX { maxX = x }
                    if y < minY { minY = y }
                    if y > maxY { maxY = y }
                    if x < rowMinX { rowMinX = x }
                    if x > rowMaxX { rowMaxX = x }
                }
            }
            if rowMaxX >= rowMinX {
                activeRows += 1
                if (rowMaxX - rowMinX + 1) <= 8 {
                    thinRows += 1
                }
            }
        }

        guard maxX >= minX, maxY >= minY, activeRows >= 12 else { return false }
        let glyphW = maxX - minX + 1
        let glyphH = maxY - minY + 1
        guard glyphH >= 14,
              glyphW >= 1,
              glyphW <= 14,
              Double(glyphH) >= Double(glyphW) * 1.85,
              Double(thinRows) >= Double(activeRows) * 0.55 else {
            return false
        }

        let glyphMidX = (Double(minX + maxX) + 1.0) / (2.0 * Double(grid))
        return abs(hsNormX - glyphMidX) <= 0.18
    }

    private static let modifierKeySequence: [(flag: CGEventFlags, keyCode: CGKeyCode)] = [
        (.maskCommand, 55),
        (.maskControl, 59),
        (.maskAlternate, 58),
        (.maskShift, 56)
    ]

    /// Replaces any flags inherited from `privateEventSource`. Pass `keyCode` only for real key presses, so that
    /// arrow / navigation / function keys keep their intrinsic flags (see `InjectedKeyFlags`).
    private static func applyModifierFlags(_ modifiers: CGEventFlags, to event: CGEvent, keyCode: CGKeyCode? = nil) {
        event.flags = InjectedKeyFlags.resolve(current: event.flags, modifiers: modifiers, keyCode: keyCode)
    }

    private static func modifierFlag(for keyCode: CGKeyCode) -> CGEventFlags {
        switch keyCode {
        case 54, 55: return .maskCommand
        case 56, 60: return .maskShift
        case 58, 61: return .maskAlternate
        case 59, 62: return .maskControl
        default: return []
        }
    }

    private func emitModifierTransitions(
        from current: CGEventFlags,
        to desired: CGEventFlags,
        useHIDTap: Bool,
        pid: pid_t
    ) {
        var running = current
        // Press newly added modifiers first
        for item in Self.modifierKeySequence where !running.contains(item.flag) && desired.contains(item.flag) {
            running.insert(item.flag)
            if let ev = CGEvent(keyboardEventSource: privateEventSource, virtualKey: item.keyCode, keyDown: true) {
                ev.type = .flagsChanged
                Self.applyModifierFlags(running, to: ev)
                if useHIDTap {
                    ev.post(tap: .cghidEventTap)
                } else if pid != 0 {
                    ev.postToPid(pid)
                }
            }
        }
        // Release removed modifiers in reverse order
        for item in Self.modifierKeySequence.reversed() where running.contains(item.flag) && !desired.contains(item.flag) {
            running.remove(item.flag)
            if let ev = CGEvent(keyboardEventSource: privateEventSource, virtualKey: item.keyCode, keyDown: false) {
                ev.type = .flagsChanged
                Self.applyModifierFlags(running, to: ev)
                if useHIDTap {
                    ev.post(tap: .cghidEventTap)
                } else if pid != 0 {
                    ev.postToPid(pid)
                }
            }
        }
    }

    private func transitionInjectedModifiers(to rawDesired: CGEventFlags, useHIDTap: Bool, pid: pid_t) {
        let desired = rawDesired.intersection([.maskShift, .maskControl, .maskAlternate, .maskCommand])
        if !activeInjectedModifiers.isEmpty &&
            (activeModifiersUsedHIDTap != useHIDTap || (!useHIDTap && activeModifiersPID != pid)) {
            emitModifierTransitions(
                from: activeInjectedModifiers,
                to: [],
                useHIDTap: activeModifiersUsedHIDTap,
                pid: activeModifiersPID
            )
            activeInjectedModifiers = []
            activeModifiersUsedHIDTap = false
            activeModifiersPID = 0
        }
        if activeInjectedModifiers == desired {
            return
        }
        emitModifierTransitions(from: activeInjectedModifiers, to: desired, useHIDTap: useHIDTap, pid: pid)
        activeInjectedModifiers = desired
        activeModifiersUsedHIDTap = desired.isEmpty ? false : useHIDTap
        activeModifiersPID = (desired.isEmpty || useHIDTap) ? 0 : pid
    }

    private func releaseAllInjectedModifiers() {
        guard !activeInjectedModifiers.isEmpty else { return }
        emitModifierTransitions(
            from: activeInjectedModifiers,
            to: [],
            useHIDTap: activeModifiersUsedHIDTap,
            pid: activeModifiersPID
        )
        activeInjectedModifiers = []
        activeModifiersUsedHIDTap = false
        activeModifiersPID = 0
    }

    private func restoreOrReleaseModifiersAfterAction(useHIDTap: Bool, pid: pid_t) {
        if explicitHeldModifiers.isEmpty {
            releaseAllInjectedModifiers()
        } else {
            transitionInjectedModifiers(to: explicitHeldModifiers, useHIDTap: useHIDTap, pid: pid)
        }
    }

    private func postInjectedKeyEvent(
        keyCode: CGKeyCode,
        isDown: Bool,
        isRepeat: Bool,
        flags: CGEventFlags,
        useHIDTap: Bool,
        pid: pid_t
    ) {
        let cleanFlags = flags.intersection([.maskShift, .maskControl, .maskAlternate, .maskCommand])
        if Self.isModifierKeyCode(keyCode) {
            let ownFlag = Self.modifierFlag(for: keyCode)
            if isDown {
                explicitHeldModifiers.insert(ownFlag)
            } else {
                explicitHeldModifiers.remove(ownFlag)
            }
            let nextFlags = isDown
                ? activeInjectedModifiers.union(cleanFlags).union(ownFlag)
                : explicitHeldModifiers.union(cleanFlags.subtracting(ownFlag))
            transitionInjectedModifiers(to: nextFlags, useHIDTap: useHIDTap, pid: pid)
            return
        }

        if isDown {
            transitionInjectedModifiers(to: cleanFlags.union(explicitHeldModifiers), useHIDTap: useHIDTap, pid: pid)
        }

        if let ev = CGEvent(keyboardEventSource: privateEventSource, virtualKey: keyCode, keyDown: isDown) {
            Self.applyModifierFlags(cleanFlags.union(explicitHeldModifiers), to: ev, keyCode: keyCode)
            let autorepeat = InjectedKeyFlags.autorepeatFieldValue(
                isDown: isDown,
                isRepeat: isRepeat,
                useHIDTap: useHIDTap,
                keyCode: keyCode
            )
            if autorepeat != 0 {
                ev.setIntegerValueField(.keyboardEventAutorepeat, value: autorepeat)
            }
            if useHIDTap {
                ev.post(tap: .cghidEventTap)
            } else if pid != 0 {
                ev.postToPid(pid)
            }
        }

        if !isDown {
            // Keep Command held across `⌘Tab` keyUp on HID tap so macOS App Switcher stays open until
            // `FullDesktopSystemShortcutTap` or mobile held-Command release sends explicit Left Command (`keyCode == 55`) release.
            let keepCmdForAppSwitcher = useHIDTap && keyCode == 48 /* Tab */ && cleanFlags.contains(.maskCommand)
            if !keepCmdForAppSwitcher && !activeInjectedModifiers.isEmpty {
                restoreOrReleaseModifiersAfterAction(useHIDTap: useHIDTap, pid: pid)
            }
        }
    }

    private func injectUnicodeText(_ text: String, windowLayer: Int = 0) {
        let utf16 = Array(text.utf16)
        let chunkSize = 16
        var idx = 0
        while idx < utf16.count {
            let end = min(idx + chunkSize, utf16.count)
            var slice = Array(utf16[idx..<end])
            if let down = CGEvent(keyboardEventSource: privateEventSource, virtualKey: 0, keyDown: true),
               let up = CGEvent(keyboardEventSource: privateEventSource, virtualKey: 0, keyDown: false) {
                Self.applyModifierFlags([], to: down)
                Self.applyModifierFlags([], to: up)
                down.keyboardSetUnicodeString(stringLength: slice.count, unicodeString: &slice)
                up.keyboardSetUnicodeString(stringLength: slice.count, unicodeString: &slice)
                if silentMode {
                    down.postToPid(targetPID)
                    up.postToPid(targetPID)
                } else {
                    bringTargetWindowToFront(windowID: targetWindowID, rawFrame: fallbackFrame, windowLayer: windowLayer, clickPoint: nil)
                    down.post(tap: .cghidEventTap)
                    up.post(tap: .cghidEventTap)
                }
            }
            idx = end
        }
    }

    private static func isModifierKeyCode(_ keyCode: CGKeyCode) -> Bool {
        switch keyCode {
        case 54, 55, 56, 58, 59, 60, 61, 62:
            return true
        default:
            return false
        }
    }

    private static func normalizedInjectedKeyCode(_ raw: CGKeyCode, flags: CGEventFlags) -> CGKeyCode {
        if raw == 76 /* Keypad Enter */ {
            return 36 /* Return */
        }
        if flags.contains(.maskCommand) || flags.contains(.maskControl) {
            switch raw {
            case 69, 81: return 24 // Keypad + / = -> = (+)
            case 78: return 27     // Keypad -     -> -
            case 75: return 44     // Keypad /     -> /
            case 65: return 47     // Keypad .     -> .
            case 82: return 29     // Keypad 0     -> 0
            case 83: return 18     // Keypad 1     -> 1
            case 84: return 19     // Keypad 2     -> 2
            case 85: return 20     // Keypad 3     -> 3
            case 86: return 21     // Keypad 4     -> 4
            case 87: return 23     // Keypad 5     -> 5
            case 88: return 22     // Keypad 6     -> 6
            case 89: return 26     // Keypad 7     -> 7
            case 91: return 28     // Keypad 8     -> 8
            case 92: return 25     // Keypad 9     -> 9
            default: break
            }
        }
        return raw
    }

    private func cgFlags(from mask: UInt32) -> CGEventFlags {
        var flags: CGEventFlags = []
        if (mask & 1) != 0 { flags.insert(.maskShift) }
        if (mask & 2) != 0 { flags.insert(.maskControl) }
        if (mask & 4) != 0 { flags.insert(.maskAlternate) }
        if (mask & 8) != 0 { flags.insert(.maskCommand) }
        return flags
    }

    private func probeDragPasteboardDuringLeftDrag() {
        if !dragOutEmittedForCurrentDrag {
            checkDragPasteboardForDragOut()
            if !dragOutEmittedForCurrentDrag && !dragOutProbeWaveInFlight {
                dragOutProbeWaveInFlight = true
                let gen = dragSessionGeneration
                let delays = [35, 90, 180, 320]
                for (idx, delayMs) in delays.enumerated() {
                    let isLastInWave = idx == delays.count - 1
                    injectQueue.asyncAfter(deadline: .now() + .milliseconds(delayMs)) { [weak self] in
                        guard let self, self.dragSessionGeneration == gen else { return }
                        if isLastInWave {
                            // Allow subsequent drag motion to re-arm another probe wave if the user paused
                            // before crossing the remote toolkit's drag-initiation distance threshold.
                            self.dragOutProbeWaveInFlight = false
                        }
                        self.checkDragPasteboardForDragOut()
                    }
                }
            }
        }
        let now = CFAbsoluteTimeGetCurrent()
        if now - lastDragCursorInspectTime >= 0.065 {
            lastDragCursorInspectTime = now
            inspectAndEmitCursorShape()
        }
    }

    private func checkDragPasteboardForDragOut() {
        guard isRemoteMouseButtonDown, !dragOutEmittedForCurrentDrag, !dragOutExtractInFlight else { return }
        let dragPB = NSPasteboard(name: .drag)
        let currentCount = dragPB.changeCount
        guard currentCount != dragPasteboardBaselineCount else { return }

        let regularFiles = Self.extractRegularFileURLs(from: dragPB)
        if !regularFiles.isEmpty {
            dragOutEmittedForCurrentDrag = true
            let names = regularFiles.map(\.lastPathComponent).joined(separator: ", ")
            OpenUULogger.shared.info("DRAG", "detected files count=\(regularFiles.count) names=[\(names)]")
            onDragOutFilesDetected?(regularFiles)
            return
        }

        // Fallback: some apps (e.g. WeChat image bubbles) put raw PNG/TIFF image bytes on `.drag` instead of a fileURL.
        // Snapshot the raw pasteboard data quickly and perform heavy TIFF->PNG compression + disk write off `injectQueue`
        // so live `leftMouseDragged` events never stall behind image encoding!
        let rawPNG = dragPB.data(forType: .png)
        let rawTIFF = (rawPNG == nil || rawPNG?.isEmpty == true) ? dragPB.data(forType: .tiff) : nil
        if (rawPNG != nil && !(rawPNG!.isEmpty)) || (rawTIFF != nil && !(rawTIFF!.isEmpty)) {
            let gen = dragSessionGeneration
            dragOutExtractInFlight = true
            dragOutExtractQueue.async { [weak self] in
                let tempImgURL = Self.encodeDraggedImageToTempFile(rawPNG: rawPNG, rawTIFF: rawTIFF)
                guard let self else { return }
                self.injectQueue.async { [weak self] in
                    guard let self else { return }
                    self.dragOutExtractInFlight = false
                    guard self.dragSessionGeneration == gen,
                          self.isRemoteMouseButtonDown,
                          !self.dragOutEmittedForCurrentDrag,
                          let tempImgURL else {
                        if let tempImgURL {
                            try? FileManager.default.removeItem(at: tempImgURL)
                        }
                        return
                    }
                    self.dragOutEmittedForCurrentDrag = true
                    OpenUULogger.shared.info("DRAG", "detected raw image -> temp=\(tempImgURL.lastPathComponent)")
                    self.onDragOutFilesDetected?([tempImgURL])
                }
            }
            return
        }
        if lastLoggedUnsupportedDragPBCount != currentCount {
            lastLoggedUnsupportedDragPBCount = currentCount
            let typeNames = (dragPB.types ?? []).map(\.rawValue).joined(separator: ", ")
            OpenUULogger.shared.debug("DRAG", "dragPB changed count=\(currentCount) no file/img types=[\(typeNames)]")
        }
    }

    private static func encodeDraggedImageToTempFile(rawPNG: Data?, rawTIFF: Data?) -> URL? {
        var pngData: Data?
        if let rawPNG, !rawPNG.isEmpty {
            pngData = rawPNG
        } else if let rawTIFF, !rawTIFF.isEmpty,
                  let rep = NSBitmapImageRep(data: rawTIFF),
                  let converted = rep.representation(using: .png, properties: [:]) {
            pngData = converted
        }
        guard let data = pngData, data.count <= 32 * 1024 * 1024 else { return nil }
        let dir = FileManager.default.temporaryDirectory.appendingPathComponent("openuu-dragout", isDirectory: true)
        try? FileManager.default.createDirectory(at: dir, withIntermediateDirectories: true)
        let ts = Int(Date().timeIntervalSince1970 * 1000)
        let url = dir.appendingPathComponent("image-\(ts).png")
        do {
            try data.write(to: url)
            return url
        } catch {
            return nil
        }
    }

    static func extractRegularFileURLs(from pb: NSPasteboard) -> [URL] {
        var collected: [URL] = []
        var seen: Set<String> = []
        func appendIfValid(_ rawURL: URL) {
            guard rawURL.isFileURL else { return }
            // Resolve macOS `file:///.file/id=...` file-reference URLs placed on `.drag` pasteboard items.
            let url = ((rawURL as NSURL).filePathURL ?? rawURL).standardizedFileURL
            let path = url.path
            guard !path.isEmpty, seen.insert(path).inserted else { return }
            var isDir: ObjCBool = false
            let fm = FileManager.default
            guard fm.fileExists(atPath: path, isDirectory: &isDir), !isDir.boolValue else { return }
            let maxBytes: Int64 = 512 * 1024 * 1024
            let size = (try? fm.attributesOfItem(atPath: path)[.size] as? Int64) ?? -1
            if size >= 0 && size <= maxBytes {
                collected.append(url)
            }
        }

        if let paths = pb.propertyList(forType: NSPasteboard.PasteboardType("NSFilenamesPboardType")) as? [String] {
            for p in paths {
                appendIfValid(URL(fileURLWithPath: p))
            }
        }
        if let urls = pb.readObjects(forClasses: [NSURL.self], options: [.urlReadingFileURLsOnly: true]) as? [URL] {
            for u in urls {
                appendIfValid(u)
            }
        }
        if let items = pb.pasteboardItems {
            for item in items {
                if let str = item.string(forType: .fileURL), let u = URL(string: str) {
                    appendIfValid(u)
                }
            }
        }
        return collected
    }
}
