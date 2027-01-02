package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.SystemClock;
import java.util.*;
import java.util.concurrent.Executor;
import org.json.*;

/**
 * The trip shared from Mapy.com. Only the destination is stored; the route itself stays in memory,
 * because the routing service does not allow keeping its results.
 */
final class OnoTrip {
    static final String KEY="onoMapyKey",DESTINATION="onoTrip",LINK="onoTripLink",STOP="onoTripStop";
    static final long KEEP=12*60*60*1000L;
    /** At most one routing request in this time. */
    static final long RETRY=60_000;
    /** This far beside the route means the driver took another road. */
    static final double OFF_KM=0.7;
    static final double ARRIVED_KM=0.4;

    enum State { NONE, NO_KEY, BAD_KEY, LINK_WAITING, WAITING_FOR_POSITION, LOADING, FAILED, READY }

    interface Source {
        String route(String url,String key) throws java.io.IOException;
        String location(String url) throws java.io.IOException;
    }
    static final Source NETWORK=new Source(){
        @Override public String route(String url,String key) throws java.io.IOException {return OnoRoute.download(url,key);}
        @Override public String location(String url) throws java.io.IOException {return OnoShare.location(url);}
    };

    static String key(Context c){return Library.prefs(c).getString(KEY,"").trim();}

    static void save(Context c,OnoShare.Destination d,long now){
        try{
            JSONArray via=new JSONArray();
            for(double[] p:d.via)via.put(new JSONArray().put(p[0]).put(p[1]));
            Library.prefs(c).edit().remove(LINK).remove(STOP).putString(DESTINATION,new JSONObject().put("lat",d.lat)
                .put("lon",d.lon).put("type",d.routeType).put("via",via).put("at",now).toString()).apply();
        }catch(JSONException impossible){throw new IllegalStateException(impossible);}
    }

    static OnoShare.Destination saved(Context c,long now){
        String text=Library.prefs(c).getString(DESTINATION,null);
        if(text==null)return null;
        try{
            JSONObject data=new JSONObject(text);
            if(now-data.getLong("at")>KEEP)return null;
            List<double[]> via=new ArrayList<>();
            JSONArray list=data.getJSONArray("via");
            for(int i=0;i<list.length();i++)
                via.add(new double[]{list.getJSONArray(i).getDouble(0),list.getJSONArray(i).getDouble(1)});
            return new OnoShare.Destination(data.getDouble("lat"),data.getDouble("lon"),data.getString("type"),via);
        }catch(JSONException broken){return null;}
    }

    /** A shared link that could not be opened yet, for example without internet. */
    static void saveLink(Context c,String link){
        Library.prefs(c).edit().remove(DESTINATION).remove(STOP).putString(LINK,link).apply();
    }

    static void clear(Context c){
        Library.prefs(c).edit().remove(DESTINATION).remove(LINK).remove(STOP).apply();
    }

    /** The driver left for a pump, so the navigation app no longer leads to the destination. */
    static boolean stopped(Context c){return Library.prefs(c).getBoolean(STOP,false);}
    static void stopped(Context c,boolean on){Library.prefs(c).edit().putBoolean(STOP,on).apply();}

    private final Context context;
    private final Executor io,main;
    private final Source source;
    private final Runnable changed;
    private State state=State.NONE;
    private OnoRoute route;
    /** The stored text the route belongs to; another text means another trip. */
    private String routeFor;
    private long lastTry=-RETRY;
    private boolean busy;
    private double along,left;

    OnoTrip(Context context,Executor io,Executor main,Source source,Runnable changed){
        this.context=context;
        this.io=io;
        this.main=main;
        this.source=source;
        this.changed=changed;
    }

    State state(){return state;}
    /** Road kilometres to the destination, valid when the state is READY. */
    double left(){return left;}
    boolean active(){
        SharedPreferences prefs=Library.prefs(context);
        return prefs.contains(DESTINATION) || prefs.contains(LINK);
    }

    /** Lets the next position ask for the route again at once. */
    void retry(){lastTry=-RETRY;}

    Map<String,Double> ahead(List<Station> stations){
        return state==State.READY?route.ahead(stations,along):Collections.emptyMap();
    }

    /** Called with every position; fix may be null. */
    void update(Location fix){
        String link=Library.prefs(context).getString(LINK,null);
        if(link!=null){
            state=State.LINK_WAITING;
            route=null;
            openLink(link);
            return;
        }
        String text=Library.prefs(context).getString(DESTINATION,null);
        OnoShare.Destination to=saved(context,System.currentTimeMillis());
        if(to==null){
            state=State.NONE;
            route=null;
            routeFor=null;
            return;
        }
        if(!text.equals(routeFor)){
            route=null;
            routeFor=text;
            lastTry=-RETRY;
        }
        if(key(context).isEmpty()){
            state=State.NO_KEY;
            route=null;
            return;
        }
        boolean fresh=OnoLocator.fresh(fix);
        boolean off=false;
        if(route!=null && fix!=null){
            double[] at=route.project(fix.getLatitude(),fix.getLongitude());
            off=at[1]>OFF_KM;
            if(!off){
                along=at[0];
                left=Math.max(0,route.length()-along);
                if(left<ARRIVED_KM){
                    clear(context);
                    state=State.NONE;
                    route=null;
                    return;
                }
                state=State.READY;
                return;
            }
        }
        if(!fresh){
            if(route==null)state=State.WAITING_FOR_POSITION;
            return;
        }
        if(busy || SystemClock.elapsedRealtime()-lastTry<RETRY)return;
        if(route==null)state=State.LOADING;
        fetch(fix.getLatitude(),fix.getLongitude(),to,text,key(context));
    }

    private void fetch(double lat,double lon,OnoShare.Destination to,String forText,String key){
        busy=true;
        lastTry=SystemClock.elapsedRealtime();
        // After leaving the route the passed stops must not pull the new one back.
        if(route!=null){
            List<double[]> via=new ArrayList<>();
            for(double[] p:to.via)if(route.project(p[0],p[1])[0]>along)via.add(p);
            to=new OnoShare.Destination(to.lat,to.lon,to.routeType,via);
        }
        String url=OnoRoute.url(lat,lon,to);
        io.execute(()->{
            OnoRoute found=null;
            State failure=State.FAILED;
            try{found=OnoRoute.parse(source.route(url,key));}
            catch(OnoRoute.BadKey refused){failure=State.BAD_KEY;}
            catch(Exception unavailable){ /* Tried again after a minute. */ }
            OnoRoute result=found;
            State failed=failure;
            main.execute(()->{
                busy=false;
                if(!forText.equals(Library.prefs(context).getString(DESTINATION,null)))return;
                if(result!=null){
                    route=result;
                    along=0;
                    left=result.length();
                    state=State.READY;
                }else if(route==null || failed==State.BAD_KEY){
                    route=null;
                    state=failed;
                }
                changed.run();
            });
        });
    }

    private void openLink(String link){
        if(busy || SystemClock.elapsedRealtime()-lastTry<RETRY)return;
        busy=true;
        lastTry=SystemClock.elapsedRealtime();
        io.execute(()->{
            OnoShare.Destination found=null;
            boolean reached=true;
            try{found=OnoShare.resolve(link,source::location);}
            catch(java.io.IOException offline){reached=false;}
            OnoShare.Destination result=found;
            boolean answered=reached;
            main.execute(()->{
                busy=false;
                if(!link.equals(Library.prefs(context).getString(LINK,null)))return;
                if(result!=null){
                    lastTry=-RETRY;
                    save(context,result,System.currentTimeMillis());
                }else if(answered)clear(context);
                changed.run();
            });
        });
    }
}
