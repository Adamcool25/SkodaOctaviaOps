package sk.cockpit;

import android.content.Context;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * What the driver needs from a pump: fuels from the TANK ONO price list (a "---" there means the
 * pump does not sell it) and CNG or a car wash from OpenStreetMap. A pump stays in the list when
 * the data cannot tell, for example before the first price list was ever downloaded.
 */
final class OnoFilter {
    static final String CNG="CNG",WASH="Myčka";
    /** Choices offered on the phone, in this order. */
    static final String[] NEEDS={"Nafta","Natural 95","Natural 98","LPG","AdBlue",CNG,WASH};
    static final String PREF="onoNeeds";

    /** Pump services known from OpenStreetMap (assets/services.csv), keyed by the station name. */
    static final class Services {
        final Set<String> cng=new HashSet<>(),wash=new HashSet<>();
        static final Services NONE=new Services();
        static Services read(Context context){
            Services s=new Services();
            try(BufferedReader in=new BufferedReader(new InputStreamReader(context.getAssets().open("services.csv"),StandardCharsets.UTF_8))){
                for(String line;(line=in.readLine())!=null;){
                    if(line.startsWith("#") || line.isBlank())continue;
                    String[] f=line.split(";");
                    if(f.length!=3)continue;
                    if(f[1].equals("1"))s.cng.add(f[0]);
                    if(f[2].equals("1"))s.wash.add(f[0]);
                }
            }catch(IOException missing){return NONE;}
            return s;
        }
    }

    final Set<String> needs;
    final Services services;
    final FuelPrices prices;

    OnoFilter(Set<String> needs,Services services,FuelPrices prices){
        this.needs=needs==null?Collections.emptySet():needs;
        this.services=services==null?Services.NONE:services;
        this.prices=prices;
    }

    static Set<String> needs(Context c){
        return new LinkedHashSet<>(Library.prefs(c).getStringSet(PREF,Collections.emptySet()));
    }

    boolean active(){return !needs.isEmpty();}
    /** True when the price list is missing, so fuels cannot be checked. */
    boolean unknownFuels(){
        if(prices!=null && !prices.stations.isEmpty())return false;
        for(String n:needs)if(!n.equals(CNG) && !n.equals(WASH))return true;
        return false;
    }

    boolean keeps(Station s){
        for(String need:needs){
            if(need.equals(CNG)){if(!services.cng.contains(s.name))return false;}
            else if(need.equals(WASH)){if(!services.wash.contains(s.name))return false;}
            else if(prices!=null && !prices.stations.isEmpty()){
                Map<String,String> row=prices.stations.get(s.name);
                if(row==null || !row.containsKey(need))return false;
            }
        }
        return true;
    }

    List<Station> apply(List<Station> stations){
        if(!active())return stations;
        List<Station> kept=new ArrayList<>();
        for(Station s:stations)if(keeps(s))kept.add(s);
        return kept;
    }

    /** Short label for the car title, e.g. "LPG+Myčka". */
    String label(){return String.join("+",needs);}
}
