import Foundation

enum SafeCopy {
    /// Copies under a temporary name and renames at the end, so a pulled drive
    /// or a crash never leaves a half-written file that looks finished.
    static func copy(_ source: URL, to destination: URL) throws {
        let fileManager = FileManager.default
        let partial = destination
            .deletingLastPathComponent()
            .appendingPathComponent(".\(destination.lastPathComponent).partial")

        try? fileManager.removeItem(at: partial)
        do {
            try fileManager.copyItem(at: source, to: partial)
            try fileManager.moveItem(at: partial, to: destination)
        } catch {
            try? fileManager.removeItem(at: partial)
            throw error
        }
    }

    static func isOutOfSpace(_ error: Error) -> Bool {
        let error = error as NSError
        if error.domain == NSCocoaErrorDomain && error.code == NSFileWriteOutOfSpaceError { return true }
        if error.domain == NSPOSIXErrorDomain && error.code == Int(ENOSPC) { return true }
        if let underlying = error.userInfo[NSUnderlyingErrorKey] as? Error {
            return isOutOfSpace(underlying)
        }
        return false
    }
}
