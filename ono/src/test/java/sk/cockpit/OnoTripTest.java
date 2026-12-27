package sk.cockpit;

import android.content.Context;
import android.location.Location;
import android.os.SystemClock;
import androidx.car.app.model.*;
import androidx.car.app.testing.TestCarContext;
import java.io.IOException;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** The shared trip from the car's point of view: when it asks for a route and what it says. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
public class OnoTripTest {
    private Context app;
    private int requests;
    private IOException failure;
    private String redirect=OnoRouteShareTest.PLACE;

    private final OnoTrip.Source source=new OnoTrip.Source(){
        @Override public String route(String url,String key) throws IOException {
            requests++;
            if(failure!=null)throw failure;
            // East along 50° north from 14.0 to the destination at 15.0.
            return "{\"geometry\":{\"geometry\":{\"coordinates\":[[14.0,50.0],[14.5,50.0],[15.0,50.0]]}}}";
        }
        @Override public String location(String url) throws IOException {
            if(failure!=null)throw failure;
            return redirect;
        }
    };

    @Before public void clear(){
        app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().clear().commit();
        SystemClock.setCurrentTimeMillis(10_000_000);
    }

    private OnoTrip trip(){return new OnoTrip(app,Runnable::run,Runnable::run,source,()->{});}
    private void destination(){
        OnoTrip.save(app,new OnoShare.Destination(50.0,15.0,"car_fast",List.of()),System.currentTimeMillis());
    }
    private void key(){Library.prefs(app).edit().putString(OnoTrip.KEY,"test-key").commit();}
    private static Location at(double lat,double lon){
        Location fix=new Location("test");
        fix.setLatitude(lat);
        fix.setLongitude(lon);
        fix.setElapsedRealtimeNanos(SystemClock.elapsedRealtimeNanos());
        return fix;
    }

    @Test public void withoutKeyNothingIsSent(){
        destination();
        OnoTrip trip=trip();
        trip.update(at(50,14));
        assertEquals(OnoTrip.State.NO_KEY,trip.state());
        assertEquals(0,requests);
    }

    @Test public void asksOnceAndFollowsTheCar(){
        destination();
        key();
        OnoTrip trip=trip();
        trip.update(at(50,14));
        trip.update(at(50,14.5));
        assertEquals(OnoTrip.State.READY,trip.state());
        assertEquals(35.8,trip.left(),0.3);
        assertEquals(1,requests);
    }

    @Test public void leavingTheRouteAsksAgainAtMostOnceAMinute(){
        destination();
        key();
        OnoTrip trip=trip();
        trip.update(at(50,14));
        trip.update(at(50.1,14.2));
        assertEquals(1,requests);
        SystemClock.sleep(OnoTrip.RETRY+1);
        trip.update(at(50.1,14.2));
        assertEquals(2,requests);
    }

    @Test public void arrivalDropsTheDestination(){
        destination();
        key();
        OnoTrip trip=trip();
        trip.update(at(50,14));
        trip.update(at(50,14.999));
        assertEquals(OnoTrip.State.NONE,trip.state());
        assertFalse(trip.active());
    }

    @Test public void refusedKeyAndNoInternetAreToldApart(){
        destination();
        key();
        failure=new OnoRoute.BadKey();
        OnoTrip trip=trip();
        trip.update(at(50,14));
        assertEquals(OnoTrip.State.BAD_KEY,trip.state());
        failure=new IOException("offline");
        trip.retry();
        trip.update(at(50,14));
        assertEquals(OnoTrip.State.FAILED,trip.state());
    }

    @Test public void linkSharedOfflineIsOpenedLater(){
        OnoTrip.saveLink(app,"https://mapy.com/s/a");
        failure=new IOException("offline");
        OnoTrip trip=trip();
        trip.update(at(50,14));
        assertEquals(OnoTrip.State.LINK_WAITING,trip.state());
        assertTrue(trip.active());
        failure=null;
        trip.retry();
        trip.update(at(50,14));
        assertEquals(14.4014668,OnoTrip.saved(app,System.currentTimeMillis()).lon,0.0000001);
    }

    @Test public void carListShowsRoadKilometresAndKeepsAPassedPumpRow(){
        org.robolectric.Shadows.shadowOf(RuntimeEnvironment.getApplication()).grantPermissions(android.Manifest.permission.ACCESS_FINE_LOCATION);
        OnoScreen screen=new OnoScreen(TestCarContext.createCarContext(RuntimeEnvironment.getApplication()),null,false);
        screen.trip=trip();
        screen.stations=Station.parsedForTest(new double[][]{{50.0,14.2},{50.0,14.6},{50.5,14.3}});
        destination();
        key();
        screen.fix=at(50,14);
        screen.trip.update(screen.fix);
        screen.update(true);
        ItemList list=((PlaceListMapTemplate)screen.onGetTemplate()).getItemList();
        // Two pumps on the route, nearest first, and the row for the trip; the third is 55 km aside.
        assertEquals(3,list.getItems().size());
        assertEquals(14.3,screen.listed().km(screen.listed().top(6).get(0)),0.2);
        assertEquals("Trasa z Mapy.com",((Row)list.getItems().get(2)).getTitle().toString());
        Station nearest=screen.listed().top(6).get(0);
        Pane pane=((PaneTemplate)new OnoPages.Detail(TestCarContext.createCarContext(RuntimeEnvironment.getApplication()),
            RuntimeEnvironment.getApplication(),screen,nearest).onGetTemplate()).getPane();
        assertEquals(RuntimeEnvironment.getApplication().getString(R.string.ono_distance_route),
            pane.getRows().get(1).getTitle().toString());
        screen.fix=at(50,14.3);
        screen.trip.update(screen.fix);
        for(int i=0;i<4;i++)screen.update(false);
        assertEquals(1,screen.listed().all.size());
    }
}
