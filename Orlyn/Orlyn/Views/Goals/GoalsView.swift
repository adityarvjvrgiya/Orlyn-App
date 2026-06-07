import SwiftUI
import SwiftData

struct GoalsView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \Goal.deadline) private var goals: [Goal]
    @Query private var accounts: [Account]
    @State private var showingAdd = false
    
    private var activeGoals: [Goal] { goals.filter { !$0.isCompleted } }
    private var completedGoals: [Goal] { goals.filter { $0.isCompleted } }
    
    private var totalSavings: Double {
        accounts.first(where: { $0.name == "Goal savings" && $0.isHidden })?.balance ?? 0.0
    }
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    savingsBalanceCard
                    if goals.isEmpty {
                        emptyState
                    }
                    
                    activeGoalsList
                    completedGoalsSection
                    
                    Spacer(minLength: 100)
                }
                .padding(.top)
            }
            .navigationTitle("Goals")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button { showingAdd = true } label: { Image(systemName: "plus") }
                }
            }
            .sheet(isPresented: $showingAdd) { AddGoalSheet() }
        }
    }
    
    // MARK: - Savings Balance Card
    
    private var savingsBalanceCard: some View {
        VStack(spacing: 8) {
            Text("TOTAL SAVINGS")
                .font(.system(size: 11, weight: .semibold, design: .default))
                .foregroundStyle(.secondary)
                .tracking(1.5)
            
            Text(Formatters.formatCurrency(totalSavings))
                .font(.system(size: 36, weight: .bold, design: .rounded))
                .foregroundStyle(.primary)
                .contentTransition(.numericText())
        }
        .padding(.vertical, 20)
        .frame(maxWidth: .infinity)
        .frostedGlass(cornerRadius: 24)
        .padding(.horizontal)
    }
    
    // MARK: - Empty State
    
    private var emptyState: some View {
        VStack(spacing: 12) {
            Image(systemName: "target")
                .font(.system(size: 50)).foregroundColor(.secondary)
            Text("No goals yet")
                .font(.title3).foregroundColor(.secondary)
            Text("Set a savings goal to start tracking")
                .font(.subheadline).foregroundColor(.secondary)
        }
        .padding(.vertical, 80)
    }
    
    // MARK: - Active Goals
    
    @ViewBuilder
    private var activeGoalsList: some View {
        if !activeGoals.isEmpty {
            LazyVStack(spacing: 14) {
                ForEach(activeGoals) { goal in
                    GoalCardView(goal: goal)
                }
            }
            .padding(.horizontal)
        }
    }
    
    // MARK: - Completed Goals
    
    @ViewBuilder
    private var completedGoalsSection: some View {
        if !completedGoals.isEmpty {
            DisclosureGroup {
                ForEach(completedGoals) { goal in
                    GoalCardView(goal: goal).padding(.top, 8)
                }
            } label: {
                Text("Completed (\(completedGoals.count))")
                    .font(.title3).fontWeight(.bold)
            }
            .padding(.horizontal)
        }
    }
    
    // MARK: - Actions
}

// MARK: - Goal Card (Extracted)

struct GoalCardView: View {
    let goal: Goal
    
    var body: some View {
        VStack(spacing: 14) {
            headerRow
            progressSection
            if !goal.isCompleted {
                dailySavingsText
            }
        }
        .padding()
        .frostedGlass(cornerRadius: 16)
    }
    
    private var headerRow: some View {
        HStack {
            let color = Color(hex: goal.colorHex)
            GlassIconBadge(icon: goal.icon, color: color, size: 40)
            
            VStack(alignment: .leading, spacing: 2) {
                Text(goal.title).font(.subheadline).fontWeight(.bold)
                Text(goal.isCompleted ? "Completed ✅" : "\(goal.daysRemaining) days left")
                    .font(.caption2).foregroundColor(.secondary)
            }
            
            Spacer()
            
            progressRing
        }
    }
    
    private var progressRing: some View {
        ZStack {
            // Embossed cavity track
            Circle().stroke(
                LinearGradient(colors: [.black.opacity(0.3), .white.opacity(0.1)], startPoint: .topLeading, endPoint: .bottomTrailing),
                lineWidth: 6
            )
            .shadow(color: .black.opacity(0.2), radius: 2, x: 1, y: 1)
                
            // 3D Liquid glass progress
            Circle()
                .trim(from: 0, to: goal.progress)
                .stroke(
                    LinearGradient(
                        colors: [Color.white.opacity(0.6), Color(hex: goal.colorHex).opacity(0.9), Color(hex: goal.colorHex).opacity(0.4)],
                        startPoint: .topLeading, endPoint: .bottomTrailing
                    ),
                    style: StrokeStyle(lineWidth: 6, lineCap: .round)
                )
                .rotationEffect(.degrees(-90))
                .shadow(color: Color(hex: goal.colorHex).opacity(0.6), radius: 4, x: 2, y: 2)
                
            // Intense glossy highlight for 3D liquid look
            Circle()
                .trim(from: 0, to: goal.progress)
                .stroke(
                    LinearGradient(
                        colors: [Color.white.opacity(0.9), .clear],
                        startPoint: .topLeading, endPoint: .bottomTrailing
                    ),
                    style: StrokeStyle(lineWidth: 2, lineCap: .round)
                )
                .rotationEffect(.degrees(-90))
                
            Text("\(Int(goal.progress * 100))%")
                .font(.caption2).fontWeight(.bold)
        }
        .frame(width: 44, height: 44)
    }
    
    private var progressSection: some View {
        VStack(spacing: 6) {
            GeometryReader { geo in
                ZStack(alignment: .leading) {
                    // Embossed cavity track
                    RoundedRectangle(cornerRadius: 6)
                        .fill(LinearGradient(colors: [.black.opacity(0.2), .white.opacity(0.1)], startPoint: .top, endPoint: .bottom))
                        .shadow(color: .black.opacity(0.15), radius: 2, x: 1, y: 1)
                        .overlay(
                            RoundedRectangle(cornerRadius: 6)
                                .stroke(Color.black.opacity(0.1), lineWidth: 1)
                        )
                        
                    // 3D Liquid glass progress
                    RoundedRectangle(cornerRadius: 6)
                        .fill(
                            LinearGradient(
                                colors: [Color.white.opacity(0.7), Color(hex: goal.colorHex).opacity(0.9), Color(hex: goal.colorHex).opacity(0.4)],
                                startPoint: .top, endPoint: .bottom
                            )
                        )
                        .frame(width: max(0, geo.size.width * goal.progress))
                        .shadow(color: Color(hex: goal.colorHex).opacity(0.5), radius: 4, x: 1, y: 2)
                        .overlay(
                            RoundedRectangle(cornerRadius: 6)
                                .stroke(
                                    LinearGradient(
                                        colors: [Color.white.opacity(0.8), .clear],
                                        startPoint: .topLeading, endPoint: .bottomTrailing
                                    ),
                                    lineWidth: 1
                                )
                        )
                }
            }
            .frame(height: 10)
            
            HStack {
                Text(Formatters.formatCurrency(goal.savedAmount))
                    .font(.caption2).foregroundColor(.secondary)
                Spacer()
                Text(Formatters.formatCurrency(goal.targetAmount))
                    .font(.caption2).fontWeight(.medium)
            }
        }
    }
    
    private var dailySavingsText: some View {
        Text("Save \(Formatters.formatCurrency(goal.dailySavingsNeeded))/day to reach goal")
            .font(.caption2).foregroundColor(.blue)
    }
}

// MARK: - Add Goal Sheet

struct AddGoalSheet: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.dismiss) private var dismiss
    
    @State private var title = ""
    @State private var targetAmount = ""
    @State private var deadline = Calendar.current.date(byAdding: .month, value: 3, to: Date()) ?? Date()
    @State private var selectedIcon = "target"
    @State private var selectedColor = "#34C759"
    
    private let icons = [
        "target", "airplane", "house.fill", "car.fill", "gift.fill",
        "graduationcap.fill", "heart.fill", "laptopcomputer", "iphone", "camera.fill"
    ]
    private let colors = [
        "#34C759", "#007AFF", "#FF9500", "#FF2D55",
        "#AF52DE", "#5856D6", "#FF375F", "#00C7BE"
    ]
    
    var body: some View {
        NavigationStack {
            Form {
                Section {
                    TextField("Goal Title", text: $title)
                    HStack {
                        Text("₹")
                        TextField("Target Amount", text: $targetAmount)
                            .keyboardType(.decimalPad)
                    }
                    DatePicker("Deadline", selection: $deadline, displayedComponents: .date)
                }
                Section("Icon") { iconGrid }
                Section("Color") { colorGrid }
            }
            .navigationTitle("New Goal")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveGoal() }
                        .disabled(title.isEmpty || targetAmount.isEmpty)
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
    
    private var iconGrid: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 5), spacing: 12) {
            ForEach(icons, id: \.self) { icon in
                let isSelected = selectedIcon == icon
                Image(systemName: icon)
                    .font(.title2)
                    .frame(width: 44, height: 44)
                    .background(isSelected ? Color(hex: selectedColor).opacity(0.2) : Color.clear)
                    .clipShape(Circle())
                    .overlay(Circle().stroke(isSelected ? Color(hex: selectedColor) : Color.clear, lineWidth: 2))
                    .onTapGesture { 
                        selectedIcon = icon
                        HapticManager.selection()
                    }
            }
        }
    }
    
    private var colorGrid: some View {
        LazyVGrid(columns: Array(repeating: GridItem(.flexible()), count: 8), spacing: 12) {
            ForEach(colors, id: \.self) { color in
                let isSelected = selectedColor == color
                Circle().fill(Color(hex: color)).frame(width: 30, height: 30)
                    .overlay(Circle().stroke(isSelected ? Color.primary : Color.clear, lineWidth: 2))
                    .onTapGesture { 
                        selectedColor = color
                        HapticManager.selection()
                    }
            }
        }
    }
    
    private func saveGoal() {
        guard let amt = Double(targetAmount) else { return }
        let goal = Goal(title: title, targetAmount: amt, deadline: deadline, icon: selectedIcon, colorHex: selectedColor)
        modelContext.insert(goal)
        HapticManager.success()
        dismiss()
    }
}
