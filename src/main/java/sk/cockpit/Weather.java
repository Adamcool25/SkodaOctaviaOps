package sk.cockpit;

import org.json.*;
import java.net.*;
import java.io.*;
import java.util.*;

final class Weather {
    private static JSONObject get(String url) throws Exception {
        HttpURLConnection conn=(HttpURLConnection)new URL(url).openConnection();
        conn.setConnectTimeout(7000);
        conn.setReadTimeout(7000);
        try(Scanner input=new Scanner(conn.getInputStream(),"UTF-8")){
            return new JSONObject(input.useDelimiter("\\A").next());
        } finally { conn.disconnect(); }
    }
    static String city(String city) throws Exception {
        JSONObject place=get("https://geocoding-api.open-meteo.com/v1/search?count=1&language=sk&name="+URLEncoder.encode(city,"UTF-8"))
            .getJSONArray("results").getJSONObject(0);
        return forecast(place.getString("name")+", "+place.optString("country_code"),place.getDouble("latitude"),place.getDouble("longitude"));
    }
    static String forecast(String label,double lat,double lon) throws Exception {
        JSONObject data=get("https://api.open-meteo.com/v1/forecast?timezone=auto&forecast_hours=5&current=temperature_2m,apparent_temperature,weather_code&hourly=temperature_2m,precipitation_probability&latitude="+lat+"&longitude="+lon);
        return format(label,data);
    }
    static String format(String label,JSONObject data) throws JSONException {
        JSONObject now=data.getJSONObject("current"), hours=data.getJSONObject("hourly");
        int code=now.getInt("weather_code");
        String sky=code==0?"Jasno":code<=2?"Polooblačno":code==3?"Zamračené":code<=48?"Hmla":code<60?"Mrholenie":code<70?"Dážď":code<80?"Sneženie":code<85?"Prehánky":code<90?"Snehové prehánky":"Búrka";
        StringBuilder text=new StringBuilder(label+"   "+now.getString("temperature_2m")+" °C\n"+sky+" • pocitovo "+now.getString("apparent_temperature")+" °C");
        for(int i=1;i<=4;i++) text.append("\n").append(hours.getJSONArray("time").getString(i).substring(11))
            .append("     ").append(hours.getJSONArray("temperature_2m").getString(i)).append(" °C     zrážky ")
            .append(hours.getJSONArray("precipitation_probability").getString(i)).append(" %");
        return text+"\nOpen-Meteo · CC BY 4.0";
    }
}
