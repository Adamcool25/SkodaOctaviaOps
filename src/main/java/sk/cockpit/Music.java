package sk.cockpit;

import android.content.SharedPreferences;
import android.os.*;
import androidx.car.app.connection.CarConnection;
import androidx.lifecycle.Observer;
import androidx.media3.common.*;
import androidx.media3.exoplayer.ExoPlayer;
import androidx.media3.session.*;
import androidx.media3.session.MediaSession.*;
import com.google.common.collect.ImmutableList;
import com.google.common.util.concurrent.*;
import java.util.*;
import static com.google.common.util.concurrent.Futures.immediateFuture;

@androidx.annotation.OptIn(markerClass = androidx.media3.common.util.UnstableApi.class)
public final class Music extends MediaLibraryService implements MediaLibraryService.MediaLibrarySession.Callback {
    private MediaLibrarySession session;
    // Dashboard and the service share a process and the main looper. Publish only
    // the active service player, never a controller's speculative timeline.
    private static final androidx.lifecycle.MutableLiveData<Player> active=new androidx.lifecycle.MutableLiveData<>();
    static androidx.lifecycle.LiveData<Player> activePlayer(){return active;}
    private ExoPlayer player;
    private Bookmarks books;
    private SharedPreferences prefs;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ListeningExecutorService io=MoreExecutors.listeningDecorator(java.util.concurrent.Executors.newSingleThreadExecutor());
    private CarConnection car;
    private boolean connected,destroyed;
    private int resumeGeneration;
    private long noisyAt=-1;
    private final Observer<Integer> connection=this::onConnection;
    private final Runnable checkpoint=new Runnable(){
        @Override public void run(){
            if(!destroyed && player.isPlaying()){
                save();
                timer.postDelayed(this,5000);
            }
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        prefs=Library.prefs(this);
        books=new Bookmarks(this);
        player=new ExoPlayer.Builder(this).setAudioAttributes(AudioAttributes.DEFAULT,true)
            .setHandleAudioBecomingNoisy(true).setWakeMode(C.WAKE_MODE_LOCAL).build();
        player.setShuffleModeEnabled(prefs.getBoolean("shuffle",false));
        player.setRepeatMode(prefs.getInt("repeat",Player.REPEAT_MODE_OFF));
        prefs.registerOnSharedPreferenceChangeListener(gainListener);
        session=new MediaLibrarySession.Builder(this,player,this).build();
        addSession(session);
        active.setValue(player);
        player.addListener(new Player.Listener(){
            @Override public void onShuffleModeEnabledChanged(boolean enabled){
                prefs.edit().putBoolean("shuffle",enabled).apply();
            }
            @Override public void onRepeatModeChanged(int mode){
                prefs.edit().putInt("repeat",mode).apply();
            }
            @Override public void onPositionDiscontinuity(Player.PositionInfo old,Player.PositionInfo next,int reason){
                if(old.mediaItem!=null && (next.mediaItem==null||!old.mediaItem.mediaId.equals(next.mediaItem.mediaId))){
                    String id=old.mediaItem.mediaId;
                    books.remember(id,reason==Player.DISCONTINUITY_REASON_AUTO_TRANSITION?0:old.positionMs,C.TIME_UNSET);
                }
            }
            @Override public void onMediaItemTransition(MediaItem item,int reason){
                if(destroyed||item==null||reason==Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT)return;
                long bookmark=books.start(item.mediaId,0);
                if(bookmark>0&&player.getCurrentPosition()==0)player.seekTo(bookmark);
            }
            @Override public void onPlayerError(PlaybackException error){
                Events.record(Music.this,Events.Event.PLAYER_ERROR);
            }
            @Override public void onPlayWhenReadyChanged(boolean play,int reason){
                resumeGeneration++;
                if(play) prefs.edit().remove("pending").remove("chatPaused").apply();
                boolean noisy=reason==Player.PLAY_WHEN_READY_CHANGE_REASON_AUDIO_BECOMING_NOISY;
                Events.record(Music.this,noisy?Events.Event.NOISY:play?Events.Event.PLAY:Events.Event.PAUSE);
                if(noisy && connected) noisyAt=SystemClock.elapsedRealtime();
                else noisyAt=-1;
            }
            @Override public void onIsPlayingChanged(boolean playing){
                timer.removeCallbacks(checkpoint);
                if(playing && !destroyed)timer.postDelayed(checkpoint,5000);
            }
            @Override public void onEvents(Player p,Player.Events events){
                if(destroyed)return;
                if(events.contains(Player.EVENT_TRACKS_CHANGED) && prefs.getBoolean("gain",false))
                    ReplayGain.apply(p,true);
                if(p.isPlaying() && p.getCurrentMediaItem()!=null &&
                        events.containsAny(Player.EVENT_IS_PLAYING_CHANGED,Player.EVENT_MEDIA_ITEM_TRANSITION)){
                    Recent.played(Music.this,p.getCurrentMediaItem(),prefs.getString("queue","all"));
                }
                save();
            }
        });
        car=new CarConnection(this);
        car.getType().observeForever(connection);
    }
    private final SharedPreferences.OnSharedPreferenceChangeListener gainListener=(p,key)->{
        if(!destroyed && "gain".equals(key))ReplayGain.apply(player,p.getBoolean("gain",false));
    };
    private void save(){
        MediaItem t=player.getCurrentMediaItem();
        if(t!=null)books.remember(t.mediaId,player.getCurrentPosition(),player.getDuration());
        if(t!=null) prefs.edit().putString("last",t.mediaId).putLong("position",player.getCurrentPosition()).apply();
    }
    void onConnection(int type){
        boolean now=type==CarConnection.CONNECTION_TYPE_PROJECTION;
        if(now!=connected) Events.record(this,now?Events.Event.CONNECT:Events.Event.DISCONNECT);
        if(now)prefs.edit().putBoolean("seenProjection",true).apply();
        boolean resume=Rules.resume(prefs.getBoolean("auto",false),prefs.getBoolean("pending",false),connected,now);
        if(connected && !now && prefs.getBoolean("stop",true)){
            boolean noisy=noisyAt>=0 && SystemClock.elapsedRealtime()-noisyAt<4000;
            noisyAt=-1;
            prefs.edit().putBoolean("pending",prefs.getBoolean("auto",false) &&
                (player.getPlayWhenReady() || noisy) && player.getPlaybackState()!=Player.STATE_ENDED).apply();
            player.pause();
            save();
        }
        if(connected!=now) resumeGeneration++;
        connected=now;
        // Keep the request cancellable while waiting for the selected route or library.
        if(resume) tryResume(resumeGeneration,12);
    }

    private boolean mayResume(int generation){
        return !destroyed && connected && generation==resumeGeneration && !player.getPlayWhenReady()
            && prefs.getBoolean("auto",false) && prefs.getBoolean("pending",false)
            && !prefs.getBoolean("chatPaused",false);
    }

    // Projection can arrive before the chosen Bluetooth or USB audio route.
    private void tryResume(int generation,int retries){
        if(!mayResume(generation)) return;
        if(!Vehicle.accepts(this)){
            if(retries>0) timer.postDelayed(()->tryResume(generation,retries-1),1000);
            else {
                prefs.edit().remove("pending").apply();
                Events.record(this,Events.Event.ROUTE_TIMEOUT);
            }
            return;
        }
        if(player.getMediaItemCount()>0){player.play();return;}
        Futures.addCallback(io.submit(this::restore),new FutureCallback<MediaItemsWithStartPosition>(){
            public void onSuccess(MediaItemsWithStartPosition q){
                if(!mayResume(generation))return;
                if(Vehicle.accepts(Music.this) && player.getMediaItemCount()==0){
                    player.setMediaItems(q.mediaItems,q.startIndex,q.startPositionMs);
                    player.prepare();
                    player.play();
                } else prefs.edit().remove("pending").apply();
            }
            public void onFailure(Throwable e){
                if(mayResume(generation)){
                    prefs.edit().remove("pending").apply();
                    Events.record(Music.this,Events.Event.RESTORE_FAILED);
                }
            }
        },androidx.core.content.ContextCompat.getMainExecutor(this));
    }
    @Override public MediaLibrarySession onGetSession(ControllerInfo info){
        // Framework MediaBrowser binds before the caller identity is available.
        // Media3 passes the actual browser to onConnect before exposing the root.
        return session;
    }

    @Override public ConnectionResult onConnect(MediaSession s,ControllerInfo info){
        if(info.isTrusted() || info.getUid()==android.os.Process.myUid() ||
                "com.google.android.projection.gearhead".equals(info.getPackageName())){
            return MediaLibrarySession.Callback.super.onConnect(s,info);
        }
        // Older system transport controls have no browser identity. They may use
        // the platform session token but must not receive library commands.
        if(info.getUid()<0 && ControllerInfo.LEGACY_CONTROLLER_PACKAGE_NAME.equals(info.getPackageName())){
            return ConnectionResult.accept(ConnectionResult.DEFAULT_SESSION_COMMANDS,
                ConnectionResult.DEFAULT_PLAYER_COMMANDS);
        }
        return ConnectionResult.reject();
    }
    @Override public ListenableFuture<LibraryResult<MediaItem>> onGetLibraryRoot(MediaLibrarySession s,ControllerInfo b,LibraryParams p){
        return immediateFuture(LibraryResult.ofItem(Library.folder("root","Cockpit"),p));
    }
    @Override public ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> onGetChildren(MediaLibrarySession s,ControllerInfo b,String id,int page,int size,LibraryParams p){
        return io.submit(()->{
            List<MediaItem> list=Library.children(this,id.equals("root")?Collections.emptyList():Library.scan(this),id);
            int start=(int)Math.min(list.size(),(long)page*size);
            List<MediaItem> pageItems=new ArrayList<>();
            for(MediaItem item:list.subList(start,(int)Math.min(list.size(),(long)start+size))){
                pageItems.add(Boolean.TRUE.equals(item.mediaMetadata.isPlayable)?Library.inGroup(item,id):item);
            }
            return LibraryResult.ofItemList(pageItems,p);
        });
    }
    private MediaItemsWithStartPosition restore(){
        return queue(prefs.getString("last",""),null,prefs.getLong("position",0));
    }
    private MediaItemsWithStartPosition queue(String id,String query,long position){
        List<MediaItem> all=Library.scan(this);
        if(query!=null){
            // "Play music" without a name continues where the driver stopped.
            if(Rules.clean(query).isBlank()){
                id=prefs.getString("last","");
                position=prefs.getLong("position",0);
                query=null;
            }else{
                MediaItemsWithStartPosition named=search(all,Rules.clean(query));
                if(named!=null) return named;
            }
        }
        String group=prefs.getString("queue","all");
        if(id.startsWith("group|")){
            String[] parts=id.split("[|]",3);
            if(parts.length!=3) throw new IllegalArgumentException("Neplatná položka");
            group=android.net.Uri.decode(parts[1]);
            id=parts[2];
        }
        List<MediaItem> songs=Library.children(this,all,group);
        if(!songs.isEmpty() && !Boolean.TRUE.equals(songs.get(0).mediaMetadata.isPlayable)) songs=all;
        if(songs.isEmpty() || query!=null) songs=all;
        for(int pass=0;pass<2;pass++){
            for(int i=0;i<songs.size();i++){
                MediaItem t=songs.get(i);
                if(query!=null ? Rules.clean(t.mediaMetadata.title+" "+Library.artist(t.mediaMetadata)+" "+Objects.toString(t.mediaMetadata.albumTitle,"")).contains(Rules.clean(query)) :
                        id.isEmpty() || id.equals(t.mediaId)){
                    prefs.edit().putString("queue",songs==all?"all":group).apply();
                    return new MediaItemsWithStartPosition(songs,i,books.start(t.mediaId,position));
                }
            }
            songs=all;
        }
        throw new IllegalArgumentException("Nedostupná skladba");
    }
    /** A spoken album or artist plays that whole group; otherwise the matching song plays within all songs. */
    MediaItemsWithStartPosition search(List<MediaItem> all,String q){
        for(String type:new String[]{"album","artist"}){
            for(MediaItem folder:Library.children(this,all,type)){
                if(!Rules.clean(String.valueOf(folder.mediaMetadata.title)).equals(q)) continue;
                List<MediaItem> songs=Library.children(this,all,folder.mediaId);
                prefs.edit().putString("queue",folder.mediaId).apply();
                return new MediaItemsWithStartPosition(songs,0,books.start(songs.get(0).mediaId,0));
            }
        }
        for(int i=0;i<all.size();i++){
            MediaMetadata m=all.get(i).mediaMetadata;
            if(Rules.clean(String.valueOf(m.title)).equals(q)){
                prefs.edit().putString("queue","all").apply();
                return new MediaItemsWithStartPosition(all,i,books.start(all.get(i).mediaId,0));
            }
        }
        return null;
    }
    @Override public ListenableFuture<MediaItemsWithStartPosition> onSetMediaItems(MediaSession s,ControllerInfo c,List<MediaItem> items,int index,long pos){
        if(items.isEmpty()) return immediateFuture(new MediaItemsWithStartPosition(items,index,pos));
        MediaItem selected=items.get(Math.max(index,0));
        return io.submit(()->queue(selected.mediaId,selected.requestMetadata.searchQuery,pos));
    }
    @Override public ListenableFuture<MediaItemsWithStartPosition> onPlaybackResumption(MediaSession s,ControllerInfo c){
        return io.submit(this::restore);
    }
    @Override public void onDestroy(){
        destroyed=true;
        prefs.unregisterOnSharedPreferenceChangeListener(gainListener);
        car.getType().removeObserver(connection);
        timer.removeCallbacksAndMessages(null);
        save();
        if(active.getValue()==player)active.setValue(null);
        session.release();
        player.release();
        io.shutdownNow();
        super.onDestroy();
    }
}
