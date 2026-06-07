import SwiftUI
import SwiftData

// MARK: - Tab Identifier

enum TabIdentifier: String, CaseIterable, Identifiable {
    case home
    case activity
    case analytics
    case renewals
    case balanceSheet
    case goals
    case shared
    case intelligence

    var id: String { rawValue }

    var icon: String {
        switch self {
        case .home:         return "pentagon"
        case .activity:     return "tray"
        case .analytics:    return "chart.bar.xaxis"
        case .renewals:     return "arrow.triangle.2.circlepath"
        case .balanceSheet: return "doc.text"
        case .goals:        return "trophy"
        case .shared:       return "person.2"
        case .intelligence: return "sparkles"
        }
    }
    
    var selectedIcon: String {
        switch self {
        case .home:         return "pentagon.fill"
        case .activity:     return "tray.fill"
        case .analytics:    return "chart.bar.fill"
        case .renewals:     return "arrow.triangle.2.circlepath"
        case .balanceSheet: return "doc.text.fill"
        case .goals:        return "trophy.fill"
        case .shared:       return "person.2.fill"
        case .intelligence: return "sparkles"
        }
    }

    var displayName: String {
        switch self {
        case .home:         return "Home"
        case .activity:     return "Activity"
        case .analytics:    return "Analytics"
        case .renewals:     return "Renewals"
        case .balanceSheet: return "Balance Sheet"
        case .goals:        return "Goals"
        case .shared:       return "Shared"
        case .intelligence: return "Intelligence"
        }
    }
}

// MARK: - App Navigation

struct AppNavigation: View {
    @Query private var accounts: [Account]
    @Query(sort: \Transaction.date, order: .reverse) private var transactions: [Transaction]
    @Query private var goals: [Goal]
    
    @State private var selectedTab: TabIdentifier = .home
    @State private var showingIntelligence = false
    @State private var previousTab: TabIdentifier = .home
    
    @State private var showingTransactionChoice = false
    @State private var showingAddExpense = false
    @State private var showingAddIncome = false
    @State private var showingAddTransfer = false

    var body: some View {
        #if os(macOS)
        macOSNavigation
        #else
        iOSNavigation
        #endif
    }

    // MARK: - macOS

    #if os(macOS)
    private var macOSNavigation: some View {
        NavigationSplitView {
            List(TabIdentifier.allCases, selection: $selectedTab) { tab in
                Label(tab.displayName, systemImage: tab.selectedIcon)
                    .tag(tab)
            }
            .navigationTitle("Orlyn")
            .listStyle(.sidebar)
        } detail: {
            destinationView(for: selectedTab)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
        }
        .confirmationDialog("What would you like to log?", isPresented: $showingTransactionChoice, titleVisibility: .visible) {
            Button("Expense") { showingAddExpense = true }
            Button("Income") { showingAddIncome = true }
            Button("Transfer") { showingAddTransfer = true }
            Button("Cancel", role: .cancel) { }
        }
        .sheet(isPresented: $showingAddExpense) { TransactionFormSheet(transactionType: .expense) }
        .sheet(isPresented: $showingAddIncome) { TransactionFormSheet(transactionType: .income) }
        .sheet(isPresented: $showingAddTransfer) { TransactionFormSheet(transactionType: .transfer) }
        .onOpenURL { url in
            handleDeepLink(url)
        }
    }
    #endif

    // MARK: - iOS (Threads-style)

    #if os(iOS)
    private var iOSNavigation: some View {
        TabView(selection: $selectedTab) {
            let tabs: [TabIdentifier] = [.home, .activity, .analytics, .shared, .intelligence]
            ForEach(tabs, id: \.rawValue) { tab in
                NavigationStack {
                    destinationView(for: tab)
                }
                .tabItem {
                    Image(systemName: selectedTab == tab ? tab.selectedIcon : tab.icon)
                    Text(tab.displayName)
                }
                .tag(tab)
            }
        }
        .onChange(of: selectedTab) { old, new in
            if old != new {
                HapticManager.selection()
            }
            previousTab = old
            if new == .intelligence {
                showingIntelligence = true
                selectedTab = old
            }
        }
        .confirmationDialog("What would you like to log?", isPresented: $showingTransactionChoice, titleVisibility: .visible) {
            Button("Expense") { showingAddExpense = true }
            Button("Income") { showingAddIncome = true }
            Button("Transfer") { showingAddTransfer = true }
            Button("Cancel", role: .cancel) { }
        }
        .sheet(isPresented: $showingAddExpense) { TransactionFormSheet(transactionType: .expense) }
        .sheet(isPresented: $showingAddIncome) { TransactionFormSheet(transactionType: .income) }
        .sheet(isPresented: $showingAddTransfer) { TransactionFormSheet(transactionType: .transfer) }
        .sheet(isPresented: $showingIntelligence) {
            IntelligenceSheet(transactions: transactions, accounts: accounts, goals: goals)
        }
        .onOpenURL { url in
            handleDeepLink(url)
        }
    }
    #endif

    // MARK: - Destination Router

    @ViewBuilder
    private func destinationView(for tab: TabIdentifier) -> some View {
        switch tab {
        case .home:
            HomeView()
        case .activity:
            ActivityView()
        case .analytics:
            AnalyticsView()
        case .renewals:
            RenewalsView()
        case .balanceSheet:
            BalanceSheetView()
        case .goals:
            GoalsView()
        case .shared:
            SharedView()
        case .intelligence:
            IntelligenceSheet(transactions: transactions, accounts: accounts, goals: goals)
        }
    }
    
    private func handleDeepLink(_ url: URL) {
        guard url.scheme == "orlyn" else { return }
        if url.host == "add-transaction" {
            let components = URLComponents(url: url, resolvingAgainstBaseURL: false)
            let typeQuery = components?.queryItems?.first(where: { $0.name == "type" })?.value
            
            // Dismiss previous sheets first
            showingAddExpense = false
            showingAddIncome = false
            showingAddTransfer = false
            showingIntelligence = false
            showingTransactionChoice = false
            
            // Small delay to let animations complete if needed
            DispatchQueue.main.asyncAfter(deadline: .now() + 0.1) {
                switch typeQuery {
                case "expense":
                    showingAddExpense = true
                case "income":
                    showingAddIncome = true
                case "transfer":
                    showingAddTransfer = true
                default:
                    showingTransactionChoice = true
                }
            }
        }
    }
}

// MARK: - Preview

#Preview {
    AppNavigation()
        .modelContainer(for: [
            Account.self,
            Transaction.self,
            Category.self,
            Subscription.self,
            DebtEntry.self,
            Goal.self,
            SplitGroup.self,
            SplitParticipant.self,
            UserSettings.self
        ], inMemory: true)
}

