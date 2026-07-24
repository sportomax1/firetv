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
import android.widget.FrameLayout;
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
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class MainActivity extends Activity {
    private static final int BG = Color.rgb(5, 10, 24);
    private static final int NAV = Color.rgb(10, 18, 38);
    private static final int CARD = Color.rgb(17, 29, 55);
    private static final int CARD_2 = Color.rgb(25, 42, 75);
    private static final int TEXT = Color.rgb(248, 250, 252);
    private static final int MUTED = Color.rgb(148, 163, 184);
    private static final int ACCENT = Color.rgb(56, 189, 248);
    private static final int FOCUS = Color.rgb(250, 204, 21);
    private static final int SUCCESS = Color.rgb(52, 211, 153);

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Button> navButtons = new ArrayList<>();
    private FrameLayout content;
    private LinearLayout navList;
    private TextView screenTitle;
    private TextView screenSubtitle;
    private int selectedIndex = 0;
    private View activeInteractiveView;
    private Runnable activeStopper;

    private final String[] labels = {
            "🏓  Pong",
            "🧱  Brick Breaker",
            "🐍  Snake",
            "🌤  Weather",
            "🏟  Live Scores",
            "🏆  Standings",
            "📅  Schedule",
            "🔢  2048",
            "🧠  Memory Match",
            "🕒  Clock Dashboard"
    };

    private final String[] titles = {
            "Pong Arena", "Forest / Ocean Breaker", "Neon Snake", "Parker Weather",
            "Live Sports Scores", "League Standings", "Sports Schedule", "K2 2048",
            "Memory Match", "Clock Dashboard"
    };

    private final String[] subtitles = {
            "Classic paddle action tuned for the Fire TV remote",
            "Clear every tile across two animated visual themes",
            "Grow, accelerate, and chase a new high score",
            "Live seven-day forecast for Parker, Colorado",
            "Current scoreboards across major North American leagues",
            "Quick league tables with Colorado teams highlighted",
            "Upcoming games organized for at-a-glance TV viewing",
            "Combine matching tiles with simple directional controls",
            "Flip pairs and clear the board in as few moves as possible",
            "A clean living-room clock and ambient information display"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildShell();
        openModule(0, false);
    }

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setBackgroundColor(NAV);
        rail.setPadding(24, 24, 18, 24);
        root.addView(rail, new LinearLayout.LayoutParams(330, -1));

        TextView brand = text("K2 FIRE HUB", 26, TEXT);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        rail.addView(brand, new LinearLayout.LayoutParams(-1, 52));

        TextView status = text("REMOTE-FIRST ENTERTAINMENT", 13, ACCENT);
        status.setGravity(Gravity.CENTER_VERTICAL);
        rail.addView(status, new LinearLayout.LayoutParams(-1, 34));

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(30, 50, 82));
        LinearLayout.LayoutParams dividerLp = new LinearLayout.LayoutParams(-1, 2);
        dividerLp.setMargins(0, 8, 0, 14);
        rail.addView(divider, dividerLp);

        ScrollView navScroll = new ScrollView(this);
        navScroll.setFillViewport(true);
        navList = new LinearLayout(this);
        navList.setOrientation(LinearLayout.VERTICAL);
        navScroll.addView(navList);
        rail.addView(navScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            Button button = new Button(this);
            button.setText(labels[i]);
            button.setTextSize(18);
            button.setAllCaps(false);
            button.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            button.setPadding(20, 0, 12, 0);
            button.setTextColor(TEXT);
            button.setBackgroundColor(Color.TRANSPARENT);
            button.setFocusable(true);
            button.setOnClickListener(v -> openModule(index, true));
            button.setOnFocusChangeListener((v, focused) -> refreshNavigation());
            navButtons.add(button);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 58);
            lp.setMargins(0, 3, 0, 3);
            navList.addView(button, lp);
        }

        LinearLayout stage = new LinearLayout(this);
        stage.setOrientation(LinearLayout.VERTICAL);
        stage.setPadding(34, 24, 34, 26);
        root.addView(stage, new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        stage.addView(header, new LinearLayout.LayoutParams(-1, 88));

        screenTitle = text("", 30, TEXT);
        screenSubtitle = text("", 17, MUTED);
        header.addView(screenTitle, new LinearLayout.LayoutParams(-1, 46));
        header.addView(screenSubtitle, new LinearLayout.LayoutParams(-1, 34));

        content = new FrameLayout(this);
        content.setBackgroundColor(CARD);
        stage.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView footer = text("↑↓ Navigate menu   •   Select Open   •   Back Return to menu", 15, MUTED);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        stage.addView(footer, new LinearLayout.LayoutParams(-1, 34));
    }

    private TextView text(String value, float size, int color) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(size);
        tv.setTextColor(color);
        return tv;
    }

    private void refreshNavigation() {
        for (int i = 0; i < navButtons.size(); i++) {
            Button button = navButtons.get(i);
            boolean focused = button.isFocused();
            boolean selected = i == selectedIndex;
            button.setBackgroundColor(focused ? FOCUS : (selected ? CARD_2 : Color.TRANSPARENT));
            button.setTextColor(focused ? BG : (selected ? ACCENT : TEXT));
        }
    }

    private void stopActiveContent() {
        if (activeStopper != null) activeStopper.run();
        activeStopper = null;
        activeInteractiveView = null;
        content.removeAllViews();
    }

    private void openModule(int index, boolean enterContent) {
        selectedIndex = index;
        stopActiveContent();
        screenTitle.setText(titles[index]);
        screenSubtitle.setText(subtitles[index]);
        refreshNavigation();

        switch (index) {
            case 0: showPong(); break;
            case 1: showBreaker(); break;
            case 2: showSnake(); break;
            case 3: showWeather(); break;
            case 4: showSports("scores"); break;
            case 5: showSports("standings"); break;
            case 6: showSports("schedule"); break;
            case 7: show2048(); break;
            case 8: showMemory(); break;
            case 9: showClock(); break;
        }

        if (enterContent && activeInteractiveView != null) activeInteractiveView.requestFocus();
        else if (!enterContent) navButtons.get(index).requestFocus();
    }

    private TextView helper(String message) {
        TextView tv = text(message, 16, MUTED);
        tv.setPadding(18, 12, 18, 8);
        tv.setGravity(Gravity.CENTER_VERTICAL);
        return tv;
    }

    private void showPong() {
        LinearLayout wrapper = verticalWrapper();
        wrapper.addView(helper("Up / Down moves your paddle  •  Select pauses  •  Back returns to menu"), new LinearLayout.LayoutParams(-1, 46));
        PongView game = new PongView(this);
        wrapper.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(wrapper);
        activeInteractiveView = game;
        game.startLoop();
        activeStopper = game::stopLoop;
    }

    private void showBreaker() {
        LinearLayout wrapper = verticalWrapper();
        wrapper.addView(helper("Left / Right moves  •  Select launches or pauses  •  Up changes Forest / Ocean"), new LinearLayout.LayoutParams(-1, 46));
        BreakerView game = new BreakerView(this);
        wrapper.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(wrapper);
        activeInteractiveView = game;
        game.startLoop();
        activeStopper = game::stopLoop;
    }

    private void showSnake() {
        LinearLayout wrapper = verticalWrapper();
        wrapper.addView(helper("Use all four directions  •  Select pauses  •  Avoid walls and your own trail"), new LinearLayout.LayoutParams(-1, 46));
        SnakeView game = new SnakeView(this);
        wrapper.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(wrapper);
        activeInteractiveView = game;
        game.startLoop();
        activeStopper = game::stopLoop;
    }

    private void show2048() {
        LinearLayout wrapper = verticalWrapper();
        wrapper.addView(helper("Use the directional pad to slide every tile  •  Match equal numbers  •  Select restarts"), new LinearLayout.LayoutParams(-1, 46));
        Game2048View game = new Game2048View(this);
        wrapper.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(wrapper);
        activeInteractiveView = game;
    }

    private void showMemory() {
        LinearLayout wrapper = verticalWrapper();
        wrapper.addView(helper("Move with the directional pad  •  Select flips a card  •  Match every pair"), new LinearLayout.LayoutParams(-1, 46));
        MemoryView game = new MemoryView(this);
        wrapper.addView(game, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(wrapper);
        activeInteractiveView = game;
    }

    private LinearLayout verticalWrapper() {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setBackgroundColor(BG);
        return wrapper;
    }

    private void showWeather() {
        LinearLayout wrapper = verticalWrapper();
        TextView loading = text("Loading live Parker forecast…", 23, TEXT);
        loading.setGravity(Gravity.CENTER);
        loading.setFocusable(true);
        wrapper.addView(loading, new LinearLayout.LayoutParams(-1, -1));
        content.addView(wrapper);
        activeInteractiveView = loading;

        new Thread(() -> {
            try {
                String endpoint = "https://api.open-meteo.com/v1/forecast?latitude=39.5186&longitude=-104.7614&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,sunrise,sunset&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=America%2FDenver&forecast_days=7";
                JSONObject json = readJson(endpoint);
                main.post(() -> renderWeather(wrapper, json));
            } catch (Exception e) {
                main.post(() -> loading.setText("Weather unavailable\n\n" + safeMessage(e)));
            }
        }).start();
    }

    private void renderWeather(LinearLayout wrapper, JSONObject json) {
        wrapper.removeAllViews();
        try {
            JSONObject current = json.getJSONObject("current");
            JSONObject daily = json.getJSONObject("daily");

            LinearLayout hero = new LinearLayout(this);
            hero.setOrientation(LinearLayout.HORIZONTAL);
            hero.setPadding(26, 20, 26, 20);
            hero.setBackgroundColor(CARD_2);
            wrapper.addView(hero, new LinearLayout.LayoutParams(-1, 126));

            TextView now = text(Math.round(current.getDouble("temperature_2m")) + "°", 55, TEXT);
            now.setGravity(Gravity.CENTER_VERTICAL);
            hero.addView(now, new LinearLayout.LayoutParams(170, -1));

            String detail = weatherText(current.getInt("weather_code")) + "\nFeels like " + Math.round(current.getDouble("apparent_temperature")) + "°  •  Wind " + Math.round(current.getDouble("wind_speed_10m")) + " mph";
            TextView currentDetail = text(detail, 21, MUTED);
            currentDetail.setGravity(Gravity.CENTER_VERTICAL);
            hero.addView(currentDetail, new LinearLayout.LayoutParams(0, -1, 1));

            ScrollView scroll = new ScrollView(this);
            scroll.setFocusable(true);
            LinearLayout rows = new LinearLayout(this);
            rows.setOrientation(LinearLayout.VERTICAL);
            rows.setPadding(0, 12, 0, 0);
            scroll.addView(rows);
            wrapper.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

            JSONArray dates = daily.getJSONArray("time");
            JSONArray codes = daily.getJSONArray("weather_code");
            JSONArray highs = daily.getJSONArray("temperature_2m_max");
            JSONArray lows = daily.getJSONArray("temperature_2m_min");
            JSONArray rain = daily.getJSONArray("precipitation_probability_max");
            JSONArray sunrise = daily.getJSONArray("sunrise");
            JSONArray sunset = daily.getJSONArray("sunset");

            for (int i = 0; i < dates.length(); i++) {
                LinearLayout row = new LinearLayout(this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(22, 12, 22, 12);
                row.setBackgroundColor(i % 2 == 0 ? CARD : CARD_2);

                TextView day = text(formatDate(dates.getString(i)) + "\n" + weatherText(codes.getInt(i)), 19, TEXT);
                row.addView(day, new LinearLayout.LayoutParams(0, -1, 1.15f));

                TextView temp = text(Math.round(highs.getDouble(i)) + "°  /  " + Math.round(lows.getDouble(i)) + "°", 26, ACCENT);
                temp.setGravity(Gravity.CENTER);
                row.addView(temp, new LinearLayout.LayoutParams(0, -1, .8f));

                String sun = "Rain " + rain.getInt(i) + "%\n↑ " + clockPart(sunrise.getString(i)) + "   ↓ " + clockPart(sunset.getString(i));
                TextView extra = text(sun, 17, MUTED);
                extra.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
                row.addView(extra, new LinearLayout.LayoutParams(0, -1, 1f));

                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 76);
                lp.setMargins(0, 0, 0, 4);
                rows.addView(row, lp);
            }
            activeInteractiveView = scroll;
            scroll.requestFocus();
        } catch (Exception e) {
            TextView error = text("Weather data could not be displayed\n" + safeMessage(e), 22, TEXT);
            error.setGravity(Gravity.CENTER);
            wrapper.addView(error, new LinearLayout.LayoutParams(-1, -1));
        }
    }

    private void showSports(String mode) {
        LinearLayout wrapper = verticalWrapper();
        LinearLayout leagueBar = new LinearLayout(this);
        leagueBar.setOrientation(LinearLayout.HORIZONTAL);
        leagueBar.setPadding(14, 10, 14, 10);
        wrapper.addView(leagueBar, new LinearLayout.LayoutParams(-1, 68));

        String[][] leagues = {{"NFL", "football", "nfl"}, {"NBA", "basketball", "nba"}, {"NHL", "hockey", "nhl"}, {"MLB", "baseball", "mlb"}};
        TextView loading = text("Select a league to load " + mode + ".", 23, MUTED);
        loading.setGravity(Gravity.CENTER);
        wrapper.addView(loading, new LinearLayout.LayoutParams(-1, 0, 1));
        content.addView(wrapper);

        for (String[] league : leagues) {
            Button b = new Button(this);
            b.setText(league[0]);
            b.setTextSize(18);
            b.setAllCaps(false);
            b.setTextColor(TEXT);
            b.setBackgroundColor(CARD_2);
            b.setFocusable(true);
            b.setOnFocusChangeListener((v, focused) -> {
                b.setBackgroundColor(focused ? FOCUS : CARD_2);
                b.setTextColor(focused ? BG : TEXT);
            });
            b.setOnClickListener(v -> loadSports(wrapper, league[0], league[1], league[2], mode));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(5, 0, 5, 0);
            leagueBar.addView(b, lp);
        }
        activeInteractiveView = leagueBar.getChildAt(0);
    }

    private void loadSports(LinearLayout wrapper, String label, String sport, String league, String mode) {
        while (wrapper.getChildCount() > 1) wrapper.removeViewAt(1);
        TextView loading = text("Loading " + label + " " + mode + "…", 23, TEXT);
        loading.setGravity(Gravity.CENTER);
        wrapper.addView(loading, new LinearLayout.LayoutParams(-1, 0, 1));

        String endpoint;
        if ("standings".equals(mode)) endpoint = "https://site.api.espn.com/apis/v2/sports/" + sport + "/" + league + "/standings";
        else endpoint = "https://site.api.espn.com/apis/site/v2/sports/" + sport + "/" + league + "/scoreboard";

        new Thread(() -> {
            try {
                JSONObject json = readJson(endpoint);
                main.post(() -> renderSports(wrapper, label, mode, json));
            } catch (Exception e) {
                main.post(() -> loading.setText("Could not load " + label + " data.\n\n" + safeMessage(e)));
            }
        }).start();
    }

    private void renderSports(LinearLayout wrapper, String label, String mode, JSONObject json) {
        while (wrapper.getChildCount() > 1) wrapper.removeViewAt(1);
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(true);
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setPadding(12, 8, 12, 12);
        scroll.addView(rows);
        wrapper.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        try {
            if ("standings".equals(mode)) renderStandingsRows(rows, json);
            else renderScoreRows(rows, json, "schedule".equals(mode));
            if (rows.getChildCount() == 0) addSportsEmpty(rows, "No " + label + " information was returned.");
        } catch (Exception e) {
            addSportsEmpty(rows, "The feed loaded but its format was unexpected.\n" + safeMessage(e));
        }
        activeInteractiveView = scroll;
        scroll.requestFocus();
    }

    private void renderScoreRows(LinearLayout rows, JSONObject json, boolean scheduleMode) throws Exception {
        JSONArray events = json.optJSONArray("events");
        if (events == null) return;
        int limit = Math.min(events.length(), 15);
        for (int i = 0; i < limit; i++) {
            JSONObject event = events.getJSONObject(i);
            JSONArray comps = event.getJSONArray("competitions");
            JSONObject competition = comps.getJSONObject(0);
            JSONArray competitors = competition.getJSONArray("competitors");
            if (competitors.length() < 2) continue;
            JSONObject a = competitors.getJSONObject(0);
            JSONObject b = competitors.getJSONObject(1);
            String aName = a.getJSONObject("team").optString("displayName", "Team");
            String bName = b.getJSONObject("team").optString("displayName", "Team");
            String aScore = a.optString("score", "-");
            String bScore = b.optString("score", "-");
            String state = competition.optJSONObject("status") != null ? competition.getJSONObject("status").getJSONObject("type").optString("shortDetail", "") : "";
            String center = scheduleMode ? state : aScore + "   —   " + bScore;
            addSportsCard(rows, aName, center, bName, state);
        }
    }

    private void renderStandingsRows(LinearLayout rows, JSONObject json) throws Exception {
        JSONObject childrenRoot = json;
        JSONArray children = childrenRoot.optJSONArray("children");
        if (children == null) {
            addSportsEmpty(rows, "Standings feed is unavailable for this league today.");
            return;
        }
        int rank = 1;
        for (int c = 0; c < children.length(); c++) {
            JSONObject group = children.getJSONObject(c);
            JSONObject standings = group.optJSONObject("standings");
            if (standings == null) continue;
            JSONArray entries = standings.optJSONArray("entries");
            if (entries == null) continue;
            for (int i = 0; i < entries.length() && rank <= 20; i++, rank++) {
                JSONObject entry = entries.getJSONObject(i);
                JSONObject team = entry.getJSONObject("team");
                String name = team.optString("displayName", "Team");
                String record = "";
                JSONArray stats = entry.optJSONArray("stats");
                if (stats != null) {
                    for (int s = 0; s < stats.length(); s++) {
                        JSONObject stat = stats.getJSONObject(s);
                        if ("overall".equals(stat.optString("name")) || "winPercent".equals(stat.optString("name"))) {
                            record = stat.optString("displayValue", record);
                        }
                    }
                }
                addSportsCard(rows, "#" + rank, name, record, isColorado(name) ? "COLORADO" : "");
            }
        }
    }

    private void addSportsCard(LinearLayout rows, String left, String center, String right, String detail) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(22, 12, 22, 12);
        row.setBackgroundColor(isColorado(left) || isColorado(center) || isColorado(right) ? Color.rgb(28, 69, 105) : CARD_2);

        TextView l = text(left, 19, TEXT);
        row.addView(l, new LinearLayout.LayoutParams(0, -1, 1.2f));
        TextView c = text(center, 23, ACCENT);
        c.setGravity(Gravity.CENTER);
        row.addView(c, new LinearLayout.LayoutParams(0, -1, 1f));
        TextView r = text(right + (detail.isEmpty() ? "" : "\n" + detail), 18, TEXT);
        r.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);
        row.addView(r, new LinearLayout.LayoutParams(0, -1, 1.2f));

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 72);
        lp.setMargins(0, 0, 0, 6);
        rows.addView(row, lp);
    }

    private void addSportsEmpty(LinearLayout rows, String message) {
        TextView empty = text(message, 22, MUTED);
        empty.setGravity(Gravity.CENTER);
        rows.addView(empty, new LinearLayout.LayoutParams(-1, 240));
    }

    private boolean isColorado(String value) {
        String s = value.toLowerCase(Locale.US);
        return s.contains("denver") || s.contains("colorado") || s.contains("avalanche") || s.contains("nuggets") || s.contains("broncos") || s.contains("rockies");
    }

    private void showClock() {
        ClockView clock = new ClockView(this);
        content.addView(clock);
        activeInteractiveView = clock;
        clock.start();
        activeStopper = clock::stop;
    }

    private JSONObject readJson(String endpoint) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("User-Agent", "K2FireHub/1.0");
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        return new JSONObject(sb.toString());
    }

    private String safeMessage(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private String formatDate(String iso) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            return new SimpleDateFormat("EEE, MMM d", Locale.US).format(date);
        } catch (Exception e) {
            return iso;
        }
    }

    private String clockPart(String value) {
        int t = value.indexOf('T');
        return t >= 0 ? value.substring(t + 1) : value;
    }

    private String weatherText(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Partly cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 67) return "Drizzle / rain";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Showers";
        if (code >= 85 && code <= 86) return "Snow showers";
        if (code >= 95) return "Thunderstorms";
        return "Mixed conditions";
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            View focused = getCurrentFocus();
            if (!navButtons.contains(focused)) {
                navButtons.get(selectedIndex).requestFocus();
                refreshNavigation();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }

    private static float clamp(float v, float min, float max) {
        return Math.max(min, Math.min(max, v));
    }

    public static class PongView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler h = new Handler(Looper.getMainLooper());
        private float playerY = 220, cpuY = 220, ballX = 500, ballY = 260, vx = 8, vy = 6;
        private int playerScore, cpuScore;
        private boolean running = true;
        private final Runnable tick = new Runnable() {
            @Override public void run() { step(); invalidate(); h.postDelayed(this, 16); }
        };

        public PongView(Activity a) { super(a); setFocusable(true); setFocusableInTouchMode(true); }
        void startLoop() { h.removeCallbacks(tick); h.post(tick); }
        void stopLoop() { h.removeCallbacks(tick); }

        @Override public boolean onKeyDown(int key, KeyEvent e) {
            if (key == KeyEvent.KEYCODE_DPAD_UP) { playerY -= 42; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN) { playerY += 42; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) { running = !running; return true; }
            return super.onKeyDown(key, e);
        }

        private void step() {
            if (!running) return;
            int w = Math.max(getWidth(), 1), ht = Math.max(getHeight(), 1);
            float ph = ht * .23f;
            playerY = clamp(playerY, 0, ht - ph);
            cpuY += (ballY - cpuY - ph / 2) * .075f;
            cpuY = clamp(cpuY, 0, ht - ph);
            ballX += vx; ballY += vy;
            if (ballY < 14 || ballY > ht - 14) vy *= -1;
            RectF ball = new RectF(ballX - 12, ballY - 12, ballX + 12, ballY + 12);
            RectF left = new RectF(28, playerY, 52, playerY + ph);
            RectF right = new RectF(w - 52, cpuY, w - 28, cpuY + ph);
            if (RectF.intersects(ball, left) && vx < 0) { vx = Math.abs(vx) + .35f; vy += (ballY - left.centerY()) / ph * 5; }
            if (RectF.intersects(ball, right) && vx > 0) { vx = -Math.abs(vx) - .35f; vy += (ballY - right.centerY()) / ph * 5; }
            if (ballX < -20) { cpuScore++; reset(w, ht, 1); }
            if (ballX > w + 20) { playerScore++; reset(w, ht, -1); }
        }

        private void reset(int w, int ht, int dir) { ballX = w / 2f; ballY = ht / 2f; vx = dir * 8; vy = 5; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), ht = getHeight();
            c.drawColor(BG);
            p.setColor(Color.rgb(30, 50, 82)); p.setStrokeWidth(4);
            for (int y = 10; y < ht; y += 36) c.drawLine(w / 2f, y, w / 2f, y + 20, p);
            p.setTextAlign(Paint.Align.CENTER); p.setTextSize(56); p.setColor(TEXT);
            c.drawText(playerScore + "    " + cpuScore, w / 2f, 66, p);
            float ph = ht * .23f;
            p.setColor(ACCENT); c.drawRoundRect(new RectF(28, playerY, 52, playerY + ph), 12, 12, p);
            p.setColor(TEXT); c.drawRoundRect(new RectF(w - 52, cpuY, w - 28, cpuY + ph), 12, 12, p);
            c.drawCircle(ballX, ballY, 13, p);
            if (!running) { p.setTextSize(32); p.setColor(MUTED); c.drawText("PAUSED", w / 2f, ht / 2f, p); }
        }
    }

    public static class BreakerView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler h = new Handler(Looper.getMainLooper());
        private final List<Brick> bricks = new ArrayList<>();
        private float paddleX, ballX, ballY, vx = 7, vy = -7;
        private boolean launched, paused, ocean;
        private int score, lives = 3, level = 1;
        private final Runnable tick = new Runnable() {
            @Override public void run() { step(); invalidate(); h.postDelayed(this, 16); }
        };

        public BreakerView(Activity a) { super(a); setFocusable(true); setFocusableInTouchMode(true); }
        void startLoop() { h.removeCallbacks(tick); h.post(tick); }
        void stopLoop() { h.removeCallbacks(tick); }

        @Override protected void onSizeChanged(int w, int ht, int ow, int oh) { paddleX = w / 2f; reset(w, ht); build(w); }
        private void build(int w) {
            bricks.clear(); int cols = 10, rows = Math.min(5 + level, 8); float gap = 8, side = 24;
            float bw = (w - side * 2 - gap * (cols - 1)) / cols, bh = 30;
            for (int r = 0; r < rows; r++) for (int col = 0; col < cols; col++) {
                float x = side + col * (bw + gap), y = 72 + r * (bh + gap);
                bricks.add(new Brick(new RectF(x, y, x + bw, y + bh), 1 + r / 2));
            }
        }

        @Override public boolean onKeyDown(int key, KeyEvent e) {
            if (key == KeyEvent.KEYCODE_DPAD_LEFT) { paddleX -= 55; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT) { paddleX += 55; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_UP) { ocean = !ocean; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) { if (!launched) launched = true; else paused = !paused; return true; }
            return super.onKeyDown(key, e);
        }

        private void step() {
            int w = Math.max(getWidth(), 1), ht = Math.max(getHeight(), 1); float pw = Math.max(130, w * .17f), py = ht - 52;
            paddleX = clamp(paddleX, pw / 2, w - pw / 2);
            if (!launched) { ballX = paddleX; ballY = py - 20; return; }
            if (paused) return;
            ballX += vx; ballY += vy;
            if (ballX < 11 || ballX > w - 11) vx *= -1;
            if (ballY < 11) vy = Math.abs(vy);
            RectF ball = new RectF(ballX - 10, ballY - 10, ballX + 10, ballY + 10);
            RectF paddle = new RectF(paddleX - pw / 2, py, paddleX + pw / 2, py + 18);
            if (RectF.intersects(ball, paddle) && vy > 0) { vy = -Math.abs(vy); vx += (ballX - paddleX) / (pw / 2) * 2.5f; }
            for (Brick b : bricks) if (b.alive && RectF.intersects(ball, b.rect)) { b.hits--; if (b.hits <= 0) { b.alive = false; score += 100; } else score += 25; vy *= -1; break; }
            boolean alive = false; for (Brick b : bricks) if (b.alive) { alive = true; break; }
            if (!alive) { level++; build(w); launched = false; }
            if (ballY > ht + 20) { lives--; launched = false; if (lives <= 0) { score = 0; lives = 3; level = 1; build(w); } reset(w, ht); }
        }

        private void reset(int w, int ht) { ballX = paddleX > 0 ? paddleX : w / 2f; ballY = ht - 76; vx = 7; vy = -7; }

        @Override protected void onDraw(Canvas c) {
            int w = getWidth(), ht = getHeight(); float pw = Math.max(130, w * .17f), py = ht - 52;
            c.drawColor(ocean ? Color.rgb(3, 30, 55) : Color.rgb(6, 38, 28));
            p.setTextAlign(Paint.Align.LEFT); p.setTextSize(25); p.setColor(TEXT);
            c.drawText((ocean ? "OCEAN" : "FOREST") + "   SCORE " + score + "   LIVES " + lives + "   LEVEL " + level, 18, 36, p);
            for (Brick b : bricks) if (b.alive) { p.setColor(ocean ? (b.hits > 1 ? Color.rgb(34, 211, 238) : Color.rgb(59, 130, 246)) : (b.hits > 1 ? Color.rgb(250, 204, 21) : Color.rgb(34, 197, 94))); c.drawRoundRect(b.rect, 7, 7, p); }
            p.setColor(ocean ? Color.rgb(103, 232, 249) : Color.rgb(167, 243, 208)); c.drawRoundRect(new RectF(paddleX - pw / 2, py, paddleX + pw / 2, py + 18), 10, 10, p);
            p.setColor(TEXT); c.drawCircle(ballX, ballY, 10, p);
            if (!launched || paused) { p.setTextAlign(Paint.Align.CENTER); p.setTextSize(32); c.drawText(!launched ? "PRESS SELECT TO LAUNCH" : "PAUSED", w / 2f, ht * .64f, p); }
        }
        private static class Brick { final RectF rect; int hits; boolean alive = true; Brick(RectF r, int h) { rect = r; hits = h; } }
    }

    public static class SnakeView extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Handler h = new Handler(Looper.getMainLooper());
        private final Random random = new Random();
        private final List<int[]> snake = new ArrayList<>();
        private int cols, rows, dx = 1, dy = 0, foodX, foodY, score, best;
        private boolean paused, gameOver;
        private final Runnable tick = new Runnable() {
            @Override public void run() { step(); invalidate(); h.postDelayed(this, Math.max(70, 150 - score * 3)); }
        };
        public SnakeView(Activity a) { super(a); setFocusable(true); setFocusableInTouchMode(true); }
        void startLoop() { h.removeCallbacks(tick); h.post(tick); }
        void stopLoop() { h.removeCallbacks(tick); }
        @Override protected void onSizeChanged(int w, int ht, int ow, int oh) { cols = Math.max(12, w / 32); rows = Math.max(10, ht / 32); restart(); }
        private void restart() { snake.clear(); snake.add(new int[]{cols / 2, rows / 2}); snake.add(new int[]{cols / 2 - 1, rows / 2}); dx = 1; dy = 0; score = 0; gameOver = false; placeFood(); }
        private void placeFood() { foodX = random.nextInt(Math.max(cols, 1)); foodY = random.nextInt(Math.max(rows, 1)); }
        @Override public boolean onKeyDown(int key, KeyEvent e) {
            if (key == KeyEvent.KEYCODE_DPAD_UP && dy != 1) { dx = 0; dy = -1; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_DOWN && dy != -1) { dx = 0; dy = 1; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_LEFT && dx != 1) { dx = -1; dy = 0; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_RIGHT && dx != -1) { dx = 1; dy = 0; return true; }
            if (key == KeyEvent.KEYCODE_DPAD_CENTER || key == KeyEvent.KEYCODE_ENTER) { if (gameOver) restart(); else paused = !paused; return true; }
            return super.onKeyDown(key, e);
        }
        private void step() {
            if (paused || gameOver || snake.isEmpty()) return;
            int[] head = snake.get(0); int nx = head[0] + dx, ny = head[1] + dy;
            if (nx < 0 || ny < 0 || nx >= cols || ny >= rows) { gameOver = true; best = Math.max(best, score); return; }
            for (int[] s : snake) if (s[0] == nx && s[1] == ny) { gameOver = true; best = Math.max(best, score); return; }
            snake.add(0, new int[]{nx, ny});
            if (nx == foodX && ny == foodY) { score++; placeFood(); } else snake.remove(snake.size() - 1);
        }
        @Override protected void onDraw(Canvas c) {
            c.drawColor(Color.rgb(4, 28, 24)); int cell = Math.min(getWidth() / Math.max(cols,1), getHeight() / Math.max(rows,1));
            p.setColor(Color.rgb(13, 53, 48)); for (int x = 0; x < getWidth(); x += cell) c.drawLine(x,0,x,getHeight(),p); for (int y=0;y<getHeight();y+=cell)c.drawLine(0,y,getWidth(),y,p);
            p.setColor(Color.rgb(248, 113, 113)); c.drawCircle(foodX * cell + cell/2f, foodY * cell + cell/2f, cell*.34f,p);
            for (int i=0;i<snake.size();i++){ int[] s=snake.get(i); p.setColor(i==0?Color.rgb(110,231,183):Color.rgb(52,211,153)); c.drawRoundRect(new RectF(s[0]*cell+2,s[1]*cell+2,(s[0]+1)*cell-2,(s[1]+1)*cell-2),7,7,p); }
            p.setColor(TEXT); p.setTextSize(25); p.setTextAlign(Paint.Align.LEFT); c.drawText("SCORE " + score + "   BEST " + best,16,32,p);
            if(paused||gameOver){p.setTextAlign(Paint.Align.CENTER);p.setTextSize(34);c.drawText(gameOver?"GAME OVER — SELECT TO RESTART":"PAUSED",getWidth()/2f,getHeight()/2f,p);}
        }
    }

    public static class Game2048View extends View {
        private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final Random random = new Random();
        private final int[][] board = new int[4][4];
        private int score;
        public Game2048View(Activity a) { super(a); setFocusable(true); setFocusableInTouchMode(true); restart(); }
        private void restart(){for(int r=0;r<4;r++)for(int c=0;c<4;c++)board[r][c]=0;score=0;addTile();addTile();invalidate();}
        private void addTile(){List<int[]> empty=new ArrayList<>();for(int r=0;r<4;r++)for(int c=0;c<4;c++)if(board[r][c]==0)empty.add(new int[]{r,c});if(!empty.isEmpty()){int[]q=empty.get(random.nextInt(empty.size()));board[q[0]][q[1]]=random.nextInt(10)==0?4:2;}}
        @Override public boolean onKeyDown(int key,KeyEvent e){boolean moved=false;if(key==KeyEvent.KEYCODE_DPAD_LEFT)moved=move(false,false);else if(key==KeyEvent.KEYCODE_DPAD_RIGHT)moved=move(false,true);else if(key==KeyEvent.KEYCODE_DPAD_UP)moved=move(true,false);else if(key==KeyEvent.KEYCODE_DPAD_DOWN)moved=move(true,true);else if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER){restart();return true;}else return super.onKeyDown(key,e);if(moved)addTile();invalidate();return true;}
        private boolean move(boolean vertical,boolean reverse){boolean changed=false;for(int line=0;line<4;line++){List<Integer>vals=new ArrayList<>();for(int i=0;i<4;i++){int idx=reverse?3-i:i;int v=vertical?board[idx][line]:board[line][idx];if(v!=0)vals.add(v);}for(int i=0;i<vals.size()-1;i++)if(vals.get(i).equals(vals.get(i+1))){int n=vals.get(i)*2;score+=n;vals.set(i,n);vals.remove(i+1);}for(int i=0;i<4;i++){int idx=reverse?3-i:i;int nv=i<vals.size()?vals.get(i):0;int ov=vertical?board[idx][line]:board[line][idx];if(ov!=nv)changed=true;if(vertical)board[idx][line]=nv;else board[line][idx]=nv;}}return changed;}
        @Override protected void onDraw(Canvas c){c.drawColor(Color.rgb(18,24,39));float size=Math.min(getWidth(),getHeight()-70)*.82f;float left=(getWidth()-size)/2f,top=58,gap=12,cell=(size-gap*5)/4f;p.setTextAlign(Paint.Align.CENTER);p.setColor(TEXT);p.setTextSize(28);c.drawText("SCORE  " + score,getWidth()/2f,36,p);for(int r=0;r<4;r++)for(int col=0;col<4;col++){float x=left+gap+col*(cell+gap),y=top+gap+r*(cell+gap);int v=board[r][col];p.setColor(v==0?Color.rgb(43,52,73):tileColor(v));c.drawRoundRect(new RectF(x,y,x+cell,y+cell),14,14,p);if(v>0){p.setColor(v>=8?Color.WHITE:Color.rgb(15,23,42));p.setTextSize(v>=1024?28:38);c.drawText(String.valueOf(v),x+cell/2,y+cell/2+13,p);}}}
        private int tileColor(int v){if(v<=2)return Color.rgb(226,232,240);if(v<=4)return Color.rgb(186,230,253);if(v<=8)return Color.rgb(125,211,252);if(v<=16)return Color.rgb(56,189,248);if(v<=64)return Color.rgb(34,211,238);if(v<=256)return Color.rgb(52,211,153);return Color.rgb(250,204,21);}
    }

    public static class MemoryView extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final Handler h=new Handler(Looper.getMainLooper());private final int[] cards=new int[16];private final boolean[] matched=new boolean[16];private int cursor,first=-1,moves,pairs;private boolean locked;
        public MemoryView(Activity a){super(a);setFocusable(true);setFocusableInTouchMode(true);restart();}
        private void restart(){List<Integer>v=new ArrayList<>();for(int i=1;i<=8;i++){v.add(i);v.add(i);}Collections.shuffle(v);for(int i=0;i<16;i++){cards[i]=v.get(i);matched[i]=false;}cursor=0;first=-1;moves=0;pairs=0;locked=false;invalidate();}
        @Override public boolean onKeyDown(int key,KeyEvent e){if(locked)return true;if(key==KeyEvent.KEYCODE_DPAD_LEFT)cursor=(cursor+15)%16;else if(key==KeyEvent.KEYCODE_DPAD_RIGHT)cursor=(cursor+1)%16;else if(key==KeyEvent.KEYCODE_DPAD_UP)cursor=(cursor+12)%16;else if(key==KeyEvent.KEYCODE_DPAD_DOWN)cursor=(cursor+4)%16;else if(key==KeyEvent.KEYCODE_DPAD_CENTER||key==KeyEvent.KEYCODE_ENTER){flip();return true;}else return super.onKeyDown(key,e);invalidate();return true;}
        private void flip(){if(matched[cursor]||cursor==first)return;if(first<0){first=cursor;invalidate();return;}moves++;int second=cursor;if(cards[first]==cards[second]){matched[first]=matched[second]=true;pairs++;first=-1;invalidate();}else{locked=true;invalidate();h.postDelayed(()->{first=-1;locked=false;invalidate();},850);}if(pairs==8)h.postDelayed(this::restart,2200);}
        @Override protected void onDraw(Canvas c){c.drawColor(Color.rgb(13,20,38));float size=Math.min(getWidth(),getHeight()-58)*.86f,left=(getWidth()-size)/2,top=48,gap=14,cell=(size-gap*5)/4;p.setTextAlign(Paint.Align.CENTER);p.setColor(TEXT);p.setTextSize(24);c.drawText("PAIRS " + pairs + "/8     MOVES " + moves,getWidth()/2f,30,p);for(int i=0;i<16;i++){int r=i/4,col=i%4;float x=left+gap+col*(cell+gap),y=top+gap+r*(cell+gap);boolean face=matched[i]||i==first||(locked&&i==cursor);p.setColor(i==cursor?FOCUS:(face?Color.rgb(56,189,248):Color.rgb(30,50,82)));c.drawRoundRect(new RectF(x,y,x+cell,y+cell),14,14,p);p.setColor(face?TEXT:MUTED);p.setTextSize(face?42:30);c.drawText(face?symbol(cards[i]):"◆",x+cell/2,y+cell/2+14,p);}}
        private String symbol(int n){String[]s={"","★","●","▲","■","♥","☀","☂","✦"};return s[n];}
    }

    public static class ClockView extends View {
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);private final Handler h=new Handler(Looper.getMainLooper());private final Runnable tick=new Runnable(){@Override public void run(){invalidate();h.postDelayed(this,1000);}};
        public ClockView(Activity a){super(a);setFocusable(true);setFocusableInTouchMode(true);}void start(){h.removeCallbacks(tick);h.post(tick);}void stop(){h.removeCallbacks(tick);}
        @Override protected void onDraw(Canvas c){c.drawColor(Color.rgb(4,12,28));Date now=new Date();String time=new SimpleDateFormat("h:mm",Locale.US).format(now),ampm=new SimpleDateFormat("a",Locale.US).format(now),date=new SimpleDateFormat("EEEE, MMMM d",Locale.US).format(now),seconds=new SimpleDateFormat(":ss",Locale.US).format(now);p.setTextAlign(Paint.Align.CENTER);p.setColor(TEXT);p.setTextSize(118);c.drawText(time,getWidth()/2f,getHeight()*.48f,p);p.setTextSize(34);p.setColor(ACCENT);c.drawText(seconds+"  "+ampm,getWidth()/2f,getHeight()*.58f,p);p.setTextSize(35);p.setColor(MUTED);c.drawText(date,getWidth()/2f,getHeight()*.72f,p);p.setTextSize(18);p.setColor(Color.rgb(71,85,105));c.drawText("PARKER, COLORADO  •  K2 FIRE HUB",getWidth()/2f,getHeight()*.86f,p);}
    }
}
