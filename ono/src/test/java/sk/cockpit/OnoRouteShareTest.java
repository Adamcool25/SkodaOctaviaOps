package sk.cockpit;

import java.io.IOException;
import java.util.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

/** A route or place shared from Mapy.com, and the pumps along the route to it. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
public class OnoRouteShareTest {
    /** Redirect of the public example https://mapy.com/s/ceroveduco (Plzeň to Prague Castle). */
    static final String ROUTE="https://mapy.com/cs/zakladni?planovani-trasy&rc=9eCQSxW0179gykhxXy1M&rs=coor&rs=coor&ri=&ri=&mrp=%7B%22c%22%3A111%2C%22dt%22%3A%22%22%2C%22d%22%3Atrue%7D&x=13.89&y=49.90&z=9";
    static final String PLACE="https://mapy.com/en/zakladni?source=base&id=1916001&x=14.4014668&y=50.0907829&z=16";

    @Test public void findsTheLinkInSharedText(){
        assertEquals("https://mapy.com/s/kadebohoja",OnoShare.link("Prague Castle https://mapy.com/s/kadebohoja"));
        assertEquals("https://mapy.cz/s/abc",OnoShare.link("https://mapy.cz/s/abc."));
        assertNull(OnoShare.link("https://example.com/s/abc https://mapy.com.example.com/s/a"));
        assertNull(OnoShare.link(null));
    }

    @Test public void sharedRouteGivesItsLastPointAndType(){
        OnoShare.Destination d=OnoShare.parse(ROUTE);
        assertEquals(50.0908,d.lat,0.0002);
        assertEquals(14.4015,d.lon,0.0002);
        assertEquals("car_fast",d.routeType);
        assertTrue(d.via.isEmpty());
    }

    @Test public void sharedPlaceGivesItsCoordinates(){
        OnoShare.Destination d=OnoShare.parse(PLACE);
        assertEquals(50.0907829,d.lat,0.0000001);
        assertEquals(14.4014668,d.lon,0.0000001);
        assertEquals("car_fast_traffic",d.routeType);
    }

    @Test public void aMapViewOrBrokenLinkIsNoDestination(){
        assertNull(OnoShare.parse("https://mapy.com/cs/zakladni?x=14.4&y=50.0&z=9"));
        assertNull(OnoShare.parse("https://mapy.com/s/kadebohoja"));
        assertNull(OnoShare.parse("https://mapy.com/cs/zakladni?planovani-trasy&rc=!!!"));
        assertNull(OnoShare.parse("https://mapy.com/cs/zakladni?planovani-trasy&rc=9"));
    }

    @Test public void shortLinkIsFollowedOnlyWithinMapy() throws IOException {
        assertNotNull(OnoShare.resolve("https://mapy.com/s/a",url->url.endsWith("/s/a")?PLACE:null));
        assertNull(OnoShare.resolve("https://mapy.com/s/a",url->"https://example.com/?source=base&x=14&y=50"));
        assertNull(OnoShare.resolve("https://mapy.com/s/a",url->url));
    }

    @Test public void routingRequestPutsLongitudeFirstAndNoKey(){
        String url=OnoRoute.url(49.7475,13.3776,new OnoShare.Destination(50.0908,14.4015,"car_fast",List.of(new double[]{49.96,14.07})));
        assertTrue(url,url.startsWith("https://api.mapy.com/v1/routing/route?start=13.377600,49.747500&end=14.401500,50.090800&routeType=car_fast"));
        assertTrue(url,url.contains("&waypoints=14.070000,49.960000"));
        assertFalse(url.contains("apikey"));
    }

    /** A straight eastward route along 50° north, about 71.5 km per degree. */
    static OnoRoute straight() throws Exception {
        return OnoRoute.parse("{\"length\":71500,\"duration\":3000,\"geometry\":{\"type\":\"Feature\",\"geometry\":{\"type\":\"LineString\",\"coordinates\":[[14.0,50.0],[14.5,50.0],[15.0,50.0]]}}}");
    }

    @Test public void measuresAlongTheRoute() throws Exception {
        OnoRoute route=straight();
        assertEquals(71.5,route.length(),0.5);
        double[] at=route.project(50.005,14.25);
        assertEquals(17.9,at[0],0.3);
        assertEquals(0.56,at[1],0.05);
    }

    @Test public void listsOnlyPumpsNearTheRouteThatAreStillAhead() throws Exception {
        List<Station> all=Station.bundled(RuntimeEnvironment.getApplication(),0,0).stations;
        Station some=all.get(0);
        OnoRoute route=OnoRoute.of(new double[]{some.lat,some.lat},new double[]{some.lon-0.2,some.lon+0.2});
        Map<String,Double> ahead=route.ahead(all,0);
        assertEquals(0.2*111.32*Math.cos(Math.toRadians(some.lat)),ahead.get(some.name),0.1);
        assertFalse(route.ahead(all,route.length()).containsKey(some.name));
    }

    @Test public void boardFollowsTheRouteInsteadOfTheStraightLine() throws Exception {
        List<Station> all=Station.bundled(RuntimeEnvironment.getApplication(),0,0).stations;
        Station first=all.get(0),second=all.get(1);
        OnoBoard board=new OnoBoard(all,new OnoBoard.Here(second.lat,second.lon,90),new HashSet<>(),"Nafta",null,Double.NaN,String::compareTo);
        board.alongRoute(Map.of(first.name,5.0,second.name,40.0));
        assertEquals(List.of(first.name,second.name),board.top(6).stream().map(s->s.name).toList());
        assertEquals(40.0,board.km(second),0.001);
        assertFalse(board.behind(first));
        assertEquals(-1,board.detourMinutes(first));
    }

    @Test public void destinationIsRememberedForHalfADay(){
        var app=RuntimeEnvironment.getApplication();
        Library.prefs(app).edit().clear().commit();
        OnoTrip.save(app,OnoShare.parse(PLACE),1000);
        assertEquals(14.4014668,OnoTrip.saved(app,2000).lon,0.0000001);
        assertNull(OnoTrip.saved(app,1000+OnoTrip.KEEP+1));
    }
}
