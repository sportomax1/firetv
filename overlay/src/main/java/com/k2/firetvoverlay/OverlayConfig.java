package com.k2.firetvoverlay;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

final class OverlayConfig {
    static final String WEATHER="weather", TICKER="ticker", FAVORITES="favorites";
    static final String[] POSITIONS={"Top left","Top center","Top right","Center left","Center right","Bottom left","Bottom center","Bottom right"};
    static final String[] LEAGUES={"NFL","NBA","NHL","MLB","NCAA Football","NCAA Men's Basketball","NCAA Women's Basketball"};
    static final int SLOW_SPEED=80, NORMAL_SPEED=100, FAST_SPEED=140;
    static final String[] LEAGUE_PATHS={"football/nfl","basketball/nba","hockey/nhl","baseball/mlb","football/college-football","basketball/mens-college-basketball","basketball/womens-college-basketball"};
    private final SharedPreferences prefs;
    OverlayConfig(Context c){prefs=c.getSharedPreferences("k2_overlay_v2",Context.MODE_PRIVATE);}
    boolean enabled(){return prefs.getBoolean("enabled",true);}
    boolean boot(){return prefs.getBoolean("boot",true);}
    boolean quiet(){return prefs.getBoolean("quiet",false);}
    int quietStart(){return prefs.getInt("quietStart",22);}
    int quietEnd(){return prefs.getInt("quietEnd",7);}
    void set(String key,boolean val){prefs.edit().putBoolean(key,val).apply();}
    void set(String key,int val){prefs.edit().putInt(key,val).apply();}
    boolean allowed(Calendar now){return !quiet()||!inHours(now.get(Calendar.HOUR_OF_DAY),quietStart(),quietEnd());}
    List<Profile> load(){
        String raw=prefs.getString("profiles",null);
        if(raw!=null)try{
            JSONArray a=new JSONArray(raw);List<Profile> list=new ArrayList<>();
            boolean changed=false;
            for(int i=0;i<a.length();i++){
                JSONObject j=a.optJSONObject(i);if(j==null)continue;
                Profile p=new Profile(j);
                // Migrate existing weather profiles to the compact top-left clock,
                // temperature and date layout. Preserve their schedule and location.
                if(p.weather()&&!j.has("date")){
                    p.put("date",true).put("sun",false);
                    if("Bottom right".equals(p.s("position"))&&p.n("width")==23&&p.n("height")==27){
                        p.put("position","Top left").put("width",24).put("height",12);
                    }
                    changed=true;
                }
                // Existing v0.2 profiles did not have a headers field. Migrate once,
                // retaining their selected content, placement and custom speed.
                if(p.ticker()&&!j.has("headers")){
                    p.put("headers",true);
                    if(p.n("speed")==100)p.put("speed",SLOW_SPEED);
                    changed=true;
                }
                list.add(p);
            }
            if(changed)save(list);
            return list;
        }catch(Exception ignored){}
        List<Profile> list=defaults();save(list);return list;
    }
    void save(List<Profile> list){
        JSONArray a=new JSONArray();for(Profile p:list)a.put(p.j);
        prefs.edit().putString("profiles",a.toString()).apply();
    }
    void reset(){prefs.edit().clear().apply();save(defaults());}
    static boolean inHours(int hour,int start,int end){
        return start==end || (start<end ? hour>=start&&hour<end : hour>=start||hour<end);
    }
    static boolean due(Profile p,Calendar now){
        int minute=now.get(Calendar.HOUR_OF_DAY)*60+now.get(Calendar.MINUTE);
        return p.b("enabled")&&p.active(now)&&minute%p.interval()==0;
    }
    // Match the primary sports profile in Settings. A manual request deliberately
    // ignores the profile's automatic enable/day/hour flags without editing them.
    static Profile sportsPreview(List<Profile> profiles){
        for(Profile p:profiles)if(p.ticker())return p.copy(false);
        // A deleted ticker should not prevent on-demand scores or recreate a saved profile.
        return preset(TICKER,0);
    }
    static List<Profile> defaults(){
        List<Profile> list=new ArrayList<>();
        list.add(preset(WEATHER,0));list.add(preset(TICKER,0));
        return list;
    }
    static Profile preset(String type,int league){
        Profile p=new Profile(new JSONObject());
        p.put("id",UUID.randomUUID().toString()).put("type",type).put("enabled",true)
            .put("interval",15).put("duration",5).put("days",127).put("start",0).put("end",0)
            .put("position","Center right").put("width",23).put("height",27).put("marginX",2).put("marginY",2)
            .put("background",50).put("foreground",100).put("color","Charcoal").put("textColor","White")
            .put("textSize",100).put("logoSize",100).put("animation","Fade").put("rounded",true)
            .put("priority",10).put("mode","Timed").put("cycles",1).put("direction","Auto")
            .put("speed",SLOW_SPEED).put("headers",true).put("leagueMask",1<<league).put("filter","All games").put("order","Live first")
            .put("logos",true).put("ranks",true).put("todayOnly",true).put("trigger","Scheduled")
            .put("favorites","NFL:DEN,NFL:CLE,NBA:DEN,NHL:COL,MLB:COL,NCAA Football:CSU,NCAA Men's Basketball:DUKE");
        if(WEATHER.equals(type)){
            p.put("name","Time & Weather").put("position","Top left").put("width",24).put("height",12).put("clock",true).put("weather",true).put("date",true).put("sun",false)
                .put("details",false).put("daylight",false).put("city","Parker, CO").put("lat",39.52).put("lon",-104.76)
                .put("units","Fahrenheit").put("layout","Vertical");
        } else if(TICKER.equals(type)){
            p.put("name",LEAGUES[league]+" ticker").put("position","Bottom center").put("width",96).put("height",9)
                .put("priority",5).put("mode","Full rotation").put("background",85).put("duration",30)
                .put("days",league==0?1:league==4?64:127);
        } else {
            p.put("name","Favorite teams").put("position","Top right").put("width",29).put("height",22)
                .put("priority",8).put("duration",8).put("background",75).put("leagueMask",127)
                .put("filter","Favorites").put("trigger","Score changes");
        }
        return p;
    }
    static final class Profile {
        final JSONObject j;
        Profile(JSONObject j){this.j=j;}
        Profile put(String k,Object v){try{j.put(k,v);}catch(Exception e){throw new IllegalArgumentException(k,e);}return this;}
        String s(String k){return j.optString(k,"");}
        boolean b(String k){return j.optBoolean(k,false);}
        int n(String k){return j.optInt(k,0);}
        double d(String k){return j.optDouble(k,0);}
        int clamp(String key,int lo,int hi){return Math.min(hi,Math.max(lo,n(key)));}
        int interval(){return clamp("interval",1,240);}
        boolean weather(){return WEATHER.equals(s("type"));}
        boolean ticker(){return TICKER.equals(s("type"));}
        boolean headers(){return j.optBoolean("headers",true);}
        boolean favorites(){return FAVORITES.equals(s("type"));}
        boolean continuous(){return ticker()&&"Continuous".equals(s("mode"));}
        boolean scoreTrigger(){return favorites()&&"Score changes".equals(s("trigger"));}
        boolean active(Calendar now){return (n("days")&(1<<(now.get(Calendar.DAY_OF_WEEK)-1)))!=0&&inHours(now.get(Calendar.HOUR_OF_DAY),n("start"),n("end"));}
        boolean isVertical(){
            if("Up".equals(s("direction"))||"Down".equals(s("direction")))return true;
            if("Left".equals(s("direction"))||"Right".equals(s("direction")))return false;
            return s("position").startsWith("Center")||s("position").equals("Top left")&&n("height")>n("width");
        }
        void position(String pos){
            boolean vertical="Center left".equals(pos)||"Center right".equals(pos);
            put("position",pos);
            if(ticker()){put("width",vertical?26:96);put("height",vertical?90:9);put("direction","Auto");}
        }
        Profile copy(boolean newId){
            try{Profile p=new Profile(new JSONObject(j.toString()));if(newId)p.put("id",UUID.randomUUID().toString()).put("name",s("name")+" copy");return p;}
            catch(Exception e){throw new IllegalStateException(e);}
        }
        boolean favorite(String league,String abbr){
            for(String item:s("favorites").split("[,;]")){
                String entry=item.trim();
                if(entry.equalsIgnoreCase(abbr)||entry.equalsIgnoreCase(league+":"+abbr))return true;
            }
            return false;
        }
    }
}
