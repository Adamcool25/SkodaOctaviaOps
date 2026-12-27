package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.*;
import java.util.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

final class Station {
    // Fixed bounding box, independent of the phone location.
    static final String QUERY="[out:json][timeout:15][bbox:48.45,12.05,51.10,18.90];"
        +"(nwr[brand=ONO];nwr[brand=\"Tank ONO\"];nwr[brand=\"TANK ONO\"];"
        +"nwr[name=ONO];nwr[name=\"Tank ONO\"];nwr[name=\"TANK ONO\"];);out center;";
    final double lat,lon;
    final String name;

    private Station(double lat,double lon,String name){
        this.lat=lat;
        this.lon=lon;
        this.name=name;
    }

    double km(double latitude,double longitude){
        double a=Math.sin(Math.toRadians(lat-latitude)/2);
        double b=Math.sin(Math.toRadians(lon-longitude)/2);
        double h=a*a+Math.cos(Math.toRadians(latitude))*Math.cos(Math.toRadians(lat))*b*b;
        return 12742*Math.asin(Math.sqrt(Math.min(1,h)));
    }

    static List<Station> parsedForTest(double[][] points){
        List<Station> list=new ArrayList<>();
        for(double[] p:points)list.add(new Station(p[0],p[1],"ČS "+p[0]+" "+p[1]));
        return list;
    }

    String coordinates(){ return lat+","+lon; }

    static List<Station> parse(String json) throws JSONException {
        JSONObject data=new JSONObject(json);
        if(data.has("remark")) throw new JSONException("Incomplete data");
        JSONArray elements=data.getJSONArray("elements");
        List<Station> result=new ArrayList<>();
        for(int i=0;i<elements.length();i++){
            JSONObject item=elements.optJSONObject(i);
            if(item==null) continue;
            JSONObject tags=item.optJSONObject("tags");
            if(tags==null || !"fuel".equals(tags.optString("amenity"))) continue;
            boolean match=false;
            for(String field:new String[]{"name","operator","brand"}){
                String text=Rules.clean(tags.optString(field)).replace('-',' ');
                if(text.equals("ono") || text.matches(".*\\btank\\s*ono\\b.*")) match=true;
            }
            if(!match) continue;
            JSONObject point=item.optJSONObject("center");
            if(point==null) point=item;
            double lat=point.optDouble("lat"),lon=point.optDouble("lon");
            if(!(lat>=48.45 && lat<=51.10 && lon>=12.05 && lon<=18.90)) continue;
            String address=(tags.optString("addr:city")+" "+tags.optString("addr:street")+" "+
                tags.optString("addr:housenumber")).trim();
            if(address.isEmpty()) address=tags.optString("name","TANK ONO")+" · "+
                String.format(Locale.ROOT,"%.4f, %.4f",lat,lon);
            Station candidate=new Station(lat,lon,address);
            if(result.stream().noneMatch(s->s.km(lat,lon)<0.08)) result.add(candidate);
        }
        if(result.isEmpty()) throw new JSONException("No stations");
        return result;
    }

    static Result bundled(Context context,double lat,double lon) throws IOException {
        List<Station> points=new ArrayList<>();
        try(BufferedReader reader=new BufferedReader(new InputStreamReader(
                context.getAssets().open("stations.csv"),StandardCharsets.UTF_8))){
            long time=java.time.Instant.parse(reader.readLine()).toEpochMilli();
            for(String line;(line=reader.readLine())!=null;){
                String[] fields=line.split(",",3);
                if(fields.length!=3) throw new IOException("Station columns");
                double y=Double.parseDouble(fields[0]),x=Double.parseDouble(fields[1]);
                if(!(y>=48.45 && y<=51.10 && x>=12.05 && x<=18.90)) throw new IOException("Station coordinates");
                String address=fields[2].isEmpty()?fields[0]+", "+fields[1]:fields[2];
                if(points.stream().noneMatch(s->s.km(y,x)<0.08))
                    points.add(new Station(y,x,address));
            }
            if(points.isEmpty()) throw new IOException("Empty station list");
            return new Result(points,time,false,lat,lon);
        }
    }

    static final class Result {
        final List<Station> stations;
        final long fetched;
        final boolean stale;

        Result(List<Station> list,long time,boolean stale,double lat,double lon){
            stations=new ArrayList<>(list);
            stations.sort(Comparator.comparingDouble(s->s.km(lat,lon)));
            fetched=time;
            this.stale=stale;
        }
    }

    interface Source { String fetch() throws IOException; }

    static synchronized Result nearest(Context c,double lat,double lon,long now,Source source) throws Exception {
        SharedPreferences p=c.getSharedPreferences("stations",Context.MODE_PRIVATE);
        long time=p.getLong("time",0);
        List<Station> cache=null;
        try { cache=parse(p.getString("data","")); } catch(JSONException ignored){}
        if(cache!=null && now>=time && now-time<TimeUnit.HOURS.toMillis(24))
            return new Result(cache,time,false,lat,lon);
        try {
            String json=source.fetch();
            List<Station> list=parse(json);
            p.edit().putString("data",json).putLong("time",now).apply();
            return new Result(list,now,false,lat,lon);
        } catch(IOException|JSONException error){
            if(cache!=null) return new Result(cache,time,true,lat,lon);
            throw error;
        }
    }

    static String download() throws IOException {
        try {
            return download("https://overpass.private.coffee/api/interpreter");
        } catch(IOException unavailable){
            try { return download("https://overpass-api.de/api/interpreter"); }
            catch(IOException second){throw new IOException(unavailable.getMessage()+" / "+second.getMessage(),second);}
        }
    }

    private static String download(String endpoint) throws IOException {
        HttpURLConnection conn=(HttpURLConnection)new URL(endpoint+"?data="+URLEncoder.encode(QUERY,"UTF-8")).openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(25000);
        conn.setInstanceFollowRedirects(false);
        conn.setRequestProperty("User-Agent","Cockpit/"+BuildConfig.VERSION_NAME+" (Android; personal fuel station lookup)");
        try {
            if(conn.getResponseCode()!=200) throw new IOException("Overpass HTTP "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream(); ByteArrayOutputStream body=new ByteArrayOutputStream()){
                byte[] buffer=new byte[8192];
                for(int n;(n=in.read(buffer))!=-1;){
                    if(body.size()+n>1024*1024) throw new IOException("Oversized response");
                    body.write(buffer,0,n);
                }
                String response=body.toString("UTF-8");
                if(!response.trim().startsWith("{")) throw new IOException("Unexpected Overpass format");
                try { parse(response); }
                catch(JSONException e){throw new IOException("Incomplete station data",e);}
                return response;
            }
        } finally {conn.disconnect();}
    }
}
