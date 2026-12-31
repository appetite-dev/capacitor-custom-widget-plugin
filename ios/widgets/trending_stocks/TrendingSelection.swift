import Foundation

/// Remembers the selected tab, and the type on each tab.
extension WidgetStore {
    private static let tabKey = "widget_trending_tab"
    private static let typeKeyPrefix = "widget_trending_type_"

    static var trendingTab: Int {
        get { defaults?.integer(forKey: tabKey) ?? 0 }
        set { defaults?.set(newValue, forKey: tabKey) }
    }

    /// 1 = Gainers / High, 2 = Losers / Low. These are the enum values used by the API.
    static func trendingType(tab: Int) -> Int {
        defaults?.integer(forKey: typeKeyPrefix + String(tab)) == 2 ? 2 : 1
    }

    static func setTrendingType(_ type: Int, tab: Int) {
        defaults?.set(type, forKey: typeKeyPrefix + String(tab))
    }
}
