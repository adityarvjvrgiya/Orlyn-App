import SwiftUI

// MARK: - Frosted Glass Card Modifier
/// A neutral frosted glass card with depth, blur, and subtle border.
/// Use for: account cards, finance hub cards, insight rows, generic containers.
struct FrostedGlassModifier: ViewModifier {
    var cornerRadius: CGFloat = 20
    
    func body(content: Content) -> some View {
        content
            .background(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .fill(Color.systemBackground)
                    .shadow(color: .black.opacity(0.08), radius: 4, x: 0, y: 2)
            )
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .stroke(
                        LinearGradient(
                            colors: [Color.primary.opacity(0.1), Color.primary.opacity(0.02)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: 1.0
                    )
            )
    }
}

// MARK: - Tinted Glass Modifier
/// A colored, translucent, refractive glass card with depth.
/// Use for: colored indicators, accent cards, status badges, icons.
struct TintedGlassModifier: ViewModifier {
    let tint: Color
    var cornerRadius: CGFloat = 20
    var intensity: Double = 0.15
    
    func body(content: Content) -> some View {
        content
            .background(
                ZStack {
                    RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                        .fill(Color.systemBackground)
                    RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                        .fill(tint.opacity(intensity))
                }
                .shadow(color: tint.opacity(0.15), radius: 5, x: 0, y: 3)
            )
            .overlay(
                RoundedRectangle(cornerRadius: cornerRadius, style: .continuous)
                    .stroke(
                        LinearGradient(
                            colors: [tint.opacity(0.5), tint.opacity(0.1)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: 0.8
                    )
            )
    }
}

// MARK: - Glass Icon Badge
/// A small tinted glass circle for icons.
struct GlassIconBadge: View {
    let icon: String
    let color: Color
    var size: CGFloat = 36
    
    var body: some View {
        Image(systemName: icon)
            .font(.system(size: size * 0.44, weight: .semibold))
            .foregroundStyle(color)
            .frame(width: size, height: size)
            .background(
                Circle()
                    .fill(.ultraThinMaterial)
                    .overlay(Circle().fill(color.opacity(0.15)))
                    .shadow(color: color.opacity(0.25), radius: 6, y: 3)
            )
            .overlay(
                Circle()
                    .stroke(
                        LinearGradient(
                            colors: [color.opacity(0.5), color.opacity(0.1)],
                            startPoint: .topLeading,
                            endPoint: .bottomTrailing
                        ),
                        lineWidth: 0.6
                    )
            )
    }
}

// MARK: - View Extensions

extension View {
    /// Applies a frosted glass card background.
    func frostedGlass(cornerRadius: CGFloat = 20) -> some View {
        modifier(FrostedGlassModifier(cornerRadius: cornerRadius))
    }
    
    /// Applies a tinted glass card background with a color overlay.
    func tintedGlass(_ tint: Color, cornerRadius: CGFloat = 20, intensity: Double = 0.15) -> some View {
        modifier(TintedGlassModifier(tint: tint, cornerRadius: cornerRadius, intensity: intensity))
    }
}
