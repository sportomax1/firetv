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
    private final List<Tile> tiles=new ArrayList<>();
    private float contentSpan=0;
    private static final class Tile {
        final TickerLayout.Entry entry;final float offset,extent;
        Tile(TickerLayout.Entry entry,float offset,float extent){this.entry=entry;this.offset=offset;this.extent=extent;}
    }
    OverlayView(Context c,OverlayConfig.Profile profile,FeedData.Result data,FeedRepository repo,int width,int height){
        super(c);this.profile=profile;this.data=data;this.repo=repo;targetWidth=width;targetHeight=height;
        density=c.getResources().getDisplayMetrics().density;
        fgScale=profile.clamp("foreground",0,100)/100f;
        fg=foreground(profile.s("textColor"));bg=background(profile.s("color"));
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
        if(profile.ticker())for(TickerLayout.Entry entry:TickerLayout.entries(data.games,profile.headers())){
            float extent=tileExtent(entry);
            tiles.add(new Tile(entry,contentSpan,extent));contentSpan+=extent;
        }
    }
    static int background(String value){
        switch(value){case "Black":return 0xff000000;case "Navy":return 0xff14273e;case "Warm gray":return 0xff33302d;case "White":return 0xffffffff;default:return 0xff141a23;}
    }
    static int foreground(String value){switch(value){case "Black":return Color.BLACK;case "Warm white":return 0xffffedd2;case "Amber":return 0xffffc478;default:return Color.WHITE;}}
    private int alpha(int color,float fraction){return Color.argb(Math.round(Color.alpha(color)*fraction),Color.red(color),Color.green(color),Color.blue(color));}
    private float font(){return Math.max(12*density,Math.min(30*density,targetHeight*.33f))*profile.clamp("textSize",60,180)/100f;}
    private float measured(String text,float size,boolean bold){
        p.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));p.setTextSize(size);
        return p.measureText(text);
    }
    private float tickerFont(){return Math.min(font(),targetHeight*.34f);}
    private float tickerLogo(){return profile.b("logos")?Math.min(targetHeight*.52f,28*density*profile.clamp("logoSize",50,160)/100f):0;}
    private String teamText(FeedData.Team team){return team.label(profile.b("ranks"))+" "+team.score;}
    private String statusText(FeedData.Game g){return g.status+(g.stale?" *":"");}
    private float statusWidth(FeedData.Game g){return Math.min(105*density,measured(statusText(g),tickerFont()*.67f,true));}
    private float teamWidth(FeedData.Team team){float logo=tickerLogo();return measured(teamText(team),tickerFont(),true)+(logo>0?logo+3*density:0);}
    private float tileExtent(TickerLayout.Entry entry){
        float pad=5*density;
        if(profile.isVertical()){
            // Vertical strip: a short league header followed by compact two-team cards.
            return entry.header()?Math.max(23*density,font()*1.2f):Math.max(64*density,font()*3.2f);
        }
        if(entry.header())return measured(shortLeague(entry.league),tickerFont()*.75f,true)+4*pad;
        FeedData.Game g=entry.game;
        return teamWidth(g.away)+teamWidth(g.home)+statusWidth(g)+5*pad;
    }
    private float speed(){return profile.clamp("speed",35,240)*density;}
    long cycleMs(){
        float span=contentSpan+(profile.continuous()?0:profile.isVertical()?targetHeight:targetWidth);
        return Math.max(1000,(long)Math.ceil(1000*span/speed()));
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
        if(contentSpan<=0)return;
        float traveled=(SystemClock.uptimeMillis()-start)*speed()/1000f;
        boolean reverse="Right".equals(profile.s("direction"))||"Down".equals(profile.s("direction"));
        // Continuous mode repeats back-to-back without a viewport-sized blank gap.
        // Scheduled rotations still let every item enter and leave the screen.
        if(profile.continuous()){
            float offset=traveled%contentSpan;
            for(float base=-offset;base<viewport;base+=contentSpan)drawRun(c,base,viewport,vertical,reverse);
        }else{
            float offset=traveled%(viewport+contentSpan);
            drawRun(c,viewport-offset,viewport,vertical,reverse);
        }
        if(!data.failed.isEmpty()||!data.limited.isEmpty()||data.stale){
            String note=data.stale?"CACHED":!data.failed.isEmpty()?"PARTIAL":"FEATURED";
            float fs=11*density,ww=72*density,hh=18*density;p.setColor(alpha(bg,.9f));c.drawRect(getWidth()-ww,0,getWidth(),hh,p);
            text(c,note,getWidth()-3*density,hh*.78f,fs,ww-4*density,true,fg,Paint.Align.RIGHT);
        }
    }
    private void drawRun(Canvas c,float base,float viewport,boolean vertical,boolean reverse){
        for(Tile tile:tiles){
            float at=base+tile.offset;
            if(reverse)at=viewport-at-tile.extent;
            if(at+tile.extent<0||at>viewport)continue;
            if(tile.entry.header()){
                float x=vertical?0:at,y=vertical?at:0;
                float w=vertical?getWidth():tile.extent,h=vertical?tile.extent:getHeight();
                p.setColor(alpha(fg,.13f*fgScale));c.drawRect(x,y,x+w,y+h,p);
                text(c,shortLeague(tile.entry.league),x+w/2,y+h*.64f,
                    vertical?Math.min(font(),h*.48f):tickerFont()*.75f,w-6*density,true,fg,Paint.Align.CENTER);
            }else if(vertical)verticalTickerGame(c,tile.entry.game,0,at,getWidth(),tile.extent);
            else horizontalGame(c,tile.entry.game,at,0,tile.extent,getHeight());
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
        float pad=5*density,fs=tickerFont(),logo=tickerLogo(),base=y+height*.62f;
        float cursor=x+pad;
        for(FeedData.Team team:new FeedData.Team[]{game.away,game.home}){
            float tw=teamWidth(team),left=cursor;
            if(logo>0){logo(c,team,cursor,y+(height-logo)/2,logo);cursor+=logo+3*density;}
            String value=teamText(team);float textWidth=measured(value,fs,true);
            text(c,value,cursor,base,fs,textWidth+1,true,fg,Paint.Align.LEFT);
            // Advance by measured text rather than allocating a fixed-width team slot.
            cursor=left+tw+pad;
        }
        text(c,statusText(game),cursor,base,fs*.67f,Math.max(1,statusWidth(game)),true,fg,Paint.Align.LEFT);
        p.setColor(alpha(fg,.24f*fgScale));c.drawRect(x+width-density,y+pad,x+width,y+height-pad,p);
    }
    private void verticalTickerGame(Canvas c,FeedData.Game game,float x,float y,float width,float height){
        float pad=5*density,fs=Math.min(font(),height*.26f),small=fs*.65f;
        float logo=profile.b("logos")?Math.min(height*.26f,27*density*profile.clamp("logoSize",50,160)/100f):0;
        text(c,statusText(game),x+width-pad,y+height*.18f,small,width-2*pad,true,fg,Paint.Align.RIGHT);
        for(int i=0;i<2;i++){
            FeedData.Team t=i==0?game.away:game.home;float cy=y+height*(i==0?.46f:.77f);
            logo(c,t,x+pad,cy-logo/2,logo);
            text(c,t.label(profile.b("ranks")),x+pad+(logo>0?logo+3*density:0),cy+fs*.32f,fs,Math.max(1,width*.62f-logo-pad),true,fg,Paint.Align.LEFT);
            text(c,t.score,x+width-pad,cy+fs*.32f,fs,width*.23f,true,fg,Paint.Align.RIGHT);
        }
        p.setColor(alpha(fg,.22f*fgScale));c.drawRect(x+pad,y+height-density,x+width-pad,y+height,p);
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
