package sk.cockpit;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.*;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import androidx.media3.common.Player;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Phone and tablet only. The Android Auto host renders its own media controls. */
final class CockpitPanel {
    final ScrollView root;
    final TextView title,detail,status,weather,caption;
    final ImageView cover;
    final Timeline timeline;
    final Button toggle,returnMusic,nextUp,heart,back15;
    private Runnable arrange;
    private final Button drive,settings;
    private final Context c;
    private final int ink,muted,accent,panel,tile;
    private final boolean wide,shortScreen;
    private final LinearLayout tools,shortcuts,forecastActions,hero,transport,columns;
    private final Consumer<String> action;
    private final TextView header,credit;
    private boolean hasForecast;
    private String forecast="";
    private static final class Control extends Button {
        Drawable symbol;
        Control(Context c){super(c);}
        @Override protected void onDraw(android.graphics.Canvas canvas){
            if(symbol==null){super.onDraw(canvas);return;}
            canvas.save();
            canvas.translate((getWidth()-symbol.getBounds().width())/2f,(getHeight()-symbol.getBounds().height())/2f);
            symbol.draw(canvas);
            canvas.restore();
        }
    }
    private boolean manual,projection,quiet,expanded;

    private int dp(int d){return Math.round(d*c.getResources().getDisplayMetrics().density);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radius));
        return g;
    }
    private Drawable icon(int res,int color,int size){
        Drawable d=c.getDrawable(res).mutate();
        d.setTint(color);
        d.setBounds(0,0,dp(size),dp(size));
        return d;
    }
    private LinearLayout group(LinearLayout parent,boolean horizontal,int pad,int background,float weight){
        LinearLayout l=new LinearLayout(c);
        l.setOrientation(horizontal?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER_VERTICAL);
        l.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));
        if(background!=0) l.setBackground(shape(background,22));
        if(parent!=null){
            LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(weight==0?-1:0,-2,weight);
            if(background!=0) lp.setMargins(dp(4),dp(5),dp(4),dp(5));
            parent.addView(l,lp);
        }
        return l;
    }
    private TextView text(LinearLayout parent,String value,int size,int color,boolean bold){
        TextView t=new TextView(c);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setMaxLines(1);
        t.setEllipsize(TextUtils.TruncateAt.END);
        t.setIncludeFontPadding(false);
        if(bold)t.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));
        parent.addView(t,-2,-2);
        return t;
    }
    private void ripple(Button b,int color,int radius){
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x4470eeb3),shape(color,radius),null));
    }
    private Button key(LinearLayout parent,String label,int symbol,int height,int width,String event){
        Button b=new Control(c);
        b.setAllCaps(false);
        b.setStateListAnimator(null);
        b.setMinWidth(0);
        b.setMinimumWidth(0);
        b.setTextSize(15);
        b.setTextColor(ink);
        b.setText(label);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(6),dp(4),dp(6),dp(4));
        b.setCompoundDrawablePadding(dp(5));
        if(symbol!=0)b.setCompoundDrawables(null,icon(symbol,accent,23),null,null);
        ripple(b,tile,16);
        b.setOnClickListener(v->action.accept(event));
        boolean weighted=width==0 && parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(weighted?0:width>0?dp(width):-1,-2,weighted?1:0);
        lp.setMargins(dp(4),dp(4),dp(4),dp(4));
        b.setMinHeight(dp(height));
        parent.addView(b,lp);
        return b;
    }
    private void glyph(Button b,int image,int color,int size,int description){
        b.setContentDescription(c.getString(description));
        ((Control)b).symbol=icon(image,color,size);
        b.invalidate();
        b.setPadding(0,0,0,0);
    }
    private void lineIcon(Button b,int symbol,int color){
        b.setGravity(Gravity.CENTER_VERTICAL|Gravity.START);
        b.setPadding(dp(14),dp(8),dp(10),dp(8));
        b.setCompoundDrawablePadding(dp(11));
        b.setCompoundDrawables(icon(symbol,color,23),null,null,null);
    }

    CockpitPanel(Context context,boolean light,Supplier<Player> source,Consumer<String> command){
        this(context,light,source,command,false);
    }
    CockpitPanel(Context context,boolean light,Supplier<Player> source,Consumer<String> command,boolean night){
        c=context;
        action=command;
        var cfg=c.getResources().getConfiguration();
        wide=cfg.screenWidthDp>=660;
        shortScreen=wide && cfg.screenHeightDp<540;
        int pad=dp(cfg.screenWidthDp>1000?30:10);
        ink=night?0xffffffff:light?0xff112927:0xfff0f8f6;
        muted=night?0xffd5e9e6:light?0xff435f59:0xffacc2c1;
        panel=night?0xff071111:light?0xffffffff:0xff142326;
        tile=night?0xff102323:light?0xffe6f0ed:0xff203438;
        accent=light?0xff00684e:0xff83edbd;
        root=new ScrollView(c);
        root.setFillViewport(true);
        root.setVerticalScrollBarEnabled(false);
        root.setBackgroundColor(night?0xff000000:light?0xffeff5f3:0xff091316);
        root.setPadding(pad,dp(8),pad,dp(12));
        root.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(pad+i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop()+dp(8),
                pad+i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom()+dp(12));
            return i;
        });
        LinearLayout body=group(null,false,0,0,0);
        root.addView(body,-1,-2);
        if(night)body.setAlpha(0.78f);
        LinearLayout bar=group(body,true,0,0,0);
        LinearLayout identity=group(bar,false,4,0,1);
        TextView brand=text(identity,"COCKPIT",17,ink,true);
        brand.setLetterSpacing(.13f);
        brand.setCompoundDrawables(icon(R.drawable.ic_brand,accent,25),null,null,null);
        brand.setCompoundDrawablePadding(dp(8));
        status=text(identity,"Android Auto",13,muted,false);
        status.setPadding(0,dp(2),0,0);
        TextClock clock=new TextClock(c);
        clock.setFormat24Hour("HH:mm");
        clock.setFormat12Hour("hh:mm a");
        clock.setTextColor(ink);
        clock.setTextSize(wide?26:19);
        clock.setPadding(dp(4),0,dp(8),0);
        bar.addView(clock);
        drive=key(bar,"",0,48,wide?134:48,"drive");
        settings=key(bar,"",0,48,48,"settings");
        glyph(settings,R.drawable.ic_settings,ink,24,R.string.settings);
        columns=group(body,wide,0,0,0);
        columns.setGravity(Gravity.TOP);
        LinearLayout left=group(columns,false,0,0,wide?1.18f:0);
        LinearLayout right=group(columns,false,0,0,wide?1:0);
        LinearLayout player=group(left,false,0,panel,0);
        player.setClipToOutline(true);
        hero=group(player,true,shortScreen?10:16,0,0);
        hero.setGravity(Gravity.CENTER_VERTICAL);
        cover=new ImageView(c);
        cover.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.setBackground(shape(0xff204b45,14));
        cover.setClipToOutline(true);
        cover.setVisibility(View.GONE);
        int art=shortScreen?64:wide?96:72;
        hero.addView(cover,dp(art),dp(art));
        LinearLayout info=group(hero,false,0,0,1);
        info.setPadding(dp(6),dp(5),dp(8),dp(5));
        caption=text(info,c.getString(R.string.audio_caption),12,0xff9affd1,true);
        caption.setLetterSpacing(.10f);
        title=text(info,c.getString(R.string.music),26,0xffffffff,true);
        title.setPadding(0,dp(9),0,dp(4));
        detail=text(info,c.getString(R.string.loading),15,0xffd0e6e3,false);
        heart=key(hero,"",0,48,48,"heart");
        ripple(heart,0x990a1b1a,24);
        heart.setVisibility(View.GONE);
        LinearLayout lower=group(player,false,8,0,0);
        timeline=new Timeline(lower,accent,source);
        transport=group(lower,true,0,0,0);
        Button prev=key(transport,"",0,60,0,"previous");
        glyph(prev,R.drawable.ic_prev,ink,32,R.string.prev);
        toggle=key(transport,"",0,60,0,"toggle");
        ripple(toggle,0xff87efb9,30);
        playIcon(false);
        Button next=key(transport,"",0,60,0,"next");
        glyph(next,R.drawable.ic_next,ink,32,R.string.next);
        back15=key(lower,"↶  15 s",0,48,0,"back15");
        back15.setVisibility(View.GONE);
        nextUp=key(lower,"",0,48,0,"queue");
        nextUp.setVisibility(View.GONE);
        nextUp.setSingleLine(true);
        nextUp.setEllipsize(TextUtils.TruncateAt.END);
        lineIcon(nextUp,R.drawable.ic_queue,accent);
        tools=group(left,true,0,0,0);
        key(tools,c.getString(R.string.catalog),R.drawable.ic_library,76,0,"library").setContentDescription(c.getString(R.string.library));
        key(tools,c.getString(R.string.search),R.drawable.ic_search,76,0,"search");
        key(tools,"Playlisty",R.drawable.ic_playlist,76,0,"lists").setContentDescription(c.getString(R.string.edit));
        key(tools,c.getString(R.string.short_mode),R.drawable.ic_mode,76,0,"mode").setContentDescription(c.getString(R.string.mode));
        LinearLayout sky=group(right,false,12,panel,0);
        header=text(sky,c.getString(R.string.sky_title),12,accent,true);
        header.setLetterSpacing(.1f);
        header.setCompoundDrawables(icon(R.drawable.ic_weather,accent,24),null,null,null);
        header.setCompoundDrawablePadding(dp(8));
        forecast=c.getString(R.string.location_prompt);
        weather=text(sky,forecast,18,ink,true);
        weather.setPadding(dp(3),dp(8),dp(3),dp(8));
        weather.setMinHeight(dp(52));
        weather.setGravity(Gravity.CENTER_VERTICAL);
        weather.setLineSpacing(dp(3),1);
        credit=text(sky,"Open-Meteo · CC BY 4.0",12,muted,false);
        credit.setVisibility(View.GONE);
        weather.getLayoutParams().width=-1;
        View.OnClickListener expand=v->{
            if(quiet)return;
            if(!hasForecast){action.accept("city");return;}
            expanded=!expanded;
            forecastLayout();
        };
        weather.setOnClickListener(expand);
        header.setOnClickListener(expand);
        forecastActions=group(sky,true,0,0,0);
        key(forecastActions,c.getString(R.string.city),0,50,0,"city");
        key(forecastActions,c.getString(R.string.location),0,50,0,"location");
        shortcuts=group(right,false,0,0,0);
        returnMusic=key(shortcuts,c.getString(R.string.resume_music),0,52,0,"play");
        returnMusic.setVisibility(Library.prefs(c).getBoolean("chatPaused",false)?View.VISIBLE:View.GONE);
        LinearLayout pair=group(shortcuts,true,0,0,0);
        Button ai=key(pair,"ChatGPT",R.drawable.ic_ai,78,0,"chat");
        ai.setContentDescription(c.getString(R.string.talk));
        ripple(ai,light?0xffcbf6e5:0xff17483e,18);
        key(pair,c.getString(R.string.voice),R.drawable.ic_voice,78,0,"voice");
        pair=group(shortcuts,true,0,0,0);
        key(pair,"TANK ONO",R.drawable.ic_fuel,78,0,"fuel").setContentDescription(c.getString(R.string.fuel));
        key(pair,c.getString(R.string.go_home),R.drawable.ic_home,78,0,"home");
        key(shortcuts,c.getString(R.string.journeys),R.drawable.ic_journey,56,0,"journeys");
        PanelOrder layout=new PanelOrder(Library.prefs(c));
        arrange=()->{
            left.removeAllViews();
            right.removeAllViews();
            // The drive layout stays fixed even when the parked panel is customized.
            int index=0;
            for(String id:quiet?PanelOrder.CARDS:layout.order){
                LinearLayout card=switch(id){
                    case "player"->player;
                    case "tools"->tools;
                    case "weather"->sky;
                    default->shortcuts;
                };
                if(!quiet&&layout.hidden.contains(id)){card.setVisibility(View.GONE);continue;}
                card.setVisibility(quiet&&(card==tools||card==shortcuts)?View.GONE:View.VISIBLE);
                (index++<2?left:right).addView(card);
            }
            right.setVisibility(!quiet&&index<=2?View.GONE:View.VISIBLE);
        };
        manual=Library.prefs(c).getBoolean("quiet",false);
        connection(false);
    }
    void showWeather(String value){
        hasForecast=value.endsWith("\nOpen-Meteo · CC BY 4.0");
        forecast=hasForecast?value.substring(0,value.lastIndexOf('\n')):value;
        forecastLayout();
    }
    private void forecastLayout(){
        credit.setVisibility(hasForecast?View.VISIBLE:View.GONE);
        boolean full=!quiet && expanded && hasForecast;
        int end=forecast.indexOf('\n',forecast.indexOf('\n')+1);
        weather.setText(full || end<0?forecast:forecast.substring(0,end));
        weather.setMaxLines(full?16:2);
        header.setText(!hasForecast || quiet?R.string.sky_title:expanded?R.string.sky_less:R.string.sky_more);
        weather.setClickable(!quiet);
        header.setClickable(!quiet);
    }
    void playIcon(boolean playing){
        glyph(toggle,playing?R.drawable.ic_pause:R.drawable.ic_play,0xff0a2922,33,playing?R.string.pause:R.string.play);
    }
    void favorite(boolean liked){
        glyph(heart,liked?R.drawable.ic_liked:R.drawable.ic_heart,0xffa0ffcf,25,liked?R.string.unlike:R.string.like);
    }
    void restoreDisplay(CockpitPanel previous){
        forecast=previous.forecast;
        expanded=previous.expanded;
        hasForecast=previous.hasForecast;
        connection(previous.projection);
        root.post(()->root.scrollTo(0,previous.root.getScrollY()));
    }
    boolean quiet(){return quiet;}
    void changeMode(){
        if(projection)return;
        manual=!manual;
        Library.prefs(c).edit().putBoolean("quiet",manual).apply();
        connection(false);
    }
    void connection(boolean auto){
        projection=auto;
        quiet=auto || manual;
        status.setText(auto?R.string.connected:quiet?R.string.drive_label:R.string.offline);
        status.setTextColor(auto?accent:muted);
        int mode=quiet?R.string.exit_drive:R.string.drive_label;
        drive.setVisibility(auto?View.GONE:View.VISIBLE);
        drive.setContentDescription(c.getString(mode));
        int symbol=quiet?R.drawable.ic_back:R.drawable.ic_drive;
        if(wide){drive.setText(mode);lineIcon(drive,symbol,accent);}
        else glyph(drive,symbol,accent,26,mode);
        for(View v:new View[]{tools,shortcuts,forecastActions,settings}) v.setVisibility(quiet?View.GONE:View.VISIBLE);
        arrange.run();
        forecastLayout();
        weather.setTextSize(quiet && wide?22:18);
        if(quiet){
            heart.setVisibility(View.GONE);
            cover.setVisibility(View.GONE);
            nextUp.setVisibility(View.GONE);
            back15.setVisibility(View.GONE);
        }
        hero.setBackground(quiet?shape(0xff122c2a,0):new PassArtwork(panel==0xffffffff));
        hero.setMinimumHeight(dp(shortScreen?110:wide?205:145));
        title.setTextSize(quiet?(wide?36:30):wide?30:26);
        title.setMaxLines(quiet && !shortScreen?2:1);
        detail.setTextSize(quiet?18:15);
        for(int i=0;i<transport.getChildCount();i++) transport.getChildAt(i).setMinimumHeight(dp(quiet?78:60));
        timeline.setVisibility(View.GONE);
        root.scrollTo(0,0);
    }
}
