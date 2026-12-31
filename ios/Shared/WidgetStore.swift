import Foundation

/// Data that the app and the widget extension share. Compiled into both.
enum WidgetStore {

    /// Both the app and the widget extension need this App Group in their entitlements.
    static let appGroup = "group.in.stockedge.app"

    private static let apiBasePathKey = "widget_api_base_path"
    private static let langKey = "widget_lang"
    private static let themeKey = "widget_theme"
    private static let colorsKey = "widget_colors"
    private static let appIconKey = "widget_app_icon"
    private static let tabKey = "widget_trending_tab"
    private static let typeKeyPrefix = "widget_trending_type_"
    private static let responseKeyPrefix = "widget_response_"
    private static let timeKeyPrefix = "widget_time_"

    private static let eventsKey = "widget_events"
    private static let installedKey = "widget_installed"
    private static let maxEvents = 200 // for users who do not open the app for long

    private static let defaultLang = "en"

    private static let defaults = UserDefaults(suiteName: appGroup)

    /// Nil until the app has been opened once after installation.
    static var apiBasePath: String? {
        defaults?.string(forKey: apiBasePathKey)
    }

    /// Language of the names in the API responses.
    static var lang: String {
        defaults?.string(forKey: langKey) ?? defaultLang
    }

    static var themeCode: String? {
        defaults?.string(forKey: themeKey)
    }

    /// Colours of the app that replace those of the theme, by their name in the TS code.
    static var colors: [String: String] {
        defaults?.dictionary(forKey: colorsKey) as? [String: String] ?? [:]
    }

    /// The icon of the app as an image file. An extension cannot read it from the app itself.
    static var appIcon: Data? {
        defaults?.data(forKey: appIconKey)
    }

    /// Returns false when the widgets already use this configuration.
    /// - Parameter lang: nil or empty for English
    static func setConfig(
        apiBasePath: String, lang: String?, themeCode: String?, colors: [String: String], appIcon: Data?
    ) -> Bool {
        guard let defaults = defaults else { return false }
        var basePath = apiBasePath
        while basePath.hasSuffix("/") {
            basePath.removeLast()
        }
        let newLang = (lang ?? "").isEmpty ? defaultLang : lang ?? defaultLang
        let isNewApi = basePath != self.apiBasePath || newLang != self.lang
        guard isNewApi || themeCode != self.themeCode || colors != self.colors || appIcon != self.appIcon
        else { return false }

        if isNewApi {
            for key in defaults.dictionaryRepresentation().keys
            where key.hasPrefix(responseKeyPrefix) || key.hasPrefix(timeKeyPrefix) {
                defaults.removeObject(forKey: key)
            }
        }
        defaults.set(basePath, forKey: apiBasePathKey)
        defaults.set(newLang, forKey: langKey)
        defaults.set(themeCode, forKey: themeKey)
        defaults.set(colors, forKey: colorsKey)
        defaults.set(appIcon, forKey: appIconKey)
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

    // MARK: Analytics. Events are kept here until the app collects them.

    static func record(_ name: String, widget: String, tab: String? = nil, type: String? = nil) {
        var params = ["widget": widget, "lang": lang]
        params["tab"] = tab
        params["type"] = type
        let time = Int(Date().timeIntervalSince1970 * 1000)
        var events = defaults?.array(forKey: eventsKey) ?? []
        events.append(["name": name, "time": time, "params": params] as [String: Any])
        defaults?.set(Array(events.suffix(maxEvents)), forKey: eventsKey)
    }

    /// Returns the recorded events and forgets them.
    static func takeEvents() -> [Any] {
        let events = defaults?.array(forKey: eventsKey) ?? []
        defaults?.removeObject(forKey: eventsKey)
        return events
    }

    /// iOS does not tell when a widget is added or removed, so compare with the last known ones.
    static func recordInstalled(_ installed: [String]) {
        let known = defaults?.stringArray(forKey: installedKey) ?? []
        for widget in installed where !known.contains(widget) {
            record("widget_added", widget: widget)
        }
        for widget in known where !installed.contains(widget) {
            record("widget_removed", widget: widget)
        }
        defaults?.set(installed, forKey: installedKey)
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
