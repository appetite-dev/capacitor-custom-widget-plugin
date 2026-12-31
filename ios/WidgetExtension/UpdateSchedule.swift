import Foundation

/// Tells when a widget has to download next. iOS decides the real moment, and may do it later.
/// Holidays of the exchange are not known here, they count as normal weekdays.
enum UpdateSchedule {

    private static let stocksInterval: TimeInterval = 5 * 60
    private static let fiiDiiRetryInterval: TimeInterval = 30 * 60
    private static let marketOpen = DateComponents(hour: 9, minute: 15)
    private static let marketClose = DateComponents(hour: 15, minute: 30)
    private static let fiiDiiStart = DateComponents(hour: 16, minute: 0)

    private static let india: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(identifier: "Asia/Kolkata") ?? .current
        return calendar
    }()

    /// Every 5 minutes while the market is open, with the last update when it closes.
    static func nextStocksUpdate(after now: Date = Date()) -> Date {
        let close = today(marketClose, now)
        if !india.isDateInWeekend(now), now >= today(marketOpen, now), now < close {
            return min(now.addingTimeInterval(stocksInterval), close)
        }
        return nextStart(marketOpen, after: now)
    }

    /// Once a day. The time at which the figures are published differs, so this looks for them from
    /// 4 pm until midnight, and stops when they are there.
    /// - Parameter figuresDate: "yyyy-MM-dd…", the day of the figures that the widget has
    static func nextFiiDiiUpdate(figuresDate: String?, after now: Date = Date()) -> Date {
        let day = india.dateComponents([.year, .month, .day], from: now)
        let todayText = String(format: "%04d-%02d-%02d", day.year ?? 0, day.month ?? 0, day.day ?? 0)
        let hasFigures = String((figuresDate ?? "").prefix(10)) >= todayText
        if !hasFigures, !india.isDateInWeekend(now), now >= today(fiiDiiStart, now) {
            return now.addingTimeInterval(fiiDiiRetryInterval)
        }
        return nextStart(fiiDiiStart, after: now)
    }

    /// The first download failed, so the widget is empty. Tries again soon, also outside market time.
    static func retryWithoutData(after now: Date = Date()) -> Date {
        now.addingTimeInterval(stocksInterval)
    }

    private static func today(_ time: DateComponents, _ now: Date) -> Date {
        india.date(bySettingHour: time.hour ?? 0, minute: time.minute ?? 0, second: 0, of: now) ?? now
    }

    private static func nextStart(_ start: DateComponents, after now: Date) -> Date {
        var next = now
        repeat {
            guard let date = india.nextDate(after: next, matching: start, matchingPolicy: .nextTime) else {
                return now.addingTimeInterval(fiiDiiRetryInterval)
            }
            next = date
        } while india.isDateInWeekend(next)
        return next
    }
}
