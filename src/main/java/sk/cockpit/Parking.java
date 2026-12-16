package sk.cockpit;

import android.Manifest;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.*;
import android.net.Uri;
import android.os.*;
import androidx.core.location.LocationManagerCompat;
import java.text.DateFormat;
import java.util.*;

final class Parking {
    private final Dashboard screen;
    private final SharedPreferences store;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private androidx.core.os.CancellationSignal request;

    Parking(Dashboard screen){
        this.screen=screen;
        store=screen.getSharedPreferences("parking",Context.MODE_PRIVATE);
    }
    void show(){
        var dialog=screen.dialog().setTitle(screen.tr("Kde parkujem","Kde parkuji"))
            .setPositiveButton(screen.tr("Uložiť tu","Uložit zde"),(d,i)->locate())
            .setNegativeButton(android.R.string.cancel,null);
        String point=store.getString("point","");
        if(point.isEmpty()){
            dialog.setMessage(screen.tr("Uložím jedno miesto v telefóne. Poloha môže byť približná.",
                "Uložím jedno místo v telefonu. Poloha může být přibližná.")).show();
            return;
        }
        String when=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(store.getLong("when",0)));
        dialog.setTitle(when+"  ·  ±"+store.getInt("accuracy",0)+" m")
            .setItems(new String[]{screen.tr("Pešo k autu • Google Maps","Pěšky k autu • Google Maps"),
                screen.tr("Zmazať miesto","Smazat místo")},(d,i)->{
                if(i==1){store.edit().clear().apply();show();return;}
                try{screen.startActivity(new Intent(Intent.ACTION_VIEW,walking(point)));}
                catch(ActivityNotFoundException|SecurityException ex){screen.notice(screen.getString(R.string.nav));}
            }).show();
    }
    static Uri walking(String point){
        return Uri.parse("https://www.google.com/maps/dir/").buildUpon().appendQueryParameter("api","1")
            .appendQueryParameter("destination",point).appendQueryParameter("travelmode","walking").build();
    }
    static boolean recent(Location loc,long now){
        if(loc==null || !loc.hasAccuracy() || !(loc.getAccuracy()>0) || Math.abs(loc.getLatitude())>90 ||
            Math.abs(loc.getLongitude())>180 || Double.isNaN(loc.getLatitude()) || Double.isNaN(loc.getLongitude()))return false;
        long age=now-loc.getElapsedRealtimeNanos();
        return loc.getElapsedRealtimeNanos()>0 && age>=0 && age<=60000000000L;
    }
    void cancel(){
        timer.removeCallbacksAndMessages(null);
        if(request!=null){request.cancel();request=null;}
    }
    void locate(){
        if(screen.inDrive())return;
        if(screen.checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            screen.requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},10);
            return;
        }
        cancel();
        LocationManager manager=screen.getSystemService(LocationManager.class);
        try{
            boolean fine=screen.checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION)==PackageManager.PERMISSION_GRANTED;
            String source=fine&&manager.isProviderEnabled(LocationManager.GPS_PROVIDER)?
                LocationManager.GPS_PROVIDER:LocationManager.NETWORK_PROVIDER;
            if(!manager.isProviderEnabled(source)){failed();return;}
            var task=new androidx.core.os.CancellationSignal();
            request=task;
            screen.notice(screen.getString(R.string.locating));
            timer.postDelayed(this::failed,25000);
            LocationManagerCompat.getCurrentLocation(manager,source,task,
                androidx.core.content.ContextCompat.getMainExecutor(screen),loc->{
                    if(task!=request || screen.inDrive())return;
                    if(!recent(loc,SystemClock.elapsedRealtimeNanos())){failed();return;}
                    cancel();
                    int accuracy=Math.round(loc.getAccuracy());
                    screen.dialog().setTitle(screen.tr("Presnosť","Přesnost")+" ±"+accuracy+" m")
                        .setMessage(screen.tr("Uložiť túto polohu namiesto predošlej?","Uložit tuto polohu místo předchozí?"))
                        .setNegativeButton(android.R.string.cancel,null)
                        .setPositiveButton(R.string.save,(d,i)->{
                            if(!recent(loc,SystemClock.elapsedRealtimeNanos())){failed();return;}
                            store.edit().putString("point",loc.getLatitude()+","+loc.getLongitude())
                                .putLong("when",System.currentTimeMillis()).putInt("accuracy",accuracy).apply();
                            show();
                        }).show();
                });
        }catch(IllegalArgumentException|SecurityException e){failed();}
    }
    private void failed(){
        cancel();
        if(!screen.inDrive())screen.notice(screen.getString(R.string.no_location));
    }
}
