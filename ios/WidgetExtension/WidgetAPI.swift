import Foundation
import WidgetKit

/// What a widget has to show: the latest response, or the last known one when the download failed.
struct WidgetContent {
    var isConfigured = true
    var body: Data?
    var time: Date?
    var failed = false
}

enum WidgetAPI {

    /// The language from the app, ready for use in a URL.
    static var lang: String {
        WidgetStore.lang.addingPercentEncoding(withAllowedCharacters: .alphanumerics) ?? "en"
    }

    static func cached(_ path: String) -> WidgetContent {
        guard let apiBasePath = WidgetStore.apiBasePath else {
            return WidgetContent(isConfigured: false)
        }
        let response = WidgetStore.response(for: apiBasePath + path)
        return WidgetContent(body: response?.body, time: response?.time)
    }

    /// Content for the widget gallery: sample data when there is no real data yet.
    static func preview(_ path: String, sample: String) -> WidgetContent {
        let content = cached(path)
        return content.body == nil ? WidgetContent(body: Data(sample.utf8), time: Date()) : content
    }

    static func load(_ path: String, completion: @escaping (WidgetContent) -> Void) {
        guard let apiBasePath = WidgetStore.apiBasePath, let url = URL(string: apiBasePath + path) else {
            completion(WidgetContent(isConfigured: false))
            return
        }
        let request = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData, timeoutInterval: 15)
        URLSession.shared.dataTask(with: request) { data, response, _ in
            if let data = data, (response as? HTTPURLResponse)?.statusCode == 200 {
                WidgetStore.setResponse(data, for: url.absoluteString)
                completion(WidgetContent(body: data, time: Date()))
            } else {
                var content = WidgetAPI.cached(path)
                content.failed = true
                completion(content)
            }
        }.resume()
    }
}
