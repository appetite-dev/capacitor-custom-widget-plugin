package com.stockedge.plugins.widgets;

import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

/**
 * Receives the widget configuration from the TS code.
 * This is the only class of the widget package that depends on Capacitor.
 */
@CapacitorPlugin(name = "WidgetConfig")
public class WidgetConfigPlugin extends Plugin {

    @PluginMethod
    public void setConfig(PluginCall call) {
        String apiBasePath = call.getString("apiBasePath");
        if (apiBasePath == null || !apiBasePath.startsWith("https://")) {
            call.reject("apiBasePath must be an https URL");
            return;
        }
        WidgetTheme theme = WidgetTheme.fromCode(call.getString("theme"));
        // The app calls this on every start, so do nothing when the widgets already use this config.
        if (!apiBasePath.equals(WidgetStore.getApiBasePath(getContext()))
            || theme != WidgetStore.getTheme(getContext())) {
            WidgetStore.setApiBasePath(getContext(), apiBasePath);
            WidgetStore.setTheme(getContext(), call.getString("theme"));
            FiiDiiWidgetProvider.updateAll(getContext());
            TrendingStocksWidgetProvider.updateAll(getContext());
        }
        call.resolve();
    }
}
