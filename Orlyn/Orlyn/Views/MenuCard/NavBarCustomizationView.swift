import SwiftUI
import SwiftData

struct NavBarCustomizationView: View {
    @Query private var userSettings: [UserSettings]
    
    private var settings: UserSettings? { userSettings.first }
    
    private let availableTabs: [TabIdentifier] = [.home, .activity, .analytics, .renewals, .balanceSheet, .goals, .shared]
    
    private var currentTabs: [String] {
        settings?.navBarTabs ?? ["home", "activity", "analytics", "profile"]
    }
    
    var body: some View {
        List {
            Section("Active Tabs (max 4)") {
                ForEach(currentTabs, id: \.self) { tabRaw in
                    if let tab = TabIdentifier(rawValue: tabRaw) {
                        HStack {
                            Image(systemName: tab.icon).foregroundColor(.accentColor)
                            Text(tab.displayName)
                            Spacer()
                            Image(systemName: "line.3.horizontal").foregroundColor(.secondary)
                        }
                    }
                }
                .onMove { from, to in
                    var tabs = currentTabs
                    tabs.move(fromOffsets: from, toOffset: to)
                    settings?.navBarTabs = tabs
                }
            }
            
            Section("Available") {
                ForEach(availableTabs.filter { !currentTabs.contains($0.rawValue) }) { tab in
                    HStack {
                        Image(systemName: tab.icon).foregroundColor(.secondary)
                        Text(tab.displayName)
                        Spacer()
                        Button {
                            if currentTabs.count < 4 {
                                settings?.navBarTabs.append(tab.rawValue)
                                HapticManager.lightTap()
                            }
                        } label: {
                            Image(systemName: "plus.circle.fill").foregroundColor(.green)
                        }
                        .disabled(currentTabs.count >= 4)
                    }
                }
            }
            
            Section {
                Button("Reset to Default") {
                    settings?.navBarTabs = ["home", "activity", "analytics", "profile"]
                    HapticManager.lightTap()
                }
                .foregroundColor(.red)
            }
        }
        .navigationTitle("Nav Bar")
        #if os(iOS)
        .environment(\.editMode, .constant(.active))
        #endif
    }
}
