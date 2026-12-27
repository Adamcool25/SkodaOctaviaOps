package sk.cockpit;

import android.app.*;
import androidx.car.app.connection.CarConnection;
import android.graphics.*;
import android.view.View;
import android.widget.Button;
import androidx.media3.session.MediaSession.ControllerInfo;
import androidx.media3.session.SessionCommand;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowAlertDialog;
import java.io.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DashboardTest {
    @Test public void parkingMenuIsManualAndAllowsRemoval(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard a=controller.get();
            var point=a.getSharedPreferences("parking",0);
            point.edit().putString("point","50.0,14.4").putInt("accuracy",50).commit();
            tap(a,R.string.journeys);
            Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).clickOnItem(0);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            AlertDialog parking=ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(parking.isShowing());
            assertEquals(2,parking.getListView().getCount());
            Shadows.shadowOf(parking).clickOnItem(1);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            assertFalse(point.contains("point"));
            assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        }
    }
    @Test public void updateNoticeOnlyAppearsInsideSettings(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).putString("language","cs")
            .putLong("updateTime",System.currentTimeMillis()).putInt("updateCode",BuildConfig.VERSION_CODE+1)
            .putString("updateName","5.0.0").commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard activity=controller.get();
            assertNull(ShadowAlertDialog.getLatestAlertDialog());
            tap(activity,R.string.settings);
            AlertDialog settings=ShadowAlertDialog.getLatestAlertDialog();
            assertEquals("Aktualizace •",settings.getButton(AlertDialog.BUTTON_NEGATIVE).getText().toString());
            assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        }
    }
    @Test public void installerUriCannotShareOtherCachedFiles(){
        var app=RuntimeEnvironment.getApplication();
        File cache=app.getCacheDir();
        var uri=androidx.core.content.FileProvider.getUriForFile(app,"sk.cockpit.updates",new File(cache,"updates/test.apk"));
        assertEquals("content://sk.cockpit.updates/release/test.apk",uri.toString());
        assertThrows(IllegalArgumentException.class,()->androidx.core.content.FileProvider.getUriForFile(
            app,"sk.cockpit.updates",new File(cache,"private.txt")));
    }
    @Test public void projectionForcesQuietModeAndRestoresManualPreference(){
        var app=RuntimeEnvironment.getApplication();
        var panel=new CockpitPanel(app,false,()->null,event->{});
        assertFalse(panel.quiet());
        panel.connection(true);
        assertTrue(panel.quiet());
        assertFalse(panel.weather.isClickable());
        panel.changeMode();
        assertTrue(panel.quiet());
        panel.connection(false);
        assertFalse(panel.quiet());
        panel.changeMode();
        assertTrue(Library.prefs(app).getBoolean("quiet",false));
        panel.connection(true);
        panel.connection(false);
        assertTrue(panel.quiet());
        assertTrue(new CockpitPanel(app,true,()->null,event->{}).quiet());
    }
    @Test @Config(qualifiers="w412dp-h892dp-port-xhdpi")
    public void quietModeHidesParkedActions() throws IOException {
        var prefs=Library.prefs(RuntimeEnvironment.getApplication());
        prefs.edit().putBoolean("intro",true).putString("language","cs").commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard activity=controller.get();
            tap(activity,R.string.drive_label);
            assertTrue(prefs.getBoolean("quiet",false));
            java.util.ArrayList<View> matches=new java.util.ArrayList<>();
            activity.getWindow().getDecorView().findViewsWithText(matches,activity.getString(R.string.voice),View.FIND_VIEWS_WITH_TEXT);
            assertTrue(matches.isEmpty());
            tap(activity,R.string.exit_drive);
            assertFalse(prefs.getBoolean("quiet",true));
        }
    }
    @Test @Config(qualifiers="w892dp-h412dp-land-xhdpi")
    public void driveScreenshot() throws IOException {
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean("quiet",true).putString("language","cs").commit();
        render("drive");
    }
    @Test @Config(qualifiers="w412dp-h892dp-port-xhdpi")
    public void dayScreenshot() throws IOException {
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putString("theme","Deň").putString("language","cs").commit();
        render("day");
    }
    @Test public void weatherDetailsCollapseUnderProjection(){
        var panel=new CockpitPanel(service.get(),false,()->null,event->{});
        panel.showWeather("Praha\nJasno\n11:00\nOpen-Meteo · CC BY 4.0");
        assertEquals(2,panel.weather.getMaxLines());
        panel.weather.performClick();
        assertTrue(panel.weather.getMaxLines()>2);
        assertTrue(panel.weather.getText().toString().contains("11:00"));
        panel.connection(true);
        assertEquals("Praha\nJasno",panel.weather.getText().toString());
        assertEquals(2,panel.weather.getMaxLines());
        panel.weather.performClick();
        assertEquals(2,panel.weather.getMaxLines());
    }
    @Test public void timelineFormatting(){
        assertEquals("0:00",Timeline.time(-1));
        assertEquals("4:09",Timeline.time(249999));
        assertEquals("1:00:01",Timeline.time(3601000));
    }
    @Test public void persistentModesAndClearingPause(){
        var c=service.get();
        var player=c.getSessions().get(0).getPlayer();
        Library.prefs(c).edit().putBoolean("pending",true).putBoolean("chatPaused",true).commit();
        player.setShuffleModeEnabled(true);
        player.setRepeatMode(androidx.media3.common.Player.REPEAT_MODE_ALL);
        player.play();
        assertTrue(Library.prefs(c).getBoolean("shuffle",false));
        assertEquals(androidx.media3.common.Player.REPEAT_MODE_ALL,Library.prefs(c).getInt("repeat",-1));
        assertFalse(Library.prefs(c).getBoolean("pending",false));
        assertFalse(Library.prefs(c).getBoolean("chatPaused",false));
    }
    @Test @Config(qualifiers="w1280dp-h800dp-land-mdpi")
    public void tabletSample() throws IOException {Library.prefs(service.get()).edit().putString("language","cs").commit(); render("tablet");}
    private org.robolectric.android.controller.ServiceController<Music> service;
    @Before public void connect(){
        Application app=RuntimeEnvironment.getApplication();
        service=Robolectric.buildService(Music.class).create();
        android.content.ComponentName name=new android.content.ComponentName(app,Music.class);
        android.content.Intent intent=new android.content.Intent("androidx.media3.session.MediaLibraryService").setComponent(name);
        Shadows.shadowOf(app).setComponentNameAndServiceForBindService(name,service.get().onBind(intent));
    }
    @After public void disconnect(){ service.destroy(); }
    @Test public void firstStart(){
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            AlertDialog welcome=ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(welcome.isShowing());
            assertEquals("Povoliť hudbu",welcome.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
            welcome.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            assertFalse(welcome.isShowing());
        }
    }
    @Test @Config(qualifiers="w412dp-h892dp-port-xhdpi")
    public void phone() throws IOException { render("phone"); }
    @Test @Config(qualifiers="w892dp-h412dp-land-xhdpi")
    public void landscape() throws IOException { render("landscape"); }

    private void render(String name) throws IOException {
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean("intro",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            if(name.equals("drive") || name.equals("day") || name.equals("tablet")){
                Dashboard activity=controller.get();
                var panel=new CockpitPanel(activity,name.equals("day"),()->null,event->{});
                activity.setContentView(panel.root);
                panel.showWeather("Brno   18 °C\nPolojasno • pocitově 17 °C\n14:00     19 °C     srážky 10 %\n15:00     19 °C     srážky 15 %\n16:00     17 °C     srážky 20 %\n17:00     16 °C     srážky 30 %\nOpen-Meteo · CC BY 4.0");
                panel.caption.setText(activity.getString(R.string.now_playing)+(panel.quiet()?"":"   /   3 · 16"));
                panel.title.setText("Cesta přes hory");
                panel.detail.setText("Horizont  ·  Na cestě");
                panel.playIcon(true);
                if(!panel.quiet()){
                    panel.favorite(true);
                    panel.heart.setVisibility(View.VISIBLE);
                    panel.nextUp.setText(activity.getString(R.string.next_up,"Za obzorem"));
                    panel.nextUp.setVisibility(View.VISIBLE);
                    if(name.equals("tablet"))panel.weather.performClick();
                }
            }
            View root=controller.get().findViewById(android.R.id.content);
            int w=root.getResources().getDisplayMetrics().widthPixels;
            int h=root.getResources().getDisplayMetrics().heightPixels;
            root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
            root.layout(0,0,w,h);
            Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(bitmap));
            assertTrue(bitmap.getPixel(0,0)!=0);
            try(FileOutputStream file=new FileOutputStream("build/"+name+".png")){
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,file));
            }
        }
    }
    private void songs(){
        var cursor=new org.robolectric.fakes.RoboCursor();
        cursor.setResults(new Object[][]{
            {1L,"A","Band","Blue","Music/"},
            {2L,"B","Band","Red","USB/"}
        });
        Shadows.shadowOf(service.get().getContentResolver()).setCursor(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,cursor);
    }
    @Test public void browse(){
        songs();
        var context=service.get();
        var tracks=Library.scan(context);
        assertEquals(2,tracks.size());
        assertEquals(1,Library.children(context,tracks,"artist").size());
        assertEquals(2,Library.children(context,tracks,"album").size());
        assertEquals("B",Library.children(context,tracks,"dir:USB/").get(0).mediaMetadata.title);
        Library.prefs(context).edit().putStringSet("star",java.util.Collections.singleton(tracks.get(0).mediaId)).commit();
        assertEquals(1,Library.children(context,tracks,"star").size());
        assertEquals("star",Library.children(context,tracks,"root").get(1).mediaId);
    }
    @Test public void spokenAlbumArtistOrNothing() throws Exception {
        songs();
        var music=service.get();
        var all=Library.scan(music);
        // "Ok Google, play Red": the album plays as a whole.
        var album=music.search(all,Rules.clean("Red"));
        assertEquals(1,album.mediaItems.size());
        assertEquals("B",album.mediaItems.get(0).mediaMetadata.title);
        var artist=music.search(all,Rules.clean("BAND"));
        assertEquals(2,artist.mediaItems.size());
        assertNull(music.search(all,"nic takoveho"));
        Library.prefs(music).edit().putString("last","content://media/external/audio/media/2").putLong("position",900).commit();
        songs();
        var resume=music.onSetMediaItems(null,null,java.util.List.of(new androidx.media3.common.MediaItem.Builder()
            .setRequestMetadata(new androidx.media3.common.MediaItem.RequestMetadata.Builder().setSearchQuery("").build()).build()),0,0)
            .get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(1,resume.startIndex);
        assertEquals(900,resume.startPositionMs);
    }
    @Test public void missingTagsStayHidden(){
        var cursor=new org.robolectric.fakes.RoboCursor();
        cursor.setResults(new Object[][]{{3L,"Demo","<unknown>","<unknown>","Music/"}});
        Shadows.shadowOf(service.get().getContentResolver()).setCursor(android.provider.MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,cursor);
        var context=service.get();
        var tracks=Library.scan(context);
        var m=tracks.get(0).mediaMetadata;
        assertNull(m.artist);
        assertNull(m.albumTitle);
        assertEquals("Demo",Library.label(m," · "));
        assertEquals("",Library.byline(context,m));
        var artists=Library.children(context,tracks,"artist");
        assertEquals(1,artists.size());
        assertFalse(artists.get(0).mediaMetadata.title.toString().contains("unknown"));
        assertFalse(artists.get(0).mediaMetadata.title.toString().equals("null"));
    }
    @Test public void restoreQueue() throws Exception {
        songs();
        Library.prefs(service.get()).edit().putString("last","content://media/external/audio/media/2").putLong("position",4250).commit();
        var q=service.get().onPlaybackResumption(null,null).get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(1,q.startIndex);
        assertEquals(4250,q.startPositionMs);
        assertEquals(2,q.mediaItems.size());
    }
    @Test public void forecast() throws Exception {
        var current=new org.json.JSONObject().put("temperature_2m",12).put("apparent_temperature",9).put("weather_code",61);
        var hourly=new org.json.JSONObject()
            .put("time",new org.json.JSONArray(java.util.Arrays.asList("2026-01-03T10:00","2026-01-03T11:00","2026-01-03T12:00","2026-01-03T13:00","2026-01-03T14:00")))
            .put("temperature_2m",new org.json.JSONArray(java.util.Arrays.asList(12,13,14,15,16)))
            .put("precipitation_probability",new org.json.JSONArray(java.util.Arrays.asList(0,20,30,40,50)));
        String result=Weather.format("Test",new org.json.JSONObject().put("current",current).put("hourly",hourly));
        assertTrue(Weather.format("Test",new org.json.JSONObject().put("current",current).put("hourly",hourly),true).contains("Déšť • pocitově 9 °C"));
        assertTrue(result.contains("Dážď • pocitovo 9 °C"));
        assertTrue(result.contains("14:00     16 °C     zrážky 50 %"));
        assertFalse(result.contains("10:00"));
    }
    @Test(expected=org.json.JSONException.class) public void invalidForecast() throws Exception {
        Weather.format("Test",new org.json.JSONObject());
    }
    @Test public void panelFollowsServiceAndFavoriteAfterResume(){
        songs();
        var c=service.get();
        var items=Library.scan(c);
        var player=c.getSessions().get(0).getPlayer();
        Library.prefs(c).edit().putBoolean("intro",true).commit();
        try(var activity=Robolectric.buildActivity(Dashboard.class).setup()){
            player.setMediaItems(items);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            tap(activity.get(),R.string.like);
            assertTrue(Library.prefs(c).getStringSet("star",java.util.Set.of()).contains(items.get(0).mediaId));
            activity.pause().stop();
            player.seekToNextMediaItem();
            activity.restart().start().resume();
            tap(activity.get(),R.string.like);
            assertEquals(2,Library.prefs(c).getStringSet("star",java.util.Set.of()).size());
            tap(activity.get(),R.string.unlike);
            assertEquals(1,Library.prefs(c).getStringSet("star",java.util.Set.of()).size());
        }
    }
    @Test public void queueSelectionPlaysDisplayedTrack(){
        checkQueueSelection(false);
    }
    @Test public void queueRejectsReplacedTrackAtSameIndex(){
        checkQueueSelection(true);
    }
    private void checkQueueSelection(boolean reorder){
        songs();
        var c=service.get();
        var items=Library.scan(c);
        var player=c.getSessions().get(0).getPlayer();
        Library.prefs(c).edit().putBoolean("intro",true).commit();
        try(var activity=Robolectric.buildActivity(Dashboard.class).setup()){
            player.setMediaItems(items,1,0);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            tap(activity.get(),R.string.queue_title);
            AlertDialog queue=ShadowAlertDialog.getLatestAlertDialog();
            var list=queue.getListView();
            assertEquals(1,list.getCheckedItemPosition());
            assertEquals("A · Band",list.getItemAtPosition(0));
            if(reorder)player.moveMediaItem(0,1);
            list.performItemClick(null,0,list.getItemIdAtPosition(0));
            assertFalse(queue.isShowing());
            assertEquals(!reorder,player.getPlayWhenReady());
            assertEquals(items.get(reorder?1:0).mediaId,player.getCurrentMediaItem().mediaId);
        }
    }
    @Test public void mediaControls(){
        songs();
        var player=service.get().getSessions().get(0).getPlayer();
        player.setMediaItems(Library.scan(service.get()));
        player.seekToNextMediaItem();
        assertEquals(1,player.getCurrentMediaItemIndex());
        player.seekToPreviousMediaItem();
        assertEquals(0,player.getCurrentMediaItemIndex());
        player.play();
        assertTrue(player.getPlayWhenReady());
        player.pause();
        assertFalse(player.getPlayWhenReady());
    }
    @Test public void playlistLifecycle(){
        var c=service.get();
        assertTrue(Playlists.create(c," Cesta | 1 "));
        assertFalse(Playlists.create(c,"cesta | 1"));
        assertFalse(Playlists.create(c," "));
        String key="list/Cesta | 1";
        Library.prefs(c).edit().putString("preferred",key).putString("queue",key).commit();
        assertTrue(Playlists.names(c).containsKey(key));
        Playlists.remove(c,key);
        assertFalse(Playlists.names(c).containsKey(key));
        assertFalse(Library.prefs(c).contains("preferred"));
        assertFalse(Library.prefs(c).contains("queue"));
    }
    private ControllerInfo browser(String name,int uid,boolean trusted){
        return ControllerInfo.createTestOnlyControllerInfo(name,-1,uid,0,0,trusted,android.os.Bundle.EMPTY);
    }
    @Test public void frameworkBindDoesNotGrantCatalogAccess(){
        var c=service.get();
        var legacy=browser(ControllerInfo.LEGACY_CONTROLLER_PACKAGE_NAME,-1,false);
        var session=c.onGetSession(legacy);
        assertNotNull(session);
        var initial=c.onConnect(session,legacy);
        assertFalse(initial.availableSessionCommands.contains(SessionCommand.COMMAND_CODE_LIBRARY_GET_LIBRARY_ROOT));
        assertFalse(initial.availableSessionCommands.contains(SessionCommand.COMMAND_CODE_LIBRARY_GET_CHILDREN));
        var external=browser("example.untrusted",android.os.Process.myUid()+42,false);
        assertFalse(c.onConnect(session,external).isAccepted);
    }
    @Test public void permittedBrowsersReceiveCatalogCommands(){
        var c=service.get();
        var session=c.getSessions().get(0);
        int uid=android.os.Process.myUid();
        for(var client:java.util.List.of(browser("sk.cockpit",uid,false),
                browser("com.google.android.projection.gearhead",uid+42,false),
                browser("example.trusted",uid+43,true))){
            var result=c.onConnect(session,client);
            assertTrue(result.isAccepted);
            assertTrue(result.availableSessionCommands.contains(SessionCommand.COMMAND_CODE_LIBRARY_GET_LIBRARY_ROOT));
            assertTrue(result.availableSessionCommands.contains(SessionCommand.COMMAND_CODE_LIBRARY_GET_CHILDREN));
        }
    }
    @Test public void carSelectionPreservesAlbum() throws Exception {
        songs();
        var c=service.get();
        var album=c.onGetChildren(null,null,"album:Red",0,10,null).get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(1,album.value.size());
        songs();
        var q=c.onSetMediaItems(null,null,album.value,0,0).get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(1,q.mediaItems.size());
        assertEquals("B",q.mediaItems.get(0).mediaMetadata.title);
        assertEquals("album:Red",Library.prefs(c).getString("queue",""));
    }
    @Test public void boundedEvents(){
        for(int i=0;i<55;i++) Events.record(service.get(),Events.Event.PAUSE);
        assertEquals(50,Events.history(service.get()).split("\n").length);
    }
    @Test public void externalFolder(){
        var c=service.get();
        var tree=android.net.Uri.parse("content://example.documents/tree/usb");
        var children=android.provider.DocumentsContract.buildChildDocumentsUriUsingTree(tree,"usb");
        var cursor=new org.robolectric.fakes.RoboCursor();
        cursor.setResults(new Object[][]{{"track","Song.flac","audio/flac"},{"note","Readme","text/plain"}});
        Shadows.shadowOf(c.getContentResolver()).setCursor(children,cursor);
        Library.prefs(c).edit().putStringSet("trees",java.util.Collections.singleton(tree.toString())).commit();
        Folders.invalidate();
        var tracks=Folders.read(c);
        assertEquals(1,tracks.size());
        assertEquals("Song.flac",tracks.get(0).mediaMetadata.title);
        Folders.invalidate();
    }
    @Test public void czechLanguage(){
        var app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().putString("language","cs").commit();
        assertEquals("Oblíbené",Playlists.names(app).get("star"));
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            assertEquals("Povolit hudbu",ShadowAlertDialog.getLatestAlertDialog()
                .getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
        }
    }
    @Test public void missingVehicleBlocksResume(){
        assertTrue(Vehicle.accepts(service.get()));
        Library.prefs(service.get()).edit().putString("vehicle","Octavia").commit();
        assertFalse(Vehicle.accepts(service.get()));
    }
    @Test public void playlistMigrationAndCarOrder() throws Exception {
        songs();
        var c=service.get();
        var library=Library.scan(c);
        String a=library.get(0).mediaId,b=library.get(1).mediaId;
        Library.prefs(c).edit().putStringSet("star",java.util.Set.of(a,b)).commit();
        assertEquals(java.util.List.of(a,b),PlaylistStore.ids(c,"star",library));
        PlaylistStore.save(c,"star",java.util.List.of(b,a));
        songs();
        var result=c.onGetChildren(null,null,"star",0,10,null).get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals("B",result.value.get(0).mediaMetadata.title);
        songs();
        var q=c.onSetMediaItems(null,null,result.value,0,0).get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(b,q.mediaItems.get(0).mediaId);
        assertEquals(a,q.mediaItems.get(1).mediaId);
    }
    @Test public void backupMergePreservesOfflineAndNewItems() throws Exception {
        var c=service.get();
        Playlists.create(c,"Výlet");
        String key="list/Výlet";
        var library=java.util.Collections.<androidx.media3.common.MediaItem>emptyList();
        PlaylistStore.save(c,key,java.util.List.of("content://usb/b","content://usb/a"));
        byte[] source=PlaylistStore.backup(c,library);
        Playlists.remove(c,key);
        var decoded=PlaylistStore.decode(new java.io.ByteArrayInputStream(source));
        PlaylistStore.merge(c,library,decoded);
        assertEquals(java.util.List.of("content://usb/b","content://usb/a"),PlaylistStore.ids(c,key,library));
        PlaylistStore.save(c,key,java.util.List.of("content://usb/c","content://usb/a"));
        PlaylistStore.merge(c,library,decoded);
        assertEquals(java.util.List.of("content://usb/c","content://usb/a","content://usb/b"),PlaylistStore.ids(c,key,library));
        assertTrue(PlaylistStore.tracks(c,key,library).isEmpty());
    }
    @Test public void brokenBackupRejected() throws Exception {
        byte[] data=PlaylistStore.backup(service.get(),java.util.Collections.emptyList());
        assertThrows(java.io.IOException.class,()->PlaylistStore.decode(new java.io.ByteArrayInputStream(data,0,data.length-1)));
        assertThrows(java.io.IOException.class,()->PlaylistStore.decode(new java.io.ByteArrayInputStream(java.util.Arrays.copyOf(data,data.length+1))));
    }
    private static void tap(Dashboard activity,int text){
        java.util.ArrayList<View> matches=new java.util.ArrayList<>();
        activity.getWindow().getDecorView().findViewsWithText(matches,activity.getString(text),View.FIND_VIEWS_WITH_TEXT | View.FIND_VIEWS_WITH_CONTENT_DESCRIPTION);
        assertEquals(1,matches.size());
        assertTrue(matches.get(0).performClick());
    }
    @Test public void missingChatDoesNotLaunchBrowser(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard activity=controller.get();
            tap(activity,R.string.talk);
            assertTrue(Events.history(activity).contains("CHAT_MISSING"));
            assertNull(Shadows.shadowOf(activity).getNextStartedActivity());
        }
    }
    private android.content.ComponentName installChatFixture(){
        var app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().putBoolean("intro",true).commit();
        var pm=Shadows.shadowOf(app.getPackageManager());
        var component=new android.content.ComponentName("com.openai.chatgpt","com.openai.chatgpt.TestLauncher");
        pm.addActivityIfNotPresent(component);
        var filter=new android.content.IntentFilter(android.content.Intent.ACTION_MAIN);
        filter.addCategory(android.content.Intent.CATEGORY_LAUNCHER);
        pm.addIntentFilterForActivity(component,filter);
        return component;
    }
    @Test public void chatLaunchUsesOfficialPackage(){
        var component=installChatFixture();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard activity=controller.get();
            tap(activity,R.string.talk);
            android.content.Intent launch=Shadows.shadowOf(activity).getNextStartedActivity();
            assertNotNull(launch);
            assertEquals(component,launch.getComponent());
            assertTrue(Events.history(activity).contains("CHAT_OPEN"));
        }
    }
    private androidx.media3.common.Player startTrip(){
        songs();
        var c=service.get();
        var player=c.getSessions().get(0).getPlayer();
        Library.prefs(c).edit().putBoolean("auto",true).putBoolean("stop",true).commit();
        player.setMediaItems(Library.scan(c),1,5200);
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        player.play();
        return player;
    }
    @Test public void disconnectPausesAndReconnectRestoresOnce(){
        var player=startTrip();
        var c=service.get();
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        assertFalse(player.getPlayWhenReady());
        assertTrue(Library.prefs(c).getBoolean("pending",false));
        assertEquals(5200,Library.prefs(c).getLong("position",-1));
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        assertTrue(player.getPlayWhenReady());
        assertEquals(1,player.getCurrentMediaItemIndex());
        assertFalse(Library.prefs(c).getBoolean("pending",false));
        player.pause();
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        assertFalse(player.getPlayWhenReady());
    }
    @Test public void disabledResumeDoesNotRestart(){
        var player=startTrip();
        var c=service.get();
        Library.prefs(c).edit().putBoolean("auto",false).commit();
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        assertFalse(player.getPlayWhenReady());
        assertFalse(Library.prefs(c).getBoolean("pending",false));
    }
    @Test public void missingOutputTimesOutAndCannotResumeLater(){
        var main=Shadows.shadowOf(android.os.Looper.getMainLooper());
        main.idle();
        var player=startTrip();
        var c=service.get();
        var prefs=Library.prefs(c);
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        prefs.edit().putString("vehicle","Missing").commit();
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        main.idleFor(java.time.Duration.ofSeconds(13));
        assertTrue(Events.history(c).contains("ROUTE_TIMEOUT"));
        assertFalse(prefs.getBoolean("pending",false));
        prefs.edit().remove("vehicle").commit();
        main.idleFor(java.time.Duration.ofSeconds(2));
        assertFalse(player.getPlayWhenReady());
    }
    private void delayedCarOutput(boolean manualPause){
        var main=Shadows.shadowOf(android.os.Looper.getMainLooper());
        main.idle();
        var player=startTrip();
        var c=service.get();
        var output=org.robolectric.shadows.AudioDeviceInfoBuilder.newBuilder()
            .setType(android.media.AudioDeviceInfo.TYPE_BLUETOOTH_A2DP).build();
        var audio=Shadows.shadowOf(c.getSystemService(android.media.AudioManager.class));
        var prefs=Library.prefs(c);
        prefs.edit().putString("vehicle",output.getProductName().toString()).commit();
        assertFalse(Vehicle.accepts(c));
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        main.idleFor(java.time.Duration.ofSeconds(3));
        assertFalse(player.getPlayWhenReady());
        assertTrue(prefs.getBoolean("pending",false));
        if(manualPause){
            player.play();
            player.pause();
        }
        audio.addOutputDevice(output,false);
        assertTrue(Vehicle.accepts(c));
        main.idleFor(java.time.Duration.ofSeconds(1));
        assertEquals(!manualPause,player.getPlayWhenReady());
        assertFalse(prefs.getBoolean("pending",false));
        assertEquals(1,player.getCurrentMediaItemIndex());
        assertEquals(5200,player.getCurrentPosition());
    }
    @Test public void delayedBluetoothResumesSavedTrack(){
        delayedCarOutput(false);
    }
    @Test public void delayedBluetoothRespectsPlayThenPause(){
        delayedCarOutput(true);
    }
    @Test public void delayedBluetoothCannotRestartAfterSecondDisconnect(){
        var main=Shadows.shadowOf(android.os.Looper.getMainLooper());
        main.idle();
        var player=startTrip();
        var c=service.get();
        var prefs=Library.prefs(c);
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        prefs.edit().putString("vehicle","Missing").commit();
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        assertTrue(prefs.getBoolean("pending",false));
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        prefs.edit().remove("vehicle").commit();
        main.idleFor(java.time.Duration.ofSeconds(13));
        assertFalse(player.getPlayWhenReady());
        assertFalse(prefs.getBoolean("pending",false));
        assertFalse(Events.history(c).contains("ROUTE_TIMEOUT"));
    }
    @Test public void manualPauseSurvivesDisconnect(){
        var player=startTrip();
        player.pause();
        service.get().onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        service.get().onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        assertFalse(player.getPlayWhenReady());
    }
    @Test public void chatOpenedAfterDisconnectCancelsPendingResume(){
        installChatFixture();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            var player=startTrip();
            var c=service.get();
            c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
            assertTrue(Library.prefs(c).getBoolean("pending",false));
            tap(controller.get(),R.string.talk);
            c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
            assertFalse(player.getPlayWhenReady());
            assertTrue(Library.prefs(c).getBoolean("chatPaused",false));
            tap(controller.get(),R.string.resume_music);
            assertTrue(player.getPlayWhenReady());
            assertFalse(Library.prefs(c).getBoolean("chatPaused",false));
        }
    }
    @Test public void chatCancelsDelayedRouteAndKeepsManualPlayAvailable(){
        installChatFixture();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            var player=startTrip();
            var c=service.get();
            var prefs=Library.prefs(c);
            c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
            prefs.edit().putString("vehicle","Delayed").commit();
            c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
            tap(controller.get(),R.string.talk);
            assertTrue(prefs.getBoolean("chatPaused",false));
            prefs.edit().remove("vehicle").commit();
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idleFor(java.time.Duration.ofSeconds(2));
            assertFalse(player.getPlayWhenReady());
            assertFalse(prefs.getBoolean("pending",false));
        }
    }
    @Test public void speechIntentPrefersOfflineCzech(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).putBoolean("cz",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard activity=controller.get();
            tap(activity,R.string.voice);
            android.content.Intent launch=Shadows.shadowOf(activity).getNextStartedActivity();
            assertEquals(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH,launch.getAction());
            assertEquals("cs-CZ",launch.getStringExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE));
            assertTrue(launch.getBooleanExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE,false));
        }
    }

    @Test public void localModeNeverStartsExternalRecognizer(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).putBoolean("localVoice",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard a=controller.get();
            tap(a,R.string.voice);
            var request=Shadows.shadowOf(a).getNextStartedActivity();
            assertEquals("android.content.pm.action.REQUEST_PERMISSIONS",request.getAction());
            a.onRequestPermissionsResult(11,new String[]{android.Manifest.permission.RECORD_AUDIO},new int[]{-1});
            assertNull(Shadows.shadowOf(a).getNextStartedActivity());
        }
    }
    @Test public void shortcutsAreLocalAndLimitedToKnownActions(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard a=controller.get();
            var actions=new java.util.ArrayList<String>();
            var voice=new VoiceCommands(a,actions::add);
            var aliases=a.getSharedPreferences("voiceAliases",0);
            aliases.edit().putString("moje cesta","brief").putString("pauza","find:unexpected").commit();
            voice.heard("Moje cesta!");
            voice.heard("Pauza");
            assertEquals(java.util.Arrays.asList("brief","pause"),actions);
        }
    }
    @Test public void departureUsesCzechAndSlovakAndRespectsOrder(){
        assertEquals("brief",Rules.command("Přehled před cestou"));
        assertEquals("brief",Rules.command("Prehľad pred cestou"));
        assertEquals("A. B",Departure.combine(0,"A","B"));
        assertEquals("B. A",Departure.combine(1,"A","B"));
        assertEquals("A",Departure.combine(2,"A","B"));
        assertEquals("B",Departure.combine(3,"A","B"));
    }
    @Test public void departureShowsSavedTripsBeforeReading(){
        Library.prefs(service.get()).edit().putBoolean("intro",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            Dashboard a=controller.get();
            a.getSharedPreferences("trips",0).edit().putString("Brno","{}").commit();
            tap(a,R.string.journeys);
            Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).clickOnItem(3);
            Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
            var list=ShadowAlertDialog.getLatestAlertDialog().getListView();
            assertEquals("Brno",list.getItemAtPosition(1));
        }
    }

    @Test public void recentListsExistingAlbumsAndPlaylistsOnce() throws Exception {
        songs();
        var c=service.get();
        var tracks=Library.scan(c);
        Playlists.create(c,"Trip");
        PlaylistStore.save(c,"list/Trip",java.util.List.of(tracks.get(0).mediaId));
        Recent.played(c,tracks.get(1),"all");
        Recent.played(c,tracks.get(0),"list/Trip");
        Recent.played(c,tracks.get(0),"list/Trip");
        songs();
        var folders=c.onGetChildren(null,null,"recent",0,10,null).get(5,java.util.concurrent.TimeUnit.SECONDS).value;
        assertEquals(3,folders.size());
        assertEquals("list/Trip",folders.get(0).mediaId);
        assertEquals("album:Blue",folders.get(1).mediaId);
        assertTrue(folders.get(1).mediaMetadata.isBrowsable);
        Playlists.remove(c,"list/Trip");
        assertEquals(1,Recent.folders(c,tracks.subList(1,2)).size());
    }
    @Test public void recentKeepsTwelveNewestAlbums(){
        var c=service.get();
        var items=new java.util.ArrayList<androidx.media3.common.MediaItem>();
        for(int i=0;i<15;i++){
            var item=new androidx.media3.common.MediaItem.Builder().setMediaId("song"+i)
                .setMediaMetadata(new androidx.media3.common.MediaMetadata.Builder().setAlbumTitle("album"+i).build()).build();
            items.add(item);
            Recent.played(c,item,"all");
        }
        var result=Recent.folders(c,items);
        assertEquals(12,result.size());
        assertEquals("album:album14",result.get(0).mediaId);
    }
    @Test public void manualOrderSurvivesPlaybackResumption() throws Exception {
        songs();
        var c=service.get();
        var tracks=Library.scan(c);
        PlaylistStore.saveQueue(c,java.util.List.of(tracks.get(1).mediaId,tracks.get(0).mediaId));
        Library.prefs(c).edit().putString("last",tracks.get(0).mediaId).putLong("position",3100).commit();
        songs();
        var q=c.onPlaybackResumption(null,null).get(5,java.util.concurrent.TimeUnit.SECONDS);
        assertEquals(1,q.startIndex);
        assertEquals(3100,q.startPositionMs);
        assertEquals(tracks.get(1).mediaId,q.mediaItems.get(0).mediaId);
    }
    @Test public void editOnlyUpcoming(){moveUpcoming(false);}
    @Test public void rejectMoveAfterTrackChanges(){moveUpcoming(true);}
    private void moveUpcoming(boolean advance){
        songs();
        var c=service.get();
        var items=Library.scan(c);
        items.add(items.get(1).buildUpon().setMediaId("third").build());
        var player=c.getSessions().get(0).getPlayer();
        Library.prefs(c).edit().putBoolean("intro",true).commit();
        try(var activity=Robolectric.buildActivity(Dashboard.class).setup()){
            player.setMediaItems(items,0,500);
            var main=Shadows.shadowOf(android.os.Looper.getMainLooper());
            main.idle();
            tap(activity.get(),R.string.queue_title);
            ShadowAlertDialog.getLatestAlertDialog().getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
            main.idle();
            Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).clickOnItem(1);
            main.idle();
            if(advance)player.seekToDefaultPosition(1);
            Shadows.shadowOf(ShadowAlertDialog.getLatestAlertDialog()).clickOnItem(0);
            main.idle();
            assertEquals(advance?items.get(1).mediaId:"third",player.getMediaItemAt(1).mediaId);
            assertEquals(advance?1:0,player.getCurrentMediaItemIndex());
            assertFalse(player.getPlayWhenReady());
        }
    }
    @Test public void replayGainUnderstandsVorbisAndId3(){
        var vorbis=new androidx.media3.extractor.metadata.vorbis.VorbisComment("REPLAYGAIN_TRACK_GAIN","-6.02 dB");
        var id3=new androidx.media3.extractor.metadata.id3.TextInformationFrame("TXXX","replaygain_track_gain",java.util.List.of("-6,02 db"));
        assertEquals(0.5f,ReplayGain.volume(new androidx.media3.common.Metadata(vorbis)),0.001f);
        assertEquals(0.5f,ReplayGain.volume(new androidx.media3.common.Metadata(id3)),0.001f);
    }
    @Test public void replayGainRejectsBadTagsAndNeverAmplifies(){
        assertEquals(1f,ReplayGain.volume(null),0f);
        for(String tag:new String[]{"","+9 dB","NaN","-9 percent","-6 dB extra"})
            assertEquals(1f,ReplayGain.level(tag),0f);
        assertTrue(ReplayGain.level("-90 dB")>0.06f);
    }

    @Test public void remembersActualProjectionAfterDisconnection(){
        var c=service.get();
        var prefs=Library.prefs(c);
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        assertFalse(prefs.getBoolean("seenProjection",false));
        c.onConnection(CarConnection.CONNECTION_TYPE_PROJECTION);
        c.onConnection(CarConnection.CONNECTION_TYPE_NOT_CONNECTED);
        assertTrue(prefs.getBoolean("seenProjection",false));
    }

    @Test public void markedRecordingResumesAfterChangingTracks(){
        songs();
        var c=service.get();
        var items=Library.scan(c);
        var books=new Bookmarks(c);
        var player=c.getSessions().get(0).getPlayer();
        player.setMediaItems(items,0,32000);
        books.mark(items.get(0).mediaId,32000);
        player.seekToDefaultPosition(1);
        player.seekToDefaultPosition(0);
        Shadows.shadowOf(android.os.Looper.getMainLooper()).idle();
        assertEquals(32000,player.getCurrentPosition());
        assertFalse(books.has(items.get(1).mediaId));
    }
}
