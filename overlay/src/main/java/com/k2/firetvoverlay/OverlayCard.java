package com.k2.firetvoverlay;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.view.View;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/** Scales a compact card to the TV rather than relying on device DPI. */
final class OverlayCard extends View {
    private static final int WHITE=Color.WHITE, MUTED=0xffc3ccd5, ORANGE=0xffff9d54, PANEL=0xff141a23;
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    private OverlayData.Weather weather;
    private OverlayData.Game game;
    private boolean weatherDone,gameDone;
    private Bitmap firstLogo,secondLogo;
    OverlayCard(Context context) { super(context);setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO); }
    void update(OverlayData.Weather weather,boolean weatherDone,OverlayData.Game game,boolean gameDone,Bitmap first,Bitmap second) {
        this.weather=weather;this.weatherDone=weatherDone;this.game=game;this.gameDone=gameDone;
        firstLogo=first;secondLogo=second;invalidate();
    }
    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        c.save();c.scale(getWidth()/300f,getHeight()/213f);
        p.setColor(PANEL);c.drawRoundRect(new RectF(0,0,300,213),15,15,p);
        String now=new SimpleDateFormat("h:mm a",Locale.US).format(new Date());
        label(c,now,16,34,27,WHITE,true,false);
        label(c,"PARKER, CO",17,56,12,MUTED,false,false);
        if(weather!=null) {
            weatherIcon(c,192,28,weather);
            label(c,weather.temperature,284,34,26,WHITE,true,true);
            fit(c,weather.description,284,56,12,102,MUTED,false,true);
        } else label(c,weatherDone?"Weather unavailable":"Weather loading…",284,51,12,MUTED,false,true);
        p.setColor(0xff4c5865);c.drawRect(16,70,284,71,p);
        if(game==null) {
            label(c,"CLEVELAND BROWNS",16,96,15,ORANGE,true,false);
            label(c,gameDone?"Score unavailable":"Checking score…",16,125,17,WHITE,false,false);
        } else {
            row(c,game.first,firstLogo,88);
            if(game.second!=null)row(c,game.second,secondLogo,137);
            fit(c,game.status,150,199,14,266,MUTED,false,false,true);
        }
        c.restore();
        postInvalidateDelayed(1000);
    }
    private void row(Canvas c,OverlayData.Team team,Bitmap logo,float y) {
        if(team==null)return;
        if(logo!=null) {
            float scale=Math.min(42f/logo.getWidth(),42f/logo.getHeight());
            float w=logo.getWidth()*scale,h=logo.getHeight()*scale;
            p.setColor(WHITE);
            c.drawBitmap(logo,null,new RectF(38-w/2,y+20-h/2,38+w/2,y+20+h/2),p);
        } else {
            p.setColor("CLE".equals(team.abbreviation)?0xffac4e13:0xff495768);
            c.drawCircle(38,y+20,19,p);
            fit(c,team.abbreviation,38,y+24,11,32,WHITE,true,false,true);
        }
        label(c,team.abbreviation,69,y+27,23,"CLE".equals(team.abbreviation)?ORANGE:WHITE,true,false);
        label(c,team.score,282,y+30,31,WHITE,true,true);
    }
    private void weatherIcon(Canvas c,float x,float y,OverlayData.Weather weather) {
        int code=weather.code;
        if(code==0||code==1||code==2) {
            p.setColor(0xffffca69);c.drawCircle(x,y,10,p);
            if(!weather.day) {
                p.setColor(PANEL);c.drawCircle(x+5,y-5,9,p);
            } else {
                p.setStrokeWidth(2);
                for(int i=0;i<8;i++) {
                    double a=i*Math.PI/4;
                    c.drawLine(x+(float)Math.cos(a)*13,y+(float)Math.sin(a)*13,
                        x+(float)Math.cos(a)*17,y+(float)Math.sin(a)*17,p);
                }
            }
            if(code==0)return;
        }
        p.setColor(0xffcbd5df);
        c.drawCircle(x-8,y+4,8,p);c.drawCircle(x+2,y-1,10,p);c.drawCircle(x+11,y+5,7,p);
        c.drawRoundRect(new RectF(x-16,y+4,x+18,y+13),6,6,p);
        if((code>=71&&code<=77)||code==85||code==86) {
            p.setColor(WHITE);
            for(int i=-1;i<=1;i++)c.drawCircle(x+i*9,y+19,2.2f,p);
        } else if(code>=95) {
            p.setColor(0xffffca69);
            android.graphics.Path bolt=new android.graphics.Path();
            bolt.moveTo(x+3,y+8);bolt.lineTo(x-5,y+19);bolt.lineTo(x+1,y+19);
            bolt.lineTo(x-2,y+27);bolt.lineTo(x+10,y+15);bolt.lineTo(x+3,y+15);bolt.close();
            c.drawPath(bolt,p);
        } else if(code>=51) {
            p.setStrokeWidth(2.3f);p.setColor(0xff95c8ed);
            for(int i=-1;i<=1;i++)c.drawLine(x+i*9,y+16,x+i*9-3,y+21,p);
        } else if(code==45||code==48) {
            p.setStrokeWidth(2);
            c.drawLine(x-13,y+17,x+14,y+17,p);c.drawLine(x-8,y+22,x+9,y+22,p);
        }
    }
    private void label(Canvas c,String text,float x,float y,float size,int color,boolean bold,boolean right) {
        fit(c,text,x,y,size,999,color,bold,right,false);
    }
    private void fit(Canvas c,String text,float x,float y,float size,float maxWidth,int color,boolean bold,boolean right) {
        fit(c,text,x,y,size,maxWidth,color,bold,right,false);
    }
    private void fit(Canvas c,String text,float x,float y,float size,float maxWidth,int color,boolean bold,boolean right,boolean center) {
        p.setColor(color);p.setTypeface(bold?Typeface.create("sans-serif",Typeface.BOLD):Typeface.create("sans-serif",Typeface.NORMAL));
        p.setTextSize(size);p.setTextAlign(center?Paint.Align.CENTER:right?Paint.Align.RIGHT:Paint.Align.LEFT);
        float measure=p.measureText(text);
        if(measure>maxWidth)p.setTextSize(size*maxWidth/measure);
        c.drawText(text,x,y,p);
    }
}
