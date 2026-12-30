import SwiftUI
import WidgetKit

private let fiiDiiPath = "/Api/DailyDashboardApi/GetDailyFIIDIIActivities?lang=en"

private struct FiiDiiResponse: Decodable {
    let date: String?
    let items: [FiiDiiItem]

    enum CodingKeys: String, CodingKey {
        case date = "Date"
        case items = "FIIDIIData"
    }
}

private struct FiiDiiItem: Decodable {
    let name: String?
    let value: Double?
    let marketSegmentType: Int?
    let fiiDiiType: String?
    let timeSpan: String?
    let underlyingTypeCode: String?
    let instrumentTypeCode: String?

    enum CodingKeys: String, CodingKey {
        case name = "Name"
        case value = "Value"
        case marketSegmentType = "MarketSegmentType"
        case fiiDiiType = "FiiDiiType"
        case timeSpan = "TimeSpan"
        case underlyingTypeCode = "UnderlyingTypeCode"
        case instrumentTypeCode = "InstrumentTypeCode"
    }

    /// Same destination as the row has in the FII/DII card of the markets dashboard.
    var route: String {
        let isCashMarket = marketSegmentType == 1
        let query: [(String, String?)] = isCashMarket
            ? [("section", "cm-provisional"), ("fii-dii-type", fiiDiiType), ("time-span", timeSpan)]
            : [("section", "derivatives"), ("underlying-type", underlyingTypeCode),
               ("instrument-type", instrumentTypeCode)]
        var components = URLComponents()
        components.path = "/fii-activity"
        components.queryItems = query.map { URLQueryItem(name: $0.0, value: ($0.1 ?? "").lowercased()) }
        return components.string ?? "/fii-activity"
    }
}

struct FiiDiiEntry: TimelineEntry {
    let date: Date
    let content: WidgetContent
}

struct FiiDiiProvider: TimelineProvider {
    func placeholder(in context: Context) -> FiiDiiEntry {
        FiiDiiEntry(date: Date(), content: WidgetAPI.cached(fiiDiiPath))
    }

    func getSnapshot(in context: Context, completion: @escaping (FiiDiiEntry) -> Void) {
        completion(placeholder(in: context))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<FiiDiiEntry>) -> Void) {
        WidgetAPI.load(fiiDiiPath) { content in
            let entry = FiiDiiEntry(date: Date(), content: content)
            completion(Timeline(entries: [entry], policy: .after(WidgetAPI.nextRefresh)))
        }
    }
}

struct FiiDiiWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "FiiDiiWidget", provider: FiiDiiProvider()) { entry in
            FiiDiiView(content: entry.content)
        }
        .configurationDisplayName("Latest FII/DII Activity")
        .description("Latest net buy and sell figures of FIIs and DIIs")
        .supportedFamilies([.systemLarge])
        .contentMarginsDisabled()
    }
}

private struct FiiDiiView: View {
    let content: WidgetContent

    var body: some View {
        let theme = WidgetTheme.current
        let response = content.body.flatMap { try? JSONDecoder().decode(FiiDiiResponse.self, from: $0) }

        VStack(alignment: .leading, spacing: 8) {
            WidgetHeader(
                widget: "fii_dii", title: "Latest FII/DII Activity", status: status(response),
                route: "/fii-activity?section=daywise", theme: theme) {}
            VStack(alignment: .leading, spacing: 4) {
                if let response = response, !response.items.isEmpty {
                    Text("Net Buy/(Sell) in Rs. Crores")
                        .font(.system(size: 11))
                        .foregroundColor(theme.textSecondary)
                        .frame(maxWidth: .infinity, alignment: .trailing)
                    WidgetRows(items: response.items, theme: theme) { row($0, theme) }
                } else {
                    WidgetMessage(text: message(response), theme: theme)
                }
            }
            .widgetContent()
        }
        .widgetBackground(theme.background)
        .widgetURL(appURL(content.isConfigured ? "/fii-activity?section=daywise" : "/app/markets"))
    }

    private func row(_ item: FiiDiiItem, _ theme: WidgetTheme) -> some View {
        let value = item.value ?? 0
        return Link(destination: appURL(item.route)) {
            HStack {
                Text(item.name ?? "")
                    .font(.system(size: 15))
                    .foregroundColor(theme.textPrimary)
                Spacer(minLength: 8)
                Text(WidgetFormat.signed(value))
                    .font(.system(size: 15, weight: .bold))
                    .foregroundColor(theme.changeColor(value))
            }
            .lineLimit(1)
            .minimumScaleFactor(0.8)
            .frame(maxHeight: .infinity)
            .contentShape(Rectangle())
        }
        .accessibilityElement(children: .ignore)
        .accessibilityAddTraits(.isLink)
        .accessibilityLabel("\(item.name ?? ""), net \(value < 0 ? "sell" : "buy") \(WidgetFormat.number(abs(value))) crore rupees")
    }

    private func status(_ response: FiiDiiResponse?) -> String {
        guard let date = response?.date else { return "" }
        let shown = WidgetFormat.apiDate(date)
        return content.failed ? WidgetText.updateFailed(shown) : shown
    }

    private func message(_ response: FiiDiiResponse?) -> String {
        if !content.isConfigured {
            return WidgetText.openApp
        }
        if response != nil {
            return "No FII/DII information found"
        }
        return content.failed || content.body != nil ? WidgetText.loadFailed : WidgetText.loading
    }
}
