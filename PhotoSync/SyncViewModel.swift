import Photos
import UIKit

@MainActor
final class SyncViewModel: ObservableObject {
    @Published var fromDate = Date() {
        didSet { if toDate < fromDate { toDate = fromDate } }
    }
    @Published var toDate = Date()
    @Published var includeVideos = true

    @Published private(set) var drive: URL? = DriveStore.load()
    @Published private(set) var access = PHPhotoLibrary.authorizationStatus(for: .readWrite)
    @Published private(set) var matchCount: Int?
    @Published private(set) var progress: SyncProgress?
    @Published private(set) var isSyncing = false
    @Published private(set) var isStopping = false
    @Published private(set) var message: String?

    private var task: Task<Void, Never>?

    var span: DaySpan { DaySpan(from: fromDate, to: toDate) }

    var hasAccess: Bool { access == .authorized || access == .limited }

    var canSync: Bool { hasAccess && drive != nil && !isSyncing && (matchCount ?? 0) > 0 }

    /// Changes whenever the number of matching items has to be recounted.
    var selectionKey: String {
        "\(span.start.timeIntervalSince1970)-\(span.end.timeIntervalSince1970)-\(includeVideos)-\(access.rawValue)"
    }

    func requestAccess() async {
        access = await PhotoLibrary.requestAccess()
    }

    func refreshCount() {
        guard hasAccess else {
            matchCount = nil
            return
        }
        matchCount = PhotoLibrary.assets(in: span, includeVideos: includeVideos).count
    }

    func choose(_ result: Result<URL, Error>) {
        do {
            let url = try result.get()
            try DriveStore.save(url)
            drive = url
            message = nil
        } catch {
            message = "Could not use that folder: \(error.localizedDescription)"
        }
    }

    func start() {
        guard let drive, !isSyncing else { return }
        let assets = PhotoLibrary.assets(in: span, includeVideos: includeVideos)
        isSyncing = true
        isStopping = false
        message = nil
        progress = nil
        UIApplication.shared.isIdleTimerDisabled = true // keep the screen on

        task = Task {
            let scoped = drive.startAccessingSecurityScopedResource()
            defer {
                if scoped { drive.stopAccessingSecurityScopedResource() }
                UIApplication.shared.isIdleTimerDisabled = false
                isSyncing = false
            }
            do {
                try await SyncEngine.run(assets: assets, destination: drive) { [weak self] in
                    self?.progress = $0
                }
                let failed = progress?.failures.count ?? 0
                message = failed == 0 ? "Sync complete." : "Finished with \(failed) failed file(s)."
            } catch is CancellationError {
                message = "Stopped. Sync again to copy the rest."
            } catch {
                message = error.localizedDescription
            }
        }
    }

    func stop() {
        isStopping = true
        task?.cancel()
    }
}
