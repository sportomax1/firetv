package com.k2.firetvoverlay;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.PixelFormat;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.Gravity;
import android.view.WindowManager;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class OverlayReceiver extends BroadcastReceiver {
    public static final String SHOW = "com.k2.firetvoverlay.SHOW";
    public static final String HIDE = "com.k2.firetvoverlay.HIDE";
    private static final String TAG = "K2Overlay";
    private static final long PREPARE_MS=2200, VISIBLE_MS=5000;
    private static Session active;

    @Override public void onReceive(Context context, Intent intent) {
        String action = intent.getAction();
        if (HIDE.equals(action)) {
            if (active!=null) active.close();
            return;
        }
        if (!SHOW.equals(action)) return;
        if (!Settings.canDrawOverlays(context)) {
            Log.w(TAG,"Overlay permission missing. Grant SYSTEM_ALERT_WINDOW using adb appops.");
            setResultCode(1);
            return;
        }
        if (active!=null) active.close();
        Session session = new Session(context.getApplicationContext(), goAsync());
        active=session;
        session.start();
    }

    private static final class Session {
        private final Context context;
        private final PendingResult pending;
        private final Handler main = new Handler(Looper.getMainLooper());
        private final ExecutorService io = Executors.newFixedThreadPool(4);
        private final WindowManager wm;
        private OverlayCard card;
        private OverlayData.Weather weather;
        private OverlayData.Game game;
        private Bitmap firstLogo,secondLogo;
        private boolean weatherDone,gameDone,closed,shown;
        Session(Context context,PendingResult pending) {
            this.context=context;
            this.pending=pending;
            wm=(WindowManager)context.getSystemService(Context.WINDOW_SERVICE);
        }
        void start() {
            main.postDelayed(this::show, PREPARE_MS);
            io.execute(()->{
                OverlayData.Weather result=null;
                try { result=OverlayData.parseWeather(json(OverlayData.WEATHER_URL)); }
                catch(Exception e) { Log.w(TAG,"Weather unavailable",e); }
                final OverlayData.Weather data=result;
                main.post(()->{
                    if(closed)return;
                    weather=data; weatherDone=true; update(); maybeShow();
                });
            });
            io.execute(()->{
                OverlayData.Game result=null;
                try { result=OverlayData.parseGame(json(OverlayData.scoreboardUrl(new Date())),new Date()); }
                catch(Exception e) { Log.w(TAG,"ESPN unavailable",e); }
                final OverlayData.Game data=result;
                main.post(()->{
                    if(closed)return;
                    game=data; gameDone=true;
                    if(data!=null) {
                        if(data.first!=null) fetchLogo(data.first,true);
                        if(data.second!=null) fetchLogo(data.second,false);
                    }
                    update(); maybeShow();
                });
            });
        }
        void fetchLogo(OverlayData.Team team,boolean first) {
            io.execute(()->{
                Bitmap result=null;
                try {
                    byte[] bytes=download(team.logo,1024*1024,true);
                    BitmapFactory.Options options=new BitmapFactory.Options();
                    options.inJustDecodeBounds=true;
                    BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                    if(options.outWidth<=0||options.outHeight<=0||options.outWidth>2048||options.outHeight>2048)
                        throw new IllegalArgumentException("Invalid logo size");
                    options.inJustDecodeBounds=false;
                    options.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(options.outWidth,options.outHeight)/128));
                    result=BitmapFactory.decodeByteArray(bytes,0,bytes.length,options);
                } catch(Exception e) { Log.w(TAG,"Logo unavailable for "+team.abbreviation); }
                final Bitmap data=result;
                main.post(()->{
                    if(closed) {if(data!=null)data.recycle();return;}
                    if(first)firstLogo=data;else secondLogo=data;
                    update();
                });
            });
        }
        void maybeShow() {
            if(weatherDone&&gameDone)show();
        }
        void show() {
            if(closed||shown)return;
            try {
                DisplayMetrics display=new DisplayMetrics();
                wm.getDefaultDisplay().getRealMetrics(display);
                int width=Math.round(display.widthPixels*0.22f);
                int height=Math.round(width*0.71f);
                int type=Build.VERSION.SDK_INT>=26 ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                    : WindowManager.LayoutParams.TYPE_PHONE;
                WindowManager.LayoutParams params=new WindowManager.LayoutParams(width,height,type,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                    |WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
                params.gravity=Gravity.BOTTOM|Gravity.RIGHT;
                params.x=Math.round(display.widthPixels*0.025f);
                params.y=Math.round(display.heightPixels*0.035f);
                params.alpha=0.8f;
                params.setTitle("K2 Overlay");
                card=new OverlayCard(context);
                update();
                wm.addView(card,params);
                shown=true;
                main.postDelayed(this::close,VISIBLE_MS);
                Log.i(TAG,"Overlay shown; auto-dismiss in 5000 ms");
            } catch(RuntimeException e) {
                Log.e(TAG,"Could not attach overlay window",e);
                close();
            }
        }
        void update() {
            if(card!=null)card.update(weather,weatherDone,game,gameDone,firstLogo,secondLogo);
        }
        void close() {
            if(closed)return;
            closed=true;
            main.removeCallbacksAndMessages(null);
            if(card!=null) {
                try { if(shown)wm.removeViewImmediate(card); }
                catch(RuntimeException e) { Log.w(TAG,"Overlay removal",e); }
                card=null;
            }
            io.shutdownNow();
            if(firstLogo!=null)firstLogo.recycle();
            if(secondLogo!=null)secondLogo.recycle();
            if(active==this)active=null;
            pending.finish();
            Log.i(TAG,"Overlay dismissed");
        }
    }

    private static JSONObject json(String url) throws Exception {
        return new JSONObject(new String(download(url,2*1024*1024,false), StandardCharsets.UTF_8));
    }
    private static byte[] download(String address,int limit,boolean logo) throws Exception {
        URL url=new URL(address);
        String host=url.getHost();
        if(!"https".equalsIgnoreCase(url.getProtocol()) || (logo && !(host.equals("a.espncdn.com")||host.endsWith(".espncdn.com"))))
            throw new IllegalArgumentException("Unexpected URL");
        HttpURLConnection conn=(HttpURLConnection)url.openConnection();
        try {
            conn.setConnectTimeout(2500);
            conn.setReadTimeout(2500);
            conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent","K2FireTVOverlay/0.1");
            conn.setRequestProperty("Accept",logo?"image/*":"application/json");
            if(conn.getResponseCode()!=200)throw new IllegalStateException("HTTP "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()) {
                byte[] buf=new byte[8192];int count;
                while((count=in.read(buf))!=-1) {
                    if(Thread.currentThread().isInterrupted()||out.size()+count>limit)throw new IllegalStateException("Download aborted");
                    out.write(buf,0,count);
                }
                return out.toByteArray();
            }
        } finally {conn.disconnect();}
    }
}
