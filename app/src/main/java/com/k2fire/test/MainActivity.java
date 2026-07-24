package com.k2fire.test;

import android.app.Activity;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class MainActivity extends Activity {
    private LinearLayout root;
    private LinearLayout tabBar;
    private LinearLayout content;
    private Button pongTab;
    private Button weatherTab;
    private PongView pongView;
    private final Handler main = new Handler(Looper.getMainLooper());

    private static final int BG = Color.rgb(2, 6, 23);
    private static final int CARD = Color.rgb(15, 23, 42);
    private static final int MUTED = Color.rgb(148, 163, 184);
    private static final int TEXT = Color.WHITE;
    private static final int ACCENT = Color.rgb(96, 165, 250);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildShell();
        showPong();
    }

    private void buildShell() {
        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        root.setPadding(44, 28, 44, 28);
        setContentView(root);

        TextView title = new TextView(this);
        title.setText("K2 Fire Test");
        title.setTextColor(TEXT);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, new LinearLayout.LayoutParams(-1, 48));

        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(0, 16, 0, 18);
        root.addView(tabBar, new LinearLayout.LayoutParams(-1, 82));

        pongTab = makeTabButton("Pong");
        weatherTab = makeTabButton("Parker 7-Day Weather");
        tabBar.addView(pongTab, new LinearLayout.LayoutParams(0, -1, 1));
        tabBar.addView(weatherTab, new LinearLayout.LayoutParams(0, -1, 1));

        pongTab.setOnClickListener(v -> showPong());
        weatherTab.setOnClickListener(v -> showWeather());

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private Button makeTabButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextSize(20);
        b.setAllCaps(false);
        b.setTextColor(TEXT);
        b.setBackgroundColor(CARD);
        b.setPadding(16, 8, 16, 8);
        return b;
    }

    private void setActiveTab(Button active) {
        pongTab.setBackgroundColor(active == pongTab ? ACCENT : CARD);
        weatherTab.setBackgroundColor(active == weatherTab ? ACCENT : CARD);
        pongTab.setTextColor(active == pongTab ? Color.rgb(2, 6, 23) : TEXT);
        weatherTab.setTextColor(active == weatherTab ? Color.rgb(2, 6, 23) : TEXT);
    }

    private void clearContent() {
        content.removeAllViews();
        if (pongView != null) {
            pongView.stopLoop();
        }
    }

    private void showPong() {
        clearContent();
        setActiveTab(pongTab);

        TextView helper = new TextView(this);
        helper.setText("Remote controls: Up/Down moves your paddle • Select pauses/resumes • Back exits app");
        helper.setTextColor(MUTED);
        helper.setTextSize(18);
        content.addView(helper, new LinearLayout.LayoutParams(-1, 38));

        pongView = new PongView(this);
        content.addView(pongView, new LinearLayout.LayoutParams(-1, 0, 1));
        pongView.requestFocus();
        pongView.startLoop();
    }

    private void showWeather() {
        clearContent();
        setActiveTab(weatherTab);

        TextView status = new TextView(this);
        status.setText("Loading Parker, CO forecast from Open-Meteo...");
        status.setTextColor(TEXT);
        status.setTextSize(22);
        status.setPadding(0, 16, 0, 16);
        content.addView(status, new LinearLayout.LayoutParams(-1, -2));

        new Thread(() -> {
            try {
                String api = "https://api.open-meteo.com/v1/forecast?latitude=39.5186&longitude=-104.7614&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum&temperature_unit=fahrenheit&wind_speed_unit=mph&precipitation_unit=inch&timezone=America%2FDenver&forecast_days=7";
                HttpURLConnection conn = (HttpURLConnection) new URL(api).openConnection();
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(10000);
                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) sb.append(line);
                reader.close();
                JSONObject json = new JSONObject(sb.toString()).getJSONObject("daily");
                main.post(() -> renderForecast(json));
            } catch (Exception e) {
                main.post(() -> status.setText("Could not load weather. Check Fire TV internet connection.\n\n" + e.getMessage()));
            }
        }).start();
    }

    private void renderForecast(JSONObject daily) {
        content.removeAllViews();

        TextView header = new TextView(this);
        header.setText("Parker, CO — 7-Day Forecast");
        header.setTextColor(TEXT);
        header.setTextSize(26);
        header.setPadding(0, 6, 0, 14);
        content.addView(header, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        LinearLayout list = new LinearLayout(this);
        list.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(list);
        content.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        try {
            JSONArray times = daily.getJSONArray("time");
            JSONArray codes = daily.getJSONArray("weather_code");
            JSONArray highs = daily.getJSONArray("temperature_2m_max");
            JSONArray lows = daily.getJSONArray("temperature_2m_min");
            JSONArray pops = daily.getJSONArray("precipitation_probability_max");
            JSONArray precip = daily.getJSONArray("precipitation_sum");

            for (int i = 0; i < times.length(); i++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(24, 18, 24, 18);
                row.setBackgroundColor(CARD);

                TextView day = new TextView(this);
                day.setText(formatDate(times.getString(i)) + "\n" + codeToText(codes.getInt(i)));
                day.setTextColor(TEXT);
                day.setTextSize(22);
                row.addView(day, new LinearLayout.LayoutParams(0, -2, 1.2f));

                TextView temp = new TextView(this);
                temp.setText(Math.round(highs.getDouble(i)) + "° / " + Math.round(lows.getDouble(i)) + "°");
                temp.setTextColor(ACCENT);
                temp.setTextSize(30);
                temp.setGravity(Gravity.CENTER);
                row.addView(temp, new LinearLayout.LayoutParams(0, -2, 0.8f));

                TextView rain = new TextView(this);
                rain.setText("Rain: " + pops.getInt(i) + "%\n" + precip.getDouble(i) + " in");
                rain.setTextColor(MUTED);
                rain.setTextSize(20);
                rain.setGravity(Gravity.RIGHT);
                row.addView(rain, new LinearLayout.LayoutParams(0, -2, 0.8f));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
                lp.setMargins(0, 0, 0, 12);
                list.addView(row, lp);
            }
        } catch (Exception e) {
            header.setText("Weather loaded, but parsing failed: " + e.getMessage());
        }
    }

    private String formatDate(String isoDate) {
        try {
            Date d = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(isoDate);
            return new SimpleDateFormat("EEE, MMM d", Locale.US).format(d);
        } catch (Exception e) {
            return isoDate;
        }
    }

    private String codeToText(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Partly cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 67) return "Drizzle";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Rain showers";
        if (code >= 85 && code <= 86) return "Snow showers";
        if (code >= 95) return "Thunderstorms";
        return "Weather code " + code;
    }

    public static class PongView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private float playerY = 240;
        private float cpuY = 240;
        private float ballX = 520;
        private float ballY = 280;
        private float vx = 8;
        private float vy = 6;
        private int playerScore = 0;
        private int cpuScore = 0;
        private boolean running = true;
        private final Runnable tick = new Runnable() {
            @Override public void run() {
                step();
                invalidate();
                handler.postDelayed(this, 16);
            }
        };

        public PongView(Activity activity) {
            super(activity);
            setFocusable(true);
            setFocusableInTouchMode(true);
            setBackgroundColor(Color.rgb(2, 6, 23));
        }

        void startLoop() { handler.post(tick); }
        void stopLoop() { handler.removeCallbacks(tick); }

        @Override
        protected boolean isFocused() { return true; }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                playerY -= 38;
                invalidate();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                playerY += 38;
                invalidate();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                running = !running;
                invalidate();
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        private void step() {
            if (!running) return;
            int w = Math.max(getWidth(), 1);
            int h = Math.max(getHeight(), 1);
            float paddleH = h * 0.22f;
            playerY = clamp(playerY, 0, h - paddleH);
            cpuY += (ballY - (cpuY + paddleH / 2)) * 0.07f;
            cpuY = clamp(cpuY, 0, h - paddleH);

            ballX += vx;
            ballY += vy;

            if (ballY < 14 || ballY > h - 14) vy *= -1;

            RectF player = new RectF(28, playerY, 48, playerY + paddleH);
            RectF cpu = new RectF(w - 48, cpuY, w - 28, cpuY + paddleH);
            RectF ball = new RectF(ballX - 12, ballY - 12, ballX + 12, ballY + 12);

            if (RectF.intersects(ball, player) && vx < 0) {
                vx = Math.abs(vx) + 0.4f;
                vy += ((ballY - player.centerY()) / paddleH) * 5f;
            }
            if (RectF.intersects(ball, cpu) && vx > 0) {
                vx = -Math.abs(vx) - 0.4f;
                vy += ((ballY - cpu.centerY()) / paddleH) * 5f;
            }
            if (ballX < -20) {
                cpuScore++;
                resetBall(w, h, 1);
            }
            if (ballX > w + 20) {
                playerScore++;
                resetBall(w, h, -1);
            }
        }

        private void resetBall(int w, int h, int direction) {
            ballX = w / 2f;
            ballY = h / 2f;
            vx = direction * 8;
            vy = 5;
        }

        private float clamp(float v, float min, float max) {
            return Math.max(min, Math.min(max, v));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            float paddleH = h * 0.22f;

            paint.setColor(Color.rgb(30, 41, 59));
            paint.setStrokeWidth(4);
            for (int y = 0; y < h; y += 34) canvas.drawLine(w / 2f, y, w / 2f, y + 18, paint);

            paint.setColor(Color.WHITE);
            paint.setTextAlign(Paint.Align.CENTER);
            paint.setTextSize(54);
            canvas.drawText(playerScore + "   " + cpuScore, w / 2f, 64, paint);

            paint.setColor(Color.rgb(96, 165, 250));
            canvas.drawRoundRect(new RectF(28, playerY, 48, playerY + paddleH), 10, 10, paint);
            paint.setColor(Color.rgb(203, 213, 225));
            canvas.drawRoundRect(new RectF(w - 48, cpuY, w - 28, cpuY + paddleH), 10, 10, paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(ballX, ballY, 13, paint);

            if (!running) {
                paint.setColor(Color.argb(180, 2, 6, 23));
                canvas.drawRect(0, 0, w, h, paint);
                paint.setColor(Color.WHITE);
                paint.setTextSize(36);
                canvas.drawText("Paused — press Select to resume", w / 2f, h / 2f, paint);
            }
        }
    }
}
