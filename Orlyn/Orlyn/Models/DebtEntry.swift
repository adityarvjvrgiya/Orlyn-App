import Foundation
import SwiftData

@Model
final class DebtEntry {
    var id: UUID = UUID()
    var personName: String = ""
    var phoneNumber: String = ""
    var contactIdentifier: String = "" // Links to CNContact for auto-fill
    var amount: Double = 0.0
    var typeRawValue: String = DebtType.lentOut.rawValue
    var reason: String = ""
    var date: Date = Date()
    var dueDate: Date?
    var linkedAccountId: UUID?
    var linkedTransactionId: UUID?
    var isSettled: Bool = false
    var settledDate: Date?
    var createdAt: Date = Date()
    
    var type: DebtType {
        get { DebtType(rawValue: typeRawValue) ?? .lentOut }
        set { typeRawValue = newValue.rawValue }
    }
    
    init(personName: String, amount: Double, type: DebtType, reason: String = "", date: Date = Date(), dueDate: Date? = nil, phoneNumber: String = "", contactIdentifier: String = "") {
        self.personName = personName
        self.amount = amount
        self.typeRawValue = type.rawValue
        self.reason = reason
        self.date = date
        self.dueDate = dueDate
        self.phoneNumber = phoneNumber
        self.contactIdentifier = contactIdentifier
        self.createdAt = Date()
    }
}

enum DebtType: String, Codable, CaseIterable, Identifiable {
    case lentOut = "Lent Out"
    case borrowed = "Borrowed"
    
    var id: String { rawValue }
    
    var icon: String {
        switch self {
        case .lentOut: return "arrow.up.forward.circle.fill"
        case .borrowed: return "arrow.down.backward.circle.fill"
        }
    }
    
    var color: String {
        switch self {
        case .lentOut: return "#FF3B30"
        case .borrowed: return "#34C759"
        }
    }
}
