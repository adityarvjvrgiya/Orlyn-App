import SwiftUI

// This component has been replaced by QuickActionPill in HomeView.
// Kept as a stub for backward compatibility.

struct QuickAddButton: View {
    let title: String
    let icon: String
    let isPrimary: Bool
    let action: () -> Void
    
    var body: some View {
        QuickActionPill(icon: icon, label: title, isAccent: isPrimary, action: action)
    }
}
