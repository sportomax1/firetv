package com.k2.firetvoverlay;

import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.text.InputType;
import android.view.*;
import android.widget.*;
import java.util.*;
import org.json.JSONObject;

public final class SettingsActivity extends Activity {
    static volatile boolean visible=false;
    private static final int BG=0xff111923,PANEL=0xff253449,FOCUS=0xff465f79,INK=0xfff2f5f8,MUTED=0xffa9b8c9,ACCENT=0xffe1bd8b;
    private OverlayConfig config;
    private List<OverlayConfig.Profile> profiles;
    private LinearLayout list;
    private ScrollView scroll;
    private String page="home",selected=null;
    private boolean requestedPermission=false;
    @Override public void onCreate(Bundle b){
        super.onCreate(b);config=new OverlayConfig(this);profiles=config.load();getWindow().setBackgroundDrawable(new ColorDrawable(BG));
        render();
    }
    @Override protected void onResume(){
        super.onResume();visible=true;
        if(Settings.canDrawOverlays(this)&&config.enabled()&&!OverlayService.running)OverlayService.send(this,OverlayService.RELOAD,null);
        if(requestedPermission){requestedPermission=false;render();}
    }
    @Override protected void onPause(){visible=false;super.onPause();}
    @Override public void onBackPressed(){
        if("home".equals(page)){super.onBackPressed();return;}
        if("simple".equals(page)||"advancedHome".equals(page)){page="home";selected=null;}
        else if("general".equals(page)||"profile".equals(page)){page="advancedHome";selected=null;}
        else page="profile";
        render();
    }
    private int dp(float v){return Math.round(getResources().getDisplayMetrics().density*v);}
    private void render(){
        String oldFocus=null;View v=getCurrentFocus();if(v!=null&&v.getTag() instanceof String)oldFocus=(String)v.getTag();
        LinearLayout root=new LinearLayout(this);root.setOrientation(LinearLayout.VERTICAL);root.setBackgroundColor(BG);
        root.setPadding(dp(28),dp(16),dp(28),dp(15));
        TextView heading=label("K2 Overlay",30,INK,true);root.addView(heading);
        String subtitle="home".equals(page)?"TV overlays  •  "+(config.enabled()?"Automatic enabled":"Automatic disabled")+
            "  •  "+(Settings.canDrawOverlays(this)?"Permission granted":"Permission required"):"general".equals(page)?"General settings":"advancedHome".equals(page)?"More settings":"simple".equals(page)?name():name()+"  /  "+("profile".equals(page)?"Settings":page);
        root.addView(label(subtitle,15,MUTED,false));
        scroll=new ScrollView(this);scroll.setFillViewport(false);scroll.setFocusable(false);
        scroll.setDescendantFocusability(ViewGroup.FOCUS_AFTER_DESCENDANTS);
        list=new LinearLayout(this);list.setOrientation(LinearLayout.VERTICAL);list.setPadding(0,dp(12),0,dp(8));
        scroll.addView(list,new ScrollView.LayoutParams(-1,-2));root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(label("D-pad to navigate  •  Select to change  •  Back to return",12,MUTED,false));
        setContentView(root);
        if("home".equals(page))home();else if("simple".equals(page))simpleMenu();
        else if("advancedHome".equals(page))advancedHome();else if("general".equals(page))general();else if("profile".equals(page))profileMenu();
        else if("Schedule".equals(page))schedule();else if("Appearance".equals(page))appearance();else if("Content".equals(page))content();
        View focus=oldFocus==null?null:list.findViewWithTag(oldFocus);
        if(focus==null)focus=list.getChildCount()>0?firstButton(list):null;
        if(focus!=null){final View target=focus;target.post(()->{target.requestFocus();});}
    }
    private View firstButton(ViewGroup group){for(int i=0;i<group.getChildCount();i++){View v=group.getChildAt(i);if(v instanceof Button)return v;if(v instanceof ViewGroup){View b=firstButton((ViewGroup)v);if(b!=null)return b;}}return null;}
    private TextView label(String value,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(size);t.setTextColor(color);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private GradientDrawable bg(int color,boolean focus){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(7));g.setStroke(dp(focus?2:1),focus?ACCENT:0xff32445a);return g;
    }
    private Button button(String key,String label,String detail,Runnable action){
        Button b=new Button(this);b.setTag(key);b.setText(label+(detail.isEmpty()?"":"    •    "+detail));b.setTextColor(INK);b.setTextSize(17);
        b.setAllCaps(false);b.setGravity(Gravity.CENTER_VERTICAL|Gravity.LEFT);b.setPadding(dp(16),dp(8),dp(16),dp(8));b.setMinHeight(dp(50));b.setFocusable(true);
        StateListDrawable states=new StateListDrawable();states.addState(new int[]{android.R.attr.state_focused},bg(FOCUS,true));states.addState(new int[]{android.R.attr.state_pressed},bg(FOCUS,true));states.addState(new int[]{},bg(PANEL,false));b.setBackground(states);
        b.setOnClickListener(v->action.run());return b;
    }
    private void row(String key,String label,String detail,Runnable action){
        Button b=button(key,label,detail,action);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(7);list.addView(b,lp);
    }
    private void section(String title){TextView t=label(title,14,ACCENT,true);t.setPadding(0,dp(12),0,dp(7));list.addView(t);}
    private void note(String title){TextView t=label(title,14,MUTED,false);t.setPadding(dp(4),dp(6),dp(4),dp(12));list.addView(t);}
    private String on(boolean value){return value?"On":"Off";}
    private String name(){OverlayConfig.Profile p=current();return p==null?"Overlay":p.s("name");}
    private OverlayConfig.Profile current(){for(OverlayConfig.Profile p:profiles)if(p.s("id").equals(selected))return p;return null;}
    private void go(String next){page=next;render();}
    private void reloadService(){
        if(Settings.canDrawOverlays(this)&&config.enabled())OverlayService.send(this,OverlayService.RELOAD,null);
        else if(OverlayService.running)OverlayService.send(this,OverlayService.STOP,null);
    }
    private void save(){config.save(profiles);reloadService();render();}
    private void permission(){
        if(Settings.canDrawOverlays(this)){Toast.makeText(this,"Overlay permission already granted",Toast.LENGTH_SHORT).show();return;}
        try{requestedPermission=true;startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
        catch(Exception e){requestedPermission=false;new AlertDialog.Builder(this).setTitle("Overlay permission").setMessage("This Fire OS version may not provide the permission screen. From your computer, run: adb shell appops set com.k2.firetvoverlay SYSTEM_ALERT_WINDOW allow").setPositiveButton("OK",null).show();}
    }
    // MVP: two primary profiles and direct settings; advanced/custom profiles remain accessible.
    private OverlayConfig.Profile primary(String type){
        for(OverlayConfig.Profile p:profiles)if(type.equals(p.s("type")))return p;
        return null;
    }
    private void openPrimary(String type){
        OverlayConfig.Profile p=primary(type);
        if(p==null){p=OverlayConfig.preset(type,0);p.put("enabled",false);profiles.add(p);config.save(profiles);}
        selected=p.s("id");go("simple");
    }
    private void home(){
        if(!Settings.canDrawOverlays(this))row("permission","Grant display-over-apps permission","Required",this::permission);
        OverlayConfig.Profile weather=primary(OverlayConfig.WEATHER),sports=primary(OverlayConfig.TICKER);
        section("Overlay profiles");
        row("weather-main","Time & weather",weather==null?"Off":on(weather.b("enabled"))+"  /  Every "+weather.interval()+" min  /  "+weather.s("position"),()->openPrimary(OverlayConfig.WEATHER));
        row("sports-main","Sports ticker",sports==null?"Off":on(sports.b("enabled"))+"  /  "+leagueSummary(sports)+"  /  "+daysLabel(sports.n("days")),()->openPrimary(OverlayConfig.TICKER));
        section("On demand");
        row("scores-now","Show K2 Scores","Manual sports ticker",()->{
            if(!Settings.canDrawOverlays(this)){permission();return;}
            OverlayService.send(this,OverlayService.PREVIEW_SCORES,null);
        });
        note("Try the microphone remote command: Open K2 Scores. Alexa recognition of sideloaded apps varies by Fire TV.");
        section("Startup");
        row("master","Automatic overlays",on(config.enabled()),()->{
            config.set("enabled",!config.enabled());
            if(config.enabled()&&Settings.canDrawOverlays(this))OverlayService.send(this,OverlayService.START,null);
            else if(!config.enabled())OverlayService.send(this,OverlayService.STOP,null);
            render();
        });
        row("boot","Start automatically after Fire TV restart",on(config.boot()),()->{config.set("boot",!config.boot());render();});
        row("more","More settings","Custom profiles and advanced options",()->go("advancedHome"));
        note("Settings save automatically. Press Back to resume scheduled overlays.");
    }
    private void simpleMenu(){
        OverlayConfig.Profile p=current();
        if(p==null){go("home");return;}
        row("back","‹ Overlay profiles","",()->go("home"));
        toggle(p,"enabled","Enabled");
        row("preview","Preview now","",()->{
            if(!Settings.canDrawOverlays(this)){permission();return;}
            OverlayService.send(this,OverlayService.PREVIEW,p.s("id"));
        });
        if(p.weather()){
            section("Show");
            toggle(p,"clock","Time");
            toggle(p,"weather","Weather");
            toggle(p,"date","Date");
            row("location","Weather location",p.s("city"),()->locationSearch(p));
            section("When");
            simpleFrequency(p);
            numberList(p,"duration","Display for",new int[]{3,5,10,15,30,60}," sec");
            row("position","Position",p.s("position"),()->pick("Position",OverlayConfig.POSITIONS,p.s("position"),v->{p.position(v);save();}));
        }else{
            section("Leagues (select any)");
            leagueButtons(p);
            section("When");
            row("days","Show on",daysLabel(p.n("days")),()->mask(p,"days","Show on",new String[]{"Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"}));
            simpleFrequency(p);
            String[] positions={"Bottom center","Top center","Center left","Center right"};
            String[] labels={"Bottom","Top","Left","Right"};
            int i=Arrays.asList(positions).indexOf(p.s("position"));
            row("position","Ticker location",i<0?p.s("position"):labels[i],()->pick("Ticker location",labels,i<0?"":labels[i],v->{p.position(positions[Arrays.asList(labels).indexOf(v)]);save();}));
            int speed=p.n("speed");
            row("speed","Scroll speed",speed==OverlayConfig.SLOW_SPEED?"Slow":speed==OverlayConfig.NORMAL_SPEED?"Normal":speed==OverlayConfig.FAST_SPEED?"Fast":speed+" dp/sec",
                ()->pick("Scroll speed",new String[]{"Slow","Normal","Fast"},speed==OverlayConfig.SLOW_SPEED?"Slow":speed==OverlayConfig.NORMAL_SPEED?"Normal":"Fast",v->{p.put("speed","Slow".equals(v)?OverlayConfig.SLOW_SPEED:"Normal".equals(v)?OverlayConfig.NORMAL_SPEED:OverlayConfig.FAST_SPEED);save();}));
            row("headers","League dividers",on(p.headers()),()->{p.put("headers",!p.headers());save();});
        }
        number(p,"background","Background opacity",0,100,5,"%");
    }
    private void simpleFrequency(OverlayConfig.Profile p){
        LinkedHashSet<Integer> values=new LinkedHashSet<>(Arrays.asList(1,5,10,15,30,60,p.interval()));
        List<Integer> times=new ArrayList<>(values);Collections.sort(times);
        List<String> labels=new ArrayList<>();List<Integer> minutes=new ArrayList<>();
        if(p.ticker()){labels.add("Continuous");minutes.add(0);}
        for(int v:times){labels.add("Every "+v+" min");minutes.add(v);}
        String now=p.continuous()?"Continuous":"Every "+p.interval()+" min";
        row("interval","Frequency",now,()->pick("Frequency",labels.toArray(new String[0]),now,v->{
            int n=minutes.get(labels.indexOf(v));
            if(n==0)p.put("mode","Continuous");
            else {p.put("interval",n);if(p.ticker())p.put("mode","Full rotation").put("cycles",1);}
            save();
        }));
        if(p.ticker())note(p.continuous()?"Runs throughout selected days (pauses for other overlays).":("Timed".equals(p.s("mode"))?"Existing custom duration: "+p.n("duration")+" seconds. Selecting frequency changes to one rotation.":"Scrolls through "+p.clamp("cycles",1,5)+" complete rotation(s) each time."));
    }
    private void leagueButtons(OverlayConfig.Profile p){
        String[] labels={"NFL","NBA","NHL","MLB","College football","College basketball"};
        for(int i=0;i<labels.length;i+=2){
            LinearLayout pair=new LinearLayout(this);pair.setOrientation(LinearLayout.HORIZONTAL);
            for(int j=i;j<i+2;j++){
                final int bit=j;
                // College basketball is men's by default; the women's feed remains available
                // in the advanced settings without silently clearing an existing selection.
                boolean checked=(p.n("leagueMask")&(1<<bit))!=0;
                Button b=button("league-"+bit,labels[bit],checked?"On":"Off",()->{p.put("leagueMask",p.n("leagueMask")^(1<<bit));save();});
                LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
                lp.bottomMargin=dp(7);if(j==i)lp.rightMargin=dp(7);pair.addView(b,lp);
            }
            list.addView(pair,new LinearLayout.LayoutParams(-1,-2));
        }
        if((p.n("leagueMask")&64)!=0)row("women","Women's college basketball","On",()->{p.put("leagueMask",p.n("leagueMask")&~64);save();});
    }
    private void locationSearch(OverlayConfig.Profile p){
        edit("Search city or ZIP code",p.s("city"),InputType.TYPE_CLASS_TEXT,q->{
            String query=q.trim();
            if(query.length()<2){Toast.makeText(this,"Enter a city or ZIP code",Toast.LENGTH_SHORT).show();return;}
            AlertDialog progress=new AlertDialog.Builder(this).setTitle("Finding location…").setMessage("Searching for "+query).setNegativeButton("Cancel",null).create();
            progress.show();
            new Thread(()->{
                try{
                    List<FeedRepository.Location> locations=FeedRepository.searchLocations(query);
                    runOnUiThread(()->{
                        if(isFinishing()||isDestroyed()||!progress.isShowing())return;
                        progress.dismiss();
                        if(locations.isEmpty()){Toast.makeText(this,"No matches. Try a more specific city or ZIP.",Toast.LENGTH_LONG).show();return;}
                        String[] names=new String[locations.size()];for(int i=0;i<names.length;i++)names[i]=locations.get(i).label;
                        new AlertDialog.Builder(this).setTitle("Choose location").setItems(names,(d,i)->{
                            FeedRepository.Location l=locations.get(i);
                            p.put("city",l.label).put("lat",l.latitude).put("lon",l.longitude);save();
                        }).setNegativeButton("Cancel",null).show();
                    });
                }catch(Exception e){
                    runOnUiThread(()->{if(isFinishing()||isDestroyed()||!progress.isShowing())return;progress.dismiss();Toast.makeText(this,"Location search unavailable. Your previous location is unchanged.",Toast.LENGTH_LONG).show();});
                }
            },"k2-location-search").start();
        });
    }
    private void advancedHome(){
        row("back","‹ Main settings","",()->go("home"));
        if(!Settings.canDrawOverlays(this))row("permission","Grant display-over-apps permission","Required",this::permission);
        row("master","Automatic overlays",on(config.enabled()),()->{config.set("enabled",!config.enabled());if(config.enabled()&&Settings.canDrawOverlays(this))OverlayService.send(this,OverlayService.START,null);else if(!config.enabled())OverlayService.send(this,OverlayService.STOP,null);render();});
        section("Your overlays");
        for(OverlayConfig.Profile p:profiles){
            String detail=on(p.b("enabled"))+"  /  "+(p.scoreTrigger()?"Score changes":p.continuous()?"Continuous":p.interval()+" min")+"  /  "+p.s("position");
            row("profile-"+p.s("id"),p.s("name"),detail,()->{selected=p.s("id");go("profile");});
        }
        row("add","+ Add overlay","Choose a preset",this::add);
        row("general","General settings","Startup, quiet hours, reset",()->go("general"));
        note("Automatic overlays pause while this settings screen is open. Preview works here immediately.");
    }
    private void add(){
        String[] items={"Time & weather","Sunrise & sunset only","NFL ticker","NBA ticker","NHL ticker","MLB ticker","NCAA football ticker","NCAA men's basketball ticker","NCAA women's basketball ticker","Favorite team alerts"};
        new AlertDialog.Builder(this).setTitle("Add overlay").setItems(items,(d,i)->{
            OverlayConfig.Profile p=i==0||i==1?OverlayConfig.preset(OverlayConfig.WEATHER,0):i==9?OverlayConfig.preset(OverlayConfig.FAVORITES,0):OverlayConfig.preset(OverlayConfig.TICKER,i-2);
            if(i==1)p.put("name","Sunrise & sunset").put("clock",false).put("weather",false).put("daylight",true).put("position","Bottom right").put("interval",30);
            profiles.add(p);selected=p.s("id");page="profile";save();
        }).setNegativeButton("Cancel",null).show();
    }
    private void general(){
        row("back","‹ Back","",()->go("advancedHome"));
        row("boot","Start after reboot",on(config.boot()),()->{config.set("boot",!config.boot());render();});
        row("quiet","Quiet hours",on(config.quiet()),()->{config.set("quiet",!config.quiet());reloadService();render();});
        if(config.quiet()){
            row("qs","Quiet hours start",hour(config.quietStart()),()->pickHour("Quiet hours start",config.quietStart(),n->{config.set("quietStart",n);reloadService();render();}));
            row("qe","Quiet hours end",hour(config.quietEnd()),()->pickHour("Quiet hours end",config.quietEnd(),n->{config.set("quietEnd",n);reloadService();render();}));
            note("Equal start/end means quiet all day. Overlays also pause whenever Fire OS reports sleep.");
        }
        row("permission","Overlay permission",Settings.canDrawOverlays(this)?"Granted":"Required",this::permission);
        row("reset","Restore default overlays","Replaces custom settings",()->new AlertDialog.Builder(this).setTitle("Restore defaults?").setMessage("Your custom overlay configurations will be replaced.").setPositiveButton("Restore",(d,w)->{config.reset();profiles=config.load();reloadService();go("home");}).setNegativeButton("Cancel",null).show());
        note("A foreground service manages all overlays. The separate K2 Launcher is unaffected.");
    }
    private void profileMenu(){
        final OverlayConfig.Profile p=current();if(p==null){go("home");return;}
        row("back","‹ All overlays","",()->go("advancedHome"));
        toggle(p,"enabled","Enabled");
        row("preview","Preview now","Show configured overlay",()->{
            if(!Settings.canDrawOverlays(this)){permission();return;}
            OverlayService.send(this,OverlayService.PREVIEW,p.s("id"));
        });
        row("name","Name",p.s("name"),()->edit("Overlay name",p.s("name"),InputType.TYPE_CLASS_TEXT,value->{if(!value.trim().isEmpty())p.put("name",value.trim());save();}));
        row("schedule","Schedule",p.scoreTrigger()?"Score changes":p.continuous()?"Continuous":p.interval()+" minutes",()->go("Schedule"));
        row("appearance","Appearance & placement",p.s("position")+" / "+p.n("background")+"% background",()->go("Appearance"));
        row("content","Content & data",p.weather()?p.s("city"):leagueSummary(p),()->go("Content"));
        row("duplicate","Duplicate overlay","Make a separate configuration",()->{OverlayConfig.Profile copy=p.copy(true);profiles.add(copy);selected=copy.s("id");save();});
        row("delete","Delete overlay","",()->new AlertDialog.Builder(this).setTitle("Delete "+p.s("name")+"?").setPositiveButton("Delete",(d,w)->{profiles.remove(p);selected=null;page="advancedHome";save();}).setNegativeButton("Cancel",null).show());
    }
    private void schedule(){
        OverlayConfig.Profile p=current();if(p==null){go("home");return;}
        row("back","‹ Overlay settings","",()->go("profile"));
        if(p.favorites())choose(p,"trigger","Trigger",new String[]{"Scheduled","Score changes"});
        if(p.ticker())choose(p,"mode","Display mode",new String[]{"Timed","Full rotation","Continuous"});
        if(!p.continuous()&&!p.scoreTrigger())numberList(p,"interval","Frequency",new int[]{1,5,10,15,30,45,60,75,90,105,120,135,150,165,180,195,210,225,240}," min");
        if(!p.ticker()||"Timed".equals(p.s("mode")))numberList(p,"duration","Display duration",new int[]{3,5,8,10,15,20,30,45,60,90,120,180}," sec");
        if(p.ticker()&&"Full rotation".equals(p.s("mode")))number(p,"cycles","Complete rotations",1,5,1,"");
        if(p.scoreTrigger())note("Favorite scores are checked every minute while enabled. First check establishes a baseline; later score or game-state changes trigger an alert.");
        row("days","Active days",daysLabel(p.n("days")),()->mask(p,"days","Active days",new String[]{"Sunday","Monday","Tuesday","Wednesday","Thursday","Friday","Saturday"}));
        row("start","Start hour",hour(p.n("start")),()->pickHour("Start hour",p.n("start"),n->{p.put("start",n);save();}));
        row("end","End hour",hour(p.n("end")),()->pickHour("End hour",p.n("end"),n->{p.put("end",n);save();}));
        number(p,"priority","Display priority",1,10,1," / 10");
        note("Times use the Fire TV clock. Equal start/end means all day. Simultaneous scheduled overlays are queued by priority to avoid covering one another.");
    }
    private void appearance(){
        OverlayConfig.Profile p=current();if(p==null){go("home");return;}
        row("back","‹ Overlay settings","",()->go("profile"));
        row("position","Screen position",p.s("position"),()->pick("Screen position",OverlayConfig.POSITIONS,p.s("position"),v->{p.position(v);save();}));
        number(p,"width","Width",10,100,1,"% of screen");
        number(p,"height","Height",5,100,1,"% of screen");
        number(p,"marginX","Horizontal edge margin",0,20,1,"%");
        number(p,"marginY","Vertical edge margin",0,20,1,"%");
        number(p,"background","Background opacity",0,100,5,"%");
        number(p,"foreground","Text / icon opacity",0,100,5,"%");
        choose(p,"color","Background color",new String[]{"Charcoal","Black","Navy","Warm gray","White"});
        choose(p,"textColor","Text color",new String[]{"White","Warm white","Amber","Black"});
        number(p,"textSize","Text size",60,180,10,"%");
        if(p.weather())choose(p,"layout","Card layout",new String[]{"Vertical","Horizontal"});
        else number(p,"logoSize","Team logo size",50,160,10,"%");
        if(p.ticker()){
            choose(p,"direction","Scroll direction",new String[]{"Auto","Left","Right","Up","Down"});
            number(p,"speed","Scroll speed",35,240,5," dp/sec");
            toggle(p,"headers","League headers / dividers");
        }
        toggle(p,"rounded","Rounded corners");
        choose(p,"animation","Entrance animation",new String[]{"None","Fade","Slide"});
        row("preview","Preview now","",()->{if(Settings.canDrawOverlays(this))OverlayService.send(this,OverlayService.PREVIEW,p.s("id"));else permission();});
    }
    private void content(){
        OverlayConfig.Profile p=current();if(p==null){go("home");return;}
        row("back","‹ Overlay settings","",()->go("profile"));
        if(p.weather()){
            toggle(p,"clock","Current time");
            toggle(p,"weather","Temperature / conditions");
            toggle(p,"date","Date");
            toggle(p,"details","Feels like / high / low");
            toggle(p,"daylight","Daylight remaining");
            choose(p,"units","Temperature units",new String[]{"Fahrenheit","Celsius"});
            row("city","Location label",p.s("city"),()->edit("Location label",p.s("city"),InputType.TYPE_CLASS_TEXT,v->{p.put("city",v.trim());save();}));
            row("lat","Latitude",String.valueOf(p.d("lat")),()->coordinate(p,"lat","Latitude",-90,90));
            row("lon","Longitude",String.valueOf(p.d("lon")),()->coordinate(p,"lon","Longitude",-180,180));
            note("Weather and daylight time use the selected coordinates and their local timezone. The clock uses the Fire TV timezone.");
        }else{
            row("leagues","Leagues",leagueSummary(p),()->mask(p,"leagueMask","Leagues",OverlayConfig.LEAGUES));
            if(!p.favorites())choose(p,"filter","Game filter",new String[]{"All games","Live only","Completed only","Upcoming only","Favorites","Top 25"});
            choose(p,"order","Ordering",new String[]{"Live first","Chronological","Favorites first","League sections"});
            toggle(p,"todayOnly","Today’s games only");
            toggle(p,"logos","Team logos");
            toggle(p,"ranks","College ranks");
            row("favorites","Favorite teams",p.s("favorites"),()->edit("Favorite teams (league:abbr or abbreviation, comma-separated)",p.s("favorites"),InputType.TYPE_CLASS_TEXT,v->{p.put("favorites",v.trim());save();}));
            note("College expanded feeds may fall back to ESPN's featured games. Other leagues use ESPN's standard scoreboard.");
        }
    }
    private void toggle(OverlayConfig.Profile p,String key,String label){row(key,label,on(p.b(key)),()->{p.put(key,!p.b(key));save();});}
    private interface StringAction{void set(String value);}
    private interface IntAction{void set(int value);}
    private void pick(String title,String[] labels,String now,StringAction done){
        int idx=Arrays.asList(labels).indexOf(now);
        new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(labels,idx,(d,i)->{d.dismiss();done.set(labels[i]);}).setNegativeButton("Cancel",null).show();
    }
    private void choose(OverlayConfig.Profile p,String key,String title,String[] labels){row(key,title,p.s(key),()->pick(title,labels,p.s(key),v->{p.put(key,v);save();}));}
    private void number(OverlayConfig.Profile p,String key,String title,int lo,int hi,int step,String suffix){
        int[] nums=new int[(hi-lo)/step+1];for(int i=0;i<nums.length;i++)nums[i]=lo+i*step;
        numberList(p,key,title,nums,suffix);
    }
    private void numberList(OverlayConfig.Profile p,String key,String title,int[] nums,String suffix){
        String[] labels=new String[nums.length];for(int i=0;i<nums.length;i++)labels[i]=nums[i]+suffix;
        row(key,title,p.n(key)+suffix,()->pick(title,labels,p.n(key)+suffix,v->{p.put(key,nums[Arrays.asList(labels).indexOf(v)]);save();}));
    }
    private String hour(int h){return String.format(Locale.US,"%02d:00",h);}
    private void pickHour(String title,int h,IntAction done){String[] values=new String[24];for(int i=0;i<24;i++)values[i]=hour(i);pick(title,values,hour(h),v->done.set(Arrays.asList(values).indexOf(v)));}
    private void mask(OverlayConfig.Profile p,String key,String title,String[] options){
        boolean[] state=new boolean[options.length];for(int i=0;i<state.length;i++)state[i]=(p.n(key)&(1<<i))!=0;
        new AlertDialog.Builder(this).setTitle(title).setMultiChoiceItems(options,state,(d,i,checked)->state[i]=checked)
            .setPositiveButton("Save",(d,w)->{int value=0;for(int i=0;i<state.length;i++)if(state[i])value|=1<<i;p.put(key,value);save();}).setNegativeButton("Cancel",null).show();
    }
    private String daysLabel(int mask){
        if(mask==127)return "Every day";if(mask==0)return "None";String[] days={"Sun","Mon","Tue","Wed","Thu","Fri","Sat"};
        List<String> selected=new ArrayList<>();for(int i=0;i<7;i++)if((mask&(1<<i))!=0)selected.add(days[i]);return android.text.TextUtils.join(", ",selected);
    }
    private String leagueSummary(OverlayConfig.Profile p){
        List<String> selected=new ArrayList<>();for(int i=0;i<OverlayConfig.LEAGUES.length;i++)if((p.n("leagueMask")&(1<<i))!=0)selected.add(OverlayConfig.LEAGUES[i]);return selected.isEmpty()?"None":android.text.TextUtils.join(", ",selected);
    }
    private void coordinate(OverlayConfig.Profile p,String key,String title,double low,double high){
        edit(title,String.valueOf(p.d(key)),InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL|InputType.TYPE_NUMBER_FLAG_SIGNED,v->{
            try{double value=Double.parseDouble(v);if(Double.isNaN(value)||value<low||value>high)throw new IllegalArgumentException();p.put(key,value);save();}
            catch(Exception e){Toast.makeText(this,"Enter a number between "+low+" and "+high,Toast.LENGTH_LONG).show();}
        });
    }
    private void edit(String title,String value,int type,StringAction done){
        EditText entry=new EditText(this);entry.setInputType(type);entry.setText(value);entry.setSelection(entry.length());
        LinearLayout wrapper=new LinearLayout(this);wrapper.setPadding(dp(20),0,dp(20),0);wrapper.addView(entry,new LinearLayout.LayoutParams(-1,-2));
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(title).setView(wrapper).setPositiveButton("Save",(d,w)->done.set(entry.getText().toString())).setNegativeButton("Cancel",null).create();dialog.show();entry.requestFocus();
    }
}
