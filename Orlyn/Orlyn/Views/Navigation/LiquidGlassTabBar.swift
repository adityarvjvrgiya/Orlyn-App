import SwiftUI

// MARK: - Threads-Style Tab Bar
// Minimal, icon-only, clean line indicator — inspired by Threads by Meta

struct ThreadsTabBar: View {
    @Binding var selectedTab: TabIdentifier
    @Binding var showingIntelligence: Bool
    
    // Only show 4 tabs — the 5th spot is for the AI Sparkle button
    private let tabs: [TabIdentifier] = [.home, .activity, .shared, .analytics]
    
    var body: some View {
        HStack(spacing: 0) {
            ForEach(tabs) { tab in
                tabItem(tab)
            }
            
            sparkleButton
        }
        .background(
            LinearGradient(
                colors: [Color.primary.opacity(0.2), Color.primary.opacity(0.05)],
                startPoint: .top,
                endPoint: .bottom
            )
                .mask(
                    GooeyTabBarIndicator(
                        selectedIndex: tabs.firstIndex(of: selectedTab) ?? 0,
                        tabCount: tabs.count + 1
                    )
                    // Expand the canvas slightly so the heavy blur doesn't get clipped at the edges
                    .padding(.vertical, -15)
                )
        )
        .padding(.horizontal, 4)
        .padding(.vertical, 6)
        .background(
            Capsule()
                .fill(.regularMaterial)
                .shadow(color: Color.black.opacity(0.15), radius: 20, x: 0, y: 10)
        )
        .overlay(
            Capsule()
                .stroke(
                    LinearGradient(
                        colors: [Color.primary.opacity(0.2), Color.primary.opacity(0.02)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    ),
                    lineWidth: 1.5
                )
        )
        .padding(.horizontal, 24)
        .padding(.bottom, 24)
    }
    
    // MARK: - Tab Item
    
    private func tabItem(_ tab: TabIdentifier) -> some View {
        let isSelected = selectedTab == tab
        return Button {
            HapticManager.selection()
            selectedTab = tab
        } label: {
            Image(systemName: isSelected ? tab.selectedIcon : tab.icon)
                .font(.system(size: 24, weight: .regular))
                .foregroundStyle(Color.primary)
                .frame(maxWidth: .infinity, minHeight: 60)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
    
    // MARK: - Sparkle Button
    
    private var sparkleButton: some View {
        Button {
            withAnimation(.spring(response: 0.3, dampingFraction: 0.7)) {
                showingIntelligence = true
            }
            HapticManager.lightTap()
        } label: {
            ZStack {
                Capsule()
                    .fill(Color.orange.opacity(0.1))
                    .frame(width: 64, height: 48)
                
                Image(systemName: "sparkle")
                    .font(.system(size: 24, weight: .regular))
                    .foregroundStyle(Color.orange)
            }
            .frame(maxWidth: .infinity, minHeight: 60)
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Gooey Metaball Indicator

struct GooeyTabBarIndicator: View {
    var selectedIndex: Int
    var tabCount: Int
    var capsuleWidth: CGFloat = 64
    var capsuleHeight: CGFloat = 48
    
    @State private var position1: CGFloat = 0
    @State private var position2: CGFloat = 0
    
    var body: some View {
        GeometryReader { geo in
            let tabWidth = geo.size.width / CGFloat(tabCount)
            let yPos = geo.size.height / 2
            
            Canvas { context, size in
                // The Metaball trick: heavy blur + sharp alpha threshold
                context.addFilter(.alphaThreshold(min: 0.5, color: .black))
                context.addFilter(.blur(radius: 12))
                
                context.drawLayer { ctx in
                    if let symbol = context.resolveSymbol(id: 0) {
                        ctx.draw(symbol, at: CGPoint(x: position1, y: yPos))
                        ctx.draw(symbol, at: CGPoint(x: position2, y: yPos))
                    }
                }
            } symbols: {
                Capsule()
                    .frame(width: capsuleWidth, height: capsuleHeight)
                    .tag(0)
            }
            .onChange(of: selectedIndex) { old, new in
                let targetX = (CGFloat(new) * tabWidth) + (tabWidth / 2)
                
                // The lead circle moves instantly with a tighter spring
                withAnimation(.spring(response: 0.35, dampingFraction: 0.7)) {
                    position1 = targetX
                }
                
                // The trailing circle moves slower, creating the liquid stretching tail
                withAnimation(.spring(response: 0.6, dampingFraction: 0.6)) {
                    position2 = targetX
                }
            }
            .onAppear {
                let startX = (CGFloat(selectedIndex) * tabWidth) + (tabWidth / 2)
                position1 = startX
                position2 = startX
            }
        }
    }
}

#Preview {
    ZStack {
#if os(macOS)
        Color(nsColor: .windowBackgroundColor).ignoresSafeArea()
#else
        Color(uiColor: .systemBackground).ignoresSafeArea()
#endif
        VStack {
            Spacer()
            ThreadsTabBar(
                selectedTab: .constant(.home),
                showingIntelligence: .constant(false)
            )
        }
    }
}
