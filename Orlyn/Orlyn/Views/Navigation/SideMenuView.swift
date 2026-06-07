import SwiftUI

// SideMenuView is no longer used in the Threads-style navigation.
// All navigation is handled by the bottom tab bar (ThreadsTabBar).
// This file is kept as a placeholder to avoid build errors from
// any remaining references.

struct SideMenuView: View {
    @Binding var selectedTab: TabIdentifier
    @Binding var isShowing: Bool
    
    var body: some View {
        EmptyView()
    }
}
