package com.k2.firetvoverlay;

import java.util.*;

// Pure presentation model: headers occur once per nonempty league, never per game.
final class TickerLayout {
    static final class Entry {
        final String league;
        final FeedData.Game game;
        Entry(String league,FeedData.Game game){this.league=league;this.game=game;}
        boolean header(){return game==null;}
    }
    static List<Entry> entries(List<FeedData.Game> games,boolean headers){
        List<Entry> entries=new ArrayList<>();
        if(!headers){
            for(FeedData.Game g:games)entries.add(new Entry(g.league,g));
            return entries;
        }
        Map<String,List<FeedData.Game>> groups=new LinkedHashMap<>();
        for(FeedData.Game g:games)groups.computeIfAbsent(g.league,k->new ArrayList<>()).add(g);
        for(Map.Entry<String,List<FeedData.Game>> group:groups.entrySet()){
            entries.add(new Entry(group.getKey(),null));
            for(FeedData.Game g:group.getValue())entries.add(new Entry(g.league,g));
        }
        return entries;
    }
}
