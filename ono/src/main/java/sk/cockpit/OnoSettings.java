package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import androidx.car.app.CarContext;
import androidx.car.app.CarToast;
import androidx.car.app.Screen;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.model.*;
import androidx.car.app.versioning.CarAppApiLevels;
import java.util.*;

/**
 * Settings behind the gear on the car screen. They write the same preferences as the phone
 * screen. A list longer than the host allows continues behind a "More" row.
 */
final class OnoSettings extends Screen {
    static final String ROOT="settings";
    static final int[] TANKS={40,45,50,55,60,66,70,80};
    enum Page { MAIN, FUEL, TANK, NEEDS, LANGUAGE, MAP }

    private final OnoScreen home;
    private final Page page;
    private final int from;

    OnoSettings(CarContext car,OnoScreen home){this(car,home,Page.MAIN,0);setMarker(ROOT);}
    OnoSettings(CarContext car,OnoScreen home,Page page,int from){
        super(car);
        this.home=home;
        this.page=page;
        this.from=from;
    }

    @Override public Template onGetTemplate(){
        Context strings=Language.context(getCarContext());
        List<Row> rows=rows(strings);
        int max=Math.max(2,OnoPages.limit(getCarContext(),ConstraintManager.CONTENT_LIMIT_TYPE_LIST,6));
        ItemList.Builder list=new ItemList.Builder();
        int left=rows.size()-from;
        int count=left>max?max-1:left;
        for(int i=from;i<from+count;i++)list.addItem(rows.get(i));
        if(left>max)list.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_more)).setBrowsable(true)
            .setOnClickListener(()->getScreenManager().push(new OnoSettings(getCarContext(),home,page,from+count))).build());
        int title=switch(page){
            case MAIN -> R.string.ono_settings;
            case FUEL -> R.string.ono_fuel_title;
            case TANK -> R.string.ono_tank_title;
            case NEEDS -> R.string.ono_needs_title;
            case LANGUAGE -> R.string.ono_language_title;
            case MAP -> R.string.ono_map_title;
        };
        return new ListTemplate.Builder().setTitle(strings.getString(title)).setHeaderAction(Action.BACK)
            .setSingleList(list.build()).build();
    }

    /** Every row of this page, before it is split by the host's limit. */
    List<Row> rows(Context strings){
        Context c=getCarContext();
        SharedPreferences prefs=Library.prefs(c);
        List<Row> rows=new ArrayList<>();
        String fuel=prefs.getString("onoProduct",null);
        switch(page){
            case MAIN -> {
                rows.add(open(strings.getString(R.string.ono_fuel_title),
                    fuel==null?strings.getString(R.string.ono_fuel_auto):fuel,Page.FUEL));
                if(OnoScreen.api(getCarContext())>=CarAppApiLevels.LEVEL_7)rows.add(open(strings.getString(R.string.ono_map_title),
                    strings.getString(OnoBaseMap.current(c).title()),Page.MAP));
                rows.add(open(strings.getString(R.string.ono_tank_title),OnoSavings.tank(c)+" l",Page.TANK));
                Set<String> needs=OnoFilter.needs(c);
                rows.add(open(strings.getString(R.string.ono_needs_title),
                    needs.isEmpty()?strings.getString(R.string.ono_needs_all):String.join(", ",needs),Page.NEEDS));
                rows.add(toggle(strings.getString(R.string.ono_auto_nav_short),prefs.getBoolean("onoAutoNav",false),
                    on->prefs.edit().putBoolean("onoAutoNav",on).apply()));
                rows.add(open(strings.getString(R.string.ono_language_title),
                    languageName(strings,prefs.getString("language","system")),Page.LANGUAGE));
                rows.add(toggle(strings.getString(R.string.ono_stats_switch),OnoStats.allowed(c),on->OnoStats.consent(c,on)));
                String month=OnoSavings.month(java.time.LocalDate.now());
                if(OnoSavings.fills(c,month)>0)rows.add(new Row.Builder().setTitle(strings.getString(R.string.ono_undo))
                    .setOnClickListener(()->{OnoSavings.undo(c);invalidate();}).build());
                if(carFuelMissing())rows.add(new Row.Builder().setTitle(strings.getString(R.string.ono_perm_car))
                    .setOnClickListener(ParkedOnlyOnClickListener.create(this::askCarFuel)).build());
            }
            case FUEL -> {
                rows.add(choice(strings,strings.getString(R.string.ono_fuel_auto),null,fuel==null,
                    ()->prefs.edit().remove("onoProduct").apply()));
                for(String name:OnoPages.Fuel.choices(home.prices,home.product())){
                    String price=OnoBoard.commonPrice(home.prices,name);
                    rows.add(choice(strings,name,price==null?null:price+" Kč/l",name.equals(fuel),
                        ()->prefs.edit().putString("onoProduct",name).apply()));
                }
            }
            case TANK -> {
                for(int litres:TANKS)rows.add(choice(strings,litres+" l",null,litres==OnoSavings.tank(c),
                    ()->prefs.edit().putInt(OnoSavings.TANK,litres).apply()));
            }
            case NEEDS -> {
                for(String need:OnoFilter.NEEDS)rows.add(toggle(need,OnoFilter.needs(c).contains(need),on->{
                    Set<String> chosen=OnoFilter.needs(c);
                    if(on)chosen.add(need);else chosen.remove(need);
                    prefs.edit().putStringSet(OnoFilter.PREF,chosen).apply();
                }));
            }
            case MAP -> {
                boolean key=!OnoBaseMap.key(c).isEmpty();
                for(OnoBaseMap map:OnoBaseMap.values()){
                    String name=strings.getString(map.title());
                    if(map.mapset!=null && !key)rows.add(new Row.Builder().setTitle(name)
                        .addText(strings.getString(R.string.ono_map_needs_key))
                        .setOnClickListener(()->CarToast.makeText(getCarContext(),
                            strings.getString(R.string.ono_map_needs_key),CarToast.LENGTH_LONG).show()).build());
                    else rows.add(choice(strings,name,null,map==OnoBaseMap.current(c),
                        ()->prefs.edit().putString(OnoBaseMap.PREF,map.id).apply()));
                }
            }
            case LANGUAGE -> {
                for(String tag:new String[]{"system","cs","sk"})rows.add(choice(strings,languageName(strings,tag),null,
                    tag.equals(prefs.getString("language","system")),()->prefs.edit().putString("language",tag).apply()));
            }
        }
        return rows;
    }

    private static String languageName(Context strings,String tag){
        return switch(tag){
            case "cs" -> "Čeština";
            case "sk" -> "Slovenčina";
            default -> strings.getString(R.string.ono_lang_system);
        };
    }
    private Row open(String title,String value,Page target){
        return new Row.Builder().setTitle(title).addText(value).setBrowsable(true)
            .setOnClickListener(()->getScreenManager().push(new OnoSettings(getCarContext(),home,target,0))).build();
    }
    private Row toggle(String title,boolean checked,Toggle.OnCheckedChangeListener change){
        return new Row.Builder().setTitle(title).setToggle(new Toggle.Builder(on->{
            change.onCheckedChange(on);
            home.settingsChanged();
            invalidate();
        }).setChecked(checked).build()).build();
    }
    /** One value of a setting; a tap saves it and returns to the settings. */
    private Row choice(Context strings,String title,String detail,boolean current,Runnable save){
        Row.Builder row=new Row.Builder().setTitle((current?"✓ ":"")+title);
        if(detail!=null)row.addText(detail);
        return row.setOnClickListener(()->{
            save.run();
            home.settingsChanged();
            getScreenManager().popTo(ROOT);
        }).build();
    }

    private boolean carFuelMissing(){
        CarContext c=getCarContext();
        try{c.getPackageManager().getPermissionInfo(OnoCar.FUEL,0);}
        catch(PackageManager.NameNotFoundException absent){return false;}
        return c.checkSelfPermission(OnoCar.FUEL)!=PackageManager.PERMISSION_GRANTED;
    }
    private void askCarFuel(){
        Context strings=Language.context(getCarContext());
        CarToast.makeText(getCarContext(),strings.getString(R.string.ono_look_phone),CarToast.LENGTH_LONG).show();
        try{getCarContext().requestPermissions(Collections.singletonList(OnoCar.FUEL),(granted,rejected)->invalidate());}
        catch(RuntimeException unavailable){
            CarToast.makeText(getCarContext(),strings.getString(R.string.ono_perm_denied),CarToast.LENGTH_LONG).show();
        }
    }
}
