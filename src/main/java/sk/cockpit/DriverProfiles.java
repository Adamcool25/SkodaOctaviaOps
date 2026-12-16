package sk.cockpit;

import android.content.*;
import java.util.*;

final class DriverProfiles {
    private static final String[] KEYS={"theme","language","preferred","shuffle","repeat","gain","auto","stop",
        "readWeather","cz","localVoice","nightStart","nightEnd","nightEnabled"};
    private final Context c;
    private final SharedPreferences live,store;

    DriverProfiles(Context c){
        this.c=c;
        live=Library.prefs(c);
        store=c.getSharedPreferences("drivers",0);
    }
    String current(){return store.getString("active","");}
    List<String> names(){
        List<String> names=new ArrayList<>(store.getStringSet("names",Collections.emptySet()));
        Collections.sort(names,String.CASE_INSENSITIVE_ORDER);
        names.add(0,"");
        return names;
    }
    private static void copy(SharedPreferences.Editor editor,String key,Object value){
        if(value instanceof String s)editor.putString(key,s);
        else if(value instanceof Integer i)editor.putInt(key,i);
        else if(value instanceof Boolean b)editor.putBoolean(key,b);
        else editor.remove(key);
    }
    boolean create(String label){
        String name=label.trim();
        if(name.isEmpty()||name.length()>40||name.contains("/"))return false;
        List<String> names=names();
        names.remove(0);
        for(String other:names)if(other.equalsIgnoreCase(name))return false;
        names.add(name);
        store.edit().putStringSet("names",new HashSet<>(names)).apply();
        select(name);
        return true;
    }
    void select(String name){
        if(current().equals(name)||!names().contains(name))return;
        var saved=store.edit();
        var values=live.getAll();
        for(String key:KEYS)copy(saved,current()+"/"+key,values.get(key));
        saved.putString("active",name).apply();
        var change=live.edit().remove("pending");
        var data=store.getAll();
        for(String key:KEYS)copy(change,key,data.get(name+"/"+key));
        change.apply();
        String preferred=live.getString("preferred","last");
        if(preferred.startsWith("list/")&&!Playlists.names(c).containsKey(preferred))
            live.edit().remove("preferred").apply();
    }
    void remove(String name){
        if(name.isEmpty()||current().equals(name))return;
        Set<String> names=new HashSet<>(names());
        names.remove("");
        if(!names.remove(name))return;
        var edit=store.edit().putStringSet("names",names);
        for(String key:KEYS)edit.remove(name+"/"+key);
        edit.apply();
    }
}
