package com.radiorubka.wright;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class HighlightColorTest {
    @Test
    public void ownColourUnlessMirrored() {
        assertEquals("#00FF10", HighlightColor.value(false, 0x028889, 0x00FF10));
        assertEquals("#028889", HighlightColor.value(true, 0x028889, 0x00FF10));
    }

    @Test
    public void alwaysSixDigitsWithoutAlpha() {
        assertEquals("#000001", HighlightColor.value(false, 0, 0xFF000001));
    }
}
