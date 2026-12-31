import UIKit

/// Tabs of the trending stocks widget, in the same order as in the markets dashboard.
enum TrendingTab: Int, CaseIterable {
    case priceMovers
    case volumeShockers
    case week52HighLow
    case allTimeHighLow

    /// The selected tab. Before iOS 17 it is always the first, because a widget cannot switch tabs there.
    static var selected: TrendingTab {
        if #available(iOS 17.0, *) {
            return TrendingTab(rawValue: WidgetStore.trendingTab) ?? .priceMovers
        }
        return .priceMovers
    }

    var name: String {
        switch self {
        case .priceMovers: return "Price Movers"
        case .volumeShockers: return "Volume Shockers"
        case .week52HighLow: return "52 Week High Low"
        case .allTimeHighLow: return "All Time High Low"
        }
    }

    /// Names of type 1 and type 2 of the API, or nil when the tab has no types.
    var typeNames: (first: String, second: String)? {
        switch self {
        case .priceMovers: return ("Gainers", "Losers")
        case .volumeShockers: return nil
        case .week52HighLow, .allTimeHighLow: return ("High", "Low")
        }
    }

    /// Section of the trending stocks page. Also the name of the tab in analytics.
    var section: String {
        switch self {
        case .priceMovers: return "price-movers"
        case .volumeShockers: return "volume-shockers"
        case .week52HighLow: return "52-week-high-low"
        case .allTimeHighLow: return "all-time-high-low"
        }
    }

    /// Page of the app with the full list.
    var route: String {
        "/trending-stocks?section=" + section
    }

    func path(type: Int) -> String {
        let api = "/Api/MarketHomeDashboardApi/"
        switch self {
        case .priceMovers: return api + "GetTopPriceMovers?lang=\(WidgetAPI.lang)&gainerLosersTypeEnum=\(type)"
        case .volumeShockers: return api + "GetTopVolumeShockers?lang=\(WidgetAPI.lang)"
        case .week52HighLow: return api + "GetTop52WeekHighLow?lang=\(WidgetAPI.lang)&weeks52TypeEnum=\(type)"
        case .allTimeHighLow: return api + "GetLatestAllTimeHighLow?lang=\(WidgetAPI.lang)&highLowTypeEnum=\(type)"
        }
    }
}

/// Decides which tabs are on screen. Widgets cannot scroll, so when the names do not fit on one line
/// only the tabs around the selected one are shown, with arrows to the others.
struct TabStrip {
    static let fontSize: CGFloat = 12
    static let tabPadding: CGFloat = 6
    static let arrowWidth: CGFloat = 28

    let tabs: [TrendingTab]
    /// The nearest tab before and after the ones on screen, or nil when there is none.
    let previous: TrendingTab?
    let next: TrendingTab?

    init(selected: TrendingTab, availableWidth: CGFloat) {
        let all = TrendingTab.allCases
        let font = UIFont.boldSystemFont(ofSize: TabStrip.fontSize) // like the selected tab
        let widths = all.map { tab in
            ceil((tab.name as NSString).size(withAttributes: [.font: font]).width) + 2 * TabStrip.tabPadding
        }
        func fits(_ first: Int, _ last: Int) -> Bool {
            let arrows = (first > 0 ? 1 : 0) + (last < all.count - 1 ? 1 : 0)
            return widths[first...last].reduce(0, +) + CGFloat(arrows) * TabStrip.arrowWidth <= availableWidth
        }

        var first = 0
        var last = all.count - 1
        if !fits(first, last) {
            first = selected.rawValue
            last = first
            while last + 1 < all.count && fits(first, last + 1) {
                last += 1
            }
            while first > 0 && fits(first - 1, last) {
                first -= 1
            }
        }
        tabs = Array(all[first...last])
        previous = first > 0 ? all[first - 1] : nil
        next = last < all.count - 1 ? all[last + 1] : nil
    }
}
