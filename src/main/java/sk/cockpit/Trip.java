package sk.cockpit;

import org.json.*;
import java.util.*;

final class Trip {
    final String name,start,destination,city,playlist,station;
    final int minutes;
    final Map<String,Integer> stops=new LinkedHashMap<>();
    Trip(JSONObject data)throws JSONException{
        name=data.getString("name").trim();
        start=data.optString("start").trim();
        destination=data.getString("destination").trim();
        city=data.optString("city").trim();
        minutes=data.optInt("minutes",0);
        playlist=data.optString("playlist");
        station=data.optString("station");
        if(name.isEmpty()||destination.isEmpty()||minutes<0||minutes>1440)throw new JSONException("Invalid trip");
        JSONArray points=data.optJSONArray("stops");
        int prev=0;
        if(points!=null)for(int i=0;i<points.length();i++){
            String place=points.getJSONArray(i).getString(0).trim();
            int offset=points.getJSONArray(i).getInt(1);
            if(place.isEmpty()||offset<=prev||offset>=minutes||stops.containsKey(place))throw new JSONException("Invalid stop");
            stops.put(place,offset);
            prev=offset;
        }
    }
    String forecast(boolean cs)throws InterruptedException{
        long now=System.currentTimeMillis()/1000;
        StringBuilder text=new StringBuilder();
        add(text,start,now,cs);
        for(var point:stops.entrySet())add(text,point.getKey(),now+point.getValue()*60L,cs);
        add(text,city,now+minutes*60L,cs);
        return text+"Open-Meteo · CC BY 4.0";
    }
    private static void add(StringBuilder text,String city,long time,boolean cs)throws InterruptedException{
        if(Thread.currentThread().isInterrupted())throw new InterruptedException();
        text.append(java.time.format.DateTimeFormatter.ofPattern("d.M. HH:mm")
            .withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.ofEpochSecond(time))).append("   ");
        try{text.append(Weather.arrival(city,time,cs));}
        catch(Exception unavailable){text.append(city).append(cs?" · bez předpovědi":" · bez predpovede");}
        text.append("\n\n");
    }
}
