package sk.cockpit;

import android.Manifest;
import android.app.Application;
import android.content.Intent;
import android.location.Location;
import androidx.car.app.CarContext;
import androidx.car.app.OnDoneCallback;
import androidx.car.app.model.*;
import androidx.car.app.serialization.Bundleable;
import androidx.car.app.testing.TestCarContext;
import androidx.car.app.hardware.info.EnergyProfile;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.io.IOException;
import java.util.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** What the driver sees and touches in Cockpit ONO on the car screen. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
public class OnoDriverTest {
    private Application app;
    private List<Station> points;
    private final OnDoneCallback done=new OnDoneCallback(){
        @Override public void onSuccess(Bundleable response){}
        @Override public void onFailure(Bundleable response){}
    };

    @Before public void setup() throws Exception {
        app=RuntimeEnvironment.getApplication();
        points=Station.bundled(app,0,0).stations;
        Library.prefs(app).edit().clear().commit();
    }

    private static Location at(double lat,double lon,float heading,float speed){
        Location fix=new Location("test");
        fix.setLatitude(lat);
        fix.setLongitude(lon);
        fix.setAccuracy(20);
        fix.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        if(!Float.isNaN(heading)){fix.setBearing(heading);fix.setSpeed(speed);}
        return fix;
    }
    private OnoBoard board(OnoBoard.Here here,Set<String> stars,FuelPrices prices,double range){
        return new OnoBoard(points,here,stars,"Nafta",prices,range,String::compareTo);
    }

    @Test public void serviceStartsSession(){
        var controller=Robolectric.buildService(OnoService.class).create();
        try{
            assertNotNull(controller.get().createHostValidator());
            assertNotNull(controller.get().onCreateSession());
        }finally{controller.destroy();}
    }

    @Test public void standingCarGetsNearestFirst(){
        Station a=points.get(7);
        var board=board(new OnoBoard.Here(a.lat+0.01,a.lon,Float.NaN),Set.of(),null,Double.NaN);
        assertEquals(a,board.all.get(0));
        for(int i=1;i<board.all.size();i++)assertTrue(board.km(board.all.get(i-1))<=board.km(board.all.get(i)));
        assertFalse(board.behind(a));
    }

    @Test public void movingCarPrefersPumpsAhead(){
        Station a=points.get(3);
        // 3 km north of the pump: driving south it is ahead, driving north it is behind.
        double lat=a.lat+0.027;
        var south=board(new OnoBoard.Here(lat,a.lon,180),Set.of(),null,Double.NaN);
        var north=board(new OnoBoard.Here(lat,a.lon,0),Set.of(),null,Double.NaN);
        assertFalse(south.behind(a));
        assertTrue(north.behind(a));
        assertEquals(north.km(a)*2+4,north.score(a),1e-9);
        assertEquals(a,south.all.get(0));
        for(int i=1;i<north.all.size();i++)assertTrue(north.score(north.all.get(i-1))<=north.score(north.all.get(i)));
        // Close pumps count as near whatever the direction.
        var close=board(new OnoBoard.Here(a.lat+0.009,a.lon,0),Set.of(),null,Double.NaN);
        assertFalse(close.behind(a));
        assertEquals(OnoBoard.Here.of(at(1,2,90,3)).heading,Float.NaN,0);
        assertEquals(90,OnoBoard.Here.of(at(1,2,90,20)).heading,0);
    }

    @Test public void rangeMovesUnreachablePumpsDown(){
        Station a=points.get(0);
        var board=board(new OnoBoard.Here(a.lat+0.05,a.lon,Float.NaN),Set.of(),null,4);
        assertTrue(board.far(a));
        Station last=board.all.get(board.all.size()-1);
        assertTrue(board.far(last));
        var full=board(new OnoBoard.Here(a.lat+0.05,a.lon,Float.NaN),Set.of(),null,Double.NaN);
        assertFalse(full.far(a));
    }

    @Test public void noPositionIsAlphabetical(){
        var board=board(null,Set.of(points.get(4).name),null,Double.NaN);
        for(int i=1;i<board.all.size();i++)assertTrue(board.all.get(i-1).name.compareTo(board.all.get(i).name)<=0);
        assertTrue(Double.isNaN(board.km(points.get(0))));
        assertEquals(List.of(points.get(4)),board.favorites());
    }

    @Test public void sharedPriceOnceAndExceptionsInColour() throws Exception {
        JSONObject data=new JSONObject();
        for(int i=0;i<5;i++)data.put(points.get(i).name,new JSONObject().put("Nafta",i==3?"36,90":i==2?"34,90":"35,50").put("AdBlue","19,90"));
        app.getSharedPreferences("fuel-prices",0).edit().putString("stations",data.toString()).putLong("time",1000).commit();
        FuelPrices saved=FuelPrices.load(app,2000,url->{throw new IOException();});
        var board=board(new OnoBoard.Here(points.get(0).lat,points.get(0).lon,Float.NaN),Set.of(),saved,Double.NaN);
        assertEquals("35,50",board.common());
        assertTrue(board.summary(app).startsWith("Nafta 35,50 Kč/l"));
        assertTrue(board.summary(app).contains("uložená"));
        assertNull(board.exception(points.get(0)));
        assertEquals("36,90",board.exception(points.get(3)));
        assertTrue(board.compareToCommon(points.get(2))<0);
        assertTrue(OnoScreen.line(app,board,points.get(3)).toString().contains("36,90"));
        assertTrue(OnoScreen.line(app,board,points.get(10)).toString().contains("nezjištěna"));
        assertEquals("19,90",OnoBoard.commonPrice(saved,"AdBlue"));
        // Saved prices younger than the limit are shown as current, not as a fallback.
        assertFalse(FuelPrices.saved(app,2000,60000).stale);
        assertTrue(FuelPrices.saved(app,2000,10).stale);
        assertNull(FuelPrices.saved(app,1000+25L*3600*1000,60000));
    }

    @Test public void distancesReadWell(){
        assertEquals(Distance.UNIT_METERS,OnoScreen.distance(0.423).getDisplayUnit());
        assertEquals(420,OnoScreen.distance(0.423).getDisplayDistance(),0);
        assertEquals(Distance.UNIT_KILOMETERS_P1,OnoScreen.distance(3.46).getDisplayUnit());
        assertEquals(3.5,OnoScreen.distance(3.46).getDisplayDistance(),1e-9);
        assertEquals(13,OnoScreen.distance(12.6).getDisplayDistance(),0);
    }

    @Test public void carFuelTypeChoosesTheFuel(){
        assertEquals("Nafta",OnoBoard.fuelOf(List.of(EnergyProfile.FUEL_TYPE_DIESEL_1)));
        assertEquals("Natural 95",OnoBoard.fuelOf(List.of(EnergyProfile.FUEL_TYPE_UNLEADED,EnergyProfile.FUEL_TYPE_LPG)));
        assertEquals("LPG",OnoBoard.fuelOf(List.of(EnergyProfile.FUEL_TYPE_LPG)));
        assertNull(OnoBoard.fuelOf(List.of(EnergyProfile.FUEL_TYPE_ELECTRIC)));
        assertNull(OnoBoard.fuelOf(null));
    }

    @Test public void onePumpTapStartsNavigation(){
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION,Manifest.permission.ACCESS_COARSE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        assertTrue(((PlaceListMapTemplate)screen.onGetTemplate()).isLoading());
        screen.stations=points;
        Station near=points.get(5);
        screen.located(at(near.lat+0.002,near.lon,Float.NaN,0));
        var template=(PlaceListMapTemplate)screen.onGetTemplate();
        assertFalse(template.isLoading());
        assertTrue(template.isCurrentLocationEnabled());
        assertNotNull(template.getActionStrip());
        List<Item> rows=template.getItemList().getItems();
        assertFalse(rows.isEmpty());
        Row first=(Row)rows.get(0);
        assertEquals(near.name,first.getTitle().toString());
        assertEquals("One line per pump keeps the list short",1,first.getTexts().size());
        assertNotNull(first.getMetadata().getPlace());
        // 0.19.1: the tap offers navigation in the detail; one more tap on Navigovat starts it.
        assertTrue(first.isBrowsable());
        first.getOnClickDelegate().sendClick(done);
        assertTrue(car.getStartCarAppIntents().isEmpty());
        var detail=new OnoPages.Detail(car,app,screen,near);
        Action go=((PaneTemplate)detail.onGetTemplate()).getPane().getActions().get(0);
        go.getOnClickDelegate().sendClick(done);
        List<Intent> started=car.getStartCarAppIntents();
        assertEquals(1,started.size());
        assertEquals(CarContext.ACTION_NAVIGATE,started.get(0).getAction());
        assertEquals("geo:"+near.coordinates(),started.get(0).getDataString());
        assertNull(started.get(0).getComponent());
    }

    @Test public void listKeepsOrderWhileDrivingUntilTheBestPumpChanges(){
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=points;
        Station a=points.get(5);
        screen.located(at(a.lat+0.002,a.lon,Float.NaN,0));
        List<String> order=titles((PlaceListMapTemplate)screen.onGetTemplate());
        // A small move changes distances only; the rows stay, so the host counts a refresh.
        screen.located(at(a.lat+0.004,a.lon,Float.NaN,0));
        assertEquals(order,titles((PlaceListMapTemplate)screen.onGetTemplate()));
        // Another pump becomes the best one: the list follows, but only a few times per visit.
        Station b=points.get(20);
        screen.located(at(b.lat,b.lon+0.001,Float.NaN,0));
        assertEquals(b.name,titles((PlaceListMapTemplate)screen.onGetTemplate()).get(0));
        screen.located(at(a.lat,a.lon,Float.NaN,0));
        assertEquals(a.name,titles((PlaceListMapTemplate)screen.onGetTemplate()).get(0));
        screen.located(at(b.lat,b.lon,Float.NaN,0));
        assertEquals("No reorder left in this visit",a.name,titles((PlaceListMapTemplate)screen.onGetTemplate()).get(0));
        // The driver's refresh is free, so it reorders.
        screen.driverRefresh();
        assertEquals(b.name,titles((PlaceListMapTemplate)screen.onGetTemplate()).get(0));
    }
    private static List<String> titles(PlaceListMapTemplate template){
        List<String> list=new ArrayList<>();
        for(Item item:template.getItemList().getItems())list.add(((Row)item).getTitle().toString());
        return list;
    }

    @Test public void withoutLocationTheDriverCanStillReachEveryPump(){
        TestCarContext car=TestCarContext.createCarContext(app);
        Library.prefs(app).edit().putStringSet("onoStars",Set.of(points.get(2).name)).commit();
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=points;
        var template=(PlaceListMapTemplate)screen.onGetTemplate();
        assertFalse(template.isCurrentLocationEnabled());
        List<Item> rows=template.getItemList().getItems();
        assertEquals("Povolit polohu",((Row)rows.get(0)).getTitle().toString());
        assertEquals("★ "+points.get(2).name,((Row)rows.get(1)).getTitle().toString());
        for(Item item:rows)assertTrue(((Row)item).isBrowsable());
    }

    @Test public void rangeAndLowFuelInTitle(){
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=points;
        screen.located(at(points.get(1).lat,points.get(1).lon,Float.NaN,0));
        screen.car.rangeKm=42;
        assertTrue(screen.onGetTemplate() instanceof PlaceListMapTemplate);
        assertTrue(screen.title(screen.board()).toString().contains("dojezd"));
        screen.car.low=true;
        assertTrue(screen.title(screen.board()).toString().contains("Málo paliva"));
    }

    @Test public void fuelChoiceInTheCar(){
        TestCarContext car=TestCarContext.createCarContext(app);
        var screens=car.getCarService(androidx.car.app.testing.TestScreenManager.class);
        OnoScreen home=new OnoScreen(car,null,false);
        screens.push(home);
        var page=new OnoPages.Fuel(car,app,null,"Nafta");
        screens.push(page);
        var template=(ListTemplate)page.onGetTemplate();
        assertEquals(0,template.getSingleList().getSelectedIndex());
        assertTrue(OnoPages.Fuel.choices(null,"Nafta").contains("AdBlue"));
        template.getSingleList().getOnSelectedDelegate().sendSelected(5,done);
        assertEquals(OnoPages.Fuel.choices(null,"Nafta").get(5),Library.prefs(app).getString("onoProduct",null));
        // One tap chooses and returns to the pumps.
        assertSame(home,screens.getTop());
        assertEquals(OnoPages.Fuel.choices(null,"Nafta").get(5),home.product());
    }

    @Test public void detailNavigatesAndStars(){
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_COARSE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen home=new OnoScreen(car,null,false);
        home.stations=points;
        Station s=points.get(9);
        home.located(at(s.lat+0.03,s.lon,Float.NaN,0));
        var detail=new OnoPages.Detail(car,app,home,s);
        var pane=((PaneTemplate)detail.onGetTemplate()).getPane();
        assertEquals(2,pane.getActions().size());
        assertEquals(2,pane.getRows().size());
        pane.getActions().get(0).getOnClickDelegate().sendClick(done);
        assertEquals("geo:"+s.coordinates(),car.getStartCarAppIntents().get(0).getDataString());
        pane.getActions().get(1).getOnClickDelegate().sendClick(done);
        assertTrue(Library.prefs(app).getStringSet("onoStars",Set.of()).contains(s.name));
        var all=(ListTemplate)new OnoPages.All(car,app,home).onGetTemplate();
        assertFalse(all.getSingleList().getItems().isEmpty());
        var stars=(PlaceListMapTemplate)new OnoPages.Favorites(car,app,home).onGetTemplate();
        assertEquals("★ "+s.name,((Row)stars.getItemList().getItems().get(0)).getTitle().toString());
    }
}
