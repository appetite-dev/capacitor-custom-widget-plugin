import Capacitor
import Foundation
import UIKit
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
        var colors: [String: String] = [:]
        for (name, value) in call.getObject("colors") ?? [:] where !(value is NSNull) {
            guard let text = value as? String, WidgetColor.rgb(text) != nil else {
                call.reject("colors.\(name) must be a color like #1B1B1B")
                return
            }
            colors[name] = text
        }
        // The app calls this on every start, so do nothing when the widgets already use this config.
        if WidgetStore.setConfig(
            apiBasePath: apiBasePath, lang: call.getString("lang"), themeCode: call.getString("theme"),
            colors: colors, appIcon: appIcon()) {
            WidgetCenter.shared.reloadAllTimelines()
        }
        call.resolve()
    }

    private func appIcon() -> Data? {
        let icons = Bundle.main.object(forInfoDictionaryKey: "CFBundleIcons") as? [String: Any]
        let primaryIcon = icons?["CFBundlePrimaryIcon"] as? [String: Any]
        let names = primaryIcon?["CFBundleIconFiles"] as? [String]
        return names?.last.flatMap { UIImage(named: $0) }?.pngData()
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
