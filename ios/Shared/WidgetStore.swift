import Foundation

/// Data that the app and the widget extension share. Compiled into both.
enum WidgetStore {

    /// Both the app and the widget extension need this App Group in their entitlements.
    static let appGroup = "group.in.stockedge.app"

    private static let apiBasePathKey = "widget_api_base_path"
    private static let themeKey = "widget_theme"
    private static let tabKey = "widget_trending_tab"
    private static let typeKeyPrefix = "widget_trending_type_"
    private static let responseKeyPrefix = "widget_response_"
    private static let timeKeyPrefix = "widget_time_"

    private static let defaults = UserDefaults(suiteName: appGroup)

    /// Nil until the app has been opened once after installation.
    static var apiBasePath: String? {
        defaults?.string(forKey: apiBasePathKey)
    }

    static var themeCode: String? {
        defaults?.string(forKey: themeKey)
    }

    /// Returns false when the widgets already use this configuration.
    static func setConfig(apiBasePath: String, themeCode: String?) -> Bool {
        guard let defaults = defaults else { return false }
        var basePath = apiBasePath
        while basePath.hasSuffix("/") {
            basePath.removeLast()
        }
        let isNewBasePath = basePath != self.apiBasePath
        guard isNewBasePath || themeCode != self.themeCode else { return false }

        if isNewBasePath {
            for key in defaults.dictionaryRepresentation().keys
            where key.hasPrefix(responseKeyPrefix) || key.hasPrefix(timeKeyPrefix) {
                defaults.removeObject(forKey: key)
            }
        }
        defaults.set(basePath, forKey: apiBasePathKey)
        defaults.set(themeCode, forKey: themeKey)
        return true
    }

    // Responses are keyed by full URL, so data of one environment is never shown for another.
    static func response(for url: String) -> (body: Data, time: Date)? {
        guard let body = defaults?.data(forKey: responseKeyPrefix + url),
              let time = defaults?.object(forKey: timeKeyPrefix + url) as? Date else { return nil }
        return (body, time)
    }

    static func setResponse(_ body: Data, for url: String) {
        defaults?.set(body, forKey: responseKeyPrefix + url)
        defaults?.set(Date(), forKey: timeKeyPrefix + url)
    }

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
