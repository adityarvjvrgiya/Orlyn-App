import SwiftUI
import SwiftData
import Contacts

struct TransactionFormSheet: View {
    @Environment(\.dismiss) private var dismiss
    @Environment(\.modelContext) private var modelContext
    
    // External states
    var transactionToEdit: Transaction?
    let transactionType: TransactionType
    
    // Form fields
    @State private var amount: String = ""
    @State private var title: String = ""
    @State private var date: Date = Date()
    @State private var note: String = ""
    @State private var selectedAccount: Account?
    @State private var selectedToAccount: Account? // For transfers
    @State private var selectedCategory: Category? // For expense/income
    
    // Debt fields
    @State private var isDebtTransaction = false
    @State private var debtPersonName: String = ""
    @State private var debtDueDate: Date = Date().addingTimeInterval(86400 * 30)

    // Split fields
    @State private var isSplitTransaction = false
    @State private var showingContactPicker = false
    @State private var selectedContacts: [CNContact] = []
    @State private var manualFriends: [String] = []
    @State private var newManualFriend: String = ""
    
    // Income split receiving
    @State private var isReceivingSplit = false
    @State private var selectedSplitGroup: SplitGroup?
    @State private var selectedSplitParticipant: SplitParticipant?
    
    @Query(sort: \Account.name) private var accounts: [Account]
    @Query(sort: \Category.name) private var categories: [Category]
    @Query(sort: \SplitGroup.date, order: .reverse) private var splitGroups: [SplitGroup]
    @Query(sort: \Goal.deadline) private var goals: [Goal]
    
    @State private var selectedGoal: Goal?
    
    var body: some View {
        NavigationStack {
            Form {
                // AMOUNT
                Section {
                    HStack {
                        Text(Formatters.currencyFormatter.currencySymbol ?? "₹")
                            .foregroundStyle(.secondary)
                            .font(.system(size: 32, weight: .semibold, design: .rounded))
                        
                        TextField("0.00", text: $amount)
                            .keyboardType(.decimalPad)
                            .font(.system(size: 40, weight: .bold, design: .rounded))
                            .foregroundStyle(transactionType == .expense ? .red : (transactionType == .income ? .green : .blue))
                    }
                    .padding(.vertical, 8)
                }
                
                // DETAILS
                Section("Details") {
                    TextField("Title", text: $title)
                    
                    if transactionType == .transfer {
                        Picker("From", selection: $selectedAccount) {
                            Text("Select Account").tag(Account?.none)
                            ForEach(accounts.filter { !$0.isHidden || $0.name == "Goal savings" }) { account in
                                Text(account.name).tag(Account?.some(account))
                            }
                        }
                        
                        Picker("To", selection: $selectedToAccount) {
                            Text("Select Account").tag(Account?.none)
                            ForEach(accounts.filter { !$0.isHidden || $0.name == "Goal savings" }) { account in
                                Text(account.name).tag(Account?.some(account))
                            }
                        }
                        
                        if selectedAccount?.name == "Goal savings" || selectedToAccount?.name == "Goal savings" {
                            Picker(selectedAccount?.name == "Goal savings" ? "Withdraw from Goal" : "Fund Goal", selection: $selectedGoal) {
                                Text("Select Goal").tag(Goal?.none)
                                ForEach(goals) { goal in
                                    Text(goal.title).tag(Goal?.some(goal))
                                }
                            }
                        }
                    } else {
                        Picker("Account", selection: $selectedAccount) {
                            Text("Select Account").tag(Account?.none)
                            ForEach(accounts.filter { !$0.isHidden }) { account in
                                Text(account.name).tag(Account?.some(account))
                            }
                        }
                        
                        if transactionType == .expense {
                            Toggle("Lent to someone?", isOn: $isDebtTransaction.animation())
                            Toggle("Split with friends?", isOn: $isSplitTransaction.animation())
                                .onChange(of: isSplitTransaction) { if isSplitTransaction { isDebtTransaction = false } }
                            
                        } else if transactionType == .income {
                            Toggle("Borrowed from someone?", isOn: $isDebtTransaction.animation())
                            Toggle("Receiving a split share?", isOn: $isReceivingSplit.animation())
                                .onChange(of: isReceivingSplit) { if isReceivingSplit { isDebtTransaction = false } }
                        }
                        
                        if isDebtTransaction {
                            TextField("Person's Name", text: $debtPersonName)
                            DatePicker("Expected Date", selection: $debtDueDate, displayedComponents: .date)
                        } else if isSplitTransaction {
                            HStack {
#if os(iOS)
                                Button(action: { showingContactPicker = true }) {
                                    HStack {
                                        Image(systemName: "person.crop.circle.badge.plus")
                                        Text("Contacts")
                                    }
                                }
                                .buttonStyle(.bordered)
#endif
                                
                                Spacer()
                                
                                HStack {
                                    TextField("Manual Name", text: $newManualFriend)
                                    Button("Add") {
                                        let name = newManualFriend.trimmingCharacters(in: .whitespaces)
                                        if !name.isEmpty {
                                            manualFriends.append(name)
                                            newManualFriend = ""
                                        }
                                    }
                                    .disabled(newManualFriend.trimmingCharacters(in: .whitespaces).isEmpty)
                                }
                            }
                            
                            if !selectedContacts.isEmpty || !manualFriends.isEmpty {
                                let splitAmount = (Double(amount.replacingOccurrences(of: ",", with: ".")) ?? 0) / Double(selectedContacts.count + manualFriends.count + 1)
                                
                                ForEach(selectedContacts, id: \.identifier) { contact in
                                    HStack {
                                        Text(contact.givenName + " " + contact.familyName)
                                        Spacer()
                                        Text(Formatters.formatCurrency(splitAmount))
                                            .foregroundColor(.secondary)
                                    }
                                }
                                ForEach(manualFriends, id: \.self) { name in
                                    HStack {
                                        Text(name)
                                        Spacer()
                                        Text(Formatters.formatCurrency(splitAmount))
                                            .foregroundColor(.secondary)
                                    }
                                }
                            }
                        } else if isReceivingSplit {
                            Picker("Select Group", selection: $selectedSplitGroup) {
                                Text("Select Group").tag(SplitGroup?.none)
                                ForEach(splitGroups.filter { $0.pendingAmount > 0 }) { group in
                                    Text(group.title).tag(SplitGroup?.some(group))
                                }
                            }
                            
                            if let group = selectedSplitGroup, let participants = group.participants {
                                Picker("Who is paying?", selection: $selectedSplitParticipant) {
                                    Text("Select Person").tag(SplitParticipant?.none)
                                    ForEach(participants.filter { !$0.hasPaid }) { p in
                                        Text(p.name).tag(SplitParticipant?.some(p))
                                    }
                                }
                            }
                        } else {
                            Picker("Category", selection: $selectedCategory) {
                                Text("Select Category").tag(Category?.none)
                                ForEach(categories.filter { $0.typeRawValue == transactionType.rawValue }) { category in
                                    HStack {
                                        Image(systemName: category.icon)
                                        Text(category.name)
                                    }
                                    .tag(Category?.some(category))
                                }
                            }
                        }
                    }
                    
                    DatePicker("Date", selection: $date, displayedComponents: [.date, .hourAndMinute])
                }
                
                // NOTES
                Section("Note") {
                    TextField("Add a note (optional)", text: $note, axis: .vertical)
                        .lineLimit(2...5)
                }
            }
            .navigationTitle(navTitle)
#if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
#endif
#if os(iOS)
            .sheet(isPresented: $showingContactPicker) {
                ContactPicker(selectedContacts: $selectedContacts)
            }
#endif
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("Cancel") { dismiss() }
                }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") {
                        saveTransaction()
                        dismiss()
                    }
                    .fontWeight(.bold)
                    .disabled(!isValid)
                }
            }
            .onAppear {
                setupInitialState()
            }
        }
        .presentationBackground(.regularMaterial)
    }
    
    // MARK: - Logic
    
    private var navTitle: String {
        if transactionToEdit != nil { return "Edit \(transactionType.rawValue)" }
        return "New \(transactionType.rawValue)"
    }
    
    private var isValid: Bool {
        guard let _ = Double(amount.replacingOccurrences(of: ",", with: ".")) else { return false }
        if title.trimmingCharacters(in: .whitespaces).isEmpty { return false }
        if selectedAccount == nil { return false }
        
        if transactionType == .transfer {
            if selectedToAccount == nil || selectedAccount == selectedToAccount { return false }
        } else {
            if isDebtTransaction {
                if debtPersonName.trimmingCharacters(in: .whitespaces).isEmpty { return false }
            } else if isSplitTransaction {
                if selectedContacts.isEmpty && manualFriends.isEmpty { return false }
            } else if isReceivingSplit {
                if selectedSplitGroup == nil || selectedSplitParticipant == nil { return false }
            } else if transactionType == .transfer {
                if selectedAccount == nil || selectedToAccount == nil || selectedAccount == selectedToAccount { return false }
                if selectedAccount?.name == "Goal savings" || selectedToAccount?.name == "Goal savings" {
                    if selectedGoal == nil { return false }
                }
            } else {
                if selectedCategory == nil { return false }
            }
        }
        
        return true
    }
    
    private func setupInitialState() {
        if let edit = transactionToEdit {
            amount = String(format: "%.2f", edit.amount)
            title = edit.title
            date = edit.date
            note = edit.note
            selectedAccount = edit.account
            selectedCategory = edit.category
            selectedToAccount = edit.toAccount
            
            if edit.isDebtLinked, let debt = edit.linkedDebtEntry {
                isDebtTransaction = true
                debtPersonName = debt.personName
                debtDueDate = debt.dueDate ?? Date()
            }
        } else {
            // Smart defaults
            if let firstAcc = accounts.first {
                selectedAccount = firstAcc
            }
        }
    }
    
    private func saveTransaction() {
        guard let val = Double(amount.replacingOccurrences(of: ",", with: ".")) else { return }
        let finalTitle = title.trimmingCharacters(in: .whitespaces)
        let finalNote = note.trimmingCharacters(in: .whitespaces)
        
        if let edit = transactionToEdit {
            // Revert old balance impact
            if let oldAcc = edit.account {
                switch edit.type {
                case .expense: oldAcc.balance += edit.amount
                case .income: oldAcc.balance -= edit.amount
                case .transfer:
                    oldAcc.balance += edit.amount
                    edit.toAccount?.balance -= edit.amount
                }
            }
            
            // Update
            edit.amount = val
            edit.title = finalTitle
            edit.date = date
            edit.note = finalNote
            edit.account = selectedAccount
            edit.category = transactionType == .transfer ? nil : selectedCategory
            edit.toAccount = transactionType == .transfer ? selectedToAccount : nil
            
            // Apply new balance impact
            if let newAcc = selectedAccount {
                switch edit.type {
                case .expense: newAcc.balance -= val
                case .income: newAcc.balance += val
                case .transfer:
                    newAcc.balance -= val
                    selectedToAccount?.balance += val
                }
            }
            
            // Handle debt update
            edit.isDebtLinked = isDebtTransaction
            if isDebtTransaction {
                if let existingDebt = edit.linkedDebtEntry {
                    existingDebt.personName = debtPersonName
                    existingDebt.amount = val
                    existingDebt.dueDate = debtDueDate
                } else {
                    let debtType: DebtType = transactionType == .expense ? .lentOut : .borrowed
                    let newDebt = DebtEntry(personName: debtPersonName, amount: val, type: debtType, dueDate: debtDueDate)
                    newDebt.linkedAccountId = selectedAccount?.id
                    edit.linkedDebtEntry = newDebt
                    modelContext.insert(newDebt)
                }
            } else if let existingDebt = edit.linkedDebtEntry {
                modelContext.delete(existingDebt)
                edit.linkedDebtEntry = nil
            }
            
        } else {
            // Create New
            let newTx = Transaction(
                title: finalTitle,
                amount: val,
                type: transactionType,
                date: date,
                note: finalNote,
                account: selectedAccount,
                category: (!isDebtTransaction && !isSplitTransaction && !isReceivingSplit && transactionType != .transfer) ? selectedCategory : nil
            )
            newTx.toAccount = transactionType == .transfer ? selectedToAccount : nil
            newTx.isDebtLinked = isDebtTransaction
            
            if transactionType == .transfer {
                if let goal = selectedGoal {
                    if selectedToAccount?.name == "Goal savings" {
                        goal.savedAmount += val
                        newTx.isGoalLinked = true
                        newTx.linkedGoal = goal
                    } else if selectedAccount?.name == "Goal savings" {
                        goal.savedAmount -= val
                        newTx.isGoalLinked = true
                        newTx.linkedGoal = goal
                    }
                }
            }
            
            if isDebtTransaction {
                let debtType: DebtType = transactionType == .expense ? .lentOut : .borrowed
                let newDebt = DebtEntry(personName: debtPersonName, amount: val, type: debtType, dueDate: debtDueDate)
                newDebt.linkedAccountId = selectedAccount?.id
                newTx.linkedDebtEntry = newDebt
                modelContext.insert(newDebt)
            } else if isSplitTransaction {
                let splitAmount = val / Double(selectedContacts.count + manualFriends.count + 1)
                let group = SplitGroup(title: finalTitle, totalAmount: val, date: date, paidByAccountId: selectedAccount?.id)
                modelContext.insert(group)
                newTx.splitGroup = group
                newTx.isSplit = true
                
                if group.participants == nil { group.participants = [] }
                
                for contact in selectedContacts {
                    let name = contact.givenName + (contact.familyName.isEmpty ? "" : " \(contact.familyName)")
                    let phone = contact.phoneNumbers.first?.value.stringValue ?? ""
                    let participant = SplitParticipant(name: name, shareAmount: splitAmount, phoneNumber: phone, contactIdentifier: contact.identifier)
                    modelContext.insert(participant)
                    group.participants?.append(participant)
                }
                for manualName in manualFriends {
                    let participant = SplitParticipant(name: manualName, shareAmount: splitAmount, phoneNumber: "", contactIdentifier: "")
                    modelContext.insert(participant)
                    group.participants?.append(participant)
                }
            } else if isReceivingSplit {
                if let participant = selectedSplitParticipant {
                    participant.hasPaid = true
                    participant.paidDate = date
                    newTx.splitGroup = selectedSplitGroup
                    newTx.isSplit = true
                }
            }
            
            modelContext.insert(newTx)
            
            // Balance logic
            if let newAcc = selectedAccount {
                switch transactionType {
                case .expense: newAcc.balance -= val
                case .income: newAcc.balance += val
                case .transfer:
                    newAcc.balance -= val
                    selectedToAccount?.balance += val
                }
            }
            HapticManager.success()
        }
        
        do {
            try modelContext.save()
        } catch {
            print("Error saving transaction: \(error)")
        }
        
        dismiss()
    }
}
