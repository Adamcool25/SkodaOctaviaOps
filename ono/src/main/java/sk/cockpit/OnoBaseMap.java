package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;

/**
 * The map under the pumps. Google is the map Android Auto draws itself; the others ONO draws
 * from tiles, which needs a host with Car API 7.
 */
enum OnoBaseMap {
    GOOGLE("google",null),
    MAPY("mapy","basic"),
    MAPY_OUTDOOR("mapy-outdoor","outdoor"),
    MAPY_AERIAL("mapy-aerial","aerial"),
    OSM("osm",null);

    static final String PREF="onoBaseMap";

    final String id;
    /** The Mapy.com map set, or null when the tiles are not from Mapy.com. */
    final String mapset;

    OnoBaseMap(String id,String mapset){
        this.id=id;
        this.mapset=mapset;
    }

    /** Mapy.com maps need the driver's own key; without it the choice falls back to Google. */
    static OnoBaseMap current(Context c){
        SharedPreferences prefs=Library.prefs(c);
        String saved=prefs.getString(PREF,null);
        // Before the choice there was only a switch for the OpenStreetMap trial.
        if(saved==null)return prefs.getBoolean(OnoScreen.OSM,false)?OSM:GOOGLE;
        for(OnoBaseMap map:values())if(map.id.equals(saved))
            return map.mapset!=null && key(c).isEmpty()?GOOGLE:map;
        return GOOGLE;
    }

    static String key(Context c){return Library.prefs(c).getString(OnoTrip.KEY,"").trim();}

    int title(){
        return switch(this){
            case GOOGLE -> R.string.ono_map_google;
            case MAPY -> R.string.ono_map_mapy;
            case MAPY_OUTDOOR -> R.string.ono_map_outdoor;
            case MAPY_AERIAL -> R.string.ono_map_aerial;
            case OSM -> R.string.ono_map_osm;
        };
    }
}
