import Foundation
import SwiftData

@Model
final class Transaction {
    var id: UUID = UUID()
    var title: String = ""
    var amount: Double = 0.0
    var typeRawValue: String = TransactionType.expense.rawValue
    var date: Date = Date()
    var note: String = ""
    
    // Relationships
    var account: Account?
    var category: Category?
    var toAccount: Account? // For transfers
    
    // Split / Debt integration
    var isSplit: Bool = false
    var splitGroup: SplitGroup?
    var isDebtLinked: Bool = false
    var linkedDebtEntry: DebtEntry?
    var isGoalLinked: Bool = false
    var linkedGoal: Goal?
    
    var type: TransactionType {
        get { TransactionType(rawValue: typeRawValue) ?? .expense }
        set { typeRawValue = newValue.rawValue }
    }
    
    init(title: String, amount: Double, type: TransactionType, date: Date = Date(), note: String = "", account: Account? = nil, category: Category? = nil) {
        self.title = title
        self.amount = amount
        self.typeRawValue = type.rawValue
        self.date = date
        self.note = note
        self.account = account
        self.category = category
    }
}

enum TransactionType: String, Codable, CaseIterable, Identifiable {
    case expense = "Expense"
    case income = "Income"
    case transfer = "Transfer"
    
    var id: String { rawValue }
    
    var icon: String {
        switch self {
        case .expense: return "arrow.up.right"
        case .income: return "arrow.down.left"
        case .transfer: return "arrow.left.arrow.right"
        }
    }
    
    var color: String {
        switch self {
        case .expense: return "#FF3B30"
        case .income: return "#34C759"
        case .transfer: return "#007AFF"
        }
    }
}
