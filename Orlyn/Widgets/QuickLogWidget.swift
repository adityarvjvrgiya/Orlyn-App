import WidgetKit
import SwiftUI

// MARK: - Quick Log Provider

struct QuickLogProvider: TimelineProvider {
    func placeholder(in context: Context) -> QuickLogEntry {
        QuickLogEntry(date: Date())
    }
    
    func getSnapshot(in context: Context, completion: @escaping (QuickLogEntry) -> Void) {
        completion(QuickLogEntry(date: Date()))
    }
    
    func getTimeline(in context: Context, completion: @escaping (Timeline<QuickLogEntry>) -> Void) {
        let entry = QuickLogEntry(date: Date())
        let nextUpdate = Calendar.current.date(byAdding: .hour, value: 2, to: Date())!
        completion(Timeline(entries: [entry], policy: .after(nextUpdate)))
    }
}

struct QuickLogEntry: TimelineEntry {
    let date: Date
}

// MARK: - Widget View

struct QuickLogWidgetView: View {
    var entry: QuickLogEntry
    @Environment(\.widgetFamily) var family
    
    var body: some View {
        switch family {
        case .systemSmall:
            smallView
        case .systemMedium:
            mediumView
#if os(iOS)
        case .accessoryCircular:
            accessoryCircularView
        case .accessoryRectangular:
            accessoryRectangularView
        case .accessoryInline:
            accessoryInlineView
#endif
        default:
            smallView
        }
    }
    
    // MARK: - Small Widget (Single large button/interactive layout)
    private var smallView: some View {
        VStack(spacing: 8) {
            HStack(spacing: 6) {
                Image(systemName: "plus.circle.fill")
                    .font(.system(size: 14, weight: .bold))
                    .foregroundStyle(LinearGradient(
                        colors: [.blue, .purple],
                        startPoint: .topLeading, endPoint: .bottomTrailing
                    ))
                Text("Quick Log")
                    .font(.caption.weight(.bold))
                    .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            
            Spacer()
            
            VStack(spacing: 8) {
                // Large primary call-to-action
                HStack(spacing: 8) {
                    Image(systemName: "minus.circle.fill")
                        .foregroundColor(.red)
                    Text("New Expense")
                        .font(.system(size: 12, weight: .semibold, design: .rounded))
                        .foregroundColor(.primary)
                }
                .frame(maxWidth: .infinity)
                .frame(height: 38)
                .background(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(.fill.secondary)
                )
                
                HStack(spacing: 8) {
                    Image(systemName: "plus.circle.fill")
                        .foregroundColor(.green)
                    Text("New Income")
                        .font(.system(size: 12, weight: .semibold, design: .rounded))
                        .foregroundColor(.primary)
                }
                .frame(maxWidth: .infinity)
                .frame(height: 38)
                .background(
                    RoundedRectangle(cornerRadius: 12, style: .continuous)
                        .fill(.fill.tertiary)
                )
            }
        }
        .padding(2)
        .widgetURL(URL(string: "orlyn://add-transaction?type=expense"))
    }
    
    // MARK: - Medium Widget (Horizontal Grid of 3 action buttons)
    private var mediumView: some View {
        VStack(spacing: 12) {
            HStack {
                HStack(spacing: 6) {
                    Image(systemName: "sparkles")
                        .font(.system(size: 14, weight: .bold))
                        .foregroundStyle(LinearGradient(
                            colors: [.blue, .purple],
                            startPoint: .topLeading, endPoint: .bottomTrailing
                        ))
                    Text("Quick Record")
                        .font(.caption.weight(.bold))
                        .foregroundStyle(.secondary)
                }
                Spacer()
                Text("Tap to log instantly")
                    .font(.system(size: 10, weight: .medium))
                    .foregroundStyle(.tertiary)
            }
            
            Spacer(minLength: 0)
            
            HStack(spacing: 12) {
                // Button 1: Expense
                Link(destination: URL(string: "orlyn://add-transaction?type=expense")!) {
                    VStack(spacing: 8) {
                        Circle()
                            .fill(LinearGradient(colors: [Color.red.opacity(0.8), Color.orange.opacity(0.8)], startPoint: .top, endPoint: .bottom))
                            .frame(width: 36, height: 36)
                            .overlay(
                                Image(systemName: "minus")
                                    .font(.system(size: 16, weight: .bold))
                                    .foregroundColor(.white)
                            )
                        
                        Text("Expense")
                            .font(.system(size: 11, weight: .semibold, design: .rounded))
                            .foregroundColor(.primary)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(.fill.quaternary)
                    )
                }
                
                // Button 2: Income
                Link(destination: URL(string: "orlyn://add-transaction?type=income")!) {
                    VStack(spacing: 8) {
                        Circle()
                            .fill(LinearGradient(colors: [Color.green.opacity(0.8), Color.mint.opacity(0.8)], startPoint: .top, endPoint: .bottom))
                            .frame(width: 36, height: 36)
                            .overlay(
                                Image(systemName: "plus")
                                    .font(.system(size: 16, weight: .bold))
                                    .foregroundColor(.white)
                            )
                        
                        Text("Income")
                            .font(.system(size: 11, weight: .semibold, design: .rounded))
                            .foregroundColor(.primary)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(.fill.quaternary)
                    )
                }
                
                // Button 3: Transfer
                Link(destination: URL(string: "orlyn://add-transaction?type=transfer")!) {
                    VStack(spacing: 8) {
                        Circle()
                            .fill(LinearGradient(colors: [Color.blue.opacity(0.8), Color.purple.opacity(0.8)], startPoint: .top, endPoint: .bottom))
                            .frame(width: 36, height: 36)
                            .overlay(
                                Image(systemName: "arrow.left.arrow.right")
                                    .font(.system(size: 14, weight: .bold))
                                    .foregroundColor(.white)
                            )
                        
                        Text("Transfer")
                            .font(.system(size: 11, weight: .semibold, design: .rounded))
                            .foregroundColor(.primary)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(
                        RoundedRectangle(cornerRadius: 16, style: .continuous)
                            .fill(.fill.quaternary)
                    )
                }
            }
            
            Spacer(minLength: 0)
        }
        .padding(2)
    }
    
    // MARK: - Lock Screen Accessory Circular
    private var accessoryCircularView: some View {
        ZStack {
            AccessoryWidgetBackground()
            Image(systemName: "plus")
                .font(.system(size: 22, weight: .medium))
        }
        .widgetURL(URL(string: "orlyn://add-transaction"))
    }
    
    // MARK: - Lock Screen Accessory Rectangular
    private var accessoryRectangularView: some View {
        VStack(alignment: .leading, spacing: 2) {
            HStack(spacing: 4) {
                Image(systemName: "sparkles")
                Text("Quick Action")
                    .font(.system(size: 10, weight: .bold))
            }
            Text("➕ Add Transaction")
                .font(.system(size: 12, weight: .semibold, design: .rounded))
            Text("Tap to record in ledger")
                .font(.system(size: 8))
                .foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .widgetURL(URL(string: "orlyn://add-transaction"))
    }
    
    // MARK: - Lock Screen Accessory Inline
    private var accessoryInlineView: some View {
        Label("Log Transaction", systemImage: "plus")
            .widgetURL(URL(string: "orlyn://add-transaction"))
    }
}

// MARK: - Widget Configuration

struct QuickLogWidget: Widget {
    let kind = "QuickLogWidget"
    
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: QuickLogProvider()) { entry in
            QuickLogWidgetView(entry: entry)
                .containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("Quick Record")
        .description("Speed up logging expenses, income, or transfers with tap-shortcuts.")
#if os(iOS)
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryCircular, .accessoryRectangular, .accessoryInline])
#else
        .supportedFamilies([.systemSmall, .systemMedium])
#endif
    }
}

// MARK: - Previews

#Preview(as: .systemSmall) {
    QuickLogWidget()
} timeline: {
    QuickLogEntry(date: .now)
}

#Preview(as: .systemMedium) {
    QuickLogWidget()
} timeline: {
    QuickLogEntry(date: .now)
}
