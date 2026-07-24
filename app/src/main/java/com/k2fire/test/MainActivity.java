package com.k2fire.test;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(6, 15, 27);
    private static final int PANEL = Color.rgb(13, 29, 48);
    private static final int PANEL_ALT = Color.rgb(18, 39, 63);
    private static final int TEXT = Color.WHITE;
    private static final int MUTED = Color.rgb(175, 192, 211);
    private static final int ACCENT = Color.rgb(115, 235, 170);
    private static final int FOCUS = Color.rgb(255, 205, 45);

    private final Handler handler = new Handler(Looper.getMainLooper());
    private TextView clock;
    private TextView date;
    private TextView temperature;
    private TextView condition;
    private TextView details;
    private TextView updated;
    private Button refresh;

    private final Runnable clockTick = new Runnable() {
        @Override public void run() {
            updateClock();
            handler.postDelayed(this, 1000);
        }
    };

    private final Runnable weatherTick = new Runnable() {
        @Override public void run() {
            loadWeather();
            handler.postDelayed(this, 15 * 60 * 1000);
        }
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        updateClock();
        loadWeather();
    }

    @Override protected void onResume() {
        super.onResume();
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(weatherTick);
        handler.post(clockTick);
        handler.post(weatherTick);
    }

    @Override protected void onPause() {
        handler.removeCallbacks(clockTick);
        handler.removeCallbacks(weatherTick);
        super.onPause();
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(64, 44, 64, 40);
        root.setBackgroundColor(BG);
        setContentView(root);

        TextView title = text("CHICAGO TIME & WEATHER", 28, TEXT, true);
        title.setGravity(Gravity.CENTER);
        root.addView(title, new LinearLayout.LayoutParams(-1, 44));

        TextView subtitle = text("Live clock and current conditions for Chicago, Illinois", 17, ACCENT, false);
        subtitle.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams subtitleLp = new LinearLayout.LayoutParams(-1, 34);
        subtitleLp.setMargins(0, 4, 0, 22);
        root.addView(subtitle, subtitleLp);

        LinearLayout cards = new LinearLayout(this);
        cards.setOrientation(LinearLayout.HORIZONTAL);
        root.addView(cards, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout timeCard = card();
        LinearLayout weatherCard = card();
        LinearLayout.LayoutParams cardLp1 = new LinearLayout.LayoutParams(0, -1, 1);
        cardLp1.setMargins(0, 0, 12, 0);
        LinearLayout.LayoutParams cardLp2 = new LinearLayout.LayoutParams(0, -1, 1);
        cardLp2.setMargins(12, 0, 0, 0);
        cards.addView(timeCard, cardLp1);
        cards.addView(weatherCard, cardLp2);

        TextView timeLabel = text("CURRENT TIME IN CHICAGO", 18, ACCENT, true);
        timeLabel.setGravity(Gravity.CENTER);
        timeCard.addView(timeLabel, new LinearLayout.LayoutParams(-1, 40));

        clock = text("--:--:--", 58, TEXT, true);
        clock.setGravity(Gravity.CENTER);
        timeCard.addView(clock, new LinearLayout.LayoutParams(-1, 0, 1));

        date = text("Loading date…", 23, MUTED, false);
        date.setGravity(Gravity.CENTER);
        timeCard.addView(date, new LinearLayout.LayoutParams(-1, 50));

        TextView zone = text("America/Chicago", 17, ACCENT, false);
        zone.setGravity(Gravity.CENTER);
        timeCard.addView(zone, new LinearLayout.LayoutParams(-1, 38));

        TextView weatherLabel = text("CURRENT WEATHER", 18, ACCENT, true);
        weatherLabel.setGravity(Gravity.CENTER);
        weatherCard.addView(weatherLabel, new LinearLayout.LayoutParams(-1, 40));

        temperature = text("Loading…", 58, TEXT, true);
        temperature.setGravity(Gravity.CENTER);
        weatherCard.addView(temperature, new LinearLayout.LayoutParams(-1, 0, 1));

        condition = text("Fetching current conditions…", 23, TEXT, false);
        condition.setGravity(Gravity.CENTER);
        weatherCard.addView(condition, new LinearLayout.LayoutParams(-1, 48));

        details = text("", 17, MUTED, false);
        details.setGravity(Gravity.CENTER);
        weatherCard.addView(details, new LinearLayout.LayoutParams(-1, 42));

        updated = text("Last updated: --", 15, MUTED, false);
        updated.setGravity(Gravity.CENTER);
        weatherCard.addView(updated, new LinearLayout.LayoutParams(-1, 34));

        refresh = new Button(this);
        refresh.setText("Refresh Weather");
        refresh.setAllCaps(false);
        refresh.setTextSize(19);
        refresh.setTextColor(TEXT);
        refresh.setBackgroundColor(PANEL_ALT);
        refresh.setPadding(30, 8, 30, 8);
        refresh.setMinimumHeight(0);
        refresh.setMinHeight(0);
        refresh.setMinimumWidth(0);
        refresh.setMinWidth(0);
        refresh.setFocusable(true);
        refresh.setOnClickListener(v -> loadWeather());
        refresh.setOnFocusChangeListener((v, focused) -> {
            refresh.setBackgroundColor(focused ? FOCUS : PANEL_ALT);
            refresh.setTextColor(focused ? BG : TEXT);
            refresh.animate().scaleX(focused ? 1.05f : 1f).scaleY(focused ? 1.05f : 1f).setDuration(120).start();
        });

        LinearLayout.LayoutParams buttonLp = new LinearLayout.LayoutParams(-2, 54);
        buttonLp.setMargins(0, 22, 0, 10);
        root.addView(refresh, buttonLp);

        TextView footer = text("Select to refresh weather", 15, MUTED, false);
        footer.setGravity(Gravity.CENTER);
        root.addView(footer, new LinearLayout.LayoutParams(-1, 26));

        refresh.requestFocus();
    }

    private LinearLayout card() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setGravity(Gravity.CENTER_HORIZONTAL);
        card.setPadding(28, 24, 28, 24);
        card.setBackgroundColor(PANEL);
        return card;
    }

    private TextView text(String value, float size, int color, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(size);
        tv.setTextColor(color);
        tv.setIncludeFontPadding(false);
        if (bold) tv.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return tv;
    }

    private void updateClock() {
        TimeZone tz = TimeZone.getTimeZone("America/Chicago");
        Date now = new Date();
        SimpleDateFormat tf = new SimpleDateFormat("h:mm:ss a", Locale.US);
        SimpleDateFormat df = new SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US);
        tf.setTimeZone(tz);
        df.setTimeZone(tz);
        clock.setText(tf.format(now));
        date.setText(df.format(now));
    }

    private void loadWeather() {
        temperature.setText("Loading…");
        condition.setText("Fetching current conditions…");
        details.setText("");
        updated.setText("Last updated: loading…");

        new Thread(() -> {
            try {
                String endpoint = "https://api.open-meteo.com/v1/forecast?latitude=41.8781&longitude=-87.6298&current=temperature_2m,apparent_temperature,relative_humidity_2m,weather_code,wind_speed_10m&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=America%2FChicago";
                JSONObject current = readJson(endpoint).getJSONObject("current");
                long temp = Math.round(current.getDouble("temperature_2m"));
                long feels = Math.round(current.getDouble("apparent_temperature"));
                int humidity = current.getInt("relative_humidity_2m");
                long wind = Math.round(current.getDouble("wind_speed_10m"));
                String label = weatherText(current.getInt("weather_code"));

                TimeZone tz = TimeZone.getTimeZone("America/Chicago");
                SimpleDateFormat uf = new SimpleDateFormat("h:mm a", Locale.US);
                uf.setTimeZone(tz);
                String stamp = uf.format(new Date());

                handler.post(() -> {
                    temperature.setText(temp + "°F");
                    condition.setText(label);
                    details.setText("Feels " + feels + "°F   •   Humidity " + humidity + "%   •   Wind " + wind + " mph");
                    updated.setText("Last updated: " + stamp);
                });
            } catch (Exception e) {
                handler.post(() -> {
                    temperature.setText("Unavailable");
                    condition.setText("Weather could not be loaded");
                    details.setText(e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                    updated.setText("Last updated: failed");
                });
            }
        }).start();
    }

    private JSONObject readJson(String endpoint) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setConnectTimeout(15000);
        conn.setReadTimeout(15000);
        conn.setRequestProperty("User-Agent", "ChicagoTimeWeather/2.0");
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder body = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) body.append(line);
        reader.close();
        return new JSONObject(body.toString());
    }

    private String weatherText(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Partly cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 57) return "Drizzle";
        if (code >= 61 && code <= 67) return "Rain";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Rain showers";
        if (code >= 85 && code <= 86) return "Snow showers";
        if (code >= 95) return "Thunderstorms";
        return "Mixed conditions";
    }

    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if ((keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) && refresh != null) {
            loadWeather();
            return true;
        }
        return super.onKeyDown(keyCode, event);
    }
}
