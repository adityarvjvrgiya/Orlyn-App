import SwiftUI
import SwiftData

struct MenuView: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.dismiss) private var dismiss
    @Query private var userSettings: [UserSettings]
    @Query private var accounts: [Account]
    @Query private var categories: [Category]
    
    private var settings: UserSettings? { userSettings.first }
    
    var body: some View {
        NavigationStack {
            Form {
                // Branding Header (non-interactive, inside form content)
                Section {
                    HStack(spacing: 12) {
                        Image("AppLogo")
                            .resizable()
                            .scaledToFit()
                            .frame(width: 36, height: 36)
                            .clipShape(RoundedRectangle(cornerRadius: 8, style: .continuous))
                        
                        Text("Orlyn")
                            .font(.title.weight(.bold))
                        
                        Spacer()
                        
                        Button {
                            dismiss()
                        } label: {
                            Image(systemName: "xmark")
                                .font(.system(size: 15, weight: .heavy))
                                .foregroundStyle(Color.secondary)
                                .frame(width: 36, height: 36)
                                .background(
                                    Circle()
                                        .fill(Color.secondary.opacity(0.15))
                                )
                        }
                        .buttonStyle(.plain)
                    }
                    .listRowBackground(Color.clear)
                    .listRowInsets(EdgeInsets(top: 0, leading: 4, bottom: 0, trailing: 4))
                }
                
                // Profile
                profileSection
                
                // Settings List
                Section("SETTINGS") {
                    NavigationLink {
                        CustomizationSettingsView()
                    } label: {
                        Text("Customization")
                    }
                    
                    NavigationLink {
                        NotificationSettingsView()
                    } label: {
                        Text("Notifications")
                    }
                    
                    NavigationLink {
                        AccountManagementView()
                    } label: {
                        HStack {
                            Text("Accounts")
                            Spacer()
                            Text("\(accounts.filter { !$0.isArchived }.count)")
                                .foregroundColor(.secondary)
                        }
                    }
                    
                    NavigationLink {
                        CategoryManagementView()
                    } label: {
                        HStack {
                            Text("Categories")
                            Spacer()
                            Text("\(categories.count)").foregroundColor(.secondary)
                        }
                    }
                    
                    NavigationLink {
                        DataPrivacySettingsView()
                    } label: {
                        Text("Data & Privacy")
                    }
                }
                
                // About
                aboutSection
            }
#if os(iOS)
            .listSectionSpacing(.compact)
            .navigationBarHidden(true)
#endif
        }
    }
    
    // MARK: - Profile Section
    
    private var profileSection: some View {
        Section {
            if let settings = settings {
                NavigationLink {
                    ProfileEditView(settings: settings)
                } label: {
                    HStack(spacing: 16) {
                        Image(settings.avatarAsset)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 60, height: 60)
                            .background(Color.secondary.opacity(0.1))
                            .clipShape(Circle())
                        
                        VStack(alignment: .leading, spacing: 3) {
                            Text(settings.name.isEmpty ? "Your Name" : settings.name)
                                .font(.title3).fontWeight(.semibold)
                                .foregroundColor(settings.name.isEmpty ? .secondary : .primary)
                            
                            Text("Account info, preferences\nand settings")
                                .font(.caption)
                                .foregroundColor(.secondary)
                                .lineLimit(2)
                        }
                    }
                    .padding(.vertical, 6)
                }
            } else {
                Text("Loading Profile...")
            }
        }
    }
    
    // MARK: - About
    
    private var aboutSection: some View {
        Section("About") {
            HStack {
                Text("Version"); Spacer()
                Text("1.0.0").foregroundColor(.secondary)
            }
            HStack {
                Text("Built with"); Spacer()
                Text("SwiftUI + SwiftData").foregroundColor(.secondary)
            }
            
            VStack(alignment: .center, spacing: 6) {
                Text("THANK YOU! ❤️")
                    .font(.headline)
                Text("For using Orlyn.\nCrafted with love by ARV Developers.")
                    .font(.caption).foregroundColor(.secondary)
                    .multilineTextAlignment(.center)
            }
            .frame(maxWidth: .infinity)
            .padding(.vertical, 12)
        }
    }
}
