package sk.cockpit;

import android.app.*;
import android.content.*;
import android.net.Uri;
import android.text.*;
import android.widget.*;
import org.json.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class Journeys {
    private final Dashboard a;
    private final Parking parking;
    private final ExecutorService io;
    private final SharedPreferences store;
    private Future<?> task;
    private AlertDialog progress;
    Journeys(Dashboard screen,Parking parking,ExecutorService io){
        this.a=screen;this.parking=parking;this.io=io;
        store=a.getSharedPreferences("trips",Context.MODE_PRIVATE);
    }
    private String tr(String sk,String cs){return a.tr(sk,cs);}
    void show(){
        List<String> names=new ArrayList<>(Arrays.asList(tr("Kde parkujem","Kde parkuji"),"＋ "+"Nová cesta",
            tr("Výstrahy počasia","Výstrahy počasí"),tr("Prehľad pred cestou","Přehled před cestou")));
        List<String> ids=new ArrayList<>(new TreeSet<>(store.getAll().keySet()));
        for(String id:ids)names.add("↗  "+id);
        a.dialog().setTitle(R.string.journeys).setItems(names.toArray(new String[0]),(d,n)->{
            if(n==0)parking.show();
            else if(n==1)edit(null,new JSONObject());
            else if(n==2)warnings();
            else if(n==3)a.brief();
            else open(ids.get(n-4));
        }).show();
    }
    private EditText field(LinearLayout layout,String hint,String value,boolean numeric){
        EditText input=new EditText(a);
        input.setHint(hint);
        input.setContentDescription(hint);
        input.setSingleLine();
        if(numeric)input.setInputType(InputType.TYPE_CLASS_NUMBER);
        input.setFilters(new InputFilter[]{new InputFilter.LengthFilter(numeric?4:120)});
        input.setText(value);
        layout.addView(input,-1,-2);
        return input;
    }
    private Spinner selector(LinearLayout layout,List<String> items,int current){
        Spinner picker=new Spinner(a);
        var adapter=new ArrayAdapter<>(a,android.R.layout.simple_spinner_item,items);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        picker.setAdapter(adapter);
        picker.setSelection(Math.max(0,current));
        layout.addView(picker,-1,Math.round(52*a.getResources().getDisplayMetrics().density));
        return picker;
    }
    private void label(LinearLayout layout,String text){
        TextView view=new TextView(a);
        view.setText(text);view.setTextSize(15);
        view.setPadding(0,20,0,8);layout.addView(view);
    }
    private void edit(String original,JSONObject data){
        LinearLayout form=new LinearLayout(a);
        form.setOrientation(LinearLayout.VERTICAL);
        int pad=Math.round(20*a.getResources().getDisplayMetrics().density);
        form.setPadding(pad,0,pad,pad);
        ScrollView scroll=new ScrollView(a);scroll.addView(form);
        EditText name=field(form,tr("Názov cesty","Název cesty"),data.optString("name"),false);
        EditText target=field(form,tr("Cieľ navigácie","Cíl navigace"),data.optString("destination"),false);
        Map<String,String> playlists=new LinkedHashMap<>();
        playlists.put("","— Playlist —");playlists.putAll(Playlists.names(a));
        List<String> keys=new ArrayList<>(playlists.keySet());
        Spinner play=selector(form,new ArrayList<>(playlists.values()),keys.indexOf(data.optString("playlist")));
        List<String> stations=new ArrayList<>();
        stations.add("— TANK ONO —");
        try{
            for(Station s:Station.bundled(a,0,0).stations)stations.add(s.name);
            Collections.sort(stations.subList(1,stations.size()));
        }catch(java.io.IOException ignored){}
        Spinner fuel=selector(form,stations,stations.indexOf(data.optString("station")));
        label(form,tr("Počasie na trase • voliteľné","Počasí po cestě • volitelné"));
        EditText start=field(form,tr("Mesto odchodu","Město odjezdu"),data.optString("start"),false);
        EditText city=field(form,tr("Cieľové mesto","Cílové město"),data.optString("city"),false);
        EditText duration=field(form,tr("Minút do cieľa","Minut do cíle"),data.optString("minutes"),true);
        label(form,tr("Zastávky • minúty od odchodu","Zastávky • minuty od odjezdu"));
        EditText[] places=new EditText[3],minutes=new EditText[3];
        JSONArray saved=data.optJSONArray("stops");
        for(int i=0;i<places.length;i++){
            JSONArray row=saved==null?null:saved.optJSONArray(i);
            LinearLayout pair=new LinearLayout(a);
            form.addView(pair,-1,-2);
            places[i]=field(pair,tr("Mesto ","Město ")+(i+1),row==null?"":row.optString(0),false);
            places[i].setLayoutParams(new LinearLayout.LayoutParams(0,-2,2));
            minutes[i]=field(pair,"Min.",row==null?"":row.optString(1),true);
            minutes[i].setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));
        }
        AlertDialog editor=a.dialog().setTitle(R.string.journeys).setView(scroll).setPositiveButton(R.string.save,null)
            .setNegativeButton(android.R.string.cancel,null).show();
        if(!editor.isShowing())return;
        editor.getButton(-1).setOnClickListener(v->{
            String id=value(name);
            if(id.isEmpty()||(!id.equals(original)&&store.contains(id))){
                name.setError(tr("Zvoľ nový názov","Zvol nový název"));return;
            }
            if(value(target).isEmpty()){target.setError(tr("Zadaj cieľ","Zadej cíl"));return;}
            try{
                JSONArray stops=new JSONArray();
                for(int i=0;i<places.length;i++)if(!value(places[i]).isEmpty()||!value(minutes[i]).isEmpty())
                    stops.put(new JSONArray().put(value(places[i])).put(Integer.parseInt(value(minutes[i]))));
                int total=value(duration).isEmpty()?0:Integer.parseInt(value(duration));
                if((total!=0||!value(start).isEmpty()||!value(city).isEmpty()||stops.length()!=0)
                    && (total==0||value(start).isEmpty()||value(city).isEmpty()))throw new JSONException("Route");
                JSONObject result=new JSONObject().put("name",id).put("destination",value(target))
                    .put("playlist",keys.get(play.getSelectedItemPosition()))
                    .put("station",fuel.getSelectedItemPosition()==0?"":fuel.getSelectedItem())
                    .put("start",value(start)).put("city",value(city)).put("stops",stops);
                if(total>0)result.put("minutes",total);
                new Trip(result);
                var save=store.edit();
                if(original!=null)save.remove(original);
                save.putString(id,result.toString()).apply();
                editor.dismiss();open(id);
            }catch(JSONException|NumberFormatException invalid){
                a.notice(tr("Doplň obe mestá a rastúce časy do 1440 minút.","Doplň obě města a rostoucí časy do 1440 minut."));
            }
        });
    }
    private static String value(EditText input){return input.getText().toString().trim();}
    private void open(String id){
        try{
            JSONObject data=new JSONObject(store.getString(id,""));
            Trip trip=new Trip(data);
            Map<String,Runnable> actions=new LinkedHashMap<>();
            actions.put(tr("Navigovať","Navigovat")+" · "+trip.destination,()->Navigation.open(a,trip.destination,false));
            if(trip.minutes>0)actions.put(tr("Počasie pri odchode teraz","Počasí při odjezdu teď"),()->{
                boolean cs=a.isCzech();
                load(()->trip.forecast(cs),result->a.dialog().setTitle(id+" · "+trip.minutes+" min")
                    .setMessage(result).setPositiveButton("OK",null).show());
            });
            if(!trip.playlist.isEmpty())actions.put("♫ "+Playlists.names(a).getOrDefault(trip.playlist,"Playlist"),()->a.tripMusic(trip.playlist));
            if(!trip.station.isEmpty())actions.put("TANK ONO · "+trip.station,()->{
                try{
                    for(Station s:Station.bundled(a,0,0).stations)if(s.name.equals(trip.station)){
                        Navigation.open(a,s.coordinates(),true);return;
                    }
                }catch(java.io.IOException ignored){}
                a.notice(a.getString(R.string.station_error));
            });
            actions.put(tr("Upraviť","Upravit"),()->edit(id,data));
            actions.put(tr("Zmazať","Smazat"),()->a.dialog().setTitle(id+" · "+tr("Zmazať?","Smazat?"))
                .setPositiveButton("OK",(d,i)->{store.edit().remove(id).apply();show();}).setNegativeButton(android.R.string.cancel,null).show());
            String[] options=actions.keySet().toArray(new String[0]);
            a.dialog().setTitle(id).setItems(options,(d,i)->actions.get(options[i]).run()).show();
        }catch(JSONException error){a.notice(tr("Neplatná cesta","Neplatná cesta"));}
    }
    void cancel(){
        if(task!=null)task.cancel(true);
        task=null;
        if(progress!=null)progress.dismiss();
        progress=null;
    }
    private <T> void load(Callable<T> read,Consumer<T> display){
        cancel();
        AlertDialog busy=a.dialog().setMessage(tr("Načítavam…","Načítám…"))
            .setNegativeButton(android.R.string.cancel,(d,i)->cancel()).setOnCancelListener(d->cancel()).show();
        if(!busy.isShowing())return;
        progress=busy;
        task=io.submit(()->{
            T value;
            try{value=read.call();}catch(Exception failed){value=null;}
            T result=value;
            a.runOnUiThread(()->{
                if(progress!=busy||!busy.isShowing()||a.inDrive())return;
                busy.dismiss();progress=null;
                if(result==null)a.dialog().setTitle(tr("Údaje nedostupné","Data nedostupná"))
                    .setMessage(tr("Skontroluj pripojenie a oficiálny zdroj.","Zkontroluj připojení a oficiální zdroj."))
                    .setPositiveButton("OK",null).show();
                else display.accept(result);
            });
        });
    }
    private void warnings(){
        a.dialog().setTitle("MeteoAlarm").setItems(new String[]{"Česko","Slovensko"},(d,i)->
            load(()->Warnings.load(i==1),feed->{
                String[] areas=feed.areas.keySet().toArray(new String[0]);
                var menu=a.dialog().setTitle("MeteoAlarm · "+Warnings.CLOCK.format(feed.updated))
                    .setPositiveButton("MeteoAlarm ↗",(dialog,n)->{
                        try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(Warnings.SITE)));}
                        catch(ActivityNotFoundException|SecurityException ex){a.notice(a.getString(R.string.nav));}
                    });
                if(areas.length==0)menu.setMessage(tr("Zdroj neuvádza žiadne platné výstrahy.","Zdroj neuvádí žádné platné výstrahy."));
                else menu.setItems(areas,(dialog,n)->a.dialog().setTitle(areas[n])
                    .setMessage(String.join("\n\n",feed.areas.get(areas[n]))+"\n\nMeteoAlarm · "+Warnings.CLOCK.format(feed.updated))
                    .setPositiveButton("OK",null).show());
                menu.show();
            })).show();
    }
}
