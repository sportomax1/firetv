package com.k2.firetvremoteconsole;

/** Pure state machine: one completed short press per count. Never counts a key repeat. */
final class CenterSequence {
    static final int CENTER = 23, ENTER = 66, DOWN = 0, UP = 1;
    static final long MAX_GAP_MS = 1000, MAX_TOTAL_MS = 3000, MAX_HOLD_MS = 650;
    private int count, activeCode = -1;
    private long firstUp = -1, lastUp = -1, activeDown = -1;
    private boolean repeated;

    boolean accept(int code, int action, int repeat, long down, long time, boolean canceled) {
        if (code != CENTER && code != ENTER && code != 160) {
            reset(); // Any other delivered key invalidates the sequence.
            return false;
        }
        if (action == DOWN) {
            if (repeat != 0) {
                repeated = true;
                return false;
            }
            if (activeCode != -1 || (lastUp >= 0 && (time < lastUp || time - lastUp > MAX_GAP_MS))) reset();
            activeCode = code;
            activeDown = down;
            repeated = false;
            return false;
        }
        if (action != UP || activeCode != code || activeDown != down || repeated || repeat != 0 ||
            canceled || time < down || time - down > MAX_HOLD_MS) {
            reset();
            return false;
        }
        activeCode = -1;
        activeDown = -1;
        if (lastUp >= 0 && (time <= lastUp || time - lastUp > MAX_GAP_MS || time - firstUp > MAX_TOTAL_MS)) reset();
        if (count == 0) firstUp = time;
        lastUp = time;
        if (++count == 4) {
            reset();
            return true;
        }
        return false;
    }

    void reset() {
        count = 0;
        activeCode = -1;
        firstUp = lastUp = activeDown = -1;
        repeated = false;
    }
}
