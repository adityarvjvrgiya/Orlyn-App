import WidgetKit
import SwiftUI

// MARK: - Spending Widget (Small + Medium)

struct SpendingProvider: TimelineProvider {
    func placeholder(in context: Context) -> SpendingEntry {
        SpendingEntry(date: Date(), snapshot: .sample)
    }
    
    func getSnapshot(in context: Context, completion: @escaping (SpendingEntry) -> Void) {
        let snapshot = WidgetSnapshot.load() ?? .sample
        completion(SpendingEntry(date: Date(), snapshot: snapshot))
    }
    
    func getTimeline(in context: Context, completion: @escaping (Timeline<SpendingEntry>) -> Void) {
        let snapshot = WidgetSnapshot.load() ?? .sample
        let entry = SpendingEntry(date: Date(), snapshot: snapshot)
        let nextUpdate = Calendar.current.date(byAdding: .minute, value: 30, to: Date())!
        completion(Timeline(entries: [entry], policy: .after(nextUpdate)))
    }
}

struct SpendingEntry: TimelineEntry {
    let date: Date
    let snapshot: WidgetSnapshot
}

struct SpendingWidgetView: View {
    var entry: SpendingEntry
    @Environment(\.widgetFamily) var family
    
    var body: some View {
        switch family {
        case .systemSmall:
            smallView
        case .systemMedium:
            mediumView
#if os(iOS)
        case .accessoryRectangular:
            accessoryRectangularView
        case .accessoryInline:
            accessoryInlineView
#endif
        default:
            smallView
        }
    }
    
    // MARK: - Small: Today's Spending
    private var smallView: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                Image(systemName: "flame.fill")
                    .font(.system(size: 13, weight: .semibold))
                    .foregroundStyle(.orange)
                Text("Today")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.secondary)
            }
            
            Spacer()
            
            Text(formatINR(entry.snapshot.todaySpending))
                .font(.system(size: 28, weight: .bold, design: .rounded))
                .foregroundStyle(.primary)
                .minimumScaleFactor(0.6)
                .lineLimit(1)
            
            Text("spent today")
                .font(.system(size: 11, weight: .medium))
                .foregroundStyle(.secondary)
            
            // Mini bar showing today vs month
            GeometryReader { geo in
                let ratio = min(entry.snapshot.todaySpending / max(entry.snapshot.monthSpending, 1), 1.0)
                ZStack(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 2.5)
                        .fill(.orange.opacity(0.15))
                    
                    RoundedRectangle(cornerRadius: 2.5)
                        .fill(.orange)
                        .frame(width: geo.size.width * ratio)
                }
            }
            .frame(height: 5)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(2)
    }
    
    // MARK: - Medium: Recent Transactions
    private var mediumView: some View {
        HStack(spacing: 16) {
            // Left: Summary
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 6) {
                    Image(systemName: "flame.fill")
                        .font(.system(size: 13, weight: .semibold))
                        .foregroundStyle(.orange)
                    Text("Spending")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(.secondary)
                }
                
                Spacer()
                
                VStack(alignment: .leading, spacing: 2) {
                    Text("Today")
                        .font(.system(size: 10, weight: .medium))
                        .foregroundStyle(.secondary)
                    Text(formatINR(entry.snapshot.todaySpending))
                        .font(.system(size: 22, weight: .bold, design: .rounded))
                        .minimumScaleFactor(0.6)
                        .lineLimit(1)
                }
                
                HStack(spacing: 4) {
                    Text("This month:")
                        .font(.system(size: 10, weight: .medium))
                        .foregroundStyle(.secondary)
                    Text(formatINRCompact(entry.snapshot.monthSpending))
                        .font(.system(size: 10, weight: .bold, design: .rounded))
                        .foregroundStyle(.orange)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            
            // Divider
            RoundedRectangle(cornerRadius: 1)
                .fill(.quaternary)
                .frame(width: 1)
                .padding(.vertical, 4)
            
            // Right: Recent
            VStack(alignment: .leading, spacing: 6) {
                Text("Recent")
                    .font(.system(size: 10, weight: .semibold))
                    .foregroundStyle(.secondary)
                    .textCase(.uppercase)
                
                ForEach(Array(entry.snapshot.recentTransactions.prefix(3).enumerated()), id: \.offset) { _, tx in
                    HStack(spacing: 8) {
                        Image(systemName: tx.categoryIcon)
                            .font(.system(size: 10))
                            .foregroundStyle(tx.type == "Income" ? .green : .red)
                            .frame(width: 16)
                        
                        Text(tx.title)
                            .font(.system(size: 12, weight: .medium))
                            .lineLimit(1)
                        
                        Spacer()
                        
                        Text("\(tx.type == "Income" ? "+" : "-")\(formatINRCompact(tx.amount))")
                            .font(.system(size: 11, weight: .semibold, design: .rounded))
                            .foregroundStyle(tx.type == "Income" ? .green : .red)
                    }
                }
                
                Spacer(minLength: 0)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(2)
    }
    
    // MARK: - Helpers
    private func formatINR(_ value: Double) -> String {
        let formatter = NumberFormatter()
        formatter.numberStyle = .currency
        formatter.currencyCode = "INR"
        formatter.currencySymbol = "₹"
        formatter.maximumFractionDigits = 0
        return formatter.string(from: NSNumber(value: value)) ?? "₹0"
    }
    
    private func formatINRCompact(_ value: Double) -> String {
        if abs(value) >= 10_000_000 {
            return String(format: "₹%.1fCr", value / 10_000_000)
        } else if abs(value) >= 100_000 {
            return String(format: "₹%.1fL", value / 100_000)
        } else if abs(value) >= 1_000 {
            return String(format: "₹%.1fK", value / 1_000)
        }
        return String(format: "₹%.0f", value)
    }
    
    // MARK: - Lock Screen Views
    private var accessoryRectangularView: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 4) {
                Image(systemName: "flame.fill")
                Text("Spending")
                    .font(.system(size: 10, weight: .bold))
            }
            Text("Today: \(formatINR(entry.snapshot.todaySpending))")
                .font(.system(size: 11, weight: .semibold, design: .rounded))
            Text("Month: \(formatINRCompact(entry.snapshot.monthSpending))")
                .font(.system(size: 9))
                .foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
    
    private var accessoryInlineView: some View {
        Text("Spent today: \(formatINRCompact(entry.snapshot.todaySpending))")
    }
}

struct SpendingWidget: Widget {
    let kind = "SpendingWidget"
    
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: SpendingProvider()) { entry in
            SpendingWidgetView(entry: entry)
                .containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("Spending")
        .description("See today's spending and recent transactions.")
#if os(iOS)
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryInline])
#else
        .supportedFamilies([.systemSmall, .systemMedium])
#endif
    }
}

#Preview(as: .systemSmall) {
    SpendingWidget()
} timeline: {
    SpendingEntry(date: .now, snapshot: .sample)
}

#Preview(as: .systemMedium) {
    SpendingWidget()
} timeline: {
    SpendingEntry(date: .now, snapshot: .sample)
}
