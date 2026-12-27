package sk.cockpit;

import java.io.IOException;
import java.net.*;
import java.util.*;
import java.util.regex.*;

/**
 * Reads where a driver is going from a link shared by Mapy.com. A short link redirects to a long
 * address: a route carries its points in "rc", a place its coordinates in "x" and "y".
 * The format is not documented by Mapy.com and may change.
 */
final class OnoShare {
    private static final Pattern LINK=Pattern.compile("https://(?:www\\.)?mapy\\.(?:com|cz)/[^\\s\"<>]*");
    private static final String ALPHABET="0ABCD2EFGH4IJKLMN6OPQRST8UVWXYZ-1abcd3efgh5ijklmn7opqrst9uvwxyz.";
    private static final double SCALE=1<<28;

    static final class Destination {
        final double lat,lon;
        final String routeType;
        /** Stops on the way as {lat, lon}. */
        final List<double[]> via;
        Destination(double lat,double lon,String routeType,List<double[]> via){
            this.lat=lat;
            this.lon=lon;
            this.routeType=routeType;
            this.via=via;
        }
    }

    /** Where a short link leads, or null when it does not redirect. */
    interface Redirects { String location(String url) throws IOException; }

    static String link(String text){
        if(text==null)return null;
        Matcher m=LINK.matcher(text);
        return m.find()?m.group().replaceAll("[.,;)]+$",""):null;
    }

    static Destination resolve(String link,Redirects redirects) throws IOException {
        String url=link;
        for(int hop=0;hop<4;hop++){
            Destination found=parse(url);
            if(found!=null)return found;
            String next=redirects.location(url);
            if(next==null)return null;
            url=URI.create(url).resolve(next).toString();
            if(link(url)==null)return null;
        }
        return null;
    }

    static Destination parse(String url){
        Map<String,String> query=new HashMap<>();
        int mark=url.indexOf('?');
        if(mark<0)return null;
        try{
            for(String part:url.substring(mark+1).split("&")){
                String[] pair=part.split("=",2);
                String value=pair.length<2?"":URLDecoder.decode(pair[1],"UTF-8");
                if(!value.isEmpty())query.putIfAbsent(pair[0],value);
            }
            if(query.containsKey("rc")){
                List<double[]> points=decode(query.get("rc"));
                if(points.isEmpty())return null;
                double[] end=points.get(points.size()-1);
                String profile=query.getOrDefault("mrp","");
                return destination(end[0],end[1],profile.matches(".*\"c\":111\\D.*")?"car_fast":"car_fast_traffic",
                    points.size()>2?new ArrayList<>(points.subList(1,points.size()-1)):Collections.emptyList());
            }
            // Without "source" x and y are only the part of the map someone was looking at.
            if(query.containsKey("source") && query.containsKey("x") && query.containsKey("y"))
                return destination(Double.parseDouble(query.get("y")),Double.parseDouble(query.get("x")),
                    "car_fast_traffic",Collections.emptyList());
        }catch(java.io.UnsupportedEncodingException|IllegalArgumentException|IndexOutOfBoundsException broken){
            return null;
        }
        return null;
    }

    private static Destination destination(double lat,double lon,String type,List<double[]> via){
        return Math.abs(lat)<=90 && Math.abs(lon)<=180?new Destination(lat,lon,type,via):null;
    }

    /** Mapy.com's compact coordinates: whole values in five characters, differences in two or three. */
    static List<double[]> decode(String text){
        long[] value=new long[2];
        List<double[]> points=new ArrayList<>();
        int i=0,n=0;
        while(i<text.length()){
            int first=digit(text,i++);
            if((first&48)==48){
                long whole=first&15;
                for(int k=0;k<4;k++)whole=(whole<<6)+digit(text,i++);
                value[n%2]=whole;
            }else if((first&32)!=0){
                long step=first&15;
                for(int k=0;k<2;k++)step=(step<<6)+digit(text,i++);
                value[n%2]+=step-(1<<15);
            }else{
                value[n%2]+=((long)(first&31)<<6)+digit(text,i++)-(1<<10);
            }
            if(++n%2==0)points.add(new double[]{value[1]*180/SCALE-90,value[0]*360/SCALE-180});
        }
        return points;
    }

    private static int digit(String text,int at){
        int value=ALPHABET.indexOf(text.charAt(at));
        if(value<0)throw new IllegalArgumentException("Not a coordinate");
        return value;
    }

    /** One request for a short link; only the address it points to is read. */
    static String location(String url) throws IOException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        c.setRequestProperty("User-Agent","ONO-v-aute");
        try{
            int code=c.getResponseCode();
            return code>=300 && code<400?c.getHeaderField("Location"):null;
        }finally{c.disconnect();}
    }
}
