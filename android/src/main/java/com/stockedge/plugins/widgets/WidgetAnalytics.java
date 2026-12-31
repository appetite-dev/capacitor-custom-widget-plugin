package com.stockedge.plugins.widgets;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashSet;
import java.util.Set;

/**
 * Records what users do with the widgets. The widgets work while the app is closed, so the events
 * are kept here until the app collects them and sends them to its own analytics.
 */
final class WidgetAnalytics {

    static final String FII_DII = "fii_dii";
    static final String TRENDING_STOCKS = "trending_stocks";

    static final String ADDED = "widget_added";
    static final String REMOVED = "widget_removed";
    static final String TAB_CHANGED = "widget_tab_changed";
    static final String TYPE_CHANGED = "widget_type_changed";
    static final String REFRESHED = "widget_refreshed";
    private static final String APP_OPENED = "widget_app_opened";

    static final String TARGET_HEADER = "header";
    static final String TARGET_ROW = "row";
    static final String TARGET_MESSAGE = "message";

    private static final String PREFS = "stockedge_widget_analytics";
    private static final String KEY_EVENTS = "events";
    private static final String KEY_KNOWN_PREFIX = "known_";
    private static final int MAX_EVENTS = 200; // for users who do not open the app for long

    private static final String EXTRA_PREFIX = "com.stockedge.plugins.widgets.";
    private static final String EXTRA_WIDGET = EXTRA_PREFIX + "WIDGET";
    private static final String EXTRA_TARGET = EXTRA_PREFIX + "TARGET";
    private static final String EXTRA_TAB = EXTRA_PREFIX + "TAB";

    private WidgetAnalytics() {}

    /** Tab and type are null where they do not apply. */
    static void record(Context context, String name, String widget, String tab, String type) {
        record(context, name, widget, tab, type, null);
    }

    private static synchronized void record(
        Context context, String name, String widget, String tab, String type, String target) {
        try {
            JSONArray events = read(context);
            events.put(new JSONObject()
                .put("name", name)
                .put("time", System.currentTimeMillis())
                .put("params", new JSONObject()
                    .put("widget", widget)
                    .put("lang", WidgetStore.getLang(context))
                    .putOpt("tab", tab)
                    .putOpt("type", type)
                    .putOpt("target", target)));
            while (events.length() > MAX_EVENTS) {
                events.remove(0);
            }
            prefs(context).edit().putString(KEY_EVENTS, events.toString()).apply();
        } catch (JSONException e) {
            // Only numbers that JSON cannot hold cause this, and there are none.
        }
    }

    /** Returns the recorded events, oldest first, and forgets them. */
    static synchronized JSONArray takeEvents(Context context) {
        JSONArray events = read(context);
        if (events.length() > 0) {
            prefs(context).edit().remove(KEY_EVENTS).apply();
        }
        return events;
    }

    private static JSONArray read(Context context) {
        try {
            return new JSONArray(prefs(context).getString(KEY_EVENTS, "[]"));
        } catch (JSONException e) {
            return new JSONArray();
        }
    }

    /** Android has no event for one added widget, only updates, so remember which ones are known. */
    static synchronized void recordAdded(Context context, String widget, int[] widgetIds) {
        Set<String> known = known(context, widget);
        boolean changed = false;
        for (int widgetId : widgetIds) {
            if (known.add(String.valueOf(widgetId))) {
                changed = true;
                record(context, ADDED, widget, null, null);
            }
        }
        if (changed) {
            prefs(context).edit().putStringSet(KEY_KNOWN_PREFIX + widget, known).apply();
        }
    }

    static synchronized void recordRemoved(Context context, String widget, int[] widgetIds) {
        Set<String> known = known(context, widget);
        for (int widgetId : widgetIds) {
            known.remove(String.valueOf(widgetId));
            record(context, REMOVED, widget, null, null);
        }
        prefs(context).edit().putStringSet(KEY_KNOWN_PREFIX + widget, known).apply();
    }

    /** Marks an intent that opens the app, so that recordAppOpened knows where it came from. */
    static void markAppOpen(Intent intent, String widget, String target, String tab) {
        intent.putExtra(EXTRA_WIDGET, widget)
            .putExtra(EXTRA_TARGET, target)
            .putExtra(EXTRA_TAB, tab);
    }

    /** Records an app open when the intent came from a widget, once per tap. */
    static void recordAppOpened(Context context, Intent intent) {
        if (intent == null || !intent.hasExtra(EXTRA_WIDGET)) {
            return;
        }
        String widget = intent.getStringExtra(EXTRA_WIDGET);
        String target = intent.getStringExtra(EXTRA_TARGET);
        String tab = intent.getStringExtra(EXTRA_TAB);
        intent.removeExtra(EXTRA_WIDGET);
        // Reopening the app from the recent apps list delivers the old intent again.
        if ((intent.getFlags() & Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY) == 0) {
            record(context, APP_OPENED, widget, tab, null, target);
        }
    }

    private static Set<String> known(Context context, String widget) {
        // Copied, because the returned set must not be modified.
        return new HashSet<>(prefs(context)
            .getStringSet(KEY_KNOWN_PREFIX + widget, new HashSet<>()));
    }

    private static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }
}
