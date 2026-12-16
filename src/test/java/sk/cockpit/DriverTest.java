package sk.cockpit;

import android.content.Context;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class DriverTest {
    private final Context c=RuntimeEnvironment.getApplication();

    @Test public void nightCrossesMidnightAndStopsAtEnd(){
        assertFalse(NightSchedule.active(1200,360,1199));
        assertTrue(NightSchedule.active(1200,360,1200));
        assertTrue(NightSchedule.active(1200,360,0));
        assertTrue(NightSchedule.active(1200,360,359));
        assertFalse(NightSchedule.active(1200,360,360));
    }
    @Test public void daytimeAndEmptyRange(){
        assertTrue(NightSchedule.active(50,90,60));
        assertFalse(NightSchedule.active(50,90,90));
        assertFalse(NightSchedule.active(5,5,5));
    }
    @Test public void profilesKeepOnlyPersonalPreferencesSeparate(){
        var prefs=Library.prefs(c);
        prefs.edit().putString("language","cs").putString("theme","Deň").putBoolean("gain",true)
            .putInt("nightStart",1340).putString("preferred","star").putString("city","Brno")
            .putBoolean("pending",true).commit();
        var drivers=new DriverProfiles(c);
        assertTrue(drivers.create("B"));
        assertFalse(prefs.contains("language"));
        assertFalse(prefs.contains("pending"));
        assertEquals("Brno",prefs.getString("city",""));
        prefs.edit().putString("language","sk").putBoolean("shuffle",true).commit();
        drivers.select("");
        assertEquals("cs",prefs.getString("language",""));
        assertEquals("Deň",prefs.getString("theme",""));
        assertEquals("star",prefs.getString("preferred",""));
        assertEquals(1340,prefs.getInt("nightStart",0));
        assertTrue(prefs.getBoolean("gain",false));
        drivers=new DriverProfiles(c);
        drivers.select("B");
        assertTrue(prefs.getBoolean("shuffle",false));
        assertEquals("sk",prefs.getString("language",""));
        assertFalse(prefs.getBoolean("gain",false));
    }
    @Test public void profilesRejectDuplicatesAndProtectActiveDriver(){
        var drivers=new DriverProfiles(c);
        assertFalse(drivers.create(" "));
        assertFalse(drivers.create("A/B"));
        assertTrue(drivers.create("Driver"));
        assertFalse(drivers.create(" DRIVER "));
        drivers.remove("Driver");
        assertEquals(2,drivers.names().size());
        drivers.select("");
        drivers.remove("Driver");
        assertEquals(1,drivers.names().size());
    }
    @Test public void deletedPlaylistIsNotRestored(){
        Playlists.create(c,"Jazz");
        Library.prefs(c).edit().putString("preferred","list/Jazz").commit();
        var drivers=new DriverProfiles(c);
        drivers.create("B");
        Playlists.remove(c,"list/Jazz");
        drivers.select("");
        assertFalse(Library.prefs(c).contains("preferred"));
    }
    @Test public void nightPreservesProjection(){
        var before=new CockpitPanel(c,true,()->null,event->{});
        before.connection(true);
        var after=new CockpitPanel(c,false,()->null,event->{},true);
        after.restoreDisplay(before);
        assertTrue(after.quiet());
        after.changeMode();
        assertTrue(after.quiet());
        assertTrue(after.root.getChildAt(0).getAlpha()<1f);
    }
}
