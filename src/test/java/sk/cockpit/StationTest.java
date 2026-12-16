package sk.cockpit;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import android.net.Uri;
import java.io.IOException;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class StationTest {
    @Test public void offlineDirectoryIsUsableWithoutNetwork() throws Exception {
        var app=RuntimeEnvironment.getApplication();
        var prague=Station.bundled(app,50.08,14.43);
        var brno=Station.bundled(app,49.19,16.61);
        assertTrue(prague.stations.size()>=35);
        assertTrue(prague.stations.get(0).km(50.08,14.43)<25);
        assertTrue(brno.stations.get(0).km(49.19,16.61)<25);
        assertNotEquals(prague.stations.get(0).coordinates(),brno.stations.get(0).coordinates());
        assertTrue(prague.fetched>0);
        double previous=0;
        for(var station:prague.stations){
            double km=station.km(50.08,14.43);
            assertTrue(km>=previous);
            previous=km;
        }
    }

    private static final String DATA="""
        {"elements":[
          {"lat":50.1,"lon":14.4,"tags":{"amenity":"fuel","name":"Tank ONO","addr:city":"Test Praha"}},
          {"lat":50.10001,"lon":14.4,"tags":{"amenity":"fuel","brand":"ONO"}},
          {"center":{"lat":49.2,"lon":16.6},"tags":{"amenity":"fuel","operator":"TANK-ONO s.r.o.","addr:street":"Test Brno"}},
          {"lat":50.09,"lon":14.4,"tags":{"amenity":"fuel","name":"Jiná firma"}},
          {"lat":48.9,"lon":14.4,"tags":{"amenity":"shop","name":"Tank ONO"}},
          {"tags":{"amenity":"fuel","name":"Tank ONO"}}]}
        """;

    @Test public void nearestIsCalculatedLocally() throws Exception {
        var c=RuntimeEnvironment.getApplication();
        var prague=Station.nearest(c,50.09,14.4,1000,()->DATA);
        assertEquals(2,prague.stations.size());
        assertEquals("Test Praha",prague.stations.get(0).name);
        assertEquals(1.112,prague.stations.get(0).km(50.09,14.4),0.002);
        var brno=Station.nearest(c,49.19,16.6,2000,()->{throw new AssertionError("Cache missed");});
        assertEquals("Test Brno",brno.stations.get(0).name);
        assertFalse(brno.stale);
        assertEquals(1000,brno.fetched);
    }
    @Test public void staleCacheIsLabeled() throws Exception {
        var c=RuntimeEnvironment.getApplication();
        Station.nearest(c,50,14,1000,()->DATA);
        var stale=Station.nearest(c,50,14,90000000,()->{throw new IOException();});
        assertTrue(stale.stale);
        assertEquals(1000,stale.fetched);
    }
    @Test public void missingDataIsNotPresentedAsResults(){
        assertThrows(org.json.JSONException.class,()->Station.parse("{\"elements\":[]}"));
        assertThrows(org.json.JSONException.class,()->Station.parse("{\"remark\":\"timeout\",\"elements\":[]}"));
        assertThrows(IOException.class,()->Station.nearest(RuntimeEnvironment.getApplication(),50,14,1000,()->{throw new IOException();}));
    }
    @Test public void officialPageOnly(){
        assertTrue(FuelActivity.official(Uri.parse(FuelActivity.PRICES)));
        assertFalse(FuelActivity.official(Uri.parse("https://www.tank-ono.cz.example.com/")));
        assertFalse(FuelActivity.official(Uri.parse("http://www.tank-ono.cz/")));
        assertFalse(FuelActivity.official(Uri.parse("file:///etc/hosts")));
    }
    @Test public void speech(){
        assertEquals("prices",Rules.command("Ceník Tank ONO"));
        assertEquals("fuel",Rules.command("Kde je najbližší Tankono?"));
    }
    @Test public void mapsWithoutPermission(){
        try(var controller=Robolectric.buildActivity(FuelActivity.class).setup()){
            var activity=controller.get();
            activity.onRequestPermissionsResult(9,new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},new int[]{-1});
            java.util.ArrayList<android.view.View> matches=new java.util.ArrayList<>();
            activity.getWindow().getDecorView().findViewsWithText(matches,activity.getString(R.string.fuel_map),1);
            assertEquals(1,matches.size());
            matches.get(0).performClick();
            assertEquals(FuelActivity.MAP,Shadows.shadowOf(activity).getNextStartedActivity().getDataString());
        }
    }
    @Test @Config(qualifiers="w412dp-h892dp-port-xhdpi")
    @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    public void czechStationScreen() throws Exception {
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putString("language","cs").commit();
        try(var controller=Robolectric.buildActivity(FuelActivity.class).setup()){
            var activity=controller.get();
            android.view.View root=activity.findViewById(android.R.id.content);
            int w=root.getResources().getDisplayMetrics().widthPixels;
            int h=root.getResources().getDisplayMetrics().heightPixels;
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w,android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h,android.view.View.MeasureSpec.EXACTLY));
            root.layout(0,0,w,h);
            var image=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
            root.draw(new android.graphics.Canvas(image));
            try(var file=new java.io.FileOutputStream("build/fuel.png")){
                assertTrue(image.compress(android.graphics.Bitmap.CompressFormat.PNG,100,file));
            }
            assertEquals("Otevřít ceník TANK ONO",activity.getString(R.string.prices));
        }
    }
    @Test public void navigationKeepsAddressesInOneParameter(){
        String target="Česká 10 & x=1";
        assertEquals(target,Navigation.destination(1,target,false).getData().getQueryParameter("q"));
        assertEquals("com.waze",Navigation.destination(1,target,false).getPackage());
        assertEquals("cz.seznam.mapy",Navigation.destination(2,target,false).getPackage());
        assertEquals("50.0,14.4",Navigation.destination(1,"50.0,14.4",true).getData().getQueryParameter("ll"));
        assertEquals("google.navigation",Navigation.destination(0,target,false).getScheme());
    }
    @Test public void selectedFuelAndFavoriteCountSurviveReopen(){
        var app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().putString("onoProduct","LPG").putStringSet("onoStars",java.util.Set.of("Praha")).commit();
        try(var controller=Robolectric.buildActivity(FuelActivity.class).setup()){
            var root=controller.get().getWindow().getDecorView();
            var matches=new java.util.ArrayList<android.view.View>();
            root.findViewsWithText(matches,"LPG",1);
            root.findViewsWithText(matches,"★",1);
            assertEquals(2,matches.size());
            assertTrue(((android.widget.Button)matches.get(1)).getText().toString().endsWith("1"));
        }
    }
}
