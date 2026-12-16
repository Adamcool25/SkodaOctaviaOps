package sk.cockpit;

import android.content.SharedPreferences;
import java.io.*;
import java.util.*;
import org.json.*;

final class SettingsFile {
    private static final String FORMAT="Cockpit settings 1";
    private static final Set<String> FLAGS=new HashSet<>(Arrays.asList("shuffle","gain","auto","stop",
        "readWeather","cz","localVoice","nightEnabled"));
    private static boolean valid(String key,Object value){
        if(FLAGS.contains(key))return value instanceof Boolean;
        if(key.equals("theme"))return Arrays.asList("Deň","Noc","Systém").contains(value);
        if(key.equals("language"))return Arrays.asList("sk","cs","system").contains(value);
        if(!(value instanceof Integer n)||n<0)return false;
        return switch(key){
            case "repeat" -> n<=2;
            case "navigation" -> n<Navigation.APPS.length;
            case "nightStart","nightEnd" -> n<1440;
            case "briefMode" -> n<=3;
            default -> false;
        };
    }
    static byte[] encode(SharedPreferences prefs)throws JSONException{
        JSONObject data=new JSONObject().put("format",FORMAT);
        for(var entry:prefs.getAll().entrySet())if(valid(entry.getKey(),entry.getValue()))
            data.put(entry.getKey(),entry.getValue());
        return data.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8);
    }
    static Map<String,Object> decode(InputStream in)throws Exception{
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        byte[] buffer=new byte[1024];
        int n;
        while((n=in.read(buffer))!=-1){
            if(bytes.size()+n>8192)throw new IOException();
            bytes.write(buffer,0,n);
        }
        JSONObject data=new JSONObject(bytes.toString("UTF-8"));
        if(!FORMAT.equals(data.remove("format")))throw new IOException();
        Map<String,Object> settings=new HashMap<>();
        Iterator<String> keys=data.keys();
        while(keys.hasNext()){
            String key=keys.next();
            Object value=data.get(key);
            if(!valid(key,value))throw new IOException();
            settings.put(key,value);
        }
        return settings;
    }
    static void restore(SharedPreferences prefs,Map<String,Object> values){
        var change=prefs.edit().remove("pending");
        var existing=prefs.getAll();
        for(String key:existing.keySet()){
            if(valid(key,existing.get(key)))change.remove(key);
        }
        for(var entry:values.entrySet()){
            String key=entry.getKey();
            Object value=entry.getValue();
            if(!valid(key,value))throw new IllegalArgumentException();
            if(value instanceof Integer n)change.putInt(key,n);
            else if(value instanceof Boolean b)change.putBoolean(key,b);
            else change.putString(key,(String)value);
        }
        change.apply();
    }
}
