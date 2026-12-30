package com.k2.firetvremoteconsole;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** A passive, opt-in accessibility overlay. All received events are returned unconsumed. */
public final class RemoteConsoleService extends AccessibilityService {
    static volatile boolean connected;
    private static final String TAG = "K2RemoteConsole";
    private static final int MAX_ROWS = 12;
    private final CenterSequence trigger = new CenterSequence();
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final ArrayDeque<String> rows = new ArrayDeque<>();
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
    private WindowManager windows;
    private LinearLayout panel;
    private TextView history;
    private boolean visible;
    private long previous = -1;
    private final Runnable update = () -> {
        if (!visible || history == null) return;
        StringBuilder text = new StringBuilder();
        for (String row : rows) {
            if (text.length() > 0) text.append('\n');
            text.append(row);
        }
        history.setText(text.length() == 0 ? "Waiting for remote events..." : text.toString());
    };

    @Override protected void onServiceConnected() {
        super.onServiceConnected();
        hide();
        trigger.reset();
        AccessibilityServiceInfo info = getServiceInfo();
        if (info != null) {
            info.flags |= AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS;
            setServiceInfo(info);
        }
        connected = true;
        Log.i(TAG, "Connected; four Center presses toggle console");
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent event) { /* Never read window content. */ }

    @Override protected boolean onKeyEvent(KeyEvent event) {
        boolean toggle = trigger.accept(event.getKeyCode(), event.getAction(), event.getRepeatCount(),
            event.getDownTime(), event.getEventTime(), event.isCanceled());
        if (toggle) {
            if (visible) hide();
            else show();
        }
        if (visible) record(event);
        return false;
    }

    private void show() {
        if (visible) return;
        try {
            windows = (WindowManager) getSystemService(WINDOW_SERVICE);
            DisplayMetrics display = new DisplayMetrics();
            windows.getDefaultDisplay().getRealMetrics(display);
            int width = display.widthPixels, height = display.heightPixels;
            float scale = Math.min(width / 1920f, height / 1080f);
            int pad = Math.max(8, Math.round(20 * scale));
            panel = new LinearLayout(this);
            panel.setOrientation(LinearLayout.VERTICAL);
            panel.setPadding(pad, pad, pad, pad);
            panel.setImportantForAccessibility(android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
            GradientDrawable bg = new GradientDrawable();
            bg.setColor(0xED111721);
            bg.setCornerRadius(12 * scale);
            bg.setStroke(Math.max(1, Math.round(scale)), 0xFF607187);
            panel.setBackground(bg);

            TextView title = label("REMOTE CONSOLE  •  LIVE", 23 * scale, Color.WHITE, Typeface.DEFAULT_BOLD);
            panel.addView(title);
            TextView hint = label("Center ×4 to hide   |   Buttons pass through", 17 * scale, 0xFFC0CAD8, Typeface.DEFAULT);
            panel.addView(hint);
            history = label("Waiting for remote events...", 19 * scale, 0xFFE6EDF6, Typeface.MONOSPACE);
            history.setPadding(0, Math.round(12 * scale), 0, 0);
            history.setSingleLine(false);
            history.setMaxLines(MAX_ROWS);
            history.setHorizontallyScrolling(true);
            panel.addView(history);
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(
                Math.round(width * .66f), WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.RIGHT;
            params.x = Math.round(width * .04f);
            params.y = Math.round(height * .05f);
            windows.addView(panel, params);
            visible = true;
            rows.clear();
            previous = -1;
            Log.i(TAG, "Console shown");
        } catch (RuntimeException ex) {
            Log.w(TAG, "Could not show accessibility overlay", ex);
            hide();
        }
    }

    private TextView label(String value, float px, int color, Typeface typeface) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(10, px));
        t.setTextColor(color);
        t.setTypeface(typeface);
        t.setIncludeFontPadding(false);
        return t;
    }

    private void record(KeyEvent e) {
        long time = e.getEventTime();
        String key = KeyEvent.keyCodeToString(e.getKeyCode()).replace("KEYCODE_", "");
        String action = e.getAction() == KeyEvent.ACTION_DOWN ? "DOWN" :
            e.getAction() == KeyEvent.ACTION_UP ? "UP" : "OTHER";
        long wall = System.currentTimeMillis() - Math.max(0, SystemClock.uptimeMillis() - time);
        String gap = previous < 0 ? "-" : Long.toString(Math.max(0, time - previous));
        String detail = e.getAction() == KeyEvent.ACTION_UP ? " hold=" + Math.max(0, time - e.getDownTime()) + "ms" :
            " rpt=" + e.getRepeatCount();
        String line = String.format(Locale.US, "%s %-19s %3d %-4s %s  Δ%s%s", clock.format(new Date(wall)),
            key, e.getKeyCode(), action, detail.trim(), gap, e.isCanceled() ? " CANCEL" : "");
        rows.addFirst(line);
        while (rows.size() > MAX_ROWS) rows.removeLast();
        previous = time;
        handler.removeCallbacks(update);
        handler.post(update);
    }

    private void hide() {
        visible = false;
        handler.removeCallbacks(update);
        if (panel != null && windows != null) {
            try { windows.removeViewImmediate(panel); } catch (RuntimeException ignored) { }
        }
        panel = null;
        history = null;
        rows.clear();
        previous = -1;
    }

    @Override public void onInterrupt() { hide(); trigger.reset(); }
    @Override public boolean onUnbind(Intent intent) {
        connected = false;
        hide();
        trigger.reset();
        return super.onUnbind(intent);
    }
    @Override public void onDestroy() {
        connected = false;
        hide();
        trigger.reset();
        super.onDestroy();
    }
}
