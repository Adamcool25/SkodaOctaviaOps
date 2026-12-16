package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;

final class Bookmarks {
    private final SharedPreferences store;
    Bookmarks(Context c){store=c.getSharedPreferences("recordings",0);}
    boolean has(String id){return store.contains(id);}
    void mark(String id,long position){store.edit().putLong(id,Math.max(0,position)).apply();}
    void remove(String id){store.edit().remove(id).apply();}
    long start(String id,long requested){return requested>0?requested:store.getLong(id,requested);}
    void remember(String id,long position,long duration){
        if(!has(id)||position<0)return;
        mark(id,duration>0&&position>=duration-1000?0:position);
    }
    static long back(long position){return Math.max(0,position-15000);}
}
