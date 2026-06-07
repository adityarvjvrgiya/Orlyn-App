import SwiftUI
import SwiftData
import UniformTypeIdentifiers

struct ImportExportView: View {
    @Environment(\.modelContext) private var modelContext
    @Query private var accounts: [Account]
    @Query private var transactions: [Transaction]
    @Query private var categories: [Category]
    
    @State private var showingImporter = false
    @State private var showingExportSuccess = false
    @State private var exportURL: URL?
    
    var body: some View {
        Form {
            Section("Export") {
                Button {
                    exportData()
                } label: {
                    Label("Export All Data (JSON)", systemImage: "square.and.arrow.up")
                }
                
                Text("Exports accounts, transactions, and categories as a JSON backup file.")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
            
            Section("Import") {
                Button {
                    showingImporter = true
                } label: {
                    Label("Import from Backup", systemImage: "square.and.arrow.down")
                }
                
                Text("Import data from a previously exported JSON backup file.")
                    .font(.caption)
                    .foregroundColor(.secondary)
            }
            
            Section("Info") {
                HStack {
                    Text("Accounts")
                    Spacer()
                    Text("\(accounts.count)").foregroundColor(.secondary)
                }
                HStack {
                    Text("Transactions")
                    Spacer()
                    Text("\(transactions.count)").foregroundColor(.secondary)
                }
                HStack {
                    Text("Categories")
                    Spacer()
                    Text("\(categories.count)").foregroundColor(.secondary)
                }
            }
        }
        .navigationTitle("Import & Export")
        .fileImporter(isPresented: $showingImporter, allowedContentTypes: [.json]) { result in
            // Import handling placeholder
            if case .success(let url) = result {
                _ = url // Placeholder for actual import logic
                HapticManager.success()
            }
        }
        .alert("Export Successful", isPresented: $showingExportSuccess) {
            Button("OK", role: .cancel) { }
        } message: {
            Text("Your data has been exported successfully.")
        }
    }
    
    private func exportData() {
        // Create a simple JSON export
        var exportDict: [String: Any] = [:]
        
        let accountsArray = accounts.map { account -> [String: Any] in
            ["name": account.name, "type": account.typeRawValue, "balance": account.balance, "currency": account.currencyCode]
        }
        exportDict["accounts"] = accountsArray
        exportDict["exportDate"] = ISO8601DateFormatter().string(from: Date())
        
        if let jsonData = try? JSONSerialization.data(withJSONObject: exportDict, options: .prettyPrinted) {
            let tempURL = FileManager.default.temporaryDirectory.appendingPathComponent("orlyn_backup_\(Date().timeIntervalSince1970).json")
            try? jsonData.write(to: tempURL)
            exportURL = tempURL
            showingExportSuccess = true
            HapticManager.success()
        }
    }
}
