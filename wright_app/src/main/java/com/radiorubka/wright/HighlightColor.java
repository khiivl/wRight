package com.radiorubka.wright;

import android.content.Context;
import android.util.Log;

import java.util.Locale;

/**
 * The highlight colour wRight publishes for companion apps in persist.sys.wright.highlight_color, as "#RRGGBB". It is
 * either its own setting or, with "Same as buttons", the colour picked for the button backlight - the picked one, so it
 * stays put while the buttons are dimmed or dark. Any app can read the property; writing it needs root.
 */
public class HighlightColor {
    private static final String TAG = "wRight_Highlight";
    static final String PROP = "persist.sys.wright.highlight_color";

    /** is this setting part of what gets published? */
    static boolean dependsOn(String key) {
        return Prefs.KEY_HIGHLIGHT_COLOR.equals(key) || Prefs.KEY_HIGHLIGHT_MIRROR.equals(key)
                || Prefs.KEY_BACKLIGHT_COLOR.equals(key);
    }

    static String value(boolean mirror, int buttonsRgb, int ownRgb) {
        return String.format(Locale.US, "#%06X", (mirror ? buttonsRgb : ownRgb) & 0xFFFFFF);
    }

    /** Writes the property if it does not hold the current value yet. */
    static void publish(Context context) {
        String value = value(Prefs.getBool(context, Prefs.KEY_HIGHLIGHT_MIRROR, false),
                Prefs.getInt(context, Prefs.KEY_BACKLIGHT_COLOR, Prefs.DEFAULT_COLOR),
                Prefs.getInt(context, Prefs.KEY_HIGHLIGHT_COLOR, Prefs.DEFAULT_COLOR));
        if (value.equals(SysProp.get(PROP, ""))) return;
        // quoted: a bare # would start a shell comment
        if (BrightnessControl.runRoot("setprop " + PROP + " '" + value + "'")) Log.i(TAG, PROP + " <- " + value);
        else Log.w(TAG, "no root, could not publish " + value);
    }
}
