import SwiftUI
import SwiftData
import PhotosUI

struct MenuCardView: View {
    @Environment(\.modelContext) private var modelContext
    @Query private var userSettings: [UserSettings]
    @Query private var accounts: [Account]
    @Query private var categories: [Category]
    
    @State private var selectedPhoto: PhotosPickerItem?
    
    private var settings: UserSettings? { userSettings.first }
    
    var body: some View {
        NavigationStack {
            Form {
                profileSection
                accountsLink
                categoriesLink
                navBarLink
                dataLink
                aboutSection
            }
            .navigationTitle("Menu Card")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
        }
    }
    
    // MARK: - Profile
    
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
                        
                        VStack(alignment: .leading, spacing: 4) {
                            Text(settings.name.isEmpty ? "Your Name" : settings.name)
                                .font(.title3).fontWeight(.bold)
                                .foregroundColor(settings.name.isEmpty ? .secondary : .primary)
                            
                            Text(settings.country)
                                .font(.caption).foregroundColor(.secondary)
                        }
                    }
                    .padding(.vertical, 4)
                }
            } else {
                Text("Loading Profile...")
            }
        }
    }
    
    // MARK: - Links
    
    private var accountsLink: some View {
        Section {
            NavigationLink {
                AccountManagementView()
            } label: {
                HStack {
                    Label("Accounts", systemImage: "creditcard.fill")
                    Spacer()
                    Text("\(accounts.filter { !$0.isArchived }.count)")
                        .foregroundColor(.secondary)
                }
            }
        }
    }
    
    private var categoriesLink: some View {
        Section {
            NavigationLink {
                CategoryManagementView()
            } label: {
                HStack {
                    Label("Categories", systemImage: "tag.fill")
                    Spacer()
                    Text("\(categories.count)").foregroundColor(.secondary)
                }
            }
        }
    }
    
    private var navBarLink: some View {
        Section {
            NavigationLink {
                NavBarCustomizationView()
            } label: {
                Label("Customize Nav Bar", systemImage: "square.grid.2x2")
            }
        }
    }
    
    private var dataLink: some View {
        Section("Data") {
            NavigationLink {
                ImportExportView()
            } label: {
                Label("Import & Export", systemImage: "arrow.up.arrow.down")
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
        }
    }
}
