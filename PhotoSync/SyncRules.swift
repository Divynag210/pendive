import CryptoKit
import Foundation

/// Whole-day date range: both the first and the last day are included.
struct DaySpan: Equatable {
    let start: Date
    /// Exclusive: midnight after the last selected day.
    let end: Date

    init(from: Date, to: Date, calendar: Calendar = .current) {
        let first = min(from, to)
        let last = max(from, to)
        start = calendar.startOfDay(for: first)
        let lastDay = calendar.startOfDay(for: last)
        end = calendar.date(byAdding: .day, value: 1, to: lastDay)!
    }
}

/// The one-tap date choices.
enum DatePreset: String, CaseIterable, Identifiable {
    case today, last7Days, thisMonth, lastMonth

    var id: String { rawValue }

    var title: String {
        switch self {
        case .today: return "Today"
        case .last7Days: return "Last 7 days"
        case .thisMonth: return "This month"
        case .lastMonth: return "Last month"
        }
    }

    /// First and last day, both at midnight.
    func range(today: Date, calendar: Calendar = .current) -> (from: Date, to: Date) {
        let day = calendar.startOfDay(for: today)
        let monthStart = calendar.date(from: calendar.dateComponents([.year, .month], from: day))!
        switch self {
        case .today:
            return (day, day)
        case .last7Days:
            return (calendar.date(byAdding: .day, value: -6, to: day)!, day)
        case .thisMonth:
            return (monthStart, day)
        case .lastMonth:
            let last = calendar.date(byAdding: .day, value: -1, to: monthStart)!
            let first = calendar.date(from: calendar.dateComponents([.year, .month], from: last))!
            return (first, last)
        }
    }
}

enum ResourceRole {
    /// The photo or video as it was captured.
    case original
    /// The motion part of a Live Photo.
    case liveVideo
    /// A second original, such as the RAW file of a RAW + JPEG pair.
    case alternate
    /// The version with the user's edits applied.
    case edited
}

enum FileNaming {
    /// Folder name such as "2026-12-19".
    static func dayFolder(for date: Date, timeZone: TimeZone = .current) -> String {
        let formatter = DateFormatter()
        formatter.locale = Locale(identifier: "en_US_POSIX")
        formatter.calendar = Calendar(identifier: .gregorian)
        formatter.timeZone = timeZone
        formatter.dateFormat = "yyyy-MM-dd"
        return formatter.string(from: date)
    }

    /// Short ID that stays the same across app launches, unlike `Hasher`.
    static func shortID(_ identifier: String) -> String {
        SHA256.hash(data: Data(identifier.utf8))
            .prefix(5)
            .map { String(format: "%02x", $0) }
            .joined()
    }

    /// Names every file belonging to one library item. The names are unique
    /// per item, so two different "IMG_0001" photos never collide, and stable,
    /// so a second sync recognises what is already on the drive.
    static func fileNames(
        assetID: String,
        primaryName: String,
        resources: [(role: ResourceRole, originalName: String)]
    ) -> [String] {
        let base = sanitize((primaryName as NSString).deletingPathExtension)
        let stem = "\(base)_\(shortID(assetID))"
        var used = Set<String>()

        return resources.map { resource in
            let ext = sanitize((resource.originalName as NSString).pathExtension)
            let suffix = resource.role == .edited ? "_edited" : ""
            let dotExt = ext.isEmpty ? "" : ".\(ext)"

            var name = stem + suffix + dotExt
            var counter = 2
            // Drives formatted FAT or exFAT ignore letter case.
            while used.contains(name.lowercased()) {
                name = "\(stem)\(suffix)_\(counter)\(dotExt)"
                counter += 1
            }
            used.insert(name.lowercased())
            return name
        }
    }

    /// Replaces characters that FAT and exFAT drives do not allow.
    static func sanitize(_ name: String) -> String {
        let banned = CharacterSet(charactersIn: "\\/:*?\"<>|").union(.controlCharacters)
        return name.components(separatedBy: banned).joined(separator: "-")
    }
}
