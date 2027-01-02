import AppKit
import ApplicationServices
import CoreGraphics
import Foundation

final class VirtualDisplayManager {
    var displayID: CGDirectDisplayID { 0 }
    var isMobileViewportActive: Bool { false }
    func destroyVirtualDisplay() {}
    static func physicalDisplayBounds(excluding _: CGDirectDisplayID) -> [CGRect] { [] }
}

enum MultiWindowCaptureManager {
    static let fullDesktopWindowID: UInt32 = 0xFFFF_FFFE
}

final class OpenUULogger: @unchecked Sendable {
    static let shared = OpenUULogger()
    func info(_ _: String, _ _: String) {}
    func warn(_ _: String, _ _: String) {}
}

enum AXWindowLookup {
    static func find(pid _: pid_t, windowID _: CGWindowID, frame _: CGRect?) -> AXUIElement? { nil }
    static func title(of _: AXUIElement) -> String? { nil }
    static func isMinimized(_ _: AXUIElement) -> Bool { false }
    static func isFullScreen(_ _: AXUIElement) -> Bool { false }
    static func unminimize(_ _: AXUIElement) {}
    static func frame(of _: AXUIElement) -> CGRect? { nil }
    static func cgBounds(of _: CGWindowID) -> CGRect? { nil }
    static func setSize(_ _: AXUIElement, _ _: CGSize) -> Bool { true }
    static func setPosition(_ _: AXUIElement, _ _: CGPoint) -> Bool { true }
    static func activateProcess(_ _: pid_t, windowID _: CGWindowID) {}
    static func raise(_ _: AXUIElement) {}
}

@main
struct MobileViewportDensityTests {
    static func main() {
        // 1. Short laptop screen (1366x700 workArea) at default 100% density (430pt, policy=0)
        // stays 0-black-bar proportional fit.
        let stdShort = MobileViewportCoordinator.resolveTargetSize(
            availW: 1350,
            availH: 700,
            canvasWidthPt: 393,
            canvasHeightPt: 760,
            preferredBaseWidth: 430,
            deviceKind: "phone",
            heightOverflowPolicy: 0
        )
        precondition(stdShort.height == 700, "expected height 700, got \(stdShort.height)")
        precondition(abs(stdShort.width - 362) <= 1, "expected proportional width ~362, got \(stdShort.width)")

        // 2. MacBook screen (1440x850 workArea) and QHD monitor (2548x1310 workArea) at low densities
        // (85% -> 506pt, 60% -> 717pt, 40% -> 1075pt) with auto heightOverflowPolicy=1 genuinely widen
        // instead of freezing at availH / ratio (440pt on MacBook, 677pt on QHD).
        let mb60 = MobileViewportCoordinator.resolveTargetSize(
            availW: 1440,
            availH: 850,
            canvasWidthPt: 393,
            canvasHeightPt: 760,
            preferredBaseWidth: 717,
            deviceKind: "phone",
            heightOverflowPolicy: 1
        )
        precondition(mb60.width == 717 && mb60.height == 850, "MacBook 60% density should widen to 717x850, got \(mb60)")

        let qhd40 = MobileViewportCoordinator.resolveTargetSize(
            availW: 2548,
            availH: 1310,
            canvasWidthPt: 393,
            canvasHeightPt: 760,
            preferredBaseWidth: 1075,
            deviceKind: "phone",
            heightOverflowPolicy: 1
        )
        precondition(qhd40.width == 1075 && qhd40.height == 1310, "QHD 40% density should widen to 1075x1310, got \(qhd40)")

        // 3. Landscape phone at 40% density (~2270pt wide) is no longer capped at 1920pt on a QHD/4K monitor.
        let land40 = MobileViewportCoordinator.resolveTargetSize(
            availW: 2548,
            availH: 1310,
            canvasWidthPt: 760,
            canvasHeightPt: 360,
            preferredBaseWidth: 2270,
            deviceKind: "phone",
            heightOverflowPolicy: 1
        )
        precondition(land40.width == 2270 && land40.height == 1075, "Landscape 40% should reach 2270x1075, got \(land40)")

        // 4. Density-adapted default font zoom steps for editors/terminals + manual per-app override preservation.
        var book = MobileZoomBook()
        let vscode = "com.microsoft.VSCode"
        precondition(book.targetSteps(for: vscode, deviceKind: "phone", effectiveDensityRatio: 1.00) == 2)
        precondition(book.targetSteps(for: vscode, deviceKind: "phone", effectiveDensityRatio: 0.85) == 1)
        precondition(book.targetSteps(for: vscode, deviceKind: "phone", effectiveDensityRatio: 0.60) == 0)
        precondition(book.targetSteps(for: vscode, deviceKind: "phone", effectiveDensityRatio: 0.45) == -1)

        book.recordSteps(-5, for: vscode, deviceKind: "phone")
        precondition(book.targetSteps(for: vscode, deviceKind: "phone", effectiveDensityRatio: 1.00) == -5)
        precondition(book.targetSteps(for: vscode, deviceKind: "phone", effectiveDensityRatio: 0.45) == -5)

        print("MobileViewportDensityTests passed!")
    }
}
