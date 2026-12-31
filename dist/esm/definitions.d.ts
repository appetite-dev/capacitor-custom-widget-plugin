/** The themes the widgets have colours for. */
export type WidgetTheme = 'light' | 'dark' | 'high-contrast-dark';
/** Everything the widgets need from the app. Add new fields here. */
export interface WidgetConfigOptions {
    /** Base path of the API, without a trailing slash. Must be an https URL. */
    apiBasePath: string;
    /** Language of the names from the API, sent as its lang parameter. Defaults to en. */
    lang?: string;
    /** Theme to draw the widgets in. Defaults to light. */
    theme?: WidgetTheme;
}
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
