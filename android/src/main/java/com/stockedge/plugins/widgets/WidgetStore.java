package com.stockedge.plugins.widgets;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.Objects;
import org.json.JSONException;
import org.json.JSONObject;

/** Persists the configuration from the TS code, the last API responses and the selected tab of each widget. */
final class WidgetStore {

    private static final String CONFIG_PREFS = "stockedge_widget_config";
    private static final String CACHE_PREFS = "stockedge_widget_cache";
    private static final String KEY_API_BASE_PATH = "api_base_path";
    private static final String KEY_LANG = "lang";
    private static final String KEY_THEME = "theme";
    private static final String KEY_COLORS = "colors";
    private static final String DEFAULT_LANG = "en";
    private static final String TIME_SUFFIX = "#time";

    private WidgetStore() {}

    /** Null until the app has been opened once after installation. */
    static String getApiBasePath(Context context) {
        return config(context).getString(KEY_API_BASE_PATH, null);
    }

    /** Language of the names in the API responses. */
    static String getLang(Context context) {
        return config(context).getString(KEY_LANG, DEFAULT_LANG);
    }

    /**
     * @param lang null or empty for English
     * @param colors colours of the app that replace those of the theme, or null
     * @return false when the widgets already use this configuration
     */
    static boolean setConfig(
        Context context, String apiBasePath, String lang, String themeCode, JSONObject colors) {
        String newBasePath = apiBasePath.replaceAll("/+$", "");
        String newLang = lang == null || lang.isEmpty() ? DEFAULT_LANG : lang;
        boolean isNewApi = !newBasePath.equals(getApiBasePath(context))
            || !newLang.equals(getLang(context));
        String newColors = colors == null ? null : colors.toString();
        if (!isNewApi && Objects.equals(themeCode, config(context).getString(KEY_THEME, null))
            && Objects.equals(newColors, config(context).getString(KEY_COLORS, null))) {
            return false;
        }
        if (isNewApi) {
            cache(context).edit().clear().apply();
        }
        config(context).edit()
            .putString(KEY_API_BASE_PATH, newBasePath)
            .putString(KEY_LANG, newLang)
            .putString(KEY_THEME, themeCode)
            .putString(KEY_COLORS, newColors)
            .apply();
        return true;
    }

    static WidgetTheme getTheme(Context context) {
        String colors = config(context).getString(KEY_COLORS, null);
        try {
            return new WidgetTheme(config(context).getString(KEY_THEME, null),
                colors == null ? null : new JSONObject(colors));
        } catch (JSONException e) {
            throw new IllegalStateException(e); // setConfig wrote it from a JSONObject
        }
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
