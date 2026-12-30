import Foundation
import SwiftData

@Model final class Party {
    var id: UUID
    var name: String
    var phone: String
    var kind: String
    var address: String
    var category: String
    var openingBalancePaise: Int64
    var isArchived: Bool
    var creditLimitPaise: Int64
    var createdAt: Date

    init(name: String, phone: String = "", kind: String = "CUSTOMER", address: String = "", category: String = "General", openingBalancePaise: Int64 = 0, creditLimitPaise: Int64 = 0) {
        id = UUID(); self.name = name; self.phone = phone; self.kind = kind; self.address = address
        self.category = category; self.openingBalancePaise = openingBalancePaise; self.creditLimitPaise = creditLimitPaise
        isArchived = false; createdAt = .now
    }
}

@Model final class LedgerEntry {
    var id: UUID
    var partyID: UUID
    var kind: String
    var amountPaise: Int64
    var occurredAt: Date
    var descriptionText: String
    var note: String
    var paymentMethod: String
    var referenceNumber: String
    var dueDate: Date?
    var isDeleted: Bool
    var deletedAt: Date?

    init(partyID: UUID, kind: LedgerKind, amountPaise: Int64, occurredAt: Date = .now, descriptionText: String = "", note: String = "", paymentMethod: String = "Cash", referenceNumber: String = "", dueDate: Date? = nil) {
        id = UUID(); self.partyID = partyID; self.kind = kind.rawValue; self.amountPaise = amountPaise
        self.occurredAt = occurredAt; self.descriptionText = descriptionText; self.note = note
        self.paymentMethod = paymentMethod; self.referenceNumber = referenceNumber; self.dueDate = dueDate
        isDeleted = false; deletedAt = nil
    }
    var ledgerKind: LedgerKind { LedgerKind(rawValue: kind) ?? .youGave }
}

@Model final class CashbookEntry {
    var id: UUID
    var kind: String
    var amountPaise: Int64
    var category: String
    var paymentMethod: String
    var descriptionText: String
    var occurredAt: Date
    var isDeleted: Bool
    init(kind: String, amountPaise: Int64, category: String, paymentMethod: String, descriptionText: String) {
        id = UUID(); self.kind = kind; self.amountPaise = amountPaise; self.category = category
        self.paymentMethod = paymentMethod; self.descriptionText = descriptionText; occurredAt = .now; isDeleted = false
    }
}

@Model final class AuditRecord {
    var id: UUID
    @Attribute(originalName: "entity")
    var entityType: String
    var action: String
    var summary: String
    var occurredAt: Date
    init(entityType: String, action: String, summary: String) { id = UUID(); self.entityType = entityType; self.action = action; self.summary = summary; occurredAt = .now }
}
