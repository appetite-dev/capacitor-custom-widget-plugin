package com.stockedge.plugins.widgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.icu.text.NumberFormat;
import android.net.Uri;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Formatting and click helpers shared by the widgets. */
final class WidgetUi {

    static final String ACTION_REFRESH = "com.stockedge.plugins.widgets.REFRESH";

    private static final Locale INDIA = Locale.forLanguageTag("en-IN");
    private static final int PENDING_INTENT_FLAGS =
        PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;

    private WidgetUi() {}

    /** Widgets of a provider on the home screen. None on phones without a widget service. */
    static int[] widgetIds(Context context, Class<?> provider) {
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        return manager == null
            ? new int[0]
            : manager.getAppWidgetIds(new ComponentName(context, provider));
    }

    static String number(double value, int decimals) {
        NumberFormat format = NumberFormat.getNumberInstance(INDIA);
        format.setMinimumFractionDigits(decimals);
        format.setMaximumFractionDigits(decimals);
        return format.format(value);
    }

    static String signed(double value) {
        return (value > 0 ? "+" : "") + number(value, 2);
    }

    /** Formats an API date such as 2026-12-29T00:00:00. */
    static String apiDate(String value) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(value);
            return new SimpleDateFormat("EEE, d MMM yyyy", INDIA).format(date);
        } catch (ParseException e) {
            return "";
        }
    }

    static String time(long millis) {
        return new SimpleDateFormat("d MMM, h:mm a", INDIA).format(new Date(millis));
    }

    /** Shown until the app has sent its configuration. */
    static String openAppText(Context context) {
        CharSequence appName = context.getApplicationInfo().loadLabel(context.getPackageManager());
        return context.getString(R.string.widget_open_app, appName);
    }

    /**
     * Opens a route of the app, through its launcher activity so that no start-up check is skipped.
     * Widget, target and tab are for analytics. Tab is null where it does not apply.
     */
    static PendingIntent openApp(
        Context context, String route, String widget, String target, String tab) {
        Intent launcher = context.getPackageManager()
            .getLaunchIntentForPackage(context.getPackageName());
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("stockedge:" + route))
            .setComponent(launcher == null ? null : launcher.getComponent())
            .setPackage(context.getPackageName())
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        WidgetAnalytics.markAppOpen(intent, widget, target, tab);
        // Extras do not make pending intents distinct, so the request code has to.
        int requestCode = (widget + "/" + target + "/" + tab).hashCode();
        return PendingIntent.getActivity(context, requestCode, intent, PENDING_INTENT_FLAGS);
    }

    /** Sends an action to a widget provider. The path keeps the pending intents distinct. */
    static PendingIntent broadcast(Context context, Class<?> provider, String action, String path) {
        Intent intent = new Intent(context, provider)
            .setAction(action)
            .setData(Uri.parse("stockedge-widget:/" + path));
        return PendingIntent.getBroadcast(context, 0, intent, PENDING_INTENT_FLAGS);
    }
}
