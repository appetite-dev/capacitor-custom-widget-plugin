import Capacitor
import Foundation
import WidgetKit

/// Receives the widget configuration from the TS code.
@objc(WidgetConfigPlugin)
public class WidgetConfigPlugin: CAPPlugin, CAPBridgedPlugin {
    public let identifier = "WidgetConfigPlugin"
    public let jsName = "WidgetConfig"
    public let pluginMethods: [CAPPluginMethod] = [
        CAPPluginMethod(name: "setConfig", returnType: CAPPluginReturnPromise)
    ]

    @objc func setConfig(_ call: CAPPluginCall) {
        guard let apiBasePath = call.getString("apiBasePath"), apiBasePath.hasPrefix("https://") else {
            call.reject("apiBasePath must be an https URL")
            return
        }
        // The app calls this on every start, so do nothing when the widgets already use this config.
        if WidgetStore.setConfig(apiBasePath: apiBasePath, themeCode: call.getString("theme")) {
            WidgetCenter.shared.reloadAllTimelines()
        }
        call.resolve()
    }
}
