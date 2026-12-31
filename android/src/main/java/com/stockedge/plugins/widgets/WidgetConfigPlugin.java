package com.stockedge.plugins.widgets;

import android.content.Intent;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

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
        for (HomeWidgetProvider widget : EnabledWidgets.ALL) {
            if (widget.isInstalled(getContext())) {
                installed.put(widget.name);
            }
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
        boolean isNew = WidgetStore.setConfig(
            getContext(), apiBasePath, call.getString("lang"), call.getString("theme"), colors);
        for (HomeWidgetProvider widget : EnabledWidgets.ALL) {
            // The app calls this on every start, so mostly the widgets already use this config.
            if (isNew) {
                widget.updateAll(getContext());
            } else {
                widget.restartUpdates(getContext());
            }
        }
        call.resolve();
    }
}
