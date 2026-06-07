import SwiftUI

struct CustomizationSettingsView: View {
    @AppStorage("appearanceMode") private var appearanceMode: String = "system"
    var body: some View {
        Form {
            Section("Appearance") {
                Picker(selection: $appearanceMode) {
                    Label("System", systemImage: "iphone").tag("system")
                    Label("Light", systemImage: "sun.max.fill").tag("light")
                    Label("Dark", systemImage: "moon.fill").tag("dark")
                } label: {
                    Label("Mode", systemImage: "moon.circle.fill")
                }
            }
        }
        .navigationTitle("Customization")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
    }
}
