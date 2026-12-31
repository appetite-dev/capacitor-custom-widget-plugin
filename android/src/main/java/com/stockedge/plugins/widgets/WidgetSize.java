package com.stockedge.plugins.widgets;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Bundle;
import android.util.TypedValue;
import android.widget.RemoteViews;

import java.util.function.Function;

/** Size of a widget in dp. Makes the rows fill it, whatever size the user gives the widget. */
final class WidgetSize {

    private static final float MAX_TEXT_SCALE = 1.3f;
    private static final float WIDTH_FOR_NORMAL_TEXT = 280;
    private static final int OTHER_TEXT_HEIGHT = 50; // text outside the rows, grows with the font size of the phone

    private final int width;
    private final int height;
    private final float fontScale;

    private WidgetSize(Context context, int width, int height) {
        this.width = width;
        this.height = height;
        this.fontScale = context.getResources().getConfiguration().fontScale;
    }

    /** Renders a widget for its size in portrait and in landscape. Android shows the right one. */
    static RemoteViews render(
        Context context, int widgetId, Function<WidgetSize, RemoteViews> renderer) {
        Bundle options = AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId);
        WidgetSize portrait = new WidgetSize(context,
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT));
        WidgetSize landscape = new WidgetSize(context,
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH),
            options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT));
        if (portrait.width == landscape.width && portrait.height == landscape.height) {
            return renderer.apply(portrait);
        }
        return new RemoteViews(renderer.apply(landscape), renderer.apply(portrait));
    }

    /** How many of the rows fit. Rows that do not fit are left out, instead of cut off. */
    int visibleRows(int count, int otherHeight, int rowHeight) {
        if (height == 0) { // not every launcher tells the size
            return count;
        }
        int fitting = (int) (heightForRows(otherHeight) / (rowHeight * fontScale));
        return Math.max(1, Math.min(count, fitting));
    }

    /** How much larger than normal the text of the rows can be. */
    float textScale(int visibleRows, int otherHeight, int rowHeight) {
        if (height == 0 || visibleRows == 0) {
            return 1;
        }
        float byHeight = heightForRows(otherHeight) / (visibleRows * rowHeight * fontScale);
        float byWidth = width / WIDTH_FOR_NORMAL_TEXT;
        return Math.max(1, Math.min(MAX_TEXT_SCALE, Math.min(byHeight, byWidth)));
    }

    private float heightForRows(int otherHeight) {
        return height - otherHeight - OTHER_TEXT_HEIGHT * Math.max(0, fontScale - 1);
    }

    /** Whether the rows can have this height in total. */
    boolean hasRoomFor(int rowsHeight, int otherHeight) {
        return height == 0 || heightForRows(otherHeight) >= rowsHeight * fontScale;
    }

    /** Whether there is room for decoration next to the text. */
    boolean isWide() {
        return width / fontScale >= WIDTH_FOR_NORMAL_TEXT;
    }

    /** Largest text size up to the wanted one, in sp, that keeps the text on one line. */
    float fitText(String text, float size, float marginWidth, int columns) {
        if (width == 0) {
            return size;
        }
        Paint paint = new Paint();
        paint.setTypeface(Typeface.DEFAULT_BOLD);
        paint.setTextSize(size * fontScale); // in dp, like the width
        float available = (float) width / columns - marginWidth;
        return Math.min(size, size * available / paint.measureText(text));
    }

    static void setTextSize(RemoteViews row, int viewId, float size) {
        row.setTextViewTextSize(viewId, TypedValue.COMPLEX_UNIT_SP, size);
    }
}
