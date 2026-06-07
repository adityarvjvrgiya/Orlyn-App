import SwiftUI
import SwiftData

@main
struct OrlynApp: App {
    
    var sharedModelContainer: ModelContainer = {
        let schema = Schema([
            Account.self,
            Transaction.self,
            Category.self,
            Subscription.self,
            DebtEntry.self,
            Goal.self,
            SplitGroup.self,
            SplitParticipant.self,
            UserSettings.self
        ])
        
        let modelConfiguration = ModelConfiguration(
            schema: schema,
            isStoredInMemoryOnly: false,
            cloudKitDatabase: .automatic
        )
        
        do {
            return try ModelContainer(for: schema, configurations: [modelConfiguration])
        } catch {
            fatalError("Could not create ModelContainer: \(error)")
        }
    }()
    
    @AppStorage("appearanceMode") private var appearanceMode: String = "system"
    
    private var colorScheme: ColorScheme? {
        switch appearanceMode {
        case "light": return .light
        case "dark": return .dark
        default: return nil
        }
    }
    
    private let accentColor: Color = .blue
    
    var body: some Scene {
        WindowGroup {
            ZStack {
                // Consistent background: subtle dynamic gradient + ultra-thin material for a Liquid Glass base
                LinearGradient(
                    gradient: Gradient(colors: [
                        Color.black.opacity(colorScheme == .dark ? 0.45 : 0.05),
                        accentColor.opacity(colorScheme == .dark ? 0.25 : 0.08)
                    ]),
                    startPoint: .topLeading,
                    endPoint: .bottomTrailing
                )
                .ignoresSafeArea()
                
                // A thin glass layer to avoid flat grey and provide coherent translucency
                Rectangle()
                    .fill(.ultraThinMaterial)
                    .ignoresSafeArea()
                
                // App content stacked above the glass background
                AppNavigation()
            }
            .onAppear { seedDefaultData() }
            .preferredColorScheme(colorScheme)
            .tint(accentColor)
        }
        .modelContainer(sharedModelContainer)
    }
    
    private func seedDefaultData() {
        let context = sharedModelContainer.mainContext
        
        // Seed default categories if none exist
        let categoryDescriptor = FetchDescriptor<Category>()
        let existingCategories = (try? context.fetch(categoryDescriptor)) ?? []
        
        if existingCategories.isEmpty {
            for (index, cat) in Category.defaultExpenseCategories.enumerated() {
                let category = Category(name: cat.0, icon: cat.1, colorHex: cat.2, type: .expense, isDefault: true, sortOrder: index)
                context.insert(category)
            }
            for (index, cat) in Category.defaultIncomeCategories.enumerated() {
                let category = Category(name: cat.0, icon: cat.1, colorHex: cat.2, type: .income, isDefault: true, sortOrder: index)
                context.insert(category)
            }
        }
        
        // Seed default user settings if none exist
        let settingsDescriptor = FetchDescriptor<UserSettings>()
        let existingSettings = (try? context.fetch(settingsDescriptor)) ?? []
        
        if existingSettings.isEmpty {
            let settings = UserSettings()
            context.insert(settings)
        }
        
        // Inject Dummy Data (only if user hasn't cleared it)
        if !UserDefaults.standard.bool(forKey: "dummyDataCleared") {
            PreviewDataGenerator.seedDummyData(context: context)
        }
        
        try? context.save()
    }
}
