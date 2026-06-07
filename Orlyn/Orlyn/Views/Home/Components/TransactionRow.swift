import SwiftUI
import SwiftData

struct TransactionRow: View {
    let transaction: Transaction
    @Environment(\.modelContext) private var modelContext
    @State private var showingEdit = false
    
    var body: some View {
        HStack(spacing: 14) {
            categoryIcon
            titleAndDate
            Spacer()
            amountLabel
        }
        .padding(14)
        .frostedGlass(cornerRadius: 16)
        .contextMenu {
            Button {
                showingEdit = true
            } label: {
                Label("Edit", systemImage: "pencil")
            }
            
            Button(role: .destructive) {
                deleteTransaction()
            } label: {
                Label("Delete", systemImage: "trash")
            }
        }
        .sheet(isPresented: $showingEdit) {
            TransactionFormSheet(transactionToEdit: transaction, transactionType: transaction.type)
        }
    }
    
    private func deleteTransaction() {
        // Reverse account balances
        if let account = transaction.account {
            switch transaction.type {
            case .expense: account.balance += transaction.amount
            case .income: account.balance -= transaction.amount
            case .transfer:
                account.balance += transaction.amount
                if let toAcc = transaction.toAccount {
                    toAcc.balance -= transaction.amount
                }
            }
        }
        modelContext.delete(transaction)
    }
    
    private var categoryIcon: some View {
        let color = categoryColor
        return GlassIconBadge(icon: transaction.category?.icon ?? "circle.fill", color: color, size: 40)
    }
    
    private var titleAndDate: some View {
        VStack(alignment: .leading, spacing: 3) {
            Text(transaction.title)
                .font(.system(size: 15, weight: .medium))
                .foregroundStyle(.primary)
                .lineLimit(1)
            
            Text(Formatters.shortDate.string(from: transaction.date))
                .font(.system(size: 12, weight: .regular))
                .foregroundStyle(.secondary)
        }
    }
    
    private var amountLabel: some View {
        let amountText: String
        let color: Color
        
        switch transaction.type {
        case .expense:
            amountText = "-\(Formatters.formatCurrency(transaction.amount))"
            color = .primary
        case .income:
            amountText = "+\(Formatters.formatCurrency(transaction.amount))"
            color = .green
        case .transfer:
            amountText = Formatters.formatCurrency(transaction.amount)
            color = .blue
        }
        
        return Text(amountText)
            .font(.system(size: 15, weight: .semibold, design: .rounded))
            .foregroundStyle(color)
    }
    
    private var categoryColor: Color {
        if let hex = transaction.category?.colorHex {
            return Color(hex: hex)
        }
        switch transaction.type {
        case .expense: return .red
        case .income: return .green
        case .transfer: return .blue
        }
    }
}
