import SwiftUI
import WidgetKit

let widgetPadding: CGFloat = 16

/// A URL that opens a route of the app.
func appURL(_ route: String) -> URL {
    URL(string: "stockedge:" + route) ?? URL(string: "stockedge:/app/markets")!
}

/// Title, status line and refresh button at the top of each widget.
struct WidgetHeader: View {
    let title: String
    let status: String
    let route: String
    let theme: WidgetTheme

    var body: some View {
        HStack(alignment: .center) {
            Link(destination: appURL(route)) {
                VStack(alignment: .leading, spacing: 1) {
                    Text(title)
                        .font(.system(size: 15, weight: .bold))
                        .foregroundColor(theme.textPrimary)
                    Text(status)
                        .font(.system(size: 11))
                        .foregroundColor(theme.textSecondary)
                }
                .lineLimit(1)
            }
            Spacer(minLength: 8)
            RefreshButton(color: theme.textSecondary)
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
    /// Fills the widget. iOS 17 and later want the background declared separately.
    @ViewBuilder
    func widgetBackground(_ color: Color) -> some View {
        let content = padding(widgetPadding)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        if #available(iOS 17.0, *) {
            content.containerBackground(color, for: .widget)
        } else {
            content.background(color)
        }
    }
}
