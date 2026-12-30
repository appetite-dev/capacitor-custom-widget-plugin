import SwiftUI
import WidgetKit

private let maxStocks = 5

private struct TrendingStock: Decodable {
    let securityID: Int?
    let name: String?
    let sectorName: String?
    let slug: String?
    let securitySlug: String?
    let close: Double?
    let change: Double?
    let changePercent: Double?
    let volumeTimes: Double?
    let week52High: Double?
    let week52Low: Double?
    let allTimeHigh: Double?
    let allTimeLow: Double?

    enum CodingKeys: String, CodingKey {
        case securityID = "SecurityID"
        case name = "Name"
        case sectorName = "SectorName"
        case slug = "Slug"
        case securitySlug = "SecuritySlug"
        case close = "C"
        case change = "CZ"
        case changePercent = "CZG"
        case volumeTimes = "TQM"
        case week52High = "W52HN"
        case week52Low = "W52LN"
        case allTimeHigh = "ATH"
        case allTimeLow = "ATL"
    }

    var route: String {
        // The all time high/low API names the slug differently.
        let slug = (self.slug ?? securitySlug ?? "")
            .addingPercentEncoding(withAllowedCharacters: .alphanumerics.union(CharacterSet(charactersIn: "-_."))) ?? ""
        return "/share/\(slug)/\(securityID ?? 0)?section=prices"
    }

    var changeText: String {
        let percent = changePercent.map { WidgetFormat.signed($0) + "%" } ?? "-"
        return change.map { "\(WidgetFormat.signed($0)) (\(percent))" } ?? percent
    }

    /// A stock as one sentence for VoiceOver, with words instead of signs and colours.
    func spokenText(tab: TrendingTab, type: Int) -> String {
        var parts = [name ?? ""]
        if let close = close {
            parts.append("\(WidgetFormat.number(close)) rupees")
        }
        if let percent = changePercent {
            let amount = change.map { WidgetFormat.number(abs($0)) + ", " } ?? ""
            parts.append("\(percent < 0 ? "down" : "up") \(amount)\(WidgetFormat.number(abs(percent))) percent")
        }
        parts.append(detail(tab: tab, type: type))
        return parts.joined(separator: ", ")
    }

    /// Second line of a stock: the figure the tab is about, or else the sector.
    func detail(tab: TrendingTab, type: Int) -> String {
        let isHigh = type == 1
        let text: String?
        switch tab {
        case .priceMovers:
            text = nil
        case .volumeShockers:
            text = volumeTimes.map { "Volume \(WidgetFormat.number($0, decimals: 1)) times average" }
        case .week52HighLow:
            text = (isHigh ? week52High : week52Low)
                .map { "New 52W \(isHigh ? "high" : "low") \(WidgetFormat.number($0))" }
        case .allTimeHighLow:
            text = (isHigh ? allTimeHigh : allTimeLow)
                .map { "New all time \(isHigh ? "high" : "low") \(WidgetFormat.number($0))" }
        }
        return text ?? sectorName ?? ""
    }
}

struct TrendingStocksEntry: TimelineEntry {
    let date: Date
    let tab: TrendingTab
    let type: Int
    let content: WidgetContent
}

struct TrendingStocksProvider: TimelineProvider {
    func placeholder(in context: Context) -> TrendingStocksEntry {
        let tab = TrendingTab.selected
        let type = WidgetStore.trendingType(tab: tab.rawValue)
        return TrendingStocksEntry(
            date: Date(), tab: tab, type: type, content: WidgetAPI.cached(tab.path(type: type)))
    }

    func getSnapshot(in context: Context, completion: @escaping (TrendingStocksEntry) -> Void) {
        completion(placeholder(in: context))
    }

    func getTimeline(in context: Context, completion: @escaping (Timeline<TrendingStocksEntry>) -> Void) {
        let tab = TrendingTab.selected
        let type = WidgetStore.trendingType(tab: tab.rawValue)
        WidgetAPI.load(tab.path(type: type)) { content in
            let entry = TrendingStocksEntry(date: Date(), tab: tab, type: type, content: content)
            completion(Timeline(entries: [entry], policy: .after(WidgetAPI.nextRefresh)))
        }
    }
}

struct TrendingStocksWidget: Widget {
    var body: some WidgetConfiguration {
        StaticConfiguration(kind: "TrendingStocksWidget", provider: TrendingStocksProvider()) { entry in
            TrendingStocksView(entry: entry)
        }
        .configurationDisplayName("Trending Stocks")
        .description("Price movers, volume shockers and new highs and lows")
        .supportedFamilies([.systemLarge])
        .contentMarginsDisabled()
    }
}

private struct TrendingStocksView: View {
    let entry: TrendingStocksEntry

    var body: some View {
        let theme = WidgetTheme.current
        let content = entry.content
        let stocks = content.body.flatMap { try? JSONDecoder().decode([TrendingStock].self, from: $0) }

        VStack(alignment: .leading, spacing: 8) {
            WidgetHeader(
                widget: "trending_stocks", title: "Trending Stocks",
                status: status(hasStocks: stocks != nil),
                route: entry.tab.route, theme: theme) {
                if content.isConfigured {
                    TrendingTabsView(selected: entry.tab, theme: theme)
                }
            }
            VStack(alignment: .leading, spacing: 8) {
                if content.isConfigured, let names = entry.tab.typeNames {
                    types(names, theme)
                }
                if let stocks = stocks, !stocks.isEmpty {
                    WidgetRows(items: Array(stocks.prefix(maxStocks)), theme: theme) { row($0, theme) }
                } else {
                    WidgetMessage(text: message(hasStocks: stocks != nil), theme: theme)
                }
            }
            .widgetContent()
        }
        .widgetBackground(theme.background)
        .widgetURL(appURL(content.isConfigured ? entry.tab.route : "/app/markets"))
    }

    private func types(_ names: (first: String, second: String), _ theme: WidgetTheme) -> some View {
        HStack(spacing: 0) {
            typeButton(1, names.first, theme)
            typeButton(2, names.second, theme)
        }
        .padding(2)
        .background(theme.segmentBackground)
    }

    private func typeButton(_ type: Int, _ name: String, _ theme: WidgetTheme) -> some View {
        let isSelected = type == entry.type
        return TypeButton(tab: entry.tab, type: type) {
            Text(name)
                .font(.system(size: 12))
                .foregroundColor(isSelected ? theme.segmentSelectedText : theme.segmentText)
                .frame(maxWidth: .infinity, minHeight: 28)
                .background(isSelected ? theme.segmentSelected : theme.segmentBackground)
                .contentShape(Rectangle())
        }
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private func row(_ stock: TrendingStock, _ theme: WidgetTheme) -> some View {
        Link(destination: appURL(stock.route)) {
            VStack(spacing: 1) {
                HStack {
                    Text(stock.name ?? "")
                    Spacer(minLength: 8)
                    Text(stock.close.map { WidgetFormat.number($0) } ?? "-")
                        .layoutPriority(1)
                }
                .font(.system(size: 13))
                .foregroundColor(theme.textPrimary)
                HStack {
                    Text(stock.detail(tab: entry.tab, type: entry.type))
                        .foregroundColor(theme.textSecondary)
                    Spacer(minLength: 8)
                    Text(stock.changeText)
                        .foregroundColor(theme.changeColor(stock.changePercent ?? 0))
                        .layoutPriority(1)
                }
                .font(.system(size: 11))
            }
            .lineLimit(1)
            .frame(maxHeight: .infinity)
            .contentShape(Rectangle())
        }
        .accessibilityElement(children: .ignore)
        .accessibilityAddTraits(.isLink)
        .accessibilityLabel(stock.spokenText(tab: entry.tab, type: entry.type))
    }

    private func status(hasStocks: Bool) -> String {
        guard hasStocks, let time = entry.content.time else { return "" }
        let shown = WidgetFormat.time(time)
        return entry.content.failed ? WidgetText.updateFailed(shown) : "Updated \(shown)"
    }

    private func message(hasStocks: Bool) -> String {
        if !entry.content.isConfigured {
            return WidgetText.openApp
        }
        if hasStocks {
            return "No stocks found"
        }
        return entry.content.failed || entry.content.body != nil ? WidgetText.loadFailed : WidgetText.loading
    }
}

/// Tab names on one line, with a line under the selected one.
private struct TrendingTabsView: View {
    let selected: TrendingTab
    let theme: WidgetTheme

    var body: some View {
        GeometryReader { geometry in
            let strip = TabStrip(selected: selected, availableWidth: geometry.size.width)
            HStack(spacing: 0) {
                if let previous = strip.previous {
                    arrow("chevron.left", "Previous tab", to: previous)
                }
                ForEach(strip.tabs, id: \.rawValue) { tab in
                    tabButton(tab)
                }
                if let next = strip.next {
                    arrow("chevron.right", "Next tab", to: next)
                }
            }
        }
        .frame(height: 40)
    }

    private func tabButton(_ tab: TrendingTab) -> some View {
        let isSelected = tab == selected
        return TabButton(tab: tab) {
            VStack(spacing: 0) {
                Text(tab.name)
                    .font(.system(size: TabStrip.fontSize, weight: isSelected ? .bold : .regular))
                    .foregroundColor(isSelected ? theme.textPrimary : theme.textSecondary)
                    .lineLimit(1)
                    .padding(.horizontal, TabStrip.tabPadding)
                    .frame(maxWidth: .infinity, maxHeight: .infinity)
                Rectangle()
                    .fill(isSelected ? theme.textPrimary : Color.clear)
                    .frame(height: 3)
            }
            .contentShape(Rectangle())
        }
        .accessibilityLabel("\(tab.name) tab")
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }

    private func arrow(_ image: String, _ label: String, to tab: TrendingTab) -> some View {
        TabButton(tab: tab) {
            Image(systemName: image)
                .font(.system(size: 12, weight: .semibold))
                .foregroundColor(theme.textSecondary)
                .frame(width: TabStrip.arrowWidth)
                .frame(maxHeight: .infinity)
                .contentShape(Rectangle())
        }
        .accessibilityLabel(label)
    }
}
