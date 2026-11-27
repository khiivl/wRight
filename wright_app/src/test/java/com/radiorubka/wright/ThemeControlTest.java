package com.radiorubka.wright;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import org.junit.Test;

public class ThemeControlTest {
    @Test
    public void darkModeOffLeavesTheThemeAloneWhateverElseIsSet() {
        for (boolean override : new boolean[]{false, true}) {
            for (boolean night : new boolean[]{false, true}) {
                for (boolean headlights : new boolean[]{false, true}) {
                    assertNull(ThemeControl.resolveTarget(false, override, night, headlights));
                }
            }
        }
    }

    @Test
    public void darkModeFollowsTheSchedule() {
        assertEquals(Boolean.FALSE, ThemeControl.resolveTarget(true, false, false, false));
        assertEquals(Boolean.TRUE, ThemeControl.resolveTarget(true, false, true, false));
        assertEquals(Boolean.FALSE, ThemeControl.resolveTarget(true, false, false, true));
    }

    @Test
    public void lightsOverrideAddsHeadlightsToTheSchedule() {
        assertEquals(Boolean.TRUE, ThemeControl.resolveTarget(true, true, false, true));
        assertEquals(Boolean.FALSE, ThemeControl.resolveTarget(true, true, false, false));
        assertEquals(Boolean.TRUE, ThemeControl.resolveTarget(true, true, true, false));
    }
}
