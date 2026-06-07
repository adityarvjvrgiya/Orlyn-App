import Foundation

/// Lightweight data structures for sharing between the main app and widgets via UserDefaults.
/// These are independent of SwiftData and use Codable for easy serialization.

struct WidgetAccountData: Codable {
    let name: String
    let balance: Double
    let icon: String
    let colorHex: String
}

struct WidgetGoalData: Codable {
    let title: String
    let savedAmount: Double
    let targetAmount: Double
    let icon: String
    let colorHex: String
    let daysRemaining: Int
}

struct WidgetTransactionData: Codable {
    let title: String
    let amount: Double
    let type: String  // "Expense", "Income", "Transfer"
    let date: Date
    let categoryIcon: String
}

struct WidgetSnapshot: Codable {
    let netWorth: Double
    let todaySpending: Double
    let monthSpending: Double
    let accounts: [WidgetAccountData]
    let topGoal: WidgetGoalData?
    let recentTransactions: [WidgetTransactionData]
    let lastUpdated: Date
    
    static let suiteName = "group.com.orlyn.shared"
    static let key = "widgetSnapshot"
    
    /// Saves this snapshot to shared UserDefaults
    func save() {
        guard let data = try? JSONEncoder().encode(self) else { return }
        UserDefaults(suiteName: Self.suiteName)?.set(data, forKey: Self.key)
    }
    
    /// Loads snapshot from shared UserDefaults
    static func load() -> WidgetSnapshot? {
        guard let data = UserDefaults(suiteName: Self.suiteName)?.data(forKey: Self.key),
              let snapshot = try? JSONDecoder().decode(WidgetSnapshot.self, from: data) else {
            return nil
        }
        return snapshot
    }
    
    /// Sample data for widget previews and placeholder
    static let sample = WidgetSnapshot(
        netWorth: 184500,
        todaySpending: 1250,
        monthSpending: 32400,
        accounts: [
            WidgetAccountData(name: "Checking", balance: 95000, icon: "building.columns.fill", colorHex: "#007AFF"),
            WidgetAccountData(name: "Cash", balance: 12500, icon: "banknote.fill", colorHex: "#34C759"),
            WidgetAccountData(name: "Credit Card", balance: -8000, icon: "creditcard.fill", colorHex: "#FF9500"),
        ],
        topGoal: WidgetGoalData(
            title: "Manali Trip",
            savedAmount: 18000,
            targetAmount: 35000,
            icon: "mountain.2.fill",
            colorHex: "#AF52DE",
            daysRemaining: 42
        ),
        recentTransactions: [
            WidgetTransactionData(title: "Groceries", amount: 450, type: "Expense", date: Date(), categoryIcon: "cart.fill"),
            WidgetTransactionData(title: "Salary", amount: 65000, type: "Income", date: Date().addingTimeInterval(-86400), categoryIcon: "briefcase.fill"),
            WidgetTransactionData(title: "Coffee", amount: 180, type: "Expense", date: Date().addingTimeInterval(-3600), categoryIcon: "cup.and.saucer.fill"),
        ],
        lastUpdated: Date()
    )
}
