package com.k2fire.test;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.content.Context;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.net.URLEncoder;

public class LocationExplorerActivity extends Activity {
    private WebView map;
    private EditText search;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.rgb(5, 10, 24));
        root.setPadding(24, 18, 24, 18);

        TextView title = new TextView(this);
        title.setText("Location Explorer");
        title.setTextColor(Color.WHITE);
        title.setTextSize(28);
        root.addView(title, new LinearLayout.LayoutParams(-1, 48));

        LinearLayout controls = new LinearLayout(this);
        controls.setOrientation(LinearLayout.HORIZONTAL);
        controls.setPadding(0, 8, 0, 12);

        search = new EditText(this);
        search.setHint("Search a city, landmark, or address");
        search.setSingleLine(true);
        search.setTextColor(Color.WHITE);
        search.setHintTextColor(Color.rgb(148, 163, 184));
        search.setBackgroundColor(Color.rgb(25, 42, 75));
        search.setPadding(18, 0, 18, 0);
        controls.addView(search, new LinearLayout.LayoutParams(0, 58, 1));

        Button go = new Button(this);
        go.setText("Search");
        go.setTextSize(18);
        go.setAllCaps(false);
        go.setFocusable(true);
        go.setOnClickListener(v -> runSearch());
        LinearLayout.LayoutParams goLp = new LinearLayout.LayoutParams(180, 58);
        goLp.setMargins(12, 0, 0, 0);
        controls.addView(go, goLp);
        root.addView(controls, new LinearLayout.LayoutParams(-1, 78));

        TextView help = new TextView(this);
        help.setText("Select the search box for the Fire TV keyboard • Search opens the location on an interactive OpenStreetMap map • Back exits");
        help.setTextColor(Color.rgb(148, 163, 184));
        help.setTextSize(15);
        root.addView(help, new LinearLayout.LayoutParams(-1, 40));

        map = new WebView(this);
        map.setFocusable(true);
        map.setFocusableInTouchMode(true);
        map.setBackgroundColor(Color.rgb(5, 10, 24));
        WebSettings settings = map.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        map.setWebViewClient(new WebViewClient());
        map.setWebChromeClient(new WebChromeClient());
        root.addView(map, new LinearLayout.LayoutParams(-1, 0, 1));

        setContentView(root);
        loadMap(39.5186, -104.7614, "Parker, Colorado");
        search.requestFocus();
    }

    private void runSearch() {
        String query = search.getText().toString().trim();
        if (query.isEmpty()) return;
        try {
            String encoded = URLEncoder.encode(query, "UTF-8");
            String url = "https://www.openstreetmap.org/search?query=" + encoded;
            map.loadUrl(url);
            map.requestFocus();
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            if (imm != null) imm.hideSoftInputFromWindow(search.getWindowToken(), 0);
        } catch (Exception ignored) {
        }
    }

    private void loadMap(double lat, double lon, String label) {
        String html = "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1'>" +
                "<style>html,body,#map{height:100%;margin:0;background:#050a18} .label{position:absolute;z-index:9999;top:12px;left:12px;background:#111d37;color:white;padding:10px 14px;border-radius:10px;font:18px sans-serif}</style>" +
                "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'>" +
                "</head><body><div class='label'>" + label + "</div><div id='map'></div>" +
                "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script>" +
                "<script>var m=L.map('map',{zoomControl:true}).setView([" + lat + "," + lon + "],11);" +
                "L.tileLayer('https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'OpenStreetMap'}).addTo(m);" +
                "L.marker([" + lat + "," + lon + "]).addTo(m).bindPopup('" + label + "').openPopup();</script></body></html>";
        map.loadDataWithBaseURL("https://www.openstreetmap.org/", html, "text/html", "UTF-8", null);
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
            map.destroy();
        }
        super.onDestroy();
    }
}
