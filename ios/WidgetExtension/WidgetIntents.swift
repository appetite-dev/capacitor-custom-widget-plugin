import AppIntents
import SwiftUI

// Buttons inside widgets need iOS 17. On older versions the tabs open the app instead.
// WidgetKit reloads the widget after each of these intents.

@available(iOS 17.0, *)
struct RefreshWidgetIntent: AppIntent {
    static var title: LocalizedStringResource = "Refresh widget"
    static var isDiscoverable: Bool { false }

    func perform() async throws -> some IntentResult {
        .result()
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
        WidgetStore.trendingTab = tab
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
        WidgetStore.setTrendingType(type, tab: tab)
        return .result()
    }
}

struct RefreshButton: View {
    let color: Color

    var body: some View {
        if #available(iOS 17.0, *) {
            Button(intent: RefreshWidgetIntent()) {
                Image(systemName: "arrow.clockwise")
                    .font(.system(size: 14, weight: .semibold))
                    .foregroundColor(color)
                    .frame(width: 32, height: 32)
                    .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            .accessibilityLabel("Refresh")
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
