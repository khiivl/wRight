package com.radiorubka.wright;

import android.content.Context;
import android.graphics.Color;
import android.os.IBinder;
import android.util.Log;

import java.lang.reflect.Method;

/**
 * Drives the ambient/backlight RGB strip through the vendor MCU binder service - reverse
 * engineered from CarSettings' GeneralSetFragment.onColorPicked(): it decomposes the picked
 * color into R/G/B, scales each channel by R_5_MAX/G_5_MAX/B_5_MAX over REALITY_MAX (a factory
 * calibration hook that defaults to 255/255 - identity - unless a technician recalibrated this
 * unit, so plain 0-255 is correct here), packs [r, g, b, dynamicTransition] into 4 bytes, and
 * sends it via McuManager.RPC_SendSetQicaideng(byte[], int). Same reflection pattern wDSP's
 * McuService already uses successfully for RPC_SetEQData/RPC_SendMcuMsgData - bind "mcu_service",
 * get IMcuManager$Stub.asInterface(binder), reflect the RPC method off that instance.
 */
public class BacklightColorControl {
    private static final String TAG = "wRight_Backlight";
    private static final String PROP_COLOR = "persist.sys.color.light.value";
    /** all channels at zero: the button backlight is dark, whatever the MCU does with its power */
    public static final int OFF = 0;

    private static Object mcuManagerInstance;
    private static Method sendQicaidengMethod;
    private static Method setPropMethod;

    private static void ensureMcuManager() throws Exception {
        if (mcuManagerInstance != null) return;
        Class<?> sm = Class.forName("android.os.ServiceManager");
        IBinder binder = (IBinder) sm.getMethod("getService", String.class).invoke(null, "mcu_service");
        if (binder == null) return;
        Class<?> stub = Class.forName("android.qf.mcu.IMcuManager$Stub");
        mcuManagerInstance = stub.getMethod("asInterface", IBinder.class).invoke(null, binder);
        if (mcuManagerInstance != null) {
            sendQicaidengMethod = mcuManagerInstance.getClass()
                    .getMethod("RPC_SendSetQicaideng", byte[].class, int.class);
        }
    }

    /** rgb as a standard 0xRRGGBB int (alpha ignored). Also remembers it for the next boot. */
    public static void apply(int rgb) {
        apply(rgb, true);
    }

    /** persist = false for the dimmer, which changes the colour several times a second: those are not the user's colour
     *  and must not be written to a persistent property each time. */
    public static void apply(int rgb, boolean persist) {
        int r = Color.red(rgb);
        int g = Color.green(rgb);
        int b = Color.blue(rgb);
        try {
            ensureMcuManager();
            if (sendQicaidengMethod != null && mcuManagerInstance != null) {
                byte[] payload = {(byte) r, (byte) g, (byte) b, 0};
                sendQicaidengMethod.invoke(mcuManagerInstance, payload, payload.length);
            }
        } catch (Exception e) {
            Log.w(TAG, "RPC_SendSetQicaideng failed", e);
        }
        if (persist) persistLastColor(rgb);
    }

    /** Sets what the head unit is left holding and sends to the strip on its own: the property (keyboard protocol) and
     *  CarSettings' picked colour (sent at its start, on ACC changes and on the backlight / power keys). Does not touch
     *  the strip itself. */
    public static void store(Context context, int rgb) {
        persistLastColor(rgb);
        // CarSettings keeps its colour as an opaque ARGB int; "off" is plain 0
        ConfigServiceControl.setStoredBacklightColor(context, rgb == OFF ? OFF : 0xFF000000 | rgb);
    }

    /** is the stored property still the held black? */
    public static boolean isStoredOff() {
        return String.valueOf(OFF).equals(SysProp.get(PROP_COLOR, ""));
    }

    /** The app's own write to a persist.sys property can be refused by SELinux, so it is read back and written through the
     *  root shell if it did not take. */
    private static void persistLastColor(int rgb) {
        String value = String.valueOf(rgb);
        try {
            if (setPropMethod == null) {
                Class<?> sp = Class.forName("android.os.SystemProperties");
                setPropMethod = sp.getMethod("set", String.class, String.class);
            }
            setPropMethod.invoke(null, PROP_COLOR, value);
        } catch (Exception ignored) {
        }
        if (!value.equals(SysProp.get(PROP_COLOR, ""))) BrightnessControl.runRoot("setprop " + PROP_COLOR + " " + value);
    }
}
