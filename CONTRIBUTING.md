# Contributing

Thank you for helping to improve the StockEdge home screen widgets.

## Before you start

The code can be viewed, but it is proprietary (see [LICENSE](LICENSE)). You may only change it or send a
pull request with written permission from StockEdge. Write to
[support@stockedge.com](mailto:support@stockedge.com) to ask for it.

Everyone can help without permission:

- [Report a bug or suggest a feature](https://github.com/appetite-dev/capacitor-custom-widget-plugin/issues/new/choose)
- Report a security problem privately, see [SECURITY.md](SECURITY.md)
- Report an accessibility barrier, see [ACCESSIBILITY.md](ACCESSIBILITY.md)

The [Code of Conduct](CODE_OF_CONDUCT.md) applies everywhere in this repository.

## Set up

```bash
npm install
npm run build
```

The widgets run only inside an app, so test them in a Capacitor 9 app that has the plugin installed. The
[README](README.md) explains how to install it, what lives where, and the extra steps for iOS.

## Make a change

1. Create a branch from `master`, for example `fix/tab-names` or `feature/new-widget`. Names that look like
   a second main branch, such as `main` or `master-2`, are blocked.
2. Keep the change small and about one thing.
3. Run `npm run build` when you changed `src/`, and commit `dist/` too. Apps install it straight from git.
4. Add the change to `CHANGELOG.md`, and to `README.md` when the usage changes.
5. Open a pull request to `master` and fill in the template. It needs one approval.

## What to keep in mind

- `WidgetConfigPlugin` is the only class on Android that uses Capacitor. Keep it that way, so that updates of
  Capacitor do not affect the widgets.
- The plugin has no analytics of its own. It records events, and the app sends them.
- Name, logo and colours come from the app that uses the plugin. Do not write any of them into the widgets.
  A new colour also has to be added to `WidgetColors`, to `WidgetTheme` on both platforms and to `docs/API.md`.
- Everything has to work on Android and iOS. Say so in the pull request when you could test only one.
- Check visible changes in Light, Dark and High Contrast, with a small widget, a large font size, and in
  English, Hindi and Bengali.
- Give every new button and row a text for screen readers, and never show something with colour alone.
- Never commit passwords, keys, or personal or account data.

## Add a widget

Each widget is a folder with the name that apps and analytics use, such as `trending_stocks`. The code that the
widgets share must not refer to one of them, because an app can leave it out.

1. Add the name to `WidgetName` in `src/definitions.ts`.
2. Android: add `android/src/widgets/<name>/` with
   - `AndroidManifest.xml` with one receiver. The build reads the class of the widget from it.
   - `java/`: a class that extends `HomeWidgetProvider`, with two job ids that no other widget uses
   - `res/`: layouts, pictures and texts, with names that no other widget uses
3. iOS: add `ios/widgets/<name>/` with the Swift files, add the widget to `StockEdgeWidgets.swift` inside
   `#if WIDGET_<NAME>`, and add its kind to `getAnalytics` in `WidgetConfigPlugin.swift`.
4. Add it to the tables in `docs/`, and the paths that it calls to `docs/API.md`.
5. Build an app with only the new widget, and one without it.

## Tests

The update times on Android have unit tests in `android/src/test`. Run them from the `android` folder of an
app that uses a local copy of the plugin:

```bash
./gradlew :se-home-widgets:testDebugUnitTest
```

Add tests when you change `UpdateSchedule`.

## Releases

Only the maintainers release, as described in the [README](README.md#release). A published version cannot be
changed, so a mistake needs a new version.
