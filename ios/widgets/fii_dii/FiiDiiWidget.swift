import SwiftUI
import WidgetKit

private var fiiDiiPath: String {
    "/Api/DailyDashboardApi/GetDailyFIIDIIActivities?lang=\(WidgetAPI.lang)"
}

/// Shown in the widget gallery before there is real data.
private let sampleFiiDii = """
{"Date": "2026-12-30T00:00:00", "FIIDIIData": [
{"Name": "FII Cash Market (Provisional)", "Value": -369.08, "MarketSegmentType": 1},
{"Name": "DII Cash Market (Provisional)", "Value": 2479.38, "MarketSegmentType": 1},
{"Name": "FII Index Futures", "Value": -890.53}, {"Name": "FII Index Options", "Value": -7494.48},
{"Name": "FII Stock Futures", "Value": 2615.77}, {"Name": "FII Stock Options", "Value": -980.42}]}
"""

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
        completion(context.isPreview
            ? FiiDiiEntry(date: Date(), content: WidgetAPI.preview(fiiDiiPath, sample: sampleFiiDii))
            : placeholder(in: context))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<FiiDiiEntry>) -> Void) {
        WidgetAPI.load(fiiDiiPath) { content in
            let entry = FiiDiiEntry(date: Date(), content: content)
            let response = content.body.flatMap { try? JSONDecoder().decode(FiiDiiResponse.self, from: $0) }
            let next = content.body == nil
                ? UpdateSchedule.retryWithoutData()
                : UpdateSchedule.nextFiiDiiUpdate(figuresDate: response?.date)
            completion(Timeline(entries: [entry], policy: .after(next)))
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
                    grid(response.items, theme)
                } else {
                    WidgetMessage(text: message(response), theme: theme)
                }
            }
            .widgetContent()
        }
        .widgetBackground(theme.background)
        .widgetURL(appURL(content.isConfigured ? "/fii-activity?section=daywise" : "/app/markets"))
    }

    /// The cash market in large tiles, and the rest below it.
    private func grid(_ items: [FiiDiiItem], _ theme: WidgetTheme) -> some View {
        let rows = stride(from: 0, to: items.count, by: 2).map { Array(items[$0..<min($0 + 2, items.count)]) }
        return VStack(spacing: 8) {
            ForEach(Array(rows.enumerated()), id: \.offset) { index, row in
                let isLarge = index == 0 && row[0].marketSegmentType == 1
                HStack(spacing: 8) {
                    ForEach(Array(row.enumerated()), id: \.offset) { _, item in
                        tile(item, isLarge: isLarge, theme)
                    }
                }
                .frame(minHeight: isLarge ? 96 : 0, maxHeight: .infinity)
            }
        }
    }

    private func tile(_ item: FiiDiiItem, isLarge: Bool, _ theme: WidgetTheme) -> some View {
        let value = item.value ?? 0
        // "FII Cash Market (Provisional)" becomes a title and a line below it.
        let parts = (item.name ?? "").split(separator: " ", maxSplits: 1).map(String.init)
        return Link(destination: appURL(item.route)) {
            VStack(alignment: .leading, spacing: 2) {
                if isLarge {
                    HStack {
                        Text(parts.first ?? "")
                            .font(.system(size: 15, weight: .bold))
                            .foregroundColor(theme.textPrimary)
                        Spacer(minLength: 4)
                        if value != 0 {
                            WidgetPill(
                                text: value > 0 ? "▲ Net Buy" : "▼ Net Sell",
                                color: theme.background, background: theme.changeColor(value))
                        }
                    }
                }
                Text(isLarge ? (parts.count > 1 ? parts[1] : "") : item.name ?? "")
                    .font(.system(size: isLarge ? 11 : 12))
                    .foregroundColor(theme.textPrimary)
                Text(WidgetFormat.signed(value))
                    .font(.system(size: isLarge ? 22 : 17, weight: .bold))
                    .foregroundColor(theme.changeColor(value))
            }
            .lineLimit(1)
            .minimumScaleFactor(0.7)
            .padding(.horizontal, 10)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .leading)
            .background(RoundedRectangle(cornerRadius: 12).fill(theme.changeBackground(value)))
            .contentShape(Rectangle())
        }
        .accessibilityElement(children: .ignore)
        .accessibilityAddTraits(.isLink)
        .accessibilityLabel("\(item.name ?? ""), net \(value < 0 ? "sell" : "buy") \(WidgetFormat.number(abs(value))) crore rupees")
    }

    private func status(_ response: FiiDiiResponse?) -> String {
        guard let date = response?.date else { return "" }
        let shown = WidgetFormat.apiDate(date)
        return content.failed ? WidgetText.updateFailed(shown) : "\(shown)  •  ₹ Crores"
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
