import WidgetKit
import SwiftUI

// MARK: - Goal Progress Widget (Small + Medium)

struct GoalProvider: TimelineProvider {
    func placeholder(in context: Context) -> GoalEntry {
        GoalEntry(date: Date(), goal: WidgetSnapshot.sample.topGoal ?? sampleGoal)
    }
    
    func getSnapshot(in context: Context, completion: @escaping (GoalEntry) -> Void) {
        let snapshot = WidgetSnapshot.load()
        let goal = snapshot?.topGoal ?? sampleGoal
        completion(GoalEntry(date: Date(), goal: goal))
    }
    
    func getTimeline(in context: Context, completion: @escaping (Timeline<GoalEntry>) -> Void) {
        let snapshot = WidgetSnapshot.load()
        let goal = snapshot?.topGoal ?? sampleGoal
        let entry = GoalEntry(date: Date(), goal: goal)
        let nextUpdate = Calendar.current.date(byAdding: .hour, value: 1, to: Date())!
        completion(Timeline(entries: [entry], policy: .after(nextUpdate)))
    }
    
    private var sampleGoal: WidgetGoalData {
        WidgetGoalData(title: "Manali Trip", savedAmount: 18000, targetAmount: 35000, icon: "mountain.2.fill", colorHex: "#AF52DE", daysRemaining: 42)
    }
}

struct GoalEntry: TimelineEntry {
    let date: Date
    let goal: WidgetGoalData
}

struct GoalWidgetView: View {
    var entry: GoalEntry
    @Environment(\.widgetFamily) var family
    
    private var progress: Double {
        guard entry.goal.targetAmount > 0 else { return 0 }
        return min(entry.goal.savedAmount / entry.goal.targetAmount, 1.0)
    }
    
    private var goalColor: Color {
        Color(hex: entry.goal.colorHex)
    }
    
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
#endif
        default:
            smallView
        }
    }
    
    // MARK: - Small Widget
    private var smallView: some View {
        VStack(spacing: 10) {
            // Circular Progress
            ZStack {
                Circle()
                    .stroke(goalColor.opacity(0.15), lineWidth: 8)
                
                Circle()
                    .trim(from: 0, to: progress)
                    .stroke(
                        goalColor,
                        style: StrokeStyle(lineWidth: 8, lineCap: .round)
                    )
                    .rotationEffect(.degrees(-90))
                
                VStack(spacing: 1) {
                    Image(systemName: entry.goal.icon)
                        .font(.system(size: 16, weight: .semibold))
                        .foregroundStyle(goalColor)
                    
                    Text("\(Int(progress * 100))%")
                        .font(.system(size: 14, weight: .bold, design: .rounded))
                        .foregroundStyle(.primary)
                }
            }
            .frame(width: 72, height: 72)
            
            VStack(spacing: 2) {
                Text(entry.goal.title)
                    .font(.system(size: 13, weight: .semibold))
                    .lineLimit(1)
                    .foregroundStyle(.primary)
                
                Text("\(entry.goal.daysRemaining)d left")
                    .font(.system(size: 10, weight: .medium))
                    .foregroundStyle(.secondary)
            }
        }
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .padding(2)
    }
    
    // MARK: - Medium Widget
    private var mediumView: some View {
        HStack(spacing: 20) {
            // Left: Circular Progress
            ZStack {
                Circle()
                    .stroke(goalColor.opacity(0.15), lineWidth: 10)
                
                Circle()
                    .trim(from: 0, to: progress)
                    .stroke(
                        goalColor,
                        style: StrokeStyle(lineWidth: 10, lineCap: .round)
                    )
                    .rotationEffect(.degrees(-90))
                
                VStack(spacing: 2) {
                    Image(systemName: entry.goal.icon)
                        .font(.system(size: 22, weight: .semibold))
                        .foregroundStyle(goalColor)
                    
                    Text("\(Int(progress * 100))%")
                        .font(.system(size: 18, weight: .bold, design: .rounded))
                }
            }
            .frame(width: 100, height: 100)
            
            // Right: Details
            VStack(alignment: .leading, spacing: 8) {
                VStack(alignment: .leading, spacing: 2) {
                    Text("GOAL")
                        .font(.system(size: 10, weight: .semibold))
                        .foregroundStyle(.secondary)
                        .textCase(.uppercase)
                    
                    Text(entry.goal.title)
                        .font(.system(size: 18, weight: .bold))
                        .lineLimit(1)
                }
                
                Spacer()
                
                // Saved / Target
                VStack(alignment: .leading, spacing: 3) {
                    HStack(spacing: 4) {
                        Text(formatINRCompact(entry.goal.savedAmount))
                            .font(.system(size: 16, weight: .bold, design: .rounded))
                            .foregroundStyle(goalColor)
                        
                        Text("/ \(formatINRCompact(entry.goal.targetAmount))")
                            .font(.system(size: 13, weight: .medium, design: .rounded))
                            .foregroundStyle(.secondary)
                    }
                    
                    // Progress Bar
                    GeometryReader { geo in
                        ZStack(alignment: .leading) {
                            RoundedRectangle(cornerRadius: 3)
                                .fill(goalColor.opacity(0.15))
                            
                            RoundedRectangle(cornerRadius: 3)
                                .fill(goalColor)
                                .frame(width: geo.size.width * progress)
                        }
                    }
                    .frame(height: 6)
                }
                
                HStack(spacing: 4) {
                    Image(systemName: "clock")
                        .font(.system(size: 9))
                    Text("\(entry.goal.daysRemaining) days remaining")
                        .font(.system(size: 11, weight: .medium))
                }
                .foregroundStyle(.secondary)
            }
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(4)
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
    private var accessoryCircularView: some View {
        ZStack {
            AccessoryWidgetBackground()
            Circle()
                .trim(from: 0, to: progress)
                .stroke(style: StrokeStyle(lineWidth: 3.5, lineCap: .round))
            
            VStack(spacing: 0) {
                Image(systemName: entry.goal.icon)
                    .font(.system(size: 10))
                Text("\(Int(progress * 100))%")
                    .font(.system(size: 8, weight: .bold))
            }
        }
    }
    
    private var accessoryRectangularView: some View {
        VStack(alignment: .leading, spacing: 1) {
            HStack(spacing: 4) {
                Image(systemName: entry.goal.icon)
                Text(entry.goal.title)
                    .font(.system(size: 10, weight: .bold))
                    .lineLimit(1)
            }
            Text("\(formatINRCompact(entry.goal.savedAmount)) / \(formatINRCompact(entry.goal.targetAmount))")
                .font(.system(size: 11, weight: .semibold, design: .rounded))
            
            // Tiny progress track
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    RoundedRectangle(cornerRadius: 1)
                        .fill(Color.primary.opacity(0.2))
                    RoundedRectangle(cornerRadius: 1)
                        .fill(Color.primary)
                        .frame(width: geo.size.width * progress)
                }
            }
            .frame(height: 3)
            .padding(.top, 1)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

struct GoalWidget: Widget {
    let kind = "GoalWidget"
    
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: kind, provider: GoalProvider()) { entry in
            GoalWidgetView(entry: entry)
                .containerBackground(.fill.tertiary, for: .widget)
        }
        .configurationDisplayName("Goal Progress")
        .description("Track your top savings goal.")
#if os(iOS)
        .supportedFamilies([.systemSmall, .systemMedium, .accessoryCircular, .accessoryRectangular])
#else
        .supportedFamilies([.systemSmall, .systemMedium])
#endif
    }
}

#Preview(as: .systemSmall) {
    GoalWidget()
} timeline: {
    GoalEntry(date: .now, goal: WidgetSnapshot.sample.topGoal!)
}

#Preview(as: .systemMedium) {
    GoalWidget()
} timeline: {
    GoalEntry(date: .now, goal: WidgetSnapshot.sample.topGoal!)
}
