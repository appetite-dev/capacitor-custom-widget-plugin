# Changelog

The major version follows the Capacitor major version: 8.x of this plugin is for Capacitor 8.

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
