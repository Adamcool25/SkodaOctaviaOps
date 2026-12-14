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
    private ExoPlayer player;
    private SharedPreferences prefs;
    private final Handler timer=new Handler(Looper.getMainLooper());
    private final ListeningExecutorService io=MoreExecutors.listeningDecorator(java.util.concurrent.Executors.newSingleThreadExecutor());
    private CarConnection car;
    private boolean connected;
    private final Observer<Integer> connection=this::onConnection;

    @Override public void onCreate() {
        super.onCreate();
        prefs=Library.prefs(this);
        player=new ExoPlayer.Builder(this).setAudioAttributes(AudioAttributes.DEFAULT,true)
            .setHandleAudioBecomingNoisy(true).setWakeMode(C.WAKE_MODE_LOCAL).build();
        session=new MediaLibrarySession.Builder(this,player,this).build();
        addSession(session);
        player.addListener(new Player.Listener(){
            @Override public void onEvents(Player p,Player.Events events){ save(); }
        });
        timer.post(new Runnable(){
            public void run(){ if(player.isPlaying()) save(); timer.postDelayed(this,5000); }
        });
        car=new CarConnection(this);
        car.getType().observeForever(connection);
    }
    private void save(){
        MediaItem t=player.getCurrentMediaItem();
        if(t!=null) prefs.edit().putString("last",t.mediaId).putLong("position",player.getCurrentPosition()).apply();
    }
    private void onConnection(int type){
        boolean now=type==CarConnection.CONNECTION_TYPE_PROJECTION;
        boolean resume=Rules.resume(prefs.getBoolean("auto",false),prefs.getBoolean("pending",false),connected,now);
        if(connected && !now && prefs.getBoolean("stop",true)){
            prefs.edit().putBoolean("pending",player.getPlayWhenReady()).apply();
            player.pause();
            save();
        }
        connected=now;
        if(resume && !player.getPlayWhenReady()){
            if(player.getMediaItemCount()>0) player.play();
            else Futures.addCallback(io.submit(this::restore),new FutureCallback<MediaItemsWithStartPosition>(){
                public void onSuccess(MediaItemsWithStartPosition q){
                    if(connected && player.getMediaItemCount()==0 && prefs.getBoolean("auto",false)){
                        player.setMediaItems(q.mediaItems,q.startIndex,q.startPositionMs);
                        player.prepare();
                        player.play();
                    }
                }
                public void onFailure(Throwable e){ }
            },getMainExecutor());
        }
        if(now) prefs.edit().putBoolean("pending",false).apply();
    }
    @Override public MediaLibrarySession onGetSession(ControllerInfo info){
        return info.isTrusted() || info.getUid()==android.os.Process.myUid() ||
            info.getPackageName().equals("com.google.android.projection.gearhead") ? session : null;
    }
    @Override public ListenableFuture<LibraryResult<MediaItem>> onGetLibraryRoot(MediaLibrarySession s,ControllerInfo b,LibraryParams p){
        return immediateFuture(LibraryResult.ofItem(Library.folder("root","Cockpit"),p));
    }
    @Override public ListenableFuture<LibraryResult<ImmutableList<MediaItem>>> onGetChildren(MediaLibrarySession s,ControllerInfo b,String id,int page,int size,LibraryParams p){
        return io.submit(()->{
            List<MediaItem> list=Library.children(this,id.equals("root")?Collections.emptyList():Library.scan(this),id);
            int start=(int)Math.min(list.size(),(long)page*size);
            return LibraryResult.ofItemList(list.subList(start,(int)Math.min(list.size(),(long)start+size)),p);
        });
    }
    private MediaItemsWithStartPosition restore(){
        return queue(prefs.getString("last",""),null,prefs.getLong("position",0));
    }
    private MediaItemsWithStartPosition queue(String id,String query,long position){
        List<MediaItem> all=Library.scan(this);
        List<MediaItem> songs=Library.children(this,all,prefs.getString("queue","all"));
        if(songs.isEmpty() || query!=null) songs=all;
        for(int pass=0;pass<2;pass++){
            for(int i=0;i<songs.size();i++){
                MediaItem t=songs.get(i);
                if(query!=null ? Rules.clean(t.mediaMetadata.title+" "+t.mediaMetadata.artist).contains(Rules.clean(query)) :
                        id.isEmpty() || id.equals(t.mediaId))
                    return new MediaItemsWithStartPosition(songs,i,position);
            }
            songs=all;
        }
        throw new IllegalArgumentException("Nedostupná skladba");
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
        car.getType().removeObserver(connection);
        timer.removeCallbacksAndMessages(null);
        save();
        session.release();
        player.release();
        io.shutdownNow();
        super.onDestroy();
    }
}
