package com.stockedge.plugins.widgets;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;

public class WidgetThemeTest {

    @Test
    public void usesTheBuiltInThemes() {
        assertEquals(0xFFFFFFFF, new WidgetTheme(null, null).background);
        assertEquals(0xFFFFFFFF, new WidgetTheme("unknown", null).background);
        assertEquals(0xFF00AD93, new WidgetTheme("dark", null).positive);
        assertEquals(0xFF2B2A2A, new WidgetTheme("dark", new JSONObject()).border);
        assertEquals(0xFFDCE0E5, new WidgetTheme("high-contrast-dark", null).avatarText);
    }

    @Test
    public void colorsOfTheAppReplaceOnlyThoseOfTheTheme() throws JSONException {
        WidgetTheme theme = new WidgetTheme("dark",
            new JSONObject("{headerBackground: '#0a5', avatarText: '#12ABef', positive: null}"));
        assertEquals(0xFF00AA55, theme.headerBackground);
        assertEquals(0xFF12ABEF, theme.avatarText);
        assertEquals(0xFF00AD93, theme.positive);
        assertEquals(0xFF2B2A2A, theme.border);
    }

    @Test
    public void borderFollowsTheBackgroundOfTheApp() throws JSONException {
        assertEquals(0xFF101010,
            new WidgetTheme("dark", new JSONObject("{background: '#101010'}")).border);
        assertEquals(0xFF202020, new WidgetTheme("dark",
            new JSONObject("{background: '#101010', border: '#202020'}")).border);
    }

    @Test
    public void findsInvalidColors() throws JSONException {
        assertNull(WidgetTheme.findInvalidColor(new JSONObject("{positive: '#0a5', border: null}")));
        for (String color : new String[] {"'red'", "'#12'", "'#12345678'", "'123456'", "''", "123"}) {
            assertEquals("positive",
                WidgetTheme.findInvalidColor(new JSONObject("{positive: " + color + "}")));
        }
    }
}
