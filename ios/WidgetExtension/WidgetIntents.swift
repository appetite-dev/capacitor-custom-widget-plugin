import AppIntents
import SwiftUI

// Buttons inside widgets need iOS 17. On older versions the tabs open the app instead.
// WidgetKit reloads the widget after each of these intents.

@available(iOS 17.0, *)
struct RefreshWidgetIntent: AppIntent {
    static var title: LocalizedStringResource = "Refresh widget"
    static var isDiscoverable: Bool { false }

    @Parameter(title: "Widget")
    var widget: String

    init() {}

    init(widget: String) {
        self.widget = widget
    }

    func perform() async throws -> some IntentResult {
        WidgetStore.record("widget_refreshed", widget: widget)
        return .result()
    }
}

@available(iOS 17.0, *)
struct SelectTrendingTabIntent: AppIntent {
    static var title: LocalizedStringResource = "Select trending stocks tab"
    static var isDiscoverable: Bool { false }

    @Parameter(title: "Tab")
    var tab: Int

    init() {}

    init(tab: Int) {
        self.tab = tab
    }

    func perform() async throws -> some IntentResult {
        if tab != WidgetStore.trendingTab, let selected = TrendingTab(rawValue: tab) {
            WidgetStore.trendingTab = tab
            WidgetStore.record("widget_tab_changed", widget: "trending_stocks", tab: selected.section)
        }
        return .result()
    }
}

@available(iOS 17.0, *)
struct SelectTrendingTypeIntent: AppIntent {
    static var title: LocalizedStringResource = "Select trending stocks type"
    static var isDiscoverable: Bool { false }

    @Parameter(title: "Tab")
    var tab: Int

    @Parameter(title: "Type")
    var type: Int

    init() {}

    init(tab: Int, type: Int) {
        self.tab = tab
        self.type = type
    }

    func perform() async throws -> some IntentResult {
        if type != WidgetStore.trendingType(tab: tab), let selected = TrendingTab(rawValue: tab) {
            WidgetStore.setTrendingType(type, tab: tab)
            let names = selected.typeNames
            WidgetStore.record(
                "widget_type_changed", widget: "trending_stocks", tab: selected.section,
                type: (type == 1 ? names?.first : names?.second)?.lowercased())
        }
        return .result()
    }
}

struct RefreshButton: View {
    let widget: String
    let title: String
    let color: Color

    var body: some View {
        if #available(iOS 17.0, *) {
            Button(intent: RefreshWidgetIntent(widget: widget)) {
                Image(systemName: "arrow.clockwise")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(color)
                    .frame(width: 44, height: 44)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Refresh \(title)")
        }
    }
}

/// Selects a tab, or opens it in the app before iOS 17.
struct TabButton<Label: View>: View {
    let tab: TrendingTab
    @ViewBuilder let label: () -> Label

    var body: some View {
        if #available(iOS 17.0, *) {
            Button(intent: SelectTrendingTabIntent(tab: tab.rawValue), label: label)
                .buttonStyle(.plain)
        } else {
            Link(destination: appURL(tab.route), label: label)
        }
    }
}

/// Switches between Gainers and Losers, or High and Low. Opens the tab in the app before iOS 17.
struct TypeButton<Label: View>: View {
    let tab: TrendingTab
    let type: Int
    @ViewBuilder let label: () -> Label

    var body: some View {
        if #available(iOS 17.0, *) {
            Button(intent: SelectTrendingTypeIntent(tab: tab.rawValue, type: type), label: label)
                .buttonStyle(.plain)
        } else {
            Link(destination: appURL(tab.route), label: label)
        }
    }
}
