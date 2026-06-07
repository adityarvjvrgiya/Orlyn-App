import SwiftUI
import SwiftData
import Charts

struct AnalyticsView: View {
    @Query(sort: \Transaction.date, order: .reverse) private var transactions: [Transaction]
    
    @State private var timeRange: TimeRange = .month
    @State private var breakdownStyle: BreakdownStyle = .donut
    @State private var selectedCategoryForGraph: String? = nil
    
    enum TimeRange: String, CaseIterable {
        case today = "Today", week = "Week", month = "Month", quarter = "3M", half = "6M", year = "Year"
        var days: Int {
            switch self {
            case .today: return 0
            case .week: return 7
            case .month: return 30
            case .quarter: return 90
            case .half: return 180
            case .year: return 365
            }
        }
    }
    
    enum BreakdownStyle: String, CaseIterable {
        case graph = "Graph", donut = "Donut", list = "List"
    }
    
    private var filteredTransactions: [Transaction] {
        if timeRange == .today {
            let startOfToday = Calendar.current.startOfDay(for: Date())
            return transactions.filter { $0.date >= startOfToday }
        }
        let cutoff = Calendar.current.date(byAdding: .day, value: -timeRange.days, to: Date()) ?? Date()
        return transactions.filter { $0.date >= cutoff }
    }
    
    private var expenses: [Transaction] { filteredTransactions.filter { $0.type == .expense && !$0.isDebtLinked } }
    private var income: [Transaction] { filteredTransactions.filter { $0.type == .income && !$0.isDebtLinked } }
    private var totalExpenses: Double { expenses.reduce(0) { $0 + $1.amount } }
    private var totalIncome: Double { income.reduce(0) { $0 + $1.amount } }
    private var savingsRate: Double { totalIncome > 0 ? ((totalIncome - totalExpenses) / totalIncome) * 100 : 0 }
    
    private var expenseByCategory: [(String, Double, String)] {
        let grouped = Dictionary(grouping: expenses) { $0.category?.name ?? "Other" }
        return grouped.map { name, txns in
            let color = txns.first?.category?.colorHex ?? "#8E8E93"
            let total = txns.reduce(0) { $0 + $1.amount }
            return (name, total, color)
        }.sorted { $0.1 > $1.1 }
    }
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 24) {
                    timeRangePicker
                    summaryCards
                    topBurnSection
                    expenseBreakdownSection
                    Spacer(minLength: 100)
                }
                .padding(.top)
            }
            .navigationTitle("Analytics")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
        }
    }
    
    // MARK: - Time Range
    
    private var timeRangePicker: some View {
        Picker("Range", selection: $timeRange) {
            ForEach(TimeRange.allCases, id: \.self) { range in
                Text(range.rawValue).tag(range)
            }
        }
        .pickerStyle(.segmented)
        .padding(.horizontal)
    }
    
    // MARK: - Summary Cards
    
    private var summaryCards: some View {
        HStack(spacing: 12) {
            AnalyticsStatCard(title: "Expenses", value: Formatters.formatCurrency(totalExpenses), color: .red)
            AnalyticsStatCard(title: "Income", value: Formatters.formatCurrency(totalIncome), color: .green)
            AnalyticsStatCard(title: "Savings", value: "\(Int(savingsRate))%", color: savingsRate >= 20 ? .green : .orange)
        }
        .padding(.horizontal)
    }
    
    // MARK: - Expense Breakdown
    
    @ViewBuilder
    private var expenseBreakdownSection: some View {
        if !expenseByCategory.isEmpty {
            VStack(alignment: .leading, spacing: 16) {
                Text("Expense Breakdown")
                    .font(.title3).fontWeight(.bold).padding(.horizontal)
                
                Picker("Style", selection: $breakdownStyle) {
                    ForEach(BreakdownStyle.allCases, id: \.self) { style in
                        Text(style.rawValue).tag(style)
                    }
                }
                .pickerStyle(.segmented)
                .padding(.horizontal)
                
                switch breakdownStyle {
                case .graph:
                    expenseBarChart
                case .donut:
                    expensePieChart
                case .list:
                    legendList
                }
            }
            .padding(.vertical)
            .frostedGlass(cornerRadius: 16)
            .padding(.horizontal)
        }
    }
    
    private var expenseBarChart: some View {
        let maxExpense = expenseByCategory.map { $0.1 }.max() ?? 1
        let minVisual = maxExpense * 0.05
        
        return Chart(expenseByCategory, id: \.0) { item in
            BarMark(
                x: .value("Category", item.0),
                y: .value("Amount", max(item.1, minVisual))
            )
            .foregroundStyle(.clear) // Hide default bar fill to draw a custom 3D pill
            .annotation(position: .overlay, alignment: .center) {
                Capsule() // Fully rounded pill shape
                    .fill(
                        LinearGradient(
                            colors: [
                                Color.white.opacity(0.7), // Glossy highlight
                                Color(hex: item.2).opacity(0.4), // Transparent tinted glass
                                Color.black.opacity(0.15) // Depth shading
                            ],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        )
                    )
                    .overlay(
                        Capsule()
                            .stroke(
                                LinearGradient(
                                    colors: [.white.opacity(0.9), .white.opacity(0.1), Color(hex: item.2).opacity(0.6)],
                                    startPoint: .topLeading,
                                    endPoint: .bottomTrailing
                                ),
                                lineWidth: 2
                            )
                    )
                    .shadow(color: Color(hex: item.2).opacity(0.4), radius: 3, x: 2, y: 2)
            }
            .annotation(position: .top, alignment: .center) {
                if selectedCategoryForGraph == item.0 {
                    Text(Formatters.formatCurrency(item.1))
                        .font(.caption2.weight(.bold))
                        .foregroundColor(.primary)
                        .padding(.horizontal, 8)
                        .padding(.vertical, 5)
                        .background(
                            Capsule()
                                .fill(Color.systemBackground)
                                .shadow(color: Color.black.opacity(0.12), radius: 8, y: 4)
                        )
                        .overlay(
                            Capsule()
                                .stroke(Color.primary.opacity(0.1), lineWidth: 0.5)
                        )
                        .padding(.bottom, 2)
                }
            }
        }
        .chartXSelection(value: $selectedCategoryForGraph)
        .chartXAxis {
            AxisMarks(position: .bottom) { _ in
                AxisValueLabel()
            }
        }
        .chartYAxis(.hidden)
        .frame(height: 200)
        .padding(.horizontal)
    }
    
    private var expensePieChart: some View {
        ZStack {
            if expenseByCategory.isEmpty {
                Text("No Data").foregroundColor(.secondary)
            } else {
                let ringsData = Array(expenseByCategory.prefix(5).enumerated())
                ForEach(ringsData, id: \.element.0) { item in
                    let index = item.offset
                    let progress = totalExpenses > 0 ? (item.element.1 / totalExpenses) : 0
                    let ringPadding = CGFloat(index) * 26.0
                    let color = Color(hex: item.element.2)
                    
                    // Track cavity
                    Circle()
                        .stroke(
                            LinearGradient(colors: [.black.opacity(0.3), .white.opacity(0.1)], startPoint: .topLeading, endPoint: .bottomTrailing),
                            lineWidth: 18
                        )
                        .shadow(color: .black.opacity(0.2), radius: 2, x: 1, y: 1)
                        .padding(ringPadding)
                    
                    // 3D Liquid glass progress
                    Circle()
                        .trim(from: 0, to: progress)
                        .stroke(
                            LinearGradient(
                                colors: [Color.white.opacity(0.6), color.opacity(0.9), color.opacity(0.4)],
                                startPoint: .topLeading, endPoint: .bottomTrailing
                            ),
                            style: StrokeStyle(lineWidth: 18, lineCap: .round)
                        )
                        .rotationEffect(.degrees(-90))
                        .shadow(color: color.opacity(0.6), radius: 4, x: 2, y: 2)
                        .padding(ringPadding)
                        
                    // Intense glossy highlight
                    Circle()
                        .trim(from: 0, to: progress)
                        .stroke(
                            LinearGradient(
                                colors: [Color.white.opacity(0.9), .clear],
                                startPoint: .topLeading, endPoint: .bottomTrailing
                            ),
                            style: StrokeStyle(lineWidth: 4, lineCap: .round)
                        )
                        .rotationEffect(.degrees(-90))
                        .padding(ringPadding)
                }
            }
        }
        .frame(height: 240)
        .padding(.horizontal, 40)
        .padding(.vertical)
    }
    
    private var legendList: some View {
        ForEach(expenseByCategory, id: \.0) { item in
            AnalyticsLegendRow(name: item.0, amount: item.1, colorHex: item.2)
        }
    }
    
    // MARK: - Top Burn
    
    @ViewBuilder
    private var topBurnSection: some View {
        if !expenseByCategory.isEmpty {
            VStack(alignment: .leading, spacing: 12) {
                Text("Top Burn 🔥")
                    .font(.title3).fontWeight(.bold).padding(.horizontal)
                
                ForEach(Array(expenseByCategory.prefix(3).enumerated()), id: \.1.0) { index, item in
                    TopBurnRow(rank: index + 1, name: item.0, amount: item.1, colorHex: item.2)
                }
            }
            .padding(.vertical)
            .frostedGlass(cornerRadius: 16)
            .padding(.horizontal)
        }
    }
}

// MARK: - Extracted Sub-Views

struct AnalyticsStatCard: View {
    let title: String
    let value: String
    let color: Color
    
    var body: some View {
        VStack(spacing: 6) {
            Text(title).font(.caption).foregroundColor(.secondary)
            Text(value).font(.subheadline).fontWeight(.bold).foregroundColor(color)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 14)
        .frostedGlass(cornerRadius: 16)
    }
}

struct AnalyticsLegendRow: View {
    let name: String
    let amount: Double
    let colorHex: String
    
    var body: some View {
        HStack(spacing: 10) {
            Circle().fill(Color(hex: colorHex)).frame(width: 10, height: 10)
            Text(name).font(.subheadline)
            Spacer()
            Text(Formatters.formatCurrency(amount))
                .font(.subheadline).fontWeight(.medium)
        }
        .padding(.horizontal)
    }
}

struct TopBurnRow: View {
    let rank: Int
    let name: String
    let amount: Double
    let colorHex: String
    
    var body: some View {
        HStack(spacing: 12) {
            Text("#\(rank)")
                .font(.caption).fontWeight(.bold)
                .foregroundColor(.secondary).frame(width: 24)
            Circle().fill(Color(hex: colorHex)).frame(width: 8, height: 8)
            Text(name).font(.subheadline).fontWeight(.medium)
            Spacer()
            Text(Formatters.formatCurrency(amount))
                .font(.subheadline).fontWeight(.bold)
        }
        .padding(.horizontal)
    }
}
