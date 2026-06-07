import SwiftUI
import SwiftData

struct SharedView: View {
    @Environment(\.modelContext) private var modelContext
    @Query(sort: \SplitGroup.date, order: .reverse) private var splitGroups: [SplitGroup]
    @Query(sort: \Account.name) private var accounts: [Account]
    
    @State private var expandedGroupId: UUID?
    
    @State private var showAccountPicker = false
    @State private var participantToPay: SplitParticipant?
    
    private var totalPendingAmount: Double {
        splitGroups.reduce(0) { $0 + $1.pendingAmount }
    }
    
    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    if splitGroups.isEmpty {
                        emptyState
                    } else {
                        pendingSharesCard
                        
                        Text("Shares")
                            .font(.title3)
                            .fontWeight(.bold)
                            .frame(maxWidth: .infinity, alignment: .leading)
                            .padding(.horizontal)
                            .padding(.top, 8)
                        
                        ForEach(splitGroups) { group in
                            SplitGroupCard(
                                group: group,
                                isExpanded: expandedGroupId == group.id,
                                onToggle: { toggleExpand(group.id) },
                                onPay: { p in
                                    participantToPay = p
                                    showAccountPicker = true
                                }
                            )
                            .padding(.horizontal)
                        }
                    }
                    Spacer(minLength: 100)
                }
                .padding(.top)
            }
            .navigationTitle("Shared")
            #if os(iOS)
            .navigationBarTitleDisplayMode(.large)
            #endif
            .confirmationDialog("Which account received this money?", isPresented: $showAccountPicker, titleVisibility: .visible) {
                ForEach(accounts) { account in
                    Button(account.name) {
                        markPaidAndLogIncome(account: account)
                    }
                }
                Button("Cancel", role: .cancel) {
                    participantToPay = nil
                }
            } message: {
                if let p = participantToPay {
                    Text("Logging \(Formatters.formatCurrency(p.shareAmount)) from \(p.name)")
                }
            }
        }
    }
    
    private func markPaidAndLogIncome(account: Account) {
        guard let p = participantToPay, let group = p.splitGroup else { return }
        
        p.hasPaid = true
        p.paidDate = Date()
        
        // Log Income Transaction
        let newTx = Transaction(
            title: "Split share from \(p.name) (\(group.title))",
            amount: p.shareAmount,
            type: .income,
            date: Date(),
            note: "Automatic split settlement",
            account: account,
            category: nil
        )
        newTx.isSplit = true
        newTx.splitGroup = group
        
        account.balance += p.shareAmount
        modelContext.insert(newTx)
        
        HapticManager.success()
        participantToPay = nil
    }
    
    private var emptyState: some View {
        VStack(spacing: 12) {
            Image(systemName: "person.2.fill")
                .font(.system(size: 50)).foregroundColor(.secondary)
            Text("No shared expenses")
                .font(.title3).foregroundColor(.secondary)
            Text("Split an expense while logging a transaction\nusing the \"Split this\" toggle")
                .font(.subheadline).foregroundColor(.secondary)
                .multilineTextAlignment(.center)
        }
        .padding(.vertical, 80)
    }
    
    private var pendingSharesCard: some View {
        VStack(spacing: 6) {
            Text("TOTAL PENDING SHARES")
                .font(.subheadline).fontWeight(.bold).foregroundColor(.secondary)
            Text(Formatters.formatCurrency(totalPendingAmount))
                .font(.system(size: 36, weight: .bold, design: .rounded))
        }
        .frame(maxWidth: .infinity)
        .padding(.vertical, 20)
        .frostedGlass(cornerRadius: 24)
        .padding(.horizontal)
    }
    
    private func toggleExpand(_ id: UUID) {
        withAnimation(.spring(response: 0.3, dampingFraction: 0.8)) {
            expandedGroupId = expandedGroupId == id ? nil : id
        }
    }
}

// MARK: - Split Group Card

struct SplitGroupCard: View {
    let group: SplitGroup
    let isExpanded: Bool
    let onToggle: () -> Void
    var onPay: ((SplitParticipant) -> Void)?
    
    var body: some View {
        VStack(spacing: 0) {
            headerButton
            if isExpanded {
                expandedContent
            }
        }
        .frostedGlass(cornerRadius: 16)
    }
    
    private var headerButton: some View {
        Button(action: onToggle) {
            HStack(spacing: 14) {
                GlassIconBadge(icon: "person.2.fill", color: .blue, size: 40)
                
                VStack(alignment: .leading, spacing: 3) {
                    Text(group.title).font(.subheadline).fontWeight(.medium)
                    Text(Formatters.dayMonth.string(from: group.date))
                        .font(.caption2).foregroundColor(.secondary)
                }
                
                Spacer()
                
                VStack(alignment: .trailing, spacing: 3) {
                    Text(Formatters.formatCurrency(group.totalAmount))
                        .font(.subheadline).fontWeight(.bold)
                    Text("\(group.paidCount)/\(group.totalParticipants) paid")
                        .font(.caption2)
                        .foregroundColor(group.paidCount == group.totalParticipants ? .green : .orange)
                }
                
                Image(systemName: "chevron.right")
                    .font(.caption).foregroundColor(.secondary)
                    .rotationEffect(.degrees(isExpanded ? 90 : 0))
            }
            .padding()
        }
        .buttonStyle(.plain)
    }
    
    @ViewBuilder
    private var expandedContent: some View {
        Divider().padding(.horizontal)
        
        if let participants = group.participants {
            ForEach(participants) { participant in
                ParticipantRow(participant: participant, onPay: {
                    onPay?(participant)
                })
            }
            
            NavigationLink {
                SplitTicketView(group: group)
            } label: {
                Label("Generate Tickets", systemImage: "ticket.fill")
                    .font(.subheadline).fontWeight(.medium)
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
            }
            .padding(.horizontal).padding(.bottom, 8)
        }
    }
}

// MARK: - Participant Row

struct ParticipantRow: View {
    let participant: SplitParticipant
    var onPay: (() -> Void)?
    
    var body: some View {
        HStack(spacing: 12) {
            statusCircle
            nameColumn
            Spacer()
            Text(Formatters.formatCurrency(participant.shareAmount))
                .font(.caption).fontWeight(.bold)
            payButton
        }
        .padding(.horizontal).padding(.vertical, 8)
    }
    
    private var statusCircle: some View {
        let color: Color = participant.hasPaid ? .green : .orange
        return GlassIconBadge(icon: participant.hasPaid ? "checkmark" : "person.fill", color: color, size: 32)
    }
    
    private var nameColumn: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(participant.name).font(.caption).fontWeight(.medium)
            if !participant.phoneNumber.isEmpty {
                Text(participant.phoneNumber).font(.caption2).foregroundColor(.secondary)
            }
        }
    }
    
    @ViewBuilder
    private var payButton: some View {
        if !participant.hasPaid {
            Button("Paid") {
                if let onPay = onPay {
                    onPay()
                } else {
                    participant.hasPaid = true
                    participant.paidDate = Date()
                    HapticManager.success()
                }
            }
            .font(.caption2).fontWeight(.bold)
            .foregroundColor(.white)
            .padding(.horizontal, 8).padding(.vertical, 4)
            .background(Color.green).cornerRadius(6)
        } else {
            Image(systemName: "checkmark.circle.fill").foregroundColor(.green)
        }
    }
}

// MARK: - Split Ticket View

struct SplitTicketView: View {
    let group: SplitGroup
    
    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                if let participants = group.participants {
                    ForEach(participants) { participant in
                        TicketCard(group: group, participant: participant)
                    }
                }
            }
            .padding()
        }
        .navigationTitle("Tickets")
        #if os(iOS)
        .navigationBarTitleDisplayMode(.inline)
        #endif
    }
}

struct TicketCard: View {
    let group: SplitGroup
    let participant: SplitParticipant
#if os(macOS)
    @State private var renderedImage: NSImage?
#else
    @State private var renderedImage: UIImage?
#endif
    
    var body: some View {
        ticketView
            .overlay(alignment: .topTrailing) {
                if let renderedImage {
#if os(macOS)
                    ShareLink(item: Image(nsImage: renderedImage), preview: SharePreview("Orlyn Ticket", image: Image(nsImage: renderedImage))) {
                        Image(systemName: "square.and.arrow.up.circle.fill")
                            .font(.system(size: 30))
                            .symbolRenderingMode(.hierarchical)
                            .foregroundColor(participant.hasPaid ? .green : .orange)
                    }
                    .padding(12)
#else
                    ShareLink(item: Image(uiImage: renderedImage), preview: SharePreview("Orlyn Ticket", image: Image(uiImage: renderedImage))) {
                        Image(systemName: "square.and.arrow.up.circle.fill")
                            .font(.system(size: 30))
                            .symbolRenderingMode(.hierarchical)
                            .foregroundColor(participant.hasPaid ? .green : .orange)
                    }
                    .padding(12)
#endif
                }
            }
            .padding(.horizontal, 16)
            .padding(.vertical, 12)
            .onAppear { renderTicket() }
    }
    
    private var ticketView: some View {
        let tintColor = participant.hasPaid ? Color.green : Color.orange
        
        return HStack(spacing: 0) {
            // Left Side (Main Body)
            VStack(alignment: .leading, spacing: 12) {
                Text(Formatters.formatCurrency(participant.shareAmount))
                    .font(.system(size: 46, weight: .black, design: .rounded))
                    .foregroundColor(tintColor)
                    .lineLimit(1)
                    .minimumScaleFactor(0.5)
                
                VStack(alignment: .leading, spacing: 8) {
                    pill(title: "EVENT", value: group.title, color: tintColor, allowWrap: true)
                    
                    HStack(spacing: 8) {
                        pill(title: "TOTAL", value: Formatters.formatCurrency(group.totalAmount), color: tintColor)
                        pill(title: "DATE", value: Formatters.dayMonth.string(from: group.date), color: tintColor)
                    }
                }
            }
            .padding(.horizontal, 24)
            .padding(.vertical, 20)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            
            // Perforated Line
            Line()
                .stroke(style: StrokeStyle(lineWidth: 2, dash: [6, 6]))
                .frame(width: 2)
                .foregroundColor(tintColor.opacity(0.4))
                .padding(.vertical, 16)
            
            // Right Side (Stub)
            HStack(spacing: 12) {
                Text(participant.name.uppercased())
                    .font(.caption).fontWeight(.black)
                    .foregroundColor(.primary)
                    .tracking(2)
                    .rotationEffect(.degrees(-90))
                    .fixedSize()
                
                Image(systemName: "barcode")
                    .resizable()
                    .scaledToFit()
                    .frame(width: 28)
                    .foregroundColor(tintColor)
                    .rotationEffect(.degrees(-90))
            }
            .frame(width: 90)
            .padding(.vertical, 20)
            .frame(maxHeight: .infinity)
        }
        .frame(minHeight: 160)
        .background(
            ZStack {
                tintColor.opacity(0.15)
                Rectangle().fill(.ultraThinMaterial)
                tintColor.opacity(0.1)
                
                // Realistic Fibrous Paper Texture
                Canvas { context, size in
                    // Fibers for roughness
                    for _ in 0...800 {
                        let x = CGFloat.random(in: 0...size.width)
                        let y = CGFloat.random(in: 0...size.height)
                        let length = CGFloat.random(in: 2...10)
                        let angle = CGFloat.random(in: 0...(2 * .pi))
                        
                        var path = Path()
                        path.move(to: CGPoint(x: x, y: y))
                        path.addLine(to: CGPoint(x: x + cos(angle) * length, y: y + sin(angle) * length))
                        
                        let isLight = Bool.random()
                        context.stroke(path, with: .color(isLight ? .white.opacity(0.3) : .black.opacity(0.15)), lineWidth: 0.5)
                    }
                    
                    // Speckles for thickness/grain
                    for _ in 0...1500 {
                        let x = CGFloat.random(in: 0...size.width)
                        let y = CGFloat.random(in: 0...size.height)
                        context.fill(Path(CGRect(x: x, y: y, width: 1, height: 1)), with: .color(.black.opacity(0.06)))
                    }
                }
                .blendMode(.overlay)
            }
        )
        .clipShape(TicketShape())
        .overlay(
            TicketShape()
                .stroke(tintColor.opacity(0.4), lineWidth: 1)
        )
        .shadow(color: tintColor.opacity(0.3), radius: 15, y: 8)
    }
    
    private func pill(title: String, value: String, color: Color, allowWrap: Bool = false) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).font(.system(size: 9, weight: .bold)).foregroundColor(color.opacity(0.8))
            Text(value)
                .font(.caption2).fontWeight(.black).foregroundColor(.primary)
                .lineLimit(allowWrap ? nil : 1)
                .fixedSize(horizontal: false, vertical: allowWrap)
        }
        .padding(.horizontal, 10)
        .padding(.vertical, 6)
        .background(color.opacity(0.15))
        .cornerRadius(8)
    }
    
    @MainActor
    private func renderTicket() {
        let tintColor = participant.hasPaid ? Color.green : Color.orange
        
        let renderView = ZStack {
            // Vibrant gradient background
            LinearGradient(
                colors: [tintColor.opacity(0.4), tintColor.opacity(0.9)],
                startPoint: .topLeading,
                endPoint: .bottomTrailing
            )
            
            // Subtle noise/paper texture
            Canvas { context, size in
                for _ in 0...5000 {
                    let x = CGFloat.random(in: 0...size.width)
                    let y = CGFloat.random(in: 0...size.height)
                    context.fill(Path(CGRect(x: x, y: y, width: 1.5, height: 1.5)), with: .color(.white.opacity(0.15)))
                    context.fill(Path(CGRect(x: x, y: y, width: 1.5, height: 1.5)), with: .color(.black.opacity(0.05)))
                }
            }
            .blendMode(.overlay)
            
            // The ticket itself
            ticketView
                .frame(width: 360)
                .shadow(color: .black.opacity(0.25), radius: 25, y: 15)
        }
        .frame(width: 420, height: 260) // Canvas size with padding around ticket
        .environment(\.colorScheme, .light)
            
        let renderer = ImageRenderer(content: renderView)
        renderer.scale = 3.0
#if os(macOS)
        if let nsImage = renderer.nsImage {
            self.renderedImage = nsImage
        }
#else
        if let uiImage = renderer.uiImage {
            self.renderedImage = uiImage
        }
#endif
    }
}

struct Line: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        path.move(to: CGPoint(x: 0, y: 0))
        path.addLine(to: CGPoint(x: 0, y: rect.height))
        return path
    }
}

struct TicketShape: Shape {
    func path(in rect: CGRect) -> Path {
        var path = Path()
        let cornerRadius: CGFloat = 16
        let cutoutRadius: CGFloat = 12
        let dividerX: CGFloat = rect.width - 91 // 90 width stub + 1 for line center
        
        path.move(to: CGPoint(x: cornerRadius, y: 0))
        
        // Top Cutout
        path.addLine(to: CGPoint(x: dividerX - cutoutRadius, y: 0))
        path.addArc(center: CGPoint(x: dividerX, y: 0), radius: cutoutRadius, startAngle: .degrees(180), endAngle: .degrees(0), clockwise: true)
        
        // Top-Right corner
        path.addLine(to: CGPoint(x: rect.width - cornerRadius, y: 0))
        path.addArc(center: CGPoint(x: rect.width - cornerRadius, y: cornerRadius), radius: cornerRadius, startAngle: .degrees(270), endAngle: .degrees(360), clockwise: false)
        
        // Bottom-Right corner
        path.addLine(to: CGPoint(x: rect.width, y: rect.height - cornerRadius))
        path.addArc(center: CGPoint(x: rect.width - cornerRadius, y: rect.height - cornerRadius), radius: cornerRadius, startAngle: .degrees(0), endAngle: .degrees(90), clockwise: false)
        
        // Bottom Cutout
        path.addLine(to: CGPoint(x: dividerX + cutoutRadius, y: rect.height))
        path.addArc(center: CGPoint(x: dividerX, y: rect.height), radius: cutoutRadius, startAngle: .degrees(360), endAngle: .degrees(180), clockwise: true)
        
        // Bottom-Left corner
        path.addLine(to: CGPoint(x: cornerRadius, y: rect.height))
        path.addArc(center: CGPoint(x: cornerRadius, y: rect.height - cornerRadius), radius: cornerRadius, startAngle: .degrees(90), endAngle: .degrees(180), clockwise: false)
        
        // Top-Left corner
        path.addLine(to: CGPoint(x: 0, y: cornerRadius))
        path.addArc(center: CGPoint(x: cornerRadius, y: cornerRadius), radius: cornerRadius, startAngle: .degrees(180), endAngle: .degrees(270), clockwise: false)
        
        path.closeSubpath()
        return path
    }
}
