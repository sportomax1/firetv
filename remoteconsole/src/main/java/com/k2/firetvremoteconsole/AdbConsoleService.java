package com.k2.firetvremoteconsole;

import android.app.Service;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.ArrayDeque;
import java.util.Date;
import java.util.Locale;

/** Shell-only bridge entry point (manifest DUMP permission); no key capture by this service. */
public final class AdbConsoleService extends Service {
    private static final String TAG = "K2AdbConsole";
    private static final String PREFIX = "com.k2.firetvremoteconsole.";
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable expire = () -> stopSelf();
    private final ArrayDeque<String> rows = new ArrayDeque<>();
    private final SimpleDateFormat clock = new SimpleDateFormat("HH:mm:ss.SSS", Locale.US);
    private WindowManager window;
    private LinearLayout panel;
    private TextView history;
    private long previous = -1;

    @Override public IBinder onBind(Intent intent) { return null; }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || intent.getAction() == null) { stopSelf(); return START_NOT_STICKY; }
        String action = intent.getAction();
        if ((PREFIX + "HIDE").equals(action)) { hide(); stopSelf(); return START_NOT_STICKY; }
        if ((PREFIX + "SHOW").equals(action) && panel == null) {
            if (!show()) { stopSelf(); return START_NOT_STICKY; }
        } else if (!(PREFIX + "EVENT").equals(action) && !(PREFIX + "SHOW").equals(action)) {
            return START_NOT_STICKY;
        }
        if (panel == null) { stopSelf(); return START_NOT_STICKY; } // EVENT cannot reveal overlay.
        record(intent);
        handler.removeCallbacks(expire);
        handler.postDelayed(expire, 120000); // Fail-safe if the PC dies or loses connectivity.
        return START_NOT_STICKY;
    }

    private boolean show() {
        if (!Settings.canDrawOverlays(this)) {
            Log.w(TAG, "Overlay permission not granted; run the Windows bridge setup");
            return false;
        }
        try {
            window = (WindowManager) getSystemService(WINDOW_SERVICE);
            DisplayMetrics d = new DisplayMetrics();
            window.getDefaultDisplay().getRealMetrics(d);
            float scale = Math.min(d.widthPixels / 1920f, d.heightPixels / 1080f);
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
            panel.addView(label("REMOTE CONSOLE  •  ADB LIVE", 23 * scale, Color.WHITE, Typeface.DEFAULT_BOLD));
            panel.addView(label("Center ×4 to hide   |   Buttons pass through", 17 * scale, 0xFFC0CAD8, Typeface.DEFAULT));
            history = label("Waiting for remote events...", 19 * scale, 0xFFE6EDF6, Typeface.MONOSPACE);
            history.setPadding(0, Math.round(12 * scale), 0, 0);
            history.setSingleLine(false);
            history.setMaxLines(12);
            history.setHorizontallyScrolling(true);
            panel.addView(history);
            int type = Build.VERSION.SDK_INT >= 26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY : WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams params = new WindowManager.LayoutParams(Math.round(d.widthPixels * .66f),
                WindowManager.LayoutParams.WRAP_CONTENT, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE |
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN, PixelFormat.TRANSLUCENT);
            params.gravity = Gravity.TOP | Gravity.RIGHT;
            params.x = Math.round(d.widthPixels * .04f);
            params.y = Math.round(d.heightPixels * .05f);
            window.addView(panel, params);
            Log.i(TAG, "Console shown");
            return true;
        } catch (RuntimeException e) {
            Log.w(TAG, "Overlay could not be displayed", e);
            hide();
            return false;
        }
    }

    private TextView label(String value, float px, int color, Typeface face) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(TypedValue.COMPLEX_UNIT_PX, Math.max(10, px));
        t.setTextColor(color);
        t.setTypeface(face);
        t.setIncludeFontPadding(false);
        return t;
    }

    private void record(Intent i) {
        String key = i.getStringExtra("key"), state = i.getStringExtra("state");
        if (key == null || !key.matches("KEY_[A-Z0-9_]{1,40}") ||
            state == null || !state.matches("DOWN|UP|REPEAT")) return;
        long time = i.getLongExtra("time", SystemClock.uptimeMillis());
        long wall = System.currentTimeMillis() - Math.max(0, SystemClock.uptimeMillis() - time);
        String gap = previous < 0 ? "-" : String.valueOf(Math.max(0, time - previous));
        String detail = state.equals("UP") ? "hold=" + i.getIntExtra("hold", 0) + "ms" : "rpt=" + i.getIntExtra("repeat", 0);
        String friendly = key.equals("KEY_KPENTER") ? "CENTER / KEY_KPENTER" : key;
        rows.addFirst(String.format(Locale.US, "%s %-22s %-6s %-12s Δ%s", clock.format(new Date(wall)), friendly, state, detail, gap));
        while (rows.size() > 12) rows.removeLast();
        previous = time;
        StringBuilder out = new StringBuilder();
        for (String row : rows) { if (out.length() > 0) out.append('\n'); out.append(row); }
        history.setText(out);
    }

    private void hide() {
        handler.removeCallbacks(expire);
        if (panel != null && window != null) {
            try { window.removeViewImmediate(panel); } catch (RuntimeException ignored) {}
        }
        panel = null;
        history = null;
        rows.clear();
        previous = -1;
    }

    @Override public void onDestroy() { hide(); super.onDestroy(); }
}
