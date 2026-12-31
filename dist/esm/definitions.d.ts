/// <reference types="@capacitor/cli" preserve="true" />
declare module '@capacitor/cli' {
    interface PluginsConfig {
        WidgetConfig?: {
            /**
             * The widgets that the app has. The build leaves out the others.
             * Run `npx cap sync` after a change. Defaults to all widgets.
             */
            widgets?: WidgetName[];
        };
    }
}
/** The themes the widgets have colours for. */
export type WidgetTheme = 'light' | 'dark' | 'high-contrast-dark';
/** Colours of the app, as #RRGGBB or #RGB. */
export interface WidgetColors {
    background: string;
    /** Line around the widget, Android only. Defaults to background when that is set. */
    border: string;
    /** Titles, names and prices. */
    textPrimary: string;
    /** Details, tabs that are not selected, and the refresh button. */
    textSecondary: string;
    /** Text of rises and net buy. */
    positive: string;
    /** Text of falls and net sell. */
    negative: string;
    /** Behind the title and the tabs. */
    headerBackground: string;
    /** Behind Gainers/Losers and High/Low. */
    segmentBackground: string;
    /** Behind the selected one of them. */
    segmentSelected: string;
    segmentSelectedText: string;
    segmentText: string;
    /** Behind rises and net buy. */
    positiveBackground: string;
    /** Behind falls and net sell. */
    negativeBackground: string;
    /** Behind each stock. */
    cardBackground: string;
    /** Circle with the first letter of a stock. */
    avatarBackground: string;
    avatarText: string;
}
/** Everything the widgets need from the app. Add new fields here. */
export interface WidgetConfigOptions {
    /** Base path of the API, without a trailing slash. Must be an https URL. */
    apiBasePath: string;
    /** Language of the names from the API, sent as its lang parameter. Defaults to en. */
    lang?: string;
    /** Theme to draw the widgets in. Defaults to light. */
    theme?: WidgetTheme;
    /** Colours of the app. The others come from the theme. */
    colors?: Partial<WidgetColors>;
}
/** Also the name of the folder of the widget in the plugin. */
export type WidgetName = 'fii_dii' | 'trending_stocks';
/** Something a user did with a widget. */
export interface WidgetEvent {
    /** iOS does not report widget_app_opened yet. */
    name: 'widget_added' | 'widget_removed' | 'widget_tab_changed' | 'widget_type_changed' | 'widget_refreshed' | 'widget_app_opened';
    /** When it happened, in milliseconds since 1970. */
    time: number;
    params: {
        widget: WidgetName;
        /** Language of the widget at that moment. */
        lang: string;
        /** For example price-movers. Only for trending_stocks. */
        tab?: string;
        /** gainers, losers, high or low. Only for widget_type_changed. */
        type?: string;
        /** What was tapped: header, row or message. Only for widget_app_opened. */
        target?: string;
    };
}
export interface WidgetAnalytics {
    /** Events since the last call, oldest first. At most the last 200. */
    events: WidgetEvent[];
    /** The widgets that are on the home screen now. */
    installed: WidgetName[];
}
export interface WidgetConfigPlugin {
    /**
     * Saves the configuration. If it changed, redraws the widgets and downloads their latest data.
     * Android and iOS only.
     */
    setConfig(options: WidgetConfigOptions): Promise<void>;
    /**
     * Returns what users did with the widgets since the last call, and forgets it.
     * The plugin has no analytics of its own, so sending the events is up to the app.
     * Android and iOS only.
     */
    getAnalytics(): Promise<WidgetAnalytics>;
}
