package com.k2.firetvlauncher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
import android.provider.Settings;
import android.graphics.Rect;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.JavascriptInterface;
import android.view.KeyEvent;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.util.Base64;
import java.io.ByteArrayOutputStream;

public class MainActivity extends Activity {
    private WebView web;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.BLACK);
        getWindow().setNavigationBarColor(Color.BLACK);
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(10,16,30));
        web.getSettings().setJavaScriptEnabled(true);
        web.getSettings().setDomStorageEnabled(true);
        web.getSettings().setAllowFileAccess(true);
        web.addJavascriptInterface(new Bridge(), "K2Native");
        web.setWebViewClient(new WebViewClient());
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }
    @Override protected void onResume() {
        super.onResume();
        if (web != null) web.evaluateJavascript("if(window.k2Refresh) window.k2Refresh()", null);
    }

    private String iconData(Drawable drawable, int maxWidth, int maxHeight) {
        if (drawable == null) return null;
        try {
            int sourceWidth = drawable.getIntrinsicWidth();
            int sourceHeight = drawable.getIntrinsicHeight();
            if (sourceWidth <= 0 || sourceHeight <= 0) { sourceWidth = maxWidth; sourceHeight = maxHeight; }
            float scale = Math.min((float) maxWidth / sourceWidth, (float) maxHeight / sourceHeight);
            int width = Math.max(1, Math.round(sourceWidth * scale));
            int height = Math.max(1, Math.round(sourceHeight * scale));
            Bitmap bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            Rect original = new Rect(drawable.getBounds());
            drawable.setBounds(0, 0, width, height);
            drawable.draw(canvas);
            drawable.setBounds(original);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, bytes);
            String result = "data:image/png;base64," + Base64.encodeToString(bytes.toByteArray(), Base64.NO_WRAP);
            bitmap.recycle();
            bytes.close();
            return result;
        } catch (Exception ignored) { return null; }
    }
    public class Bridge {
        @JavascriptInterface public String getApps() {
            JSONArray out = new JSONArray();
            PackageManager pm = getPackageManager();
            Map<String,ResolveInfo> apps = new TreeMap<>();
            for (String category : new String[]{Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER}) {
                Intent intent = new Intent(Intent.ACTION_MAIN);
                intent.addCategory(category);
                List<ResolveInfo> found = pm.queryIntentActivities(intent, 0);
                for (ResolveInfo info : found) {
                    if (info.activityInfo == null) continue;
                    String pkg = info.activityInfo.packageName;
                    if (pkg.equals(getPackageName())) continue;
                    if (!apps.containsKey(pkg) || category.equals(Intent.CATEGORY_LEANBACK_LAUNCHER)) apps.put(pkg, info);
                }
            }
            for (Map.Entry<String,ResolveInfo> app : apps.entrySet()) {
                JSONObject obj = new JSONObject();
                try { obj.put("package",app.getKey()); obj.put("name",String.valueOf(app.getValue().loadLabel(pm)));
                    String icon = iconData(app.getValue().loadIcon(pm), 192, 192);
                    if (icon != null) obj.put("icon", icon);
                    try {
                        String banner = iconData(app.getValue().activityInfo.loadBanner(pm), 400, 225);
                        if (banner != null) obj.put("banner", banner);
                    } catch (Exception ignored) { }
                    
                    out.put(obj); } catch(Exception ignored){}
            }
            return out.toString();
        }
        @JavascriptInterface public String shortcutStatus() {
            JSONObject state = new JSONObject();
            try {
                state.put("connected", HomeDoublePressService.connected);
                state.put("pressCount", HomeDoublePressService.homePressCount);
                state.put("lastResult", HomeDoublePressService.lastResult);
            } catch (Exception ignored) { }
            return state.toString();
        }
        @JavascriptInterface public void openAccessibilitySettings() {
            runOnUiThread(() -> {
                try { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
                catch (Exception e) {
                    web.evaluateJavascript("alert('Open Fire TV Settings > Accessibility and enable K2 Double Home Shortcut if listed.')", null);
                }
            });
        }
        @JavascriptInterface public boolean launch(String pkg) {
            try {
                PackageManager pm = getPackageManager();
                Intent intent = pm.getLeanbackLaunchIntentForPackage(pkg);
                if (intent == null) intent = pm.getLaunchIntentForPackage(pkg);
                if (intent == null) return false;
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                final Intent launchIntent = intent;
                runOnUiThread(() -> { try { startActivity(launchIntent); } catch(Exception e) { web.evaluateJavascript("alert('Unable to open this app')", null); } });
                return true;
            } catch(Exception e) { return false; }
        }
    }
    @Override public boolean onKeyDown(int keyCode, KeyEvent event) {
        if (keyCode == KeyEvent.KEYCODE_BACK) {
            web.evaluateJavascript("window.k2Back ? window.k2Back() : false", value -> { if (!"true".equals(value)) MainActivity.super.onBackPressed(); });
            return true;
        }
        return super.onKeyDown(keyCode,event);
    }
}
