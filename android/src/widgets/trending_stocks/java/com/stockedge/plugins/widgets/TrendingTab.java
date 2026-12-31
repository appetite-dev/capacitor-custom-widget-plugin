package com.stockedge.plugins.widgets;

import android.net.Uri;

/** Tabs of the trending stocks widget, in the same order as in the markets dashboard. */
enum TrendingTab {
    PRICE_MOVERS(R.string.widget_price_movers, R.id.widget_tab_price_movers,
        R.id.widget_tab_price_movers_text, R.id.widget_tab_price_movers_line,
        "GetTopPriceMovers", "gainerLosersTypeEnum", "price-movers"),
    VOLUME_SHOCKERS(R.string.widget_volume_shockers, R.id.widget_tab_volume_shockers,
        R.id.widget_tab_volume_shockers_text, R.id.widget_tab_volume_shockers_line,
        "GetTopVolumeShockers", null, "volume-shockers"),
    WEEK_52_HIGH_LOW(R.string.widget_52_week, R.id.widget_tab_52_week,
        R.id.widget_tab_52_week_text, R.id.widget_tab_52_week_line,
        "GetTop52WeekHighLow", "weeks52TypeEnum", "52-week-high-low"),
    ALL_TIME_HIGH_LOW(R.string.widget_all_time, R.id.widget_tab_all_time,
        R.id.widget_tab_all_time_text, R.id.widget_tab_all_time_line,
        "GetLatestAllTimeHighLow", "highLowTypeEnum", "all-time-high-low");

    final int nameId;
    final int viewId;
    final int textViewId;
    final int lineViewId;
    final String section;
    private final String endpoint;
    private final String typeParam;

    TrendingTab(
        int nameId, int viewId, int textViewId, int lineViewId, String endpoint, String typeParam,
        String section) {
        this.nameId = nameId;
        this.viewId = viewId;
        this.textViewId = textViewId;
        this.lineViewId = lineViewId;
        this.endpoint = endpoint;
        this.typeParam = typeParam;
        this.section = section;
    }

    boolean hasTypes() {
        return typeParam != null;
    }

    /** Name of a type for analytics. */
    String typeName(int type) {
        if (this == PRICE_MOVERS) {
            return type == 1 ? "gainers" : "losers";
        }
        return type == 1 ? "high" : "low";
    }

    String url(String apiBasePath, String lang, int type) {
        String url = apiBasePath + "/Api/MarketHomeDashboardApi/" + endpoint
            + "?lang=" + Uri.encode(lang);
        return hasTypes() ? url + "&" + typeParam + "=" + type : url;
    }
}
