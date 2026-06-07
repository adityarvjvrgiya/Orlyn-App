import Foundation
import SwiftData

@Model
final class SplitParticipant {
    var id: UUID = UUID()
    var name: String = ""
    var phoneNumber: String = ""
    var contactIdentifier: String = "" // Links to CNContact
    var shareAmount: Double = 0.0
    var hasPaid: Bool = false
    var paidDate: Date?
    
    var splitGroup: SplitGroup?
    
    init(name: String, shareAmount: Double, phoneNumber: String = "", contactIdentifier: String = "") {
        self.name = name
        self.shareAmount = shareAmount
        self.phoneNumber = phoneNumber
        self.contactIdentifier = contactIdentifier
    }
}
