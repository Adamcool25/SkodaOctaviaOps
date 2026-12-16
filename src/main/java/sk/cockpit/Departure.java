package sk.cockpit;

import android.app.AlertDialog;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.util.*;
import java.util.concurrent.*;

final class Departure {
    private final Dashboard a;
    private final ExecutorService io;
    private final SharedPreferences prefs,trips;
    private final ForecastVoice voice;
    private Future<?> job;
    private AlertDialog screen;
    private int generation;

    Departure(Dashboard a,ExecutorService io,ForecastVoice voice){
        this.a=a;this.io=io;this.voice=voice;
        prefs=Library.prefs(a);
        trips=a.getSharedPreferences("trips",0);
    }
    private String tr(String sk,String cs){return a.tr(sk,cs);}
    void show(){
        List<String> options=new ArrayList<>();
        options.add(prefs.getString("city","").isEmpty()?tr("Bez mesta","Bez města"):prefs.getString("city",""));
        options.addAll(new TreeSet<>(trips.getAll().keySet()));
        String title=tr("Prehľad pred cestou","Přehled před cestou");
        a.dialog().setTitle(title).setItems(options.toArray(new String[0]),(d,n)->{
            String city=prefs.getString("city","");
            int minutes=0;
            if(n>0)try{
                Trip trip=new Trip(new JSONObject(trips.getString(options.get(n),"")));
                city=trip.city;minutes=trip.minutes;
            }catch(Exception invalid){a.notice(tr("Neplatná cesta","Neplatná cesta"));return;}
            choose(city,minutes);
        }).show();
    }
    private void choose(String city,int minutes){
        List<String> stations=new ArrayList<>(new TreeSet<>(prefs.getStringSet("onoStars",Collections.emptySet())));
        stations.add(0,tr("Spoločná cena","Společná cena"));
        String[] order={tr("Počasie a palivo","Počasí a palivo"),tr("Palivo a počasie","Palivo a počasí"),tr("Len počasie","Jen počasí"),tr("Len palivo","Jen palivo")};
        int mode=prefs.getInt("briefMode",0);
        a.dialog().setTitle((city.isEmpty()?"":city+" · ")+prefs.getString("onoProduct","Nafta"))
            .setSingleChoiceItems(order,mode,(d,i)->prefs.edit().putInt("briefMode",i).apply())
            .setPositiveButton(tr("Prečítať","Přečíst"),(d,i)->{
                int selected=prefs.getInt("briefMode",0);
                if(selected==2||stations.size()==1)run(city,minutes,selected,"");
                else a.dialog().setTitle("TANK ONO").setItems(stations.toArray(new String[0]),
                    (dialog,n)->run(city,minutes,selected,n==0?"":stations.get(n))).show();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    static String combine(int mode,String weather,String price){
        return switch(mode){
            case 1->price+". "+weather;
            case 2->weather;
            case 3->price;
            default->weather+". "+price;
        };
    }
    static String price(FuelPrices data,String product,String station){
        if(data.stations.isEmpty())return station.isEmpty()?data.rows.get(product):null;
        FuelBoard board=new FuelBoard(data.stations,product,Collections.emptySet(),Collections.emptyMap(),false,false);
        return station.isEmpty()?board.common:board.prices.get(station);
    }
    private String fuel(String station){
        String product=prefs.getString("onoProduct","Nafta");
        String label="TANK ONO "+station+" "+product+" ";
        try{
            FuelPrices data=FuelPrices.load(a,System.currentTimeMillis(),FuelPrices::download);
            String value=price(data,product,station);
            if(value!=null){
                long age=Math.max(0,System.currentTimeMillis()-data.fetched)/60000;
                String saved=data.stale?tr("Uložená cena, vek ","Uložená cena, stáří ")+age+" min. ":"";
                return saved+label+value+" Kč/l"+(data.validFrom.isEmpty()?"":", "+tr("platí od ","platí od ")+data.validFrom);
            }
        }catch(Exception unavailable){ /* Keep weather available independently. */ }
        return label+tr("bez ceny","bez ceny");
    }
    void cancel(){
        generation++;
        if(job!=null)job.cancel(true);
        if(screen!=null){screen.dismiss();screen=null;}
        voice.stop();
    }
    private void run(String city,int minutes,int mode,String station){
        cancel();
        int id=generation;
        boolean cs=a.isCzech();
        screen=a.dialog().setMessage(R.string.fetch).setPositiveButton(android.R.string.ok,null).show();
        screen.setOnDismissListener(d->{if(id==generation)cancel();});
        job=io.submit(()->{
            String weather=tr("Chýba mesto v cieli","Chybí město v cíli");
            if(mode!=3&&!city.isEmpty())try{
                weather=Weather.arrival(city,System.currentTimeMillis()/1000+minutes*60L,cs);
            }catch(Exception unavailable){weather=city+tr(" bez predpovede"," bez předpovědi");}
            if(Thread.currentThread().isInterrupted())return;
            String text=combine(mode,weather,mode==2?"":fuel(station));
            a.runOnUiThread(()->{
                if(id!=generation||a.inDrive()||!screen.isShowing())return;
                screen.setMessage(text+(mode==3?"":"\n\nOpen-Meteo · CC BY 4.0"));
                voice.read(a,text);
            });
        });
    }
}
