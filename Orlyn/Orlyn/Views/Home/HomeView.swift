import SwiftUI
import SwiftData
import Charts

struct HomeView: View {
    @Environment(\.modelContext) private var modelContext
    @Query private var userSettings: [UserSettings]
    @Query(sort: \Account.createdAt) private var accounts: [Account]
    @Query(sort: \Transaction.date, order: .reverse) private var transactions: [Transaction]
    @Query private var goals: [Goal]
    @Query private var debtEntries: [DebtEntry]
    
    @State private var showingAddExpense = false
    @State private var showingAddIncome = false
    @State private var showingAddTransfer = false
    @State private var showingMenu = false
    
    #if os(macOS)
    private let horizontalPadding: CGFloat = 0
    private let topPadding: CGFloat = 8
    #else
    private let horizontalPadding: CGFloat = 20
    private let topPadding: CGFloat = 16
    #endif
    
    private var userName: String {
        userSettings.first?.name.isEmpty == false ? userSettings.first!.name : "User"
    }
    
    private var netWorth: Double {
        let accountsBalance = accounts.reduce(0) { $0 + $1.balance }
        let unsettledLentOut = debtEntries.filter { $0.type == .lentOut && !$0.isSettled }.reduce(0) { $0 + $1.amount }
        let unsettledBorrowed = debtEntries.filter { $0.type == .borrowed && !$0.isSettled }.reduce(0) { $0 + $1.amount }
        
        return accountsBalance + unsettledLentOut - unsettledBorrowed
    }
    
    private var recentTransactions: [Transaction] {
        Array(transactions.prefix(5))
    }
    
    private var todaySpend: Double {
        let today = Calendar.current.startOfDay(for: Date())
        return transactions
            .filter { $0.type == .expense && $0.date >= today }
            .reduce(0) { $0 + $1.amount }
    }
    
    var body: some View {
        ScrollView(.vertical, showsIndicators: false) {
#if os(macOS)
            macOSLayout
#else
            iOSLayout
#endif
        }
        .background(Color.systemBackground.ignoresSafeArea())
#if os(iOS)
        .navigationBarHidden(true)
#endif
        .onAppear {
            initializeSystemAccounts()
        }
        .sheet(isPresented: $showingAddExpense) {
            TransactionFormSheet(transactionType: .expense)
        }
        .sheet(isPresented: $showingAddIncome) {
            TransactionFormSheet(transactionType: .income)
        }
        .sheet(isPresented: $showingAddTransfer) {
            TransactionFormSheet(transactionType: .transfer)
        }
    }
    
    private var iOSLayout: some View {
        VStack(spacing: 0) {
            headerSection
            balanceCard
            quickLogSection
            accountsSection
            financeHub
            recentSection
            Spacer(minLength: 120)
        }
    }
    
    private var macOSLayout: some View {
        HStack(alignment: .top, spacing: 28) {
            // Left Column (Hero stats and ledger)
            VStack(alignment: .leading, spacing: 24) {
                headerSection
                balanceCard
                quickLogSection
                recentSection
            }
            .frame(maxWidth: .infinity, alignment: .topLeading)
            
            // Right Column (Accounts and tools)
            VStack(alignment: .leading, spacing: 24) {
                accountsSection
                financeHub
            }
            .frame(width: 320, alignment: .topLeading)
            .padding(.top, 10)
        }
        .padding(.horizontal, 28)
        .padding(.vertical, 24)
    }
    
    private func initializeSystemAccounts() {
        if let oldAcc = accounts.first(where: { $0.name == "SAVINGS🗳️" || $0.name == "Savings" }) {
            oldAcc.name = "Goal savings"
        } else if !accounts.contains(where: { $0.name == "Goal savings" && $0.isHidden }) {
            let savingsAcc = Account(
                name: "Goal savings",
                type: .custom,
                initialBalance: 0,
                currencyCode: "INR",
                icon: "archivebox.fill",
                colorHex: "#34C759"
            )
            savingsAcc.isHidden = true
            modelContext.insert(savingsAcc)
        }
    }
    
    // MARK: - Header (Threads-style: clean, left-aligned, minimal)
    
    private var headerSection: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(alignment: .center) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("\(currentGreeting()),")
                        .font(.subheadline)
                        .foregroundStyle(.secondary)
                        .fontWeight(.medium)
                    
                    Text("\(userName) 👋")
                        .font(.system(size: 28, weight: .bold, design: .default))
                        .foregroundStyle(.primary)
                }
                
                Spacer()
                
                // Profile Settings Button
                Button {
                    showingMenu = true
                } label: {
                    if let avatar = userSettings.first?.avatarAsset {
                        Image(avatar)
                            .resizable()
                            .scaledToFill()
                            .frame(width: 40, height: 40)
                            .clipShape(Circle())
                            .background(Circle().fill(Color.secondary.opacity(0.1)))
                    } else {
                        Image(systemName: "person.circle.fill")
                            .font(.system(size: 26, weight: .light))
                            .foregroundStyle(.primary.opacity(0.8))
                            .frame(width: 40, height: 40)
                            .background(
                                Circle()
                                    .fill(Color.primary.opacity(0.06))
                            )
                    }
                }
                .buttonStyle(.plain)
            }
        }
        .sheet(isPresented: $showingMenu) {
            MenuView()
        }
        .padding(.horizontal, horizontalPadding)
        .padding(.top, topPadding)
        .padding(.bottom, 0)
    }
    
    // MARK: - Balance Card (Hero — large, clean, minimal)
    
    private var balanceCard: some View {
        VStack(spacing: 12) {
            // Balance
            VStack(spacing: 6) {
                Text("NET WORTH")
                    .font(.system(size: 11, weight: .semibold, design: .default))
                    .foregroundStyle(.secondary)
                    .tracking(1.5)
                
                Text(Formatters.formatCurrency(netWorth))
                    .font(.system(size: 40, weight: .bold, design: .rounded))
                    .foregroundStyle(.primary)
                    .contentTransition(.numericText())
            }
            
            // Mini sparkline
            miniChart
        }
        .padding(.vertical, 20)
        .padding(.horizontal, 22)
        .frame(maxWidth: .infinity)
        .frostedGlass(cornerRadius: 24)
        .padding(.horizontal, horizontalPadding)
        .padding(.top, 4)
    }
    
    // (Removed todayStat helper)
    
    private var miniChart: some View {
        let data = historicalNetWorthData()
        return Chart {
            ForEach(data, id: \.0) { item in
                AreaMark(x: .value("D", item.0), y: .value("V", item.1))
                    .interpolationMethod(.catmullRom)
                    .foregroundStyle(
                        LinearGradient(
                            colors: [Color.green.opacity(0.7), Color.green.opacity(0.1)],
                            startPoint: .top, endPoint: .bottom
                        )
                    )
                LineMark(x: .value("D", item.0), y: .value("V", item.1))
                    .interpolationMethod(.catmullRom)
                    .foregroundStyle(
                        LinearGradient(
                            colors: [Color.white.opacity(0.9), Color.green, Color.green.opacity(0.5)],
                            startPoint: .topLeading, endPoint: .bottomTrailing
                        )
                    )
                    .lineStyle(StrokeStyle(lineWidth: 3.5, lineCap: .round, lineJoin: .round))
                    .shadow(color: Color.black.opacity(0.2), radius: 2, x: 0, y: 2)
            }
        }
        .chartXAxis(.hidden)
        .chartYAxis(.hidden)
        .chartYScale(domain: .automatic(includesZero: false))
        .frame(height: 60)
        .padding(.horizontal, -8)
        .shadow(color: Color.green.opacity(0.3), radius: 8, y: 4)
    }
    
    private func historicalNetWorthData() -> [(Date, Double)] {
        let cal = Calendar.current
        let today = cal.startOfDay(for: Date())
        var data: [(Date, Double)] = []
        var currentNW = netWorth
        
        for i in 0..<7 {
            let date = cal.date(byAdding: .day, value: -i, to: today) ?? today
            data.append((date, currentNW))
            
            // Revert today's net change to find yesterday's closing net worth
            let txnsForDay = transactions.filter { cal.isDate($0.date, inSameDayAs: date) }
            let netChange = txnsForDay.reduce(0) { total, txn in
                // If it's a transfer, or it's linked to debt (borrowing/lending), it does NOT change net worth.
                if txn.type == .transfer || txn.isDebtLinked { return total }
                return txn.type == .income ? total + txn.amount : total - txn.amount
            }
            currentNW -= netChange
        }
        return data.reversed()
    }
    
    private var quickLogSection: some View {
        VStack(alignment: .leading, spacing: 10) {
            sectionHeader(title: "Quick Log")
            
            HStack(spacing: 12) {
                QuickActionPill(icon: "arrow.up.right", label: "Expense", isAccent: true) {
                    showingAddExpense = true
                }
                QuickActionPill(icon: "arrow.down.left", label: "Income", isAccent: false) {
                    showingAddIncome = true
                }
                QuickActionPill(icon: "arrow.left.arrow.right", label: "Transfer", isAccent: false) {
                    showingAddTransfer = true
                }
            }
            .padding(.horizontal, horizontalPadding == 0 ? 0 : 22)
        }
        .padding(.top, 16)
    }
    
    // MARK: - My Accounts (Always visible)
    
    private var accountsSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                sectionHeader(title: "My Accounts")
                Spacer()
                NavigationLink { AccountManagementView() } label: {
                    Text("Manage")
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(.secondary)
                }
            }
            .padding(.trailing, horizontalPadding)
            
#if os(macOS)
            VStack(spacing: 12) {
                ForEach(accounts.filter { !$0.isArchived && !$0.isHidden }) { account in
                    MacAccountRow(account: account)
                }
            }
#else
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 14) {
                    ForEach(accounts.filter { !$0.isArchived && !$0.isHidden }) { account in
                        MinimalAccountCard(account: account)
                    }
                }
                .padding(.horizontal, 22)
            }
#endif
        }
        .padding(.top, 16)
    }
    
    // Removed Add Account Card
    
    // MARK: - Finance Hub (Horizontal scroll)
    
    private var financeHub: some View {
        VStack(alignment: .leading, spacing: 12) {
            sectionHeader(title: "Finance Hub")
            
#if os(macOS)
            VStack(spacing: 12) {
                MacHubRow(title: "Renewals", icon: "arrow.triangle.2.circlepath", color: .purple, destination: RenewalsView())
                MacHubRow(title: "Goals", icon: "target", color: .green, destination: GoalsView())
                MacHubRow(title: "Balance Sheet", icon: "doc.text", color: .orange, destination: BalanceSheetView())
            }
#else
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 14) {
                    FinanceHubCard(title: "Renewals", icon: "arrow.triangle.2.circlepath", color: .purple, destination: RenewalsView())
                    FinanceHubCard(title: "Goals", icon: "target", color: .green, destination: GoalsView())
                    FinanceHubCard(title: "Balance Sheet", icon: "doc.text", color: .orange, destination: BalanceSheetView())
                }
                .padding(.horizontal, 22)
            }
#endif
        }
        .padding(.top, 16)
    }
    
    // MARK: - Recent Section
    
    private var recentSection: some View {
        VStack(alignment: .leading, spacing: 12) {
            HStack {
                sectionHeader(title: "Recent")
                Spacer()
                NavigationLink { ActivityView() } label: {
                    Text("See all")
                        .font(.system(size: 14, weight: .medium))
                        .foregroundStyle(.secondary)
                }
            }
            .padding(.trailing, horizontalPadding)
            
            if recentTransactions.isEmpty {
                emptyRecentState
            } else {
                VStack(spacing: 12) {
                    ForEach(recentTransactions) { txn in
                        TransactionRow(transaction: txn)
                    }
                }
                .padding(.horizontal, horizontalPadding)
            }
        }
        .padding(.top, 16)
    }
    
    private var emptyRecentState: some View {
        VStack(spacing: 10) {
            Image(systemName: "tray")
                .font(.system(size: 28, weight: .light))
                .foregroundStyle(.secondary.opacity(0.5))
            Text("No transactions yet")
                .font(.system(size: 14, weight: .medium))
                .foregroundStyle(.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 40)
    }
    
    // MARK: - Helpers
    
    private func sectionHeader(title: String) -> some View {
        Text(title)
            .font(.system(size: 17, weight: .bold, design: .rounded))
            .foregroundStyle(.primary.opacity(0.9))
            .padding(.leading, horizontalPadding == 0 ? 0 : 22)
    }
}

// MARK: - Quick Action Pill

struct QuickActionPill: View {
    let icon: String
    let label: String
    let isAccent: Bool
    let action: () -> Void
    @Environment(\.colorScheme) private var colorScheme
    
    var body: some View {
        Button(action: action) {
            HStack(spacing: 6) {
                Image(systemName: icon)
                    .font(.system(size: 13, weight: .semibold))
                Text(label)
                    .font(.system(size: 13, weight: .semibold))
            }
            .foregroundStyle(isAccent ? .white : .primary)
            .padding(.horizontal, 16)
            .padding(.vertical, 10)
            .background(
                Capsule()
                    .fill(isAccent ? AnyShapeStyle(.tint) : AnyShapeStyle(Color.primary.opacity(0.1)))
            )
        }
        .buttonStyle(.plain)
    }
}
// MARK: - Finance Hub Card

struct FinanceHubCard<Destination: View>: View {
    let title: String
    let icon: String
    let color: Color
    let destination: Destination
    
    var body: some View {
        NavigationLink(destination: destination) {
            VStack(alignment: .leading, spacing: 12) {
                GlassIconBadge(icon: icon, color: color, size: 32)
                
                Text(title)
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(.primary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }
            .padding(14)
            .frame(width: 118, alignment: .leading)
            .frostedGlass(cornerRadius: 16)
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Minimal Account Card

struct MinimalAccountCard: View {
    let account: Account
    
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            let color = Color(hex: account.colorHex)
            
            GlassIconBadge(icon: account.icon, color: color, size: 32)
            
            VStack(alignment: .leading, spacing: 2) {
                Text(account.name)
                    .font(.system(size: 12, weight: .medium))
                    .foregroundStyle(.secondary)
                    .lineLimit(1)
                
                Text(Formatters.formatCurrency(account.balance, code: account.currencyCode))
                    .font(.system(size: 15, weight: .bold, design: .rounded))
                    .foregroundStyle(.primary)
                    .lineLimit(1)
                    .minimumScaleFactor(0.8)
            }
        }
        .padding(14)
        .frame(width: 118, alignment: .leading)
        .frostedGlass(cornerRadius: 16)
    }
}

// MARK: - Intelligence Sheet

struct IntelligenceSheet: View {
    let transactions: [Transaction]
    let accounts: [Account]
    let goals: [Goal]
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    Image(systemName: "sparkles")
                        .font(.system(size: 40, weight: .light))
                        .foregroundStyle(.primary.opacity(0.3))
                        .padding(.top, 20)
                    Text("Orlyn Intelligence")
                        .font(.system(size: 22, weight: .bold))
                    
                    insightsList
                }
                .padding()
            }
            .navigationTitle("Insights")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .presentationDetents([.medium, .large])
        }
    }
    
    private var insightsList: some View {
        let insights = OrlynIntelligence.generateInsights(
            transactions: transactions, accounts: accounts, goals: goals
        )
        return ForEach(insights) { insight in
            InsightRow(insight: insight)
        }
    }
}

struct InsightRow: View {
    let insight: OrlynIntelligence.Insight
    
    var body: some View {
        HStack(alignment: .top, spacing: 14) {
            GlassIconBadge(icon: insight.icon, color: insight.type.color, size: 32)
            
            VStack(alignment: .leading, spacing: 4) {
                Text(insight.title)
                    .font(.system(size: 15, weight: .semibold))
                Text(insight.description)
                    .font(.system(size: 13)).foregroundColor(.secondary)
            }
            Spacer()
        }
        .padding(16)
        .tintedGlass(insight.type.color, cornerRadius: 16)
    }
}

// MARK: - macOS Specific Rows

struct MacAccountRow: View {
    let account: Account
    
    var body: some View {
        HStack(spacing: 12) {
            let color = Color(hex: account.colorHex)
            GlassIconBadge(icon: account.icon, color: color, size: 36)
            
            VStack(alignment: .leading, spacing: 2) {
                Text(account.name)
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(.primary)
                Text(account.type.rawValue)
                    .font(.system(size: 11))
                    .foregroundStyle(.secondary)
            }
            
            Spacer()
            
            Text(Formatters.formatCurrency(account.balance, code: account.currencyCode))
                .font(.system(size: 14, weight: .bold, design: .rounded))
                .foregroundStyle(.primary)
        }
        .padding(.horizontal, 14)
        .padding(.vertical, 12)
        .frostedGlass(cornerRadius: 16)
    }
}

struct MacHubRow<Destination: View>: View {
    let title: String
    let icon: String
    let color: Color
    let destination: Destination
    
    var body: some View {
        NavigationLink(destination: destination) {
            HStack(spacing: 12) {
                GlassIconBadge(icon: icon, color: color, size: 36)
                
                Text(title)
                    .font(.system(size: 13, weight: .semibold, design: .rounded))
                    .foregroundStyle(.primary)
                
                Spacer()
                
                Image(systemName: "chevron.right")
                    .font(.system(size: 11, weight: .bold))
                    .foregroundStyle(.secondary.opacity(0.5))
            }
            .padding(.horizontal, 14)
            .padding(.vertical, 12)
            .frostedGlass(cornerRadius: 16)
        }
        .buttonStyle(.plain)
    }
}

