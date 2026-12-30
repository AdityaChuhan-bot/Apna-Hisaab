import SwiftUI
import SwiftData
import LocalAuthentication

struct PartyEditorView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var context
    @State private var name = ""
    @State private var phone = ""
    @State private var type = "CUSTOMER"
    @State private var opening = ""
    @State private var address = ""
    @State private var error: String?

    var body: some View {
        NavigationStack {
            Form {
                Section("Account") {
                    TextField("Name", text: $name).accessibilityIdentifier("party.name")
                    Picker("Type", selection: $type) { Text("Customer").tag("CUSTOMER"); Text("Supplier").tag("SUPPLIER") }
                    TextField("Phone (optional)", text: $phone).keyboardType(.phonePad)
                    TextField("Address (optional)", text: $address)
                }
                Section("Opening balance") { TextField("₹0.00", text: $opening).keyboardType(.decimalPad).accessibilityIdentifier("party.openingBalance"); Text("Positive: they owe you. Negative: you owe them.").font(.caption).foregroundStyle(.secondary) }
                if let error { Text(error).foregroundStyle(.red) }
            }
            .navigationTitle("New account")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }; ToolbarItem(placement: .confirmationAction) { Button("Save") { save() }.disabled(name.trimmingCharacters(in: .whitespaces).isEmpty) } }
        }.presentationDetents([.medium, .large])
    }
    private func save() {
        do {
            let amount = opening.isEmpty ? 0 : try Finance.parseRupees(opening)
            let party = Party(name: name.trimmingCharacters(in: .whitespacesAndNewlines), phone: phone, kind: type, address: address, openingBalancePaise: amount)
            context.insert(party); context.insert(AuditRecord(entityType: "Party", action: "CREATE", summary: "Added \(type.lowercased()) \(party.name)")); try context.save(); dismiss()
        } catch { self.error = "Enter a valid amount (up to two decimal places)." }
    }
}

struct EntryEditorView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var context
    let parties: [Party]
    @State private var partyID: UUID?
    @State private var kind: LedgerKind = .youGave
    @State private var amount = ""
    @State private var details = ""
    @State private var note = ""
    @State private var paymentMethod = "Cash"
    @State private var dueEnabled = false
    @State private var dueDate = Date.now
    @State private var error: String?
    private let methods = ["Cash", "UPI", "Bank Transfer", "Cheque", "Card", "Other"]

    var body: some View {
        NavigationStack {
            Form {
                Section("Ledger entry") {
                    Picker("Account", selection: $partyID) { Text("Choose an account").tag(UUID?.none); ForEach(parties.filter { !$0.isArchived }) { Text($0.name).tag(Optional($0.id)) } }
                    Picker("Direction", selection: $kind) { ForEach(LedgerKind.allCases) { Text($0.title).tag($0) } }.pickerStyle(.segmented)
                    TextField("Amount in rupees", text: $amount).keyboardType(.decimalPad)
                    TextField("Description", text: $details)
                    TextField("Note", text: $note, axis: .vertical)
                    Picker("Payment method", selection: $paymentMethod) { ForEach(methods, id: \.self) { Text($0) } }
                }
                Section("Due date") { Toggle("Set due date", isOn: $dueEnabled); if dueEnabled { DatePicker("Due", selection: $dueDate, displayedComponents: .date) } }
                if let error { Text(error).foregroundStyle(.red) }
            }
            .navigationTitle("New entry")
            .toolbar { ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }; ToolbarItem(placement: .confirmationAction) { Button("Save") { save() }.disabled(partyID == nil || amount.isEmpty) } }
        }.presentationDetents([.large])
    }
    private func save() {
        guard let partyID else { error = "Choose an account."; return }
        do {
            let value = try Finance.parseRupees(amount)
            guard value > 0 else { error = "Amount must be greater than zero."; return }
            let entry = LedgerEntry(partyID: partyID, kind: kind, amountPaise: value, descriptionText: details, note: note, paymentMethod: paymentMethod, dueDate: dueEnabled ? dueDate : nil)
            context.insert(entry); context.insert(AuditRecord(entityType: "LedgerEntry", action: "CREATE", summary: "Recorded \(kind.title.lowercased()) of \(Finance.rupees(value))")); try context.save(); dismiss()
        } catch { self.error = "Enter a valid amount (up to two decimal places)." }
    }
}

struct CashbookEditorView: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var context
    @State private var kind = "CASH_IN"
    @State private var amount = ""
    @State private var category = ""
    @State private var description = ""
    @State private var payment = "Cash"
    @State private var error: String?
    var body: some View {
        NavigationStack {
            Form {
                Picker("Direction", selection: $kind) { Text("Cash in").tag("CASH_IN"); Text("Cash out").tag("CASH_OUT") }.pickerStyle(.segmented)
                TextField("Amount in rupees", text: $amount).keyboardType(.decimalPad).accessibilityIdentifier("cashbook.amount")
                TextField("Category", text: $category).accessibilityIdentifier("cashbook.category")
                TextField("Description", text: $description).accessibilityIdentifier("cashbook.description")
                Picker("Payment method", selection: $payment) { ForEach(["Cash", "UPI", "Bank Transfer", "Cheque", "Card", "Other"], id: \.self) { Text($0) } }
                if let error { Text(error).foregroundStyle(.red) }
            }.navigationTitle("Cashbook entry").toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) { Button("Save") { save() }.disabled(amount.isEmpty) }
            }
        }.presentationDetents([.medium, .large])
    }
    private func save() {
        do { let value = try Finance.parseRupees(amount); guard value > 0 else { error = "Amount must be greater than zero."; return }; context.insert(CashbookEntry(kind: kind, amountPaise: value, category: category.isEmpty ? (kind == "CASH_IN" ? "Cash Sale" : "Expense") : category, paymentMethod: payment, descriptionText: description)); try context.save(); dismiss() }
        catch { self.error = "Enter a valid amount." }
    }
}

struct SettingsView: View {
    let parties: [Party]; let entries: [LedgerEntry]
    @AppStorage("preferredAppearance") private var preferredAppearance = "system"
    @State private var exportURL: URL?
    @State private var message: String?
    var body: some View {
        Form {
            Section("Appearance") {
                Picker("Theme", selection: $preferredAppearance) { Text("System").tag("system"); Text("Light").tag("light"); Text("Dark").tag("dark") }
            }
            Section("Privacy") {
                Button { authenticate() } label: { Label("Lock now with Face ID / passcode", systemImage: "faceid") }
                Text("Biometric verification is provided by iOS. Ledger records remain stored locally on this device.").font(.caption).foregroundStyle(.secondary)
            }
            Section("Data portability") {
                Button { createExport() } label: { Label("Prepare JSON backup", systemImage: "square.and.arrow.up") }
                if let exportURL { ShareLink(item: exportURL) { Label("Share backup file", systemImage: "doc.zipper") } }
                Text("The backup contains account and ledger data. Store and share it carefully.").font(.caption).foregroundStyle(.secondary)
            }
            Section("About") {
                LabeledContent("App", value: "Apna Hisaab for iOS")
                LabeledContent("Storage", value: "On-device SwiftData")
                LabeledContent("Money precision", value: "Integer paise")
                Text("Native iOS companion for the Android app. Some Android-only modules are not yet ported; see ios/README.md.").font(.caption).foregroundStyle(.secondary)
            }
        }.navigationTitle("Settings").preferredColorScheme(preferredAppearance == "system" ? nil : (preferredAppearance == "dark" ? .dark : .light)).alert("Security", isPresented: Binding(get: { message != nil }, set: { if !$0 { message = nil } })) { Button("OK") { message = nil } } message: { Text(message ?? "") }
    }
    private func authenticate() {
        let context = LAContext(); var error: NSError?
        guard context.canEvaluatePolicy(.deviceOwnerAuthentication, error: &error) else { message = "Device authentication is not configured."; return }
        context.evaluatePolicy(.deviceOwnerAuthentication, localizedReason: "Verify your identity to access your financial books") { success, _ in
            DispatchQueue.main.async { message = success ? "Identity verified. The app is ready to lock when backgrounded." : "Authentication was not completed." }
        }
    }
    private func createExport() {
        let partiesPayload = parties.map { ["id": $0.id.uuidString, "name": $0.name, "phone": $0.phone, "kind": $0.kind, "address": $0.address, "openingBalancePaise": String($0.openingBalancePaise)] }
        let entryPayload = entries.map { ["id": $0.id.uuidString, "partyID": $0.partyID.uuidString, "kind": $0.kind, "amountPaise": String($0.amountPaise), "occurredAt": ISO8601DateFormatter().string(from: $0.occurredAt), "description": $0.descriptionText, "note": $0.note, "paymentMethod": $0.paymentMethod, "isDeleted": String($0.isDeleted)] }
        do { let data = try JSONSerialization.data(withJSONObject: ["formatVersion": 1, "exportedAt": ISO8601DateFormatter().string(from: .now), "parties": partiesPayload, "entries": entryPayload], options: [.prettyPrinted, .sortedKeys]); let url = FileManager.default.temporaryDirectory.appendingPathComponent("apna-hisaab-backup-\(Int(Date.now.timeIntervalSince1970)).json"); try data.write(to: url, options: .atomic); exportURL = url }
        catch { message = "Could not create the backup file." }
    }
}
