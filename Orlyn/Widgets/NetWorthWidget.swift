import WidgetKit
import SwiftUI

// MARK: - Net Worth Widget (Small)

struct NetWorthProvider: TimelineProvider {
    func placeholder(in context: Context) -> NetWorthEntry {
        NetWorthEntry(date: Date(), snapshot: .sample)
    }
    
    func getSnapshot(in context: Context, completion: @escaping (NetWorthEntry) -> Void) {
        let snapshot = WidgetSnapshot.load() ?? .sample
        completion(NetWorthEntry(date: Date(), snapshot: snapshot))
    }
    
    func getTimeline(in context: Context, completion: @escaping (Timeline<NetWorthEntry>) -> Void) {
        let snapshot = WidgetSnapshot.load() ?? .sample
        let entry = NetWorthEntry(date: Date(), snapshot: snapshot)
        let nextUpdate = Calendar.current.date(byAdding: .minute, value: 30, to: Date())!
        completion(Timeline(entries: [entry], policy: .after(nextUpdate)))
    }
}

struct NetWorthEntry: TimelineEntry {
    let date: Date
    let snapshot: WidgetSnapshot
}

struct NetWorthWidgetView: View {
    var entry: NetWorthEntry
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
    
    // MARK: - Small Widget
    private var smallView: some View {
        VStack(alignment: .leading, spacing: 6) {
            HStack(spacing: 6) {
                Image(systemName: "chart.line.uptrend.xyaxis")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundStyle(.mint)
                Text("Net Worth")
                    .font(.caption.weight(.semibold))
                    .foregroundStyle(.secondary)
            }
            
            Spacer()
            
            Text(formatINR(entry.snapshot.netWorth))
                .font(.system(size: 26, weight: .bold, design: .rounded))
                .foregroundStyle(.primary)
                .minimumScaleFactor(0.6)
                .lineLimit(1)
            
            HStack(spacing: 4) {
                Image(systemName: "arrow.up.right")
                    .font(.system(size: 9, weight: .bold))
                    .foregroundStyle(.green)
                Text("Across \(entry.snapshot.accounts.count) accounts")
                    .font(.system(size: 10, weight: .medium))
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(2)
    }
    
    // MARK: - Medium Widget
    private var mediumView: some View {
        HStack(spacing: 16) {
            // Left: Net Worth
            VStack(alignment: .leading, spacing: 6) {
                HStack(spacing: 6) {
                    Image(systemName: "chart.line.uptrend.xyaxis")
                        .font(.system(size: 14, weight: .semibold))
                        .foregroundStyle(.mint)
                    Text("Net Worth")
                        .font(.caption.weight(.semibold))
                        .foregroundStyle(.secondary)
                }
                
                Spacer()
                
                Text(formatINR(entry.snapshot.netWorth))
                    .font(.system(size: 28, weight: .bold, design: .rounded))
                    .foregroundStyle(.primary)
                    .minimumScaleFactor(0.6)
                    .lineLimit(1)
                
                Text("Today: -\(formatINRCompact(entry.snapshot.todaySpending))")
                    .font(.system(size: 11, weight: .medium))
                    .foregroundStyle(.red.opacity(0.8))
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            
            // Divider
            RoundedRectangle(cornerRadius: 1)
                .fill(.quaternary)
                .frame(width: 1)
                .padding(.vertical, 4)
            
            // Right: Top Accounts
            VStack(alignment: .leading, spacing: 8) {
                Text("Accounts")
                    .font(.system(size: 11, weight: .semibold))
                    .foregroundStyle(.secondary)
                    .textCase(.uppercase)
                
                ForEach(Array(entry.snapshot.accounts.prefix(3).enumerated()), id: \.offset) { _, account in
                    HStack(spacing: 8) {
                        Image(systemName: account.icon)
                            .font(.system(size: 11))
                            .foregroundStyle(Color(hex: account.colorHex))
                            .frame(width: 18)
                        
                        Text(account.name)
                            .font(.system(size: 12, weight: .medium))
                            .lineLimit(1)
                        
                        Spacer()
                        
                        Text(formatINRCompact(account.balance))
                            .font(.system(size: 12, weight: .semibold, design: .rounded))
                            .foregroundColor(account.balance >= 0 ? .primary : .red)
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
                Image(systemName: "chart.line.uptrend.xyaxis")
                Text("Net Worth")
                    .font(.system(size: 10, weight: .bold))
            }
            Text(formatINR(entry.snapshot.netWorth))
                .font(.system(size: 14, weight: .bold, design: .rounded))
                .minimumScaleFactor(0.8)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
    
    private var accessoryInlineView: some View {
        Text("Net Worth: \(formatINRCompact(entry.snapshot.netWorth))")
    }
}

struct NetWorthWidget: Widget {
    let kind = "NetWorthWidget"
    
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: NetWorthProvider()) { entry in
            NetWorthWidgetView(entry: entry)
                .containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("Net Worth")
        .description("Track your total net worth at a glance.")
#if os(iOS)
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryRectangular, .accessoryInline])
#else
        .supportedFamilies([.systemSmall, .systemMedium])
#endif
    }
}

#Preview(as: .systemSmall) {
    NetWorthWidget()
} timeline: {
    NetWorthEntry(date: .now, snapshot: .sample)
}

#Preview(as: .systemMedium) {
    NetWorthWidget()
} timeline: {
    NetWorthEntry(date: .now, snapshot: .sample)
}
