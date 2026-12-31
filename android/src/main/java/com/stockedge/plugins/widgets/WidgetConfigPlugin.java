package com.stockedge.plugins.widgets;

import android.content.Intent;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.util.Collections;

/**
 * Receives the widget configuration from the TS code. Also hands it what users did with the widgets.
 * This is the only class of the widget package that depends on Capacitor.
 */
@CapacitorPlugin(name = "WidgetConfig")
public class WidgetConfigPlugin extends Plugin {

    /** The app was started, possibly by a tap on a widget. */
    @Override
    public void load() {
        WidgetAnalytics.recordAppOpened(getContext(), getActivity().getIntent());
    }

    /** The app was already running and is opened again. */
    @Override
    protected void handleOnNewIntent(Intent intent) {
        WidgetAnalytics.recordAppOpened(getContext(), intent);
    }

    @PluginMethod
    public void getAnalytics(PluginCall call) {
        JSArray installed = new JSArray();
        if (FiiDiiWidgetProvider.isInstalled(getContext())) {
            installed.put(WidgetAnalytics.FII_DII);
        }
        if (TrendingStocksWidgetProvider.isInstalled(getContext())) {
            installed.put(WidgetAnalytics.TRENDING_STOCKS);
        }
        call.resolve(new JSObject()
            .put("events", WidgetAnalytics.takeEvents(getContext()))
            .put("installed", installed));
    }

    @PluginMethod
    public void setConfig(PluginCall call) {
        String apiBasePath = call.getString("apiBasePath");
        if (apiBasePath == null || !apiBasePath.startsWith("https://")) {
            call.reject("apiBasePath must be an https URL");
            return;
        }
        JSObject colors = call.getObject("colors");
        String invalidColor = colors == null ? null : WidgetTheme.findInvalidColor(colors);
        if (invalidColor != null) {
            call.reject("colors." + invalidColor + " must be a color like #1B1B1B");
            return;
        }
        // The app calls this on every start, so do nothing when the widgets already use this config.
        if (WidgetStore.setConfig(
            getContext(), apiBasePath, call.getString("lang"), call.getString("theme"), colors)) {
            FiiDiiWidgetProvider.updateAll(getContext());
            TrendingStocksWidgetProvider.updateAll(getContext());
        } else {
            restartUpdates();
        }
        call.resolve();
    }

    /** Android drops the planned updates when the user force stops the app. */
    private void restartUpdates() {
        if (!WidgetRefreshJobService.isScheduled(
            getContext(), WidgetRefreshJobService.JOB_FII_DII_AUTOMATIC)) {
            FiiDiiWidgetProvider.scheduleNext(getContext(), Collections.emptySet());
        }
        if (!WidgetRefreshJobService.isScheduled(
            getContext(), WidgetRefreshJobService.JOB_TRENDING_STOCKS_AUTOMATIC)) {
            TrendingStocksWidgetProvider.scheduleNext(getContext(), Collections.emptySet());
        }
    }
}
