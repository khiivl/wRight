package com.radiorubka.wright;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class BrightnessProfileTest {
    @Test
    public void themeAndLightsPickExactlyOneProfile() {
        assertEquals("screen_brightness_night_headlight", BrightnessControl.profileKey(true, true));
        assertEquals("screen_brightness_night_no_headlight", BrightnessControl.profileKey(true, false));
        assertEquals("screen_brightness_day_headlight", BrightnessControl.profileKey(false, true));
        assertEquals("screen_brightness_day_no_headlight", BrightnessControl.profileKey(false, false));
    }
}
