import Foundation
import SwiftData

@Model
final class Category {
    var id: UUID = UUID()
    var name: String = ""
    var icon: String = "tag.fill"
    var colorHex: String = "#007AFF"
    var typeRawValue: String = CategoryType.expense.rawValue
    var isDefault: Bool = false
    var sortOrder: Int = 0
    
    @Relationship(deleteRule: .nullify, inverse: \Transaction.category)
    var transactions: [Transaction]?
    
    var type: CategoryType {
        get { CategoryType(rawValue: typeRawValue) ?? .expense }
        set { typeRawValue = newValue.rawValue }
    }
    
    init(name: String, icon: String, colorHex: String, type: CategoryType, isDefault: Bool = false, sortOrder: Int = 0) {
        self.name = name
        self.icon = icon
        self.colorHex = colorHex
        self.typeRawValue = type.rawValue
        self.isDefault = isDefault
        self.sortOrder = sortOrder
    }
}

enum CategoryType: String, Codable, CaseIterable, Identifiable {
    case expense = "Expense"
    case income = "Income"
    
    var id: String { rawValue }
}

// MARK: - Default Categories
extension Category {
    static var defaultExpenseCategories: [(String, String, String)] {
        [
            ("Food & Dining", "fork.knife", "#FF9500"),
            ("Transport", "car.fill", "#007AFF"),
            ("Shopping", "bag.fill", "#FF2D55"),
            ("Entertainment", "tv.fill", "#AF52DE"),
            ("Bills & Utilities", "bolt.fill", "#FFCC00"),
            ("Health", "heart.fill", "#FF3B30"),
            ("Education", "book.fill", "#5856D6"),
            ("Groceries", "cart.fill", "#34C759"),
            ("Rent", "house.fill", "#FF6B35"),
            ("Travel", "airplane", "#00C7BE"),
            ("Subscriptions", "arrow.2.squarepath", "#FF375F"),
            ("Other", "ellipsis.circle.fill", "#8E8E93")
        ]
    }
    
    static var defaultIncomeCategories: [(String, String, String)] {
        [
            ("Salary", "briefcase.fill", "#34C759"),
            ("Freelance", "laptopcomputer", "#007AFF"),
            ("Investment", "chart.line.uptrend.xyaxis", "#AF52DE"),
            ("Gift", "gift.fill", "#FF9500"),
            ("Refund", "arrow.uturn.backward", "#00C7BE"),
            ("Other", "ellipsis.circle.fill", "#8E8E93")
        ]
    }
}
