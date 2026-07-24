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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    private LinearLayout root;
    private LinearLayout tabBar;
    private LinearLayout content;
    private Button pongTab;
    private Button breakerTab;
    private Button weatherTab;
    private Button activeTab;
    private PongView pongView;
    private BreakerView breakerView;
    private final Handler main = new Handler(Looper.getMainLooper());

    private static final int BG = Color.rgb(2, 6, 23);
    private static final int CARD = Color.rgb(15, 23, 42);
    private static final int MUTED = Color.rgb(148, 163, 184);
    private static final int TEXT = Color.WHITE;
    private static final int ACCENT = Color.rgb(96, 165, 250);
    private static final int FOCUS = Color.rgb(250, 204, 21);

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
        title.setText("K2 Fire Arcade");
        title.setTextColor(TEXT);
        title.setTextSize(30);
        title.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(title, new LinearLayout.LayoutParams(-1, 48));

        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        tabBar.setPadding(0, 16, 0, 18);
        root.addView(tabBar, new LinearLayout.LayoutParams(-1, 82));

        pongTab = makeTabButton("Pong");
        breakerTab = makeTabButton("Forest / Ocean Breaker");
        weatherTab = makeTabButton("Parker Weather");
        tabBar.addView(pongTab, new LinearLayout.LayoutParams(0, -1, 1));
        tabBar.addView(breakerTab, new LinearLayout.LayoutParams(0, -1, 1.4f));
        tabBar.addView(weatherTab, new LinearLayout.LayoutParams(0, -1, 1.15f));

        pongTab.setOnClickListener(v -> showPong());
        breakerTab.setOnClickListener(v -> showBreaker());
        weatherTab.setOnClickListener(v -> showWeather());

        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        root.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));
    }

    private Button makeTabButton(String text) {
        Button button = new Button(this);
        button.setText(text);
        button.setTextSize(18);
        button.setAllCaps(false);
        button.setTextColor(TEXT);
        button.setBackgroundColor(CARD);
        button.setPadding(12, 8, 12, 8);
        button.setFocusable(true);
        button.setOnFocusChangeListener((v, focused) -> refreshTabs());
        return button;
    }

    private void refreshTabs() {
        styleTab(pongTab);
        styleTab(breakerTab);
        styleTab(weatherTab);
    }

    private void styleTab(Button tab) {
        boolean selected = tab == activeTab;
        boolean focused = tab.isFocused();
        tab.setBackgroundColor(focused ? FOCUS : (selected ? ACCENT : CARD));
        tab.setTextColor((focused || selected) ? BG : TEXT);
    }

    private void setActiveTab(Button tab) {
        activeTab = tab;
        refreshTabs();
    }

    private void clearContent() {
        content.removeAllViews();
        if (pongView != null) pongView.stopLoop();
        if (breakerView != null) breakerView.stopLoop();
        pongView = null;
        breakerView = null;
    }

    private TextView addHelper(String text) {
        TextView helper = new TextView(this);
        helper.setText(text);
        helper.setTextColor(MUTED);
        helper.setTextSize(17);
        helper.setPadding(0, 0, 0, 6);
        content.addView(helper, new LinearLayout.LayoutParams(-1, 40));
        return helper;
    }

    private void showPong() {
        clearContent();
        setActiveTab(pongTab);
        addHelper("Up/Down: move paddle  •  Select: pause  •  Back: return to tabs");
        pongView = new PongView(this);
        content.addView(pongView, new LinearLayout.LayoutParams(-1, 0, 1));
        pongView.requestFocus();
        pongView.startLoop();
    }

    private void showBreaker() {
        clearContent();
        setActiveTab(breakerTab);
        addHelper("Left/Right: move paddle  •  Select: launch/pause  •  Up: change Forest/Ocean  •  Back: return to tabs");
        breakerView = new BreakerView(this);
        content.addView(breakerView, new LinearLayout.LayoutParams(-1, 0, 1));
        breakerView.requestFocus();
        breakerView.startLoop();
    }

    private void showWeather() {
        clearContent();
        setActiveTab(weatherTab);

        TextView status = new TextView(this);
        status.setText("Loading Parker, CO forecast from Open-Meteo...\nBack returns to the tabs.");
        status.setTextColor(TEXT);
        status.setTextSize(22);
        status.setPadding(0, 16, 0, 16);
        status.setFocusable(true);
        content.addView(status, new LinearLayout.LayoutParams(-1, -2));
        status.requestFocus();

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
        header.setText("Parker, CO — 7-Day Forecast   •   Back returns to tabs");
        header.setTextColor(TEXT);
        header.setTextSize(24);
        header.setPadding(0, 6, 0, 14);
        header.setFocusable(true);
        content.addView(header, new LinearLayout.LayoutParams(-1, -2));

        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(true);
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
            scroll.requestFocus();
        } catch (Exception e) {
            header.setText("Weather loaded, but parsing failed: " + e.getMessage());
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            View focused = getCurrentFocus();
            boolean tabFocused = focused == pongTab || focused == breakerTab || focused == weatherTab;
            if (!tabFocused && activeTab != null) {
                if (pongView != null) pongView.stopLoop();
                if (breakerView != null) breakerView.stopLoop();
                activeTab.requestFocus();
                refreshTabs();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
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
            setBackgroundColor(BG);
        }

        void startLoop() {
            handler.removeCallbacks(tick);
            handler.post(tick);
        }
        void stopLoop() { handler.removeCallbacks(tick); }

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

            paint.setColor(ACCENT);
            canvas.drawRoundRect(new RectF(28, playerY, 48, playerY + paddleH), 12, 12, paint);
            paint.setColor(Color.rgb(248, 250, 252));
            canvas.drawRoundRect(new RectF(w - 48, cpuY, w - 28, cpuY + paddleH), 12, 12, paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(ballX, ballY, 13, paint);

            if (!running) {
                paint.setTextSize(34);
                paint.setColor(MUTED);
                canvas.drawText("Paused — press Select to resume", w / 2f, h / 2f, paint);
            }
        }
    }

    public static class BreakerView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler handler = new Handler(Looper.getMainLooper());
        private final Random random = new Random();
        private final List<Brick> bricks = new ArrayList<>();
        private float paddleX;
        private float ballX;
        private float ballY;
        private float vx = 7;
        private float vy = -7;
        private boolean launched = false;
        private boolean paused = false;
        private boolean ocean = false;
        private int score = 0;
        private int lives = 3;
        private int level = 1;

        private final Runnable tick = new Runnable() {
            @Override public void run() {
                step();
                invalidate();
                handler.postDelayed(this, 16);
            }
        };

        public BreakerView(Activity activity) {
            super(activity);
            setFocusable(true);
            setFocusableInTouchMode(true);
            setBackgroundColor(BG);
        }

        void startLoop() {
            handler.removeCallbacks(tick);
            handler.post(tick);
        }
        void stopLoop() { handler.removeCallbacks(tick); }

        @Override
        protected void onSizeChanged(int w, int h, int oldw, int oldh) {
            paddleX = w / 2f;
            resetBall(w, h);
            buildBricks(w);
        }

        private void buildBricks(int w) {
            bricks.clear();
            int cols = 10;
            int rows = Math.min(5 + level, 8);
            float gap = 9;
            float side = 28;
            float brickW = (w - side * 2 - gap * (cols - 1)) / cols;
            float brickH = 31;
            float top = 72;
            for (int row = 0; row < rows; row++) {
                for (int col = 0; col < cols; col++) {
                    float left = side + col * (brickW + gap);
                    float y = top + row * (brickH + gap);
                    bricks.add(new Brick(new RectF(left, y, left + brickW, y + brickH), 1 + row / 2));
                }
            }
        }

        @Override
        public boolean onKeyDown(int keyCode, KeyEvent event) {
            if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
                paddleX -= 52;
                invalidate();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                paddleX += 52;
                invalidate();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                ocean = !ocean;
                invalidate();
                return true;
            }
            if (keyCode == KeyEvent.KEYCODE_DPAD_CENTER || keyCode == KeyEvent.KEYCODE_ENTER) {
                if (!launched) launched = true;
                else paused = !paused;
                invalidate();
                return true;
            }
            return super.onKeyDown(keyCode, event);
        }

        private void step() {
            int w = Math.max(getWidth(), 1);
            int h = Math.max(getHeight(), 1);
            float paddleW = Math.max(130, w * 0.17f);
            float paddleY = h - 54;
            paddleX = clamp(paddleX, paddleW / 2, w - paddleW / 2);

            if (!launched) {
                ballX = paddleX;
                ballY = paddleY - 20;
                return;
            }
            if (paused) return;

            ballX += vx;
            ballY += vy;
            if (ballX < 12 || ballX > w - 12) vx *= -1;
            if (ballY < 12) vy = Math.abs(vy);

            RectF ball = new RectF(ballX - 10, ballY - 10, ballX + 10, ballY + 10);
            RectF paddle = new RectF(paddleX - paddleW / 2, paddleY, paddleX + paddleW / 2, paddleY + 18);
            if (RectF.intersects(ball, paddle) && vy > 0) {
                vy = -Math.abs(vy) - 0.15f;
                vx += ((ballX - paddleX) / (paddleW / 2)) * 2.8f;
            }

            for (Brick brick : bricks) {
                if (brick.alive && RectF.intersects(ball, brick.rect)) {
                    brick.hits--;
                    if (brick.hits <= 0) {
                        brick.alive = false;
                        score += 100;
                    } else {
                        score += 25;
                    }
                    vy *= -1;
                    break;
                }
            }

            boolean anyAlive = false;
            for (Brick brick : bricks) if (brick.alive) { anyAlive = true; break; }
            if (!anyAlive) {
                level++;
                vx = Math.copySign(Math.min(Math.abs(vx) + 0.7f, 13), vx);
                vy = -Math.min(Math.abs(vy) + 0.7f, 13);
                buildBricks(w);
                launched = false;
            }

            if (ballY > h + 24) {
                lives--;
                launched = false;
                if (lives <= 0) {
                    lives = 3;
                    score = 0;
                    level = 1;
                    buildBricks(w);
                }
                resetBall(w, h);
            }
        }

        private void resetBall(int w, int h) {
            ballX = paddleX > 0 ? paddleX : w / 2f;
            ballY = h - 78;
            vx = random.nextBoolean() ? 7 : -7;
            vy = -7;
        }

        private float clamp(float value, float min, float max) {
            return Math.max(min, Math.min(max, value));
        }

        @Override
        protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            int w = getWidth();
            int h = getHeight();
            float paddleW = Math.max(130, w * 0.17f);
            float paddleY = h - 54;

            paint.setColor(ocean ? Color.rgb(3, 34, 59) : Color.rgb(8, 35, 25));
            canvas.drawRect(0, 0, w, h, paint);

            paint.setTextAlign(Paint.Align.LEFT);
            paint.setTextSize(28);
            paint.setColor(Color.WHITE);
            canvas.drawText((ocean ? "OCEAN" : "FOREST") + "  •  SCORE " + score + "  •  LIVES " + lives + "  •  LEVEL " + level, 20, 38, paint);

            for (Brick brick : bricks) {
                if (!brick.alive) continue;
                int color;
                if (ocean) {
                    color = brick.hits >= 3 ? Color.rgb(34, 211, 238) : brick.hits == 2 ? Color.rgb(14, 165, 233) : Color.rgb(59, 130, 246);
                } else {
                    color = brick.hits >= 3 ? Color.rgb(250, 204, 21) : brick.hits == 2 ? Color.rgb(34, 197, 94) : Color.rgb(22, 163, 74);
                }
                paint.setColor(color);
                canvas.drawRoundRect(brick.rect, 8, 8, paint);
            }

            paint.setColor(ocean ? Color.rgb(103, 232, 249) : Color.rgb(167, 243, 208));
            canvas.drawRoundRect(new RectF(paddleX - paddleW / 2, paddleY, paddleX + paddleW / 2, paddleY + 18), 10, 10, paint);
            paint.setColor(Color.WHITE);
            canvas.drawCircle(ballX, ballY, 10, paint);

            if (!launched || paused) {
                paint.setTextAlign(Paint.Align.CENTER);
                paint.setTextSize(34);
                paint.setColor(Color.WHITE);
                canvas.drawText(!launched ? "Press Select to launch" : "Paused — press Select to resume", w / 2f, h * 0.62f, paint);
            }
        }

        private static class Brick {
            final RectF rect;
            int hits;
            boolean alive = true;
            Brick(RectF rect, int hits) {
                this.rect = rect;
                this.hits = hits;
            }
        }
    }
}
