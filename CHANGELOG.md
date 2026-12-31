# Changelog

The major version follows the Capacitor major version: 9.x of this plugin is for Capacitor 9, and 8.x for Capacitor 8.

## 9.2.0 (31 Dec, 2026)

- Added
    - Choose the widgets of an app with `plugins.WidgetConfig.widgets` in `capacitor.config.ts`. The build leaves out the code, layouts, pictures and texts of the others. Without it the app has all widgets, as before
    - Screenshots and the steps of the implementation guide in the readme
    - How to make the release build smaller, in the implementation guide
- Changed
    - Each widget has its own folder, so that a new widget does not change the others
    - iOS: the script that adds the widget extension can run again, to change the widgets

## 9.1.0 (31 Dec, 2026)

- Added
    - `colors` in `WidgetConfig.setConfig`: the colours of your app. Those that you do not send come from `theme`, as before
    - [Implementation guide](https://github.com/appetite-dev/capacitor-custom-widget-plugin/blob/master/docs/IMPLEMENTATION.md): what is required, and how to add the widgets to an app step by step
    - iOS: the headers show the icon of the app, as on Android
- Changed
    - The widgets ask to open the app by its own name, instead of "StockEdge"
    - Android: the pictures in the widget picker have a neutral logo. An app can replace them with its own

## 9.0.1 (31 Dec, 2026)

- Changed
    - `package.json` and the podspec point to the proprietary license of StockEdge in `LICENSE`, instead of saying `UNLICENSED`. The license itself is the same, and so are the widgets

## 9.0.0 (31 Dec, 2026)

- Changed
    - Requires Capacitor 9. Apps with Capacitor 8 stay on 8.3.1
    - iOS: requires iOS 16, like Capacitor 9. This also applies to the widget extension
    - Nothing changes in the widgets, in `setConfig` or in `getAnalytics`

## 8.3.1 (31 Dec, 2026)

Documentation only. The widgets work the same as in 8.3.0.

- Added
    - [API and integration guide](https://github.com/appetite-dev/capacitor-custom-widget-plugin/blob/master/docs/API.md): the API paths, the form of the answers, when the widgets call the API, and the links that they open
    - [Accessibility statement](https://github.com/appetite-dev/capacitor-custom-widget-plugin/blob/master/ACCESSIBILITY.md): what the widgets support, the known limitations, and how to report a barrier
    - [Contributing guidelines](https://github.com/appetite-dev/capacitor-custom-widget-plugin/blob/master/CONTRIBUTING.md), [code of conduct](https://github.com/appetite-dev/capacitor-custom-widget-plugin/blob/master/CODE_OF_CONDUCT.md) and [security policy](https://github.com/appetite-dev/capacitor-custom-widget-plugin/blob/master/SECURITY.md)
    - Forms for bug reports and feature requests, and a template for pull requests

## 8.3.0 (31 Dec, 2026)

- Added
    - `lang` in `WidgetConfig.setConfig`: the language of the names that the API returns, such as stocks and sectors. Without it the widgets use `en`, as before. The fixed texts of the widgets stay in English
    - `lang` in the params of every analytics event: the language of the widget at that moment
- Changed
    - After a change of `lang` or `apiBasePath` the widgets call the API at once, also outside market time. Without a connection they wait for one, and when it fails they try again after 5 minutes

## 8.2.0 (31 Dec, 2026)

- Added
    - The widget picker shows how the widgets look, instead of "Loading…"
- Changed
    - New design of the FII/DII widget: a grid of green and red tiles, with the cash market in large tiles marked Net Buy or Net Sell
    - New design of the Trending Stocks widget: a card for each stock, with its first letter and the change in percent on a coloured label. The change in rupees is only read by screen readers
    - Android: the headers show the icon of the app
    - Trending Stocks updates every 5 minutes while the market is open (weekdays, 9:15 am to 3:30 pm), instead of every 30 minutes all day. Not outside market time
    - FII/DII updates once a day: from 4 pm on weekdays it looks for the figures of that day every 30 minutes, and stops when it has them
    - Exchange holidays count as weekdays. Android and iOS can delay an update to save battery. Refresh always works

## 8.1.3 (31 Dec, 2026)

- Fixed
    - Android: a tap on refresh, a tab or Gainers/Losers or High/Low is no longer lost when Android refuses an urgent background job. The data is then loaded with a normal job
    - Android: possible crash of the app when it opens on phones without a widget service

## 8.1.2 (30 Dec, 2026)

- Added
    - Accessibility: screen readers read each row as one sentence, say which tab and which of Gainers/Losers or High/Low is selected, and name the widget of each refresh button. High Contrast is the theme for accessible colours
- Changed
    - The header of the widgets is grey instead of blue in the Light theme
    - The refresh button, the tabs and Gainers/Losers or High/Low are easier to tap (at least 48dp high on Android, larger on iOS)
    - Android: the number of rows takes a large font size of the phone into account

## 8.1.1 (30 Dec, 2026)

- Added
    - Proprietary license, all rights reserved. The code can be viewed, but not used without written permission from StockEdge
- No change to the widgets

## 8.1.0 (30 Dec, 2026)

- Added
    - Analytics: the widgets record added, removed, tab changed, type changed, refreshed and app opened (app opened on Android only)
    - `WidgetConfig.getAnalytics`, which gives the app these events and the widgets that are on the home screen, so that it can send them to its own analytics
    - A background colour for the header of both widgets, in each theme of the app. The tabs of Trending Stocks are part of the header
    - A line between the rows of both widgets
- Changed
    - The rows fill the height of the widget, without empty space at the bottom
    - Android: the text of the rows is larger when there is room, and rows that do not fit are left out instead of cut off
    - iOS: larger text in the Latest FII/DII Activity widget

## 8.0.1 (30 Dec, 2026)

- Changed
    - The author is the same as in `se-youtube-player`, in `package.json` and `SeHomeWidgets.podspec`
    - No change to the widgets

## 8.0.0 (30 Dec, 2026)

First release.

- Added
    - Android widgets, and a first version of the same widgets for iOS
    - Latest FII/DII Activity widget
    - Trending Stocks widget, with the Price Movers, Volume Shockers, 52 Week High Low and All Time High Low tabs on one line
    - `WidgetConfig.setConfig`, which gives the widgets the API base path and the theme of the app (Light, Dark, High Contrast)
- Known limits
    - Android was tested on an emulator with a debug build and the staging API, not yet on a phone or with a release build
    - The iOS code has not been compiled or run yet, and needs the setup described in the README
