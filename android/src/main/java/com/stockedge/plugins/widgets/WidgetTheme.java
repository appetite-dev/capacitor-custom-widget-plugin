package com.stockedge.plugins.widgets;

import android.widget.RemoteViews;

/**
 * Colours of the app themes. The code is the value of ThemesEnum in the TS code, and the colours
 * are the CSS variables of src/theme/(light|dark|high-contrast-dark)-custom-variable.scss.
 */
enum WidgetTheme {
    LIGHT("light",
        0xFFFFFFFF, 0xFFFFFFFF, 0xFF1B1B1B, 0xFF707070, 0xFF027A48, 0xFFD31D23,
        0xFFEAEAEA, 0xFFEEEEEE, 0xFFFFFFFF, 0xFF1B1B1B, 0xFF1B1B1B),
    DARK("dark",
        0xFF131722, 0xFF2B2A2A, 0xFFDCE0E5, 0xFFB7B9BE, 0xFF00AD93, 0xFFFE625D,
        0xFF112D43, 0xFF2F2F2F, 0xFF505050, 0xFFD1D4DC, 0xFFD1D4DC),
    HIGH_CONTRAST_DARK("high-contrast-dark",
        0xFF131722, 0xFFB8B8B8, 0xFFDCE0E5, 0xFFB7B9BE, 0xFF4BBB35, 0xFFFE7B77,
        0xFF2A457A, 0xFFF2F8FF, 0xFF2A457A, 0xFFDCE0E5, 0xFF131722);

    private final String code;
    final int background; // --se-bg-secondary
    final int border; // --se-card-border (transparent in light, so the background there)
    final int textPrimary; // --se-grey
    final int textSecondary; // --se-grey-medium
    final int positive; // --se-positive
    final int negative; // --se-negetive
    final int headerBackground; // --se-header in light, --se-button-group-active-background in the others
    final int segmentBackground; // --se-segment-background
    final int segmentSelected; // --se-segment-indicator-color
    final int segmentSelectedText; // --se-button-bar-text-active
    final int segmentText; // --se-button-bar-text-inactive

    WidgetTheme(String code, int background, int border, int textPrimary, int textSecondary,
        int positive, int negative, int headerBackground, int segmentBackground,
        int segmentSelected, int segmentSelectedText, int segmentText) {
        this.code = code;
        this.background = background;
        this.border = border;
        this.textPrimary = textPrimary;
        this.textSecondary = textSecondary;
        this.positive = positive;
        this.negative = negative;
        this.headerBackground = headerBackground;
        this.segmentBackground = segmentBackground;
        this.segmentSelected = segmentSelected;
        this.segmentSelectedText = segmentSelectedText;
        this.segmentText = segmentText;
    }

    /** Light is the default theme of the app. */
    static WidgetTheme fromCode(String code) {
        for (WidgetTheme theme : values()) {
            if (theme.code.equals(code)) {
                return theme;
            }
        }
        return LIGHT;
    }

    int changeColor(double value) {
        if (value == 0) {
            return textPrimary;
        }
        return value > 0 ? positive : negative;
    }

    /** Colours the parts that every widget layout has. */
    void applyTo(RemoteViews views) {
        views.setInt(R.id.widget_border, "setColorFilter", border);
        views.setInt(R.id.widget_background, "setColorFilter", background);
        views.setInt(R.id.widget_header_background, "setColorFilter", headerBackground);
        views.setInt(R.id.widget_refresh, "setColorFilter", textSecondary);
        views.setTextColor(R.id.widget_title, textPrimary);
        views.setTextColor(R.id.widget_status, textPrimary);
        views.setTextColor(R.id.widget_message, textSecondary);
    }
}
