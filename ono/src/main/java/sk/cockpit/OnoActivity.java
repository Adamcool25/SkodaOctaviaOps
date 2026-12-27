package sk.cockpit;

import android.Manifest;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.*;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Phone screen of ONO v autě in TANK ONO colours. Shows today's price against the Czech
 * average, the savings, and everything the car screen needs set once while parked:
 * location, car data, fuel, required services, favourites and the local statistics.
 */
public final class OnoActivity extends Activity {
    static final int ASK_LOCATION=1,ASK_CAR=2,EXPORT=3;
    private LinearLayout content;
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    FuelPrices prices;
    OnoAverage average;
    private boolean loading;

    /** Colours for day and night; the night palette keeps white text on graphite. */
    static final class Palette {
        final int background,card,text,muted,accent,button,buttonText,primary,primaryText;
        Palette(boolean night){
            background=night?0xff1b1b1b:0xffffffff;
            card=night?0xff2a2a2a:0xfffff8cc;
            text=night?0xffffffff:0xff1b1b1b;
            muted=night?0xffc9c9c9:0xff4a4a4a;
            accent=night?0xfff7d600:0xffad2931;
            button=night?0xff333333:0xfff1f1f1;
            buttonText=text;
            primary=0xfff7d600;
            primaryText=0xff1b1b1b;
        }
    }
    Palette palette;

    @Override protected void attachBaseContext(Context base){super.attachBaseContext(Language.context(base));}
    private int dp(int px){return Math.round(px*getResources().getDisplayMetrics().density);}
    static boolean night(Context c){
        return (c.getResources().getConfiguration().uiMode&Configuration.UI_MODE_NIGHT_MASK)==Configuration.UI_MODE_NIGHT_YES;
    }
    /** Condensed bold for prices, like a price board; the system font for the rest. */
    static Typeface condensed(){return Typeface.create("sans-serif-condensed",Typeface.BOLD);}

    @Override protected void onCreate(Bundle bundle){
        super.onCreate(bundle);
        palette=new Palette(night(this));
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(palette.background);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),
                dp(16)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());
            return i;
        });
        content=new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content);
        setContentView(scroll);
        long now=System.currentTimeMillis();
        prices=FuelPrices.saved(this,now,OnoScreen.PRICES_FRESH,Long.MAX_VALUE);
        average=OnoAverage.saved(this,now);
        // The first start asks for everything the car screen uses, so the car needs no setup.
        var prefs=Library.prefs(this);
        if(bundle==null && !prefs.getBoolean("onoAsked",false)){
            prefs.edit().putBoolean("onoAsked",true).apply();
            List<String> ask=new ArrayList<>(Arrays.asList(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION));
            if(carDataOffered() && !granted(OnoCar.FUEL))ask.add(OnoCar.FUEL);
            if(!granted(Manifest.permission.ACCESS_COARSE_LOCATION) || ask.size()>2)requestPermissions(ask.toArray(new String[0]),ASK_LOCATION);
        }
    }

    @Override protected void onResume(){
        super.onResume();
        build();
        refresh();
    }

    @Override protected void onDestroy(){
        io.shutdownNow();
        super.onDestroy();
    }

    /** Downloads prices and the average in the background; offline the saved ones stay. */
    private void refresh(){
        if(loading || io.isShutdown())return;
        if(prices!=null && !prices.stale && average!=OnoAverage.BUNDLED && !average.stale)return;
        loading=true;
        Context app=getApplicationContext();
        io.execute(()->{
            long now=System.currentTimeMillis();
            FuelPrices fresh=null;
            try{fresh=FuelPrices.load(app,now,FuelPrices::download);}catch(Exception offline){ /* keep the saved list */ }
            OnoAverage national=OnoAverage.load(app,now,OnoAverage::download);
            FuelPrices result=fresh;
            runOnUiThread(()->{
                loading=false;
                if(isFinishing() || isDestroyed())return;
                if(result!=null)prices=result;
                average=national;
                build();
            });
        });
    }

    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        build();
    }

    private boolean granted(String permission){return checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    /** Android Auto defines the car data permission; without it there is nothing to ask for. */
    private boolean carDataOffered(){
        try{getPackageManager().getPermissionInfo(OnoCar.FUEL,0);return true;}
        catch(PackageManager.NameNotFoundException absent){return false;}
    }

    String product(){return Library.prefs(this).getString("onoProduct","Nafta");}

    void build(){
        content.removeAllViews();
        var prefs=Library.prefs(this);
        header();
        hero();
        myCar();
        savings();
        trip();

        section(getString(R.string.ono_settings));
        boolean fine=granted(Manifest.permission.ACCESS_FINE_LOCATION);
        boolean coarse=granted(Manifest.permission.ACCESS_COARSE_LOCATION);
        if(fine)label(getString(R.string.ono_perm_fine),16,palette.text);
        else{
            button(getString(coarse?R.string.ono_perm_coarse:R.string.ono_perm_location),!coarse,()->requestPermissions(
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION},ASK_LOCATION));
            if(!coarse)label(getString(R.string.ono_perm_denied),14,palette.muted);
        }
        if(carDataOffered()){
            if(granted(OnoCar.FUEL))label(getString(R.string.ono_perm_car_ok),16,palette.text);
            else button(getString(R.string.ono_perm_car),false,()->requestPermissions(new String[]{OnoCar.FUEL},ASK_CAR));
            label(getString(R.string.ono_perm_car_text),14,palette.muted);
        }
        Set<String> needs=OnoFilter.needs(this);
        button(getString(R.string.ono_needs_button,needs.isEmpty()?getString(R.string.ono_needs_all):String.join(", ",needs)),false,this::chooseNeeds);
        label(getString(R.string.ono_needs_text),14,palette.muted);
        button(getString(R.string.ono_stars_button,prefs.getStringSet("onoStars",Collections.emptySet()).size()),false,this::chooseStars);
        label(getString(R.string.ono_tap_navigation_text),14,palette.muted);
        Switch auto=toggle(getString(R.string.ono_auto_nav),prefs.getBoolean("onoAutoNav",false));
        auto.setOnCheckedChangeListener((v,on)->prefs.edit().putBoolean("onoAutoNav",on).apply());
        label(getString(R.string.ono_auto_nav_text),14,palette.muted);
        button(getString(R.string.ono_language,languageName(prefs.getString("language","system"))),false,this::chooseLanguage);

        stats();

        button(getString(R.string.ono_prices_link),false,()->startActivity(new Intent(this,FuelActivity.class)));
        TextView credit=label(getString(R.string.ono_credit)+" ↗ · "+BuildConfig.VERSION_NAME,13,palette.muted);
        credit.setOnClickListener(v->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://www.openstreetmap.org/copyright")));}
            catch(ActivityNotFoundException|SecurityException ignored){}
        });
    }

    /** The key for Mapy.com routing and the trip shared from there. */
    private void trip(){
        var prefs=Library.prefs(this);
        section(getString(R.string.ono_trip_row));
        label(getString(R.string.ono_trip_howto),14,palette.muted);
        boolean stored=!OnoTrip.key(this).isEmpty();
        EditText key=new EditText(this);
        key.setSingleLine();
        key.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD);
        key.setHint(stored?R.string.ono_key_stored:R.string.ono_key_hint);
        key.setTextColor(palette.text);
        key.setHintTextColor(palette.muted);
        key.setImportantForAutofill(android.view.View.IMPORTANT_FOR_AUTOFILL_NO);
        content.addView(key);
        button(getString(R.string.ono_key_save),!stored,()->{
            String text=key.getText().toString().trim();
            if(text.isEmpty())return;
            prefs.edit().putString(OnoTrip.KEY,text).apply();
            build();
        });
        if(stored)button(getString(R.string.ono_key_remove),false,()->{
            prefs.edit().remove(OnoTrip.KEY).apply();
            build();
        });
        button(getString(R.string.ono_key_get),false,()->{
            try{startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("https://developer.mapy.com/")));}
            catch(ActivityNotFoundException|SecurityException ignored){}
        });
        if(prefs.contains(OnoTrip.LINK) || OnoTrip.saved(this,System.currentTimeMillis())!=null){
            label(getString(R.string.ono_trip_stored),16,palette.text);
            button(getString(R.string.ono_trip_cancel),false,()->{
                OnoTrip.clear(this);
                build();
            });
        }
    }

    private void header(){
        LinearLayout row=new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        ImageView mark=new ImageView(this);
        mark.setImageResource(R.drawable.ono_mark);
        row.addView(mark,new LinearLayout.LayoutParams(dp(44),dp(44)));
        TextView title=new TextView(this);
        title.setText(R.string.ono_app_name);
        title.setTypeface(condensed());
        title.setTextSize(30);
        title.setTextColor(palette.text);
        title.setPadding(dp(12),0,0,0);
        row.addView(title);
        row.setPadding(dp(4),dp(4),dp(4),dp(10));
        content.addView(row);
        label(getString(R.string.ono_phone_intro),15,palette.muted);
    }

    /** Today's price in large condensed digits with the comparison to the national average. */
    private void hero(){
        LinearLayout card=card();
        String product=product();
        String price=OnoBoard.commonPrice(prices,product);
        TextView fuel=text(card,product,18,palette.text);
        fuel.setTypeface(Typeface.DEFAULT_BOLD);
        if(price==null){
            text(card,getString(R.string.ono_hero_none),16,palette.muted);
        }else{
            TextView big=text(card,price+" Kč/l",56,palette.accent);
            big.setTypeface(condensed());
            String line=OnoPages.compare(this,average,product,price,OnoSavings.tank(this));
            if(line!=null)text(card,line,17,palette.text).setTypeface(Typeface.DEFAULT_BOLD);
        }
        if(average!=null && average.of(product)!=null)
            text(card,getString(R.string.ono_avg_source,average.weekLabel())+" · "+OnoAverage.money(average.of(product))+" Kč/l",13,palette.muted);
        else text(card,getString(R.string.ono_avg_none),13,palette.muted);
        text(card,getString(R.string.ono_nearby_none),13,palette.muted);
        if(prices!=null){
            long now=System.currentTimeMillis();
            text(card,getString(R.string.ono_updated,prices.validFrom.isEmpty()?"—":prices.validFrom,OnoBoard.when(prices.fetched,now)),13,palette.muted);
            if(prices.stale && !loading)text(card,getString(R.string.ono_offline),13,palette.accent);
        }
    }

    /** Fuel and tank size, used by both the phone and the car screens. */
    private void myCar(){
        section(getString(R.string.ono_my_car));
        String chosen=Library.prefs(this).getString("onoProduct",null);
        button(getString(R.string.ono_fuel_button,chosen==null?getString(R.string.ono_fuel_auto):chosen),false,this::chooseFuel);
        button(getString(R.string.ono_tank_button,OnoSavings.tank(this)),false,this::chooseTank);
    }

    private void savings(){
        section(getString(R.string.ono_savings_title));
        String price=OnoBoard.commonPrice(prices,product());
        Double saving=OnoSavings.perTank(OnoAverage.difference(price,average==null?null:average.of(product())),OnoSavings.tank(this));
        button(getString(R.string.ono_filled_button),true,()->{
            OnoSavings.filled(this,LocalDate.now(),saving);
            Toast.makeText(this,saving==null?getString(R.string.ono_filled_counted):getString(R.string.ono_filled_saved,OnoSavings.kc(saving)),Toast.LENGTH_LONG).show();
            build();
        });
        LocalDate today=LocalDate.now();
        String m=OnoSavings.month(today),y=OnoSavings.year(today);
        label(getString(R.string.ono_savings_month,OnoSavings.fills(this,m),OnoSavings.kc(OnoSavings.savedKc(this,m))),17,palette.text);
        label(getString(R.string.ono_savings_year,y,OnoSavings.fills(this,y),OnoSavings.kc(OnoSavings.savedKc(this,y))),17,palette.text);
        if(OnoSavings.fills(this,m)>0)button(getString(R.string.ono_undo),false,()->{OnoSavings.undo(this);build();});
    }

    private void stats(){
        section(getString(R.string.ono_stats_title));
        Switch on=toggle(getString(R.string.ono_stats_switch),OnoStats.allowed(this));
        on.setOnCheckedChangeListener((v,checked)->{OnoStats.consent(this,checked);build();});
        label(getString(R.string.ono_stats_text),14,palette.muted);
        if(!OnoStats.allowed(this))return;
        Map<String,Integer> counts=OnoStats.counts(this);
        if(counts.isEmpty())label(getString(R.string.ono_stats_empty),15,palette.text);
        int shown=0;
        for(Map.Entry<String,Integer> e:counts.entrySet()){
            if(shown++>=8)break;
            label(getString(R.string.ono_stats_row,e.getKey(),e.getValue()),16,palette.text);
        }
        if(counts.isEmpty())return;
        button(getString(R.string.ono_stats_export),false,()->{
            Intent pick=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                .setType("text/csv").putExtra(Intent.EXTRA_TITLE,"ono-navigace-"+LocalDate.now()+".csv");
            try{startActivityForResult(pick,EXPORT);}catch(ActivityNotFoundException ignored){}
        });
        button(getString(R.string.ono_stats_clear),false,()->{OnoStats.clear(this);build();});
    }

    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=EXPORT || result!=RESULT_OK || data==null || data.getData()==null)return;
        try(OutputStream out=getContentResolver().openOutputStream(data.getData())){
            if(out==null)throw new java.io.IOException("No stream");
            out.write(OnoStats.csv(OnoStats.counts(this)).getBytes(StandardCharsets.UTF_8));
            Toast.makeText(this,R.string.ono_stats_saved,Toast.LENGTH_SHORT).show();
        }catch(java.io.IOException|SecurityException failed){
            Toast.makeText(this,failed.getClass().getSimpleName(),Toast.LENGTH_LONG).show();
        }
    }

    private void chooseFuel(){
        var prefs=Library.prefs(this);
        List<String> labels=new ArrayList<>();
        labels.add(getString(R.string.ono_fuel_auto));
        labels.addAll(Arrays.asList(OnoBoard.FUELS));
        String product=prefs.getString("onoProduct",null);
        int selected=product==null?0:Math.max(0,labels.indexOf(product));
        new AlertDialog.Builder(this).setTitle(R.string.ono_fuel_title)
            .setSingleChoiceItems(labels.toArray(new String[0]),selected,(d,index)->{
                if(index==0)prefs.edit().remove("onoProduct").apply();
                else prefs.edit().putString("onoProduct",labels.get(index)).apply();
                d.dismiss();
                build();
            }).show();
    }

    private void chooseNeeds(){
        String[] list=OnoFilter.NEEDS;
        Set<String> current=OnoFilter.needs(this);
        boolean[] checked=new boolean[list.length];
        for(int i=0;i<list.length;i++)checked[i]=current.contains(list[i]);
        new AlertDialog.Builder(this).setTitle(getString(R.string.ono_needs_button,"").replace(" ▾","").replace(" · ",""))
            .setMultiChoiceItems(list,checked,(d,i,on)->checked[i]=on)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,i)->{
                Set<String> chosen=new LinkedHashSet<>();
                for(int n=0;n<list.length;n++)if(checked[n])chosen.add(list[n]);
                Library.prefs(this).edit().putStringSet(OnoFilter.PREF,chosen).apply();
                build();
            }).show();
    }

    private void chooseTank(){
        int[] sizes={40,45,50,55,60,66,70,80};
        String[] names=new String[sizes.length];
        int selected=0;
        for(int i=0;i<sizes.length;i++){
            names[i]=sizes[i]+" l";
            if(sizes[i]==OnoSavings.tank(this))selected=i;
        }
        new AlertDialog.Builder(this).setSingleChoiceItems(names,selected,(d,i)->{
            Library.prefs(this).edit().putInt(OnoSavings.TANK,sizes[i]).apply();
            d.dismiss();
            build();
        }).show();
    }

    private void chooseStars(){
        var prefs=Library.prefs(this);
        Set<String> stars=new HashSet<>(prefs.getStringSet("onoStars",Collections.emptySet()));
        TreeSet<String> names=new TreeSet<>(java.text.Collator.getInstance(getResources().getConfiguration().getLocales().get(0)));
        names.addAll(stars);
        try{for(Station s:Station.bundled(this,0,0).stations)names.add(s.name);}catch(java.io.IOException ignored){}
        String[] list=names.toArray(new String[0]);
        boolean[] checked=new boolean[list.length];
        for(int i=0;i<list.length;i++)checked[i]=stars.contains(list[i]);
        new AlertDialog.Builder(this).setTitle(R.string.ono_stars)
            .setMultiChoiceItems(list,checked,(d,i,on)->checked[i]=on)
            .setNegativeButton(android.R.string.cancel,null)
            .setPositiveButton(android.R.string.ok,(d,i)->{
                Set<String> chosen=new HashSet<>();
                for(int n=0;n<list.length;n++)if(checked[n])chosen.add(list[n]);
                prefs.edit().putStringSet("onoStars",chosen).apply();
                build();
            }).show();
    }

    private String languageName(String tag){
        return switch(tag){
            case "cs" -> "Čeština";
            case "sk" -> "Slovenčina";
            default -> getString(R.string.ono_lang_system);
        };
    }
    private void chooseLanguage(){
        String[] tags={"system","cs","sk"};
        String[] names=new String[tags.length];
        for(int i=0;i<tags.length;i++)names[i]=languageName(tags[i]);
        String current=Library.prefs(this).getString("language","system");
        new AlertDialog.Builder(this).setSingleChoiceItems(names,Math.max(0,Arrays.asList(tags).indexOf(current)),(d,i)->{
            Library.prefs(this).edit().putString("language",tags[i]).apply();
            d.dismiss();
            recreate();
        }).show();
    }

    private LinearLayout card(){
        LinearLayout card=new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(16),dp(12),dp(16),dp(14));
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(palette.card);
        bg.setCornerRadius(dp(18));
        bg.setStroke(dp(2),palette.accent);
        card.setBackground(bg);
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(12);
        content.addView(card,lp);
        return card;
    }
    private TextView text(LinearLayout parent,String value,int size,int color){
        TextView t=new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(0,dp(2),0,dp(2));
        parent.addView(t,-1,-2);
        return t;
    }
    private void section(String title){
        TextView t=label(title.toUpperCase(Locale.getDefault()),15,palette.accent);
        t.setTypeface(condensed());
        t.setLetterSpacing(0.06f);
        t.setPadding(dp(6),dp(18),dp(6),dp(6));
    }
    private TextView label(String text,int size,int color){
        TextView t=new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(6),dp(8),dp(6),dp(8));
        content.addView(t,-1,-2);
        return t;
    }
    private Switch toggle(String text,boolean checked){
        Switch s=new Switch(this);
        s.setText(text);
        s.setTextSize(17);
        s.setTextColor(palette.text);
        s.setPadding(dp(6),dp(12),dp(6),dp(4));
        s.setChecked(checked);
        content.addView(s,-1,-2);
        return s;
    }
    private void button(String text,boolean primary,Runnable task){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setText(text);
        b.setTextColor(primary?palette.primaryText:palette.buttonText);
        if(primary)b.setTypeface(condensed());
        b.setMinHeight(dp(54));
        b.setPadding(dp(12),dp(10),dp(12),dp(10));
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(primary?palette.primary:palette.button);
        bg.setCornerRadius(dp(15));
        if(primary)bg.setStroke(dp(2),0xffad2931);
        b.setBackground(bg);
        b.setOnClickListener(v->task.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(8);
        content.addView(b,lp);
    }
}
