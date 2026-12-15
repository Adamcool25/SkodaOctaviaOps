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
    private Button toggle,returnMusic;
    private Timeline timeline;
    private MediaController player;
    private ListenableFuture<MediaController> future;
    private final ExecutorService io=Executors.newFixedThreadPool(2);
    private final Handler timer=new Handler(Looper.getMainLooper());
    private List<MediaItem> tracks=Collections.emptyList();
    private int bg,panel,ink,accent,weatherId;
    private String art="";
    private final ForecastVoice forecastVoice=new ForecastVoice();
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
    @Override protected void attachBaseContext(Context base){
        super.attachBaseContext(Language.context(base));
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
        title=label(left,getString(R.string.music),25);
        detail=label(left,getString(R.string.loading),16);
        timeline=new Timeline(left,accent,()->player);
        LinearLayout controls=row(left);
        button(controls,"⏮",()->command("previous")).setContentDescription(getString(R.string.prev));
        toggle=button(controls,"▶",()->command(wantsPlayback()?"pause":"play"));
        button(controls,"⏭",()->command("next")).setContentDescription(getString(R.string.next));
        button(left,getString(R.string.library),()->browse("root"));
        button(left,getString(R.string.search),()->input(getString(R.string.query),"",q->search(q,false)));
        button(left,getString(R.string.edit),this::lists);
        button(left,getString(R.string.mode),this::mode);
        status=label(right,"Android Auto",15); status.setTextColor(accent);
        Button ai=button(right,getString(R.string.talk),this::chat);
        ai.setBackground(shape(0xff75edac)); ai.setTextColor(0xff09291a);
        returnMusic=button(right,getString(R.string.resume_music),()->command("play"));
        returnMusic.setVisibility(prefs.getBoolean("chatPaused",false)?View.VISIBLE:View.GONE);
        button(right,getString(R.string.voice),this::voice);
        button(right,getString(R.string.fuel),()->startActivity(new Intent(this,FuelActivity.class)));
        weather=label(right,getString(R.string.location_prompt),17);
        button(right,getString(R.string.city),()->input(getString(R.string.city_prompt),prefs.getString("city",""),s->{
            prefs.edit().putString("city",s.trim()).apply(); refresh();
        }));
        button(right,getString(R.string.location),this::locate);
        button(right,getString(R.string.settings),this::settings);
        setContentView(scroll);
        new CarConnection(this).getType().observe(this,t->status.setText(t==CarConnection.CONNECTION_TYPE_PROJECTION?getString(R.string.connected):getString(R.string.offline)));
        future=new MediaController.Builder(this,new SessionToken(this,new ComponentName(this,Music.class))).buildAsync();
        future.addListener(()->{
            try {
                player=future.get();
                player.addListener(new Player.Listener(){
                    public void onEvents(Player p,Player.Events e){ update(); }
                    public void onPlayerError(PlaybackException e){ notice(getString(R.string.play_error)+e.getErrorCodeName()); }
                });
                update();
            } catch(Exception e){ notice(getString(R.string.unavailable)); }
        },androidx.core.content.ContextCompat.getMainExecutor(this));
        if(!prefs.getBoolean("intro",false)) new AlertDialog.Builder(this).setTitle(getString(R.string.welcome))
            .setMessage(getString(R.string.intro))
            .setPositiveButton(getString(R.string.allow),(d,i)->{prefs.edit().putBoolean("intro",true).apply(); permission();})
            .setNegativeButton(getString(R.string.later),null).show();
    }
    private void permission(){ requestPermissions(new String[]{audio},1); }
    @Override public void onStart(){
        super.onStart();
        scan();
        timer.post(new Runnable(){
            public void run(){
                timeline.update(player);
                timer.postDelayed(this,1000);
            }
        });
        timer.post(new Runnable(){ public void run(){ refresh(); timer.postDelayed(this,1800000); }});
    }
    @Override public void onStop(){ weatherId++; forecastVoice.stop(); timer.removeCallbacksAndMessages(null); super.onStop(); }
    @Override public void onDestroy(){
        MediaController.releaseFuture(future);
        io.shutdownNow();
        super.onDestroy();
    }
    private void scan(){
        io.execute(()->{
            List<MediaItem> list=Library.scan(this);
            runOnUiThread(()->{if(!isDestroyed()){ tracks=list; update(); if(prefs.getBoolean("offlineTree",false)) notice(getString(R.string.folders_offline)); }});
        });
    }
    private boolean wantsPlayback(){
        return player!=null && player.getPlayWhenReady() && player.getPlaybackState()!=Player.STATE_ENDED
            && player.getPlayerError()==null;
    }
    private void update(){
        timeline.update(player);
        if(player!=null && player.isPlaying() && returnMusic.getVisibility()==View.VISIBLE){
            prefs.edit().remove("chatPaused").apply();
            returnMusic.setVisibility(View.GONE);
        }
        MediaItem t=player==null?null:player.getCurrentMediaItem();
        boolean playing=wantsPlayback();
        toggle.setText(playing?"Ⅱ":"▶");
        toggle.setContentDescription(playing?getString(R.string.pause):getString(R.string.play));
        if(t==null){ detail.setText(getString(R.string.count,tracks.size())); return; }
        title.setText(t.mediaMetadata.title); detail.setText(getString(R.string.byline,t.mediaMetadata.artist,t.mediaMetadata.albumTitle));
        if(Build.VERSION.SDK_INT>=29 && !art.equals(t.mediaId)){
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
        if(list.isEmpty()){ notice(getString(R.string.empty)); return; }
        String[] names=new String[list.size()];
        for(int i=0;i<names.length;i++){
            MediaMetadata m=list.get(i).mediaMetadata;
            names[i]=m.title+(Boolean.TRUE.equals(m.isPlayable)?" • "+m.artist:"");
        }
        new AlertDialog.Builder(this).setTitle(getString(R.string.catalog)).setItems(names,(d,i)->{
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
        if(matches.isEmpty()){ notice(getString(R.string.no_match)); return; }
        if(direct){ play(matches.get(0),"all"); return; }
        String[] names=new String[matches.size()];
        for(int i=0;i<names.length;i++) names[i]=matches.get(i).mediaMetadata.title+" • "+matches.get(i).mediaMetadata.artist;
        new AlertDialog.Builder(this).setItems(names,(d,i)->play(matches.get(i),"all")).show();
    }
    private void lists(){
        MediaItem t=player==null?null:player.getCurrentMediaItem();
        if(t==null){ notice(getString(R.string.choose)); return; }
        Map<String,String> names=Playlists.names(this);
        String[] keys=names.keySet().toArray(new String[0]);
        boolean[] state=new boolean[keys.length];
        for(int i=0;i<keys.length;i++) state[i]=prefs.getStringSet(keys[i],Collections.emptySet()).contains(t.mediaId);
        new AlertDialog.Builder(this).setTitle(t.mediaMetadata.title).setMultiChoiceItems(names.values().toArray(new String[0]),state,(d,i,on)->{
            List<String> set=PlaylistStore.ids(this,keys[i],tracks);
            if(on) set.add(t.mediaId); else set.remove(t.mediaId);
            PlaylistStore.save(this,keys[i],set);
        }).setNeutralButton(getString(R.string.new_playlist),(d,i)->createList()).setPositiveButton("Hotovo",null).show();
    }
    private void createList(){
        input(getString(R.string.new_playlist),"",value->{
            if(Playlists.create(this,value)){
                if(player!=null && player.getCurrentMediaItem()!=null) lists();
                else notice(getString(R.string.created));
            } else notice(getString(R.string.invalid_name));
        });
    }
    private void manageLists(){
        new AlertDialog.Builder(this).setTitle(R.string.lists).setItems(new String[]{
            getString(R.string.new_playlist),getString(R.string.order),getString(R.string.remove_list),
            getString(R.string.export_lists),getString(R.string.import_lists)},(d,i)->{
                if(i==0) createList();
                if(i==1){
                    Map<String,String> names=Playlists.names(this);
                    new AlertDialog.Builder(this).setItems(names.values().toArray(new String[0]),
                        (a,n)->reorder(names.keySet().toArray(new String[0])[n])).show();
                }
                if(i==2) removeList();
                if(i>=3) new AlertDialog.Builder(this).setMessage(R.string.backup_info)
                    .setPositiveButton("OK",(a,n)->chooseBackup(i==3)).setNegativeButton(R.string.cancel,null).show();
            }).show();
    }

    private void reorder(String key){
        List<String> ids=PlaylistStore.ids(this,key,tracks);
        if(ids.isEmpty()){ notice(getString(R.string.no_match)); return; }
        Map<String,String> titles=new HashMap<>();
        for(MediaItem t:tracks) titles.put(t.mediaId,t.mediaMetadata.title+" · "+t.mediaMetadata.artist);
        String[] labels=new String[ids.size()];
        for(int i=0;i<ids.size();i++) labels[i]=(i+1)+". "+titles.getOrDefault(ids.get(i),getString(R.string.offline_track));
        new AlertDialog.Builder(this).setTitle(R.string.order).setItems(labels,(d,from)->
            new AlertDialog.Builder(this).setTitle(R.string.move_to).setItems(labels,(a,to)->{
                ids.add(to,ids.remove(from));
                PlaylistStore.save(this,key,ids);
                reorder(key);
            }).show()).show();
    }

    private void chooseBackup(boolean write){
        Intent intent=new Intent(write?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType(write?"application/octet-stream":"*/*")
            .putExtra(Intent.EXTRA_LOCAL_ONLY,true);
        if(write) intent.putExtra(Intent.EXTRA_TITLE,"Cockpit.playlists");
        try {startActivityForResult(intent,write?5:6);}
        catch(ActivityNotFoundException e){notice(getString(R.string.picker));}
    }

    private void transfer(Uri uri,boolean write){
        if(!"content".equals(uri.getScheme())){notice(getString(R.string.backup_error));return;}
        List<MediaItem> library=tracks;
        io.execute(()->{
            try {
                if(write){
                    byte[] data=PlaylistStore.backup(this,library);
                    try(java.io.OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        out.write(data);
                    }
                    runOnUiThread(()->notice(getString(R.string.export_ok)));
                } else {
                    Map<String,List<String>> lists;
                    try(java.io.InputStream in=getContentResolver().openInputStream(uri)){
                        lists=PlaylistStore.decode(in);
                    }
                    runOnUiThread(()->{
                        if(isFinishing() || isDestroyed()) return;
                        new AlertDialog.Builder(this).setMessage(R.string.merge_info)
                            .setPositiveButton(R.string.import_lists,(d,i)->{
                                PlaylistStore.merge(this,tracks,lists);
                                notice(getString(R.string.import_ok));
                            }).setNegativeButton(R.string.cancel,null).show();
                    });
                }
            } catch(java.io.IOException|RuntimeException e){
                runOnUiThread(()->notice(getString(R.string.backup_error)));
            }
        });
    }

    private void removeList(){
        Map<String,String> names=Playlists.names(this);
        names.remove("star");
        names.remove("mix");
        String[] keys=names.keySet().toArray(new String[0]);
        new AlertDialog.Builder(this).setTitle(getString(R.string.remove_list))
            .setItems(names.values().toArray(new String[0]),(d,i)->
                new AlertDialog.Builder(this).setTitle(getString(R.string.remove_prompt)+names.get(keys[i])+"?")
                    .setMessage(getString(R.string.preserve))
                    .setPositiveButton(getString(R.string.remove),(a,n)->Playlists.remove(this,keys[i]))
                    .setNegativeButton(getString(R.string.cancel),null).show())
            .setPositiveButton(getString(R.string.new_playlist),(d,i)->createList()).show();
    }
    private void folders(){
        List<String> trees=new ArrayList<>(Folders.selected(this));
        String[] labels=new String[trees.size()];
        for(int i=0;i<labels.length;i++) labels[i]=android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(trees.get(i)));
        new AlertDialog.Builder(this).setTitle(getString(R.string.folders))
            .setItems(labels,(d,i)->new AlertDialog.Builder(this).setTitle(getString(R.string.detach_prompt)+labels[i]+"?")
                .setPositiveButton(getString(R.string.detach),(a,n)->{
                    String value=trees.remove(i);
                    try {getContentResolver().releasePersistableUriPermission(Uri.parse(value),Intent.FLAG_GRANT_READ_URI_PERMISSION);}
                    catch(SecurityException ignored){}
                    prefs.edit().putStringSet("trees",new HashSet<>(trees)).apply();
                    rescan();
                }).setNegativeButton(getString(R.string.cancel),null).show())
            .setPositiveButton(getString(R.string.add),(d,i)->{
                try {startActivityForResult(new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE)
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
                    .putExtra(Intent.EXTRA_LOCAL_ONLY,true),4);}
                catch(ActivityNotFoundException e){notice(getString(R.string.picker));}
            }).setNeutralButton(getString(R.string.reload),(d,i)->rescan()).show();
    }
    private void rescan(){
        io.execute(()->{
            Folders.invalidate();
            runOnUiThread(()->{if(!isDestroyed()) scan();});
        });
    }
    private void mode(){
        if(player==null) return;
        new AlertDialog.Builder(this).setItems(new String[]{getString(R.string.ordered),getString(R.string.random),getString(R.string.repeat_one),getString(R.string.repeat_all)},(d,i)->{
            player.setShuffleModeEnabled(i==1);
            player.setRepeatMode(i<2?Player.REPEAT_MODE_OFF:i==2?Player.REPEAT_MODE_ONE:Player.REPEAT_MODE_ALL);
        }).show();
    }
    private void input(String title,String value,java.util.function.Consumer<String> action){
        EditText field=new EditText(this);
        field.setText(value);
        new AlertDialog.Builder(this).setTitle(title).setView(field)
            .setPositiveButton(getString(R.string.save),(d,i)->action.accept(field.getText().toString())).show();
    }
    private void chat(){
        Intent intent=getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt");
        if(intent==null){ Events.record(this,Events.Event.CHAT_MISSING); notice(getString(R.string.install)); return; }
        boolean was=wantsPlayback();
        if(was) player.pause();
        try {
            startActivity(intent);
            Events.record(this,Events.Event.CHAT_OPEN);
            if(was){
                prefs.edit().putBoolean("chatPaused",true).apply();
                returnMusic.setVisibility(View.VISIBLE);
            }
        }
        catch(ActivityNotFoundException|SecurityException e){ if(was) player.play(); notice(getString(R.string.open_failed)); }
    }
    private void voice(){
        Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,prefs.getBoolean("cz",false)?"cs-CZ":"sk-SK")
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
        try {startActivityForResult(intent,3);} catch(ActivityNotFoundException e){notice(getString(R.string.recognition));}
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if((request==5 || request==6) && result==RESULT_OK && data!=null && data.getData()!=null){
            transfer(data.getData(),request==5);
            return;
        }
        if(request==4 && result==RESULT_OK && data!=null && data.getData()!=null){
            Uri uri=data.getData();
            if(!android.provider.DocumentsContract.isTreeUri(uri)) return;
            try {
                getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                Set<String> selected=Folders.selected(this);
                selected.add(uri.toString());
                prefs.edit().putStringSet("trees",selected).apply();
                rescan();
            } catch(SecurityException e){notice(getString(R.string.grant));}
        }
        if(request==3 && result==RESULT_OK && data!=null){
            List<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(words!=null&&!words.isEmpty()) command(Rules.command(words.get(0)));
        }
    }
    private void command(String cmd){
        if(cmd.equals("fuel") || cmd.equals("prices")){
            startActivity(new Intent(this,FuelActivity.class).putExtra("nearest",cmd.equals("fuel")).putExtra("prices",cmd.equals("prices")));
            return;
        }
        if(cmd.equals("chat")){chat();return;}
        if(player==null){ notice(getString(R.string.waiting)); return; }
        switch(cmd){
            case "play":
                if(player.getMediaItemCount()==0){
                    String preferred=prefs.getString("preferred","last");
                    if(!preferred.equals("last")){
                        List<MediaItem> list=Library.children(this,tracks,preferred);
                        if(!list.isEmpty()){ play(list.get(0),preferred); return; }
                    }
                    if(prefs.getString("last","").isEmpty()){
                        if(tracks.isEmpty()) browse("all"); else play(tracks.get(0),"all");
                        return;
                    }
                }
                if(player.getPlaybackState()==Player.STATE_ENDED) player.seekToDefaultPosition(0);
                player.play(); break;
            case "pause": player.pause(); break;
            case "next": player.seekToNextMediaItem(); break;
            case "previous": player.seekToPreviousMediaItem(); break;

            case "weather":
                String city=prefs.getString("city","");
                if(city.isEmpty()) notice(getString(R.string.location_prompt));
                else load(()->Weather.city(city,isCzech()),prefs.getBoolean("readWeather",false));
                break;
            case "star":
                List<MediaItem> list=Library.children(this,tracks,"star");
                if(!list.isEmpty()) play(list.get(0),"star"); else notice(getString(R.string.no_favs));
                break;
            case "home":
                String target=prefs.getString("home","");
                if(target.isEmpty()){ notice(getString(R.string.home_prompt)); break; }
                try{ startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+Uri.encode(target)))); }
                catch(ActivityNotFoundException e){ notice(getString(R.string.nav)); }
                break;
            default: if(cmd.startsWith("find:")) search(cmd.substring(5),true); else notice(getString(R.string.unknown));
        }
    }
    private void locate(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},2); return;
        }
        LocationManager manager=getSystemService(LocationManager.class);
        if(Build.VERSION.SDK_INT>=30 && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)){
            weather.setText(getString(R.string.locating));
            manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,null,getMainExecutor(),loc->{
                if(isDestroyed()) return;
                if(loc==null) weather.setText(getString(R.string.no_location));
                else load(()->Weather.forecast(getString(R.string.location),loc.getLatitude(),loc.getLongitude(),isCzech()),false);
            });
        } else notice(getString(R.string.choose_city));
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(grants.length==0 || grants[0]!=0){ notice(getString(R.string.denied)); return; }
        if(code==1) scan(); else if(code==2) locate();
    }
    private void refresh(){
        String city=prefs.getString("city","");
        if(!city.isEmpty()) load(()->Weather.city(city,isCzech()),false);
        else { weatherId++; weather.setText(getString(R.string.location_prompt)); }
    }
    private boolean isCzech(){
        return getResources().getConfiguration().getLocales().get(0).getLanguage().equals("cs");
    }
    private void load(Callable<String> task,boolean speak){
        int id=++weatherId;
        weather.setText(getString(R.string.fetch));
        io.execute(()->{
            String result;
            try {result=task.call();} catch(Exception e){ Events.record(this,Events.Event.WEATHER_FAILED); result=getString(R.string.weather_error); }
            String text=result;
            runOnUiThread(()->{if(id==weatherId && !isDestroyed()){
                weather.setText(text);
                if(speak) forecastVoice.read(this,text);
            }});
        });
    }
    private void settings(){
        String[] flags={"auto","stop","cz","readWeather"};
        boolean[] state={prefs.getBoolean("auto",false),prefs.getBoolean("stop",true),prefs.getBoolean("cz",false),prefs.getBoolean("readWeather",false)};
        new AlertDialog.Builder(this).setTitle(getString(R.string.settings))
            .setMultiChoiceItems(new String[]{getString(R.string.resume),getString(R.string.stop),getString(R.string.voice_cs),getString(R.string.read_weather)},state,
                (d,i,on)->{
                    var change=prefs.edit().putBoolean(flags[i],on);
                    if(!on && (i==0 || i==1)) change.remove("pending");
                    change.apply();
                })
            .setNeutralButton(getString(R.string.more),(d,i)->more()).setPositiveButton("Hotovo",null).show();
    }
    private void more(){
        String[] themes={"Noc","Deň","Systém"};
        new AlertDialog.Builder(this).setItems(new String[]{getString(R.string.appearance),"Adresa domova","Export diagnostiky",getString(R.string.permission),getString(R.string.preferred),"ChatGPT a hlas",getString(R.string.storage),getString(R.string.lists),getString(R.string.vehicle),getString(R.string.language)},(d,i)->{
            if(i==0) new AlertDialog.Builder(this).setItems(new String[]{"Noc",getString(R.string.day),"Systém"},(a,n)->{prefs.edit().putString("theme",themes[n]).apply(); recreate();}).show();
            if(i==1) input("Adresa domova",prefs.getString("home",""),s->prefs.edit().putString("home",s).apply());
            if(i==2) startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
                "Cockpit "+BuildConfig.VERSION_NAME+" • SDK "+Build.VERSION.SDK_INT+" • "+status.getText()+" • skladby "+tracks.size()+" • audio "+(checkSelfPermission(audio)==android.content.pm.PackageManager.PERMISSION_GRANTED)+" • prehrávač "+(player!=null?player.getPlaybackState():-1)+"\n"+Events.history(this)),"Diagnostika"));
            if(i==3) permission();
            if(i==9) new AlertDialog.Builder(this).setItems(new String[]{"Slovenčina","Čeština","Systém"},
                (a,n)->{prefs.edit().putString("language",new String[]{"sk","cs","system"}[n]).apply(); recreate();}).show();
            if(i==8){
                List<String> routes=new ArrayList<>(Vehicle.outputs(this));
                routes.add(0,getString(R.string.any_car));
                new AlertDialog.Builder(this).setTitle(getString(R.string.output))
                    .setSingleChoiceItems(routes.toArray(new String[0]),routes.indexOf(prefs.getString("vehicle",routes.get(0))),
                        (a,n)->{prefs.edit().putString("vehicle",n==0?"":routes.get(n)).apply(); a.dismiss();}).show();
            }
            if(i==6) folders();
            if(i==7) manageLists();
            if(i==4){
                Map<String,String> choices=new LinkedHashMap<>();
                choices.put("last",getString(R.string.last));
                choices.putAll(Playlists.names(this));
                new AlertDialog.Builder(this).setItems(choices.values().toArray(new String[0]),
                    (a,n)->prefs.edit().putString("preferred",choices.keySet().toArray(new String[0])[n]).apply()).show();
            }
            if(i==5) new AlertDialog.Builder(this).setTitle("ChatGPT")
                .setMessage((getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt")==null?getString(R.string.missing):getString(R.string.available))+
                    getString(R.string.instructions))
                .setPositiveButton("OK",null).show();
        }).show();
    }
}
