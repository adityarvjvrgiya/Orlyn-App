import Foundation

struct Formatters {
    
    // MARK: - Currency
    
    static let currencyFormatter: NumberFormatter = {
        let f = NumberFormatter()
        f.numberStyle = .currency
        f.currencyCode = "INR"
        f.currencySymbol = "₹"
        f.maximumFractionDigits = 2
        f.minimumFractionDigits = 0
        return f
    }()
    
    static func formatCurrency(_ value: Double, code: String = "INR") -> String {
        let formatter = NumberFormatter()
        formatter.numberStyle = .currency
        formatter.currencyCode = code
        if code == "INR" {
            formatter.currencySymbol = "₹"
        }
        formatter.maximumFractionDigits = 2
        formatter.minimumFractionDigits = 0
        return formatter.string(from: NSNumber(value: value)) ?? "₹0"
    }
    
    // MARK: - Dates
    
    static let shortDate: DateFormatter = {
        let f = DateFormatter()
        f.dateStyle = .medium
        f.timeStyle = .none
        return f
    }()
    
    static let dayMonth: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "d MMM"
        return f
    }()
    
    static let fullDate: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "d MMMM yyyy"
        return f
    }()
    
    static let monthYear: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "MMMM yyyy"
        return f
    }()
    
    static let timeOnly: DateFormatter = {
        let f = DateFormatter()
        f.dateFormat = "h:mm a"
        return f
    }()
    
    // MARK: - Relative
    
    static let relativeDate: RelativeDateTimeFormatter = {
        let f = RelativeDateTimeFormatter()
        f.unitsStyle = .short
        return f
    }()
    
    static func relativeString(from date: Date) -> String {
        relativeDate.localizedString(for: date, relativeTo: Date())
    }
    
    // MARK: - Numbers
    
    static func formatCompact(_ value: Double) -> String {
        if abs(value) >= 10_000_000 {
            return String(format: "%.1fCr", value / 10_000_000)
        } else if abs(value) >= 100_000 {
            return String(format: "%.1fL", value / 100_000)
        } else if abs(value) >= 1_000 {
            return String(format: "%.1fK", value / 1_000)
        }
        return String(format: "%.0f", value)
    }
}
