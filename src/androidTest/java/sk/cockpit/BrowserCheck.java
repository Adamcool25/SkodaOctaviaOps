package sk.cockpit;

import android.app.Instrumentation;
import android.content.ComponentName;
import android.media.browse.MediaBrowser;
import android.media.browse.MediaBrowser.MediaItem;
import android.media.session.MediaController;
import android.media.session.PlaybackState;
import android.os.Bundle;
import android.os.SystemClock;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** Android framework client. Runs under the debug application's UID on a clean emulator. */
public final class BrowserCheck extends Instrumentation {
    private MediaBrowser browser;
    private String step="connect";

    @Override public void onCreate(Bundle args){super.onCreate(args);start();}

    private void connect() throws Exception {
        CompletableFuture<String> root=new CompletableFuture<>();
        runOnMainSync(()->{
            browser=new MediaBrowser(getTargetContext(),new ComponentName(getTargetContext(),Music.class),
                new MediaBrowser.ConnectionCallback(){
                    @Override public void onConnected(){root.complete(browser.getRoot());}
                    @Override public void onConnectionFailed(){root.completeExceptionally(new AssertionError("connection refused"));}
                },null);
            browser.connect();
        });
        if(!"root".equals(root.get(12,TimeUnit.SECONDS)))throw new AssertionError("root");
    }

    private List<MediaItem> list(String id) throws Exception {
        step="browse "+id;
        CompletableFuture<List<MediaItem>> response=new CompletableFuture<>();
        runOnMainSync(()->browser.subscribe(id,new MediaBrowser.SubscriptionCallback(){
            @Override public void onChildrenLoaded(String parent,List<MediaItem> children){response.complete(children);}
            @Override public void onError(String parent){response.completeExceptionally(new AssertionError(parent));}
        }));
        return response.get(10,TimeUnit.SECONDS);
    }

    private static MediaItem named(List<MediaItem> items,String name,boolean folder){
        for(MediaItem item:items){
            if(name.equals(folder?item.getMediaId():String.valueOf(item.getDescription().getTitle()))
                    && item.isBrowsable()==folder && item.isPlayable()!=folder)return item;
        }
        throw new AssertionError("Missing or invalid flags for "+name+" among "+items.size()+" items");
    }

    private static void expect(MediaController client,String title,int state){
        long end=SystemClock.elapsedRealtime()+8000;
        while(SystemClock.elapsedRealtime()<end){
            var metadata=client.getMetadata();
            var playback=client.getPlaybackState();
            if(metadata!=null && playback!=null && playback.getState()==state
                    && title.equals(String.valueOf(metadata.getDescription().getTitle())))return;
            SystemClock.sleep(100);
        }
        throw new AssertionError("Expected "+title+" state "+state);
    }

    @Override public void onStart(){
        Bundle result=new Bundle();
        int status=0;
        try{
            startActivitySync(new android.content.Intent(getTargetContext(),Dashboard.class)
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK));
            connect();
            var root=list("root");
            for(String section:List.of("all","album","artist","dir","playlists","recent"))named(root,section,true);
            var all=list("all");
            for(int tone:new int[]{440,660,770,880})named(all,"Cockpit "+tone,false);
            named(list("album"),"album:Cockpit demo",true);
            named(list("artist"),"artist:Test",true);
            named(list("playlists"),"star",true);
            var album=list("album:Cockpit demo");
            var song=named(album,"Cockpit 660",false);
            result.putString("catalog","folders="+root.size()+" songs="+all.size()+" album="+album.size());
            var client=new MediaController(getTargetContext(),browser.getSessionToken());
            var transport=client.getTransportControls();
            transport.playFromMediaId(song.getMediaId(),null);
            expect(client,"Cockpit 660",PlaybackState.STATE_PLAYING);
            transport.skipToNext();
            expect(client,"Cockpit 770",PlaybackState.STATE_PLAYING);
            transport.pause();
            expect(client,"Cockpit 770",PlaybackState.STATE_PAUSED);
            transport.playFromSearch("Cockpit 440",null);
            expect(client,"Cockpit 440",PlaybackState.STATE_PLAYING);
            transport.pause();
            expect(client,"Cockpit 440",PlaybackState.STATE_PAUSED);
            result.putString("browser","BROWSER_OK");
            status=-1;
        }catch(Throwable failure){result.putString("problem",step+" "+failure);}
        finally{if(browser!=null)runOnMainSync(browser::disconnect);}
        finish(status,result);
    }
}
