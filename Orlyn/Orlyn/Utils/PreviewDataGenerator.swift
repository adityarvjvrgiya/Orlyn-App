import SwiftData
import Foundation
import SwiftUI

struct PreviewDataGenerator {
    static func seedDummyData(context: ModelContext) {
        let accountDescriptor = FetchDescriptor<Account>()
        let existingAccounts = (try? context.fetch(accountDescriptor)) ?? []
        
        if existingAccounts.isEmpty {
            // 1. Accounts
            let checking = Account(name: "Checking", type: .bank, initialBalance: 4250.0, icon: "building.columns", colorHex: "#007AFF")
            let savings = Account(name: "Savings", type: .bank, initialBalance: 12500.0, icon: "leaf", colorHex: "#34C759")
            let credit = Account(name: "Credit Card", type: .creditCard, initialBalance: -1450.0, icon: "creditcard", colorHex: "#FF9500")
            
            context.insert(checking)
            context.insert(savings)
            context.insert(credit)
            
            // 2. Categories (Fetch existing ones or create)
            let catDescriptor = FetchDescriptor<Category>()
            let categories = (try? context.fetch(catDescriptor)) ?? []
            let foodCat = categories.first { $0.name == "Food & Dining" } ?? Category(name: "Food", icon: "fork.knife", colorHex: "#FF3B30", type: .expense)
            let housingCat = categories.first { $0.name == "Housing" } ?? Category(name: "Housing", icon: "house", colorHex: "#007AFF", type: .expense)
            let incomeCat = categories.first { $0.name == "Salary" } ?? Category(name: "Salary", icon: "dollarsign.circle", colorHex: "#34C759", type: .income)
            let subsCat = categories.first { $0.name == "Subscriptions" } ?? Category(name: "Subs", icon: "tv", colorHex: "#AF52DE", type: .expense)
            
            if !categories.contains(where: { $0.name == foodCat.name }) { context.insert(foodCat) }
            if !categories.contains(where: { $0.name == housingCat.name }) { context.insert(housingCat) }
            if !categories.contains(where: { $0.name == incomeCat.name }) { context.insert(incomeCat) }
            if !categories.contains(where: { $0.name == subsCat.name }) { context.insert(subsCat) }
            
            // 3. Transactions
            let today = Date()
            let cal = Calendar.current
            
            let t1 = Transaction(title: "Monthly Salary", amount: 5500.0, type: .income, date: cal.date(byAdding: .day, value: -2, to: today)!, account: checking, category: incomeCat)
            let t2 = Transaction(title: "Apartment Rent", amount: 1800.0, type: .expense, date: cal.date(byAdding: .day, value: -1, to: today)!, account: checking, category: housingCat)
            let t3 = Transaction(title: "Whole Foods Market", amount: 65.50, type: .expense, date: today, account: credit, category: foodCat)
            let t4 = Transaction(title: "Netflix Subscription", amount: 15.99, type: .expense, date: cal.date(byAdding: .day, value: -3, to: today)!, account: credit, category: subsCat)
            let t5 = Transaction(title: "Starbucks Coffee", amount: 4.50, type: .expense, date: today, account: checking, category: foodCat)
            
            context.insert(t1)
            context.insert(t2)
            context.insert(t3)
            context.insert(t4)
            context.insert(t5)
            
            // 4. Goals
            let g1 = Goal(title: "Japan Trip 🇯🇵", targetAmount: 5000.0, deadline: cal.date(byAdding: .month, value: 6, to: today)!, icon: "airplane", colorHex: "#FF2D55")
            g1.savedAmount = 1200.0
            
            let g2 = Goal(title: "Emergency Fund", targetAmount: 10000.0, deadline: cal.date(byAdding: .month, value: 12, to: today)!, icon: "shield.fill", colorHex: "#34C759")
            g2.savedAmount = 8500.0
            
            context.insert(g1)
            context.insert(g2)
            
            // 5. Subscriptions
            let s1 = Subscription(name: "Netflix", amount: 15.99, billingCycle: .monthly, renewalDate: cal.date(byAdding: .day, value: 5, to: today)!, accountId: credit.id)
            let s2 = Subscription(name: "Spotify", amount: 10.99, billingCycle: .monthly, renewalDate: cal.date(byAdding: .day, value: 12, to: today)!, accountId: credit.id)
            
            context.insert(s1)
            context.insert(s2)
            
            // 6. Debt
            let d1 = DebtEntry(personName: "Mike", amount: 150.0, type: .lentOut, reason: "Concert Tickets", date: cal.date(byAdding: .day, value: -4, to: today)!)
            let d2 = DebtEntry(personName: "John", amount: 50.0, type: .borrowed, reason: "Lunch", date: cal.date(byAdding: .day, value: -1, to: today)!)
            
            context.insert(d1)
            context.insert(d2)
            
            try? context.save()
            print("Orlyn: Seeded dummy data successfully.")
        }
    }
}
