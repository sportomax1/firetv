package com.k2.firetvoverlay;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import org.json.JSONObject;
import org.json.JSONArray;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.*;

final class FeedRepository {
    static final String TAG="K2Overlay";
    private final File cache;
    private final ExecutorService network=Executors.newFixedThreadPool(4);
    private final ExecutorService logoNetwork=Executors.newFixedThreadPool(3);
    private final Handler main=new Handler(Looper.getMainLooper());
    private final LruCache<String,Bitmap> logos=new LruCache<String,Bitmap>(6*1024*1024){
        @Override protected int sizeOf(String key,Bitmap bitmap){return bitmap.getAllocationByteCount();}
    };
    private final Map<String,Long> attempted=new HashMap<>();
    private volatile boolean closed;
    FeedRepository(Context context){cache=new File(context.getCacheDir(),"overlay-feeds");cache.mkdirs();}
    private static class Cached {
        final JSONObject json;final boolean stale;
        Cached(JSONObject json,boolean stale){this.json=json;this.stale=stale;}
    }
    private static class LeagueResult {
        List<FeedData.Game> games;boolean limited;
        LeagueResult(List<FeedData.Game> games,boolean limited){this.games=games;this.limited=limited;}
    }
    FeedData.Result load(OverlayConfig.Profile p){
        FeedData.Result result=new FeedData.Result();Date now=new Date();
        if(p.weather()){
            if(!p.b("weather")&&!p.b("sun")&&!p.b("details")&&!p.b("daylight"))return result;
            try{
                Cached c=fetchJson(FeedData.weatherUrl(p),10*60_000L,30*60_000L);
                result.weather=FeedData.parseWeather(c.json,p,now);result.weather.stale=c.stale;result.stale=c.stale;
            }catch(Exception e){result.failed.add("Weather");Log.w(TAG,"Weather unavailable",e);}
            return result;
        }
        List<Callable<LeagueResult>> jobs=new ArrayList<>();List<Integer> leagues=new ArrayList<>();
        for(int i=0;i<OverlayConfig.LEAGUES.length;i++)if((p.n("leagueMask")&(1<<i))!=0){
            final int league=i;leagues.add(i);
            jobs.add(()->league(league,now,p.b("todayOnly")));
        }
        try{
            List<Future<LeagueResult>> futures=network.invokeAll(jobs,10,TimeUnit.SECONDS);
            for(int i=0;i<futures.size();i++)try{
                LeagueResult r=futures.get(i).get();result.games.addAll(r.games);
                if(r.limited)result.limited.add(OverlayConfig.LEAGUES[leagues.get(i)]);
                for(FeedData.Game game:r.games)if(game.stale)result.stale=true;
            }catch(Exception e){result.failed.add(OverlayConfig.LEAGUES[leagues.get(i)]);Log.w(TAG,"ESPN "+OverlayConfig.LEAGUES[leagues.get(i)]+" unavailable: "+e);}
        }catch(InterruptedException e){Thread.currentThread().interrupt();result.failed.add("Scores");}
        List<FeedData.Game> filtered=FeedData.filter(result.games,p);result.games.clear();result.games.addAll(filtered);
        return result;
    }
    private LeagueResult league(int league,Date now,boolean todayOnly)throws Exception{
        Cached c;boolean limited=false;
        if(league>=4){
            try{c=fetchJson(FeedData.collegeScoreboard(league),45_000,15*60_000);}
            catch(Exception e){limited=true;Log.w(TAG,"College expanded feed unavailable; using featured scoreboard");c=fetchJson(FeedData.scoreboard(league),45_000,15*60_000);}
        }else c=fetchJson(FeedData.scoreboard(league),45_000,15*60_000);
        List<FeedData.Game> games=FeedData.parseGames(c.json,league,now,TimeZone.getDefault(),todayOnly);
        for(FeedData.Game g:games)g.stale=c.stale;
        return new LeagueResult(games,limited);
    }
    private Cached fetchJson(String url,long ttl,long staleLimit)throws Exception{
        File f=file(url,".json");
        long age=System.currentTimeMillis()-f.lastModified();
        if(f.isFile()&&age>=0&&age<ttl)try{return new Cached(new JSONObject(new String(read(f,8*1024*1024),StandardCharsets.UTF_8)),false);}catch(Exception ignored){}
        try{
            byte[] bytes=download(url,8*1024*1024,false);
            JSONObject json=new JSONObject(new String(bytes,StandardCharsets.UTF_8));
            // Do not replace a good response with an API error payload.
            if(json.has("error")||(!json.has("events")&&!json.has("current")))throw new IOException("Unexpected response");
            try{write(f,bytes);prune(".json",24L*1024*1024);}catch(IOException e){Log.w(TAG,"Feed cache write failed",e);}return new Cached(json,false);
        }catch(Exception e){
            age=System.currentTimeMillis()-f.lastModified();
            if(f.isFile()&&age>=0&&age<staleLimit){Log.w(TAG,"Using cached response: "+e);return new Cached(new JSONObject(new String(read(f,8*1024*1024),StandardCharsets.UTF_8)),true);}
            throw e;
        }
    }
    Bitmap logo(String url,Runnable redraw){
        if(url==null||url.isEmpty()||closed)return null;
        Bitmap existing=logos.get(url);if(existing!=null)return existing;
        long now=System.currentTimeMillis();Long last=attempted.get(url);
        if(last!=null&&now-last<5*60_000L)return null;
        attempted.put(url,now);
        if(attempted.size()>1000)attempted.entrySet().removeIf(e->now-e.getValue()>5*60_000L);
        logoNetwork.execute(()->{
            try{
                File f=file(url,".png");byte[] bytes;
                if(f.isFile())bytes=read(f,1024*1024);else{bytes=download(url,1024*1024,true);write(f,bytes);prune(".png",24L*1024*1024);}
                BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;
                BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
                if(opt.outWidth<=0||opt.outHeight<=0||opt.outWidth>2048||opt.outHeight>2048)throw new IOException("Invalid logo");
                opt.inJustDecodeBounds=false;opt.inSampleSize=Math.max(1,Integer.highestOneBit(Math.max(opt.outWidth,opt.outHeight)/128));
                Bitmap b=BitmapFactory.decodeByteArray(bytes,0,bytes.length,opt);
                if(b!=null&&!closed){logos.put(url,b);main.post(()->{if(!closed)redraw.run();});}
            }catch(Exception e){Log.d(TAG,"Logo fallback: "+url);}
        });
        return null;
    }
    private File file(String key,String ext){
        return new File(cache,UUID.nameUUIDFromBytes(key.getBytes(StandardCharsets.UTF_8)).toString()+ext);
    }
    private static synchronized void write(File f,byte[] data)throws IOException{
        File tmp=new File(f.getPath()+".tmp");
        try(FileOutputStream out=new FileOutputStream(tmp)){out.write(data);}
        if(!tmp.renameTo(f)){if(f.exists())f.delete();if(!tmp.renameTo(f))tmp.delete();}
    }
    private synchronized void prune(String ext,long max){
        File[] files=cache.listFiles((d,n)->n.endsWith(ext));if(files==null)return;
        long total=0;for(File f:files)total+=f.length();
        if(total<=max)return;
        Arrays.sort(files,Comparator.comparingLong(File::lastModified));
        for(File f:files){long size=f.length();if(f.delete())total-=size;if(total<=max)break;}
    }
    private static byte[] read(File file,int limit)throws IOException{try(InputStream stream=new FileInputStream(file)){return read(stream,limit);}}
    private static byte[] read(InputStream in,int limit)throws IOException{
        try(ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] buf=new byte[8192];int n;
            while((n=in.read(buf))!=-1){if(Thread.currentThread().isInterrupted()||out.size()+n>limit)throw new IOException("Download aborted");out.write(buf,0,n);}
            return out.toByteArray();
        }
    }
    static final class Location {
        final String label;final double latitude,longitude;
        Location(String label,double latitude,double longitude){this.label=label;this.latitude=latitude;this.longitude=longitude;}
    }
    static List<Location> searchLocations(String query)throws Exception{
        String url="https://geocoding-api.open-meteo.com/v1/search?name="+URLEncoder.encode(query,"UTF-8")+"&count=8&language=en";
        JSONObject json=new JSONObject(new String(download(url,512*1024,false),StandardCharsets.UTF_8));
        List<Location> found=new ArrayList<>();JSONArray results=json.optJSONArray("results");
        if(json.optBoolean("error"))throw new IOException("Location search error");
        if(results==null)return found;
        for(int i=0;i<results.length();i++){
            JSONObject j=results.optJSONObject(i);if(j==null)continue;
            double lat=j.optDouble("latitude",Double.NaN),lon=j.optDouble("longitude",Double.NaN);
            if(Double.isNaN(lat)||Double.isNaN(lon)||lat<-90||lat>90||lon<-180||lon>180)continue;
            String name=j.optString("name",""),region=j.optString("admin1",""),country=j.optString("country","");
            if(name.isEmpty())continue;
            String label=name+(region.isEmpty()||region.equals(name)?"":", "+region)+(country.isEmpty()?"":", "+country);
            found.add(new Location(label,lat,lon));
        }
        return found;
    }
    private static byte[] download(String address,int limit,boolean logo)throws Exception{
        URL url=new URL(address);String host=url.getHost();
        boolean allowed=logo?(host.equals("a.espncdn.com")||host.endsWith(".espncdn.com")):(host.equals("site.api.espn.com")||host.equals("api.open-meteo.com")||host.equals("geocoding-api.open-meteo.com"));
        if(!"https".equalsIgnoreCase(url.getProtocol())||!allowed)throw new IOException("Unexpected URL");
        HttpURLConnection conn=(HttpURLConnection)url.openConnection();
        try{
            conn.setConnectTimeout(3000);conn.setReadTimeout(3000);conn.setInstanceFollowRedirects(false);
            conn.setRequestProperty("User-Agent","K2FireTVOverlay/0.1");
            conn.setRequestProperty("Accept",logo?"image/*":"application/json");
            int status=conn.getResponseCode();if(status!=200)throw new IOException("HTTP "+status+" from "+host);
            try(InputStream stream=conn.getInputStream()){return read(stream,limit);}
        }finally{conn.disconnect();}
    }
    void close(){closed=true;network.shutdownNow();logoNetwork.shutdownNow();logos.evictAll();}
}
