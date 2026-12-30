package com.stockedge.plugins.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;

/** Home screen widget with the latest FII/DII activity. */
public class FiiDiiWidgetProvider extends AppWidgetProvider {

    private static final int MARKET_SEGMENT_CASH = 1;
    private static final int OTHER_HEIGHT = 78; // of all but the rows, in dp
    private static final int ROW_HEIGHT = 24; // the least a row needs, in dp

    @Override
    public void onReceive(Context context, Intent intent) {
        if (WidgetUi.ACTION_REFRESH.equals(intent.getAction())) {
            WidgetAnalytics.record(
                context, WidgetAnalytics.REFRESHED, WidgetAnalytics.FII_DII, null, null);
            WidgetRefreshJobService.schedule(context, WidgetRefreshJobService.JOB_FII_DII, true);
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

    static boolean isInstalled(Context context) {
        return widgetIds(context).length > 0;
    }

    /** Draws the last known data, then downloads the latest. */
    static void updateAll(Context context) {
        if (widgetIds(context).length == 0) {
            return;
        }
        renderAll(context, Collections.emptySet());
        if (WidgetStore.getApiBasePath(context) != null) {
            WidgetRefreshJobService.schedule(context, WidgetRefreshJobService.JOB_FII_DII, false);
        }
    }

    static Set<String> requiredUrls(Context context) {
        String apiBasePath = WidgetStore.getApiBasePath(context);
        return apiBasePath == null || widgetIds(context).length == 0
            ? Collections.emptySet()
            : Collections.singleton(url(apiBasePath));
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
        theme.applyTo(views);
        views.setTextColor(R.id.widget_unit, theme.textSecondary);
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

        String url = url(apiBasePath);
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
            int count = size.visibleRows(items.length(), OTHER_HEIGHT, ROW_HEIGHT);
            float textScale = size.textScale(count, OTHER_HEIGHT, ROW_HEIGHT);
            for (int i = 0; i < Math.min(count, items.length()); i++) {
                RemoteViews row = row(context, items.getJSONObject(i), textScale, theme);
                WidgetSize.addRow(context, views, row, i == 0, theme);
            }
            String date = WidgetUi.apiDate(data.optString("Date"));
            views.setTextViewText(R.id.widget_status,
                failed ? context.getString(R.string.widget_update_failed, date) : date);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_fii_dii_empty));
            views.setViewVisibility(
                R.id.widget_message, items.length() == 0 ? View.VISIBLE : View.GONE);
        } catch (JSONException e) {
            views.removeAllViews(R.id.widget_rows);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_load_failed));
        }
        return views;
    }

    private static RemoteViews row(
        Context context, JSONObject item, float textScale, WidgetTheme theme) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_fii_dii_row);
        double value = item.optDouble("Value", 0);
        row.setTextViewText(R.id.widget_row_name, item.optString("Name"));
        row.setTextViewText(R.id.widget_row_value, WidgetUi.signed(value));
        row.setContentDescription(R.id.widget_row, context.getString(
            value < 0 ? R.string.widget_net_sell : R.string.widget_net_buy,
            item.optString("Name"), WidgetUi.number(Math.abs(value), 2)));
        WidgetSize.setTextSize(row, R.id.widget_row_name, 13 * textScale);
        WidgetSize.setTextSize(row, R.id.widget_row_value, 13 * textScale);
        row.setTextColor(R.id.widget_row_name, theme.textPrimary);
        row.setTextColor(R.id.widget_row_value, theme.changeColor(value));
        row.setOnClickPendingIntent(R.id.widget_row, openApp(
            context, route(item), WidgetAnalytics.TARGET_ROW));
        return row;
    }

    private static PendingIntent openApp(Context context, String route, String target) {
        return WidgetUi.openApp(context, route, WidgetAnalytics.FII_DII, target, null);
    }

    /** Same destination as the row has in the FII/DII card of the markets dashboard. */
    private static String route(JSONObject item) {
        Uri.Builder route = new Uri.Builder().path("/fii-activity");
        if (item.optInt("MarketSegmentType") == MARKET_SEGMENT_CASH) {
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

    private static String url(String apiBasePath) {
        return apiBasePath + "/Api/DailyDashboardApi/GetDailyFIIDIIActivities?lang=en";
    }

    private static int[] widgetIds(Context context) {
        return AppWidgetManager.getInstance(context)
            .getAppWidgetIds(new ComponentName(context, FiiDiiWidgetProvider.class));
    }
}
