package sk.cockpit;

import android.graphics.*;
import androidx.car.app.navigation.model.MapWithContentTemplate;
import androidx.car.app.model.*;
import androidx.car.app.testing.TestCarContext;
import androidx.car.app.versioning.CarAppApiLevels;
import java.io.*;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;
import static org.junit.Assert.*;

/** The trial OpenStreetMap view: off by default, and pumps stay in the uncovered area. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class OnoOsmMapTest {
    @Before public void clear(){Library.prefs(RuntimeEnvironment.getApplication()).edit().clear().commit();}

    private static OnoScreen screen(int level){
        TestCarContext car=TestCarContext.createCarContext(RuntimeEnvironment.getApplication());
        car.updateHandshakeInfo(new androidx.car.app.HandshakeInfo("com.google.android.projection.gearhead",level));
        return new OnoScreen(car,null,false);
    }

    @Test public void offByDefaultKeepsTheHostMap(){
        assertTrue(screen(CarAppApiLevels.LEVEL_7).onGetTemplate() instanceof PlaceListMapTemplate);
    }

    @Test public void switchedOnUsesOwnMapOnlyOnNewHosts(){
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean(OnoScreen.OSM,true).commit();
        assertTrue(screen(CarAppApiLevels.LEVEL_7).onGetTemplate() instanceof MapWithContentTemplate);
        assertTrue(screen(CarAppApiLevels.LEVEL_6).onGetTemplate() instanceof PlaceListMapTemplate);
    }

    @Test public void loadedListBuildsWithTheOwnMap() throws Exception {
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean(OnoScreen.OSM,true).commit();
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION);
        OnoScreen screen=screen(CarAppApiLevels.LEVEL_7);
        screen.stations=Station.bundled(RuntimeEnvironment.getApplication(),0,0).stations;
        android.location.Location fix=new android.location.Location("test");
        fix.setLatitude(50.41);
        fix.setLongitude(14.90);
        screen.located(fix);
        screen.update(true);
        var template=(MapWithContentTemplate)screen.onGetTemplate();
        var list=(ListTemplate)template.getContentTemplate();
        assertFalse(list.getSingleList().getItems().isEmpty());
        assertEquals(list.getSingleList().getItems().size(),screen.pins(screen.board()).size());
    }

    @Test public void chosenBaseMapDecidesTheTemplateAndTheTiles(){
        var app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().putString(OnoBaseMap.PREF,"mapy-aerial").commit();
        assertEquals(OnoBaseMap.GOOGLE,OnoBaseMap.current(app)); // no key yet
        Library.prefs(app).edit().putString(OnoTrip.KEY,"test-key").commit();
        assertEquals(OnoBaseMap.MAPY_AERIAL,OnoBaseMap.current(app));
        assertTrue(screen(CarAppApiLevels.LEVEL_7).onGetTemplate() instanceof MapWithContentTemplate);
        var tiles=new OnoTiles(app.getCacheDir(),"test",()->{},OnoBaseMap.MAPY_AERIAL,"test-key");
        assertEquals("https://api.mapy.com/v1/maptiles/aerial/256/9/275/173",tiles.url(9,275,173));
        assertFalse(tiles.darkens());
        assertTrue(tiles.credit().contains("Seznam.cz"));
        tiles.close();
        // The choice wins over the former trial switch.
        Library.prefs(app).edit().putBoolean(OnoScreen.OSM,true).putString(OnoBaseMap.PREF,"google").commit();
        assertTrue(screen(CarAppApiLevels.LEVEL_7).onGetTemplate() instanceof PlaceListMapTemplate);
    }

    @Test public void mapyLogoLiesInTheLowerLeftOfTheUncoveredArea(){
        OnoMapRenderer renderer=new OnoMapRenderer(160);
        renderer.logo=BitmapFactory.decodeResource(RuntimeEnvironment.getApplication().getResources(),R.drawable.ono_mapy_logo);
        Rect area=new Rect(400,0,1190,480);
        RectF box=renderer.logoBox(area);
        assertEquals(30,box.height(),0.01f);
        assertEquals(100,box.width(),0.01f);
        assertTrue(new RectF(area).contains(box));
        Bitmap picture=Bitmap.createBitmap(1190,480,Bitmap.Config.ARGB_8888);
        renderer.draw(new Canvas(picture),1190,480,area,new OnoMapRenderer.Camera(50,15,10),(z,x,y)->null,List.of(),null,Float.NaN,true);
        assertEquals(Color.WHITE,picture.getPixel((int)box.left+1,(int)box.top+1));
    }

    @Test public void framedPumpsStayInsideTheUncoveredArea(){
        OnoMapRenderer renderer=new OnoMapRenderer(160);
        Rect area=new Rect(400,0,1280,720);
        List<double[]> points=List.of(new double[]{50.41,14.90},new double[]{50.45,15.01},new double[]{50.35,14.47});
        var camera=renderer.fit(points,area);
        for(double[] p:points){
            PointF at=renderer.screen(p[0],p[1],camera,area);
            assertTrue(area.contains((int)at.x,(int)at.y));
        }
        var moved=renderer.moved(camera,100,0);
        assertEquals(renderer.screen(50.41,14.90,camera,area).x-100,renderer.screen(50.41,14.90,moved,area).x,0.5f);
    }

    @Test public void overlappingPumpStaysTappable(){
        OnoMapRenderer renderer=new OnoMapRenderer(160);
        Rect area=new Rect(0,0,800,480);
        var camera=new OnoMapRenderer.Camera(50,15,12);
        var pins=List.of(new OnoMapRenderer.Pin(50,15,"36,50","A",false,true),
            new OnoMapRenderer.Pin(50.001,15,"36,90","B",false,false));
        renderer.draw(new Canvas(Bitmap.createBitmap(800,480,Bitmap.Config.ARGB_8888)),800,480,area,camera,(z,x,y)->null,pins,null,Float.NaN,false);
        PointF second=renderer.screen(50.001,15,camera,area);
        assertTrue(renderer.hit(second.x,second.y)>=0);
        assertEquals(-1,renderer.hit(5,5));
    }

    /**
     * Pictures of the map with real pumps, tiles and prices, only when a folder is named in
     * ONO_MAP_PICTURES. The list on the left is a stand-in for the one Android Auto draws.
     */
    @Test public void pictures() throws Exception {
        String folder=System.getenv("ONO_MAP_PICTURES");
        Assume.assumeNotNull(folder);
        var app=RuntimeEnvironment.getApplication();
        List<Station> stations=Station.bundled(app,0,0).stations;
        FuelPrices prices=FuelPrices.load(app,System.currentTimeMillis(),FuelPrices::download);
        double lat=50.4114,lon=14.9032;
        OnoBoard board=new OnoBoard(stations,new OnoBoard.Here(lat,lon,Float.NaN),Set.of(),"Natural 95",prices,Double.NaN,String::compareTo);
        List<Station> top=board.top(6);
        var range=top.stream().filter(s->board.price(s)!=null).mapToDouble(s->OnoBoard.value(board.price(s))).summaryStatistics();
        List<OnoMapRenderer.Pin> pins=new ArrayList<>();
        for(Station s:top)pins.add(new OnoMapRenderer.Pin(s.lat,s.lon,board.price(s),s.name.replace("ČS ",""),false,
            board.price(s)!=null && range.getMin()<range.getMax() && OnoBoard.value(board.price(s))==range.getMin()));
        int width=1280,height=720;
        Rect area=new Rect(440,0,width,height);
        OnoTiles tiles=new OnoTiles(app.getCacheDir(),"trial",()->{});
        for(boolean dark:new boolean[]{false,true}){
            OnoMapRenderer renderer=new OnoMapRenderer(160);
            List<double[]> frame=new ArrayList<>();
            frame.add(new double[]{lat,lon});
            for(Station s:top.subList(0,3))frame.add(new double[]{s.lat,s.lon});
            Bitmap picture=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);
            Canvas canvas=new Canvas(picture);
            renderer.draw(canvas,width,height,area,renderer.fit(frame,area),tiles::load,pins,new double[]{lat,lon},Float.NaN,dark);
            Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
            paint.setColor(0xF2202124);
            canvas.drawRoundRect(new RectF(16,16,424,height-16),20,20,paint);
            paint.setColor(Color.WHITE);
            paint.setTextSize(26);
            canvas.drawText("Seznam (kreslí Android Auto)",40,64,paint);
            int y=130;
            for(Station s:top){
                paint.setTextSize(24);
                canvas.drawText(s.name.length()>28?s.name.substring(0,27)+"…":s.name,40,y,paint);
                paint.setTextSize(20);
                canvas.drawText(String.format(new Locale("cs"),"%.1f km · %s Kč/l",board.km(s),board.price(s)),40,y+30,paint);
                y+=92;
            }
            try(OutputStream out=new FileOutputStream(new File(folder,dark?"ono-osm-noc.png":"ono-osm-den.png"))){
                picture.compress(Bitmap.CompressFormat.PNG,100,out);
            }
        }
        tiles.close();
    }
}
