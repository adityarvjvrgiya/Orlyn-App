import Foundation
import SwiftData

@Model
final class Account {
    var id: UUID = UUID()
    var name: String = ""
    var typeRawValue: String = AccountType.bank.rawValue
    var balance: Double = 0.0
    var currencyCode: String = "INR"
    var icon: String = "building.columns.fill"
    var colorHex: String = "#007AFF"
    var isArchived: Bool = false
    var isHidden: Bool = false
    var createdAt: Date = Date()
    
    @Relationship(deleteRule: .cascade, inverse: \Transaction.account)
    var transactions: [Transaction]?
    
    @Relationship(deleteRule: .cascade, inverse: \Transaction.toAccount)
    var incomingTransfers: [Transaction]?
    
    var type: AccountType {
        get { AccountType(rawValue: typeRawValue) ?? .custom }
        set { typeRawValue = newValue.rawValue }
    }
    
    init(name: String, type: AccountType, initialBalance: Double = 0.0, currencyCode: String = "INR", icon: String? = nil, colorHex: String = "#007AFF") {
        self.name = name
        self.typeRawValue = type.rawValue
        self.balance = initialBalance
        self.currencyCode = currencyCode
        self.icon = icon ?? type.defaultIcon
        self.colorHex = colorHex
        self.createdAt = Date()
    }
}

enum AccountType: String, Codable, CaseIterable, Identifiable {
    case cash = "Cash"
    case bank = "Bank"
    case creditCard = "Credit Card"
    case custom = "Custom"
    
    var id: String { rawValue }
    
    var defaultIcon: String {
        switch self {
        case .cash: return "banknote.fill"
        case .bank: return "building.columns.fill"
        case .creditCard: return "creditcard.fill"
        case .custom: return "wallet.bifold.fill"
        }
    }
}
