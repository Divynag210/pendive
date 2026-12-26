import XCTest

/// Walks through the whole app on a simulator: notice, permission, a real copy of
/// sample photos, a second run that copies nothing, and the privacy policy.
final class PhotoSyncUITests: XCTestCase {
    override func setUp() {
        continueAfterFailure = false
    }

    @MainActor
    func testWelcomeSyncAndPrivacy() {
        let app = XCUIApplication()
        app.launchArguments = ["-resetConsent", "-demoDrive"]
        app.launch()

        let continueButton = app.buttons["continueButton"]
        XCTAssertTrue(continueButton.waitForExistence(timeout: 60), "The welcome notice did not appear")
        keepScreenshot("1-welcome")
        continueButton.tap()

        let action = app.buttons["actionButton"]
        XCTAssertTrue(action.waitForExistence(timeout: 30), "The main screen did not appear")
        allowPhotosIfAsked(action)

        waitForSyncButton(action)
        XCTAssertTrue(
            app.staticTexts["takenAt"].firstMatch.waitForExistence(timeout: 30),
            "The previews do not show when the photos were taken"
        )
        keepScreenshot("2-dates-and-drive")
        action.tap()
        XCTAssertTrue(app.staticTexts["Sync complete"].waitForExistence(timeout: 120), "Sync did not finish")
        keepScreenshot("3-sync-complete")

        action.tap() // Done
        waitForSyncButton(action)
        action.tap()
        // The progress card also says "0 copied", so match the finished summary.
        let summary = NSPredicate(format: "label BEGINSWITH '0 copied' AND label ENDSWITH 'on the drive'")
        let nothingNew = app.staticTexts.matching(summary).firstMatch
        XCTAssertTrue(nothingNew.waitForExistence(timeout: 120), "The second sync copied files again")

        app.buttons["Privacy"].firstMatch.tap()
        XCTAssertTrue(
            app.staticTexts["PhotoSync privacy policy"].waitForExistence(timeout: 30),
            "The privacy policy is missing from the app"
        )
        keepScreenshot("4-privacy")
    }

    @MainActor
    private func waitForSyncButton(_ button: XCUIElement) {
        let ready = XCTNSPredicateExpectation(
            predicate: NSPredicate(format: "label BEGINSWITH 'Sync '"), object: button
        )
        if XCTWaiter().wait(for: [ready], timeout: 90) != .completed {
            keepScreenshot("stuck")
            XCTFail(describeScreen(button))
        }
    }

    /// What was on screen, so a failed run can be understood from its log alone.
    @MainActor
    private func describeScreen(_ button: XCUIElement) -> String {
        let system = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let texts = XCUIApplication().staticTexts.allElementsBoundByIndex.map { $0.label }
        let prompts = system.alerts.buttons.allElementsBoundByIndex.map { $0.label }
        let report = "Stuck with the button showing '\(button.label)'. "
            + "App texts: \(texts.joined(separator: " | ")). "
            + "System prompt buttons: \(prompts.joined(separator: " | "))"
        return report.replacingOccurrences(of: "\n", with: " ")
    }

    @MainActor
    private func allowPhotosIfAsked(_ button: XCUIElement) {
        guard button.label == "Allow photo access" else { return }
        button.tap()
        let system = XCUIApplication(bundleIdentifier: "com.apple.springboard")
        let allow = system.buttons["Allow Full Access"]
        // The first prompt can be very slow to appear on a busy simulator.
        if allow.waitForExistence(timeout: 90) { allow.tap() }
    }

    @MainActor
    private func keepScreenshot(_ name: String) {
        let attachment = XCTAttachment(screenshot: XCUIScreen.main.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
