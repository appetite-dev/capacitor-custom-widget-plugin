/** The themes the widgets have colours for. */
export type WidgetTheme = 'light' | 'dark' | 'high-contrast-dark';
/** Everything the widgets need from the app. Add new fields here. */
export interface WidgetConfigOptions {
    /** Base path of the API, without a trailing slash. Must be an https URL. */
    apiBasePath: string;
    /** Theme to draw the widgets in. Defaults to light. */
    theme?: WidgetTheme;
}
export interface WidgetConfigPlugin {
    /**
     * Saves the configuration. If it changed, redraws the widgets and downloads their latest data.
     * Android and iOS only.
     */
    setConfig(options: WidgetConfigOptions): Promise<void>;
}
