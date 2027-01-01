package com.k2.firetvoverlay;

import android.app.*;
import android.content.*;
import android.graphics.PixelFormat;
import android.os.*;
import android.provider.Settings;
import android.util.DisplayMetrics;
import android.util.Log;
import android.view.*;
import java.util.*;
import java.util.concurrent.*;

public final class OverlayService extends Service {
    private static final String TAG="K2Overlay", CHANNEL="k2_overlay_service";
    static final String RELOAD="reload", PREVIEW="preview", PREVIEW_SCORES="preview_scores", HIDE="hide", STOP="stop", START="start";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ExecutorService loads=Executors.newFixedThreadPool(2);
    private final List<Request> queue=new ArrayList<>();
    private final Map<String,String> slots=new HashMap<>();
    private final Map<String,Long> continuousAgain=new HashMap<>(),lastPoll=new HashMap<>();
    private final Map<String,Map<String,String>> baselines=new HashMap<>();
    private final Set<String> polling=new HashSet<>();
    private OverlayConfig config;
    private List<OverlayConfig.Profile> profiles;
    private FeedRepository feeds;
    private WindowManager wm;
    private PowerManager power;
    private Request active;
    private OverlayView view;
    private long generation=0, revision=0;
    private Runnable dismiss,exitAnimation;
    private boolean destroyed=false;
    static volatile boolean running=false;
    private static final class Request {
        final OverlayConfig.Profile profile;final boolean manual;final FeedData.Result prepared;
        Request(OverlayConfig.Profile p,boolean manual,FeedData.Result data){profile=p.copy(false);this.manual=manual;prepared=data;}
    }
    static void send(Context c,String action,String id){
        Intent i=new Intent(c,OverlayService.class).setAction(action);
        if(id!=null)i.putExtra("id",id);
        if(STOP.equals(action)){new OverlayConfig(c).set("enabled",false);c.stopService(i);return;}
        if(Build.VERSION.SDK_INT>=26)c.startForegroundService(i);else c.startService(i);
    }
    @Override public void onCreate(){
        super.onCreate();config=new OverlayConfig(this);profiles=config.load();feeds=new FeedRepository(this);
        wm=(WindowManager)getSystemService(WINDOW_SERVICE);power=(PowerManager)getSystemService(POWER_SERVICE);
        startForeground(42,notification());
        running=true;
        IntentFilter f=new IntentFilter();f.addAction(Intent.ACTION_SCREEN_OFF);f.addAction(Intent.ACTION_SCREEN_ON);f.addAction(Intent.ACTION_USER_PRESENT);
        registerReceiver(screen,f);main.postDelayed(ticker,1000);
        Log.i(TAG,"Overlay scheduler started");
    }
    private Notification notification(){
        NotificationManager nm=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26)nm.createNotificationChannel(new NotificationChannel(CHANNEL,"K2 Overlay service",NotificationManager.IMPORTANCE_LOW));
        int flags=PendingIntent.FLAG_UPDATE_CURRENT|(Build.VERSION.SDK_INT>=23?PendingIntent.FLAG_IMMUTABLE:0);
        PendingIntent open=PendingIntent.getActivity(this,1,new Intent(this,SettingsActivity.class),flags);
        PendingIntent stop=PendingIntent.getService(this,2,new Intent(this,OverlayService.class).setAction(STOP),flags);
        Notification.Builder b=Build.VERSION.SDK_INT>=26?new Notification.Builder(this,CHANNEL):new Notification.Builder(this);
        return b.setSmallIcon(android.R.drawable.ic_menu_view).setContentTitle("K2 Overlay").setContentText("TV overlay scheduler")
            .setContentIntent(open).setOngoing(true).addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",stop).build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId){
        String action=intent==null?RELOAD:intent.getAction();
        if(STOP.equals(action)){config.set("enabled",false);stopSelf();return START_NOT_STICKY;}
        if(START.equals(action))config.set("enabled",true);
        if(RELOAD.equals(action)||START.equals(action)){
            revision++;profiles=config.load();queue.clear();lastPoll.clear();baselines.clear();continuousAgain.clear();
            if(active!=null&&!active.manual)closeActive();
        }
        if(HIDE.equals(action)){queue.clear();closeActive();}
        if(PREVIEW_SCORES.equals(action)){
            OverlayConfig.Profile p=OverlayConfig.sportsPreview(config.load());
            queue.clear();closeActive();enqueue(new Request(p,true,null));
            Log.i(TAG,"Manual scores requested: "+p.s("name"));
        }
        if(PREVIEW.equals(action)){
            String id=intent.getStringExtra("id");OverlayConfig.Profile p=null;
            for(OverlayConfig.Profile candidate:profiles)if(id!=null&&id.equals(candidate.s("id"))){p=candidate;break;}
            if(p==null){for(OverlayConfig.Profile candidate:profiles)if(candidate.b("enabled")){p=candidate;break;}}
            if(p==null&&!profiles.isEmpty())p=profiles.get(0);
            if(p!=null){queue.clear();closeActive();enqueue(new Request(p,true,null));}
        }
        tick();
        if(!config.enabled()&&active==null&&queue.isEmpty()){stopSelf();return START_NOT_STICKY;}
        return START_STICKY;
    }
    private final BroadcastReceiver screen=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent i){
            if(Intent.ACTION_SCREEN_OFF.equals(i.getAction())){queue.clear();closeActive();}
            else tick();
        }
    };
    private final Runnable ticker=new Runnable(){@Override public void run(){if(!destroyed){tick();main.postDelayed(this,5000);}}};
    private void tick(){
        if(destroyed)return;
        if(!Settings.canDrawOverlays(this)){
            queue.clear();closeActive();Log.w(TAG,"Overlay permission missing");stopSelf();return;
        }
        if(!power.isInteractive()){queue.clear();closeActive();return;}
        Calendar now=Calendar.getInstance();
        boolean automatic=config.enabled()&&config.allowed(now)&&!SettingsActivity.visible;
        if(!automatic){
            queue.removeIf(r->!r.manual);
            if(active!=null&&!active.manual)closeActive();
            next();
            if(!config.enabled()&&active==null&&queue.isEmpty())stopSelf();
            return;
        }
        if(active!=null&&!active.manual&&!active.profile.active(now))closeActive();
        queue.removeIf(r->!r.manual&&!r.profile.active(now));
        String slot=FeedData.day(now.getTime(),now.getTimeZone())+"-"+now.get(Calendar.HOUR_OF_DAY)+"-"+now.get(Calendar.MINUTE);
        List<OverlayConfig.Profile> sorted=new ArrayList<>(profiles);
        sorted.sort((a,b)->Integer.compare(b.n("priority"),a.n("priority")));
        for(OverlayConfig.Profile p:sorted){
            if(!p.b("enabled")||!p.active(now))continue;
            if(p.scoreTrigger()){poll(p);continue;}
            if(!p.continuous()&&OverlayConfig.due(p,now)&&!slot.equals(slots.get(p.s("id")))){
                slots.put(p.s("id"),slot);enqueue(new Request(p,false,null));
            }
        }
        // Continuous tickers yield to all scheduled cards; only one window exists at once.
        if(active!=null&&active.profile.continuous()&&!active.manual&&!queue.isEmpty()){
            continuousAgain.remove(active.profile.s("id"));closeActive();
        }
        if(active==null&&queue.isEmpty())for(OverlayConfig.Profile p:sorted){
            if(p.b("enabled")&&p.active(now)&&p.continuous()&&SystemClock.elapsedRealtime()>=continuousAgain.getOrDefault(p.s("id"),0L)){
                enqueue(new Request(p,false,null));break;
            }
        }
        next();
    }
    private void poll(OverlayConfig.Profile p){
        String id=p.s("id");long elapsed=SystemClock.elapsedRealtime();
        if(polling.contains(id)||elapsed-lastPoll.getOrDefault(id,-60_000L)<60_000)return;
        lastPoll.put(id,elapsed);polling.add(id);long version=revision;OverlayConfig.Profile copy=p.copy(false);
        loads.execute(()->{
            FeedData.Result result=feeds.load(copy);
            main.post(()->{
                polling.remove(id);if(destroyed||version!=revision)return;
                Map<String,String> baseline=baselines.computeIfAbsent(id,k->new HashMap<>());
                List<FeedData.Game> changes=new ArrayList<>();
                for(FeedData.Game g:result.games){
                    if(g.stale)continue;String previous=baseline.put(g.id,g.fingerprint());
                    if(previous!=null&&!previous.equals(g.fingerprint()))changes.add(g);
                }
                if(baseline.size()>500){baseline.clear();for(FeedData.Game g:result.games)if(!g.stale)baseline.put(g.id,g.fingerprint());}
                if(!changes.isEmpty()&&config.enabled()&&config.allowed(Calendar.getInstance())&&!SettingsActivity.visible&&power.isInteractive()){
                    result.games.clear();result.games.addAll(changes);enqueue(new Request(copy,false,result));tick();
                }
            });
        });
    }
    private void enqueue(Request r){
        String id=r.profile.s("id");
        if(!r.manual&&active!=null&&active.profile.s("id").equals(id))return;
        if(!r.manual)for(Request q:queue)if(q.profile.s("id").equals(id))return;
        queue.add(r);queue.sort((a,b)->a.manual!=b.manual?a.manual?-1:1:Integer.compare(b.profile.n("priority"),a.profile.n("priority")));
    }
    private void next(){
        if(destroyed||active!=null||queue.isEmpty())return;
        final Request r=queue.remove(0);active=r;final long token=++generation;
        if(r.prepared!=null){show(r,r.prepared,token);return;}
        loads.execute(()->{
            FeedData.Result result=feeds.load(r.profile);
            main.post(()->{if(!destroyed&&generation==token&&active==r)show(r,result,token);});
        });
    }
    private void show(Request r,FeedData.Result data,long token){
        OverlayConfig.Profile p=r.profile;
        if(!power.isInteractive()||!Settings.canDrawOverlays(this)){closeActive();next();return;}
        if(!r.manual&&!p.weather()&&data.games.isEmpty()){
            Log.i(TAG,p.s("name")+": skipped (no matching games or feed unavailable)");
            if(p.continuous())continuousAgain.put(p.s("id"),SystemClock.elapsedRealtime()+60_000);closeActive();next();return;
        }
        try{
            DisplayMetrics display=new DisplayMetrics();wm.getDefaultDisplay().getRealMetrics(display);
            int marginX=Math.round(display.widthPixels*p.clamp("marginX",0,20)/100f);
            int marginY=Math.round(display.heightPixels*p.clamp("marginY",0,20)/100f);
            int width=Math.min(display.widthPixels-2*marginX,Math.round(display.widthPixels*p.clamp("width",10,100)/100f));
            int height=Math.min(display.heightPixels-2*marginY,Math.round(display.heightPixels*p.clamp("height",5,100)/100f));
            int type=Build.VERSION.SDK_INT>=26?WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY:WindowManager.LayoutParams.TYPE_PHONE;
            WindowManager.LayoutParams params=new WindowManager.LayoutParams(width,height,type,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,PixelFormat.TRANSLUCENT);
            String pos=p.s("position");
            params.gravity=(pos.endsWith("left")?Gravity.LEFT:pos.endsWith("right")?Gravity.RIGHT:Gravity.CENTER_HORIZONTAL)|
                (pos.startsWith("Top")?Gravity.TOP:pos.startsWith("Bottom")?Gravity.BOTTOM:Gravity.CENTER_VERTICAL);
            params.x=pos.endsWith("center")?0:marginX;params.y=pos.startsWith("Center")?0:marginY;
            // New Android versions constrain untrusted touch-through windows. Older Fire OS permits full content opacity.
            params.alpha=Build.VERSION.SDK_INT>=31?.8f:1f;
            params.setTitle("K2 Overlay: "+p.s("name"));
            view=new OverlayView(this,p,data,feeds,width,height);
            wm.addView(view,params);
            if("Fade".equals(p.s("animation"))){view.setAlpha(0);view.animate().alpha(1).setDuration(200).start();}
            else if("Slide".equals(p.s("animation"))){view.setTranslationY(height*.2f);view.setAlpha(0);view.animate().translationY(0).alpha(1).setDuration(200).start();}
            long duration=p.continuous()&&!r.manual?Math.max(60_000,view.cycleMs()):p.continuous()?Math.max(5000,p.clamp("duration",3,180)*1000L):view.visibleMs();
            if(p.continuous())continuousAgain.put(p.s("id"),SystemClock.elapsedRealtime()+duration);
            dismiss=()->{if(generation==token){closeActive();tick();}};
            if(!"None".equals(p.s("animation"))&&duration>300){
                exitAnimation=()->{if(generation==token&&view!=null)view.animate().alpha(0).setDuration(180).start();};
                main.postDelayed(exitAnimation,duration-180);
            }
            main.postDelayed(dismiss,duration);
            Log.i(TAG,"Overlay shown: "+p.s("name")+" for "+duration+" ms");
        }catch(RuntimeException e){Log.e(TAG,"Could not attach overlay window",e);closeActive();next();}
    }
    private void closeActive(){
        generation++;
        if(dismiss!=null){main.removeCallbacks(dismiss);dismiss=null;}
        if(exitAnimation!=null){main.removeCallbacks(exitAnimation);exitAnimation=null;}
        if(view!=null){try{view.animate().cancel();wm.removeViewImmediate(view);}catch(RuntimeException ignored){}view=null;Log.i(TAG,"Overlay dismissed");}
        active=null;
    }
    @Override public void onDestroy(){
        destroyed=true;running=false;main.removeCallbacksAndMessages(null);queue.clear();closeActive();loads.shutdownNow();feeds.close();
        try{unregisterReceiver(screen);}catch(Exception ignored){}
        stopForeground(true);super.onDestroy();Log.i(TAG,"Overlay scheduler stopped");
    }
    @Override public IBinder onBind(Intent intent){return null;}
}
