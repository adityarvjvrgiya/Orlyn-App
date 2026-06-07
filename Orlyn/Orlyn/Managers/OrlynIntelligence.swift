import SwiftUI
import SwiftData

/// Orlyn Intelligence Engine — Analyzes financial data and provides actionable insights
struct OrlynIntelligence {
    
    struct Insight: Identifiable {
        let id = UUID()
        let title: String
        let description: String
        let type: InsightType
        let icon: String
        
        enum InsightType {
            case positive, warning, neutral, tip
            
            var color: Color {
                switch self {
                case .positive: return .green
                case .warning: return .orange
                case .neutral: return .purple
                case .tip: return .blue
                }
            }
        }
    }
    
    /// Generate insights based on recent transactions (last 15-20 days)
    static func generateInsights(transactions: [Transaction], accounts: [Account], goals: [Goal]) -> [Insight] {
        var insights: [Insight] = []
        
        let calendar = Calendar.current
        let twentyDaysAgo = calendar.date(byAdding: .day, value: -20, to: Date()) ?? Date()
        let recentTransactions = transactions.filter { $0.date >= twentyDaysAgo }
        
        let recentExpenses = recentTransactions.filter { $0.type == .expense }
        let recentIncome = recentTransactions.filter { $0.type == .income }
        
        let totalExpenses = recentExpenses.reduce(0) { $0 + $1.amount }
        let totalIncome = recentIncome.reduce(0) { $0 + $1.amount }
        
        // Insight 1: Spending vs Income
        if totalIncome > 0 {
            let savingsRate = ((totalIncome - totalExpenses) / totalIncome) * 100
            if savingsRate >= 30 {
                insights.append(Insight(
                    title: "Great Savings!",
                    description: "You're saving \(Int(savingsRate))% of your income. Keep it up!",
                    type: .positive,
                    icon: "arrow.up.right.circle.fill"
                ))
            } else if savingsRate >= 10 {
                insights.append(Insight(
                    title: "Decent Savings",
                    description: "You're saving \(Int(savingsRate))% of income. Try to push it above 30%.",
                    type: .neutral,
                    icon: "chart.line.uptrend.xyaxis"
                ))
            } else {
                insights.append(Insight(
                    title: "Low Savings Alert",
                    description: "You're only saving \(Int(max(savingsRate, 0)))% of income. Review your expenses.",
                    type: .warning,
                    icon: "exclamationmark.triangle.fill"
                ))
            }
        }
        
        // Insight 2: Top expense category
        let categorySpending = Dictionary(grouping: recentExpenses, by: { $0.category?.name ?? "Other" })
        if let topCategory = categorySpending.max(by: { $0.value.reduce(0) { $0 + $1.amount } < $1.value.reduce(0) { $0 + $1.amount } }) {
            let amount = topCategory.value.reduce(0) { $0 + $1.amount }
            insights.append(Insight(
                title: "Top Spending: \(topCategory.key)",
                description: "You spent \(Formatters.formatCurrency(amount)) on \(topCategory.key) in the last 20 days.",
                type: .tip,
                icon: "flame.fill"
            ))
        }
        
        // Insight 3: Goal progress
        for goal in goals.filter({ !$0.isCompleted }) {
            if goal.progress >= 0.8 {
                insights.append(Insight(
                    title: "Almost There! 🎯",
                    description: "\(goal.title) is \(Int(goal.progress * 100))% complete. Just \(Formatters.formatCurrency(goal.remainingAmount)) to go!",
                    type: .positive,
                    icon: "target"
                ))
            } else if goal.daysRemaining <= 7 && goal.progress < 0.5 {
                insights.append(Insight(
                    title: "Goal at Risk",
                    description: "\(goal.title) deadline is in \(goal.daysRemaining) days but only \(Int(goal.progress * 100))% saved.",
                    type: .warning,
                    icon: "clock.badge.exclamationmark"
                ))
            }
        }
        
        // Insight 4: Net worth
        let netWorth = accounts.reduce(0) { $0 + $1.balance }
        if netWorth > 0 {
            insights.append(Insight(
                title: "Net Worth",
                description: "Your total balance across all accounts is \(Formatters.formatCurrency(netWorth)).",
                type: .neutral,
                icon: "indianrupeesign.circle.fill"
            ))
        }
        
        // Default insight if none generated
        if insights.isEmpty {
            insights.append(Insight(
                title: "Start Tracking",
                description: "Add some transactions to get personalized financial insights.",
                type: .tip,
                icon: "sparkles"
            ))
        }
        
        return insights
    }
}
