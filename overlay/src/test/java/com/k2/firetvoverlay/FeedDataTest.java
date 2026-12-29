package com.k2.firetvoverlay;

import org.json.*;
import org.junit.Test;
import java.util.*;
import static org.junit.Assert.*;

public class FeedDataTest {
    private final TimeZone MT=TimeZone.getTimeZone("America/Denver");
    private Calendar sunday(int hour,int minute){
        Calendar c=Calendar.getInstance(MT);c.clear();c.set(2026,Calendar.DECEMBER,27,hour,minute);return c;
    }
    private JSONObject team(String abbr,String score,String where,int rank)throws Exception{
        return new JSONObject().put("team",new JSONObject().put("abbreviation",abbr).put("id","5"))
            .put("score",score).put("homeAway",where).put("curatedRank",new JSONObject().put("current",rank));
    }
    private JSONObject event(String id,String state,String date,String away,String home,int rank)throws Exception{
        JSONObject type=new JSONObject().put("state",state).put("shortDetail","in".equals(state)?"Q4 3:14":"Final");
        JSONObject comp=new JSONObject().put("id",id).put("date",date)
            .put("status",new JSONObject().put("type",type))
            .put("competitors",new JSONArray().put(team(home,"21","home",99)).put(team(away,"17","away",rank)));
        return new JSONObject().put("id",id).put("date",date).put("competitions",new JSONArray().put(comp));
    }
    @Test public void defaultsMatchRequestedSchedule(){
        List<OverlayConfig.Profile> defaults=OverlayConfig.defaults();
        assertEquals(2,defaults.size());
        OverlayConfig.Profile weather=defaults.get(0),ticker=defaults.get(1);
        assertEquals("Top left",weather.s("position"));assertEquals(50,weather.n("background"));
        assertEquals(24,weather.n("width"));assertEquals(12,weather.n("height"));
        assertTrue(weather.b("clock"));assertTrue(weather.b("weather"));assertTrue(weather.b("date"));
        assertFalse(weather.b("sun"));assertFalse(weather.b("details"));assertFalse(weather.b("daylight"));assertEquals(5,weather.n("duration"));
        assertTrue(OverlayConfig.due(weather,sunday(12,15)));assertFalse(OverlayConfig.due(weather,sunday(12,16)));
        assertEquals("Bottom center",ticker.s("position"));assertEquals(1,ticker.n("leagueMask"));
        assertTrue(ticker.active(sunday(12,15)));Calendar monday=sunday(12,15);monday.add(Calendar.DATE,1);assertFalse(ticker.active(monday));
        assertTrue(ticker.headers());assertEquals(80,ticker.n("speed"));
        assertEquals("Full rotation",ticker.s("mode"));
        weather.put("interval",5);
        assertTrue(OverlayConfig.due(weather,sunday(12,10)));assertFalse(OverlayConfig.due(weather,sunday(12,11)));
        OverlayConfig.Profile favorites=OverlayConfig.preset(OverlayConfig.FAVORITES,0);
        assertTrue(favorites.scoreTrigger());
    }
    @Test public void overnightWindowAndCopy(){
        assertTrue(OverlayConfig.inHours(23,22,7));assertTrue(OverlayConfig.inHours(6,22,7));assertFalse(OverlayConfig.inHours(15,22,7));
        OverlayConfig.Profile p=OverlayConfig.preset(OverlayConfig.TICKER,0);OverlayConfig.Profile q=p.copy(true);
        q.position("Center left");assertTrue(q.isVertical());assertEquals(26,q.n("width"));assertNotEquals(p.s("id"),q.s("id"));assertEquals("Bottom center",p.s("position"));
    }
    @Test public void allNflTodayAndLiveAcrossMidnight()throws Exception{
        JSONArray events=new JSONArray().put(event("1","post","2026-12-27T18:00Z","CLE","BAL",99))
            .put(event("2","in","2026-12-27T00:00Z","DEN","KC",99))
            .put(event("3","post","2026-12-26T18:00Z","MIA","LAC",99))
            .put(event("4","pre","2026-12-28T01:00Z","BUF","LV",99));
        List<FeedData.Game> games=FeedData.parseGames(new JSONObject().put("events",events),0,sunday(12,0).getTime(),MT,true);
        assertEquals(3,games.size());assertEquals("CLE",games.get(0).away.abbr);assertEquals("BAL",games.get(0).home.abbr);
        assertEquals("17",games.get(0).away.score);assertEquals("–",games.get(2).away.score);
        assertTrue(games.get(0).away.logo.endsWith("/cle.png"));
        OverlayConfig.Profile p=OverlayConfig.preset(OverlayConfig.TICKER,0);
        p.put("filter","Live only");assertEquals("DEN",FeedData.filter(games,p).get(0).away.abbr);
        p.put("filter","Favorites").put("favorites","NFL:CLE");assertEquals(1,FeedData.filter(games,p).size());
    }
    @Test public void collegeRanksAndUrls()throws Exception{
        JSONObject root=new JSONObject().put("events",new JSONArray().put(event("1","in","2026-12-27T18:00Z","DUKE","CSU",3)).put(event("2","in","2026-12-27T18:00Z","UNC","UCLA",99)));
        List<FeedData.Game> games=FeedData.parseGames(root,5,sunday(12,0).getTime(),MT,true);
        OverlayConfig.Profile p=OverlayConfig.preset(OverlayConfig.TICKER,5);p.put("filter","Top 25");
        assertEquals(1,FeedData.filter(games,p).size());assertEquals("#3 DUKE",games.get(0).away.label(true));
        assertEquals("https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard",FeedData.scoreboard(0));
        assertTrue(FeedData.collegeScoreboard(4).contains("groups=80"));assertTrue(FeedData.scoreboard(6).contains("womens-college-basketball"));
    }
    @Test public void tickerHeadersGroupGamesAndCanBeDisabled(){
        FeedData.Game nfl1=new FeedData.Game();nfl1.league="NFL";
        FeedData.Game nba=new FeedData.Game();nba.league="NBA";
        FeedData.Game nfl2=new FeedData.Game();nfl2.league="NFL";
        List<FeedData.Game> games=Arrays.asList(nfl1,nba,nfl2);
        List<TickerLayout.Entry> grouped=TickerLayout.entries(games,true);
        assertEquals(5,grouped.size());
        assertTrue(grouped.get(0).header());assertEquals("NFL",grouped.get(0).league);
        assertSame(nfl1,grouped.get(1).game);assertSame(nfl2,grouped.get(2).game);
        assertTrue(grouped.get(3).header());assertEquals("NBA",grouped.get(3).league);
        assertSame(nba,grouped.get(4).game);
        List<TickerLayout.Entry> flat=TickerLayout.entries(games,false);
        assertEquals(3,flat.size());assertSame(nba,flat.get(1).game);
        for(TickerLayout.Entry entry:flat)assertFalse(entry.header());
        assertTrue(TickerLayout.entries(Collections.emptyList(),true).isEmpty());
        OverlayConfig.Profile p=OverlayConfig.preset(OverlayConfig.TICKER,0);
        p.put("headers",false);
        assertFalse(p.copy(false).headers());
    }
    @Test public void weatherDaylight()throws Exception{
        OverlayConfig.Profile p=OverlayConfig.preset(OverlayConfig.WEATHER,0);
        JSONObject root=new JSONObject("{\"timezone\":\"America/Denver\",\"current\":{\"temperature_2m\":42,\"apparent_temperature\":38,\"weather_code\":0,\"is_day\":1},\"daily\":{\"temperature_2m_max\":[45],\"temperature_2m_min\":[22],\"sunrise\":[\"2026-12-27T07:19\"],\"sunset\":[\"2026-12-27T16:42\"]}}");
        FeedData.Weather w=FeedData.parseWeather(root,p,sunday(15,0).getTime());
        assertEquals("42°F",w.temperature);assertEquals("7:19 AM",w.sunrise);assertEquals("4:42 PM",w.sunset);assertEquals("1h 42m",w.daylight);
    }
}
