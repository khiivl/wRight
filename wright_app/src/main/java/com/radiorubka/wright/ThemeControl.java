package com.radiorubka.wright;

import android.app.UiModeManager;
import android.content.Context;
import android.content.Intent;
import android.content.res.Configuration;
import android.util.Log;

/**
 * Switches the system-wide theme by broadcasting com.qf.action.TEST_UIMODE, which
 * CarSettingService (running as system UID, holding MODIFY_DAY_NIGHT_MODE) picks up on an
 * unprotected dynamic receiver and uses to toggle UiModeManager's night mode. Third-party apps
 * can't call UiModeManager.setNightMode() directly - this broadcast is QF's own escape hatch for
 * it, discovered by reverse-engineering CarSettings.apk. Since it's a pure toggle, we always
 * check the current state first so we land on the explicit mode we actually want.
 */
public class ThemeControl {
    private static final String TAG = "wRight_Theme";
    private static final String ACTION_TOGGLE = "com.qf.action.TEST_UIMODE";

    /** The theme wRight wants: dark ({@code TRUE}), light ({@code FALSE}), or {@code null} for hands off. Dark Mode off
     *  means hands off, whatever Lights Override says: the override only adds "headlights on" to Dark Mode's own night. */
    public static Boolean resolveTarget(boolean darkModeEnabled, boolean lightsOverrideEnabled,
                                        boolean nightWindow, boolean headlightsOn) {
        if (!darkModeEnabled) return null;
        return nightWindow || (lightsOverrideEnabled && headlightsOn);
    }

    public static boolean isDarkActive(Context context) {
        // Query UiModeManager directly: a long-lived Service's Resources Configuration can lag or
        // freeze out of step with system night mode after TEST_UIMODE toggles on K706.
        UiModeManager um = (UiModeManager) context.getSystemService(Context.UI_MODE_SERVICE);
        if (um != null) {
            int nightMode = um.getNightMode();
            if (nightMode == UiModeManager.MODE_NIGHT_YES) return true;
            if (nightMode == UiModeManager.MODE_NIGHT_NO) return false;
        }
        int mode = context.getApplicationContext().getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return mode == Configuration.UI_MODE_NIGHT_YES;
    }

    /** Returns true if a toggle broadcast was actually sent (i.e. the mode needed to change). */
    public static boolean setDark(Context context, boolean wantDark) {
        if (wantDark == isDarkActive(context)) return false;
        // The broadcast is a pure toggle and the system takes a moment to apply it. Without this guard the next 1.5 s tick
        // could still see the old mode and toggle again, flipping the theme straight back (an intermittent "didn't switch").
        // Give the first toggle time to take effect before sending another.
        long now = android.os.SystemClock.elapsedRealtime();
        if (now - lastToggleAt < TOGGLE_SETTLE_MS) return false;
        lastToggleAt = now;
        Log.i(TAG, "Sending " + ACTION_TOGGLE + " (wantDark=" + wantDark + ")");
        context.sendBroadcast(new Intent(ACTION_TOGGLE));
        return true;
    }

    private static final long TOGGLE_SETTLE_MS = 6_000;
    private static long lastToggleAt = -TOGGLE_SETTLE_MS;
}
