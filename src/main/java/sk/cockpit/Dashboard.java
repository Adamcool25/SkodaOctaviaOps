package sk.cockpit;

import android.app.*;
import android.content.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.car.app.connection.CarConnection;
import androidx.media3.common.*;
import androidx.media3.session.*;
import androidx.media3.session.MediaController;
import com.google.common.util.concurrent.ListenableFuture;
import java.util.*;
import java.util.concurrent.*;

public final class Dashboard extends ComponentActivity {
    private SharedPreferences prefs;
    private LinearLayout left,right;
    private TextView title,detail,status,weather;
    private ImageView cover;
    private Button toggle;
    private MediaController player;
    private ListenableFuture<MediaController> future;
    private final ExecutorService io=Executors.newFixedThreadPool(2);
    private final Handler timer=new Handler(Looper.getMainLooper());
    private List<MediaItem> tracks=Collections.emptyList();
    private int bg,panel,ink,accent,weatherId;
    private String art="";
    private final String audio=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";
    private int dp(int value){ return Math.round(value*getResources().getDisplayMetrics().density); }
    private void notice(String t){ Toast.makeText(this,t,Toast.LENGTH_LONG).show(); }
    private GradientDrawable shape(int color){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(18));
        return g;
    }
    private LinearLayout column(LinearLayout parent){
        LinearLayout box=new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14),dp(14),dp(14),dp(14));
        box.setBackground(shape(panel));
        LinearLayout.LayoutParams lp=parent.getOrientation()==LinearLayout.HORIZONTAL ?
            new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(5),dp(5),dp(5),dp(5));
        parent.addView(box,lp);
        return box;
    }
    private TextView label(LinearLayout box,String text,int size){
        TextView t=new TextView(this);
        t.setText(text); t.setTextSize(size); t.setTextColor(ink);
        t.setPadding(dp(6),dp(6),dp(6),dp(6));
        box.addView(t);
        return t;
    }
    private Button button(LinearLayout box,String text,Runnable action){
        Button b=new Button(this);
        b.setAllCaps(false); b.setTextSize(17); b.setText(text);
        b.setTextColor(ink); b.setBackground(shape(0x3064bd96));
        b.setMinHeight(dp(54));
        b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=box.getOrientation()==LinearLayout.HORIZONTAL?
            new LinearLayout.LayoutParams(0,-2,1):new LinearLayout.LayoutParams(-1,-2);
        lp.setMargins(dp(3),dp(4),dp(3),dp(4));
        box.addView(b,lp);
        return b;
    }
    private LinearLayout row(LinearLayout box){
        LinearLayout r=new LinearLayout(this);
        box.addView(r,-1,-2);
        return r;
    }
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=Library.prefs(this);
        String theme=prefs.getString("theme","Noc");
        boolean light=theme.equals("Deň") || (theme.equals("Systém") && (getResources().getConfiguration().uiMode&48)==16);
        bg=light?0xffe8f1ed:0xff0a1214;
        panel=light?0xffffffff:0xff172427;
        ink=light?0xff102822:0xfff0fff9;
        accent=light?0xff006945:0xff7af5b8;
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(bg);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(12,i.getSystemWindowInsetTop()+12,12,i.getSystemWindowInsetBottom()+12);
            return i;
        });
        LinearLayout body=new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(body);
        TextClock clock=new TextClock(this);
        clock.setFormat24Hour("'COCKPIT     /     'HH:mm");
        clock.setFormat12Hour("'COCKPIT     /     'hh:mm a");
        clock.setTextColor(accent); clock.setTextSize(22); clock.setPadding(24,16,24,16);
        body.addView(clock);
        LinearLayout cards=row(body);
        if(getResources().getConfiguration().screenWidthDp<660) cards.setOrientation(LinearLayout.VERTICAL);
        left=column(cards); right=column(cards);
        cover=new ImageView(this);
        cover.setImageResource(R.drawable.icon);
        left.addView(cover,-1,dp(108));
        title=label(left,"Vaša hudba",25);
        detail=label(left,"Načítavam knižnicu…",16);
        LinearLayout controls=row(left);
        button(controls,"⏮",()->command("previous")).setContentDescription("Predchádzajúca");
        toggle=button(controls,"▶",()->command(player!=null&&player.isPlaying()?"pause":"play"));
        button(controls,"⏭",()->command("next")).setContentDescription("Ďalšia");
        button(left,"Hudobná knižnica",()->browse("root"));
        button(left,"Vyhľadať",()->input("Interpret alebo skladba","",q->search(q,false)));
        button(left,"♡  Upraviť playlisty",this::lists);
        button(left,"Režim prehrávania",this::mode);
        status=label(right,"Android Auto",15); status.setTextColor(accent);
        Button ai=button(right,"Hovoriť s ChatGPT",this::chat);
        ai.setBackground(shape(0xff75edac)); ai.setTextColor(0xff09291a);
        button(right,"Hlasový príkaz",this::voice);
        weather=label(right,"Počasie • vyberte miesto",17);
        button(right,"Mesto alebo cieľ",()->input("Mesto pre Open-Meteo",prefs.getString("city",""),s->{
            prefs.edit().putString("city",s.trim()).apply(); refresh();
        }));
        button(right,"Moja poloha",this::locate);
        button(right,"Nastavenia",this::settings);
        setContentView(scroll);
        new CarConnection(this).getType().observe(this,t->status.setText(t==CarConnection.CONNECTION_TYPE_PROJECTION?"● Android Auto pripojené":"○ Bez projekcie"));
        future=new MediaController.Builder(this,new SessionToken(this,new ComponentName(this,Music.class))).buildAsync();
        future.addListener(()->{
            try {
                player=future.get();
                player.addListener(new Player.Listener(){
                    public void onEvents(Player p,Player.Events e){ update(); }
                    public void onPlayerError(PlaybackException e){ notice("Chyba prehrávania: "+e.getErrorCodeName()); }
                });
                update();
            } catch(Exception e){ notice("Prehrávač nedostupný"); }
        },getMainExecutor());
        if(!prefs.getBoolean("intro",false)) new AlertDialog.Builder(this).setTitle("Vitajte v Cockpite")
            .setMessage("Pri parkovaní povoľte hudbu a vyberte skladbu. V aute otvorte Cockpit medzi médiami. Poloha je voliteľná. Mesto alebo približné súradnice odošleme Open-Meteo len pri použití počasia. Hlas spracuje systémová služba.")
            .setPositiveButton("Povoliť hudbu",(d,i)->{prefs.edit().putBoolean("intro",true).apply(); permission();})
            .setNegativeButton("Neskôr",null).show();
    }
    private void permission(){ requestPermissions(new String[]{audio},1); }
    @Override public void onStart(){
        super.onStart();
        scan();
        timer.post(new Runnable(){ public void run(){ refresh(); timer.postDelayed(this,1800000); }});
    }
    @Override public void onStop(){ timer.removeCallbacksAndMessages(null); super.onStop(); }
    @Override public void onDestroy(){
        MediaController.releaseFuture(future);
        io.shutdownNow();
        super.onDestroy();
    }
    private void scan(){
        io.execute(()->{
            List<MediaItem> list=Library.scan(this);
            runOnUiThread(()->{if(!isDestroyed()){ tracks=list; update(); if(prefs.getBoolean("offlineTree",false)) notice("Niektoré priečinky sú nedostupné"); }});
        });
    }
    private void update(){
        MediaItem t=player==null?null:player.getCurrentMediaItem();
        boolean playing=player!=null&&player.isPlaying();
        toggle.setText(playing?"Ⅱ":"▶");
        toggle.setContentDescription(playing?"Pozastaviť":"Prehrať");
        if(t==null){ detail.setText(tracks.size()+" skladieb • vyberte z knižnice"); return; }
        title.setText(t.mediaMetadata.title); detail.setText(t.mediaMetadata.artist+"  ·  "+t.mediaMetadata.albumTitle);
        if(!art.equals(t.mediaId)){
            art=t.mediaId;
            cover.setImageResource(R.drawable.icon);
            io.execute(()->{
                try {
                    android.graphics.Bitmap image=getContentResolver().loadThumbnail(Uri.parse(t.mediaId),new android.util.Size(384,384),null);
                    runOnUiThread(()->{if(art.equals(t.mediaId)) cover.setImageBitmap(image);});
                } catch(Exception ignored){}
            });
        }
    }
    private void browse(String group){
        if(checkSelfPermission(audio)!=android.content.pm.PackageManager.PERMISSION_GRANTED && Folders.selected(this).isEmpty()){ permission(); return; }
        List<MediaItem> list=Library.children(this,tracks,group);
        if(list.isEmpty()){ notice("Žiadne skladby. Skontrolujte súbory a povolenia."); return; }
        String[] names=new String[list.size()];
        for(int i=0;i<names.length;i++){
            MediaMetadata m=list.get(i).mediaMetadata;
            names[i]=m.title+(Boolean.TRUE.equals(m.isPlayable)?" • "+m.artist:"");
        }
        new AlertDialog.Builder(this).setTitle("Knižnica").setItems(names,(d,i)->{
            MediaItem item=list.get(i);
            if(Boolean.TRUE.equals(item.mediaMetadata.isBrowsable)) browse(item.mediaId);
            else play(item,group);
        }).show();
    }
    private void play(MediaItem item,String group){
        if(player==null) return;
        player.setMediaItem(Library.inGroup(item,group)); player.prepare(); player.play();
    }
    private void search(String q,boolean direct){
        List<MediaItem> matches=new ArrayList<>();
        for(MediaItem t:tracks) if(Rules.clean(t.mediaMetadata.title+" "+t.mediaMetadata.artist).contains(Rules.clean(q))) matches.add(t);
        if(matches.isEmpty()){ notice("Nenašli sa skladby"); return; }
        if(direct){ play(matches.get(0),"all"); return; }
        String[] names=new String[matches.size()];
        for(int i=0;i<names.length;i++) names[i]=matches.get(i).mediaMetadata.title+" • "+matches.get(i).mediaMetadata.artist;
        new AlertDialog.Builder(this).setItems(names,(d,i)->play(matches.get(i),"all")).show();
    }
    private void lists(){
        MediaItem t=player==null?null:player.getCurrentMediaItem();
        if(t==null){ notice("Najprv vyberte skladbu"); return; }
        Map<String,String> names=Playlists.names(this);
        String[] keys=names.keySet().toArray(new String[0]);
        boolean[] state=new boolean[keys.length];
        for(int i=0;i<keys.length;i++) state[i]=prefs.getStringSet(keys[i],Collections.emptySet()).contains(t.mediaId);
        new AlertDialog.Builder(this).setTitle(t.mediaMetadata.title).setMultiChoiceItems(names.values().toArray(new String[0]),state,(d,i,on)->{
            Set<String> set=new HashSet<>(prefs.getStringSet(keys[i],Collections.emptySet()));
            if(on) set.add(t.mediaId); else set.remove(t.mediaId);
            prefs.edit().putStringSet(keys[i],set).apply();
        }).setNeutralButton("Nový playlist",(d,i)->createList()).setPositiveButton("Hotovo",null).show();
    }
    private void createList(){
        input("Nový playlist","",value->{
            if(Playlists.create(this,value)){
                if(player!=null && player.getCurrentMediaItem()!=null) lists();
                else notice("Playlist vytvorený");
            } else notice("Použite jedinečný názov do 60 znakov bez dvojbodky");
        });
    }
    private void manageLists(){
        Map<String,String> names=Playlists.names(this);
        names.remove("star");
        names.remove("mix");
        String[] keys=names.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle("Odstrániť playlist")
            .setItems(names.values().toArray(new String[0]),(d,i)->
                new AlertDialog.Builder(this).setTitle("Odstrániť "+names.get(keys[i])+"?")
                    .setMessage("Hudobné súbory zostanú zachované.")
                    .setPositiveButton("Odstrániť",(a,n)->Playlists.remove(this,keys[i]))
                    .setNegativeButton("Zrušiť",null).show())
            .setPositiveButton("Nový playlist",(d,i)->createList()).show();
    }
    private void folders(){
        List<String> trees=new ArrayList<>(Folders.selected(this));
        String[] labels=new String[trees.size()];
        for(int i=0;i<labels.length;i++) labels[i]=android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(trees.get(i)));
        new AlertDialog.Builder(this).setTitle("Priečinky navyše • klepnutím odobrať")
            .setItems(labels,(d,i)->new AlertDialog.Builder(this).setTitle("Odobrať "+labels[i]+"?")
                .setPositiveButton("Odobrať",(a,n)->{
                    String value=trees.remove(i);
                    try {getContentResolver().releasePersistableUriPermission(Uri.parse(value),Intent.FLAG_GRANT_READ_URI_PERMISSION);}
                    catch(SecurityException ignored){}
                    prefs.edit().putStringSet("trees",new HashSet<>(trees)).apply();
                    rescan();
                }).setNegativeButton("Zrušiť",null).show())
            .setPositiveButton("Pridať",(d,i)->{
                try {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                    .putExtra(Intent.EXTRA_LOCAL_ONLY,true),4);}
                catch(ActivityNotFoundException e){notice("Výber priečinka nedostupný");}
            }).setNeutralButton("Obnoviť",(d,i)->rescan()).show();
    }
    private void rescan(){
        io.execute(()->{
            Folders.invalidate();
            runOnUiThread(()->{if(!isDestroyed()) scan();});
        });
    }
    private void mode(){
        if(player==null) return;
        new AlertDialog.Builder(this).setItems(new String[]{"Postupne","Náhodne","Opakovať jednu","Opakovať všetky"},(d,i)->{
            player.setShuffleModeEnabled(i==1);
            player.setRepeatMode(i<2?Player.REPEAT_MODE_OFF:i==2?Player.REPEAT_MODE_ONE:Player.REPEAT_MODE_ALL);
        }).show();
    }
    private void input(String title,String value,java.util.function.Consumer<String> action){
        EditText field=new EditText(this);
        field.setText(value);
        new AlertDialog.Builder(this).setTitle(title).setView(field)
            .setPositiveButton("Uložiť",(d,i)->action.accept(field.getText().toString())).show();
    }
    private void chat(){
        Intent intent=getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt");
        if(intent==null){ Events.record(this,Events.Event.CHAT_MISSING); notice("Nainštalujte oficiálnu aplikáciu ChatGPT"); return; }
        boolean was=player!=null && player.isPlaying();
        if(was) player.pause();
        try { startActivity(intent); Events.record(this,Events.Event.CHAT_OPEN); }
        catch(ActivityNotFoundException|SecurityException e){ if(was) player.play(); notice("ChatGPT sa nedá otvoriť"); }
    }
    private void voice(){
        Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,prefs.getBoolean("cz",false)?"cs-CZ":"sk-SK")
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
        try {startActivityForResult(intent,3);} catch(ActivityNotFoundException e){notice("Rozpoznávanie nie je dostupné");}
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==4 && result==RESULT_OK && data!=null && data.getData()!=null){
            Uri uri=data.getData();
            if(!android.provider.DocumentsContract.isTreeUri(uri)) return;
            try {
                getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Set<String> selected=Folders.selected(this);
                selected.add(uri.toString());
                prefs.edit().putStringSet("trees",selected).apply();
                rescan();
            } catch(SecurityException e){notice("Priečinok neudelil trvalý prístup");}
        }
        if(request==3 && result==RESULT_OK && data!=null){
            List<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(words!=null&&!words.isEmpty()) command(Rules.command(words.get(0)));
        }
    }
    private void command(String cmd){
        if(player==null){ notice("Čakám na prehrávač"); return; }
        switch(cmd){
            case "play":
                if(player.getMediaItemCount()==0){
                    String preferred=prefs.getString("preferred","last");
                    if(!preferred.equals("last")){
                        List<MediaItem> list=Library.children(this,tracks,preferred);
                        if(!list.isEmpty()){ play(list.get(0),preferred); return; }
                    }
                    if(prefs.getString("last","").isEmpty()){ browse("all"); return; }
                }
                if(player.getPlaybackState()==Player.STATE_ENDED) player.seekToDefaultPosition(0);
                player.play(); break;
            case "pause": player.pause(); break;
            case "next": player.seekToNextMediaItem(); break;
            case "previous": player.seekToPreviousMediaItem(); break;
            case "chat": chat(); break;
            case "weather": refresh(); break;
            case "star":
                List<MediaItem> list=Library.children(this,tracks,"star");
                if(!list.isEmpty()) play(list.get(0),"star"); else notice("Obľúbené sú prázdne");
                break;
            case "home":
                String target=prefs.getString("home","");
                if(target.isEmpty()){ notice("Nastavte adresu domova"); break; }
                try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+Uri.encode(target)))); }
                catch(ActivityNotFoundException e){ notice("Navigácia nie je dostupná"); }
                break;
            default: if(cmd.startsWith("find:")) search(cmd.substring(5),true); else notice("Neznámy príkaz");
        }
    }
    private void locate(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},2); return;
        }
        LocationManager manager=getSystemService(LocationManager.class);
        if(Build.VERSION.SDK_INT>=30 && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)){
            weather.setText("Hľadám polohu…");
            manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,null,getMainExecutor(),loc->{
                if(isDestroyed()) return;
                if(loc==null) weather.setText("Poloha nedostupná • vyberte mesto");
                else load(()->Weather.forecast("Moja poloha",loc.getLatitude(),loc.getLongitude()));
            });
        } else notice("Vyberte mesto alebo povoľte sieťovú polohu");
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(grants.length==0 || grants[0]!=0){ notice("Povolenie zamietnuté"); return; }
        if(code==1) scan(); else if(code==2) locate();
    }
    private void refresh(){
        String city=prefs.getString("city","");
        if(!city.isEmpty()) load(()->Weather.city(city));
        else { weatherId++; weather.setText("Počasie • vyberte miesto"); }
    }
    private void load(Callable<String> task){
        int id=++weatherId;
        weather.setText("Načítavam počasie…");
        io.execute(()->{
            String result;
            try {result=task.call();} catch(Exception e){ Events.record(this,Events.Event.WEATHER_FAILED); result="Počasie nedostupné • overte sieť alebo mesto"; }
            String text=result;
            runOnUiThread(()->{if(id==weatherId) weather.setText(text);});
        });
    }
    private void settings(){
        String[] flags={"auto","stop","cz"};
        boolean[] state={prefs.getBoolean("auto",false),prefs.getBoolean("stop",true),prefs.getBoolean("cz",false)};
        new AlertDialog.Builder(this).setTitle("Nastavenia")
            .setMultiChoiceItems(new String[]{"Pokračovať pri návrate projekcie","Pauza po odpojení","Hlasové príkazy v češtine"},state,
                (d,i,on)->prefs.edit().putBoolean(flags[i],on).apply())
            .setNeutralButton("Ďalšie",(d,i)->more()).setPositiveButton("Hotovo",null).show();
    }
    private void more(){
        String[] themes={"Noc","Deň","Systém"};
        new AlertDialog.Builder(this).setItems(new String[]{"Vzhľad","Adresa domova","Export diagnostiky","Prístup k hudbe","Playlist pri prvom ▶","ChatGPT a hlas","Priečinky a USB","Správa playlistov","Preferované vozidlo"},(d,i)->{
            if(i==0) new AlertDialog.Builder(this).setItems(themes,(a,n)->{prefs.edit().putString("theme",themes[n]).apply(); recreate();}).show();
            if(i==1) input("Adresa domova",prefs.getString("home",""),s->prefs.edit().putString("home",s).apply());
            if(i==2) startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
                "Cockpit 0.2.0 • SDK "+Build.VERSION.SDK_INT+" • "+status.getText()+" • skladby "+tracks.size()+" • audio "+(checkSelfPermission(audio)==android.content.pm.PackageManager.PERMISSION_GRANTED)+" • prehrávač "+(player!=null?player.getPlaybackState():-1)+"\n"+Events.history(this)),"Diagnostika"));
            if(i==3) permission();
            if(i==8){
                List<String> routes=new ArrayList<>(Vehicle.outputs(this));
                routes.add(0,"Všetky vozidlá");
                new AlertDialog.Builder(this).setTitle("Obnoviť iba pri prítomnosti výstupu")
                    .setSingleChoiceItems(routes.toArray(new String[0]),routes.indexOf(prefs.getString("vehicle",routes.get(0))),
                        (a,n)->{prefs.edit().putString("vehicle",n==0?"":routes.get(n)).apply(); a.dismiss();}).show();
            }
            if(i==6) folders();
            if(i==7) manageLists();
            if(i==4){
                Map<String,String> choices=new LinkedHashMap<>();
                choices.put("last","Posledná pozícia");
                choices.putAll(Playlists.names(this));
                new AlertDialog.Builder(this).setItems(choices.values().toArray(new String[0]),
                    (a,n)->prefs.edit().putString("preferred",choices.keySet().toArray(new String[0])[n]).apply()).show();
            }
            if(i==5) new AlertDialog.Builder(this).setTitle("ChatGPT")
                .setMessage((getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt")==null?"Aplikácia nenájdená.":"Aplikácia je dostupná.")+
                    " Po otvorení klepnite na ikonu hlasu. Pre návrat sa prepnite do Cockpitu a stlačte ▶. Používajte pri parkovaní.")
                .setPositiveButton("OK",null).show();
        }).show();
    }
}
