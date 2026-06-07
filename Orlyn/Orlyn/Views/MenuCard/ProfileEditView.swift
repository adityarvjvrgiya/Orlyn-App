import SwiftUI
import SwiftData

struct ProfileEditView: View {
    @Environment(\.modelContext) private var modelContext
    @Bindable var settings: UserSettings
    
    private let presetAvatars = ["memoji_1", "memoji_2", "memoji_3", "memoji_4", "memoji_5", "memoji_6"]
    
    var body: some View {
        Form {
            Section {
                VStack(spacing: 24) {
                    // Avatar display
                    Image(settings.avatarAsset)
                        .resizable()
                        .scaledToFill()
                        .frame(width: 120, height: 120)
                        .background(Color.secondary.opacity(0.1))
                        .clipShape(Circle())
                        .shadow(color: .black.opacity(0.1), radius: 10, x: 0, y: 5)
                        .padding(.top, 10)
                    
                    // Avatar picker
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 16) {
                            ForEach(presetAvatars, id: \.self) { avatar in
                                Image(avatar)
                                    .resizable()
                                    .scaledToFill()
                                    .frame(width: 60, height: 60)
                                    .background(Color.secondary.opacity(0.1))
                                    .clipShape(Circle())
                                    .overlay(
                                        Circle()
                                            .stroke(settings.avatarAsset == avatar ? Color.blue : Color.clear, lineWidth: 3)
                                    )
                                    .scaleEffect(settings.avatarAsset == avatar ? 1.1 : 1.0)
                                    .onTapGesture {
                                        withAnimation(.spring(response: 0.3, dampingFraction: 0.6)) {
                                            settings.avatarAsset = avatar
                                        }
                                        HapticManager.selection()
                                    }
                            }
                        }
                        .padding(.horizontal, 4)
                        .padding(.vertical, 8)
                    }
                }
                .frame(maxWidth: .infinity)
                .listRowBackground(Color.clear)
                .listRowInsets(EdgeInsets())
            }
            
            Section("Personal Information") {
                TextField("Your Name", text: $settings.name)
                TextField("Country", text: $settings.country)
            }
        }
        .navigationTitle("Edit Profile")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
    }
}
