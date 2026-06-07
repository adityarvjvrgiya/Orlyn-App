import SwiftUI

#if os(iOS)
import UIKit
import AudioToolbox

struct HapticManager {
    
    static func impact(_ style: UIImpactFeedbackGenerator.FeedbackStyle = .medium) {
        let generator = UIImpactFeedbackGenerator(style: style)
        generator.impactOccurred()
        
        // Play a subtle click sound for impacts
        AudioServicesPlaySystemSound(1104) // Keyboard Tock
    }
    
    static func notification(_ type: UINotificationFeedbackGenerator.FeedbackType) {
        let generator = UINotificationFeedbackGenerator()
        generator.notificationOccurred(type)
        
        // Play corresponding system sounds for notifications
        switch type {
        case .success:
            AudioServicesPlaySystemSound(1306) // Success pop/ding
        case .warning:
            AudioServicesPlaySystemSound(1053) // Warning
        case .error:
            AudioServicesPlaySystemSound(1053) // Error beep
        @unknown default:
            break
        }
    }
    
    static func selection() {
        let generator = UISelectionFeedbackGenerator()
        generator.selectionChanged()
    }
    
    // Convenience methods
    static func success() { notification(.success) }
    static func warning() { notification(.warning) }
    static func error() { notification(.error) }
    static func lightTap() { impact(.light) }
    static func heavyTap() { impact(.heavy) }
}
#else
// No-op on macOS
struct HapticManager {
    static func impact(_ style: Any? = nil) {}
    static func notification(_ type: Any? = nil) {}
    static func selection() {}
    static func success() {}
    static func warning() {}
    static func error() {}
    static func lightTap() {}
    static func heavyTap() {}
}
#endif
