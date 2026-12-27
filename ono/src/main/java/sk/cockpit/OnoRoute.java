package sk.cockpit;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import org.json.*;

/** A road route from the Mapy.com routing service and the distances along it. */
final class OnoRoute {
    static final String API="https://api.mapy.com/v1/routing/route";
    /** Pumps this far beside the route still count as on it. */
    static final double NEAR_KM=1.5;
    /** A pump stays listed until the car is this far past it. */
    static final double PASSED_KM=0.3;

    private final double[] lat,lon,km;

    private OnoRoute(double[] lat,double[] lon){
        this.lat=lat;
        this.lon=lon;
        km=new double[lat.length];
        for(int i=1;i<km.length;i++){
            double[] d=flat(lat[i-1],lon[i-1],lat[i],lon[i]);
            km[i]=km[i-1]+Math.hypot(d[0],d[1]);
        }
    }

    static OnoRoute of(double[] lat,double[] lon){
        if(lat.length<2 || lat.length!=lon.length)throw new IllegalArgumentException("No route");
        return new OnoRoute(lat,lon);
    }

    double length(){return km[km.length-1];}

    /** East and north kilometres from one point to another; exact enough over one route segment. */
    private static double[] flat(double lat1,double lon1,double lat2,double lon2){
        return new double[]{(lon2-lon1)*111.32*Math.cos(Math.toRadians((lat1+lat2)/2)),(lat2-lat1)*111.19};
    }

    /** {kilometres from the start, kilometres beside the route} for the closest point of the route. */
    double[] project(double atLat,double atLon){
        double best=Double.MAX_VALUE,along=0;
        for(int i=1;i<km.length;i++){
            double[] segment=flat(lat[i-1],lon[i-1],lat[i],lon[i]),point=flat(lat[i-1],lon[i-1],atLat,atLon);
            double square=segment[0]*segment[0]+segment[1]*segment[1];
            double t=square==0?0:Math.max(0,Math.min(1,(point[0]*segment[0]+point[1]*segment[1])/square));
            double off=Math.hypot(point[0]-t*segment[0],point[1]-t*segment[1]);
            if(off<best){
                best=off;
                along=km[i-1]+t*(km[i]-km[i-1]);
            }
        }
        return new double[]{along,best};
    }

    /** Pumps near the route that are not yet passed, with the road kilometres left to each. */
    Map<String,Double> ahead(List<Station> stations,double now){
        Map<String,Double> result=new HashMap<>();
        for(Station s:stations){
            double[] at=project(s.lat,s.lon);
            if(at[1]<=NEAR_KM && at[0]>=now-PASSED_KM)result.put(s.name,Math.max(0,at[0]-now));
        }
        return result;
    }

    static String url(double fromLat,double fromLon,OnoShare.Destination to){
        StringBuilder url=new StringBuilder(API)
            .append("?start=").append(point(fromLat,fromLon))
            .append("&end=").append(point(to.lat,to.lon))
            .append("&routeType=").append(to.routeType).append("&format=geojson");
        for(int i=0;i<Math.min(15,to.via.size());i++)
            url.append(i==0?"&waypoints=":";").append(point(to.via.get(i)[0],to.via.get(i)[1]));
        return url.toString();
    }
    private static String point(double lat,double lon){return String.format(Locale.ROOT,"%.6f,%.6f",lon,lat);}

    static OnoRoute parse(String json) throws JSONException {
        JSONArray line=new JSONObject(json).getJSONObject("geometry").getJSONObject("geometry").getJSONArray("coordinates");
        double[] lat=new double[line.length()],lon=new double[line.length()];
        for(int i=0;i<lat.length;i++){
            lon[i]=line.getJSONArray(i).getDouble(0);
            lat[i]=line.getJSONArray(i).getDouble(1);
        }
        if(lat.length<2)throw new JSONException("No route");
        return new OnoRoute(lat,lon);
    }

    /** The service refused the key. */
    static final class BadKey extends IOException {}

    /** The key travels in a header, so it is in no address. */
    static String download(String url,String key) throws IOException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setInstanceFollowRedirects(false);
        c.setConnectTimeout(8000);
        c.setReadTimeout(15000);
        c.setRequestProperty("X-Mapy-Api-Key",key);
        try{
            int code=c.getResponseCode();
            if(code==401 || code==403)throw new BadKey();
            if(code!=200)throw new IOException("Routing answered "+code);
            ByteArrayOutputStream body=new ByteArrayOutputStream();
            try(InputStream in=c.getInputStream()){
                byte[] part=new byte[8192];
                for(int n;(n=in.read(part))>0;){
                    body.write(part,0,n);
                    if(body.size()>8_000_000)throw new IOException("Route too large");
                }
            }
            return new String(body.toByteArray(),StandardCharsets.UTF_8);
        }finally{c.disconnect();}
    }
}
