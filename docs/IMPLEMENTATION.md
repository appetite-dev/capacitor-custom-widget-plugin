# Implementation guide

How to add the widgets to an app, step by step. The [API guide](API.md) has the details of the API and of
every option.

## What is required

| | Required | For |
| --- | --- | --- |
| Written permission from StockEdge, see [LICENSE](../LICENSE) | Yes | Everyone |
| Capacitor 9 and Node.js 24 | Yes | Everyone |
| The five [API paths](API.md#requests) on one https address, without sign-in | Yes | Everyone |
| `setConfig` with `apiBasePath` when the app starts | Yes | Everyone |
| Handling of the links that the widgets open | Yes | Everyone |
| Android 8 (API 26) or newer | Yes | Android |
| iOS 16 or newer, CocoaPods and a Mac with Xcode | Yes | iOS |
| An App Group, and the widget extension with its own provisioning profile | Yes | iOS |
| The list of the widgets that your app needs | No | Everyone |
| Code and resource shrinking in the release build | No, but recommended | Android |
| `lang`, `theme` and `colors` in `setConfig` | No | Everyone |
| Own pictures for the widget picker | No | Android |
| Sending the analytics events | No | Everyone |

What the widgets take from the app by themselves:

| | Android | iOS |
| --- | --- | --- |
| Name of the app | Its label | Its display name, when the widget extension is added |
| Logo | Its icon | Its icon, from the first `setConfig` on |

> The iOS code has not been compiled or run yet. Check it on a Mac before you plan with it.

## 1. Install the plugin

```bash
npm install github:appetite-dev/capacitor-custom-widget-plugin#v9.2.0
npx cap sync
```

Always give the version. Without it npm installs the newest code, which can be for another version of
Capacitor.

On Android this is all: the widgets, their permissions and the background service are added to the app by
themselves.

## 2. Choose the widgets (optional)

Without this step the app gets all widgets, also those that a later version of the plugin adds. To choose them
yourself, list them in `capacitor.config.ts`:

```ts
/// <reference types="se-home-widgets" />
import type { CapacitorConfig } from '@capacitor/cli';

const config: CapacitorConfig = {
  appId: 'com.example.app',
  appName: 'Example',
  webDir: 'www',
  plugins: {
    WidgetConfig: {
      widgets: ['fii_dii', 'trending_stocks'],
    },
  },
};

export default config;
```

| Name | Widget |
| --- | --- |
| `fii_dii` | Latest FII/DII Activity |
| `trending_stocks` | Trending Stocks |

Then apply the choice:

- **Android**: run `npx cap sync android` and build the app. Each build prints the chosen widgets, for example
  `se-home-widgets: trending_stocks`, and a wrong name stops it.
- **iOS**: run `npx cap sync ios`, and then the script of [step 7](#7-add-the-widget-extension-ios), also when you
  ran it before.

The code, layouts, pictures and texts of the other widgets do not get into the app, also not into a debug build.
When an update of your app no longer has a widget, Android removes it from the home screens of your users.

### Make the release build smaller (Android)

Turn on shrinking in `android/app/build.gradle`. It also removes what your widgets do not use of the code that
all widgets share. The plugin needs no ProGuard rules for this.

```groovy
buildTypes {
    release {
        minifyEnabled true
        shrinkResources true
        proguardFiles getDefaultProguardFile('proguard-android-optimize.txt'), 'proguard-rules.pro'
    }
}
```

This applies to the whole app, so test your release build when you turn it on.

## 3. Send the configuration

Call `setConfig` every time the app starts. Until the first call the widgets only show "Open (name of your
app) once to load data".

```ts
import { Capacitor } from '@capacitor/core';
import { WidgetConfig } from 'se-home-widgets';

export async function configureWidgets(): Promise<void> {
  if (!Capacitor.isNativePlatform()) {
    return; // The plugin works on Android and iOS only
  }
  await WidgetConfig.setConfig({
    apiBasePath: 'https://api.example.com', // required
    lang: 'en', // optional
    theme: 'light', // optional
  });
}
```

Call it again when the user changes the language or the theme. The widgets change at once. A call with the
same values does nothing.

## 4. Use the colours of your app (optional)

Choose the `theme` that is closest to your app, and send the colours that differ in `colors`. The
[API guide](API.md#colors) lists all of them.

```ts
await WidgetConfig.setConfig({
  apiBasePath: 'https://api.example.com',
  theme: isDark ? 'dark' : 'light',
  colors: isDark
    ? { background: '#1A1026', headerBackground: '#3B1F5C', cardBackground: '#2A1B3D' }
    : { headerBackground: '#E9DDF7', cardBackground: '#F7F2FC', textSecondary: '#5A5A5A' },
});
```

- Send the colours in every call. A call without `colors` goes back to those of the theme.
- Colours have to be `#RRGGBB` or `#RGB`. `setConfig` rejects others, such as `rgb(0, 0, 0)` or `red`.
- Keep a contrast of at least 4.5:1 between text and what is behind it, so that everyone can read it.

## 5. Handle the links

A tap on a widget opens the app with a URL such as `stockedge:/trending-stocks?section=price-movers`. The API
guide lists [all routes](API.md#links-that-the-widgets-open). With `@capacitor/app`:

```ts
import { App } from '@capacitor/app';

App.addListener('appUrlOpen', ({ url }) => {
  if (url.startsWith('stockedge:/')) {
    openRoute(url.slice('stockedge:'.length)); // for example /trending-stocks?section=price-movers
  }
});
```

`openRoute` stands for the router of your app. When your pages have other addresses, translate them here.
Register the listener when the app starts, so that it also gets the link that started the app.

On Android the link goes to the launcher activity. In a normal Capacitor app this is `MainActivity`, and
nothing more is needed. An app with another launcher activity has to pass the data and the extras of the
intent on to the Capacitor activity.

## 6. Use your own pictures in the widget picker (optional, Android)

The picker shows a picture of each widget with a neutral logo and the light theme. To show your own, add
images with these names to `android/app/src/main/res/drawable-nodpi/`. They replace those of the plugin:

- `widget_fii_dii_preview.png`
- `widget_trending_stocks_preview.png`

## 7. Add the widget extension (iOS)

Follow [iOS setup](../README.md#ios-setup). An app of another Apple developer team also has to replace the App
Group `group.in.stockedge.app` by its own, because a group belongs to one team. It is in:

- `ios/Shared/WidgetStore.swift`
- `ios/WidgetExtension/WidgetExtension.entitlements`
- `ios/scripts/add_widget_extension.rb`

## 8. Send the analytics (optional)

The widgets record what users do, but send nothing by themselves. See [Analytics](../README.md#analytics).

## Check that it works

1. Install the app and add your widgets before you open it. They ask to open your app, by its name.
2. Open the app once. The widgets load, with your logo and your colours.
3. Change the theme and the language in the app. The widgets follow.
4. Tap the header, a stock and an FII/DII tile, with the app closed and with the app open. The right page
   opens each time.
5. Tap each tab, Gainers/Losers and refresh.
6. Test a release build on a real phone too.

When something does not work, see [Problems](API.md#problems).
