import Photos
import SwiftUI
import UIKit

struct SyncResult {
    let success: Bool
    let title: String
    let detail: String
}

@MainActor
final class SyncViewModel: ObservableObject {
    private static let consentKey = "consentVersion"
    /// Raise this when the notice changes in a way people must read again.
    private static let consentVersion = 1

    /// Nothing in the library is read until this is true.
    @Published private(set) var hasAccepted = false
    @Published private(set) var fromDate = Calendar.current.startOfDay(for: Date())
    @Published private(set) var toDate = Calendar.current.startOfDay(for: Date())
    @Published private(set) var includeVideos = true
    @Published private(set) var access = PHPhotoLibrary.authorizationStatus(for: .readWrite)
    /// nil while the library is being counted.
    @Published private(set) var matches: [PHAsset]?
    @Published private(set) var drive: DriveInfo?
    @Published private(set) var progress: SyncProgress?
    @Published private(set) var result: SyncResult?
    @Published private(set) var isSyncing = false
    @Published private(set) var isStopping = false
    @Published private(set) var errorMessage: String?

    private var driveURL: URL?
    private var countTask: Task<Void, Never>?
    private var syncTask: Task<Void, Never>?

    init() {
        #if DEBUG
        // Hooks for the automated checks; they are not part of the released app.
        let arguments = ProcessInfo.processInfo.arguments
        if arguments.contains("-resetConsent") {
            UserDefaults.standard.removeObject(forKey: Self.consentKey)
        }
        #endif
        SyncEngine.clearExports()
        hasAccepted = UserDefaults.standard.integer(forKey: Self.consentKey) >= Self.consentVersion
        driveURL = DriveStore.load()
        #if DEBUG
        if arguments.contains("-demoDrive") {
            let demo = FileManager.default.temporaryDirectory
                .appendingPathComponent("Demo Drive \(UUID().uuidString.prefix(4))", isDirectory: true)
            try? FileManager.default.createDirectory(at: demo, withIntermediateDirectories: true)
            driveURL = demo
        }
        #endif
    }

    var hasAccess: Bool { access == .authorized || access == .limited }

    var span: DaySpan { DaySpan(from: fromDate, to: toDate) }

    /// Changes whenever the number of matching items has to be recounted.
    var selectionKey: String {
        "\(span.start.timeIntervalSince1970)-\(span.end.timeIntervalSince1970)-\(includeVideos)"
    }

    // MARK: Privacy

    func accept() {
        UserDefaults.standard.set(Self.consentVersion, forKey: Self.consentKey)
        hasAccepted = true
        refresh()
    }

    func forgetEverything() {
        guard !isSyncing else { return }
        countTask?.cancel()
        DriveStore.clear()
        UserDefaults.standard.removeObject(forKey: Self.consentKey)
        driveURL = nil
        drive = nil
        matches = nil
        progress = nil
        result = nil
        errorMessage = nil
        hasAccepted = false
    }

    // MARK: Photos and drive

    func requestAccess() async {
        access = await PhotoLibrary.requestAccess()
        recount()
    }

    func refresh() {
        guard hasAccepted, !isSyncing else { return }
        access = PHPhotoLibrary.authorizationStatus(for: .readWrite)
        recount()
        Task { await refreshDrive() }
    }

    func refreshDrive() async {
        guard let url = driveURL else {
            drive = nil
            return
        }
        let info = await Task.detached { DriveStore.describe(url) }.value
        // Publishing an unchanged value would redraw the screen for nothing.
        if info != drive, url == driveURL { drive = info }
    }

    func recount() {
        countTask?.cancel()
        matches = nil
        guard hasAccepted, hasAccess else { return }
        let selected = span
        let videos = includeVideos
        countTask = Task {
            let found = await Task.detached {
                PhotoLibrary.assets(in: selected, includeVideos: videos)
            }.value
            if !Task.isCancelled { matches = found }
        }
    }

    func chooseFrom(_ date: Date) {
        fromDate = Calendar.current.startOfDay(for: date)
        if toDate < fromDate { toDate = fromDate }
    }

    func chooseTo(_ date: Date) {
        toDate = Calendar.current.startOfDay(for: date)
        if fromDate > toDate { fromDate = toDate }
    }

    func choose(_ preset: DatePreset) {
        let range = preset.range(today: Date())
        fromDate = range.from
        toDate = range.to
    }

    func isSelected(_ preset: DatePreset) -> Bool {
        let range = preset.range(today: Date())
        return range.from == fromDate && range.to == toDate
    }

    func chooseVideos(_ include: Bool) {
        includeVideos = include
    }

    func chooseDrive(_ outcome: Result<URL, Error>) {
        do {
            let url = try outcome.get()
            try DriveStore.save(url)
            driveURL = url
            errorMessage = nil
            Task { await refreshDrive() }
        } catch {
            errorMessage = "Could not use that folder: \(error.localizedDescription)"
        }
    }

    // MARK: Sync

    func start() {
        guard let url = driveURL, let assets = matches, hasAccepted, !isSyncing else { return }
        isSyncing = true
        isStopping = false
        progress = nil
        result = nil
        errorMessage = nil
        UIApplication.shared.isIdleTimerDisabled = true // keep the screen on

        syncTask = Task {
            let scoped = url.startAccessingSecurityScopedResource()
            defer {
                if scoped { url.stopAccessingSecurityScopedResource() }
                UIApplication.shared.isIdleTimerDisabled = false
                isSyncing = false
            }
            do {
                try await SyncEngine.run(assets: assets, destination: url) { [weak self] in
                    self?.progress = $0
                }
                result = summary()
            } catch is CancellationError {
                result = SyncResult(success: false, title: "Stopped", detail: "Sync again to copy the rest.")
            } catch {
                result = SyncResult(success: false, title: "Sync interrupted", detail: error.localizedDescription)
            }
        }
    }

    private func summary() -> SyncResult {
        let done = progress ?? SyncProgress()
        let counts = "\(done.copied) copied, \(done.skipped) already on the drive"
        if done.failures.isEmpty {
            return SyncResult(success: true, title: "Sync complete", detail: counts)
        }
        return SyncResult(success: false, title: "\(done.failures.count) file(s) failed", detail: counts)
    }

    func stop() {
        isStopping = true
        syncTask?.cancel()
    }

    func dismissResult() {
        result = nil
        progress = nil
        refresh()
    }
}
