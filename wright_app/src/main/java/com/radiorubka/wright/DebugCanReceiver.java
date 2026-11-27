package com.radiorubka.wright;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Debug-only: fakes the CAN lights state so the "Headlights from CAN" behaviour can be exercised on a bench without a car.
 * Only the lights state is replaced, only while "Headlights from CAN" is on, and nothing is stored: a restart of the app
 * forgets it. The manifest protects it with android.permission.DUMP, which the adb shell holds and ordinary apps do not.
 *
 *   adb shell am broadcast -p com.radiorubka.wright -a com.radiorubka.wright.DEBUG_SET_CAN_LIGHTS --ez on true
 *   adb shell am broadcast -p com.radiorubka.wright -a com.radiorubka.wright.DEBUG_CLEAR_CAN_LIGHTS
 *
 * The service picks it up at its next tick (within 1.5 s).
 */
public class DebugCanReceiver extends BroadcastReceiver {
    private static final String TAG = "wRight_DebugCan";
    private static final String ACTION_SET = "com.radiorubka.wright.DEBUG_SET_CAN_LIGHTS";
    private static final String ACTION_CLEAR = "com.radiorubka.wright.DEBUG_CLEAR_CAN_LIGHTS";

    /** the faked lights state, null: no fake, the real CAN state counts */
    static volatile Boolean lights;

    @Override
    public void onReceive(Context context, Intent intent) {
        if (ACTION_CLEAR.equals(intent.getAction())) {
            lights = null;
        } else if (ACTION_SET.equals(intent.getAction()) && intent.hasExtra("on")) {
            lights = intent.getBooleanExtra("on", false);
        } else {
            return;
        }
        Log.i(TAG, "faked CAN lights: " + (lights == null ? "none" : lights ? "on" : "off"));
    }
}
