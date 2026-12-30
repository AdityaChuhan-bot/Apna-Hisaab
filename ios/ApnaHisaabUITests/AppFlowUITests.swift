import XCTest

final class AppFlowUITests: XCTestCase {
    func testCoreScreensAndAccountCreateFlow() {
        let app = XCUIApplication()
        app.launchArguments.append("--ui-testing")
        app.launch()

        XCTAssertTrue(app.staticTexts["Apna Hisaab"].waitForExistence(timeout: 10))
        attachScreenshot(of: app, named: "01-overview")

        let accountsTab = app.tabBars.buttons["Accounts"]
        XCTAssertTrue(accountsTab.waitForExistence(timeout: 5))
        accountsTab.tap()
        XCTAssertTrue(app.navigationBars["Accounts"].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "02-accounts-empty")

        app.buttons["accounts.addAccount"].tap()
        XCTAssertTrue(app.navigationBars["New account"].waitForExistence(timeout: 5))
        let customerName = "UI Smoke Customer"
        let nameField = app.textFields["party.name"]
        XCTAssertTrue(nameField.waitForExistence(timeout: 5))
        nameField.tap()
        nameField.typeText(customerName)
        attachScreenshot(of: app, named: "03-new-account-filled")
        app.buttons["Save"].tap()

        XCTAssertTrue(app.staticTexts[customerName].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "04-account-created")

        app.tabBars.buttons["Overview"].tap()
        XCTAssertTrue(app.staticTexts["Apna Hisaab"].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "05-overview-after-account")

        app.tabBars.buttons["Entries"].tap()
        XCTAssertTrue(app.navigationBars["All entries"].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "06-entries")

        app.tabBars.buttons["Cashbook"].tap()
        XCTAssertTrue(app.navigationBars["Cashbook"].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "07-cashbook")
        app.buttons["cashbook.addEntry"].tap()
        XCTAssertTrue(app.navigationBars["Cashbook entry"].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "08-cashbook-entry-form")
        app.buttons["Cancel"].tap()

        app.tabBars.buttons["Settings"].tap()
        XCTAssertTrue(app.navigationBars["Settings"].waitForExistence(timeout: 5))
        attachScreenshot(of: app, named: "09-settings")
    }

    private func attachScreenshot(of app: XCUIApplication, named name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
