package com.stockedge.plugins.widgets;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.res.Resources;
import android.graphics.Paint;
import android.graphics.Typeface;

/**
 * Decides which tabs are on screen. Widgets cannot scroll sideways, so when the names do not fit on
 * one line only the tabs around the selected one are shown, with arrows to the others.
 */
final class TabStrip {

    /** Index of the first and the last tab on screen. */
    final int first;
    final int last;

    private TabStrip(int first, int last) {
        this.first = first;
        this.last = last;
    }

    boolean contains(int index) {
        return index >= first && index <= last;
    }

    static TabStrip around(Context context, int widgetId, TrendingTab selected) {
        Resources resources = context.getResources();
        Paint paint = new Paint();
        paint.setTypeface(Typeface.DEFAULT_BOLD); // like the selected tab, the widest it can get
        paint.setTextSize(resources.getDimension(R.dimen.widget_tab_text));

        TrendingTab[] tabs = TrendingTab.values();
        float[] widths = new float[tabs.length];
        for (int i = 0; i < tabs.length; i++) {
            widths[i] = paint.measureText(context.getString(tabs[i].nameId))
                + 2 * resources.getDimension(R.dimen.widget_tab_padding) + 1;
        }
        float arrow = resources.getDimension(R.dimen.widget_tab_arrow);
        int widthDp = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
        float available = widthDp * resources.getDisplayMetrics().density
            - 2 * resources.getDimension(R.dimen.widget_padding);

        if (width(widths, arrow, 0, tabs.length - 1) <= available) {
            return new TabStrip(0, tabs.length - 1);
        }
        int first = selected.ordinal();
        int last = first;
        while (last + 1 < tabs.length && width(widths, arrow, first, last + 1) <= available) {
            last++;
        }
        while (first > 0 && width(widths, arrow, first - 1, last) <= available) {
            first--;
        }
        return new TabStrip(first, last);
    }

    /** Width of the tabs from first to last, with an arrow on each side that has more tabs. */
    private static float width(float[] widths, float arrow, int first, int last) {
        float width = (first > 0 ? arrow : 0) + (last < widths.length - 1 ? arrow : 0);
        for (int i = first; i <= last; i++) {
            width += widths[i];
        }
        return width;
    }
}
