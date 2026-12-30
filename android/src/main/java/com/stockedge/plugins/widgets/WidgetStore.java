package com.stockedge.plugins.widgets;

import android.content.Context;
import android.content.SharedPreferences;

/** Persists the configuration from the TS code, the last API responses and the selected tab of each widget. */
final class WidgetStore {

    private static final String CONFIG_PREFS = "stockedge_widget_config";
    private static final String CACHE_PREFS = "stockedge_widget_cache";
    private static final String KEY_API_BASE_PATH = "api_base_path";
    private static final String KEY_THEME = "theme";
    private static final String TIME_SUFFIX = "#time";

    private WidgetStore() {}

    /** Null until the app has been opened once after installation. */
    static String getApiBasePath(Context context) {
        return config(context).getString(KEY_API_BASE_PATH, null);
    }

    static void setApiBasePath(Context context, String apiBasePath) {
        String value = apiBasePath.replaceAll("/+$", "");
        if (!value.equals(getApiBasePath(context))) {
            config(context).edit().putString(KEY_API_BASE_PATH, value).apply();
            cache(context).edit().clear().apply();
        }
    }

    static WidgetTheme getTheme(Context context) {
        return WidgetTheme.fromCode(config(context).getString(KEY_THEME, null));
    }

    static void setTheme(Context context, String themeCode) {
        config(context).edit().putString(KEY_THEME, themeCode).apply();
    }

    // Responses are keyed by full URL, so data of one environment is never shown for another.
    static String getResponse(Context context, String url) {
        return cache(context).getString(url, null);
    }

    static long getResponseTime(Context context, String url) {
        return cache(context).getLong(url + TIME_SUFFIX, 0);
    }

    static void putResponse(Context context, String url, String body) {
        cache(context).edit()
            .putString(url, body)
            .putLong(url + TIME_SUFFIX, System.currentTimeMillis())
            .apply();
    }

    static TrendingTab getTab(Context context, int widgetId) {
        int index = config(context).getInt("tab_" + widgetId, 0);
        TrendingTab[] tabs = TrendingTab.values();
        return index >= 0 && index < tabs.length ? tabs[index] : tabs[0];
    }

    static void setTab(Context context, int widgetId, int index) {
        config(context).edit().putInt("tab_" + widgetId, index).apply();
    }

    /** 1 = Gainers / High, 2 = Losers / Low. These are the enum values used by the API. */
    static int getType(Context context, int widgetId, TrendingTab tab) {
        return config(context).getInt("type_" + widgetId + "_" + tab.ordinal(), 1);
    }

    static void setType(Context context, int widgetId, TrendingTab tab, int type) {
        config(context).edit().putInt("type_" + widgetId + "_" + tab.ordinal(), type).apply();
    }

    static void removeWidget(Context context, int widgetId) {
        SharedPreferences.Editor editor = config(context).edit().remove("tab_" + widgetId);
        for (TrendingTab tab : TrendingTab.values()) {
            editor.remove("type_" + widgetId + "_" + tab.ordinal());
        }
        editor.apply();
    }

    private static SharedPreferences config(Context context) {
        return context.getSharedPreferences(CONFIG_PREFS, Context.MODE_PRIVATE);
    }

    private static SharedPreferences cache(Context context) {
        return context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE);
    }
}
