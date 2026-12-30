package com.stockedge.plugins.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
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

    @Override
    public void onReceive(Context context, Intent intent) {
        if (WidgetUi.ACTION_REFRESH.equals(intent.getAction())) {
            WidgetRefreshJobService.schedule(context, WidgetRefreshJobService.JOB_FII_DII, true);
        } else {
            super.onReceive(context, intent);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        updateAll(context);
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
        int[] ids = widgetIds(context);
        if (ids.length > 0) {
            AppWidgetManager.getInstance(context).updateAppWidget(ids, render(context, failedUrls));
        }
    }

    private static RemoteViews render(Context context, Set<String> failedUrls) {
        RemoteViews views = new RemoteViews(context.getPackageName(), R.layout.widget_fii_dii);
        WidgetTheme theme = WidgetStore.getTheme(context);
        theme.applyTo(views);
        views.setTextColor(R.id.widget_unit, theme.textSecondary);
        views.removeAllViews(R.id.widget_rows);
        views.setTextViewText(R.id.widget_status, "");
        views.setViewVisibility(R.id.widget_message, View.VISIBLE);
        views.setOnClickPendingIntent(
            R.id.widget_header, WidgetUi.openApp(context, "/fii-activity?section=daywise"));

        String apiBasePath = WidgetStore.getApiBasePath(context);
        if (apiBasePath == null) {
            views.setViewVisibility(R.id.widget_refresh, View.GONE);
            views.setTextViewText(R.id.widget_message, context.getString(R.string.widget_open_app));
            views.setOnClickPendingIntent(R.id.widget_message, WidgetUi.openApp(context, "/app/markets"));
            return views;
        }

        views.setViewVisibility(R.id.widget_refresh, View.VISIBLE);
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
            for (int i = 0; i < items.length(); i++) {
                views.addView(R.id.widget_rows, row(context, items.getJSONObject(i), theme));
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

    private static RemoteViews row(Context context, JSONObject item, WidgetTheme theme) {
        RemoteViews row = new RemoteViews(context.getPackageName(), R.layout.widget_fii_dii_row);
        double value = item.optDouble("Value", 0);
        row.setTextViewText(R.id.widget_row_name, item.optString("Name"));
        row.setTextViewText(R.id.widget_row_value, WidgetUi.signed(value));
        row.setTextColor(R.id.widget_row_name, theme.textPrimary);
        row.setTextColor(R.id.widget_row_value, theme.changeColor(value));
        row.setOnClickPendingIntent(R.id.widget_row, WidgetUi.openApp(context, route(item)));
        return row;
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
