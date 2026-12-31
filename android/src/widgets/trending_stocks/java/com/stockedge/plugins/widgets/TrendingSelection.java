package com.stockedge.plugins.widgets;

import android.content.Context;
import android.content.SharedPreferences;

/** Remembers the selected tab of each trending stocks widget, and the type on each tab. */
final class TrendingSelection {

    private TrendingSelection() {}

    static TrendingTab getTab(Context context, int widgetId) {
        int index = WidgetStore.config(context).getInt("tab_" + widgetId, 0);
        TrendingTab[] tabs = TrendingTab.values();
        return index >= 0 && index < tabs.length ? tabs[index] : tabs[0];
    }

    static void setTab(Context context, int widgetId, int index) {
        WidgetStore.config(context).edit().putInt("tab_" + widgetId, index).apply();
    }

    /** 1 = Gainers / High, 2 = Losers / Low. These are the enum values used by the API. */
    static int getType(Context context, int widgetId, TrendingTab tab) {
        return WidgetStore.config(context).getInt("type_" + widgetId + "_" + tab.ordinal(), 1);
    }

    static void setType(Context context, int widgetId, TrendingTab tab, int type) {
        WidgetStore.config(context).edit()
            .putInt("type_" + widgetId + "_" + tab.ordinal(), type).apply();
    }

    static void remove(Context context, int widgetId) {
        SharedPreferences.Editor editor =
            WidgetStore.config(context).edit().remove("tab_" + widgetId);
        for (TrendingTab tab : TrendingTab.values()) {
            editor.remove("type_" + widgetId + "_" + tab.ordinal());
        }
        editor.apply();
    }
}
