import XCTest
import SwiftData
@testable import ApnaHisaab

final class ModelPersistenceTests: XCTestCase {
    @MainActor
    func testPartyAndAuditRecordSaveToInMemoryStore() throws {
        let schema = Schema([Party.self, LedgerEntry.self, CashbookEntry.self, AuditRecord.self])
        let configuration = ModelConfiguration(schema: schema, isStoredInMemoryOnly: true)
        let container = try ModelContainer(for: schema, configurations: [configuration])
        let context = ModelContext(container)

        context.insert(Party(name: "Persistence Smoke Test", openingBalancePaise: 12_550))
        context.insert(AuditRecord(entityType: "Party", action: "CREATE", summary: "Persistence smoke test"))
        try context.save()

        XCTAssertEqual(try context.fetch(FetchDescriptor<Party>()).map(\.name), ["Persistence Smoke Test"])
        let auditRecords = try context.fetch(FetchDescriptor<AuditRecord>())
        XCTAssertEqual(auditRecords.count, 1)
        XCTAssertEqual(auditRecords.first?.entityType, "Party")
    }
}
