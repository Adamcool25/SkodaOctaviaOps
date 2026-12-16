package sk.cockpit;

import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

final class Weather {
    static String arrival(String city,long epoch,boolean cs) throws Exception {
        JSONObject place=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language="+(cs?"cs":"sk")+"&name="+URLEncoder.encode(city,"UTF-8"))
            .getJSONArray("results").getJSONObject(0);
        JSONObject hourly=get("https://api.open-meteo.com/v1/forecast?timezone=auto&timeformat=unixtime&forecast_days=3&hourly=temperature_2m,precipitation_probability&latitude="+place.getDouble("latitude")+"&longitude="+place.getDouble("longitude")).getJSONObject("hourly");
        return place.getString("name")+", "+place.optString("country_code")+" · "+hourAt(hourly,epoch,cs);
    }
    static String hourAt(JSONObject hours,long epoch,boolean cs)throws JSONException{
        JSONArray times=hours.getJSONArray("time");
        for(int i=0;i<times.length();i++){
            long start=times.getLong(i);
            if(start<=epoch && epoch<start+3600){
                JSONArray temp=hours.getJSONArray("temperature_2m"),rain=hours.getJSONArray("precipitation_probability");
                if(temp.isNull(i)||rain.isNull(i))throw new JSONException("Incomplete weather");
                return temp.getDouble(i)+" °C · "+(cs?"srážky ":"zrážky ")+rain.getInt(i)+" %";
            }
        }
        throw new JSONException("No forecast at arrival");
    }
    private static JSONObject get(String url) throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        conn.setConnectTimeout(7000);
        conn.setReadTimeout(7000);
        try(Scanner input=new Scanner(conn.getInputStream(),"UTF-8")){
            return new JSONObject(input.useDelimiter("\\A").next());
        } finally { conn.disconnect(); }
    }
    static String city(String city,boolean cs) throws Exception {
        JSONObject place=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language="+(cs?"cs":"sk")+"&name="+URLEncoder.encode(city,"UTF-8"))
            .getJSONArray("results").getJSONObject(0);
        return forecast(place.getString("name")+", "+place.optString("country_code"),place.getDouble("latitude"),place.getDouble("longitude"),cs);
    }
    static String forecast(String label,double lat,double lon,boolean cs) throws Exception {
        JSONObject data=get("https://api.open-meteo.com/v1/forecast?timezone=auto&forecast_hours=5&current=temperature_2m,apparent_temperature,weather_code&hourly=temperature_2m,precipitation_probability&latitude="+lat+"&longitude="+lon);
        return format(label,data,cs);
    }
    static String format(String label,JSONObject data) throws JSONException {
        return format(label,data,false);
    }
    static String format(String label,JSONObject data,boolean cs) throws JSONException {
        JSONObject now=data.getJSONObject("current"), hours=data.getJSONObject("hourly");
        int code=now.getInt("weather_code");
        String sky=code==0?"Jasno":code<=2?"Polooblačno":code==3?"Zamračené":code<=48?"Hmla":code<60?"Mrholenie":code<70?"Dážď":code<80?"Sneženie":code<85?"Prehánky":code<90?"Snehové prehánky":"Búrka";
        if(cs) sky=code==0?"Jasno":code<=2?"Polojasno":code==3?"Zataženo":code<=48?"Mlha":code<60?"Mrholení":code<70?"Déšť":code<80?"Sněžení":code<85?"Přeháňky":code<90?"Sněhové přeháňky":"Bouřka";
        StringBuilder text=new StringBuilder(label+"   "+now.getString("temperature_2m")+" °C\n"+sky+(cs?" • pocitově ":" • pocitovo ")+now.getString("apparent_temperature")+" °C");
        for(int i=1;i<=4;i++) text.append("\n").append(hours.getJSONArray("time").getString(i).substring(11))
            .append("     ").append(hours.getJSONArray("temperature_2m").getString(i)).append(cs?" °C     srážky ":" °C     zrážky ")
            .append(hours.getJSONArray("precipitation_probability").getString(i)).append(" %");
        return text+"\nOpen-Meteo · CC BY 4.0";
    }
}
