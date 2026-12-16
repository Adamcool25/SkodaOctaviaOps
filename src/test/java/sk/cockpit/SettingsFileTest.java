package sk.cockpit;

import android.content.SharedPreferences;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import java.io.*;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class SettingsFileTest {
    private final SharedPreferences p=Library.prefs(RuntimeEnvironment.getApplication());
    @Test public void exportContainsNoAddressLibraryOrIdentifier() throws Exception {
        p.edit().putString("language","cs").putString("theme","Deň").putBoolean("gain",true)
            .putString("home","private").putString("city","private").putString("last","private")
            .putString("preferred","list/private").putString("vehicle","private").putString("recent","private").commit();
        byte[] file=SettingsFile.encode(p);
        assertFalse(new String(file,"UTF-8").contains("private"));
        assertEquals(Map.of("language","cs","theme","Deň","gain",true),SettingsFile.decode(new ByteArrayInputStream(file)));
    }
    @Test public void invalidRestoreMakesNoPartialChanges(){
        p.edit().putBoolean("gain",false).putString("home","local").commit();
        assertThrows(IllegalArgumentException.class,()->SettingsFile.restore(p,Map.of("gain",true,"home","other")));
        assertFalse(p.getBoolean("gain",true));
        assertEquals("local",p.getString("home",""));
    }
    @Test public void restoreOnlyResetsPortableKeys(){
        p.edit().putString("home","local").putBoolean("gain",true).putBoolean("pending",true).commit();
        SettingsFile.restore(p,Map.of("nightStart",1200,"navigation",2,"cz",true));
        assertFalse(p.contains("pending"));
        assertFalse(p.contains("gain"));
        assertTrue(p.getBoolean("cz",false));
        assertEquals(1200,p.getInt("nightStart",0));
        assertEquals("local",p.getString("home",""));
    }
    @Test public void malformedFileOrOutOfRangeRejected(){
        for(String invalid:new String[]{"{}","{format:'Cockpit settings 1',nightEnd:1440}",
                "{format:'Cockpit settings 1',language:'other'}","{format:'Cockpit settings 1',gain:'true'}",
                "{format:'Cockpit settings 1',home:'no'}"})
            assertThrows(Exception.class,()->SettingsFile.decode(new ByteArrayInputStream(invalid.getBytes())));
        assertThrows(IOException.class,()->SettingsFile.decode(new ByteArrayInputStream(new byte[8193])));
    }
}
