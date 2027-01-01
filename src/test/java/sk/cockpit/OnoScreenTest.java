package sk.cockpit;

import android.content.Context;
import android.content.Intent;
import androidx.car.app.CarAppService;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.w3c.dom.Element;
import static org.junit.Assert.*;

/** The music package keeps no car app; Cockpit ONO lives in its own package (tests in ono/src/test). */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class OnoScreenTest {
    @Test public void twoSeparatePackages() throws Exception {
        // Android Auto shows one entry per package, so a car app here would hide the music entry.
        Context c=RuntimeEnvironment.getApplication();
        var pm=c.getPackageManager();
        assertTrue(pm.queryIntentServices(new Intent("androidx.car.app.CarAppService").setPackage(c.getPackageName()),0).isEmpty());
        assertEquals(Music.class.getName(),pm.resolveService(new Intent("android.media.browse.MediaBrowserService")
            .setPackage(c.getPackageName()),0).serviceInfo.name);
        var ono=javax.xml.parsers.DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(new java.io.File("ono/src/main/AndroidManifest.xml"));
        var services=ono.getElementsByTagName("service");
        assertEquals(1,services.getLength());
        var service=(Element)services.item(0);
        assertEquals(".OnoService",service.getAttribute("android:name"));
        assertEquals("true",service.getAttribute("android:exported"));
        assertEquals(CarAppService.CATEGORY_POI_APP,((Element)service.getElementsByTagName("category").item(0)).getAttribute("android:name"));
        // The visible name comes from a string; the Play package id (0.22.0) is permanent after the first upload.
        assertEquals("@string/ono_app_name",((Element)ono.getElementsByTagName("application").item(0)).getAttribute("android:label"));
        var permissions=new java.util.HashSet<String>();
        var uses=ono.getElementsByTagName("uses-permission");
        for(int i=0;i<uses.getLength();i++)permissions.add(((Element)uses.item(i)).getAttribute("android:name"));
        assertTrue("The host draws the map only with this permission",permissions.contains("androidx.car.app.MAP_TEMPLATES"));
        assertTrue(permissions.contains("android.permission.ACCESS_FINE_LOCATION"));
        var gradle=new String(java.nio.file.Files.readAllBytes(java.nio.file.Paths.get("ono/build.gradle")));
        assertTrue(gradle.contains("applicationId \"sk.cockpit.pumpy\""));
    }
}
