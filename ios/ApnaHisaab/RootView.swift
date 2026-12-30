import SwiftUI
import SwiftData

struct RootView: View {
    @Environment(\.modelContext) private var context
    @Query(sort: \Party.name) private var parties: [Party]
    @Query(sort: \LedgerEntry.occurredAt, order: .reverse) private var entries: [LedgerEntry]
    @State private var tab = 0
    @State private var showAddParty = false
    @State private var showAddEntry = false

    var body: some View {
        TabView(selection: $tab) {
            NavigationStack { DashboardView(parties: parties, entries: entries, addEntry: { showAddEntry = true }) }
                .tabItem { Label("Overview", systemImage: "chart.pie.fill") }.tag(0)
            NavigationStack { PartiesView(parties: parties, entries: entries, addParty: { showAddParty = true }, addEntry: { showAddEntry = true }) }
                .tabItem { Label("Accounts", systemImage: "person.2.fill") }.tag(1)
            NavigationStack { TransactionsView(parties: parties, entries: entries) }
                .tabItem { Label("Entries", systemImage: "list.bullet.rectangle") }.tag(2)
            NavigationStack { CashbookView() }
                .tabItem { Label("Cashbook", systemImage: "book.closed.fill") }.tag(3)
            NavigationStack { SettingsView(parties: parties, entries: entries) }
                .tabItem { Label("Settings", systemImage: "gearshape.fill") }.tag(4)
        }
        .tint(Color(red: 0.18, green: 0.34, blue: 0.72))
        .sheet(isPresented: $showAddParty) { PartyEditorView() }
        .sheet(isPresented: $showAddEntry) { EntryEditorView(parties: parties) }
    }
}

struct DashboardView: View {
    let parties: [Party]; let entries: [LedgerEntry]; let addEntry: () -> Void
    private var activeEntries: [LedgerEntry] { entries.filter { !$0.isDeleted } }
    private func balance(_ party: Party) -> Int64 { (try? Finance.balance(openingPaise: party.openingBalancePaise, entries: activeEntries.filter { $0.partyID == party.id }.map { ($0.ledgerKind, $0.amountPaise) })) ?? 0 }
    private var receive: Int64 { parties.reduce(0) { $0 + max(0, balance($1)) } }
    private var pay: Int64 { parties.reduce(0) { $0 + max(0, -balance($1)) } }
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                VStack(alignment: .leading, spacing: 6) {
                    Text("Apna Hisaab").font(.largeTitle.bold())
                    Text(Date.now.formatted(date: .complete, time: .omitted)).foregroundStyle(.secondary)
                }
                VStack(alignment: .leading, spacing: 16) {
                    Text("NET POSITION").font(.caption.weight(.semibold)).foregroundStyle(.white.opacity(0.8))
                    Text(Finance.rupees(receive - pay)).font(.system(size: 34, weight: .bold, design: .rounded)).foregroundStyle(.white)
                    HStack { balanceCell("To receive", receive, icon: "arrow.down.left"); Spacer(); balanceCell("To pay", pay, icon: "arrow.up.right") }
                }
                .padding(20).background(LinearGradient(colors: [Color(red: 0.20, green: 0.38, blue: 0.77), Color(red: 0.12, green: 0.24, blue: 0.52)], startPoint: .topLeading, endPoint: .bottomTrailing), in: RoundedRectangle(cornerRadius: 24))
                HStack { Text("Recent activity").font(.title3.bold()); Spacer(); Button(action: addEntry) { Label("Add entry", systemImage: "plus") }.buttonStyle(.borderedProminent) }
                if activeEntries.isEmpty { ContentUnavailableView("No entries yet", systemImage: "tray", description: Text("Add a ledger entry to start tracking your books.")) }
                ForEach(activeEntries.prefix(8)) { entry in EntryRow(entry: entry, party: parties.first { $0.id == entry.partyID }) }
            }.padding()
        }.background(Color(uiColor: .systemGroupedBackground)).navigationBarHidden(true)
    }
    private func balanceCell(_ title: String, _ amount: Int64, icon: String) -> some View {
        VStack(alignment: .leading, spacing: 5) { Label(title, systemImage: icon).font(.caption).foregroundStyle(.white.opacity(0.85)); Text(Finance.rupees(amount)).font(.headline.bold()).foregroundStyle(.white) }
    }
}

struct PartiesView: View {
    @Environment(\.modelContext) private var context
    let parties: [Party]; let entries: [LedgerEntry]; let addParty: () -> Void; let addEntry: () -> Void
    @State private var query = ""
    private var filtered: [Party] { parties.filter { !$0.isArchived && (query.isEmpty || $0.name.localizedCaseInsensitiveContains(query) || $0.phone.contains(query)) } }
    var body: some View {
        List {
            ForEach(filtered) { party in
                NavigationLink { PartyDetailView(party: party, entries: entries, addEntry: addEntry) } label: {
                    HStack(spacing: 12) {
                        Image(systemName: party.kind == "CUSTOMER" ? "person.crop.circle.fill" : "building.2.crop.circle.fill").font(.title2).foregroundStyle(.blue)
                        VStack(alignment: .leading) { Text(party.name).font(.headline); Text(party.kind == "CUSTOMER" ? "Customer" : "Supplier").font(.caption).foregroundStyle(.secondary) }
                        Spacer(); Text(Finance.rupees(balance(party))).font(.subheadline.weight(.semibold)).foregroundStyle(balance(party) >= 0 ? .green : .orange)
                    }.padding(.vertical, 4)
                }
            }.onDelete { offsets in offsets.map { filtered[$0] }.forEach { $0.isArchived = true }; try? context.save() }
        }
        .searchable(text: $query, prompt: "Search accounts")
        .navigationTitle("Accounts")
        .toolbar { ToolbarItem(placement: .topBarTrailing) { Button(action: addParty) { Image(systemName: "person.badge.plus") }.accessibilityLabel("Add account").accessibilityIdentifier("accounts.addAccount") }; ToolbarItem(placement: .topBarTrailing) { Button(action: addEntry) { Image(systemName: "plus") }.accessibilityLabel("Add entry").accessibilityIdentifier("accounts.addEntry") } }
        .overlay { if filtered.isEmpty { ContentUnavailableView("No accounts", systemImage: "person.2", description: Text("Add a customer or supplier to get started.")) } }
    }
    private func balance(_ party: Party) -> Int64 { (try? Finance.balance(openingPaise: party.openingBalancePaise, entries: entries.filter { !$0.isDeleted && $0.partyID == party.id }.map { ($0.ledgerKind, $0.amountPaise) })) ?? 0 }
}

struct PartyDetailView: View {
    @Environment(\.modelContext) private var context
    let party: Party; let entries: [LedgerEntry]; let addEntry: () -> Void
    private var records: [LedgerEntry] { entries.filter { !$0.isDeleted && $0.partyID == party.id } }
    private var balance: Int64 { (try? Finance.balance(openingPaise: party.openingBalancePaise, entries: records.map { ($0.ledgerKind, $0.amountPaise) })) ?? 0 }
    var body: some View {
        List {
            Section { LabeledContent("Outstanding balance", value: Finance.rupees(balance)); if !party.phone.isEmpty { LabeledContent("Phone", value: party.phone) }; if !party.address.isEmpty { LabeledContent("Address", value: party.address) } }
            Section("Ledger") { if records.isEmpty { Text("No ledger entries yet").foregroundStyle(.secondary) }; ForEach(records) { EntryRow(entry: $0, party: party) }.onDelete { offsets in offsets.map { records[$0] }.forEach { $0.isDeleted = true; $0.deletedAt = .now }; context.insert(AuditRecord(entityType: "LedgerEntry", action: "DELETE", summary: "Removed ledger entry for \(party.name)")); try? context.save() } }
        }.navigationTitle(party.name).toolbar { Button(action: addEntry) { Label("Add", systemImage: "plus") } }
    }
}

struct EntryRow: View {
    let entry: LedgerEntry; let party: Party?
    var body: some View {
        HStack {
            Image(systemName: entry.ledgerKind == .youGave ? "arrow.up.right.circle.fill" : "arrow.down.left.circle.fill").foregroundStyle(entry.ledgerKind == .youGave ? .orange : .green).font(.title3)
            VStack(alignment: .leading, spacing: 3) { Text(entry.descriptionText.isEmpty ? entry.ledgerKind.title : entry.descriptionText).font(.subheadline.weight(.medium)); Text("\(party?.name ?? "Account") · \(entry.occurredAt.formatted(date: .abbreviated, time: .shortened))").font(.caption).foregroundStyle(.secondary) }
            Spacer(); Text("\(entry.ledgerKind == .youGave ? "+" : "−")\(Finance.rupees(entry.amountPaise))").font(.subheadline.bold()).foregroundStyle(entry.ledgerKind == .youGave ? .orange : .green)
        }.padding(.vertical, 3)
    }
}

struct TransactionsView: View {
    @Environment(\.modelContext) private var context
    let parties: [Party]; let entries: [LedgerEntry]
    @State private var query = ""
    private var active: [LedgerEntry] {
        entries.filter { entry in
            !entry.isDeleted && (query.isEmpty || entry.descriptionText.localizedCaseInsensitiveContains(query) ||
                (parties.first(where: { $0.id == entry.partyID })?.name.localizedCaseInsensitiveContains(query) ?? false))
        }
    }
    var body: some View {
        List { ForEach(active) { entry in EntryRow(entry: entry, party: parties.first(where: { $0.id == entry.partyID })) }.onDelete { offsets in offsets.map { active[$0] }.forEach { $0.isDeleted = true; $0.deletedAt = .now }; context.insert(AuditRecord(entityType: "LedgerEntry", action: "DELETE", summary: "Moved \(offsets.count) ledger entry to recycle bin")); try? context.save() } }
            .searchable(text: $query, prompt: "Search entries")
            .navigationTitle("All entries")
            .overlay { if active.isEmpty { ContentUnavailableView("No entries", systemImage: "list.bullet.rectangle", description: Text("Ledger activity will appear here.")) } }
    }
}

struct CashbookView: View {
    @Environment(\.modelContext) private var context
    @Query(sort: \CashbookEntry.occurredAt, order: .reverse) private var entries: [CashbookEntry]
    @State private var showForm = false
    private var active: [CashbookEntry] { entries.filter { !$0.isDeleted } }
    private var net: Int64 { active.reduce(0) { $0 + ($1.kind == "CASH_IN" ? $1.amountPaise : -$1.amountPaise) } }
    var body: some View {
        List {
            Section { LabeledContent("Cashbook net", value: Finance.rupees(net)); LabeledContent("Cash in", value: Finance.rupees(active.filter { $0.kind == "CASH_IN" }.reduce(0) { $0 + $1.amountPaise })); LabeledContent("Cash out", value: Finance.rupees(active.filter { $0.kind == "CASH_OUT" }.reduce(0) { $0 + $1.amountPaise })) }
            Section("Activity") { ForEach(active) { item in HStack { VStack(alignment: .leading) { Text(item.descriptionText.isEmpty ? item.category : item.descriptionText); Text("\(item.category) · \(item.occurredAt.formatted(date: .abbreviated, time: .shortened))").font(.caption).foregroundStyle(.secondary) }; Spacer(); Text("\(item.kind == "CASH_IN" ? "+" : "−")\(Finance.rupees(item.amountPaise))").foregroundStyle(item.kind == "CASH_IN" ? .green : .orange) }.swipeActions { Button("Delete", role: .destructive) { item.isDeleted = true; try? context.save() } } } }
        }.navigationTitle("Cashbook").toolbar { Button { showForm = true } label: { Image(systemName: "plus") }.accessibilityLabel("Add cashbook entry").accessibilityIdentifier("cashbook.addEntry") }.sheet(isPresented: $showForm) { CashbookEditorView() }
    }
}
