import SwiftUI
import SwiftData

struct ActivityView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \Transaction.date, order: .reverse) private var transactions: [Transaction]
    @Query private var accounts: [Account]
    
    @State private var showingFilter = false
    @State private var filterType: TransactionType?
    @State private var filterAccountId: UUID?
    @State private var filterDateFrom: Date = Calendar.current.date(byAdding: .month, value: -1, to: Date()) ?? Date()
    @State private var filterDateTo: Date = Date()
    @State private var searchText = ""
    
    private var filteredTransactions: [Transaction] {
        transactions.filter { txn in
            if let filterType, txn.type != filterType { return false }
            if let filterAccountId, txn.account?.id != filterAccountId { return false }
            if txn.date < filterDateFrom || txn.date > filterDateTo { return false }
            if !searchText.isEmpty {
                if !txn.title.localizedCaseInsensitiveContains(searchText) && !txn.note.localizedCaseInsensitiveContains(searchText) {
                    return false
                }
            }
            return true
        }
    }
    
    private var groupedByDate: [(String, [Transaction])] {
        let grouped = Dictionary(grouping: filteredTransactions) { txn in
            Formatters.shortDate.string(from: txn.date)
        }
        return grouped.sorted { a, b in
            guard let d1 = a.1.first?.date, let d2 = b.1.first?.date else { return false }
            return d1 > d2
        }
    }
    
    private var totalIn: Double {
        filteredTransactions.filter { $0.type == .income }.reduce(0) { $0 + $1.amount }
    }
    
    private var totalOut: Double {
        filteredTransactions.filter { $0.type == .expense }.reduce(0) { $0 + $1.amount }
    }
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    searchAndPrintBar
                    summaryCard
                    transactionsHeader
                    transactionList
                    Spacer(minLength: 100)
                }
                .padding(.top, 10)
            }
            .navigationTitle("Activity")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
            .sheet(isPresented: $showingFilter) {
                ActivityFilterSheet(
                    filterType: $filterType,
                    filterAccountId: $filterAccountId,
                    filterDateFrom: $filterDateFrom,
                    filterDateTo: $filterDateTo,
                    accounts: accounts
                )
            }
        }
    }
    
    // MARK: - Search & Print
    
    private var searchAndPrintBar: some View {
        HStack(spacing: 12) {
            // Search Bar
            HStack {
                Image(systemName: "magnifyingglass")
                    .foregroundColor(.secondary)
                TextField("Search transactions...", text: $searchText)
                if !searchText.isEmpty {
                    Button {
                        searchText = ""
                    } label: {
                        Image(systemName: "xmark.circle.fill")
                            .foregroundColor(.secondary)
                    }
                }
            }
            .padding(10)
            .background(Color.secondarySystemBackground)
            .cornerRadius(12)
            
            // Print Button
            Button {
                HapticManager.lightTap()
            } label: {
                Image(systemName: "printer")
                    .font(.system(size: 20))
                    .foregroundColor(.primary)
                    .padding(12)
                    .background(Color.secondarySystemBackground)
                    .cornerRadius(12)
            }
        }
        .padding(.horizontal)
    }
    
    // MARK: - Summary Card
    
    private var summaryCard: some View {
        HStack(spacing: 0) {
            SummaryItem(title: "Net", amount: totalIn - totalOut, color: totalIn >= totalOut ? .primary : .red)
            Divider().frame(height: 40)
            SummaryItem(title: "In", amount: totalIn, color: .green)
            Divider().frame(height: 40)
            SummaryItem(title: "Out", amount: totalOut, color: .red)
        }
        .padding(.vertical, 14)
        .frostedGlass(cornerRadius: 16)
        .padding(.horizontal)
    }
    
    // MARK: - Transactions Header
    
    private var transactionsHeader: some View {
        HStack {
            Text("Transactions")
                .font(.title3.weight(.bold))
            Spacer()
            Button { showingFilter = true } label: {
                Image(systemName: "line.3.horizontal.decrease.circle")
                    .font(.title2)
                    .foregroundColor(.primary)
            }
        }
        .padding(.horizontal)
        .padding(.top, 4)
    }
    
    // MARK: - Transaction List
    
    @ViewBuilder
    private var transactionList: some View {
        if groupedByDate.isEmpty {
            emptyState
        } else {
            LazyVStack(spacing: 12, pinnedViews: .sectionHeaders) {
                ForEach(groupedByDate, id: \.0) { dateString, txns in
                    Section {
                        ForEach(txns) { transaction in
                            TransactionRow(transaction: transaction)
                        }
                    } header: {
                        sectionHeader(dateString)
                    }
                }
            }
            .padding(.horizontal)
        }
    }
    
    private var emptyState: some View {
        VStack(spacing: 12) {
            Image(systemName: "tray")
                .font(.system(size: 40)).foregroundColor(.secondary)
            Text("No transactions found")
                .font(.subheadline).foregroundColor(.secondary)
        }
        .padding(.vertical, 60)
    }
    
    private func sectionHeader(_ text: String) -> some View {
        Text(text)
            .font(.caption.weight(.bold))
            .foregroundColor(.secondary)
            .padding(.horizontal, 14)
            .padding(.vertical, 6)
            .background(.ultraThinMaterial, in: Capsule())
            .frame(maxWidth: .infinity)
            .padding(.vertical, 8)
    }
}

// MARK: - Summary Item

struct SummaryItem: View {
    let title: String
    let amount: Double
    let color: Color
    
    var body: some View {
        VStack(spacing: 4) {
            Text(title).font(.caption).foregroundColor(.secondary)
            Text(Formatters.formatCurrency(amount))
                .font(.subheadline).fontWeight(.bold).foregroundColor(color)
        }
        .frame(maxWidth: .infinity)
    }
}

// MARK: - Filter Sheet

struct ActivityFilterSheet: View {
    @Binding var filterType: TransactionType?
    @Binding var filterAccountId: UUID?
    @Binding var filterDateFrom: Date
    @Binding var filterDateTo: Date
    let accounts: [Account]
    @Environment(\.dismiss) private var dismiss
    
    var body: some View {
        NavigationStack {
            Form {
                typeSection
                accountSection
                dateSection
                resetSection
            }
            .navigationTitle("Filters")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                }
            }
        }
        .presentationDetents([.medium])
    }
    
    private var typeSection: some View {
        Section("Type") {
            Picker("Transaction Type", selection: $filterType) {
                Text("All").tag(nil as TransactionType?)
                ForEach(TransactionType.allCases) { type in
                    Text(type.rawValue).tag(type as TransactionType?)
                }
            }
            .pickerStyle(.segmented)
        }
    }
    
    private var accountSection: some View {
        Section("Account") {
            Picker("Account", selection: $filterAccountId) {
                Text("All Accounts").tag(nil as UUID?)
                ForEach(accounts) { account in
                    Text(account.name).tag(account.id as UUID?)
                }
            }
        }
    }
    
    private var dateSection: some View {
        Section("Date Range") {
            DatePicker("From", selection: $filterDateFrom, displayedComponents: .date)
            DatePicker("To", selection: $filterDateTo, displayedComponents: .date)
        }
    }
    
    private var resetSection: some View {
        Section {
            Button("Reset Filters") {
                filterType = nil
                filterAccountId = nil
                filterDateFrom = Calendar.current.date(byAdding: .month, value: -1, to: Date()) ?? Date()
                filterDateTo = Date()
            }
            .foregroundColor(.red)
        }
    }
}
