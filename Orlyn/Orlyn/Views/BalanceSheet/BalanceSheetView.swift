import SwiftUI
import SwiftData

struct BalanceSheetView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \DebtEntry.date, order: .reverse) private var debtEntries: [DebtEntry]
    @State private var showingAdd = false
    
    enum BalanceFilter: String, CaseIterable {
        case lentOut = "Lent Out"
        case borrowed = "Borrowed"
        case settled = "Settled"
    }
    @State private var selectedFilter: BalanceFilter = .lentOut
    
    private var activeEntries: [DebtEntry] { debtEntries.filter { !$0.isSettled } }
    private var settledEntries: [DebtEntry] { debtEntries.filter { $0.isSettled } }
    private var lentOut: [DebtEntry] { activeEntries.filter { $0.type == .lentOut } }
    private var borrowed: [DebtEntry] { activeEntries.filter { $0.type == .borrowed } }
    private var totalLent: Double { lentOut.reduce(0) { $0 + $1.amount } }
    private var totalBorrowed: Double { borrowed.reduce(0) { $0 + $1.amount } }
    private var netPosition: Double { totalLent - totalBorrowed }
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    netPositionCard
                    segmentPicker
                    contentForSegment
                    Spacer(minLength: 100)
                }
                .padding(.top)
            }
            .navigationTitle("Balance Sheet")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button { showingAdd = true } label: { Image(systemName: "plus") }
                }
            }
            .sheet(isPresented: $showingAdd) { AddDebtSheet() }
        }
    }
    
    // MARK: - Net Position Card
    
    private var netPositionCard: some View {
        VStack(spacing: 14) {
            HStack(spacing: 0) {
                VStack(spacing: 4) {
                    Text("Lent Out").font(.caption).foregroundColor(.secondary)
                    Text(Formatters.formatCurrency(totalLent))
                        .font(.subheadline).fontWeight(.bold).foregroundColor(.red)
                }
                .frame(maxWidth: .infinity)
                Divider().frame(height: 36)
                VStack(spacing: 4) {
                    Text("Borrowed").font(.caption).foregroundColor(.secondary)
                    Text(Formatters.formatCurrency(totalBorrowed))
                        .font(.subheadline).fontWeight(.bold).foregroundColor(.green)
                }
                .frame(maxWidth: .infinity)
            }
            Divider()
            VStack(spacing: 4) {
                Text("Net Position").font(.caption).foregroundColor(.secondary)
                Text(Formatters.formatCurrency(netPosition))
                    .font(.title2).fontWeight(.bold)
                    .foregroundColor(netPosition >= 0 ? .green : .red)
            }
        }
        .padding()
        .frostedGlass(cornerRadius: 16)
        .padding(.horizontal)
    }
    
    private var segmentPicker: some View {
        Picker("View", selection: $selectedFilter) {
            ForEach(BalanceFilter.allCases, id: \.self) { filter in
                Text(filter.rawValue).tag(filter)
            }
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
    }
    
    // MARK: - Content
    
    @ViewBuilder
    private var contentForSegment: some View {
        switch selectedFilter {
        case .lentOut:
            if lentOut.isEmpty {
                emptyState(icon: "arrow.up.right.circle", text: "No active money lent out")
            } else {
                ForEach(lentOut) { entry in
                    DebtRowView(entry: entry, showSettle: true)
                        .padding(.horizontal)
                }
            }
        case .borrowed:
            if borrowed.isEmpty {
                emptyState(icon: "arrow.down.left.circle", text: "No active money borrowed")
            } else {
                ForEach(borrowed) { entry in
                    DebtRowView(entry: entry, showSettle: true)
                        .padding(.horizontal)
                }
            }
        case .settled:
            if settledEntries.isEmpty {
                emptyState(icon: "checkmark.circle", text: "No settled entries")
            } else {
                ForEach(settledEntries) { entry in
                    DebtRowView(entry: entry, showSettle: false)
                        .padding(.horizontal)
                }
            }
        }
    }
    
    private func emptyState(icon: String, text: String) -> some View {
        VStack(spacing: 12) {
            Image(systemName: icon).font(.system(size: 40)).foregroundColor(.secondary)
            Text(text).font(.subheadline).foregroundColor(.secondary)
        }
        .padding(.vertical, 60)
    }
}

// MARK: - Debt Row (Extracted Struct)

struct DebtRowView: View {
    let entry: DebtEntry
    let showSettle: Bool
    @Environment(\.modelContext) private var modelContext
    
    var body: some View {
        HStack(spacing: 14) {
            iconCircle
            infoColumn
            Spacer()
            actionColumn
        }
        .padding()
        .frostedGlass(cornerRadius: 16)
        .contextMenu {
            Button(role: .destructive) {
                modelContext.delete(entry)
            } label: {
                Label("Delete", systemImage: "trash")
            }
        }
    }
    
    private var iconCircle: some View {
        let isLent = entry.type == .lentOut
        let color: Color = isLent ? .red : .green
        return GlassIconBadge(icon: entry.type.icon, color: color, size: 40)
    }
    
    private var infoColumn: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(entry.personName).font(.subheadline).fontWeight(.medium)
            if !entry.reason.isEmpty {
                Text(entry.reason).font(.caption2).foregroundColor(.secondary)
            }
            Text(Formatters.dayMonth.string(from: entry.date))
                .font(.caption2).foregroundColor(.secondary)
        }
    }
    
    private var actionColumn: some View {
        VStack(alignment: .trailing, spacing: 4) {
            Text(Formatters.formatCurrency(entry.amount))
                .font(.subheadline).fontWeight(.bold)
            
            if showSettle {
                Button("Settle") {
                    withAnimation { entry.isSettled = true; entry.settledDate = Date() }
                    HapticManager.success()
                }
                .font(.caption2).fontWeight(.bold)
                .foregroundColor(.white)
                .padding(.horizontal, 10).padding(.vertical, 4)
                .background(Color.green).cornerRadius(8)
            } else if let settled = entry.settledDate {
                HStack(spacing: 6) {
                    Text("Settled \(Formatters.dayMonth.string(from: settled))")
                        .font(.caption2).foregroundColor(.green)
                    
                    Button {
                        withAnimation { 
                            entry.isSettled = false
                            entry.settledDate = nil 
                        }
                    } label: {
                        Image(systemName: "arrow.uturn.backward.circle.fill")
                            .foregroundColor(.gray)
                    }
                }
            }
        }
    }
}

// MARK: - Add Debt Sheet

struct AddDebtSheet: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.dismiss) private var dismiss
    @Query private var accounts: [Account]
    
    @State private var debtType: DebtType = .lentOut
    @State private var personName = ""
    @State private var amount = ""
    @State private var reason = ""
    @State private var selectedAccount: Account?
    @State private var dueDate = Date()
    @State private var hasDueDate = false
    
    var body: some View {
        NavigationStack {
            Form {
                typePicker
                detailsSection
                accountSection
            }
            .navigationTitle("Add Entry")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveDebt() }
                        .disabled(personName.isEmpty || amount.isEmpty)
                }
            }
        }
        .presentationDetents([.medium])
    }
    
    private var typePicker: some View {
        Section {
            Picker("Type", selection: $debtType) {
                Text("Lent Out").tag(DebtType.lentOut)
                Text("Borrowed").tag(DebtType.borrowed)
            }
            .pickerStyle(.segmented)
        }
    }
    
    private var detailsSection: some View {
        Section {
            TextField("Person Name", text: $personName)
            HStack {
                Text("₹")
                TextField("Amount", text: $amount).keyboardType(.decimalPad)
            }
            TextField("Reason", text: $reason)
        }
    }
    
    private var accountSection: some View {
        Section {
            Picker("Account", selection: $selectedAccount) {
                Text("Select").tag(nil as Account?)
                ForEach(accounts) { acc in
                    Text(acc.name).tag(acc as Account?)
                }
            }
            Toggle("Due Date", isOn: $hasDueDate)
            if hasDueDate {
                DatePicker("Due", selection: $dueDate, displayedComponents: .date)
            }
        }
    }
    
    private func saveDebt() {
        guard let amt = Double(amount) else { return }
        let entry = DebtEntry(personName: personName, amount: amt, type: debtType, reason: reason, dueDate: hasDueDate ? dueDate : nil)
        entry.linkedAccountId = selectedAccount?.id
        modelContext.insert(entry)
        
        let txnType: TransactionType = debtType == .lentOut ? .expense : .income
        let title = "\(debtType == .lentOut ? "Lent to" : "Borrowed from") \(personName)"
        let txn = Transaction(title: title, amount: amt, type: txnType, account: selectedAccount)
        txn.isDebtLinked = true
        txn.linkedDebtEntry = entry
        modelContext.insert(txn)
        
        if debtType == .lentOut { selectedAccount?.balance -= amt }
        else { selectedAccount?.balance += amt }
        
        HapticManager.success()
        dismiss()
    }
}
