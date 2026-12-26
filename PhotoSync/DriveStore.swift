import Foundation

struct DriveInfo: Equatable {
    let name: String
    let folder: String
    let freeBytes: Int64?
    let totalBytes: Int64?
}

/// Remembers the folder the user picked on the pendrive between launches.
enum DriveStore {
    private static let key = "driveFolderBookmark"

    static func save(_ url: URL) throws {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }
        let data = try url.bookmarkData()
        UserDefaults.standard.set(data, forKey: key)
    }

    static func load() -> URL? {
        guard let data = UserDefaults.standard.data(forKey: key) else { return nil }
        var isStale = false
        guard let url = try? URL(resolvingBookmarkData: data, bookmarkDataIsStale: &isStale) else {
            return nil
        }
        if isStale { try? save(url) }
        return url
    }

    static func clear() {
        UserDefaults.standard.removeObject(forKey: key)
    }

    /// Name and free space, or nil while the drive is not plugged in.
    static func describe(_ url: URL) -> DriveInfo? {
        let scoped = url.startAccessingSecurityScopedResource()
        defer { if scoped { url.stopAccessingSecurityScopedResource() } }

        var fresh = url
        fresh.removeAllCachedResourceValues()
        guard (try? fresh.checkResourceIsReachable()) == true else { return nil }
        let values = try? fresh.resourceValues(forKeys: [
            .volumeNameKey, .volumeAvailableCapacityKey, .volumeTotalCapacityKey
        ])
        // Some drives report nothing; a total of zero means "unknown".
        let total = values?.volumeTotalCapacity.map(Int64.init).flatMap { $0 > 0 ? $0 : nil }
        let free = total == nil ? nil : values?.volumeAvailableCapacity.map(Int64.init)
        return DriveInfo(
            name: values?.volumeName ?? "Storage",
            folder: url.lastPathComponent,
            freeBytes: free,
            totalBytes: total
        )
    }
}
