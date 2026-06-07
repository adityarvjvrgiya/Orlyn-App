import Foundation
import SwiftData

@Model
final class SplitGroup {
    var id: UUID = UUID()
    var title: String = ""
    var totalAmount: Double = 0.0
    var date: Date = Date()
    var paidByAccountId: UUID?
    var linkedTransactionId: UUID?
    var createdAt: Date = Date()
    
    @Relationship(deleteRule: .cascade, inverse: \SplitParticipant.splitGroup)
    var participants: [SplitParticipant]?
    
    @Relationship(deleteRule: .nullify, inverse: \Transaction.splitGroup)
    var transaction: Transaction?
    
    /// Number of participants who have paid
    var paidCount: Int {
        participants?.filter { $0.hasPaid }.count ?? 0
    }
    
    /// Total number of participants
    var totalParticipants: Int {
        participants?.count ?? 0
    }
    
    /// Amount still pending collection
    var pendingAmount: Double {
        participants?.filter { !$0.hasPaid }.reduce(0) { $0 + $1.shareAmount } ?? 0
    }
    
    init(title: String, totalAmount: Double, date: Date = Date(), paidByAccountId: UUID? = nil) {
        self.title = title
        self.totalAmount = totalAmount
        self.date = date
        self.paidByAccountId = paidByAccountId
        self.createdAt = Date()
    }
}
