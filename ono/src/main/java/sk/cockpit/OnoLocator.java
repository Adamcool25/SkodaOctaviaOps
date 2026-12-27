package sk.cockpit;

import android.Manifest;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.Build;
import android.os.Handler;
import android.os.SystemClock;
import androidx.core.location.LocationListenerCompat;
import androidx.core.location.LocationManagerCompat;
import androidx.core.location.LocationRequestCompat;
import androidx.core.os.CancellationSignal;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;

/**
 * Follows the phone position while Cockpit ONO is on the car screen. The last known position
 * is used at once so the list appears without waiting, then fresh fixes replace it.
 */
final class OnoLocator {
    interface Listener { void onFix(Location fix); }
    static final long USABLE=TimeUnit.MINUTES.toMillis(30);
    static final long FRESH=TimeUnit.MINUTES.toMillis(2);

    private final Context context;
    private final Executor main;
    private final Listener listener;
    private final LocationListenerCompat updates;
    private CancellationSignal signal;
    private boolean running;

    OnoLocator(Context context,Handler handler,Listener listener){
        this.context=context;
        this.main=handler::post;
        this.listener=listener;
        updates=fix->{if(running && fix!=null)listener.onFix(fix);};
    }

    boolean permitted(){return granted(Manifest.permission.ACCESS_FINE_LOCATION) || granted(Manifest.permission.ACCESS_COARSE_LOCATION);}
    boolean precise(){return granted(Manifest.permission.ACCESS_FINE_LOCATION);}
    private boolean granted(String permission){return context.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}

    void start(){
        if(running || !permitted())return;
        LocationManager manager=context.getSystemService(LocationManager.class);
        if(manager==null)return;
        running=true;
        Location last=lastKnown(manager);
        if(last!=null && age(last)<USABLE)listener.onFix(last);
        String provider=provider(manager);
        if(provider==null)return;
        try{
            LocationManagerCompat.requestLocationUpdates(manager,provider,new LocationRequestCompat.Builder(4000)
                .setMinUpdateDistanceMeters(30).setQuality(LocationRequestCompat.QUALITY_BALANCED_POWER_ACCURACY).build(),main,updates);
        }catch(SecurityException|IllegalArgumentException unavailable){ /* The one-off fix below may still work. */ }
        current(manager,provider);
    }

    /** Asks once more for a fresh position, for example after the driver taps refresh. */
    void refresh(){
        if(!running){start();return;}
        LocationManager manager=context.getSystemService(LocationManager.class);
        String provider=manager==null?null:provider(manager);
        if(provider!=null)current(manager,provider);
    }

    void stop(){
        running=false;
        if(signal!=null)signal.cancel();
        signal=null;
        LocationManager manager=context.getSystemService(LocationManager.class);
        if(manager!=null)try{LocationManagerCompat.removeUpdates(manager,updates);}catch(RuntimeException ignored){}
    }

    private void current(LocationManager manager,String provider){
        if(signal!=null)signal.cancel();
        signal=new CancellationSignal();
        try{LocationManagerCompat.getCurrentLocation(manager,provider,signal,main,updates::onLocationChanged);}
        catch(SecurityException|IllegalArgumentException ignored){}
    }

    private static Location lastKnown(LocationManager manager){
        Location best=null;
        for(String provider:manager.getAllProviders()){
            try{
                Location fix=manager.getLastKnownLocation(provider);
                if(fix!=null && (best==null || fix.getElapsedRealtimeNanos()>best.getElapsedRealtimeNanos()))best=fix;
            }catch(SecurityException|IllegalArgumentException ignored){}
        }
        return best;
    }

    static String provider(LocationManager manager){
        if(Build.VERSION.SDK_INT>=31 && enabled(manager,LocationManager.FUSED_PROVIDER))return LocationManager.FUSED_PROVIDER;
        if(enabled(manager,LocationManager.GPS_PROVIDER))return LocationManager.GPS_PROVIDER;
        if(enabled(manager,LocationManager.NETWORK_PROVIDER))return LocationManager.NETWORK_PROVIDER;
        return null;
    }
    private static boolean enabled(LocationManager manager,String provider){
        try{return manager.getAllProviders().contains(provider) && manager.isProviderEnabled(provider);}
        catch(RuntimeException unavailable){return false;}
    }

    static long age(Location fix){
        return TimeUnit.NANOSECONDS.toMillis(SystemClock.elapsedRealtimeNanos()-fix.getElapsedRealtimeNanos());
    }
    static boolean fresh(Location fix){return fix!=null && age(fix)<FRESH;}
}
