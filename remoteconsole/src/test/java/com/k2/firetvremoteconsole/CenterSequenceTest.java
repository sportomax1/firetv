package com.k2.firetvremoteconsole;

import org.junit.Test;
import static org.junit.Assert.*;

public class CenterSequenceTest {
    private final CenterSequence s = new CenterSequence();
    private boolean press(int key, long time) {
        assertFalse(s.accept(key, 0, 0, time, time, false));
        return s.accept(key, 1, 0, time, time + 80, false);
    }
    @Test public void onlyFourthPressTogglesAndResets() {
        for (int round = 0; round < 2; round++) {
            long t = 1000 + round * 2000;
            for (int i = 0; i < 3; i++) assertFalse(press(23, t + i * 220));
            assertTrue(press(23, t + 660));
        }
    }
    @Test public void otherKeyBreaksSequence() {
        assertFalse(press(23, 100)); assertFalse(press(23, 300));
        assertFalse(press(19, 500));
        for (int i = 0; i < 3; i++) assertFalse(press(23, 700 + i * 200));
        assertTrue(press(23, 1300));
    }
    @Test public void timingAndLongHoldReject() {
        assertFalse(press(23, 100)); assertFalse(press(23, 1400));
        assertFalse(s.accept(23, 0, 0, 1600, 1600, false));
        assertFalse(s.accept(23, 0, 1, 1600, 1900, false));
        assertFalse(s.accept(23, 1, 0, 1600, 2400, false));
        for (int i = 0; i < 3; i++) assertFalse(press(23, 2600 + i * 200));
        assertTrue(press(23, 3200));
    }
    @Test public void enterAliasAndCanceledOrUnmatchedUp() {
        assertFalse(s.accept(23, 1, 0, 10, 80, false));
        assertFalse(press(66, 100));
        assertFalse(s.accept(23, 0, 0, 300, 300, false));
        assertFalse(s.accept(23, 1, 0, 300, 350, true));
        assertFalse(press(66, 500)); assertFalse(press(23, 700)); assertFalse(press(66, 900));
        assertTrue(press(23, 1100));
    }
}
