package com.k2.firetvoverlay;

import org.json.JSONArray;
import org.json.JSONObject;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

/** Network-independent parsing; no invented scores or temperatures. */
final class OverlayData {
    static final TimeZone PARKER = TimeZone.getTimeZone("America/Denver");
    static final String WEATHER_URL = "https://api.open-meteo.com/v1/forecast?latitude=39.52&longitude=-104.76&current=temperature_2m,weather_code,is_day&temperature_unit=fahrenheit&timezone=America%2FDenver";
    static final class Weather {
        final String temperature, description;
        final int code;
        final boolean day;
        Weather(String temperature, String description, int code, boolean day) {
            this.temperature=temperature; this.description=description; this.code=code; this.day=day;
        }
    }
    static final class Team {
        final String abbreviation, score, logo;
        Team(String abbreviation, String score, String logo) {
            this.abbreviation=abbreviation; this.score=score; this.logo=logo;
        }
    }
    static final class Game {
        final Team first, second;
        final String status;
        Game(Team first, Team second, String status) {
            this.first=first; this.second=second; this.status=status;
        }
    }
    static String day(Date date) {
        SimpleDateFormat format = new SimpleDateFormat("yyyyMMdd", Locale.US);
        format.setTimeZone(PARKER);
        return format.format(date);
    }
    static String scoreboardUrl(Date now) {
        Calendar yesterday=Calendar.getInstance(PARKER);
        yesterday.setTime(now);
        yesterday.add(Calendar.DATE,-1);
        return "https://site.api.espn.com/apis/site/v2/sports/football/nfl/scoreboard?dates="
            + day(yesterday.getTime()) + "-" + day(now) + "&limit=100";
    }
    static Weather parseWeather(JSONObject root) throws Exception {
        JSONObject current = root.getJSONObject("current");
        double temperature = current.getDouble("temperature_2m");
        if (Double.isNaN(temperature) || Double.isInfinite(temperature))
            throw new IllegalArgumentException("Invalid temperature");
        int code = current.getInt("weather_code");
        boolean light = current.optInt("is_day", 1) == 1;
        String condition;
        if (code == 0) condition = light ? "Clear" : "Clear night";
        else if (code == 1 || code == 2) condition = "Partly cloudy";
        else if (code == 3) condition = "Cloudy";
        else if (code == 45 || code == 48) condition = "Fog";
        else if (code >= 51 && code <= 57) condition = "Drizzle";
        else if (code >= 61 && code <= 67 || code >= 80 && code <= 82) condition = "Rain";
        else if (code >= 71 && code <= 77 || code == 85 || code == 86) condition = "Snow";
        else if (code >= 95 && code <= 99) condition = "Thunderstorms";
        else condition = "Weather";
        return new Weather(Math.round(temperature) + "°F", condition, code, light);
    }
    static Game parseGame(JSONObject root, Date now) throws Exception {
        JSONArray events = root.getJSONArray("events");
        Game best = null;
        int bestRank = 0;
        for (int i=0; i<events.length(); i++) {
            JSONObject event = events.optJSONObject(i);
            if (event == null) continue;
            JSONArray competitions = event.optJSONArray("competitions");
            if (competitions == null || competitions.length() == 0) continue;
            JSONObject competition = competitions.optJSONObject(0);
            if (competition == null) continue;
            JSONArray competitors = competition.optJSONArray("competitors");
            if (competitors == null || competitors.length()!=2) continue;
            JSONObject status = competition.optJSONObject("status");
            if (status == null) status = event.optJSONObject("status");
            if (status == null) continue;
            JSONObject type = status.optJSONObject("type");
            if (type == null) continue;
            String state = type.optString("state", "");
            JSONObject a=competitors.optJSONObject(0), b=competitors.optJSONObject(1);
            if (a == null || b == null) continue;
            boolean aCle=isBrowns(a), bCle=isBrowns(b);
            if (aCle == bCle) continue;
            Date start = eventDate(competition.optString("date", event.optString("date", "")));
            boolean today=start!=null && day(start).equals(day(now));
            int rank = "in".equals(state) ? 3 : today && "post".equals(state) ? 2 : today && "pre".equals(state) ? 1 : 0;
            if (rank <= bestRank) continue;
            String detail = type.optString("shortDetail", type.optString("description", ""));
            if ("in".equals(state)) {
                int quarter = status.optInt("period", 0);
                String clock = status.optString("displayClock", "");
                String name = type.optString("name", "");
                if (quarter>0 && !clock.isEmpty() && (name.equals("STATUS_IN_PROGRESS") || detail.isEmpty()))
                    detail = (quarter<=4 ? "Q"+quarter : "OT") + " · " + clock;
            } else if ("pre".equals(state) && start != null) {
                SimpleDateFormat time=new SimpleDateFormat("h:mm a",Locale.US);
                time.setTimeZone(PARKER);
                detail="Today · "+time.format(start)+" MT";
            }
            if (detail.isEmpty()) detail = "post".equals(state) ? "Final" : "pre".equals(state) ? "Scheduled" : "In progress";
            boolean pre = "pre".equals(state);
            best = new Game(team(aCle?a:b,pre), team(aCle?b:a,pre), detail);
            bestRank = rank;
        }
        if (best != null) return best;
        return new Game(new Team("CLE", "–", fallbackLogo("CLE")), null, "No Browns game today");
    }
    private static boolean isBrowns(JSONObject competitor) {
        JSONObject team = competitor.optJSONObject("team");
        return team!=null && ("CLE".equalsIgnoreCase(team.optString("abbreviation")) || "5".equals(team.optString("id")));
    }
    private static Team team(JSONObject competitor, boolean pre) {
        JSONObject team=competitor.optJSONObject("team");
        String abbr=team==null?"?":team.optString("abbreviation","?");
        String score=pre||competitor.isNull("score")?"–":competitor.optString("score","–");
        if (score.trim().isEmpty()) score="–";
        String logo=team==null?"":team.optString("logo","");
        if(logo.isEmpty()) logo=fallbackLogo(abbr);
        return new Team(abbr,score,logo);
    }
    static String fallbackLogo(String abbr) {
        return "https://a.espncdn.com/i/teamlogos/nfl/500/"+abbr.toLowerCase(Locale.US)+".png";
    }
    private static Date eventDate(String value) {
        for(String pattern:new String[]{"yyyy-MM-dd'T'HH:mm:ss.SSSXXX","yyyy-MM-dd'T'HH:mm:ssXXX","yyyy-MM-dd'T'HH:mmXXX"}) {
            try {
                SimpleDateFormat f=new SimpleDateFormat(pattern,Locale.US);
                f.setLenient(false);
                return f.parse(value);
            } catch(Exception ignored) { }
        }
        return null;
    }
}
