package com.stockedge.plugins.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Home screen widget with the top trending stocks and the tabs of the markets dashboard. */
public class TrendingStocksWidgetProvider extends AppWidgetProvider {

    private static final String ACTION_SELECT_TAB = "com.stockedge.plugins.widgets.SELECT_TAB";
    private static final String ACTION_SELECT_TYPE = "com.stockedge.plugins.widgets.SELECT_TYPE";
    private static final int MAX_STOCKS = 5;
    private static final int TYPE_FIRST = 1; // Gainers / High
    private static final int TYPE_SECOND = 2; // Losers / Low

    @Override
    public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        boolean isSelection = ACTION_SELECT_TAB.equals(action) || ACTION_SELECT_TYPE.equals(action);
        if (!isSelection && !WidgetUi.ACTION_REFRESH.equals(action)) {
            super.onReceive(context, intent);
            return;
        }

        if (isSelection && intent.getData() != null) {
            // Data is stockedge-widget:/trending/<widget id>/<selected value>
            List<String> path = intent.getData().getPathSegments();
            int widgetId = Integer.parseInt(path.get(1));
            int value = Integer.parseInt(path.get(2));
            if (ACTION_SELECT_TAB.equals(action)) {
                WidgetStore.setTab(context, widgetId, value);
            } else {
                WidgetStore.setType(context, widgetId, WidgetStore.getTab(context, widgetId), value);
            }
            AppWidgetManager.getInstance(context)
                .updateAppWidget(widgetId, render(context, widgetId, Collections.emptySet()));
        }
        WidgetRefreshJobService.schedule(
            context, WidgetRefreshJobService.JOB_TRENDING_STOCKS, true);
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        updateAll(context);
    }

    /** The widget was resized, so another number of tabs may fit. */
    @Override
    public void onAppWidgetOptionsChanged(
        Context context, AppWidgetManager manager, int widgetId, Bundle options) {
        manager.updateAppWidget(widgetId, render(context, widgetId, Collections.emptySet()));
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        for (int widgetId : widgetIds) {
            WidgetStore.removeWidget(context, widgetId);
        }
    }

    /** Draws the last known data, then downloads the latest. */
    static void updateAll(Context context) {
        if (widgetIds(context).length == 0) {
            return;
        }
        renderAll(context, Collections.emptySet());
        if (WidgetStore.getApiBasePath(context) != null) {
            WidgetRefreshJobService.schedule(
                context, WidgetRefreshJobService.JOB_TRENDING_STOCKS, false);
        }
    }

    /** Only the lists that are on screen are downloaded, not every tab. */
    static Set<String> requiredUrls(Context context) {
        Set<String> urls = new LinkedHashSet<>();
        String apiBasePath = WidgetStore.getApiBasePath(context);
        if (apiBasePath != null) {
            for (int widgetId : widgetIds(context)) {
                TrendingTab tab = WidgetStore.getTab(context, widgetId);
                urls.add(tab.url(apiBasePath, WidgetStore.getType(context, widgetId, tab)));
            }
        }
        return urls;
    }

    static void renderAll(Context context, Set<String> failedUrls) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        for (int widgetId : widgetIds(context)) {
            manager.updateAppWidget(widgetId, render(context, widgetId, failedUrls));
        }
    }

    private static RemoteViews render(Context context, int widgetId, Set<String> failedUrls) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_trending_stocks);
        TrendingTab tab = WidgetStore.getTab(context, widgetId);
        int type = WidgetStore.getType(context, widgetId, tab);
        WidgetTheme theme = WidgetStore.getTheme(context);

        theme.applyTo(views);
        views.removeAllViews(R.id.widget_rows);
        views.setTextViewText(R.id.widget_status, "");
        views.setViewVisibility(R.id.widget_message, View.VISIBLE);
        views.setOnClickPendingIntent(R.id.widget_header,
            WidgetUi.openApp(context, "/trending-stocks?section=" + tab.section));

        String apiBasePath = WidgetStore.getApiBasePath(context);
        if (apiBasePath == null) {
            views.setViewVisibility(R.id.widget_refresh, View.GONE);
            views.setViewVisibility(R.id.widget_tabs, View.GONE);
            views.setViewVisibility(R.id.widget_types, View.GONE);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_open_app));
            views.setOnClickPendingIntent(R.id.widget_message, WidgetUi.openApp(context, "/app/markets"));
            return views;
        }

        views.setViewVisibility(R.id.widget_refresh, View.VISIBLE);
        views.setOnClickPendingIntent(R.id.widget_refresh, WidgetUi.broadcast(
            context, TrendingStocksWidgetProvider.class, WidgetUi.ACTION_REFRESH, "trending/refresh"));
        renderTabs(context, views, widgetId, tab, theme);
        renderTypes(context, views, widgetId, tab, type, theme);

        String url = tab.url(apiBasePath, type);
        boolean failed = failedUrls.contains(url);
        String body = WidgetStore.getResponse(context, url);
        if (body == null) {
            views.setTextViewText(R.id.widget_message, context.getString(
                failed ? R.string.widget_load_failed : R.string.widget_loading));
            return views;
        }

        try {
            JSONArray stocks = new JSONArray(body);
            int count = Math.min(stocks.length(), MAX_STOCKS);
            for (int i = 0; i < count; i++) {
                views.addView(R.id.widget_rows, row(context, stocks.getJSONObject(i), tab, type, theme));
            }
            String time = WidgetUi.time(WidgetStore.getResponseTime(context, url));
            views.setTextViewText(R.id.widget_status, context.getString(
                failed ? R.string.widget_update_failed : R.string.widget_updated, time));
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_trending_empty));
            views.setViewVisibility(R.id.widget_message, count == 0 ? View.VISIBLE : View.GONE);
        } catch (JSONException e) {
            views.removeAllViews(R.id.widget_rows);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_load_failed));
        }
        return views;
    }

    private static void renderTabs(
        Context context, RemoteViews views, int widgetId, TrendingTab selected,
        WidgetTheme theme) {
        views.setViewVisibility(R.id.widget_tabs, View.VISIBLE);
        TabStrip strip = TabStrip.around(context, widgetId, selected);
        for (TrendingTab tab : TrendingTab.values()) {
            views.setViewVisibility(
                tab.viewId, strip.contains(tab.ordinal()) ? View.VISIBLE : View.GONE);
            boolean isSelected = tab == selected;
            SpannableString name = new SpannableString(context.getString(tab.nameId));
            if (isSelected) {
                name.setSpan(new StyleSpan(Typeface.BOLD), 0, name.length(), 0);
            }
            views.setTextViewText(tab.textViewId, name);
            views.setTextColor(
                tab.textViewId, isSelected ? theme.textPrimary : theme.textSecondary);
            views.setInt(tab.lineViewId, "setBackgroundColor",
                isSelected ? theme.textPrimary : Color.TRANSPARENT);
            views.setOnClickPendingIntent(tab.viewId, selectTab(context, widgetId, tab.ordinal()));
        }
        renderArrow(context, views, widgetId, R.id.widget_tabs_previous, strip.first - 1, theme);
        renderArrow(context, views, widgetId, R.id.widget_tabs_next, strip.last + 1, theme);
    }

    /** An arrow opens the nearest tab that is not on screen. It is hidden when there is none. */
    private static void renderArrow(Context context, RemoteViews views, int widgetId, int viewId,
        int tabIndex, WidgetTheme theme) {
        boolean hasTab = tabIndex >= 0 && tabIndex < TrendingTab.values().length;
        views.setViewVisibility(viewId, hasTab ? View.VISIBLE : View.GONE);
        if (hasTab) {
            views.setInt(viewId, "setColorFilter", theme.textSecondary);
            views.setOnClickPendingIntent(viewId, selectTab(context, widgetId, tabIndex));
        }
    }

    private static PendingIntent selectTab(Context context, int widgetId, int tabIndex) {
        return WidgetUi.broadcast(context, TrendingStocksWidgetProvider.class, ACTION_SELECT_TAB,
            "trending/" + widgetId + "/" + tabIndex);
    }

    private static void renderTypes(
        Context context, RemoteViews views, int widgetId, TrendingTab tab, int type,
        WidgetTheme theme) {
        views.setViewVisibility(R.id.widget_types, tab.hasTypes() ? View.VISIBLE : View.GONE);
        if (!tab.hasTypes()) {
            return;
        }
        boolean isPriceMovers = tab == TrendingTab.PRICE_MOVERS;
        views.setTextViewText(R.id.widget_type_first,
            context.getString(isPriceMovers ? R.string.widget_gainers : R.string.widget_high));
        views.setTextViewText(R.id.widget_type_second,
            context.getString(isPriceMovers ? R.string.widget_losers : R.string.widget_low));
        views.setInt(R.id.widget_types, "setBackgroundColor", theme.segmentBackground);
        renderType(views, R.id.widget_type_first, type == TYPE_FIRST, theme);
        renderType(views, R.id.widget_type_second, type == TYPE_SECOND, theme);
        views.setOnClickPendingIntent(R.id.widget_type_first, WidgetUi.broadcast(
            context, TrendingStocksWidgetProvider.class, ACTION_SELECT_TYPE,
            "trending/" + widgetId + "/" + TYPE_FIRST));
        views.setOnClickPendingIntent(R.id.widget_type_second, WidgetUi.broadcast(
            context, TrendingStocksWidgetProvider.class, ACTION_SELECT_TYPE,
            "trending/" + widgetId + "/" + TYPE_SECOND));
    }

    private static void renderType(
        RemoteViews views, int viewId, boolean isSelected, WidgetTheme theme) {
        views.setInt(viewId, "setBackgroundColor",
            isSelected ? theme.segmentSelected : theme.segmentBackground);
        views.setTextColor(viewId, isSelected ? theme.segmentSelectedText : theme.segmentText);
    }

    private static RemoteViews row(
        Context context, JSONObject stock, TrendingTab tab, int type, WidgetTheme theme) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_trending_stocks_row);
        row.setTextViewText(R.id.widget_row_name, stock.optString("Name"));
        row.setTextViewText(R.id.widget_row_detail, detail(context, stock, tab, type));
        row.setTextViewText(R.id.widget_row_value,
            stock.isNull("C") ? "-" : WidgetUi.number(stock.optDouble("C"), 2));

        double change = stock.optDouble("CZG", 0);
        String percent = stock.isNull("CZG") ? "-" : WidgetUi.signed(change) + "%";
        row.setTextViewText(R.id.widget_row_change, stock.isNull("CZ")
            ? percent
            : WidgetUi.signed(stock.optDouble("CZ")) + " (" + percent + ")");
        row.setTextColor(R.id.widget_row_name, theme.textPrimary);
        row.setTextColor(R.id.widget_row_detail, theme.textSecondary);
        row.setTextColor(R.id.widget_row_value, theme.textPrimary);
        row.setTextColor(R.id.widget_row_change, theme.changeColor(change));

        // The all time high/low API names the slug differently.
        String slug = stock.optString("Slug", stock.optString("SecuritySlug"));
        row.setOnClickPendingIntent(R.id.widget_row, WidgetUi.openApp(context,
            "/share/" + Uri.encode(slug) + "/" + stock.optLong("SecurityID") + "?section=prices"));
        return row;
    }

    /** Second line of a stock: the figure the tab is about, or else the sector. */
    private static String detail(Context context, JSONObject stock, TrendingTab tab, int type) {
        boolean isHigh = type == TYPE_FIRST;
        String key;
        int label;
        int decimals = 2;
        switch (tab) {
            case VOLUME_SHOCKERS:
                key = "TQM";
                label = R.string.widget_volume_times;
                decimals = 1;
                break;
            case WEEK_52_HIGH_LOW:
                key = isHigh ? "W52HN" : "W52LN";
                label = isHigh ? R.string.widget_new_52_week_high : R.string.widget_new_52_week_low;
                break;
            case ALL_TIME_HIGH_LOW:
                key = isHigh ? "ATH" : "ATL";
                label = isHigh ? R.string.widget_new_all_time_high : R.string.widget_new_all_time_low;
                break;
            default:
                return stock.optString("SectorName");
        }
        return stock.isNull(key)
            ? stock.optString("SectorName")
            : context.getString(label, WidgetUi.number(stock.optDouble(key), decimals));
    }

    private static int[] widgetIds(Context context) {
        return AppWidgetManager.getInstance(context)
            .getAppWidgetIds(new ComponentName(context, TrendingStocksWidgetProvider.class));
    }
}
