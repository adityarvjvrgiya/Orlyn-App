import SwiftUI
import SwiftData

struct RenewalsView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \Subscription.renewalDate) private var subscriptions: [Subscription]
    @State private var showingAdd = false
    @State private var subscriptionToEdit: Subscription?
    @State private var selectedFilter = 0 // 0 for Paid, 1 for Trials
    
    private var activeSubscriptions: [Subscription] { subscriptions.filter { $0.isActive } }
    private var totalMonthly: Double {
        activeSubscriptions.reduce(0) { total, sub in
            switch sub.billingCycle {
            case .weekly: return total + sub.amount * 4
            case .monthly: return total + sub.amount
            case .quarterly: return total + sub.amount / 3
            case .yearly: return total + sub.amount / 12
            case .custom: return total + sub.amount
            }
        }
    }
    private var upcomingRenewals: [Subscription] { activeSubscriptions.filter { !$0.isTrial && $0.daysUntilRenewal <= 7 && $0.daysUntilRenewal >= 0 } }
    private var trials: [Subscription] { activeSubscriptions.filter { $0.isTrial } }
    
    private var urgentAlerts: [Subscription] {
        activeSubscriptions.filter { sub in
            if sub.isTrial {
                let d = sub.daysUntilTrialEnd ?? 99
                return d <= 7 && d >= 0
            } else {
                let d = sub.daysUntilRenewal
                return d <= 7 && d >= 0
            }
        }.sorted { ($0.isTrial ? ($0.daysUntilTrialEnd ?? 99) : $0.daysUntilRenewal) < ($1.isTrial ? ($1.daysUntilTrialEnd ?? 99) : $1.daysUntilRenewal) }
    }
    
    private var filteredList: [Subscription] {
        if selectedFilter == 0 {
            return activeSubscriptions.filter { !$0.isTrial }
        } else {
            return activeSubscriptions.filter { $0.isTrial }
        }
    }
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 20) {
                    monthlyCostCard
                    statsRow
                    alertsSection
                    allSubscriptionsSection
                    Spacer(minLength: 100)
                }
                .padding(.top)
            }
            .navigationTitle("Renewals")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
            .toolbar {
                ToolbarItem(placement: .primaryAction) {
                    Button { showingAdd = true } label: { Image(systemName: "plus") }
                }
            }
            .sheet(isPresented: $showingAdd) { AddSubscriptionSheet() }
            .sheet(item: $subscriptionToEdit) { sub in
                AddSubscriptionSheet(subscriptionToEdit: sub)
            }
        }
    }
    
    // MARK: - Monthly Cost
    
    private var monthlyCostCard: some View {
        VStack(spacing: 6) {
            Text("Monthly Subscriptions")
                .font(.subheadline).foregroundColor(.secondary)
            Text("\(Formatters.formatCurrency(totalMonthly))/month")
                .font(.system(size: 36, weight: .bold, design: .rounded))
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 20)
        .frostedGlass(cornerRadius: 24)
        .padding(.horizontal)
    }
    
    // MARK: - Stats Row
    
    private var statsRow: some View {
        HStack(spacing: 16) {
            statCard(title: "Active", value: "\(activeSubscriptions.count)", icon: "checkmark.circle.fill", color: .green)
            statCard(title: "Upcoming", value: "\(upcomingRenewals.count)", icon: "clock.fill", color: .orange)
        }
        .padding(.horizontal)
    }
    
    private func statCard(title: String, value: String, icon: String, color: Color) -> some View {
        VStack(spacing: 4) {
            Image(systemName: icon)
                .font(.title3)
                .foregroundColor(color)
            Text(value)
                .font(.title3).fontWeight(.bold)
            Text(title)
                .font(.caption2).foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 12)
        .frostedGlass(cornerRadius: 16)
    }
    
    // MARK: - Alerts
    
    @ViewBuilder
    private var alertsSection: some View {
        if !urgentAlerts.isEmpty {
            VStack(alignment: .leading, spacing: 12) {
                Text("Alerts")
                    .font(.title3).fontWeight(.bold).padding(.horizontal)
                ForEach(urgentAlerts) { sub in
                    if sub.isTrial {
                        TrialRow(subscription: sub, isUrgent: true)
                            .padding(.horizontal)
                            .contextMenu {
                                Button { subscriptionToEdit = sub } label: { Label("Edit", systemImage: "pencil") }
                                Button(role: .destructive) { modelContext.delete(sub) } label: { Label("Delete", systemImage: "trash") }
                            }
                    } else {
                        SubscriptionRow(subscription: sub, showCountdown: true)
                            .padding(.horizontal)
                            .contextMenu {
                                Button { subscriptionToEdit = sub } label: { Label("Edit", systemImage: "pencil") }
                                Button(role: .destructive) { modelContext.delete(sub) } label: { Label("Delete", systemImage: "trash") }
                            }
                    }
                }
            }
        }
    }
    
    // MARK: - All Subscriptions
    
    @ViewBuilder
    private var allSubscriptionsSection: some View {
        VStack(alignment: .leading, spacing: 16) {
            Text("Subscriptions")
                .font(.title3).fontWeight(.bold).padding(.horizontal)
                
            Picker("Filter", selection: $selectedFilter) {
                Text("Paid").tag(0)
                Text("Trials").tag(1)
            }
            .pickerStyle(.segmented)
            .padding(.horizontal)
            
            if filteredList.isEmpty {
                emptyState
            } else {
                ForEach(filteredList) { sub in
                    if sub.isTrial {
                        TrialRow(subscription: sub, isUrgent: false)
                            .padding(.horizontal)
                            .contextMenu {
                                Button { subscriptionToEdit = sub } label: { Label("Edit", systemImage: "pencil") }
                                Button(role: .destructive) { modelContext.delete(sub) } label: { Label("Delete", systemImage: "trash") }
                            }
                    } else {
                        SubscriptionRow(subscription: sub, showCountdown: sub.daysUntilRenewal <= 7)
                            .padding(.horizontal)
                            .contextMenu {
                                Button { subscriptionToEdit = sub } label: { Label("Edit", systemImage: "pencil") }
                                Button(role: .destructive) { modelContext.delete(sub) } label: { Label("Delete", systemImage: "trash") }
                            }
                    }
                }
            }
        }
    }
    
    private var emptyState: some View {
        VStack(spacing: 12) {
            Image(systemName: "arrow.triangle.2.circlepath")
                .font(.system(size: 40)).foregroundColor(.secondary)
            Text(selectedFilter == 0 ? "No paid subscriptions" : "No active trials")
                .font(.subheadline).foregroundColor(.secondary)
        }
        .frame(maxWidth: .infinity, alignment: .center)
        .padding(.vertical, 60)
    }
}

// MARK: - Subscription Row

struct SubscriptionRow: View {
    let subscription: Subscription
    let showCountdown: Bool
    
    var body: some View {
        HStack(spacing: 14) {
            iconView
            nameView
            Spacer()
            amountView
        }
        .padding()
        .frostedGlass(cornerRadius: 16)
    }
    
    private var iconView: some View {
        let color = Color(hex: subscription.colorHex)
        return GlassIconBadge(icon: subscription.icon, color: color, size: 40)
    }
    
    private var nameView: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(subscription.name).font(.subheadline).fontWeight(.medium)
            Text(subscription.billingCycle.rawValue)
                .font(.caption2).foregroundColor(.secondary)
        }
    }
    
    private var amountView: some View {
        VStack(alignment: .trailing, spacing: 2) {
            Text(Formatters.formatCurrency(subscription.amount))
                .font(.subheadline).fontWeight(.bold)
            if showCountdown {
                Text("\(subscription.daysUntilRenewal)d left")
                    .font(.caption2).fontWeight(.bold).foregroundColor(.orange)
            }
        }
    }
}

struct TrialRow: View {
    let subscription: Subscription
    var isUrgent: Bool = false
    
    var body: some View {
        HStack {
            let color = isUrgent ? Color.orange : Color(hex: subscription.colorHex)
            GlassIconBadge(icon: isUrgent ? "clock.badge.exclamationmark" : "gift.fill", color: color, size: 40)
                
            VStack(alignment: .leading, spacing: 2) {
                Text(subscription.name).font(.subheadline).fontWeight(.medium)
                if let days = subscription.daysUntilTrialEnd {
                    Text("Trial ends in \(days) days")
                        .font(.caption2).foregroundColor(isUrgent ? .orange : .secondary)
                }
            }
            Spacer()
        }
        .padding()
        .frostedGlass(cornerRadius: 16)
    }
}

// MARK: - Add Subscription

struct AddSubscriptionSheet: View {
    @Environment(\.modelContext) private var modelContext
    @Environment(\.dismiss) private var dismiss
    
    @State private var name = ""
    @State private var amount = ""
    @State private var billingCycle: BillingCycle = .monthly
    @State private var renewalDate = Date()
    @State private var isTrial = false
    @State private var trialEndDate = Date()
    @State private var url = ""
    @State private var notes = ""
    
    var subscriptionToEdit: Subscription?
    
    var body: some View {
        NavigationStack {
            Form {
                mainSection
                trialSection
                extraSection
            }
            .navigationTitle(subscriptionToEdit == nil ? "Add Subscription" : "Edit Subscription")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.inline)
            #endif
            .onAppear {
                if let sub = subscriptionToEdit {
                    name = sub.name
                    amount = String(sub.amount)
                    billingCycle = sub.billingCycle
                    renewalDate = sub.renewalDate
                    isTrial = sub.isTrial
                    if let tEnd = sub.trialEndDate { trialEndDate = tEnd }
                    url = sub.url
                    notes = sub.notes
                }
            }
            .toolbar {
                ToolbarItem(placement: .cancellationAction) { Button("Cancel") { dismiss() } }
                ToolbarItem(placement: .confirmationAction) {
                    Button("Save") { saveSubscription() }
                        .disabled(name.isEmpty || amount.isEmpty)
                }
            }
        }
        .presentationDetents([.medium, .large])
    }
    
    private var mainSection: some View {
        Section {
            TextField("Subscription Name", text: $name)
            HStack {
                Text("₹")
                TextField("Amount", text: $amount).keyboardType(.decimalPad)
            }
            Picker("Billing Cycle", selection: $billingCycle) {
                ForEach(BillingCycle.allCases) { cycle in
                    Text(cycle.rawValue).tag(cycle)
                }
            }
            DatePicker("Next Renewal", selection: $renewalDate, displayedComponents: .date)
        }
    }
    
    private var trialSection: some View {
        Section("Trial") {
            Toggle("Is Trial", isOn: $isTrial)
            if isTrial {
                DatePicker("Trial Ends", selection: $trialEndDate, displayedComponents: .date)
            }
        }
    }
    
    private var extraSection: some View {
        Section("Extra") {
            TextField("URL (optional)", text: $url).keyboardType(.URL)
            TextField("Notes", text: $notes, axis: .vertical).lineLimit(3)
        }
    }
    
    private func saveSubscription() {
        guard let amt = Double(amount) else { return }
        
        if let sub = subscriptionToEdit {
            sub.name = name
            sub.amount = amt
            sub.billingCycle = billingCycle
            sub.renewalDate = renewalDate
            sub.isTrial = isTrial
            sub.trialEndDate = isTrial ? trialEndDate : nil
            sub.url = url
            sub.notes = notes
        } else {
            let sub = Subscription(
                name: name, amount: amt, billingCycle: billingCycle,
                renewalDate: renewalDate, isTrial: isTrial,
                trialEndDate: isTrial ? trialEndDate : nil, url: url, notes: notes
            )
            modelContext.insert(sub)
        }
        
        HapticManager.success()
        dismiss()
    }
}
