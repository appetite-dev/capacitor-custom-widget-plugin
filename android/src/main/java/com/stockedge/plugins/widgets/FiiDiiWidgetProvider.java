package com.stockedge.plugins.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Collections;
import java.util.Locale;
import java.util.Set;

/** Home screen widget with the latest FII/DII activity. */
public class FiiDiiWidgetProvider extends AppWidgetProvider {

    private static final int MARKET_SEGMENT_CASH = 1;
    private static final int COLUMNS = 2;
    private static final int OTHER_HEIGHT = 62; // of all but the tiles, in dp
    private static final int ROW_HEIGHT = 52; // the least a row of tiles needs, in dp
    private static final int LARGE_ROW_HEIGHT = 82;
    private static final int TILE_MARGIN_WIDTH = 34; // of a tile that is not for text, in dp
    private static final int PILL_WIDTH = 74; // of Net Buy or Net Sell with some space before it, in dp

    @Override
    public void onReceive(Context context, Intent intent) {
        if (WidgetUi.ACTION_REFRESH.equals(intent.getAction())) {
            WidgetAnalytics.record(
                context, WidgetAnalytics.REFRESHED, WidgetAnalytics.FII_DII, null, null);
            WidgetRefreshJobService.scheduleNow(context, WidgetRefreshJobService.JOB_FII_DII);
        } else {
            super.onReceive(context, intent);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        WidgetAnalytics.recordAdded(context, WidgetAnalytics.FII_DII, widgetIds);
        updateAll(context);
    }

    /** The widget was resized, so another number of rows may fit. */
    @Override
    public void onAppWidgetOptionsChanged(
        Context context, AppWidgetManager manager, int widgetId, Bundle options) {
        render(context, widgetId, Collections.emptySet());
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        WidgetAnalytics.recordRemoved(context, WidgetAnalytics.FII_DII, widgetIds);
    }

    /** The last widget was removed. */
    @Override
    public void onDisabled(Context context) {
        WidgetRefreshJobService.cancel(context, WidgetRefreshJobService.JOB_FII_DII_AUTOMATIC);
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
        for (String url : requiredUrls(context)) {
            long now = System.currentTimeMillis();
            boolean tried = triedUrls.contains(url);
            long lastTry = tried ? now : WidgetStore.getResponseTime(context, url);
            WidgetRefreshJobService.scheduleAt(context, WidgetRefreshJobService.JOB_FII_DII_AUTOMATIC,
                tried && WidgetStore.getResponse(context, url) == null
                    ? UpdateSchedule.retryWithoutData(now)
                    : UpdateSchedule.nextFiiDiiUpdate(figuresDate(context, url), lastTry, now));
        }
    }

    private static LocalDate figuresDate(Context context, String url) {
        try {
            String body = WidgetStore.getResponse(context, url);
            return body == null ? null
                : LocalDateTime.parse(new JSONObject(body).optString("Date")).toLocalDate();
        } catch (JSONException | DateTimeParseException e) {
            return null;
        }
    }

    static Set<String> requiredUrls(Context context) {
        String apiBasePath = WidgetStore.getApiBasePath(context);
        return apiBasePath == null || widgetIds(context).length == 0
            ? Collections.emptySet()
            : Collections.singleton(url(apiBasePath, WidgetStore.getLang(context)));
    }

    static void renderAll(Context context, Set<String> failedUrls) {
        for (int widgetId : widgetIds(context)) {
            render(context, widgetId, failedUrls);
        }
    }

    private static void render(Context context, int widgetId, Set<String> failedUrls) {
        AppWidgetManager.getInstance(context).updateAppWidget(widgetId,
            WidgetSize.render(context, widgetId, size -> views(context, size, failedUrls)));
    }

    private static RemoteViews views(Context context, WidgetSize size, Set<String> failedUrls) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_fii_dii);
        WidgetTheme theme = WidgetStore.getTheme(context);
        theme.applyTo(context, views);
        views.removeAllViews(R.id.widget_rows);
        views.setTextViewText(R.id.widget_status, "");
        views.setViewVisibility(R.id.widget_message, View.VISIBLE);
        views.setOnClickPendingIntent(R.id.widget_header, openApp(
            context, "/fii-activity?section=daywise", WidgetAnalytics.TARGET_HEADER));

        String apiBasePath = WidgetStore.getApiBasePath(context);
        if (apiBasePath == null) {
            views.setViewVisibility(R.id.widget_refresh, View.GONE);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_open_app));
            views.setOnClickPendingIntent(R.id.widget_message, openApp(
                context, "/app/markets", WidgetAnalytics.TARGET_MESSAGE));
            return views;
        }

        views.setViewVisibility(R.id.widget_refresh, View.VISIBLE);
        views.setContentDescription(R.id.widget_refresh, context.getString(
            R.string.widget_refresh_named, context.getString(R.string.widget_fii_dii_title)));
        views.setOnClickPendingIntent(R.id.widget_refresh, WidgetUi.broadcast(
            context, FiiDiiWidgetProvider.class, WidgetUi.ACTION_REFRESH, "fii-dii/refresh"));

        String url = url(apiBasePath, WidgetStore.getLang(context));
        boolean failed = failedUrls.contains(url);
        String body = WidgetStore.getResponse(context, url);
        if (body == null) {
            views.setTextViewText(R.id.widget_message, context.getString(
                failed ? R.string.widget_load_failed : R.string.widget_loading));
            return views;
        }

        try {
            JSONObject data = new JSONObject(body);
            JSONArray items = data.getJSONArray("FIIDIIData");
            addTiles(context, views, items, size, theme);
            String date = WidgetUi.apiDate(data.optString("Date"));
            views.setTextViewText(R.id.widget_status, context.getString(
                failed ? R.string.widget_update_failed : R.string.widget_fii_dii_status, date));
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_fii_dii_empty));
            views.setViewVisibility(
                R.id.widget_message, items.length() == 0 ? View.VISIBLE : View.GONE);
        } catch (JSONException e) {
            views.removeAllViews(R.id.widget_rows);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_load_failed));
        }
        return views;
    }

    /** A grid with the cash market in large tiles, when there is room for them, and the rest below. */
    private static void addTiles(Context context, RemoteViews views, JSONArray items,
        WidgetSize size, WidgetTheme theme) throws JSONException {
        int rows = (items.length() + COLUMNS - 1) / COLUMNS;
        int visibleRows = size.visibleRows(rows, OTHER_HEIGHT, ROW_HEIGHT);
        for (int i = 0; i < Math.min(rows, visibleRows); i++) {
            boolean isLarge = i == 0 && isCashMarket(items.getJSONObject(0))
                && size.hasRoomFor(LARGE_ROW_HEIGHT + (visibleRows - 1) * ROW_HEIGHT, OTHER_HEIGHT);
            RemoteViews row = new RemoteViews(context.getPackageName(),
                isLarge ? R.layout.widget_tile_row_large : R.layout.widget_tile_row);
            for (int j = i * COLUMNS; j < Math.min((i + 1) * COLUMNS, items.length()); j++) {
                row.addView(R.id.widget_tile_row,
                    tile(context, items.getJSONObject(j), isLarge, size, theme));
            }
            views.addView(R.id.widget_rows, row);
        }
    }

    private static RemoteViews tile(
        Context context, JSONObject item, boolean isLarge, WidgetSize size, WidgetTheme theme) {
        RemoteViews tile = new RemoteViews(context.getPackageName(),
            isLarge ? R.layout.widget_tile_large : R.layout.widget_tile);
        double value = item.optDouble("Value", 0);
        String name = item.optString("Name");
        String valueText = WidgetUi.signed(value);
        tile.setInt(R.id.widget_tile_background, "setColorFilter", theme.changeBackground(value));
        tile.setTextColor(R.id.widget_row_name, theme.textPrimary);
        tile.setTextViewText(R.id.widget_row_value, valueText);
        tile.setTextColor(R.id.widget_row_value, theme.changeColor(value));
        WidgetSize.setTextSize(tile, R.id.widget_row_value,
            size.fitText(valueText, isLarge ? 22 : 17, TILE_MARGIN_WIDTH, COLUMNS));

        if (isLarge) {
            // "FII Cash Market (Provisional)" becomes a title and a line below it.
            String[] parts = name.split(" ", 2);
            tile.setTextViewText(R.id.widget_row_group, parts[0]);
            tile.setTextColor(R.id.widget_row_group, theme.textPrimary);
            WidgetSize.setTextSize(tile, R.id.widget_row_group, Math.max(
                10, size.fitText(parts[0], 15, TILE_MARGIN_WIDTH + PILL_WIDTH, COLUMNS)));
            name = parts.length > 1 ? parts[1] : "";
            tile.setTextViewText(R.id.widget_pill, value == 0 ? "" : context.getString(
                value > 0 ? R.string.widget_buy : R.string.widget_sell));
            tile.setTextColor(R.id.widget_pill, theme.background);
            tile.setInt(R.id.widget_pill_background, "setColorFilter",
                value == 0 ? theme.cardBackground : theme.changeColor(value));
        }
        tile.setTextViewText(R.id.widget_row_name, name);
        WidgetSize.setTextSize(tile, R.id.widget_row_name, Math.max(
            10, size.fitText(name, isLarge ? 11.5f : 12.5f, TILE_MARGIN_WIDTH, COLUMNS)));

        tile.setContentDescription(R.id.widget_row, context.getString(
            value < 0 ? R.string.widget_net_sell : R.string.widget_net_buy,
            item.optString("Name"), WidgetUi.number(Math.abs(value), 2)));
        tile.setOnClickPendingIntent(R.id.widget_row, openApp(
            context, route(item), WidgetAnalytics.TARGET_ROW));
        return tile;
    }

    private static boolean isCashMarket(JSONObject item) {
        return item.optInt("MarketSegmentType") == MARKET_SEGMENT_CASH;
    }

    private static PendingIntent openApp(Context context, String route, String target) {
        return WidgetUi.openApp(context, route, WidgetAnalytics.FII_DII, target, null);
    }

    /** Same destination as the row has in the FII/DII card of the markets dashboard. */
    private static String route(JSONObject item) {
        Uri.Builder route = new Uri.Builder().path("/fii-activity");
        if (isCashMarket(item)) {
            route.appendQueryParameter("section", "cm-provisional")
                .appendQueryParameter("fii-dii-type", lowerCase(item, "FiiDiiType"))
                .appendQueryParameter("time-span", lowerCase(item, "TimeSpan"));
        } else {
            route.appendQueryParameter("section", "derivatives")
                .appendQueryParameter("underlying-type", lowerCase(item, "UnderlyingTypeCode"))
                .appendQueryParameter("instrument-type", lowerCase(item, "InstrumentTypeCode"));
        }
        return route.build().toString();
    }

    private static String lowerCase(JSONObject item, String key) {
        return item.optString(key).toLowerCase(Locale.US);
    }

    private static String url(String apiBasePath, String lang) {
        return apiBasePath + "/Api/DailyDashboardApi/GetDailyFIIDIIActivities?lang="
            + Uri.encode(lang);
    }

    private static int[] widgetIds(Context context) {
        return WidgetUi.widgetIds(context, FiiDiiWidgetProvider.class);
    }
}
