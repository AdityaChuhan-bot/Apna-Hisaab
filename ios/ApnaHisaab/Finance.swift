import Foundation

enum FinanceError: Error, Equatable {
    case invalidAmount
    case overflow
}

/// All ledger values are signed integer paise. Floating point is never used for money.
enum Finance {
    static let maximumPaise: Int64 = 9_000_000_000_000_000

    static func parseRupees(_ input: String) throws -> Int64 {
        var value = input.trimmingCharacters(in: .whitespacesAndNewlines)
        for token in ["₹", "INR", "Rs.", "Rs"] { value = value.replacingOccurrences(of: token, with: "", options: [.caseInsensitive]) }
        value = value.replacingOccurrences(of: ",", with: "").trimmingCharacters(in: .whitespaces)
        guard !value.isEmpty, !value.lowercased().contains("e"), let decimal = Decimal(string: value, locale: Locale(identifier: "en_US_POSIX")) else { throw FinanceError.invalidAmount }
        var scaled = decimal * Decimal(100)
        var rounded = Decimal()
        NSDecimalRound(&rounded, &scaled, 0, .plain)
        guard let amount = Int64(NSDecimalNumber(decimal: rounded).stringValue), abs(amount) <= maximumPaise else { throw FinanceError.overflow }
        return amount
    }

    static func rupees(_ paise: Int64, currency: String = "INR") -> String {
        let amount = Decimal(paise) / Decimal(100)
        let formatter = NumberFormatter()
        formatter.locale = Locale(identifier: "en_IN")
        formatter.numberStyle = .currency
        formatter.currencyCode = currency
        formatter.maximumFractionDigits = 2
        formatter.minimumFractionDigits = paise % 100 == 0 ? 0 : 2
        return formatter.string(from: NSDecimalNumber(decimal: amount)) ?? "₹0"
    }

    static func adding(_ lhs: Int64, _ rhs: Int64) throws -> Int64 {
        let (result, overflow) = lhs.addingReportingOverflow(rhs)
        guard !overflow else { throw FinanceError.overflow }
        return result
    }

    /// YOU_GAVE is credit given (increases receivable); YOU_GOT settles it.
    static func balance(openingPaise: Int64, entries: [(kind: LedgerKind, amountPaise: Int64)]) throws -> Int64 {
        try entries.reduce(openingPaise) { total, entry in
            try adding(total, entry.kind == .youGave ? entry.amountPaise : -entry.amountPaise)
        }
    }
}

enum LedgerKind: String, CaseIterable, Identifiable {
    case youGave = "YOU_GAVE"
    case youGot = "YOU_GOT"
    var id: String { rawValue }
    var title: String { self == .youGave ? "You gave" : "You got" }
}
