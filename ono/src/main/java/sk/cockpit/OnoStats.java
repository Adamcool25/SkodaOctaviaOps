package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

/**
 * How often the driver started navigation to each pump. Counted only after the driver agreed
 * on the phone, stored only on the phone and exported only to a file the driver picks.
 * Nothing is sent anywhere.
 */
final class OnoStats {
    static final String CONSENT="onoStatsConsent";

    private static SharedPreferences store(Context c){return c.getSharedPreferences("ono-stats",Context.MODE_PRIVATE);}

    static boolean allowed(Context c){return Library.prefs(c).getBoolean(CONSENT,false);}

    static void consent(Context c,boolean on){
        Library.prefs(c).edit().putBoolean(CONSENT,on).apply();
        if(!on)clear(c);
    }

    static void navigated(Context c,String station){
        if(!allowed(c))return;
        SharedPreferences p=store(c);
        p.edit().putInt("nav:"+station,p.getInt("nav:"+station,0)+1).apply();
    }

    /** Stations by count, most used first. */
    static LinkedHashMap<String,Integer> counts(Context c){
        List<Map.Entry<String,Integer>> list=new ArrayList<>();
        for(Map.Entry<String,?> e:store(c).getAll().entrySet())
            if(e.getKey().startsWith("nav:") && e.getValue() instanceof Integer)
                list.add(Map.entry(e.getKey().substring(4),(Integer)e.getValue()));
        list.sort(Map.Entry.<String,Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        LinkedHashMap<String,Integer> out=new LinkedHashMap<>();
        for(Map.Entry<String,Integer> e:list)out.put(e.getKey(),e.getValue());
        return out;
    }

    static void clear(Context c){store(c).edit().clear().apply();}

    /** CSV with a header; station names are quoted. */
    static String csv(Map<String,Integer> counts){
        StringBuilder out=new StringBuilder("stanice;navigaci\n");
        counts.forEach((name,n)->out.append('"').append(name.replace("\"","\"\"")).append("\";").append(n).append('\n'));
        return out.toString();
    }
}
