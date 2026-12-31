# se-home-widgets

Capacitor plugin with the StockEdge home screen widgets. For Android and iOS. Requires Capacitor 9.

- **Latest FII/DII Activity** (`fii_dii`)
- **Trending Stocks** (`trending_stocks`), with the Price Movers, Volume Shockers, 52 Week High Low and All Time
  High Low tabs

An app can [choose its widgets](#choose-the-widgets). The build leaves out the others.

## Screenshots

On Android, in a test app. The name, the logo and the colours come from the app.

### FII/DII Activity screenshot

<img src="docs/images/fii-dii-light.png" width="320" alt="FII/DII widget in the light theme: a grid of tiles with net buy and net sell figures">

### Trending Stocks screenshot

<img src="docs/images/trending-stocks-light.png" width="320" alt="Trending Stocks widget in the light theme: tabs, Gainers and Losers, and a card for each stock with its price and change">

### Dark theme screenshot

<img src="docs/images/trending-stocks-dark.png" width="320" alt="Trending Stocks widget in the dark theme">

## Install

```bash
npm install github:appetite-dev/capacitor-custom-widget-plugin#v9.2.0
npx cap sync
```

| Plugin | Capacitor |
| ------ | --------- |
| 9.x    | 9         |
| 8.x    | 8         |

For an app with Capacitor 8, install `#v8.3.1`.

Version 9 needs the same as Capacitor 9: Node.js 24, Android 8 (API 26) and iOS 16.

See [CHANGELOG.md](CHANGELOG.md) for the changes in each version, the
[implementation guide](docs/IMPLEMENTATION.md) for adding the widgets to an app, and the
[API guide](docs/API.md) for the API that the widgets need.

## Implementation guide

The [implementation guide](docs/IMPLEMENTATION.md) explains each step, with code and a checklist:

1. [Install the plugin](docs/IMPLEMENTATION.md#1-install-the-plugin)
2. [Choose the widgets](docs/IMPLEMENTATION.md#2-choose-the-widgets-optional) (optional), and make the release
   build smaller
3. [Send the configuration](docs/IMPLEMENTATION.md#3-send-the-configuration): the API path, language and theme
4. [Use the colours of your app](docs/IMPLEMENTATION.md#4-use-the-colours-of-your-app-optional) (optional)
5. [Handle the links](docs/IMPLEMENTATION.md#5-handle-the-links) that the widgets open
6. [Use your own pictures](docs/IMPLEMENTATION.md#6-use-your-own-pictures-in-the-widget-picker-optional-android) in the widget picker (optional)
7. [Add the widget extension](docs/IMPLEMENTATION.md#7-add-the-widget-extension-ios) on iOS
8. [Send the analytics](docs/IMPLEMENTATION.md#8-send-the-analytics-optional) (optional)

## Choose the widgets

By default the app gets all widgets. To have only some of them, list them in `capacitor.config.ts`:

```ts
/// <reference types="se-home-widgets" />
import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  // ...
  plugins: {
    WidgetConfig: {
      widgets: ['trending_stocks'],
    },
  },
};
```

Run `npx cap sync` after a change. The code, layouts, pictures and texts of the other widgets are then not part
of the app. The [implementation guide](docs/IMPLEMENTATION.md#2-choose-the-widgets-optional) has the details.

## Usage

```ts
import { WidgetConfig } from 'se-home-widgets';

await WidgetConfig.setConfig({ apiBasePath: 'https://api.example.com', lang: 'en', theme: 'dark' });
```

Call it when the app starts and whenever the language or the theme changes. `lang` is the language of the
names that the API returns, `en` by default. The fixed texts of the widgets are in English. Until the first call the widgets ask the
user to open the app, because they have no API base path.

The widgets show the name and the icon of your app by themselves. To use its colours too, send them as
`colors`, see the [implementation guide](docs/IMPLEMENTATION.md#4-use-the-colours-of-your-app-optional).

## Analytics

The plugin has no analytics of its own. It records what users do with the widgets, also while the app is
closed, and hands it over when the app asks:

```ts
const { events, installed } = await WidgetConfig.getAnalytics();
```

Call it when the app starts and whenever it is opened again, and send the events to the analytics of the
app. Each event is returned once. Only the last 200 are kept.

| Event                 | When                                          | Params                      |
| --------------------- | --------------------------------------------- | --------------------------- |
| `widget_added`        | A widget was put on the home screen           | `widget`                    |
| `widget_removed`      | A widget was removed                          | `widget`                    |
| `widget_tab_changed`  | Another tab was selected                      | `widget`, `tab`             |
| `widget_type_changed` | Gainers/Losers or High/Low was switched       | `widget`, `tab`, `type`     |
| `widget_refreshed`    | Refresh was tapped                            | `widget`                    |
| `widget_app_opened`   | A tap on the widget opened the app            | `widget`, `target`, `tab`   |

- `widget`: `fii_dii` or `trending_stocks`
- `lang`: the language of the widget at that moment, in every event
- `tab`: the tab after the tap, such as `price-movers`
- `target`: `header`, `row` or `message`
- `time`: when it happened, which is earlier than when the app sends it
- `installed`: the widgets that are on the home screen now

iOS does not report `widget_app_opened` yet, and notices added and removed widgets only when the app asks.

## What the app must provide

- Handling of `stockedge:/<route>` URLs, which the widgets open when tapped.
- Android: a launcher activity that forwards the data of its intent to the Capacitor activity.
- iOS: the widget extension, see below.

## iOS setup

> The iOS code has not been compiled or run yet. It was written on Windows. Check it on a Mac first.

iOS only shows widgets that are an extension target of the app, which a plugin cannot add by itself.

1. In the Apple Developer account, create the App Group `group.in.stockedge.app`, enable it for the app,
   create the App ID `<app id>.widgets` with the same App Group, and create a provisioning profile for it.
   Regenerate the profile of the app too.
2. On a Mac, after `npx cap sync ios`:
   ```bash
   ruby node_modules/se-home-widgets/ios/scripts/add_widget_extension.rb ios/App/App.xcodeproj StockEdge "<profile>"
   ```
   It adds the `StockEdgeWidgets` target and the App Group, and leaves the sources in `node_modules`.
   Run it again after you chose other widgets.
3. Commit the changed Xcode project and entitlements. In the pipelines, install the second profile, add
   the extension to `ExportOptions.plist`, and set its version like the version of the app.

Differences from Android:

- Tabs, High/Low and refresh work inside the widget from iOS 17. Before that they open the app.
- All Trending Stocks widgets on a device share the selected tab.
- Only the large size is offered.

## Tabs on one line

Widgets cannot scroll sideways on either platform. When the tab names do not fit on one line, the widget
shows the ones that do, with arrows to the others.

## What lives where

- `src/`: TypeScript definition of the plugin
- `android/src/main/java/com/stockedge/plugins/widgets/`
  - `WidgetConfigPlugin`: receives `setConfig`. The only class that uses Capacitor.
  - `HomeWidgetProvider`: what all widgets have in common
  - `WidgetRefreshJobService`: downloads the data in the background
  - `WidgetTheme`: the colours, from the app or from a built-in theme
  - `WidgetAnalytics`: keeps the events until the app collects them
- `android/src/widgets/`: one folder for each widget, with its code, resources and manifest
- `android/build.gradle`: adds the folders of the widgets that the app chose
- `ios/Sources/WidgetConfigPlugin/`: receives `setConfig`, runs inside the app
- `ios/Shared/`: storage used by the app and by the widgets
- `ios/WidgetExtension/`: what all widgets have in common
- `ios/widgets/`: one folder for each widget
- `ios/scripts/`: adds the extension to the Xcode project

## Accessibility

See [ACCESSIBILITY.md](ACCESSIBILITY.md) for what the widgets support, the known limitations and how to
report a barrier.

## Develop

```bash
npm install
npm run build
```

The scripts call the tools through `node`, because npm's Windows command shims fail when a folder name
contains `&`, as in `R&D`.

## Release

1. Set the version in `package.json` and `package-lock.json`, and add it to `CHANGELOG.md`.
2. Run `npm run build` and commit, including `dist/`, which apps install straight from git.
3. Tag the commit `v<version>` and push the commit and the tag.
4. Update the tag in the `package.json` of the app.

## License

Proprietary, all rights reserved. The code can be viewed here, but it must not be used, copied, changed or
distributed without written permission from StockEdge. See [LICENSE](LICENSE).
