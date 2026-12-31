package com.stockedge.plugins.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.text.SpannableString;
import android.text.TextUtils;
import android.text.style.StyleSpan;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Home screen widget with the top trending stocks and the tabs of the markets dashboard. */
public class TrendingStocksWidgetProvider extends AppWidgetProvider {

    private static final String ACTION_SELECT_TAB = "com.stockedge.plugins.widgets.SELECT_TAB";
    private static final String ACTION_SELECT_TYPE = "com.stockedge.plugins.widgets.SELECT_TYPE";
    private static final int MAX_STOCKS = 5;
    private static final int OTHER_HEIGHT = 110; // of all but the rows and the types, in dp
    private static final int TYPES_HEIGHT = 48;
    private static final int ROW_HEIGHT = 48; // the least a row needs, in dp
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
                selectTab(context, widgetId, value);
            } else {
                selectType(context, widgetId, value);
            }
            render(context, widgetId, Collections.emptySet());
        }
        if (!isSelection) {
            WidgetAnalytics.record(context, WidgetAnalytics.REFRESHED,
                WidgetAnalytics.TRENDING_STOCKS, null, null);
        }
        WidgetRefreshJobService.scheduleNow(context, WidgetRefreshJobService.JOB_TRENDING_STOCKS);
    }

    private static void selectTab(Context context, int widgetId, int index) {
        TrendingTab previous = WidgetStore.getTab(context, widgetId);
        WidgetStore.setTab(context, widgetId, index);
        TrendingTab tab = WidgetStore.getTab(context, widgetId);
        if (tab != previous) {
            WidgetAnalytics.record(context, WidgetAnalytics.TAB_CHANGED,
                WidgetAnalytics.TRENDING_STOCKS, tab.section, null);
        }
    }

    private static void selectType(Context context, int widgetId, int type) {
        TrendingTab tab = WidgetStore.getTab(context, widgetId);
        if (type != WidgetStore.getType(context, widgetId, tab)) {
            WidgetStore.setType(context, widgetId, tab, type);
            WidgetAnalytics.record(context, WidgetAnalytics.TYPE_CHANGED,
                WidgetAnalytics.TRENDING_STOCKS, tab.section, tab.typeName(type));
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        WidgetAnalytics.recordAdded(context, WidgetAnalytics.TRENDING_STOCKS, widgetIds);
        updateAll(context);
    }

    /** The widget was resized, so another number of tabs and rows may fit. */
    @Override
    public void onAppWidgetOptionsChanged(
        Context context, AppWidgetManager manager, int widgetId, Bundle options) {
        render(context, widgetId, Collections.emptySet());
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        for (int widgetId : widgetIds) {
            WidgetStore.removeWidget(context, widgetId);
        }
        WidgetAnalytics.recordRemoved(context, WidgetAnalytics.TRENDING_STOCKS, widgetIds);
    }

    /** The last widget was removed. */
    @Override
    public void onDisabled(Context context) {
        WidgetRefreshJobService.cancel(context, WidgetRefreshJobService.JOB_TRENDING_STOCKS_AUTOMATIC);
    }

    static boolean isInstalled(Context context) {
        return widgetIds(context).length > 0;
    }

    /** Draws the last known data, and downloads the latest when it is time for that. */
    static void updateAll(Context context) {
        if (widgetIds(context).length == 0) {
            return;
        }
        renderAll(context, Collections.emptySet());
        scheduleNext(context, Collections.emptySet());
    }

    /** @param triedUrls what was downloaded just now, also when that failed */
    static void scheduleNext(Context context, Set<String> triedUrls) {
        long now = System.currentTimeMillis();
        long next = Long.MAX_VALUE;
        for (String url : requiredUrls(context)) {
            boolean tried = triedUrls.contains(url);
            long lastTry = tried ? now : WidgetStore.getResponseTime(context, url);
            next = Math.min(next, tried && WidgetStore.getResponse(context, url) == null
                ? UpdateSchedule.retryWithoutData(now)
                : UpdateSchedule.nextStocksUpdate(lastTry, now));
        }
        if (next != Long.MAX_VALUE) {
            WidgetRefreshJobService.scheduleAt(
                context, WidgetRefreshJobService.JOB_TRENDING_STOCKS_AUTOMATIC, next);
        }
    }

    /** Only the lists that are on screen are downloaded, not every tab. */
    static Set<String> requiredUrls(Context context) {
        Set<String> urls = new LinkedHashSet<>();
        String apiBasePath = WidgetStore.getApiBasePath(context);
        if (apiBasePath != null) {
            for (int widgetId : widgetIds(context)) {
                TrendingTab tab = WidgetStore.getTab(context, widgetId);
                urls.add(tab.url(apiBasePath, WidgetStore.getLang(context),
                    WidgetStore.getType(context, widgetId, tab)));
            }
        }
        return urls;
    }

    static void renderAll(Context context, Set<String> failedUrls) {
        for (int widgetId : widgetIds(context)) {
            render(context, widgetId, failedUrls);
        }
    }

    private static void render(Context context, int widgetId, Set<String> failedUrls) {
        AppWidgetManager.getInstance(context).updateAppWidget(widgetId, WidgetSize.render(
            context, widgetId, size -> views(context, widgetId, size, failedUrls)));
    }

    private static RemoteViews views(
        Context context, int widgetId, WidgetSize size, Set<String> failedUrls) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_trending_stocks);
        TrendingTab tab = WidgetStore.getTab(context, widgetId);
        int type = WidgetStore.getType(context, widgetId, tab);
        WidgetTheme theme = WidgetStore.getTheme(context);

        theme.applyTo(context, views);
        views.removeAllViews(R.id.widget_rows);
        views.setTextViewText(R.id.widget_status, "");
        views.setViewVisibility(R.id.widget_message, View.VISIBLE);
        views.setOnClickPendingIntent(R.id.widget_header, openApp(
            context, "/trending-stocks?section=" + tab.section, WidgetAnalytics.TARGET_HEADER, tab));

        String apiBasePath = WidgetStore.getApiBasePath(context);
        if (apiBasePath == null) {
            views.setViewVisibility(R.id.widget_refresh, View.GONE);
            views.setViewVisibility(R.id.widget_tabs, View.GONE);
            views.setViewVisibility(R.id.widget_types, View.GONE);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_open_app));
            views.setOnClickPendingIntent(R.id.widget_message, openApp(
                context, "/app/markets", WidgetAnalytics.TARGET_MESSAGE, tab));
            return views;
        }

        views.setViewVisibility(R.id.widget_refresh, View.VISIBLE);
        views.setContentDescription(R.id.widget_refresh, context.getString(
            R.string.widget_refresh_named, context.getString(R.string.widget_trending_title)));
        views.setOnClickPendingIntent(R.id.widget_refresh, WidgetUi.broadcast(
            context, TrendingStocksWidgetProvider.class, WidgetUi.ACTION_REFRESH, "trending/refresh"));
        renderTabs(context, views, widgetId, tab, theme);
        renderTypes(context, views, widgetId, tab, type, theme);

        String url = tab.url(apiBasePath, WidgetStore.getLang(context), type);
        boolean failed = failedUrls.contains(url);
        String body = WidgetStore.getResponse(context, url);
        if (body == null) {
            views.setTextViewText(R.id.widget_message, context.getString(
                failed ? R.string.widget_load_failed : R.string.widget_loading));
            return views;
        }

        try {
            JSONArray stocks = new JSONArray(body);
            int otherHeight = OTHER_HEIGHT + (tab.hasTypes() ? TYPES_HEIGHT : 0);
            int count = Math.min(stocks.length(), MAX_STOCKS);
            int visible = size.visibleRows(count, otherHeight, ROW_HEIGHT);
            float textScale = size.textScale(visible, otherHeight, ROW_HEIGHT);
            for (int i = 0; i < Math.min(visible, count); i++) {
                views.addView(R.id.widget_rows,
                    row(context, stocks.getJSONObject(i), tab, type, textScale, size.isWide(), theme));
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
            views.setContentDescription(tab.viewId, context.getString(
                isSelected ? R.string.widget_tab_selected : R.string.widget_tab_not_selected,
                context.getString(tab.nameId)));
            views.setInt(tab.lineViewId, "setBackgroundColor",
                isSelected ? theme.textPrimary : Color.TRANSPARENT);
            views.setOnClickPendingIntent(tab.viewId, tabIntent(context, widgetId, tab.ordinal()));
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
            views.setOnClickPendingIntent(viewId, tabIntent(context, widgetId, tabIndex));
        }
    }

    private static PendingIntent tabIntent(Context context, int widgetId, int tabIndex) {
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
        views.setInt(R.id.widget_types_background, "setColorFilter", theme.segmentBackground);
        renderType(views, R.id.widget_type_first, R.id.widget_type_first_background,
            type == TYPE_FIRST, theme);
        renderType(views, R.id.widget_type_second, R.id.widget_type_second_background,
            type == TYPE_SECOND, theme);
        views.setContentDescription(R.id.widget_type_first_button, typeDescription(context,
            isPriceMovers ? R.string.widget_gainers : R.string.widget_high, type == TYPE_FIRST));
        views.setContentDescription(R.id.widget_type_second_button, typeDescription(context,
            isPriceMovers ? R.string.widget_losers : R.string.widget_low, type == TYPE_SECOND));
        views.setOnClickPendingIntent(R.id.widget_type_first_button, WidgetUi.broadcast(
            context, TrendingStocksWidgetProvider.class, ACTION_SELECT_TYPE,
            "trending/" + widgetId + "/" + TYPE_FIRST));
        views.setOnClickPendingIntent(R.id.widget_type_second_button, WidgetUi.broadcast(
            context, TrendingStocksWidgetProvider.class, ACTION_SELECT_TYPE,
            "trending/" + widgetId + "/" + TYPE_SECOND));
    }

    private static String typeDescription(Context context, int nameId, boolean isSelected) {
        String name = context.getString(nameId);
        return isSelected ? context.getString(R.string.widget_type_selected, name) : name;
    }

    private static void renderType(RemoteViews views, int textViewId, int backgroundViewId,
        boolean isSelected, WidgetTheme theme) {
        views.setViewVisibility(backgroundViewId, isSelected ? View.VISIBLE : View.INVISIBLE);
        views.setInt(backgroundViewId, "setColorFilter", theme.segmentSelected);
        views.setTextColor(textViewId, isSelected ? theme.segmentSelectedText : theme.segmentText);
    }

    private static RemoteViews row(
        Context context, JSONObject stock, TrendingTab tab, int type, float textScale,
        boolean hasAvatar, WidgetTheme theme) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_trending_stocks_row);
        row.setTextViewText(R.id.widget_row_name, stock.optString("Name"));
        row.setTextViewText(R.id.widget_row_detail, detail(context, stock, tab, type));
        row.setTextViewText(R.id.widget_row_value,
            stock.isNull("C") ? "-" : WidgetUi.number(stock.optDouble("C"), 2));

        double change = stock.optDouble("CZG", 0);
        row.setTextViewText(
            R.id.widget_pill, stock.isNull("CZG") ? "-" : WidgetUi.signed(change) + "%");
        row.setTextColor(R.id.widget_pill, theme.changeColor(change));
        row.setInt(R.id.widget_pill_background, "setColorFilter", theme.changeBackground(change));

        String name = stock.optString("Name").trim();
        row.setViewVisibility(R.id.widget_avatar, hasAvatar ? View.VISIBLE : View.GONE);
        row.setTextViewText(R.id.widget_avatar_text, name.isEmpty() ? "" : name.substring(0, 1));
        row.setTextColor(R.id.widget_avatar_text, theme.avatarText);
        row.setInt(R.id.widget_avatar_background, "setColorFilter", theme.avatarBackground);

        row.setInt(R.id.widget_tile_background, "setColorFilter", theme.cardBackground);
        WidgetSize.setTextSize(row, R.id.widget_row_name, 13 * textScale);
        WidgetSize.setTextSize(row, R.id.widget_row_detail, 11 * textScale);
        WidgetSize.setTextSize(row, R.id.widget_row_value, 13 * textScale);
        WidgetSize.setTextSize(row, R.id.widget_pill, 11 * textScale);
        row.setTextColor(R.id.widget_row_name, theme.textPrimary);
        row.setTextColor(R.id.widget_row_detail, theme.textSecondary);
        row.setTextColor(R.id.widget_row_value, theme.textPrimary);
        row.setContentDescription(R.id.widget_row, description(context, stock, tab, type));

        // The all time high/low API names the slug differently.
        String slug = stock.optString("Slug", stock.optString("SecuritySlug"));
        row.setOnClickPendingIntent(R.id.widget_row, openApp(context,
            "/share/" + Uri.encode(slug) + "/" + stock.optLong("SecurityID") + "?section=prices",
            WidgetAnalytics.TARGET_ROW, tab));
        return row;
    }

    /** A stock as one sentence for screen readers, with words instead of signs and colours. */
    private static String description(
        Context context, JSONObject stock, TrendingTab tab, int type) {
        List<String> parts = new ArrayList<>();
        parts.add(stock.optString("Name"));
        if (!stock.isNull("C")) {
            parts.add(context.getString(
                R.string.widget_price, WidgetUi.number(stock.optDouble("C"), 2)));
        }
        if (!stock.isNull("CZG")) {
            double percent = stock.optDouble("CZG");
            String percentText = context.getString(
                R.string.widget_percent, WidgetUi.number(Math.abs(percent), 2));
            String change = stock.isNull("CZ") ? percentText
                : WidgetUi.number(Math.abs(stock.optDouble("CZ")), 2) + ", " + percentText;
            parts.add(context.getString(
                percent < 0 ? R.string.widget_down : R.string.widget_up, change));
        }
        parts.add(detail(context, stock, tab, type));
        return TextUtils.join(", ", parts);
    }

    private static PendingIntent openApp(
        Context context, String route, String target, TrendingTab tab) {
        return WidgetUi.openApp(
            context, route, WidgetAnalytics.TRENDING_STOCKS, target, tab.section);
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
        return WidgetUi.widgetIds(context, TrendingStocksWidgetProvider.class);
    }
}
