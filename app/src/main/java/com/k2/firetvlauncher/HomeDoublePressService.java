package com.k2.firetvlauncher;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;

/** Opt-in global shortcut. No window content is read and Home is never consumed. */
public class HomeDoublePressService extends AccessibilityService {
    private static final String TAG = "K2HomeShortcut";
    private static final long DOUBLE_PRESS_MS = 700;
    private static final long LONG_PRESS_MS = 750;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private long lastHomeUp = -1L;
    private long lastSeenEvent = -1L;
    static volatile boolean connected = false;
    static volatile long homePressCount = 0;
    static volatile String lastResult = "Waiting for Home presses";

    private final Runnable openLauncher = () -> {
        Intent launch = new Intent(this, MainActivity.class);
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        try {
            startActivity(launch);
            lastResult = "Double Home detected; launch requested";
            Log.i(TAG, lastResult);
        } catch (Exception e) {
            lastResult = "Double Home detected; launch blocked";
            Log.w(TAG, lastResult, e);
        }
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        AccessibilityServiceInfo info = getServiceInfo();
        info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
        setServiceInfo(info);
        lastHomeUp = -1L;
        lastSeenEvent = -1L;
        homePressCount = 0;
        lastResult = "Waiting for Home presses";
        connected = true;
        Log.i(TAG, "Service connected; key-event filtering requested");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
    @Override public void onInterrupt() { }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        if (event.getKeyCode() != KeyEvent.KEYCODE_HOME) {
            // Require consecutive Home presses, without observing or logging other keys.
            if (event.getAction() == KeyEvent.ACTION_DOWN) lastHomeUp = -1L;
            return false;
        }
        if (event.getAction() != KeyEvent.ACTION_UP) return false;
        long now = event.getEventTime();
        if (now == lastSeenEvent) return false;
        lastSeenEvent = now;
        if (event.isCanceled() || now - event.getDownTime() >= LONG_PRESS_MS) {
            lastHomeUp = -1L;
            return false;
        }
        homePressCount++;
        lastResult = "Home press received";
        Log.i(TAG, "HOME released");
        if (lastHomeUp >= 0 && now - lastHomeUp > 0 && now - lastHomeUp <= DOUBLE_PRESS_MS) {
            lastHomeUp = -1L;
            lastResult = "Double Home detected";
            handler.removeCallbacks(openLauncher);
            // Let the system complete its normal Home navigation first.
            handler.postDelayed(openLauncher, 350);
        } else {
            lastHomeUp = now;
        }
        return false; // A single Home always remains a system action.
    }

    @Override public boolean onUnbind(Intent intent) {
        stopShortcut();
        return super.onUnbind(intent);
    }

    @Override public void onDestroy() {
        stopShortcut();
        super.onDestroy();
    }

    private void stopShortcut() {
        connected = false;
        handler.removeCallbacks(openLauncher);
        lastHomeUp = -1L;
    }
}
