package com.k2.firetvoverlay;

import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.*;

final class FeedData {
    static final String BASE="https://site.api.espn.com/apis/site/v2/sports/";
    static String scoreboard(int league){return BASE+OverlayConfig.LEAGUE_PATHS[league]+"/scoreboard";}
    // ESPN's unparameterized NFL endpoint was verified on the living-room Fire Stick.
    static String collegeScoreboard(int league){return scoreboard(league)+"?groups="+(league==4?"80":"50")+"&limit=500";}
    static String weatherUrl(OverlayConfig.Profile p){
        return "https://api.open-meteo.com/v1/forecast?latitude="+p.d("lat")+"&longitude="+p.d("lon")+
            "&current=temperature_2m,apparent_temperature,weather_code,is_day&daily=temperature_2m_max,temperature_2m_min,sunrise,sunset"+
            "&temperature_unit="+("Celsius".equals(p.s("units"))?"celsius":"fahrenheit")+"&timezone=auto&forecast_days=1";
    }
    static final class Weather {
        String temperature="—",feels="—",high="—",low="—",city,condition="Weather unavailable",sunrise="—",sunset="—",daylight="—";
        int code=-1;boolean day=true,stale;
    }
    static final class Team {
        String name,abbr,score,logo;int rank;
        String label(boolean ranks){return ranks&&rank>0&&rank<=25?"#"+rank+" "+abbr:abbr;}
    }
    static final class Game {
        String id,league,state,status; Team away,home; Date start;boolean stale;
        boolean favorite(OverlayConfig.Profile p){return p.favorite(league,away.abbr)||p.favorite(league,home.abbr);}
        String fingerprint(){return state+"|"+away.score+"|"+home.score;}
    }
    static final class Result {
        Weather weather;
        final List<Game> games=new ArrayList<>();
        final List<String> failed=new ArrayList<>();
        final List<String> limited=new ArrayList<>();
        boolean stale;
    }
    static Weather parseWeather(JSONObject root,OverlayConfig.Profile p,Date now)throws Exception{
        Weather w=new Weather();w.city=p.s("city");
        JSONObject current=root.getJSONObject("current");
        JSONObject daily=root.optJSONObject("daily");
        String unit="Celsius".equals(p.s("units"))?"°C":"°F";
        w.temperature=temp(current.optDouble("temperature_2m"),unit);
        w.feels=temp(current.optDouble("apparent_temperature"),unit);
        w.code=current.optInt("weather_code",-1);w.day=current.optInt("is_day",1)==1;
        if(w.code>=0)w.condition=condition(w.code,w.day);
        if(daily!=null){
            w.high=temp(firstNumber(daily,"temperature_2m_max"),unit);
            w.low=temp(firstNumber(daily,"temperature_2m_min"),unit);
            TimeZone zone=TimeZone.getTimeZone(root.optString("timezone","America/Denver"));
            Date rise=localDate(firstString(daily,"sunrise"),zone),set=localDate(firstString(daily,"sunset"),zone);
            if(rise!=null)w.sunrise=time(rise,zone);
            if(set!=null)w.sunset=time(set,zone);
            if(rise!=null&&set!=null){
                long minutes=Math.max(0,(set.getTime()-Math.max(now.getTime(),rise.getTime()))/60000);
                w.daylight=minutes/60+"h "+minutes%60+"m";
            }
        }
        return w;
    }
    static String condition(int code,boolean daylight){
        if(code==0)return daylight?"Clear":"Clear night";
        if(code<=2)return "Partly cloudy";
        if(code==3)return "Cloudy";
        if(code==45||code==48)return "Fog";
        if(code>=51&&code<=57)return "Drizzle";
        if(code>=61&&code<=67||code>=80&&code<=82)return "Rain";
        if(code>=71&&code<=77||code==85||code==86)return "Snow";
        if(code>=95)return "Thunderstorms";
        return "Weather";
    }
    private static String temp(double n,String unit){return Double.isNaN(n)||Double.isInfinite(n)?"—":Math.round(n)+unit;}
    private static double firstNumber(JSONObject j,String k){JSONArray a=j.optJSONArray(k);return a==null?Double.NaN:a.optDouble(0);}
    private static String firstString(JSONObject j,String k){JSONArray a=j.optJSONArray(k);return a==null?"":a.optString(0);}
    static String time(Date d,TimeZone z){SimpleDateFormat f=new SimpleDateFormat("h:mm a",Locale.US);f.setTimeZone(z);return f.format(d);}
    static String day(Date d,TimeZone z){SimpleDateFormat f=new SimpleDateFormat("yyyyMMdd",Locale.US);f.setTimeZone(z);return f.format(d);}
    private static Date localDate(String s,TimeZone z){try{SimpleDateFormat f=new SimpleDateFormat("yyyy-MM-dd'T'HH:mm",Locale.US);f.setTimeZone(z);f.setLenient(false);return f.parse(s);}catch(Exception e){return null;}}
    static Date eventDate(String s){
        for(String pattern:new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSSXXX","yyyy-MM-dd'T'HH:mm:ssXXX","yyyy-MM-dd'T'HH:mmXXX"})
            try{SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.US);f.setLenient(false);return f.parse(s);}catch(Exception ignored){}
        return null;
    }
    static List<Game> parseGames(JSONObject root,int league,Date now,TimeZone zone,boolean todayOnly)throws Exception{
        List<Game> games=new ArrayList<>();JSONArray events=root.getJSONArray("events");
        for(int i=0;i<events.length();i++){
            JSONObject ev=events.optJSONObject(i);if(ev==null)continue;
            JSONArray cs=ev.optJSONArray("competitions");JSONObject comp=cs==null?null:cs.optJSONObject(0);if(comp==null)continue;
            JSONArray competitors=comp.optJSONArray("competitors");if(competitors==null||competitors.length()!=2)continue;
            JSONObject status=comp.optJSONObject("status");if(status==null)status=ev.optJSONObject("status");if(status==null)continue;
            JSONObject type=status.optJSONObject("type");if(type==null)continue;
            String state=type.optString("state","");
            Date start=eventDate(comp.optString("date",ev.optString("date","")));
            if(todayOnly&&!"in".equals(state)&&(start==null||!day(start,zone).equals(day(now,zone))))continue;
            JSONObject a=competitors.optJSONObject(0),b=competitors.optJSONObject(1);if(a==null||b==null)continue;
            if("home".equalsIgnoreCase(a.optString("homeAway"))||"away".equalsIgnoreCase(b.optString("homeAway"))){JSONObject tmp=a;a=b;b=tmp;}
            Game g=new Game();g.id=OverlayConfig.LEAGUES[league]+":"+ev.optString("id",comp.optString("id",String.valueOf(i)));g.league=OverlayConfig.LEAGUES[league];g.state=state;g.start=start;
            g.away=team(a,league,"pre".equals(state));g.home=team(b,league,"pre".equals(state));
            String detail=type.optString("shortDetail",type.optString("description",""));
            if("pre".equals(state)&&start!=null&&!type.optString("name","").contains("POSTPONED")&&!type.optString("name","").contains("CANCELED"))detail=time(start,zone);
            if(detail.isEmpty())detail="post".equals(state)?"Final":"pre".equals(state)?"Scheduled":"In progress";
            g.status=detail;games.add(g);
        }
        return games;
    }
    private static Team team(JSONObject c,int league,boolean pre){
        JSONObject t=c.optJSONObject("team");if(t==null)t=new JSONObject();Team a=new Team();
        a.abbr=t.optString("abbreviation","?");a.name=t.optString("shortDisplayName",a.abbr);
        a.score=pre||c.isNull("score")?"–":c.optString("score","–");
        if(a.score.isEmpty())a.score="–";
        a.logo=t.optString("logo","");JSONArray logos=t.optJSONArray("logos");
        if(a.logo.isEmpty()&&logos!=null&&logos.optJSONObject(0)!=null)a.logo=logos.optJSONObject(0).optString("href","");
        if(a.logo.isEmpty()&&league<4)a.logo="https://a.espncdn.com/i/teamlogos/"+OverlayConfig.LEAGUE_PATHS[league].split("/")[1]+"/500/"+a.abbr.toLowerCase(Locale.US)+".png";
        if(a.logo.isEmpty()&&league>=4&&!t.optString("id","").isEmpty())a.logo="https://a.espncdn.com/i/teamlogos/ncaa/500/"+t.optString("id")+".png";
        JSONObject rank=c.optJSONObject("curatedRank");a.rank=rank==null?0:rank.optInt("current",0);
        return a;
    }
    static List<Game> filter(List<Game> games,OverlayConfig.Profile p){
        List<Game> selected=new ArrayList<>();
        for(Game g:games){
            String f=p.s("filter");
            if(p.favorites()||"Favorites".equals(f)){if(!g.favorite(p))continue;}
            else if("Live only".equals(f)&&!"in".equals(g.state))continue;
            else if("Completed only".equals(f)&&!"post".equals(g.state))continue;
            else if("Upcoming only".equals(f)&&!"pre".equals(g.state))continue;
            else if("Top 25".equals(f)&&!((g.away.rank>0&&g.away.rank<=25)||(g.home.rank>0&&g.home.rank<=25)))continue;
            selected.add(g);
        }
        selected.sort((a,b)->{
            if("Favorites first".equals(p.s("order"))&&a.favorite(p)!=b.favorite(p))return a.favorite(p)?-1:1;
            if("Live first".equals(p.s("order"))&&"in".equals(a.state)!="in".equals(b.state))return "in".equals(a.state)?-1:1;
            if("League sections".equals(p.s("order"))&&!a.league.equals(b.league))return Integer.compare(Arrays.asList(OverlayConfig.LEAGUES).indexOf(a.league),Arrays.asList(OverlayConfig.LEAGUES).indexOf(b.league));
            return Long.compare(a.start==null?Long.MAX_VALUE:a.start.getTime(),b.start==null?Long.MAX_VALUE:b.start.getTime());
        });
        return selected;
    }
}
