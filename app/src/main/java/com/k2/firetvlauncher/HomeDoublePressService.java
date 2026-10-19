package com.k2.firetvlauncher;

import android.accessibilityservice.AccessibilityService;
import android.content.Intent;
import android.os.SystemClock;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

public class HomeDoublePressService extends AccessibilityService {
    private static final String TAG = "K2HomeShortcut";
    private static final long DOUBLE_PRESS_MS = 450;
    private long lastHomeUp = 0;

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_HOME) return false;
        if (event.getAction() != KeyEvent.ACTION_UP) return false;
        long now = SystemClock.uptimeMillis();
        Log.i(TAG, "HOME received by accessibility service");
        if (now - lastHomeUp <= DOUBLE_PRESS_MS) {
            lastHomeUp = 0;
            Intent launch = new Intent(this, MainActivity.class);
            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            try {
                startActivity(launch);
                Log.i(TAG, "Double Home detected: launched K2");
            } catch (Exception e) {
                Log.e(TAG, "Unable to launch K2", e);
            }
        } else {
            lastHomeUp = now;
        }
        return false; // Never consume Home; Amazon Home continues to work.
    }
}
