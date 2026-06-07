import Foundation
import SwiftData

@Model
final class Goal {
    var id: UUID = UUID()
    var title: String = ""
    var targetAmount: Double = 0.0
    var savedAmount: Double = 0.0
    var deadline: Date = Date()
    var icon: String = "target"
    var colorHex: String = "#34C759"
    var isCompleted: Bool = false
    var createdAt: Date = Date()
    
    /// Progress as a fraction (0.0 to 1.0)
    var progress: Double {
        guard targetAmount > 0 else { return 0 }
        return min(savedAmount / targetAmount, 1.0)
    }
    
    /// Remaining amount to reach goal
    var remainingAmount: Double {
        max(targetAmount - savedAmount, 0)
    }
    
    /// Days remaining until deadline
    var daysRemaining: Int {
        Calendar.current.dateComponents([.day], from: Date(), to: deadline).day ?? 0
    }
    
    /// Daily savings needed to meet deadline
    var dailySavingsNeeded: Double {
        guard daysRemaining > 0 else { return remainingAmount }
        return remainingAmount / Double(daysRemaining)
    }
    
    init(title: String, targetAmount: Double, deadline: Date, icon: String = "target", colorHex: String = "#34C759") {
        self.title = title
        self.targetAmount = targetAmount
        self.deadline = deadline
        self.icon = icon
        self.colorHex = colorHex
        self.createdAt = Date()
    }
}
