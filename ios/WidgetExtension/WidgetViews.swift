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
                    HStack(spacing: 8) {
                        if let icon = WidgetStore.appIcon.flatMap(UIImage.init(data:)) {
                            Image(uiImage: icon)
                                .resizable()
                                .frame(width: 30, height: 30)
                                .clipShape(RoundedRectangle(cornerRadius: 7))
                                .accessibilityHidden(true)
                        }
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

/// Rows that share the rest of the height of the widget.
struct WidgetRows<Item, Row: View>: View {
    let items: [Item]
    @ViewBuilder let row: (Item) -> Row

    var body: some View {
        VStack(spacing: 6) {
            ForEach(Array(items.enumerated()), id: \.offset) { _, item in
                row(item).frame(maxHeight: .infinity)
            }
        }
    }
}

/// Short text on a rounded background.
struct WidgetPill: View {
    let text: String
    let color: Color
    let background: Color

    var body: some View {
        Text(text)
            .font(.system(size: 11, weight: .bold))
            .foregroundColor(color)
            .padding(.horizontal, 7)
            .padding(.vertical, 2)
            .background(RoundedRectangle(cornerRadius: 8).fill(background))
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
    /// The script that adds the extension gives it the name of the app.
    private static let appName =
        Bundle.main.object(forInfoDictionaryKey: "CFBundleDisplayName") as? String ?? "the app"

    static let openApp = "Open \(appName) once to load data"
    static let loading = "Loading…"
    static let loadFailed = "Couldn't load data. Open \(appName) and try again later."

    static func updateFailed(_ shown: String) -> String {
        "Couldn't update. Showing \(shown)"
    }
}

extension View {
    /// Space around everything below the header.
    func widgetContent() -> some View {
        padding(.horizontal, 10).padding(.bottom, 10)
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
