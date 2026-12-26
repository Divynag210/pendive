import Photos

struct SyncProgress {
    var total = 0
    var done = 0
    var copied = 0
    var skipped = 0
    var current: PHAsset?
    var failures: [String] = []
}

enum SyncError: LocalizedError {
    case driveUnavailable
    case driveFull

    var errorDescription: String? {
        switch self {
        case .driveUnavailable:
            return "The pendrive is not reachable. Plug it in and choose the folder again."
        case .driveFull:
            return "The pendrive is full. Free some space and sync again; finished files are skipped."
        }
    }
}

enum SyncEngine {
    static let rootFolderName = "PhotoSync"

    /// Photos pass through here on their way to the drive.
    private static var exportsFolder: URL {
        FileManager.default.temporaryDirectory.appendingPathComponent("exports", isDirectory: true)
    }

    /// Removes anything a crash or a force quit left behind.
    static func clearExports() {
        try? FileManager.default.removeItem(at: exportsFolder)
    }

    /// Copies every file of every asset into PhotoSync/yyyy-MM-dd/ on the drive.
    /// Runs off the main thread. Files already there are left alone.
    static func run(
        assets: [PHAsset],
        destination: URL,
        onProgress: @escaping @MainActor (SyncProgress) -> Void
    ) async throws {
        let fileManager = FileManager.default
        let root = destination.appendingPathComponent(rootFolderName, isDirectory: true)
        try fileManager.createDirectory(at: exportsFolder, withIntermediateDirectories: true)
        defer { clearExports() }

        var progress = SyncProgress(total: assets.count)
        await onProgress(progress)

        for asset in assets {
            try Task.checkCancellation()
            guard (try? destination.checkResourceIsReachable()) == true else {
                throw SyncError.driveUnavailable
            }
            progress.current = asset
            await onProgress(progress)

            let date = asset.creationDate ?? Date()
            let folder = root.appendingPathComponent(FileNaming.dayFolder(for: date), isDirectory: true)

            var copiedSomething = false
            var failed = false
            let files = PhotoLibrary.files(for: asset)
            if files.isEmpty {
                failed = true
                progress.failures.append("Item from \(FileNaming.dayFolder(for: date)): no file to copy")
            }

            for file in files {
                let target = folder.appendingPathComponent(file.name)
                if fileManager.fileExists(atPath: target.path) { continue }

                // Export to the device first, then copy to the drive.
                let temporary = exportsFolder.appendingPathComponent(UUID().uuidString)
                defer { try? fileManager.removeItem(at: temporary) }

                do {
                    try await PhotoLibrary.export(file.resource, to: temporary)
                    try fileManager.createDirectory(at: folder, withIntermediateDirectories: true)
                    try SafeCopy.copy(temporary, to: target)
                    copiedSomething = true
                } catch {
                    if SafeCopy.isOutOfSpace(error) { throw SyncError.driveFull }
                    failed = true
                    progress.failures.append("\(file.name): \(error.localizedDescription)")
                }
            }

            progress.done += 1
            if !failed {
                if copiedSomething { progress.copied += 1 } else { progress.skipped += 1 }
            }
            await onProgress(progress)
        }
    }
}
