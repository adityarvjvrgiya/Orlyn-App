import Foundation
import SwiftData

@Model
final class Subscription {
    var id: UUID = UUID()
    var name: String = ""
    var amount: Double = 0.0
    var billingCycleRawValue: String = BillingCycle.monthly.rawValue
    var renewalDate: Date = Date()
    var accountId: UUID?
    var isTrial: Bool = false
    var trialEndDate: Date?
    var url: String = ""
    var notes: String = ""
    var isActive: Bool = true
    var reminderDaysBefore: Int = 10
    var icon: String = "arrow.2.squarepath"
    var colorHex: String = "#FF375F"
    var createdAt: Date = Date()
    
    var billingCycle: BillingCycle {
        get { BillingCycle(rawValue: billingCycleRawValue) ?? .monthly }
        set { billingCycleRawValue = newValue.rawValue }
    }
    
    /// Days until next renewal
    var daysUntilRenewal: Int {
        Calendar.current.dateComponents([.day], from: Date(), to: renewalDate).day ?? 0
    }
    
    /// Whether renewal is approaching (within reminder window)
    var isRenewalApproaching: Bool {
        daysUntilRenewal >= 0 && daysUntilRenewal <= reminderDaysBefore
    }
    
    /// Days until trial ends
    var daysUntilTrialEnd: Int? {
        guard isTrial, let trialEndDate else { return nil }
        return Calendar.current.dateComponents([.day], from: Date(), to: trialEndDate).day
    }
    
    init(name: String, amount: Double, billingCycle: BillingCycle, renewalDate: Date, accountId: UUID? = nil, isTrial: Bool = false, trialEndDate: Date? = nil, url: String = "", notes: String = "") {
        self.name = name
        self.amount = amount
        self.billingCycleRawValue = billingCycle.rawValue
        self.renewalDate = renewalDate
        self.accountId = accountId
        self.isTrial = isTrial
        self.trialEndDate = trialEndDate
        self.url = url
        self.notes = notes
        self.createdAt = Date()
    }
}

enum BillingCycle: String, Codable, CaseIterable, Identifiable {
    case weekly = "Weekly"
    case monthly = "Monthly"
    case quarterly = "Quarterly"
    case yearly = "Yearly"
    case custom = "Custom"
    
    var id: String { rawValue }
}
