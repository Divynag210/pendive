import XCTest
@testable import PhotoSync

final class SyncRulesTests: XCTestCase {
    private var calendar: Calendar {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "UTC")!
        return calendar
    }

    private func date(_ day: Int, hour: Int = 0) -> Date {
        calendar.date(from: DateComponents(year: 2026, month: 3, day: day, hour: hour))!
    }

    func testSingleDayCoversTheWholeDay() {
        let span = DaySpan(from: date(5, hour: 14), to: date(5, hour: 9), calendar: calendar)
        XCTAssertEqual(span.start, date(5))
        XCTAssertEqual(span.end, date(6))
    }

    func testReversedDatesAreSwapped() {
        let span = DaySpan(from: date(9), to: date(2), calendar: calendar)
        XCTAssertEqual(span.start, date(2))
        XCTAssertEqual(span.end, date(10))
    }

    func testPresets() {
        let week = DatePreset.last7Days.range(today: date(10, hour: 15), calendar: calendar)
        XCTAssertEqual(week.from, date(4))
        XCTAssertEqual(week.to, date(10))

        let month = DatePreset.thisMonth.range(today: date(10), calendar: calendar)
        XCTAssertEqual(month.from, date(1))

        let previous = DatePreset.lastMonth.range(today: date(31), calendar: calendar)
        XCTAssertEqual(previous.from, calendar.date(from: DateComponents(year: 2026, month: 2, day: 1)))
        XCTAssertEqual(previous.to, calendar.date(from: DateComponents(year: 2026, month: 2, day: 28)))
    }

    func testDayFolder() {
        let folder = FileNaming.dayFolder(for: date(5, hour: 23), timeZone: calendar.timeZone)
        XCTAssertEqual(folder, "2026-03-05")
    }

    func testShortIDIsStableAndDistinct() {
        XCTAssertEqual(FileNaming.shortID("abc"), "ba7816bf8f")
        XCTAssertNotEqual(FileNaming.shortID("abc"), FileNaming.shortID("abd"))
    }

    func testLivePhotoAndEditKeepTheSameStem() {
        let names = FileNaming.fileNames(
            assetID: "abc",
            primaryName: "IMG_0001.HEIC",
            resources: [
                (.original, "IMG_0001.HEIC"),
                (.liveVideo, "IMG_0001.MOV"),
                (.edited, "FullSizeRender.jpg"),
            ]
        )
        XCTAssertEqual(names, [
            "IMG_0001_ba7816bf8f.HEIC",
            "IMG_0001_ba7816bf8f.MOV",
            "IMG_0001_ba7816bf8f_edited.jpg",
        ])
    }

    func testNamesThatDifferOnlyByCaseDoNotCollide() {
        let names = FileNaming.fileNames(
            assetID: "abc",
            primaryName: "a.JPG",
            resources: [(.original, "a.JPG"), (.alternate, "a.jpg")]
        )
        XCTAssertEqual(names, ["a_ba7816bf8f.JPG", "a_ba7816bf8f_2.jpg"])
    }

    func testSanitizeRemovesCharactersDrivesReject() {
        XCTAssertEqual(FileNaming.sanitize("a/b:c?d"), "a-b-c-d")
    }

    func testSafeCopyWritesTheFileAndLeavesNoPartial() throws {
        let folder = FileManager.default.temporaryDirectory.appendingPathComponent(UUID().uuidString)
        try FileManager.default.createDirectory(at: folder, withIntermediateDirectories: true)
        defer { try? FileManager.default.removeItem(at: folder) }

        let source = folder.appendingPathComponent("source")
        try Data("photo".utf8).write(to: source)
        let target = folder.appendingPathComponent("target.jpg")

        try SafeCopy.copy(source, to: target)

        XCTAssertEqual(try Data(contentsOf: target), Data("photo".utf8))
        let left = try FileManager.default.contentsOfDirectory(atPath: folder.path).sorted()
        XCTAssertEqual(left, ["source", "target.jpg"])
    }
}
