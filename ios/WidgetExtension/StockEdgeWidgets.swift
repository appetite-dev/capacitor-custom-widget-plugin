import SwiftUI
import WidgetKit

// scripts/add_widget_extension.rb defines a condition for each widget that the app has.
@main
struct StockEdgeWidgets: WidgetBundle {
    var body: some Widget {
        #if WIDGET_FII_DII
        FiiDiiWidget()
        #endif
        #if WIDGET_TRENDING_STOCKS
        TrendingStocksWidget()
        #endif
    }
}
