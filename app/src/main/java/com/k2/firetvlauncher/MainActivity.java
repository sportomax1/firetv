package com.k2.firetvlauncher;

import android.app.Activity;
import android.os.Bundle;
import android.content.Intent;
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
    private String iconData(Drawable drawable) {
        if (drawable == null) return null;
        try {
            final int size = 96;
            Bitmap bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bitmap);
            drawable.setBounds(0, 0, size, size);
            drawable.draw(canvas);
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
                    String icon = iconData(app.getValue().loadIcon(pm));
                    if (icon != null) obj.put("icon", icon);
                    out.put(obj); } catch(Exception ignored){}
            }
            return out.toString();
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
