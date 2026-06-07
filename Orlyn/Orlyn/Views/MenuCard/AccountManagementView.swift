import SwiftUI
import SwiftData

struct AccountManagementView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \Account.createdAt) private var accounts: [Account]
    @State private var showingAdd = false
    
    private var activeAccounts: [Account] {
        accounts.filter { !$0.isArchived }
    }
    
    var body: some View {
        List {
            ForEach(activeAccounts) { account in
                accountRow(account)
            }
            .onDelete { offsets in
                for i in offsets { activeAccounts[i].isArchived = true }
            }
        }
        .navigationTitle("Accounts")
        .toolbar {
            ToolbarItem(placement: .primaryAction) {
                Button { showingAdd = true } label: { Image(systemName: "plus") }
            }
        }
        .sheet(isPresented: $showingAdd) { AddAccountSheet() }
    }
    
    private func accountRow(_ account: Account) -> some View {
        HStack(spacing: 14) {
            let color = Color(hex: account.colorHex)
            Image(systemName: account.icon)
                .font(.title3)
                .foregroundColor(color)
                .frame(width: 36, height: 36)
                .background(color.opacity(0.12))
                .clipShape(Circle())
            
            VStack(alignment: .leading, spacing: 2) {
                Text(account.name).font(.subheadline).fontWeight(.medium)
                Text(account.type.rawValue).font(.caption2).foregroundColor(.secondary)
            }
            
            Spacer()
            
            Text(Formatters.formatCurrency(account.balance, code: account.currencyCode))
                .font(.subheadline).fontWeight(.bold)
        }
    }
}

struct AddAccountSheet: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.dismiss) private var dismiss
    
    @State private var name = ""
    @State private var accountType: AccountType = .bank
    @State private var initialBalance = ""
    @State private var selectedColor = "#007AFF"
    
    private let colors = ["#007AFF", "#34C759", "#FF9500", "#FF3B30", "#AF52DE", "#5856D6", "#00C7BE", "#FF375F"]
    
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Account Name", text: $name)
                    Picker("Type", selection: $accountType) {
                        ForEach(AccountType.allCases) { type in
                            Text(type.rawValue).tag(type)
                        }
                    }
                    HStack {
                        Text("₹")
                        TextField("Initial Balance", text: $initialBalance)
                            .keyboardType(.decimalPad)
                    }
                }
                Section("Color") {
                    colorGrid
                }
            }
            .navigationTitle("New Account")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveAccount() }
                        .disabled(name.isEmpty)
                }
            }
        }
        .presentationDetents([.medium])
    }
    
    private var colorGrid: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 8), spacing: 10) {
            ForEach(colors, id: \.self) { color in
                Circle().fill(Color(hex: color)).frame(width: 30, height: 30)
                    .overlay(Circle().stroke(selectedColor == color ? Color.primary : Color.clear, lineWidth: 2))
                    .onTapGesture { 
                        selectedColor = color
                        HapticManager.selection()
                    }
            }
        }
    }
    
    private func saveAccount() {
        let balance = Double(initialBalance) ?? 0
        let account = Account(name: name, type: accountType, initialBalance: balance, colorHex: selectedColor)
        modelContext.insert(account)
        HapticManager.success()
        dismiss()
    }
}
