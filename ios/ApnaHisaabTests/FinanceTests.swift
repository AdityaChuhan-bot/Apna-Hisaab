import XCTest
@testable import ApnaHisaab

final class FinanceTests: XCTestCase {
    func testRupeesParseExactlyToPaise() throws {
        XCTAssertEqual(try Finance.parseRupees("₹1,25,000.50"), 12_500_050)
        XCTAssertEqual(try Finance.parseRupees("Rs. 12.345"), 1_235)
        XCTAssertEqual(try Finance.parseRupees("-0.01"), -1)
    }

    func testRejectsInvalidAndExponentAmounts() {
        XCTAssertThrowsError(try Finance.parseRupees(""))
        XCTAssertThrowsError(try Finance.parseRupees("1e5"))
        XCTAssertThrowsError(try Finance.parseRupees("not money"))
    }

    func testBalanceIncludesOpeningAndEntryDirections() throws {
        let result = try Finance.balance(openingPaise: 50_000, entries: [(.youGave, 12_550), (.youGot, 3_000)])
        XCTAssertEqual(result, 59_550)
    }

    func testPayableBalanceIsSigned() throws {
        XCTAssertEqual(try Finance.balance(openingPaise: -10_000, entries: [(.youGot, 2_500)]), -12_500)
    }

    func testBalanceUsesCheckedIntegerArithmetic() {
        XCTAssertThrowsError(try Finance.adding(Int64.max, 1))
    }

    func testCurrencyFormattingOmitsUnnecessaryPaise() {
        XCTAssertEqual(Finance.rupees(12_500), "₹125")
        XCTAssertTrue(Finance.rupees(12_550).contains(".50"))
    }
}
