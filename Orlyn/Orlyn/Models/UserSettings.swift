import Foundation
import SwiftData

@Model
final class UserSettings {
    var id: UUID = UUID()
    var name: String = ""
    var country: String = "United States"
    var avatarAsset: String = "memoji_1"
    var photoData: Data?
    var defaultCurrency: String = "INR"
    var navBarTabs: [String] = ["home", "activity", "analytics", "profile"]
    var hasCompletedOnboarding: Bool = false
    var createdAt: Date = Date()
    
    init(name: String = "", defaultCurrency: String = "INR") {
        self.name = name
        self.defaultCurrency = defaultCurrency
        self.createdAt = Date()
    }
}
