import SwiftUI
import SwiftData

@main struct ApnaHisaabApp: App {
    var body: some Scene {
        WindowGroup { RootView() }
            .modelContainer(
                for: [Party.self, LedgerEntry.self, CashbookEntry.self, AuditRecord.self],
                inMemory: ProcessInfo.processInfo.arguments.contains("--ui-testing")
            )
    }
}
