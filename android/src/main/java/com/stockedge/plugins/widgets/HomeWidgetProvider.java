package com.stockedge.plugins.widgets;

import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.RemoteViews;

import java.util.Collections;
import java.util.Set;

/**
 * What all home screen widgets have in common: when they are drawn, updated and reported to
 * analytics. The widgets themselves are in src/widgets, one folder for each, so that the build can
 * leave out those that the app does not use. Nothing in src/main may refer to one of them.
 */
public abstract class HomeWidgetProvider extends AppWidgetProvider {

    /** Name in the configuration of the app and in analytics. Also the name of the folder. */
    final String name;
    private final int tapJobId;
    // Not the same id, so that an automatic update and a tap do not replace each other.
    private final int automaticJobId;

    HomeWidgetProvider(String name, int tapJobId, int automaticJobId) {
        this.name = name;
        this.tapJobId = tapJobId;
        this.automaticJobId = automaticJobId;
    }

    /** Everything that the widgets on the home screen show now. */
    abstract Set<String> requiredUrls(Context context);

    /** @param lastTry time of the last download of this URL, 0 when there was none */
    abstract long nextUpdate(Context context, String url, long lastTry, long now);

    abstract RemoteViews views(
        Context context, int widgetId, WidgetSize size, Set<String> failedUrls);

    @Override
    public void onReceive(Context context, Intent intent) {
        if (WidgetUi.ACTION_REFRESH.equals(intent.getAction())) {
            WidgetAnalytics.record(context, WidgetAnalytics.REFRESHED, name, null, null);
            downloadNow(context);
        } else {
            super.onReceive(context, intent);
        }
    }

    @Override
    public void onUpdate(Context context, AppWidgetManager manager, int[] widgetIds) {
        WidgetAnalytics.recordAdded(context, name, widgetIds);
        updateAll(context);
    }

    /** The widget was resized, so something else may fit. */
    @Override
    public void onAppWidgetOptionsChanged(
        Context context, AppWidgetManager manager, int widgetId, Bundle options) {
        render(context, widgetId, Collections.emptySet());
    }

    @Override
    public void onDeleted(Context context, int[] widgetIds) {
        WidgetAnalytics.recordRemoved(context, name, widgetIds);
    }

    /** The last widget was removed. */
    @Override
    public void onDisabled(Context context) {
        WidgetRefreshJobService.cancel(context, automaticJobId);
    }

    final int[] widgetIds(Context context) {
        return WidgetUi.widgetIds(context, getClass());
    }

    final boolean isInstalled(Context context) {
        return widgetIds(context).length > 0;
    }

    final boolean hasJob(int jobId) {
        return jobId == tapJobId || jobId == automaticJobId;
    }

    /** For a tap. */
    final void downloadNow(Context context) {
        WidgetRefreshJobService.scheduleNow(context, tapJobId);
    }

    /** Draws the last known data, and downloads the latest when it is time for that. */
    final void updateAll(Context context) {
        if (isInstalled(context)) {
            renderAll(context, Collections.emptySet());
            scheduleNext(context, Collections.emptySet());
        }
    }

    /** Android drops the planned updates when the user force stops the app. */
    final void restartUpdates(Context context) {
        if (!WidgetRefreshJobService.isScheduled(context, automaticJobId)) {
            scheduleNext(context, Collections.emptySet());
        }
    }

    /** @param triedUrls what was downloaded just now, also when that failed */
    final void scheduleNext(Context context, Set<String> triedUrls) {
        long now = System.currentTimeMillis();
        long next = Long.MAX_VALUE;
        for (String url : requiredUrls(context)) {
            boolean tried = triedUrls.contains(url);
            long lastTry = tried ? now : WidgetStore.getResponseTime(context, url);
            next = Math.min(next, tried && WidgetStore.getResponse(context, url) == null
                ? UpdateSchedule.retryWithoutData(now)
                : nextUpdate(context, url, lastTry, now));
        }
        if (next != Long.MAX_VALUE) {
            WidgetRefreshJobService.scheduleAt(context, automaticJobId, next);
        }
    }

    final void renderAll(Context context, Set<String> failedUrls) {
        for (int widgetId : widgetIds(context)) {
            render(context, widgetId, failedUrls);
        }
    }

    final void render(Context context, int widgetId, Set<String> failedUrls) {
        AppWidgetManager.getInstance(context).updateAppWidget(widgetId, WidgetSize.render(
            context, widgetId, size -> views(context, widgetId, size, failedUrls)));
    }
}
