package com.k2fire.test;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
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
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class FireTvHubActivity extends Activity {
    private static final int BG = Color.rgb(4, 10, 24);
    private static final int NAV = Color.rgb(10, 20, 42);
    private static final int CARD = Color.rgb(18, 34, 62);
    private static final int CARD_ALT = Color.rgb(24, 44, 78);
    private static final int TEXT = Color.WHITE;
    private static final int MUTED = Color.rgb(170, 186, 208);
    private static final int ACCENT = Color.rgb(45, 210, 255);
    private static final int FOCUS = Color.rgb(255, 205, 40);

    private final Handler main = new Handler(Looper.getMainLooper());
    private final List<Button> navButtons = new ArrayList<>();
    private FrameLayout content;
    private TextView title;
    private TextView subtitle;
    private ScrollView navScroll;
    private int selectedIndex = 0;
    private View activeView;

    private final String[] labels = {
            "Pong", "Brick Breaker", "Snake", "Weather", "Live Scores",
            "Standings", "Schedule", "2048", "Memory", "Clock", "Map Explorer"
    };

    private final String[] titles = {
            "Pong Arena", "Brick Breaker", "Neon Snake", "Parker Weather",
            "Live Sports Scores", "League Standings", "Sports Schedule",
            "K2 2048", "Memory Match", "Clock Dashboard", "Map Explorer"
    };

    private final String[] subtitles = {
            "Classic paddle action tuned for the Fire TV remote",
            "Clear every tile with smooth remote controls",
            "Grow, accelerate, and chase a new high score",
            "Live seven-day forecast for Parker, Colorado",
            "Current scoreboards across major North American leagues",
            "Quick league tables with Colorado teams highlighted",
            "Upcoming games with readable start times and status",
            "Combine matching tiles with directional controls",
            "Flip pairs and clear the board in as few moves as possible",
            "A clean living-room clock and ambient display",
            "Search any city, landmark, or address with the Fire TV keyboard"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
        openModule(0, false);
    }

    private void buildUi() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.HORIZONTAL);
        root.setPadding(34, 28, 34, 30);
        root.setBackgroundColor(BG);
        setContentView(root);

        LinearLayout rail = new LinearLayout(this);
        rail.setOrientation(LinearLayout.VERTICAL);
        rail.setPadding(22, 14, 18, 14);
        rail.setBackgroundColor(NAV);
        root.addView(rail, new LinearLayout.LayoutParams(300, -1));

        TextView brand = makeText("▲  K2 FIRE HUB", 25, TEXT);
        brand.setGravity(Gravity.CENTER_VERTICAL);
        rail.addView(brand, new LinearLayout.LayoutParams(-1, 48));

        TextView tagline = makeText("TV APPS & GAMES", 13, ACCENT);
        tagline.setGravity(Gravity.CENTER_VERTICAL);
        rail.addView(tagline, new LinearLayout.LayoutParams(-1, 30));

        View divider = new View(this);
        divider.setBackgroundColor(Color.rgb(35, 63, 100));
        LinearLayout.LayoutParams divLp = new LinearLayout.LayoutParams(-1, 2);
        divLp.setMargins(0, 6, 0, 10);
        rail.addView(divider, divLp);

        navScroll = new ScrollView(this);
        navScroll.setFillViewport(true);
        navScroll.setVerticalScrollBarEnabled(true);
        LinearLayout navList = new LinearLayout(this);
        navList.setOrientation(LinearLayout.VERTICAL);
        navScroll.addView(navList);
        rail.addView(navScroll, new LinearLayout.LayoutParams(-1, 0, 1));

        for (int i = 0; i < labels.length; i++) {
            final int index = i;
            Button b = new Button(this);
            b.setText(labels[i]);
            b.setTextSize(17);
            b.setAllCaps(false);
            b.setGravity(Gravity.LEFT | Gravity.CENTER_VERTICAL);
            b.setPadding(18, 0, 10, 0);
            b.setTextColor(TEXT);
            b.setBackgroundColor(Color.TRANSPARENT);
            b.setFocusable(true);
            b.setOnClickListener(v -> openModule(index, true));
            b.setOnFocusChangeListener((v, focused) -> {
                v.animate().scaleX(focused ? 1.04f : 1f).scaleY(focused ? 1.04f : 1f).setDuration(120).start();
                refreshNav();
                if (focused) navScroll.smoothScrollTo(0, Math.max(0, v.getTop() - 110));
            });
            navButtons.add(b);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 48);
            lp.setMargins(0, 2, 0, 2);
            navList.addView(b, lp);
        }

        LinearLayout stage = new LinearLayout(this);
        stage.setOrientation(LinearLayout.VERTICAL);
        stage.setPadding(30, 18, 28, 18);
        root.addView(stage, new LinearLayout.LayoutParams(0, -1, 1));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.VERTICAL);
        header.setPadding(0, 4, 0, 6);
        stage.addView(header, new LinearLayout.LayoutParams(-1, 92));

        title = makeText("", 27, TEXT);
        title.setGravity(Gravity.CENTER_VERTICAL);
        subtitle = makeText("", 16, MUTED);
        subtitle.setGravity(Gravity.CENTER_VERTICAL);
        header.addView(title, new LinearLayout.LayoutParams(-1, 46));
        header.addView(subtitle, new LinearLayout.LayoutParams(-1, 36));

        content = new FrameLayout(this);
        content.setBackgroundColor(CARD);
        stage.addView(content, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView footer = makeText("D-pad Navigate   •   Select Open   •   Back Menu   •   Rewind/Forward Change Date", 14, MUTED);
        footer.setGravity(Gravity.CENTER_VERTICAL);
        footer.setPadding(0, 7, 0, 0);
        stage.addView(footer, new LinearLayout.LayoutParams(-1, 42));
    }

    private TextView makeText(String value, float size, int color) {
        TextView tv = new TextView(this);
        tv.setText(value);
        tv.setTextSize(size);
        tv.setTextColor(color);
        return tv;
    }

    private void refreshNav() {
        for (int i = 0; i < navButtons.size(); i++) {
            Button b = navButtons.get(i);
            boolean focused = b.isFocused();
            boolean selected = i == selectedIndex;
            b.setBackgroundColor(focused ? FOCUS : (selected ? CARD_ALT : Color.TRANSPARENT));
            b.setTextColor(focused ? BG : (selected ? ACCENT : TEXT));
        }
    }

    private void openModule(int index, boolean enter) {
        selectedIndex = index;
        content.removeAllViews();
        activeView = null;
        title.setText(titles[index]);
        subtitle.setText(subtitles[index]);
        refreshNav();

        switch (index) {
            case 0: showExistingView(new MainActivity.PongView(this)); break;
            case 1: showExistingView(new MainActivity.BreakerView(this)); break;
            case 2: showExistingView(new MainActivity.SnakeView(this)); break;
            case 3: showWeather(); break;
            case 4: showSports("scores"); break;
            case 5: showSports("standings"); break;
            case 6: showSports("schedule"); break;
            case 7: showExistingView(new MainActivity.Game2048View(this)); break;
            case 8: showExistingView(new MainActivity.MemoryView(this)); break;
            case 9: showExistingView(new MainActivity.ClockView(this)); break;
            case 10:
                startActivity(new Intent(this, LocationExplorerActivity.class));
                navButtons.get(index).requestFocus();
                return;
        }

        if (enter && activeView != null) activeView.requestFocus();
        else navButtons.get(index).requestFocus();
    }

    private void showExistingView(View view) {
        content.addView(view, new FrameLayout.LayoutParams(-1, -1));
        activeView = view;
        if (view instanceof MainActivity.PongView) ((MainActivity.PongView) view).startLoop();
        if (view instanceof MainActivity.BreakerView) ((MainActivity.BreakerView) view).startLoop();
        if (view instanceof MainActivity.SnakeView) ((MainActivity.SnakeView) view).startLoop();
        if (view instanceof MainActivity.ClockView) ((MainActivity.ClockView) view).start();
    }

    private void showWeather() {
        TextView loading = makeText("Loading Parker forecast…", 22, TEXT);
        loading.setGravity(Gravity.CENTER);
        loading.setFocusable(true);
        content.addView(loading);
        activeView = loading;

        new Thread(() -> {
            try {
                JSONObject json = readJson("https://api.open-meteo.com/v1/forecast?latitude=39.5186&longitude=-104.7614&current=temperature_2m,apparent_temperature,weather_code,wind_speed_10m&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&temperature_unit=fahrenheit&wind_speed_unit=mph&timezone=America%2FDenver&forecast_days=7");
                main.post(() -> renderWeather(json));
            } catch (Exception e) {
                main.post(() -> loading.setText("Weather unavailable\n" + safe(e)));
            }
        }).start();
    }

    private void renderWeather(JSONObject json) {
        content.removeAllViews();
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(14, 12, 14, 12);
        content.addView(wrap);

        try {
            JSONObject current = json.getJSONObject("current");
            JSONObject daily = json.getJSONObject("daily");

            TextView hero = makeText(Math.round(current.getDouble("temperature_2m")) + "°   " +
                    weatherText(current.getInt("weather_code")) + "   •   Feels " +
                    Math.round(current.getDouble("apparent_temperature")) + "°   •   Wind " +
                    Math.round(current.getDouble("wind_speed_10m")) + " mph", 27, TEXT);
            hero.setGravity(Gravity.CENTER_VERTICAL);
            hero.setPadding(18, 12, 18, 12);
            hero.setBackgroundColor(CARD_ALT);
            wrap.addView(hero, new LinearLayout.LayoutParams(-1, 72));

            ScrollView scroll = new ScrollView(this);
            scroll.setFocusable(true);
            LinearLayout rows = new LinearLayout(this);
            rows.setOrientation(LinearLayout.VERTICAL);
            rows.setPadding(0, 8, 0, 0);
            scroll.addView(rows);
            wrap.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

            JSONArray dates = daily.getJSONArray("time");
            JSONArray codes = daily.getJSONArray("weather_code");
            JSONArray highs = daily.getJSONArray("temperature_2m_max");
            JSONArray lows = daily.getJSONArray("temperature_2m_min");
            JSONArray rain = daily.getJSONArray("precipitation_probability_max");

            for (int i = 0; i < dates.length(); i++) {
                String line = formatDate(dates.getString(i)) + "   •   " + weatherText(codes.getInt(i)) +
                        "   •   " + Math.round(highs.getDouble(i)) + "° / " + Math.round(lows.getDouble(i)) +
                        "   •   Rain " + rain.getInt(i) + "%";
                TextView row = makeText(line, 19, i == 0 ? ACCENT : TEXT);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(20, 0, 20, 0);
                row.setBackgroundColor(i % 2 == 0 ? CARD : CARD_ALT);
                rows.addView(row, new LinearLayout.LayoutParams(-1, 62));
            }
            activeView = scroll;
            scroll.requestFocus();
        } catch (Exception e) {
            TextView error = makeText("Weather data error\n" + safe(e), 21, TEXT);
            error.setGravity(Gravity.CENTER);
            wrap.addView(error, new LinearLayout.LayoutParams(-1, -1));
        }
    }

    private void showSports(String mode) {
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setOrientation(LinearLayout.VERTICAL);
        wrapper.setPadding(12, 10, 12, 10);
        content.addView(wrapper);

        LinearLayout leagueBar = new LinearLayout(this);
        leagueBar.setOrientation(LinearLayout.HORIZONTAL);
        wrapper.addView(leagueBar, new LinearLayout.LayoutParams(-1, 64));

        String[][] leagues = {
                {"NFL", "football", "nfl"}, {"NBA", "basketball", "nba"},
                {"NHL", "hockey", "nhl"}, {"MLB", "baseball", "mlb"}
        };

        for (String[] league : leagues) {
            Button b = new Button(this);
            b.setText(league[0]);
            b.setTextSize(19);
            b.setAllCaps(false);
            b.setTextColor(TEXT);
            b.setBackgroundColor(CARD_ALT);
            b.setGravity(Gravity.CENTER);
            b.setFocusable(true);
            b.setOnFocusChangeListener((v, f) -> {
                b.setBackgroundColor(f ? FOCUS : CARD_ALT);
                b.setTextColor(f ? BG : TEXT);
                b.animate().scaleX(f ? 1.04f : 1f).scaleY(f ? 1.04f : 1f).setDuration(100).start();
            });
            b.setOnClickListener(v -> loadSports(wrapper, league[0], league[1], league[2], mode));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -1, 1);
            lp.setMargins(6, 0, 6, 0);
            leagueBar.addView(b, lp);
        }

        TextView prompt = makeText("Choose a league.", 22, MUTED);
        prompt.setGravity(Gravity.CENTER);
        wrapper.addView(prompt, new LinearLayout.LayoutParams(-1, 0, 1));
        activeView = leagueBar.getChildAt(0);
        leagueBar.getChildAt(0).requestFocus();
    }

    private void loadSports(LinearLayout wrapper, String label, String sport, String league, String mode) {
        while (wrapper.getChildCount() > 1) wrapper.removeViewAt(1);
        TextView loading = makeText("Loading " + label + "…", 22, TEXT);
        loading.setGravity(Gravity.CENTER);
        wrapper.addView(loading, new LinearLayout.LayoutParams(-1, 0, 1));

        String endpoint = "standings".equals(mode)
                ? "https://site.api.espn.com/apis/v2/sports/" + sport + "/" + league + "/standings"
                : "https://site.api.espn.com/apis/site/v2/sports/" + sport + "/" + league + "/scoreboard";

        new Thread(() -> {
            try {
                JSONObject json = readJson(endpoint);
                main.post(() -> renderSports(wrapper, label, mode, json));
            } catch (Exception e) {
                main.post(() -> loading.setText("Could not load " + label + "\n" + safe(e)));
            }
        }).start();
    }

    private void renderSports(LinearLayout wrapper, String label, String mode, JSONObject json) {
        while (wrapper.getChildCount() > 1) wrapper.removeViewAt(1);
        ScrollView scroll = new ScrollView(this);
        scroll.setFocusable(true);
        LinearLayout rows = new LinearLayout(this);
        rows.setOrientation(LinearLayout.VERTICAL);
        rows.setPadding(4, 8, 4, 8);
        scroll.addView(rows);
        wrapper.addView(scroll, new LinearLayout.LayoutParams(-1, 0, 1));

        try {
            if ("standings".equals(mode)) renderStandings(rows, json);
            else renderGames(rows, json, "schedule".equals(mode));
            if (rows.getChildCount() == 0) addEmpty(rows, "No " + label + " information returned.");
        } catch (Exception e) {
            addEmpty(rows, "Feed format error\n" + safe(e));
        }
        activeView = scroll;
        scroll.requestFocus();
    }

    private void renderGames(LinearLayout rows, JSONObject json, boolean scheduleOnly) throws Exception {
        JSONArray events = json.optJSONArray("events");
        if (events == null) return;

        for (int i = 0; i < Math.min(events.length(), 20); i++) {
            JSONObject event = events.getJSONObject(i);
            JSONObject competition = event.getJSONArray("competitions").getJSONObject(0);
            JSONArray competitors = competition.getJSONArray("competitors");
            if (competitors.length() < 2) continue;

            JSONObject a = competitors.getJSONObject(0);
            JSONObject b = competitors.getJSONObject(1);
            String aName = a.getJSONObject("team").optString("displayName", "Team");
            String bName = b.getJSONObject("team").optString("displayName", "Team");

            JSONObject statusType = competition.optJSONObject("status") != null
                    ? competition.getJSONObject("status").optJSONObject("type") : null;
            String state = statusType == null ? "" : statusType.optString("state", "");
            String detail = statusType == null ? "" : statusType.optString("shortDetail", "");
            boolean pre = "pre".equalsIgnoreCase(state);

            String center;
            if (scheduleOnly || pre) {
                center = detail.isEmpty() ? formatGameTime(event.optString("date", "")) : detail;
            } else {
                center = a.optString("score", "-") + "  —  " + b.optString("score", "-");
            }
            addGameRow(rows, aName, center, bName, detail, i);
        }
    }

    private void renderStandings(LinearLayout rows, JSONObject json) throws Exception {
        JSONArray children = json.optJSONArray("children");
        if (children == null) return;
        int rank = 1;
        for (int c = 0; c < children.length() && rank <= 24; c++) {
            JSONObject standings = children.getJSONObject(c).optJSONObject("standings");
            if (standings == null) continue;
            JSONArray entries = standings.optJSONArray("entries");
            if (entries == null) continue;
            for (int i = 0; i < entries.length() && rank <= 24; i++, rank++) {
                JSONObject entry = entries.getJSONObject(i);
                String name = entry.getJSONObject("team").optString("displayName", "Team");
                String record = "";
                JSONArray stats = entry.optJSONArray("stats");
                if (stats != null) {
                    for (int s = 0; s < stats.length(); s++) {
                        JSONObject stat = stats.getJSONObject(s);
                        if ("overall".equals(stat.optString("name"))) {
                            record = stat.optString("displayValue", "");
                            break;
                        }
                    }
                }
                addGameRow(rows, "#" + rank, name, record, isColorado(name) ? "COLORADO" : "", rank);
            }
        }
    }

    private void addGameRow(LinearLayout rows, String left, String center, String right, String detail, int index) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(18, 6, 18, 6);
        boolean colorado = isColorado(left) || isColorado(center) || isColorado(right);
        row.setBackgroundColor(colorado ? Color.rgb(25, 76, 120) : (index % 2 == 0 ? CARD : CARD_ALT));

        TextView l = makeText(left, 18, TEXT);
        TextView c = makeText(center, 21, ACCENT);
        TextView r = makeText(right + (detail.isEmpty() ? "" : "\n" + detail), 17, TEXT);
        c.setGravity(Gravity.CENTER);
        r.setGravity(Gravity.RIGHT | Gravity.CENTER_VERTICAL);

        row.addView(l, new LinearLayout.LayoutParams(0, -1, 1.25f));
        row.addView(c, new LinearLayout.LayoutParams(0, -1, .9f));
        row.addView(r, new LinearLayout.LayoutParams(0, -1, 1.25f));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, 64);
        lp.setMargins(0, 0, 0, 4);
        rows.addView(row, lp);
    }

    private void addEmpty(LinearLayout rows, String message) {
        TextView t = makeText(message, 21, MUTED);
        t.setGravity(Gravity.CENTER);
        rows.addView(t, new LinearLayout.LayoutParams(-1, 220));
    }

    private JSONObject readJson(String endpoint) throws Exception {
        HttpURLConnection conn = (HttpURLConnection) new URL(endpoint).openConnection();
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(12000);
        conn.setRequestProperty("User-Agent", "K2FireHub/4.0");
        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
        StringBuilder sb = new StringBuilder();
        String line;
        while ((line = reader.readLine()) != null) sb.append(line);
        reader.close();
        return new JSONObject(sb.toString());
    }

    private String safe(Exception e) {
        return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
    }

    private boolean isColorado(String value) {
        String s = value.toLowerCase(Locale.US);
        return s.contains("denver") || s.contains("colorado") || s.contains("avalanche") ||
                s.contains("nuggets") || s.contains("broncos") || s.contains("rockies");
    }

    private String weatherText(int code) {
        if (code == 0) return "Clear";
        if (code <= 3) return "Partly cloudy";
        if (code == 45 || code == 48) return "Fog";
        if (code >= 51 && code <= 67) return "Rain";
        if (code >= 71 && code <= 77) return "Snow";
        if (code >= 80 && code <= 82) return "Showers";
        if (code >= 95) return "Thunderstorms";
        return "Mixed";
    }

    private String formatDate(String iso) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(iso);
            return new SimpleDateFormat("EEE, MMM d", Locale.US).format(date);
        } catch (Exception e) {
            return iso;
        }
    }

    private String formatGameTime(String iso) {
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm'Z'", Locale.US).parse(iso);
            return new SimpleDateFormat("EEE h:mm a", Locale.US).format(date);
        } catch (Exception e) {
            return iso;
        }
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_BACK) {
            View focused = getCurrentFocus();
            if (!navButtons.contains(focused)) {
                navButtons.get(selectedIndex).requestFocus();
                refreshNav();
                return true;
            }
        }
        return super.dispatchKeyEvent(event);
    }
}
