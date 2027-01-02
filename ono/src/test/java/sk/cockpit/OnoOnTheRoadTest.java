package sk.cockpit;

import android.Manifest;
import android.app.Application;
import android.location.Location;
import android.os.SystemClock;
import androidx.car.app.OnDoneCallback;
import androidx.car.app.model.*;
import androidx.car.app.serialization.Bundleable;
import androidx.car.app.testing.TestCarContext;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.io.IOException;
import java.util.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** The 0.25.0 additions: on to the destination, the next pump, prices after no signal, a red light. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
public class OnoOnTheRoadTest {
    private Application app;
    private TestCarContext car;
    private final OnDoneCallback done=new OnDoneCallback(){
        @Override public void onSuccess(Bundleable response){}
        @Override public void onFailure(Bundleable response){}
    };
    /** East along 50° north from 14.0 to the destination at 15.0. */
    private final OnoTrip.Source source=new OnoTrip.Source(){
        @Override public String route(String url,String key){
            return "{\"geometry\":{\"geometry\":{\"coordinates\":[[14.0,50.0],[14.5,50.0],[15.0,50.0]]}}}";
        }
        @Override public String location(String url){return null;}
    };

    @Before public void setup(){
        app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().clear().commit();
        app.getSharedPreferences("fuel-prices",0).edit().clear().commit();
        SystemClock.setCurrentTimeMillis(10_000_000);
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        car=TestCarContext.createCarContext(app);
    }

    private static Location at(double lat,double lon){
        Location fix=new Location("test");
        fix.setLatitude(lat);
        fix.setLongitude(lon);
        fix.setAccuracy(20);
        fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        return fix;
    }
    private static Location driving(double lat,double lon,float course,float speed){
        Location fix=at(lat,lon);
        fix.setBearing(course);
        fix.setSpeed(speed);
        return fix;
    }
    private void destination(){
        OnoTrip.save(app,new OnoShare.Destination(50.0,15.0,"car_fast",List.of()),System.currentTimeMillis());
    }
    private OnoScreen onRoute(){
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.trip=new OnoTrip(app,Runnable::run,Runnable::run,source,()->{});
        screen.stations=Station.parsedForTest(new double[][]{{50.0,14.2},{50.0,14.6}});
        destination();
        Library.prefs(app).edit().putString(OnoTrip.KEY,"test-key").commit();
        screen.fix=at(50,14);
        screen.trip.update(screen.fix);
        screen.update(true);
        return screen;
    }
    private static List<String> titles(OnoScreen screen){
        List<String> titles=new ArrayList<>();
        for(Item item:((PlaceListMapTemplate)screen.onGetTemplate()).getItemList().getItems())
            titles.add(((Row)item).getTitle().toString());
        return titles;
    }

    @Test public void afterAPumpOneTapLeadsOnToTheDestination(){
        OnoScreen screen=onRoute();
        String onward="Pokračovat do cíle";
        assertFalse(titles(screen).contains(onward));
        screen.navigate(screen.listed().all.get(0),false);
        assertEquals(onward,titles(screen).get(0));
        Row row=(Row)((PlaceListMapTemplate)screen.onGetTemplate()).getItemList().getItems().get(0);
        row.getOnClickDelegate().sendClick(done);
        var started=car.getStartCarAppIntents();
        assertEquals("geo:50.0,15.0",started.get(started.size()-1).getDataString());
        assertFalse(titles(screen).contains(onward));
        assertTrue("The route stays for the pumps along it",screen.trip.active());
    }

    @Test public void aNewOrCancelledRouteForgetsTheStop(){
        OnoScreen screen=onRoute();
        screen.navigate(screen.listed().all.get(0),false);
        destination();
        assertFalse(OnoTrip.stopped(app));
        screen.navigate(screen.listed().all.get(0),false);
        OnoTrip.clear(app);
        assertFalse(OnoTrip.stopped(app));
    }

    @Test public void routeRowsSayHowFarTheNextPumpIs(){
        OnoScreen screen=onRoute();
        OnoBoard board=screen.listed();
        String first=OnoScreen.line(app,board,board.all.get(0)).toString();
        String last=OnoScreen.line(app,board,board.all.get(1)).toString();
        // 0.4° of longitude at 50° north is 28.6 km.
        assertTrue(first,first.contains("další ONO za 29 km"));
        assertTrue(last,last.contains("poslední ONO na trase"));
        OnoBoard anywhere=screen.board();
        assertFalse(OnoScreen.line(app,anywhere,anywhere.all.get(0)).toString().contains("ONO"));
    }

    private FuelPrices saved(long time) throws Exception {
        JSONObject data=new JSONObject().put("ČS A",new JSONObject().put("Nafta","37,50"));
        app.getSharedPreferences("fuel-prices",0).edit().putString("stations",data.toString()).putLong("time",time).commit();
        return FuelPrices.saved(app,System.currentTimeMillis(),OnoScreen.PRICES_FRESH,Long.MAX_VALUE);
    }

    @Test public void missingOrOldPricesAreAskedForAgain() throws Exception {
        long now=System.currentTimeMillis();
        assertTrue(OnoScreen.pricesDue(null,now));
        assertTrue(OnoScreen.pricesDue(saved(now-OnoScreen.PRICES_FRESH-1),now));
        FuelPrices fresh=saved(now);
        assertFalse(OnoScreen.pricesDue(fresh,now+60_000));
        assertTrue(OnoScreen.pricesDue(fresh,now+OnoScreen.PRICES_AGAIN+1));
    }

    @Test public void aFailedRetryLeavesTheShownPricesAlone() throws Exception {
        long now=System.currentTimeMillis();
        OnoScreen screen=new OnoScreen(car,null,false);
        FuelPrices shown=saved(now);
        screen.prices=shown;
        screen.pricesArrived(saved(now-OnoScreen.PRICES_FRESH-1));
        assertSame(shown,screen.prices);
        screen.pricesArrived(null);
        assertSame(shown,screen.prices);
        FuelPrices newer=saved(now);
        screen.pricesArrived(newer);
        assertSame(newer,screen.prices);
    }

    @Test public void aRedLightKeepsTheDirection(){
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=Station.parsedForTest(new double[][]{{50.0,14.2}});
        screen.located(driving(50,14.1,270,20));
        SystemClock.sleep(60_000);
        screen.located(driving(50,14.099,0,0));
        assertEquals(270,screen.board().here.heading,0.1);
        assertTrue(screen.board().behind(screen.stations.get(0)));
    }

    @Test public void theDirectionIsForgottenAfterALongStopOrFarAway(){
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=Station.parsedForTest(new double[][]{{50.0,14.2}});
        screen.located(driving(50,14.1,270,20));
        SystemClock.sleep(OnoScreen.HEADING_KEEP+1);
        screen.located(driving(50,14.1,0,0));
        assertTrue(Float.isNaN(screen.board().here.heading));
        screen.located(driving(50,14.1,270,20));
        screen.located(driving(50,14.11,0,1));
        assertTrue(Float.isNaN(screen.board().here.heading));
    }
}
