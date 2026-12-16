package sk.cockpit;

import android.app.*;
import android.content.*;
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
    private CockpitPanel ui;
    private AlertDialog popup;
    private Player player;
    private MediaController controller;
    private final Player.Listener listener=new Player.Listener(){
        @Override public void onMediaItemTransition(MediaItem item,int reason){update();}
        @Override public void onEvents(Player p,Player.Events e){update();}
        @Override public void onPlayerError(PlaybackException e){notice(getString(R.string.play_error)+e.getErrorCodeName());}
    };
    private void bindPlayer(Player current){
        if(player!=null)player.removeListener(listener);
        player=current;
        if(current!=null)current.addListener(listener);
        update();
    }
    private ListenableFuture<MediaController> future;
    private final ExecutorService io=Executors.newFixedThreadPool(2);
    private final Handler timer=new Handler(Looper.getMainLooper());
    private List<MediaItem> tracks=Collections.emptyList();
    private int weatherId;
    private String art="";
    private final ForecastVoice forecastVoice=new ForecastVoice();
    private final String audio=Build.VERSION.SDK_INT>=33?"android.permission.READ_MEDIA_AUDIO":"android.permission.READ_EXTERNAL_STORAGE";
    void notice(String t){ Toast.makeText(this,t,Toast.LENGTH_LONG).show(); }
    AlertDialog.Builder dialog(){
        return new AlertDialog.Builder(this){
            @Override public AlertDialog show(){
                AlertDialog result=create();
                if(!ui.quiet() && !isFinishing() && !isDestroyed()){
                    popup=result;
                    result.show();
                }
                return result;
            }
        };
    }
    private Parking parking;
    private Journeys journeys;
    private VoiceCommands commands;
    private Departure departure;
    void brief(){departure.show();}
    boolean inDrive(){return ui.quiet()||isFinishing()||isDestroyed();}
    void tripMusic(String key){
        if(inDrive())return;
        List<MediaItem> list=Library.children(this,tracks,key);
        if(list.isEmpty())notice(getString(R.string.empty));
        else play(list.get(0),key);
    }
    private void action(String event){
        if(ui.quiet() && !java.util.Arrays.asList("drive","toggle","previous","next").contains(event))return;
        switch(event){
            case "drive" -> {ui.changeMode(); if(ui.quiet()){commands.cancel();departure.cancel();} update();}
            case "toggle" -> command(wantsPlayback()?"pause":"play");
            case "journeys" -> journeys.show();
            case "settings" -> settings();
            case "heart" -> toggleFavorite();
            case "lists" -> {if(player==null || player.getCurrentMediaItem()==null) manageLists(); else lists();}
            case "library" -> browse("root");
            case "search" -> input(getString(R.string.query),"",q->search(q,false));
            case "mode" -> mode();
            case "voice" -> voice();
            case "city" -> input(getString(R.string.city_prompt),prefs.getString("city",""),s->{
                prefs.edit().putString("city",s.trim()).apply(); refresh();
            });
            case "location" -> locate();
            case "fuel" -> startActivity(new Intent(this,FuelActivity.class));
            case "queue" -> queue();
            case "back15" -> {
                if(player!=null&&player.isCurrentMediaItemSeekable())
                    player.seekTo(Bookmarks.back(player.getCurrentPosition()));
            }
            case "home" -> {
                if(prefs.getString("home","").isEmpty())
                    input("Adresa domova","",s->prefs.edit().putString("home",s.trim()).apply());
                else command("home");
            }
            default -> command(event);
        }
    }

    private void toggleFavorite(){
        if(player==null || player.getCurrentMediaItem()==null || ui.quiet())return;
        String id=player.getCurrentMediaItem().mediaId;
        List<String> ids=PlaylistStore.ids(this,"star",tracks);
        if(!ids.remove(id))ids.add(id);
        PlaylistStore.save(this,"star",ids);
        update();
    }

    private void queue(){
        if(player==null || ui.quiet())return;
        int count=player.getMediaItemCount();
        String[] names=new String[count],ids=new String[count];
        for(int i=0;i<count;i++){
            MediaItem item=player.getMediaItemAt(i);
            names[i]=item.mediaMetadata.title+" · "+item.mediaMetadata.artist;
            ids[i]=item.mediaId;
        }
        MediaItem current=player.getCurrentMediaItem();
        if(current==null)return;
        Bookmarks books=new Bookmarks(this);
        dialog().setTitle(R.string.queue_title)
            .setNegativeButton(books.has(current.mediaId)?tr("Zrušiť záložku","Zrušit záložku"):tr("Audiokniha","Audiokniha"),(d,n)->{
                if(inDrive()||player==null||!current.equals(player.getCurrentMediaItem()))return;
                if(books.has(current.mediaId))books.remove(current.mediaId);
                else books.mark(current.mediaId,player.getCurrentPosition());
                update();
            })
            .setNeutralButton(tr("Poradie","Pořadí"),(d,n)->editQueue(names,ids))
            .setPositiveButton(R.string.new_playlist,(d,n)->{
                if(count==0){notice(getString(R.string.empty));return;}
                input(getString(R.string.new_playlist),"",name->{
                    if(inDrive()||!sameQueue(ids))return;
                    if(!Playlists.create(this,name)){notice(getString(R.string.invalid_name));return;}
                    PlaylistStore.save(this,"list/"+name.trim(),Arrays.asList(ids));
                    notice(getString(R.string.created));
                });
            })
            .setSingleChoiceItems(names,player.getCurrentMediaItemIndex(),(d,i)->{
                if(!ui.quiet() && i<player.getMediaItemCount() && ids[i].equals(player.getMediaItemAt(i).mediaId)){
                    if(books.has(ids[i]))player.seekTo(i,books.start(ids[i],0));
                    else player.seekToDefaultPosition(i);
                    player.play();
                }
                d.dismiss();
            }).show();
    }

    private boolean sameQueue(String[] ids){
        if(player==null||player.getMediaItemCount()!=ids.length)return false;
        for(int i=0;i<ids.length;i++)if(!ids[i].equals(player.getMediaItemAt(i).mediaId))return false;
        return true;
    }
    private void editQueue(String[] names,String[] ids){
        if(inDrive()||!sameQueue(ids))return;
        if(player.getShuffleModeEnabled()){
            notice(tr("Najprv vypnite náhodné prehrávanie","Nejprve vypni náhodné přehrávání"));return;
        }
        int start=player.getCurrentMediaItemIndex()+1;
        if(start<1||start+1>=ids.length){
            notice(tr("Potrebujete dve ďalšie skladby","Potřebuješ dvě další skladby"));return;
        }
        String[] upcoming=Arrays.copyOfRange(names,start,names.length);
        dialog().setTitle(tr("Presunúť skladbu","Přesunout skladbu")).setItems(upcoming,(d,i)->{
            String[] positions=new String[upcoming.length];
            for(int j=0;j<positions.length;j++)positions[j]=(j+1)+". "+upcoming[j];
            dialog().setTitle(tr("Na pozíciu","Na pozici")).setItems(positions,(a,j)->{
                if(inDrive()||!sameQueue(ids)||player.getShuffleModeEnabled()||player.getCurrentMediaItemIndex()+1!=start){
                    notice(tr("Front sa zmenil","Fronta se změnila"));return;
                }
                if(i!=j){
                    player.moveMediaItem(start+i,start+j);
                    List<String> order=new ArrayList<>();
                    for(int k=0;k<ids.length;k++)order.add(player.getMediaItemAt(k).mediaId);
                    PlaylistStore.saveQueue(this,order);
                }
                queue();
            }).show();
        }).show();
    }

    @Override protected void attachBaseContext(Context base){
        super.attachBaseContext(Language.context(base));
    }
    private DriverSettings drivers;
    private boolean night;
    private CockpitPanel panel(boolean dark){
        night=dark;
        String theme=prefs.getString("theme","Noc");
        boolean light=!dark && (theme.equals("Deň") || (theme.equals("Systém") &&
            (getResources().getConfiguration().uiMode&48)==16));
        return new CockpitPanel(this,light,()->player,this::action,dark);
    }
    private void applyProfile(){
        if(player!=null){
            player.setShuffleModeEnabled(prefs.getBoolean("shuffle",false));
            player.setRepeatMode(prefs.getInt("repeat",Player.REPEAT_MODE_OFF));
        }
        recreate();
    }
    private final Runnable nightCheck=new Runnable(){
        @Override public void run(){
            boolean dark=NightSchedule.now(prefs);
            if(dark!=night){
                CockpitPanel previous=ui;
                ui=panel(dark);
                ui.restoreDisplay(previous);
                art="";
                setContentView(ui.root);
                update();
            }
            if(prefs.getBoolean("nightEnabled",false))
                timer.postDelayed(this,60000-System.currentTimeMillis()%60000);
        }
    };
    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        prefs=Library.prefs(this);
        ui=panel(NightSchedule.now(prefs));
        drivers=new DriverSettings(this,this::applyProfile);
        commands=new VoiceCommands(this,this::command);
        departure=new Departure(this,io,forecastVoice);
        parking=new Parking(this);
        journeys=new Journeys(this,parking,io);
        setContentView(ui.root);
        new CarConnection(this).getType().observe(this,t->{
            ui.connection(t==CarConnection.CONNECTION_TYPE_PROJECTION);
            if(ui.quiet()){parking.cancel();journeys.cancel();commands.cancel();departure.cancel();}
            if(ui.quiet() && popup!=null) popup.dismiss();
            update();
        });
        Music.activePlayer().observe(this,this::bindPlayer);
        future=new MediaController.Builder(this,new SessionToken(this,new ComponentName(this,Music.class))).buildAsync();
        future.addListener(()->{
            if(isDestroyed())return;
            try {controller=future.get();}
            catch(Exception e){notice(getString(R.string.unavailable));}
        },androidx.core.content.ContextCompat.getMainExecutor(this));
        if(!prefs.getBoolean("intro",false)) dialog().setTitle(getString(R.string.welcome))
            .setMessage(getString(R.string.intro))
            .setPositiveButton(getString(R.string.allow),(d,i)->{prefs.edit().putBoolean("intro",true).apply(); permission();})
            .setNegativeButton(getString(R.string.later),null).show();
    }
    private void permission(){ requestPermissions(new String[]{audio},1); }
    @Override public void onStart(){
        super.onStart();
        nightCheck.run();
        bindPlayer(Music.activePlayer().getValue());
        scan();
        if(!ui.quiet() && Math.abs(System.currentTimeMillis()-prefs.getLong("updateTime",0))>=86400000L)
            checkUpdate(false);

        timer.post(new Runnable(){ public void run(){ refresh(); timer.postDelayed(this,1800000); }});
    }
    @Override public void onStop(){
        parking.cancel();journeys.cancel();commands.cancel();departure.cancel();
        if(updateProgress!=null)updateProgress.dismiss();
        if(player!=null)player.removeListener(listener);
        player=null;
        weatherId++; forecastVoice.stop(); timer.removeCallbacksAndMessages(null); super.onStop(); }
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
    private final Runnable timelineTick=new Runnable(){
        @Override public void run(){
            if(!ui.quiet() && player!=null && player.isPlaying()){
                ui.timeline.update(player);
                timer.postDelayed(this,1000);
            }
        }
    };
    private void update(){
        timer.removeCallbacks(timelineTick);
        if(!ui.quiet()){
            ui.timeline.update(player);
            if(player!=null && player.isPlaying()) timer.postDelayed(timelineTick,1000);
        }
        if(player!=null && player.isPlaying() && ui.returnMusic.getVisibility()==View.VISIBLE){
            prefs.edit().remove("chatPaused").apply();
            ui.returnMusic.setVisibility(View.GONE);
        }
        MediaItem t=player==null?null:player.getCurrentMediaItem();
        boolean playing=wantsPlayback();
        ui.playIcon(playing);
        ui.heart.setVisibility(t!=null && !ui.quiet()?View.VISIBLE:View.GONE);
        ui.cover.setVisibility(View.GONE);
        ui.nextUp.setVisibility(View.GONE);
        ui.back15.setVisibility(t!=null&&!ui.quiet()&&new Bookmarks(this).has(t.mediaId)?View.VISIBLE:View.GONE);
        if(t==null){
            art="";
            ui.cover.setImageDrawable(null);
            ui.caption.setText(R.string.audio_caption);
            ui.title.setText(R.string.music);
            ui.detail.setText(tracks.isEmpty()?getString(R.string.no_music_short):getString(R.string.count,tracks.size()));
            return;
        }
        ui.favorite(prefs.getStringSet("star",Collections.emptySet()).contains(t.mediaId));
        int state=player.getPlayerError()!=null?R.string.unavailable:player.getPlaybackState()==Player.STATE_BUFFERING?
            R.string.buffer:player.isPlaying()?R.string.now_playing:R.string.paused;
        String badge=getString(state);
        if(!ui.quiet()) badge+="   /   "+(player.getCurrentMediaItemIndex()+1)+" · "+player.getMediaItemCount();
        ui.caption.setText(badge);
        ui.title.setText(t.mediaMetadata.title);
        ui.detail.setText(getString(R.string.byline,t.mediaMetadata.artist,t.mediaMetadata.albumTitle));
        if(!ui.quiet()){
            int next=player.getNextMediaItemIndex();
            ui.nextUp.setText(next>=0?getString(R.string.next_up,player.getMediaItemAt(next).mediaMetadata.title):getString(R.string.queue_title));
            ui.nextUp.setContentDescription(next>=0?getString(R.string.queue_title)+" · "+ui.nextUp.getText():ui.nextUp.getText());
            ui.nextUp.setVisibility(View.VISIBLE);
        }
        if(!art.equals(t.mediaId)){
            art=t.mediaId;
            ui.cover.setImageDrawable(null);
            if(Build.VERSION.SDK_INT>=29 && !isDestroyed())io.execute(()->{
                try {
                    android.graphics.Bitmap image=getContentResolver().loadThumbnail(Uri.parse(t.mediaId),new android.util.Size(384,384),null);
                    runOnUiThread(()->{
                        if(!isDestroyed() && art.equals(t.mediaId)){
                            ui.cover.setImageBitmap(image);
                            if(!ui.quiet()) ui.cover.setVisibility(View.VISIBLE);
                        }
                    });
                } catch(Exception ignored){}
            });
        } else if(!ui.quiet() && ui.cover.getDrawable()!=null) ui.cover.setVisibility(View.VISIBLE);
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
        dialog().setTitle(getString(R.string.catalog)).setItems(names,(d,i)->{
            MediaItem item=list.get(i);
            if(Boolean.TRUE.equals(item.mediaMetadata.isBrowsable)) browse(item.mediaId);
            else play(item,group);
        }).show();
    }
    private void play(MediaItem item,String group){
        if(controller==null){notice(getString(R.string.waiting));return;}
        controller.setMediaItem(Library.inGroup(item,group)); controller.prepare(); controller.play();
    }
    private void search(String q,boolean direct){
        List<MediaItem> matches=new ArrayList<>();
        for(MediaItem t:tracks) if(Rules.clean(t.mediaMetadata.title+" "+t.mediaMetadata.artist).contains(Rules.clean(q))) matches.add(t);
        if(matches.isEmpty()){ notice(getString(R.string.no_match)); return; }
        if(direct){ play(matches.get(0),"all"); return; }
        String[] names=new String[matches.size()];
        for(int i=0;i<names.length;i++) names[i]=matches.get(i).mediaMetadata.title+" • "+matches.get(i).mediaMetadata.artist;
        dialog().setItems(names,(d,i)->play(matches.get(i),"all")).show();
    }
    private void lists(){
        MediaItem t=player==null?null:player.getCurrentMediaItem();
        if(t==null){ notice(getString(R.string.choose)); return; }
        Map<String,String> names=Playlists.names(this);
        String[] keys=names.keySet().toArray(new String[0]);
        boolean[] state=new boolean[keys.length];
        for(int i=0;i<keys.length;i++) state[i]=prefs.getStringSet(keys[i],Collections.emptySet()).contains(t.mediaId);
        dialog().setTitle(t.mediaMetadata.title).setMultiChoiceItems(names.values().toArray(new String[0]),state,(d,i,on)->{
            List<String> set=PlaylistStore.ids(this,keys[i],tracks);
            if(on) set.add(t.mediaId); else set.remove(t.mediaId);
            PlaylistStore.save(this,keys[i],set);
            update();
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
        dialog().setTitle(R.string.lists).setItems(new String[]{
            getString(R.string.new_playlist),getString(R.string.order),getString(R.string.remove_list),
            getString(R.string.export_lists),getString(R.string.import_lists)},(d,i)->{
                if(i==0) createList();
                if(i==1){
                    Map<String,String> names=Playlists.names(this);
                    dialog().setItems(names.values().toArray(new String[0]),
                        (a,n)->reorder(names.keySet().toArray(new String[0])[n])).show();
                }
                if(i==2) removeList();
                if(i>=3) dialog().setMessage(R.string.backup_info)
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
        dialog().setTitle(R.string.order).setItems(labels,(d,from)->
            dialog().setTitle(R.string.move_to).setItems(labels,(a,to)->{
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
                        dialog().setMessage(R.string.merge_info)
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
        dialog().setTitle(getString(R.string.remove_list))
            .setItems(names.values().toArray(new String[0]),(d,i)->
                dialog().setTitle(getString(R.string.remove_prompt)+names.get(keys[i])+"?")
                    .setMessage(getString(R.string.preserve))
                    .setPositiveButton(getString(R.string.remove),(a,n)->Playlists.remove(this,keys[i]))
                    .setNegativeButton(getString(R.string.cancel),null).show())
            .setPositiveButton(getString(R.string.new_playlist),(d,i)->createList()).show();
    }
    private void folders(){
        List<String> trees=new ArrayList<>(Folders.selected(this));
        String[] labels=new String[trees.size()];
        for(int i=0;i<labels.length;i++) labels[i]=android.provider.DocumentsContract.getTreeDocumentId(Uri.parse(trees.get(i)));
        dialog().setTitle(getString(R.string.folders))
            .setItems(labels,(d,i)->dialog().setTitle(getString(R.string.detach_prompt)+labels[i]+"?")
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
        dialog().setItems(new String[]{getString(R.string.ordered),getString(R.string.random),getString(R.string.repeat_one),getString(R.string.repeat_all)},(d,i)->{
            player.setShuffleModeEnabled(i==1);
            player.setRepeatMode(i<2?Player.REPEAT_MODE_OFF:i==2?Player.REPEAT_MODE_ONE:Player.REPEAT_MODE_ALL);
        }).show();
    }
    private void input(String title,String value,java.util.function.Consumer<String> action){
        EditText field=new EditText(this);
        field.setText(value);
        dialog().setTitle(title).setView(field)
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
            if(was || prefs.getBoolean("pending",false)){
                prefs.edit().remove("pending").putBoolean("chatPaused",true).apply();
                ui.returnMusic.setVisibility(View.VISIBLE);
            }
        }
        catch(ActivityNotFoundException|SecurityException e){ if(was) player.play(); notice(getString(R.string.open_failed)); }
    }
    private void voice(){
        Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE,prefs.getBoolean("cz",false)?"cs-CZ":"sk-SK")
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true);
        forecastVoice.stop();
        if(prefs.getBoolean("localVoice",false)){commands.listen(intent);return;}
        try {startActivityForResult(intent,3);} catch(ActivityNotFoundException e){notice(getString(R.string.recognition));}
    }
    @Override public void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if((request==20||request==21)&&result==RESULT_OK&&data!=null&&data.getData()!=null){
            transferSettings(data.getData(),request==20);
            return;
        }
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
            if(!ui.quiet() && words!=null&&!words.isEmpty()) commands.heard(words.get(0));
        }
    }
    private void command(String cmd){
        if(cmd.equals("fuel") || cmd.equals("prices")){
            startActivity(new Intent(this,FuelActivity.class).putExtra("nearest",cmd.equals("fuel")).putExtra("prices",cmd.equals("prices")));
            return;
        }
        if(cmd.equals("brief")){brief();return;}
        if(cmd.equals("chat")){chat();return;}
        if(player==null){ notice(getString(R.string.waiting)); return; }
        switch(cmd){
            case "play":
                if(player.getMediaItemCount()==0){
                    String preferred=prefs.getBoolean("chatPaused",false)?"last":prefs.getString("preferred","last");
                    if(!preferred.equals("last")){
                        List<MediaItem> list=Library.children(this,tracks,preferred);
                        if(!list.isEmpty()){ play(list.get(0),preferred); return; }
                    }
                    if(prefs.getString("last","").isEmpty()){
                        if(!tracks.isEmpty()) play(tracks.get(0),"all");
                        else if(!ui.quiet()) browse("all");
                        return;
                    }
                    // An empty session uses Media3 playback resumption to restore the saved queue.
                    if(controller!=null)controller.play(); else notice(getString(R.string.waiting));
                    return;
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
                Navigation.open(this,target,false);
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
            int request=++weatherId;
            ui.showWeather(getString(R.string.locating));
            manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,null,getMainExecutor(),loc->{
                if(isDestroyed() || request!=weatherId) return;
                if(loc==null) ui.showWeather(getString(R.string.no_location));
                else load(()->Weather.forecast(getString(R.string.location),Math.round(loc.getLatitude()*100)/100.0,Math.round(loc.getLongitude()*100)/100.0,isCzech()),false);
            });
        } else notice(getString(R.string.choose_city));
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(grants.length==0 || grants[0]!=0){ notice(getString(R.string.denied)); return; }
        if(code==1) scan(); else if(code==2) locate(); else if(code==10) parking.locate();
        else if(code==11 && !inDrive() && prefs.getBoolean("localVoice",false))voice();
    }
    private void refresh(){
        String city=prefs.getString("city","");
        if(!city.isEmpty()) load(()->Weather.city(city,isCzech()),false);
        else { weatherId++; ui.showWeather(getString(R.string.location_prompt)); }
    }
    boolean isCzech(){
        return getResources().getConfiguration().getLocales().get(0).getLanguage().equals("cs");
    }
    private void load(Callable<String> task,boolean speak){
        int id=++weatherId;
        if(!ui.quiet()) ui.showWeather(getString(R.string.fetch));
        io.execute(()->{
            String result;
            try {result=task.call();} catch(Exception e){ Events.record(this,Events.Event.WEATHER_FAILED); result=getString(R.string.weather_error); }
            String text=result;
            runOnUiThread(()->{if(id==weatherId && !isDestroyed()){
                ui.showWeather(text);
                if(speak && !ui.quiet()) forecastVoice.read(this,text);
            }});
        });
    }
    private AlertDialog updateProgress;
    private boolean czech(){return getResources().getConfiguration().getLocales().get(0).getLanguage().equals("cs");}
    String tr(String sk,String cs){return czech()?cs:sk;}
    private String updateLabel(){
        return tr("Aktualizácie","Aktualizace")+(prefs.getInt("updateCode",0)>BuildConfig.VERSION_CODE?" •":"");
    }
    private void checkUpdate(boolean manual){
        boolean cs=czech();
        AlertDialog progress=manual?dialog().setMessage(tr("Overujem verziu…","Ověřuji verzi…"))
                .setNegativeButton(android.R.string.cancel,null).show():null;
        if(manual)updateProgress=progress;
        io.execute(()->{
            try {
                Updates release=Updates.latest(cs);
                prefs.edit().putLong("updateTime",System.currentTimeMillis()).putInt("updateCode",release.code)
                        .putString("updateName",release.version).apply();
                if(manual)runOnUiThread(()->{
                    if(!visible(progress))return;
                    progress.dismiss();
                    if(!release.newer()){
                        dialog().setTitle("Cockpit "+BuildConfig.VERSION_NAME)
                            .setMessage(tr("Máte aktuálnu verziu.","Máte aktuální verzi.")).setPositiveButton("OK",null).show();
                        return;
                    }
                    dialog().setTitle("Cockpit "+BuildConfig.VERSION_NAME+" → "+release.version)
                        .setMessage(release.notes+"\n\n"+tr("Pokračujte iba pri parkovaní. Inštaláciu potvrdíte v Androide.",
                            "Pokračujte jen při parkování. Instalaci potvrdíte v Androidu."))
                        .setNegativeButton(R.string.later,null)
                        .setPositiveButton(tr("Parkujem • stiahnuť","Parkuji • stáhnout"),(d,i)->prepareUpdate(release)).show();
                });
            } catch(Exception e){
                if(manual)updateError(progress,false);
            }
        });
    }
    private boolean visible(AlertDialog progress){
        return !isFinishing() && !isDestroyed() && !ui.quiet() && progress.isShowing()
            && getLifecycle().getCurrentState()==androidx.lifecycle.Lifecycle.State.RESUMED;
    }
    private void updateError(AlertDialog progress,boolean invalid){
        runOnUiThread(()->{
            if(!visible(progress))return;
            progress.dismiss();
            notice(invalid?tr("Overenie APK zlyhalo. Inštalácia zastavená.","Ověření APK selhalo. Instalace zastavena."):
                tr("Aktualizácia nedostupná. Skontrolujte internet a voľné miesto.","Aktualizace nedostupná. Zkontrolujte internet a volné místo."));
        });
    }
    private void prepareUpdate(Updates release){
        if(ui.quiet())return;
        AlertDialog progress=dialog().setMessage(tr("Sťahujem a overujem podpis…","Stahuji a ověřuji podpis…"))
            .setNegativeButton(android.R.string.cancel,null).show();
        updateProgress=progress;
        io.execute(()->{
            try {
                java.io.File file=Updates.download(getApplicationContext(),release);
                runOnUiThread(()->{
                    if(!visible(progress))return;
                    progress.dismiss();
                    if(!getPackageManager().canRequestPackageInstalls()){
                        dialog().setTitle(updateLabel()).setMessage(tr(
                            "Android vyžaduje povolenie inštalácie z Cockpitu. Ak je povolená správcom, po návrate znova vyberte Aktualizácie.",
                            "Android vyžaduje povolení instalace z Cockpitu. Pokud ji správce dovoluje, po návratu znovu vyberte Aktualizace."))
                            .setNegativeButton(R.string.later,null)
                            .setPositiveButton(R.string.settings,(d,i)->openInstaller(new Intent(
                                android.provider.Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())))).show();
                        return;
                    }
                    Uri uri=androidx.core.content.FileProvider.getUriForFile(this,"sk.cockpit.updates",file);
                    openInstaller(new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION));
                });
            } catch(Exception e){updateError(progress,e instanceof SecurityException);}
        });
    }
    private void openInstaller(Intent intent){
        if(ui.quiet())return;
        try {startActivity(intent);}
        catch(ActivityNotFoundException|SecurityException e){notice(tr("Android nepovolil otvorenie inštalátora.","Android nepovolil otevření instalátoru."));}
    }

    private void settings(){
        String[] flags={"auto","stop","cz","readWeather","gain"};
        boolean[] state={prefs.getBoolean("auto",false),prefs.getBoolean("stop",true),prefs.getBoolean("cz",false),prefs.getBoolean("readWeather",false),prefs.getBoolean("gain",false)};
        String title=getString(R.string.settings);
        if(prefs.getInt("updateCode",0)>BuildConfig.VERSION_CODE)title+=" • Cockpit "+prefs.getString("updateName","");
        dialog().setTitle(title)
            .setNegativeButton(updateLabel(),(d,i)->checkUpdate(true))
            .setMultiChoiceItems(new String[]{getString(R.string.resume),getString(R.string.stop),getString(R.string.voice_cs),getString(R.string.read_weather),tr("Vyrovnať hlasitosť • ReplayGain","Vyrovnat hlasitost • ReplayGain")},state,
                (d,i,on)->{
                    var change=prefs.edit().putBoolean(flags[i],on);
                    if(!on && (i==0 || i==1)) change.remove("pending");
                    change.apply();
                })
            .setNeutralButton(getString(R.string.more),(d,i)->more()).setPositiveButton("Hotovo",null).show();
    }
    private void settingsFile(){
        dialog().setTitle(tr("Záloha predvolieb","Záloha předvoleb"))
            .setMessage(tr("Jazyk, vzhľad, zvuk, hlas, voľba navigácie a poradie prehľadu. Bez adries, mien a knižnice.",
                "Jazyk, vzhled, zvuk, hlas, volba navigace a pořadí přehledu. Bez adres, jmen a knihovny."))
            .setPositiveButton(tr("Uložiť","Uložit"),(d,n)->pickSettings(true))
            .setNegativeButton(tr("Obnoviť","Obnovit"),(d,n)->pickSettings(false)).show();
    }
    private void pickSettings(boolean save){
        Intent intent=new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE).setType("application/json");
        if(save)intent.putExtra(Intent.EXTRA_TITLE,"Cockpit-settings.json");
        try{startActivityForResult(intent,save?20:21);}
        catch(ActivityNotFoundException e){notice(getString(R.string.unavailable));}
    }
    private void transferSettings(Uri uri,boolean save){
        if(inDrive()||!"content".equals(uri.getScheme()))return;
        io.execute(()->{
            try{
                if(save){
                    byte[] data=SettingsFile.encode(prefs);
                    try(var out=getContentResolver().openOutputStream(uri,"wt")){out.write(data);}
                    runOnUiThread(()->{if(!inDrive())notice(tr("Záloha uložená","Záloha uložena"));});
                }else{
                    Map<String,Object> values;
                    try(var in=getContentResolver().openInputStream(uri)){values=SettingsFile.decode(in);}
                    runOnUiThread(()->{
                        if(inDrive())return;
                        dialog().setTitle(tr("Obnoviť nastavenia?","Obnovit nastavení?"))
                            .setMessage(tr("Prepíšu sa predvoľby aktívneho profilu a spoločná voľba navigácie a poradia prehľadu. Chýbajúce voľby sa vrátia na predvolené.",
                                "Přepíší se předvolby aktivního profilu a společná volba navigace a pořadí přehledu. Chybějící volby se vrátí na výchozí."))
                            .setNegativeButton(android.R.string.cancel,null)
                            .setPositiveButton(android.R.string.ok,(d,n)->{
                                if(inDrive())return;
                                SettingsFile.restore(prefs,values);
                                applyProfile();
                            }).show();
                    });
                }
            }catch(Exception invalid){
                runOnUiThread(()->{if(!inDrive())notice(tr("Skontrolujte súbor zálohy a prístup k nemu.",
                    "Zkontroluj soubor zálohy a přístup k němu."));});
            }
        });
    }
    private void carCheck(){
        boolean allowed=checkSelfPermission(audio)==android.content.pm.PackageManager.PERMISSION_GRANTED;
        boolean folders=!Folders.selected(this).isEmpty();
        String music=allowed?tr("Prístup povolený","Přístup povolen"):folders?
            tr("Vybrané priečinky","Vybrané složky"):tr("Povoľte prístup k hudbe","Povol přístup k hudbě");
        String state=player==null?getString(R.string.waiting):player.getPlayerError()!=null?
            getString(R.string.unavailable):player.isPlaying()?getString(R.string.now_playing):
            player.getMediaItemCount()==0?tr("Vyberte skladbu","Vyber skladbu"):tr("Pripojený","Připojen");
        String car=prefs.getBoolean("seenProjection",false)?
            tr("Projekcia už bola zistená","Projekce už byla zjištěna"):
            tr("Zatiaľ bez záznamu o projekcii","Zatím bez záznamu o projekci");
        var builder=dialog().setTitle(tr("Pred pripojením","Před připojením"))
            .setMessage(music+" · "+getString(R.string.count,tracks.size())+"\n"+
                tr("Prehrávač","Přehrávač")+" · "+state+"\nAndroid Auto · "+car+"\n\n"+
                tr("Pri parkovaní skúste prehrať skladbu. V SmartLinku zvoľte Android Auto. Pri projekcii uvidíte v telefóne režim Jazda a v aute hudobný katalóg.",
                    "Při parkování zkus přehrát skladbu. Ve SmartLinku vyber Android Auto. Při projekci uvidíš v telefonu režim Jízda a v autě hudební katalog."))
            .setPositiveButton(android.R.string.ok,null)
            .setNeutralButton(tr("Hudba","Hudba"),(d,n)->browse("root"));
        if(!allowed)builder.setNegativeButton(R.string.allow,(d,n)->permission());
        builder.show();
    }
    private void more(){
        String[] themes={"Noc","Deň","Systém"};
        dialog().setItems(new String[]{getString(R.string.appearance),"Adresa domova","Export diagnostiky",getString(R.string.permission),getString(R.string.preferred),"ChatGPT a hlas",getString(R.string.storage),getString(R.string.lists),getString(R.string.vehicle),getString(R.string.language),tr("Navigácia","Navigace"),tr("Hlasové povely","Hlasové povely"),
            tr("Automatická noc","Automatická noc"),tr("Profily vodičov","Profily řidičů"),
            tr("Pred pripojením","Před připojením"),tr("Záloha predvolieb","Záloha předvoleb"),tr("Karty panela","Karty panelu")},(d,i)->{
            if(i==16)new PanelOrder(prefs).edit(this);
            if(i==14)carCheck();
            if(i==15)settingsFile();
            if(i==12)drivers.night();
            if(i==13)drivers.profiles();
            if(i==11)commands.settings();
            if(i==10)dialog().setTitle(tr("Navigácia","Navigace"))
                .setSingleChoiceItems(Navigation.APPS,prefs.getInt("navigation",0),(a,n)->{
                    prefs.edit().putInt("navigation",n).apply();
                    a.dismiss();
                }).show();
            if(i==0) dialog().setItems(new String[]{"Noc",getString(R.string.day),"Systém"},(a,n)->{prefs.edit().putString("theme",themes[n]).apply(); recreate();}).show();
            if(i==1) input("Adresa domova",prefs.getString("home",""),s->prefs.edit().putString("home",s).apply());
            if(i==2) startActivity(Intent.createChooser(new Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
                "Cockpit "+BuildConfig.VERSION_NAME+" • SDK "+Build.VERSION.SDK_INT+" • "+ui.status.getText()+" • skladby "+tracks.size()+" • audio "+(checkSelfPermission(audio)==android.content.pm.PackageManager.PERMISSION_GRANTED)+" • prehrávač "+(player!=null?player.getPlaybackState():-1)+"\n"+Events.history(this)),"Diagnostika"));
            if(i==3) permission();
            if(i==9) dialog().setItems(new String[]{"Slovenčina","Čeština","Systém"},
                (a,n)->{prefs.edit().putString("language",new String[]{"sk","cs","system"}[n]).apply(); recreate();}).show();
            if(i==8){
                List<String> routes=new ArrayList<>(Vehicle.outputs(this));
                routes.add(0,getString(R.string.any_car));
                dialog().setTitle(getString(R.string.output))
                    .setSingleChoiceItems(routes.toArray(new String[0]),routes.indexOf(prefs.getString("vehicle",routes.get(0))),
                        (a,n)->{prefs.edit().putString("vehicle",n==0?"":routes.get(n)).apply(); a.dismiss();}).show();
            }
            if(i==6) folders();
            if(i==7) manageLists();
            if(i==4){
                Map<String,String> choices=new LinkedHashMap<>();
                choices.put("last",getString(R.string.last));
                choices.putAll(Playlists.names(this));
                dialog().setItems(choices.values().toArray(new String[0]),
                    (a,n)->prefs.edit().putString("preferred",choices.keySet().toArray(new String[0])[n]).apply()).show();
            }
            if(i==5) dialog().setTitle("ChatGPT")
                .setMessage((getPackageManager().getLaunchIntentForPackage("com.openai.chatgpt")==null?getString(R.string.missing):getString(R.string.available))+
                    getString(R.string.instructions))
                .setPositiveButton("OK",null).show();
        }).show();
    }
}
