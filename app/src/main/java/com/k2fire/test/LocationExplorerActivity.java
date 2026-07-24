package com.k2fire.test;

import android.app.Activity;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.inputmethod.InputMethodManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;

public class LocationExplorerActivity extends Activity {
    private WebView map;
    private EditText search;
    private TextView status;
    private double latitude = 39.5186;
    private double longitude = -104.7614;
    private int zoom = 11;
    private String locationLabel = "Parker, Colorado";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(5, 10, 24));
        root.setPadding(28, 20, 28, 20);

        TextView title = new TextView(this);
        title.setText("K2 Location Explorer");
        title.setTextColor(Color.WHITE);
        title.setTextSize(29);
        root.addView(title, new LinearLayout.LayoutParams(-1, 48));

        status = new TextView(this);
        status.setText("Search any city, landmark, park, or address");
        status.setTextColor(Color.rgb(148, 163, 184));
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(status, new LinearLayout.LayoutParams(-1, 38));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setPadding(0, 8, 0, 12);

        search = new EditText(this);
        search.setHint("Search location");
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.rgb(148, 163, 184));
        search.setBackgroundColor(Color.rgb(25, 42, 75));
        search.setPadding(18, 0, 18, 0);
        search.setOnEditorActionListener((v, actionId, event) -> { runSearch(); return true; });
        controls.addView(search, new LinearLayout.LayoutParams(0, 60, 1));

        Button go = makeButton("Search");
        go.setOnClickListener(v -> runSearch());
        controls.addView(go, buttonParams(180));

        Button minus = makeButton("−");
        minus.setOnClickListener(v -> { zoom = Math.max(3, zoom - 1); renderMap(); });
        controls.addView(minus, buttonParams(88));

        Button plus = makeButton("+");
        plus.setOnClickListener(v -> { zoom = Math.min(18, zoom + 1); renderMap(); });
        controls.addView(plus, buttonParams(88));

        root.addView(controls, new LinearLayout.LayoutParams(-1, 82));

        map = new WebView(this);
        map.setFocusable(true);
        map.setFocusableInTouchMode(true);
        map.setBackgroundColor(Color.rgb(5, 10, 24));
        WebSettings settings = map.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        settings.setBuiltInZoomControls(false);
        map.setWebViewClient(new WebViewClient());
        root.addView(map, new LinearLayout.LayoutParams(-1, 0, 1));

        TextView help = new TextView(this);
        help.setText("Select search box: keyboard  •  Search: find place  •  +/−: zoom  •  Play/Pause: return to search  •  Back: exit");
        help.setTextColor(Color.rgb(148, 163, 184));
        help.setTextSize(14);
        help.setGravity(Gravity.CENTER_VERTICAL);
        root.addView(help, new LinearLayout.LayoutParams(-1, 38));

        setContentView(root);
        renderMap();
        search.requestFocus();
    }

    private Button makeButton(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextSize(18);
        button.setAllCaps(false);
        button.setFocusable(true);
        button.setTextColor(Color.WHITE);
        button.setBackgroundColor(Color.rgb(25, 42, 75));
        button.setOnFocusChangeListener((v, focused) -> {
            button.setBackgroundColor(focused ? Color.rgb(250, 204, 21) : Color.rgb(25, 42, 75));
            button.setTextColor(focused ? Color.rgb(5, 10, 24) : Color.WHITE);
        });
        return button;
    }

    private LinearLayout.LayoutParams buttonParams(int width) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(width, 60);
        lp.setMargins(12, 0, 0, 0);
        return lp;
    }

    private void runSearch() {
        String query = search.getText().toString().trim();
        if (query.isEmpty()) return;
        status.setText("Searching for “" + query + "”…");
        hideKeyboard();

        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                String encoded = URLEncoder.encode(query, "UTF-8");
                URL url = new URL("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=" + encoded);
                connection = (HttpURLConnection) url.openConnection();
                connection.setConnectTimeout(12000);
                connection.setReadTimeout(12000);
                connection.setRequestProperty("User-Agent", "K2FireHub/3.0 (personal Fire TV app)");
                BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) response.append(line);
                reader.close();

                JSONArray results = new JSONArray(response.toString());
                if (results.length() == 0) {
                    runOnUiThread(() -> status.setText("No matching location found. Try a city plus state."));
                    return;
                }

                JSONObject result = results.getJSONObject(0);
                double lat = result.getDouble("lat");
                double lon = result.getDouble("lon");
                String label = result.optString("display_name", query);
                runOnUiThread(() -> {
                    latitude = lat;
                    longitude = lon;
                    locationLabel = label;
                    zoom = 13;
                    status.setText(locationLabel);
                    renderMap();
                    map.requestFocus();
                });
            } catch (Exception error) {
                runOnUiThread(() -> status.setText("Search unavailable: " + safeMessage(error)));
            } finally {
                if (connection != null) connection.disconnect();
            }
        }).start();
    }

    private void renderMap() {
        double span = 180.0 / Math.pow(2, Math.max(1, zoom - 1));
        double west = longitude - span;
        double east = longitude + span;
        double south = latitude - span * 0.55;
        double north = latitude + span * 0.55;
        String url = "https://www.openstreetmap.org/export/embed.html?bbox=" + west + "%2C" + south + "%2C" + east + "%2C" + north + "&layer=mapnik&marker=" + latitude + "%2C" + longitude;
        map.loadUrl(url);
    }

    private void hideKeyboard() {
        InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
    }

    private String safeMessage(Exception error) {
        return error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
    }

    @Override
    public boolean dispatchKeyEvent(KeyEvent event) {
        if (event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) {
            search.requestFocus();
            return true;
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    protected void onDestroy() {
        if (map != null) {
            map.stopLoading();
            map.loadUrl("about:blank");
            map.destroy();
        }
        super.onDestroy();
    }
}
