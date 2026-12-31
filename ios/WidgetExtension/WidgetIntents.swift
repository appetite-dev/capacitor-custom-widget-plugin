import AppIntents
import SwiftUI

// Buttons inside widgets need iOS 17. WidgetKit reloads the widget after this intent.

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
