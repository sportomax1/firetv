package com.k2.firetvoverlay;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.*;

final class OverlayView extends View {
    private final OverlayConfig.Profile profile;
    private final FeedData.Result data;
    private final FeedRepository repo;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private final long start=SystemClock.uptimeMillis();
    private final int targetWidth,targetHeight;
    private final float density,fgScale;
    private final int fg,bg;
    OverlayView(Context c,OverlayConfig.Profile profile,FeedData.Result data,FeedRepository repo,int width,int height){
        super(c);this.profile=profile;this.data=data;this.repo=repo;targetWidth=width;targetHeight=height;
        density=c.getResources().getDisplayMetrics().density;
        fgScale=profile.clamp("foreground",0,100)/100f;
        fg=foreground(profile.s("textColor"));bg=background(profile.s("color"));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }
    static int background(String value){
        switch(value){case "Black":return 0xff000000;case "Navy":return 0xff14273e;case "Warm gray":return 0xff33302d;case "White":return 0xffffffff;default:return 0xff141a23;}
    }
    static int foreground(String value){switch(value){case "Black":return Color.BLACK;case "Warm white":return 0xffffedd2;case "Amber":return 0xffffc478;default:return Color.WHITE;}}
    private int alpha(int color,float fraction){return Color.argb(Math.round(Color.alpha(color)*fraction),Color.red(color),Color.green(color),Color.blue(color));}
    private float font(){return Math.max(12*density,Math.min(30*density,targetHeight*.33f))*profile.clamp("textSize",60,180)/100f;}
    private float extent(){
        if(profile.isVertical())return Math.max(72*density,font()*4.1f);
        // Every tile has fixed room for league, both logos, two scores and game status.
        return Math.max(260*density,font()*20f+profile.clamp("logoSize",50,160)*density*.7f);
    }
    private float speed(){return profile.clamp("speed",35,240)*density;}
    long cycleMs(){
        float span=(profile.isVertical()?targetHeight:targetWidth)+data.games.size()*extent();
        return Math.max(1000,(long)(1000*span/speed()));
    }
    long visibleMs(){
        if(profile.ticker()&&!data.games.isEmpty()&&"Full rotation".equals(profile.s("mode"))){
            return cycleMs()*profile.clamp("cycles",1,5);
        }
        return profile.clamp("duration",3,180)*1000L;
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        p.setColor(alpha(bg,profile.clamp("background",0,100)/100f));
        float r=profile.b("rounded")?8*density:0;
        c.drawRoundRect(new RectF(0,0,getWidth(),getHeight()),r,r,p);
        if(profile.weather())drawWeather(c);
        else if(profile.ticker())drawTicker(c);
        else drawFavorites(c);
        if(profile.ticker()&&!data.games.isEmpty())postInvalidateOnAnimation();
        else postInvalidateDelayed(1000);
    }
    private void text(Canvas c,String text,float x,float y,float font,float maxWidth,boolean bold,int color,Paint.Align align){
        p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(font);
        float width=p.measureText(text);if(width>maxWidth&&maxWidth>0)p.setTextSize(font*maxWidth/width);
        p.setTextAlign(align);p.setColor(alpha(color,fgScale));
        // Shadow keeps a transparent card readable without adding a solid panel.
        p.setShadowLayer(1.5f*density,0,density,alpha(fg==Color.BLACK?Color.WHITE:Color.BLACK,.6f*fgScale));
        c.drawText(text,x,y,p);p.clearShadowLayer();
    }
    private static final class Line {String text;boolean strong;Line(String text,boolean strong){this.text=text;this.strong=strong;}}
    private void drawWeather(Canvas c){
        FeedData.Weather w=data.weather;
        List<Line> lines=new ArrayList<>();
        if(profile.b("clock"))lines.add(new Line(FeedData.time(new Date(),TimeZone.getDefault()),true));
        if(profile.b("weather")){
            lines.add(new Line(w==null?"Weather unavailable":w.temperature+"  "+w.condition,true));
            lines.add(new Line(profile.s("city")+(w!=null&&w.stale?" · cached":""),false));
        }
        if(profile.b("details"))lines.add(new Line(w==null?"Feels / High / Low unavailable":"Feels "+w.feels+"  H "+w.high+"  L "+w.low,false));
        if(profile.b("sun")){
            lines.add(new Line("Sunrise  "+(w==null?"—":w.sunrise),false));
            lines.add(new Line("Sunset   "+(w==null?"—":w.sunset),false));
        }
        if(profile.b("daylight"))lines.add(new Line("Daylight left  "+(w==null?"—":w.daylight),false));
        if(lines.isEmpty())lines.add(new Line("No content selected",false));
        if(w!=null&&w.stale&&!profile.b("weather"))lines.add(new Line("Cached weather",false));
        float pad=10*density;boolean horizontal="Horizontal".equals(profile.s("layout"));
        int columns=horizontal&&lines.size()>2?2:1,rows=(lines.size()+columns-1)/columns;
        float row=(getHeight()-2*pad)/Math.max(1,rows),col=(getWidth()-2*pad)/columns;
        for(int i=0;i<lines.size();i++){
            Line l=lines.get(i);int x=i/rows,y=i%rows;
            float base=Math.min(row*.70f,(l.strong?25:17)*density*profile.clamp("textSize",60,180)/100f);
            float left=pad+x*col;
            // Use an actual weather glyph, with condition text beside it.
            if(w!=null&&profile.b("weather")&&l.text.startsWith(w.temperature)&&col>100*density){
                float radius=Math.min(row*.20f,9*density);weatherIcon(c,left+radius,pad+y*row+row*.50f,radius,w);left+=radius*2+5*density;
            }
            text(c,l.text,left,pad+y*row+row*.72f,Math.max(8,base),pad+(x+1)*col-left-3*density,l.strong,fg,Paint.Align.LEFT);
        }
    }
    private void weatherIcon(Canvas c,float x,float y,float r,FeedData.Weather w){
        if(w.code<0)return;
        p.setColor(alpha(0xffffc76a,fgScale));
        if(w.code<=2){c.drawCircle(x,y-r*.15f,r*.75f,p);if(!w.day){p.setColor(alpha(bg,fgScale));c.drawCircle(x+r*.4f,y-r*.5f,r*.60f,p);}if(w.code==0)return;}
        p.setColor(alpha(0xffc9d2dc,fgScale));c.drawCircle(x-r*.5f,y,r*.6f,p);c.drawCircle(x+r*.15f,y-r*.3f,r*.72f,p);c.drawRoundRect(new RectF(x-r,y,x+r,y+r*.50f),r/3,r/3,p);
        if(w.code>=51){p.setColor(alpha(0xffb5dcf5,fgScale));p.setStrokeWidth(Math.max(1,r*.18f));for(int i=-1;i<=1;i++)c.drawLine(x+i*r*.55f,y+r*.65f,x+i*r*.55f-r*.2f,y+r*1.1f,p);}
    }
    private void drawTicker(Canvas c){
        int count=data.games.size();
        if(count==0){String message=data.failed.isEmpty()?"No matching games":"Scores unavailable";
            text(c,message,getWidth()/2f,getHeight()/2f+font()*.33f,font(),getWidth()*.92f,true,fg,Paint.Align.CENTER);return;}
        boolean vertical=profile.isVertical();float viewport=vertical?getHeight():getWidth();
        float tile=extent(),span=viewport+count*tile;
        float traveled=(SystemClock.uptimeMillis()-start)*speed()/1000f;
        float offset=traveled%span;boolean reverse="Right".equals(profile.s("direction"))||"Down".equals(profile.s("direction"));
        // The first match enters at the edge; every match traverses the full viewport.
        for(int i=0;i<count;i++){
            float at=viewport+i*tile-offset;
            if(reverse)at=viewport-at-tile;
            if(at+tile<0||at>viewport)continue;
            FeedData.Game game=data.games.get(i);
            if(vertical)verticalGame(c,game,0,at,getWidth(),tile);
            else horizontalGame(c,game,at,0,tile,getHeight());
        }
        if(!data.failed.isEmpty()||!data.limited.isEmpty()||data.stale){
            String note=data.stale?"CACHED":!data.failed.isEmpty()?"PARTIAL":"FEATURED";
            float fs=11*density,ww=72*density,hh=18*density;p.setColor(alpha(bg,.9f));c.drawRect(getWidth()-ww,0,getWidth(),hh,p);
            text(c,note,getWidth()-3*density,hh*.78f,fs,ww-4*density,true,fg,Paint.Align.RIGHT);
        }
    }
    private String shortLeague(String value){
        if("NCAA Football".equals(value))return "CFB";
        if("NCAA Men's Basketball".equals(value))return "NCAAM";
        if("NCAA Women's Basketball".equals(value))return "NCAAW";
        return value;
    }
    private void logo(Canvas c,FeedData.Team team,float x,float y,float size){
        if(!profile.b("logos")||size<=0)return;
        Bitmap b=repo.logo(team.logo,this::invalidate);
        if(b==null)return;float scale=Math.min(size/b.getWidth(),size/b.getHeight());float w=b.getWidth()*scale,h=b.getHeight()*scale;
        p.setColor(Color.WHITE);p.setAlpha(Math.round(255*fgScale));c.drawBitmap(b,null,new RectF(x+(size-w)/2,y+(size-h)/2,x+(size+w)/2,y+(size+h)/2),p);p.setAlpha(255);
    }
    private void horizontalGame(Canvas c,FeedData.Game game,float x,float y,float width,float height){
        float pad=8*density,fs=Math.min(font(),height*.34f),small=fs*.62f;
        float logo=profile.b("logos")?Math.min(height*.52f,28*density*profile.clamp("logoSize",50,160)/100f):0;
        float leagueW=55*density,statusW=width*.22f;
        float teamW=(width-leagueW-statusW-pad*3)/2f,base=y+height*.62f;
        text(c,shortLeague(game.league),x+pad,base,small,leagueW-pad,false,fg,Paint.Align.LEFT);
        float a=x+leagueW,b=a+teamW;
        logo(c,game.away,a,y+(height-logo)/2,logo);
        text(c,game.away.label(profile.b("ranks"))+" "+game.away.score,a+logo+3*density,base,fs,teamW-logo-pad,true,fg,Paint.Align.LEFT);
        logo(c,game.home,b,y+(height-logo)/2,logo);
        text(c,game.home.label(profile.b("ranks"))+" "+game.home.score,b+logo+3*density,base,fs,teamW-logo-pad,true,fg,Paint.Align.LEFT);
        text(c,game.status+(game.stale?" *":""),x+width-pad,base,small,statusW,true,fg,Paint.Align.RIGHT);
        p.setColor(alpha(fg,.22f*fgScale));c.drawRect(x+width-density,y+pad,x+width,y+height-pad,p);
    }
    private void verticalGame(Canvas c,FeedData.Game game,float x,float y,float width,float height){
        float pad=8*density,fs=Math.min(font(),height*.24f),small=fs*.68f;
        float logo=profile.b("logos")?Math.min(height*.26f,27*density*profile.clamp("logoSize",50,160)/100f):0;
        text(c,shortLeague(game.league),x+pad,y+height*.22f,small,width*.30f,false,fg,Paint.Align.LEFT);
        text(c,game.status+(game.stale?" *":""),x+width-pad,y+height*.22f,small,width*.67f,true,fg,Paint.Align.RIGHT);
        for(int i=0;i<2;i++){
            FeedData.Team t=i==0?game.away:game.home;
            float cy=y+height*(i==0?.47f:.77f);logo(c,t,x+pad,cy-logo/2,logo);
            text(c,t.label(profile.b("ranks")),x+pad+logo+3*density,cy+fs*.32f,fs,width*.66f-logo,true,fg,Paint.Align.LEFT);
            text(c,t.score,x+width-pad,cy+fs*.32f,fs,width*.24f,true,fg,Paint.Align.RIGHT);
        }
        p.setColor(alpha(fg,.22f*fgScale));c.drawRect(x+pad,y+height-density,x+width-pad,y+height,p);
    }
    private void drawFavorites(Canvas c){
        if(data.games.isEmpty()){
            text(c,data.failed.isEmpty()?"No favorite games":"Scores unavailable",getWidth()/2f,getHeight()/2f,font(),getWidth()*.92f,true,fg,Paint.Align.CENTER);return;
        }
        int count=data.games.size();long millis=SystemClock.uptimeMillis()-start;int i=(int)(millis/Math.max(1500,visibleMs()/count))%count;
        verticalGame(c,data.games.get(i),0,0,getWidth(),getHeight());
    }
}
