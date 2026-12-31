# API guide

What the widgets request, what your API has to answer, and what the app around them has to do. It describes
version 9.2.0. To add
the widgets to an app, start with the [implementation guide](IMPLEMENTATION.md).

The code is proprietary: using it needs written permission from StockEdge, see [LICENSE](../LICENSE).

- [Plugin methods](#plugin-methods)
- [Requests](#requests)
- [Latest FII/DII Activity](#latest-fiidii-activity)
- [Trending Stocks](#trending-stocks)
- [When the widgets call the API](#when-the-widgets-call-the-api)
- [Links that the widgets open](#links-that-the-widgets-open)
- [What is fixed in the plugin](#what-is-fixed-in-the-plugin)
- [Problems](#problems)

## Plugin methods

Both methods work on Android and iOS only. On the web they reject, so check
`Capacitor.isNativePlatform()` first.

### setConfig(options)

| Option        | Type                                          | Required | Meaning |
| ------------- | --------------------------------------------- | -------- | ------- |
| `apiBasePath` | `string`                                      | Yes      | Address of the API, starting with `https://`. The paths below are added to it |
| `lang`        | `string`                                      | No       | Sent to the API as `lang`. Default `en` |
| `theme`       | `'light' \| 'dark' \| 'high-contrast-dark'`   | No       | Built-in colours of the widgets. Default `light` |
| `colors`      | `Partial<WidgetColors>`                       | No       | Colours of your app, see [Colors](#colors). The others come from `theme` |

- It rejects with `apiBasePath must be an https URL` when the address is missing or not https.
- It rejects with, for example, `colors.positive must be a color like #1B1B1B` when a colour is not `#RRGGBB`
  or `#RGB`.
- Calling it again with the same values does nothing, so it is safe to call on every start.
- A new `apiBasePath` or `lang` deletes the stored data and calls the API at once.
- Leaving out `lang`, `theme` or `colors` sets it back to the default.

### Colors

| Name | Used for |
| ---- | -------- |
| `background` | Whole widget |
| `border` | Line around the widget. Android only. When it is missing, `background` is used if you send it |
| `textPrimary` | Titles, names, prices and the selected tab |
| `textSecondary` | Details, the other tabs, arrows and refresh |
| `positive` | Text of rises and net buy |
| `negative` | Text of falls and net sell |
| `headerBackground` | Behind the title and the tabs |
| `segmentBackground` | Behind Gainers/Losers and High/Low |
| `segmentSelected` | Behind the selected one of them |
| `segmentSelectedText` | Text of the selected one |
| `segmentText` | Text of the other one |
| `positiveBackground` | Behind rises and net buy |
| `negativeBackground` | Behind falls and net sell |
| `cardBackground` | Behind each stock, and behind an unchanged price |
| `avatarBackground` | Circle with the first letter of a stock |
| `avatarText` | That letter |

### getAnalytics()

Returns what users did with the widgets since the last call, see [Analytics](../README.md#analytics).

## Requests

All requests are the same kind:

| | |
| --- | --- |
| Method | `GET` over https |
| Sign-in | None. The widgets send no token or cookie, so the paths must work without sign-in |
| Answer | Status `200` with JSON in UTF-8. Every other status counts as failed |
| Timeout | 15 seconds |

| Widget | Tab | Path |
| ------ | --- | ---- |
| Latest FII/DII Activity | | `/Api/DailyDashboardApi/GetDailyFIIDIIActivities?lang={lang}` |
| Trending Stocks | Price Movers | `/Api/MarketHomeDashboardApi/GetTopPriceMovers?lang={lang}&gainerLosersTypeEnum={type}` |
| Trending Stocks | Volume Shockers | `/Api/MarketHomeDashboardApi/GetTopVolumeShockers?lang={lang}` |
| Trending Stocks | 52 Week High Low | `/Api/MarketHomeDashboardApi/GetTop52WeekHighLow?lang={lang}&weeks52TypeEnum={type}` |
| Trending Stocks | All Time High Low | `/Api/MarketHomeDashboardApi/GetLatestAllTimeHighLow?lang={lang}&highLowTypeEnum={type}` |

- `{lang}`: the value from `setConfig`, for example `en`, `hi` or `bn`. The names in the answer should be in
  this language.
- `{type}`: `1` for Gainers or High, `2` for Losers or Low.

The interfaces below list only the fields that the widgets use. An answer can have more, they are ignored.
The plugin does not export these interfaces. Send numbers as numbers, not as text.

## Latest FII/DII Activity

```ts
interface FiiDiiResponse {
  /** Day of the figures, as yyyy-MM-ddTHH:mm:ss without a time zone. */
  Date: string;
  /** In the order in which the widget shows them. */
  FIIDIIData: FiiDiiItem[];
}

interface FiiDiiItem {
  /** For example "FII Index Futures". */
  Name: string;
  /** Net figure in crore rupees. Positive for net buy, negative for net sell. */
  Value: number;
  /** 1 for the cash market, 2 for derivatives. */
  MarketSegmentType: number;
  /** FII or DII. Used in the link of a cash market item, otherwise null. */
  FiiDiiType: string | null;
  /** For example Daily. Used in the link of a cash market item, otherwise null. */
  TimeSpan: string | null;
  /** Index or Equity. Used in the link of a derivatives item, otherwise null. */
  UnderlyingTypeCode: string | null;
  /** Future or Option. Used in the link of a derivatives item, otherwise null. */
  InstrumentTypeCode: string | null;
}
```

Example with invented figures:

```json
{
  "Date": "2026-01-15T00:00:00",
  "FIIDIIData": [
    {
      "Name": "FII Cash Market (Provisional)",
      "Value": -1250.5,
      "MarketSegmentType": 1,
      "FiiDiiType": "FII",
      "TimeSpan": "Daily",
      "UnderlyingTypeCode": null,
      "InstrumentTypeCode": null
    },
    {
      "Name": "DII Cash Market (Provisional)",
      "Value": 2100.75,
      "MarketSegmentType": 1,
      "FiiDiiType": "DII",
      "TimeSpan": "Daily",
      "UnderlyingTypeCode": null,
      "InstrumentTypeCode": null
    },
    {
      "Name": "FII Index Futures",
      "Value": 310.2,
      "MarketSegmentType": 2,
      "FiiDiiType": null,
      "TimeSpan": null,
      "UnderlyingTypeCode": "Index",
      "InstrumentTypeCode": "Future"
    }
  ]
}
```

How the widget shows it:

- Two tiles per row. The first row has large tiles when the first item is a cash market item and there is
  room, so send the two cash market items first.
- In a large tile the first word of `Name` is the title, and the rest is the line below it.
- When not everything fits, the last rows are left out.
- An empty `FIIDIIData` shows "No FII/DII information found".
- `Date` also decides when the widget stops looking for new figures, so it has to be the day of the figures
  and not the day of the request.

## Trending Stocks

All four tabs get a list of stocks, best first. The widget shows at most 5, and fewer when it is small.

```ts
type TrendingStocksResponse = TrendingStock[];

interface TrendingStock {
  SecurityID: number;
  Name: string;
  SectorName: string;
  /** Last price in rupees. */
  C: number | null;
  /** Change in rupees. Only read by screen readers. */
  CZ: number | null;
  /** Change in percent. */
  CZG: number | null;
  /** Name of the stock in links. All Time High Low sends SecuritySlug instead. */
  Slug?: string;
  SecuritySlug?: string;
  /** Volume Shockers: how many times the average volume. */
  TQM?: number | null;
  /** 52 Week High Low: the new high for type 1. */
  W52HN?: number | null;
  /** 52 Week High Low: the new low for type 2. */
  W52LN?: number | null;
  /** All Time High Low: the new high for type 1. */
  ATH?: number | null;
  /** All Time High Low: the new low for type 2. */
  ATL?: number | null;
}
```

| Tab | Slug field | Field for the second line | Second line |
| --- | ---------- | ------------------------- | ----------- |
| Price Movers | `Slug` | `SectorName` | Capital Goods |
| Volume Shockers | `Slug` | `TQM` | Volume 13.0 times average |
| 52 Week High Low | `Slug` | `W52HN` or `W52LN` | New 52W high 961.50 |
| All Time High Low | `SecuritySlug` | `ATH` or `ATL` | New all time high 807.75 |

Example for Volume Shockers with an invented stock:

```json
[
  {
    "SecurityID": 12345,
    "Name": "Example Industries Ltd.",
    "SectorName": "Capital Goods",
    "C": 512.4,
    "CZ": 18.65,
    "CZG": 3.78,
    "Slug": "example-industries",
    "TQM": 13.04
  }
]
```

- When the field for the second line is missing or `null`, the widget shows `SectorName`.
- When `C` or `CZG` is `null`, the widget shows `-`.
- An empty list shows "No stocks found".

## When the widgets call the API

| Widget | Automatic calls (Indian time) |
| ------ | ----------------------------- |
| Trending Stocks | Every 5 minutes on weekdays from 9:15 am to 3:30 pm. Only the lists that are on screen |
| Latest FII/DII Activity | On weekdays from 4 pm, every 30 minutes until `Date` is that day. Once more after midnight on Android |

They also call it:

- When a widget has no data yet, for example when it was just added
- After a change of `apiBasePath` or `lang`
- After a tap on refresh, on a tab, or on Gainers/Losers or High/Low

When there is no data and a call fails, the widget tries again after 5 minutes. Android and iOS can delay
automatic calls to save battery. Exchange holidays are not known to the plugin and count as weekdays.

For planning the load of the API: one phone with a Trending Stocks widget makes about 75 calls on a market
day.

## Links that the widgets open

A tap opens the app with a URL of the form `stockedge:/<route>`:

| Tap on | Route |
| ------ | ----- |
| Header of FII/DII | `/fii-activity?section=daywise` |
| Cash market tile | `/fii-activity?section=cm-provisional&fii-dii-type={FiiDiiType}&time-span={TimeSpan}` |
| Derivatives tile | `/fii-activity?section=derivatives&underlying-type={UnderlyingTypeCode}&instrument-type={InstrumentTypeCode}` |
| Header of Trending Stocks | `/trending-stocks?section={tab}` |
| A stock | `/share/{Slug or SecuritySlug}/{SecurityID}?section=prices` |
| "Open … once to load data", with the name of the app | `/app/markets` |

- The values in the `/fii-activity` routes are in lower case, for example `fii-dii-type=fii`.
- `{tab}` is `price-movers`, `volume-shockers`, `52-week-high-low` or `all-time-high-low`.

With `@capacitor/app` the app can handle them like this:

```ts
import { App } from '@capacitor/app';

App.addListener('appUrlOpen', ({ url }) => {
  if (url.startsWith('stockedge:/')) {
    router.navigateByUrl(url.slice('stockedge:'.length));
  }
});
```

On Android the link goes to the launcher activity of the app. When that is not the Capacitor activity, it has
to pass the data and the extras of its intent on. On iOS the app has to register the URL scheme `stockedge`.

## What is fixed in the plugin

These cannot be set from TypeScript. Another app needs a change in the plugin for them:

| What | Value | Where |
| ---- | ----- | ----- |
| API paths | See [Requests](#requests) | `FiiDiiWidgetProvider`, `TrendingTab`; on iOS `FiiDiiWidget`, `TrendingTab`, all in the `widgets` folders |
| URL scheme and routes | `stockedge:` | `WidgetUi` and the providers; on iOS `WidgetViews` |
| App Group on iOS | `group.in.stockedge.app` | `ios/Shared/WidgetStore.swift` |
| Fixed texts | English | `widget_strings.xml`; on iOS in the Swift files |
| Update times | Indian market | `UpdateSchedule` |

The name, the logo and the colours come from the app that uses the plugin, see the
[implementation guide](IMPLEMENTATION.md#what-is-required).

## Problems

| The widget shows | Reason |
| ---------------- | ------ |
| "Open … once to load data", with the name of the app | `setConfig` was not called yet |
| "Loading…" for long | No connection yet. The widget waits for one |
| "Couldn't load data" | The status was not `200`, or the JSON does not have the form above |
| "Couldn't update. Showing …" | The last call failed, so the widget shows older data |
| A tap opens the app, but not the right page | The app does not handle the [link](#links-that-the-widgets-open) |
