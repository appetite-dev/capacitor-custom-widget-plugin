package com.stockedge.plugins.widgets;

import android.content.Context;
import android.widget.RemoteViews;
import org.json.JSONObject;

/** Colours of the widgets: those that the app sends, and for the others the ones of a built-in theme. */
final class WidgetTheme {

    private static final String BACKGROUND = "background";
    private static final String BORDER = "border";

    /** Names of the colours in the TS code, in the order of the themes below. */
    private static final String[] NAMES = {
        BACKGROUND, BORDER, "textPrimary", "textSecondary", "positive", "negative",
        "headerBackground", "segmentBackground", "segmentSelected", "segmentSelectedText",
        "segmentText", "positiveBackground", "negativeBackground", "cardBackground",
        "avatarBackground", "avatarText"
    };

    private static final int[] LIGHT = {
        0xFFFFFFFF, 0xFFFFFFFF, 0xFF1B1B1B, 0xFF707070, 0xFF027A48, 0xFFD31D23,
        0xFFEAEAEA, 0xFFEEEEEE, 0xFFFFFFFF, 0xFF1B1B1B,
        0xFF1B1B1B, 0xFFEDFFF3, 0xFFFFEDED, 0xFFF5F5F5,
        0xFFDEEEFF, 0xFF0B57D0
    };
    private static final int[] DARK = {
        0xFF131722, 0xFF2B2A2A, 0xFFDCE0E5, 0xFFB7B9BE, 0xFF00AD93, 0xFFFE625D,
        0xFF112D43, 0xFF2F2F2F, 0xFF505050, 0xFFD1D4DC,
        0xFFD1D4DC, 0xFF002D07, 0xFF3A0000, 0xFF2A2B2F,
        0xFF112D43, 0xFFDCE0E5
    };
    private static final int[] HIGH_CONTRAST_DARK = {
        0xFF131722, 0xFFB8B8B8, 0xFFDCE0E5, 0xFFB7B9BE, 0xFF4BBB35, 0xFFFE7B77,
        0xFF2A457A, 0xFFF2F8FF, 0xFF2A457A, 0xFFDCE0E5,
        0xFF131722, 0xFF002D07, 0xFF3A0000, 0xFF2A2B2F,
        0xFF2A457A, 0xFFDCE0E5
    };

    final int background;
    final int border;
    final int textPrimary;
    final int textSecondary;
    final int positive;
    final int negative;
    final int headerBackground;
    final int segmentBackground;
    final int segmentSelected;
    final int segmentSelectedText;
    final int segmentText;
    final int positiveBackground;
    final int negativeBackground;
    final int cardBackground;
    final int avatarBackground;
    final int avatarText;

    /**
     * @param code light, dark or high-contrast-dark. Light when it is null or unknown
     * @param colors colours of the app by name, or null
     */
    WidgetTheme(String code, JSONObject colors) {
        int[] values = builtIn(code).clone();
        if (colors != null) {
            for (int i = 0; i < NAMES.length; i++) {
                // A border of the built-in theme would not fit another background.
                String name = NAMES[i].equals(BORDER) && colors.isNull(BORDER) ? BACKGROUND : NAMES[i];
                Integer color = parseColor(colors.opt(name));
                if (color != null) {
                    values[i] = color;
                }
            }
        }
        int i = 0;
        background = values[i++];
        border = values[i++];
        textPrimary = values[i++];
        textSecondary = values[i++];
        positive = values[i++];
        negative = values[i++];
        headerBackground = values[i++];
        segmentBackground = values[i++];
        segmentSelected = values[i++];
        segmentSelectedText = values[i++];
        segmentText = values[i++];
        positiveBackground = values[i++];
        negativeBackground = values[i++];
        cardBackground = values[i++];
        avatarBackground = values[i++];
        avatarText = values[i];
    }

    /** Name of the first colour that is not #RGB or #RRGGBB, or null when all are fine. */
    static String findInvalidColor(JSONObject colors) {
        for (String name : NAMES) {
            if (!colors.isNull(name) && parseColor(colors.opt(name)) == null) {
                return name;
            }
        }
        return null;
    }

    private static int[] builtIn(String code) {
        if ("dark".equals(code)) {
            return DARK;
        }
        return "high-contrast-dark".equals(code) ? HIGH_CONTRAST_DARK : LIGHT;
    }

    private static Integer parseColor(Object value) {
        String text = String.valueOf(value);
        if (text.matches("#[0-9a-fA-F]{3}")) {
            text = text.replaceAll("[0-9a-fA-F]", "$0$0");
        }
        return text.matches("#[0-9a-fA-F]{6}")
            ? 0xFF000000 | Integer.parseInt(text.substring(1), 16)
            : null;
    }

    int changeColor(double value) {
        if (value == 0) {
            return textPrimary;
        }
        return value > 0 ? positive : negative;
    }

    int changeBackground(double value) {
        if (value == 0) {
            return cardBackground;
        }
        return value > 0 ? positiveBackground : negativeBackground;
    }

    /** Colours the parts that every widget layout has, and shows the icon of the app. */
    void applyTo(Context context, RemoteViews views) {
        views.setImageViewResource(R.id.widget_logo, context.getApplicationInfo().icon);
        views.setInt(R.id.widget_border, "setColorFilter", border);
        views.setInt(R.id.widget_background, "setColorFilter", background);
        views.setInt(R.id.widget_header_background, "setColorFilter", headerBackground);
        views.setInt(R.id.widget_refresh, "setColorFilter", textSecondary);
        views.setTextColor(R.id.widget_title, textPrimary);
        views.setTextColor(R.id.widget_status, textPrimary);
        views.setTextColor(R.id.widget_message, textSecondary);
    }
}
