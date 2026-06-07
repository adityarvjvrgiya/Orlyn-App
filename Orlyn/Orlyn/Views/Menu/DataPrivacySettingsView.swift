import SwiftUI
import SwiftData
import UserNotifications

struct DataPrivacySettingsView: View {
    @Environment(\.modelContext) private var modelContext
    @State private var showWipeAlert = false
    @State private var showClearDummyAlert = false
    @State private var showClearedConfirmation = false
    
    var body: some View {
        Form {
            Section("Data Management") {
                NavigationLink {
                    ImportExportView()
                } label: {
                    Label("Backup & Restore", systemImage: "icloud.and.arrow.up")
                }
                
                Button(role: .destructive) {
                    showClearDummyAlert = true
                } label: {
                    Label("Clear Pre-filled Dummy Data", systemImage: "trash.slash")
                }
            }
            
            Section("Danger Zone") {
                Button(role: .destructive) {
                    showWipeAlert = true
                } label: {
                    Label("Delete Profile & App Data", systemImage: "person.crop.circle.badge.xmark")
                }
            }
        }
        .navigationTitle("Data & Privacy")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
        .alert("Clear Dummy Data?", isPresented: $showClearDummyAlert) {
            Button("Cancel", role: .cancel) { }
            Button("Clear", role: .destructive) { clearDummyData() }
        } message: {
            Text("This will remove the sample accounts, transactions, goals, debts, and subscriptions that were pre-loaded for demonstration. Your own data will not be affected.")
        }
        .alert("Delete Everything?", isPresented: $showWipeAlert) {
            Button("Cancel", role: .cancel) { }
            Button("Delete All Data", role: .destructive) { wipeAllData() }
        } message: {
            Text("This will permanently delete your profile, all accounts, transactions, goals, and subscriptions. This action will also sync and delete your data from iCloud. This cannot be undone.")
        }
        .alert("Done ✅", isPresented: $showClearedConfirmation) {
            Button("OK") { }
        } message: {
            Text("Pre-filled dummy data has been cleared successfully.")
        }
    }
    
    private func clearDummyData() {
        // Delete dummy accounts and their transactions
        let dummyAccountNames = ["Checking", "Savings", "Credit Card", "Goal savings"]
        let accountDescriptor = FetchDescriptor<Account>()
        if let accounts = try? modelContext.fetch(accountDescriptor) {
            for account in accounts where dummyAccountNames.contains(account.name) {
                modelContext.delete(account)
            }
        }
        
        // Recreate clean Goal savings system account with 0 balance
        let cleanGoalSavings = Account(
            name: "Goal savings",
            type: .custom,
            initialBalance: 0,
            currencyCode: "INR",
            icon: "archivebox.fill",
            colorHex: "#34C759"
        )
        cleanGoalSavings.isHidden = true
        modelContext.insert(cleanGoalSavings)
        
        // Delete dummy transactions
        let dummyTitles = ["Monthly Salary", "Apartment Rent", "Whole Foods Market", "Netflix Subscription", "Starbucks Coffee"]
        let txDescriptor = FetchDescriptor<Transaction>()
        if let transactions = try? modelContext.fetch(txDescriptor) {
            for tx in transactions where dummyTitles.contains(tx.title) {
                modelContext.delete(tx)
            }
        }
        
        // Delete dummy goals
        let dummyGoals = ["Japan Trip 🇯🇵", "Emergency Fund"]
        let goalDescriptor = FetchDescriptor<Goal>()
        if let goals = try? modelContext.fetch(goalDescriptor) {
            for goal in goals where dummyGoals.contains(goal.title) {
                modelContext.delete(goal)
            }
        }
        
        // Delete dummy subscriptions
        let dummySubs = ["Netflix", "Spotify"]
        let subDescriptor = FetchDescriptor<Subscription>()
        if let subs = try? modelContext.fetch(subDescriptor) {
            for sub in subs where dummySubs.contains(sub.name) {
                modelContext.delete(sub)
            }
        }
        
        // Delete dummy debts
        let dummyDebts = ["Mike", "John"]
        let debtDescriptor = FetchDescriptor<DebtEntry>()
        if let debts = try? modelContext.fetch(debtDescriptor) {
            for debt in debts where dummyDebts.contains(debt.personName) {
                modelContext.delete(debt)
            }
        }
        
        try? modelContext.save()
        
        // Mark dummy data as already cleared so it doesn't re-seed
        UserDefaults.standard.set(true, forKey: "dummyDataCleared")
        
        showClearedConfirmation = true
    }
    
    private func wipeAllData() {
        // Cascade wipe all models — propagates to iCloud CloudKit
        try? modelContext.delete(model: Transaction.self)
        try? modelContext.delete(model: Account.self)
        try? modelContext.delete(model: Category.self)
        try? modelContext.delete(model: Subscription.self)
        try? modelContext.delete(model: DebtEntry.self)
        try? modelContext.delete(model: SplitGroup.self)
        try? modelContext.delete(model: SplitParticipant.self)
        try? modelContext.delete(model: Goal.self)
        try? modelContext.delete(model: UserSettings.self)
        
        // Clear all UserDefaults
        if let bundleId = Bundle.main.bundleIdentifier {
            UserDefaults.standard.removePersistentDomain(forName: bundleId)
        }
        
        // Remove all pending notifications
        UNUserNotificationCenter.current().removeAllPendingNotificationRequests()
        
        try? modelContext.save()
    }
}
