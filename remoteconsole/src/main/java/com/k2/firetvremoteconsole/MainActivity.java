package com.k2.firetvremoteconsole;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public final class MainActivity extends Activity {
    private TextView status;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_VERTICAL);
        root.setPadding(dp(40), dp(30), dp(40), dp(30));
        root.setBackgroundColor(0xFF101722);
        TextView title = text("K2 Remote Console", 30, Color.WHITE);
        root.addView(title);
        status = text("", 20, 0xFFC0D4E9);
        root.addView(status);
        root.addView(text("Fire OS 6: run start-remote-console.cmd on your Windows PC. Newer devices may use the optional accessibility service.\n\n"
            + "Press the round Center / Select button four times quickly to show the console. Press it four more times to hide it. "
            + "A different detected key breaks the sequence. All keys still reach the current app.\n\n"
            + "The console is hidden by default. It retains only the latest 12 events while visible. "
            + "Fire OS may not forward system-reserved buttons.", 18, 0xFFE0E7EF));
        Button settings = new Button(this);
        settings.setText("Open accessibility settings");
        settings.setOnClickListener(v -> {
            try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
            catch (RuntimeException ex) {
                Toast.makeText(this, "Open Fire TV Settings → Accessibility manually.", Toast.LENGTH_LONG).show();
            }
        });
        root.addView(settings);
        Button done = new Button(this);
        done.setText("Return to Fire TV");
        done.setOnClickListener(v -> finish());
        root.addView(done);
        Button hide = new Button(this);
        hide.setText("Emergency hide ADB overlay");
        hide.setOnClickListener(v -> stopService(new Intent(this, AdbConsoleService.class)));
        root.addView(hide);
        setContentView(root);
        settings.requestFocus();
    }
    @Override protected void onResume() {
        super.onResume();
        status.setText(RemoteConsoleService.connected ? "Service connected — ready for Center ×4" : "ADB bridge mode: start the Windows monitor; or enable accessibility");
    }
    private int dp(float v) { return Math.round(v * getResources().getDisplayMetrics().density); }
    private TextView text(String value, int sp, int color) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }
}
