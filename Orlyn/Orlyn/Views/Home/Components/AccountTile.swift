import SwiftUI

// This component has been replaced by MinimalAccountCard in HomeView.
// Kept as a stub for backward compatibility.

struct AccountTile: View {
    let account: Account
    
    var body: some View {
        MinimalAccountCard(account: account)
    }
}
