import Capacitor
import Foundation
import WidgetKit

/// Receives the widget configuration from the TS code. Also hands it what users did with the widgets.
@objc(WidgetConfigPlugin)
public class WidgetConfigPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "WidgetConfigPlugin"
    public let jsName = "WidgetConfig"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "setConfig", returnType: CAPPluginReturnPromise),
        CAPPluginMethod(name: "getAnalytics", returnType: CAPPluginReturnPromise)
    ]

    @objc func setConfig(_ call: CAPPluginCall) {
        guard let apiBasePath = call.getString("apiBasePath"), apiBasePath.hasPrefix("https://") else {
            call.reject("apiBasePath must be an https URL")
            return
        }
        // The app calls this on every start, so do nothing when the widgets already use this config.
        if WidgetStore.setConfig(
            apiBasePath: apiBasePath, lang: call.getString("lang"), themeCode: call.getString("theme")) {
            WidgetCenter.shared.reloadAllTimelines()
        }
        call.resolve()
    }

    @objc func getAnalytics(_ call: CAPPluginCall) {
        WidgetCenter.shared.getCurrentConfigurations { result in
            guard case .success(let widgets) = result else {
                call.reject("Could not read the installed widgets")
                return
            }
            let kinds = Set(widgets.map { $0.kind })
            let installed = [("FiiDiiWidget", "fii_dii"), ("TrendingStocksWidget", "trending_stocks")]
                .filter { kinds.contains($0.0) }
                .map { $0.1 }
            WidgetStore.recordInstalled(installed)
            call.resolve(["events": WidgetStore.takeEvents(), "installed": installed])
        }
    }
}
