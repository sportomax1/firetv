package com.k2.firetvoverlay;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;
import java.util.Date;
import static org.junit.Assert.*;

public class OverlayDataTest {
    private static final Date NOW = new Date(1798398000000L); // 2026-12-27 in Denver
    private JSONObject event(String date,String state,String team1,String team2) throws Exception {
        JSONObject type=new JSONObject().put("state",state).put("name","in".equals(state)?"STATUS_IN_PROGRESS":"STATUS_FINAL").put("shortDetail","post".equals(state)?"Final":"");
        JSONObject status=new JSONObject().put("type",type).put("displayClock","3:14").put("period",4);
        JSONArray competitors=new JSONArray().put(team(team1,"21")).put(team(team2,"17"));
        JSONObject comp=new JSONObject().put("date",date).put("status",status).put("competitors",competitors);
        return new JSONObject().put("date",date).put("competitions",new JSONArray().put(comp));
    }
    private JSONObject team(String abbr,String score) throws Exception {
        return new JSONObject().put("team",new JSONObject().put("abbreviation",abbr)).put("score",score);
    }
    private JSONObject board(JSONObject... events) throws Exception {
        JSONArray list=new JSONArray();
        for(JSONObject e:events)list.put(e);
        return new JSONObject().put("events",list);
    }
    @Test public void selectsBrownsAndDisplaysActualScores() throws Exception {
        OverlayData.Game game=OverlayData.parseGame(board(event("2026-12-27T18:00Z","in","DEN","KC"),event("2026-12-27T18:00Z","in","BAL","CLE")),NOW);
        assertEquals("CLE",game.first.abbreviation);
        assertEquals("17",game.first.score);
        assertEquals("BAL",game.second.abbreviation);
        assertEquals("21",game.second.score);
        assertEquals("Q4 · 3:14",game.status);
        assertTrue(game.first.logo.endsWith("/cle.png"));
    }
    @Test public void hidesPreviousFinalAndUnrelatedGames() throws Exception {
        OverlayData.Game game=OverlayData.parseGame(board(event("2026-12-26T18:00Z","post","CLE","BAL"),event("2026-12-27T18:00Z","in","DEN","KC")),NOW);
        assertEquals("No Browns game today",game.status);
        assertNull(game.second);
    }
    @Test public void scheduledGameDoesNotInventZeroScore() throws Exception {
        OverlayData.Game game=OverlayData.parseGame(board(event("2026-12-27T18:00Z","pre","CLE","BAL")),NOW);
        assertEquals("–",game.first.score);
        assertEquals("Today · 11:00 AM MT",game.status);
    }
    @Test public void finalGameShowsFinal() throws Exception {
        OverlayData.Game game=OverlayData.parseGame(board(event("2026-12-27T18:00Z","post","CLE","BAL")),NOW);
        assertEquals("Final",game.status);
        assertEquals("21",game.first.score);
    }
    @Test public void prefersLiveGameOverFinal() throws Exception {
        OverlayData.Game game=OverlayData.parseGame(board(event("2026-12-27T18:00Z","post","CLE","BAL"),event("2026-12-27T18:00Z","in","CLE","PIT")),NOW);
        assertEquals("PIT",game.second.abbreviation);
    }
    @Test public void weatherUsesFahrenheitAndWmoCondition() throws Exception {
        OverlayData.Weather weather=OverlayData.parseWeather(new JSONObject("{\"current\":{\"temperature_2m\":31.6,\"weather_code\":71,\"is_day\":1}}"));
        assertEquals("32°F",weather.temperature);
        assertEquals("Snow",weather.description);
    }
    @Test public void usesVerifiedUnparameterizedEndpoint() {
        assertEquals("https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard",OverlayData.scoreboardUrl(NOW));
    }
}

