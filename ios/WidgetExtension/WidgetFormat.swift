import Foundation

enum WidgetFormat {

    private static let india = Locale(identifier: "en_IN")

    static func number(_ value: Double, decimals: Int = 2) -> String {
        let formatter = NumberFormatter()
        formatter.locale = india
        formatter.numberStyle = .decimal
        formatter.minimumFractionDigits = decimals
        formatter.maximumFractionDigits = decimals
        return formatter.string(from: NSNumber(value: value)) ?? "-"
    }

    static func signed(_ value: Double) -> String {
        (value > 0 ? "+" : "") + number(value)
    }

    /// Formats an API date such as 2026-12-29T00:00:00.
    static func apiDate(_ value: String) -> String {
        let parser = DateFormatter()
        parser.locale = Locale(identifier: "en_US_POSIX")
        parser.dateFormat = "yyyy-MM-dd"
        guard let date = parser.date(from: String(value.prefix(10))) else { return "" }
        return format(date, "EEE, d MMM yyyy")
    }

    static func time(_ date: Date) -> String {
        format(date, "d MMM, h:mm a")
    }

    private static func format(_ date: Date, _ pattern: String) -> String {
        let formatter = DateFormatter()
        formatter.locale = india
        formatter.dateFormat = pattern
        return formatter.string(from: date)
    }
}
