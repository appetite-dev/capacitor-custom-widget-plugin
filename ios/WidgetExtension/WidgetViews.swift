import SwiftUI
import WidgetKit

let widgetPadding: CGFloat = 16

/// A URL that opens a route of the app.
func appURL(_ route: String) -> URL {
    URL(string: "stockedge:" + route) ?? URL(string: "stockedge:/app/markets")!
}

/// Title, status line and refresh button at the top of each widget, with room for tabs below them.
struct WidgetHeader<Tabs: View>: View {
    /// Name of the widget in analytics.
    let widget: String
    let title: String
    let status: String
    let route: String
    let theme: WidgetTheme
    @ViewBuilder let tabs: Tabs

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .center) {
                Link(destination: appURL(route)) {
                    VStack(alignment: .leading, spacing: 1) {
                        Text(title)
                            .font(.system(size: 15, weight: .bold))
                            .foregroundColor(theme.textPrimary)
                        Text(status)
                            .font(.system(size: 11))
                            .foregroundColor(theme.textPrimary)
                    }
                    .lineLimit(1)
                }
                .accessibilityElement(children: .combine)
                .accessibilityAddTraits(.isHeader)
                Spacer(minLength: 8)
                RefreshButton(widget: widget, title: title, color: theme.textSecondary)
            }
            .padding(.vertical, 4)
            tabs
        }
        .padding(.horizontal, widgetPadding)
        .background(theme.headerBackground)
    }
}

/// Rows that share the rest of the height of the widget, with a line between them.
struct WidgetRows<Item, Row: View>: View {
    let items: [Item]
    let theme: WidgetTheme
    @ViewBuilder let row: (Item) -> Row

    var body: some View {
        VStack(spacing: 0) {
            ForEach(Array(items.enumerated()), id: \.offset) { index, item in
                if index > 0 {
                    theme.segmentBackground.frame(height: 1)
                }
                row(item).frame(maxHeight: .infinity)
            }
        }
    }
}

struct WidgetMessage: View {
    let text: String
    let theme: WidgetTheme

    var body: some View {
        Text(text)
            .font(.system(size: 13))
            .foregroundColor(theme.textSecondary)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
    }
}

enum WidgetText {
    static let openApp = "Open StockEdge once to load data"
    static let loading = "Loading…"
    static let loadFailed = "Couldn't load data. Open StockEdge and try again later."

    static func updateFailed(_ shown: String) -> String {
        "Couldn't update. Showing \(shown)"
    }
}

extension View {
    /// Space around everything below the header.
    func widgetContent() -> some View {
        padding(.horizontal, widgetPadding).padding(.bottom, 12)
    }

    /// Fills the widget. iOS 17 and later want the background declared separately.
    @ViewBuilder
    func widgetBackground(_ color: Color) -> some View {
        let content = frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        if #available(iOS 17.0, *) {
            content.containerBackground(color, for: .widget)
        } else {
            content.background(color)
        }
    }
}
