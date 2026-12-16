package sk.cockpit;

import android.location.Location;
import java.time.Instant;
import org.json.*;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class JourneyTest {
    private JSONObject trip()throws Exception{
        return new JSONObject().put("name","Test").put("destination","Cíl").put("city","Brno")
            .put("start","Praha").put("playlist","mix").put("minutes",180).put("station","ČS")
            .put("stops",new JSONArray("[[\"Jihlava\",110]]"));
    }
    @Test public void tripKeepsPlaylistAndStops()throws Exception{
        Trip t=new Trip(new JSONObject(trip().toString()));
        assertEquals("ČS",t.station);
        assertEquals("mix",t.playlist);
        assertEquals(Integer.valueOf(110),t.stops.get("Jihlava"));
    }
    @Test public void badStopsRejected(){
        assertThrows(JSONException.class,()->new Trip(trip().put("minutes",90)));
        assertThrows(JSONException.class,()->new Trip(trip().put("minutes",1441)));
        assertThrows(JSONException.class,()->new Trip(trip().put("stops",new JSONArray("[[\"A\",80],[\"B\",60]]"))));
    }
    @Test public void forecastAtHourBoundary()throws Exception{
        var hours=new JSONObject("{time:[0,3600],temperature_2m:[5,9],precipitation_probability:[20,40]}");
        assertEquals("5.0 °C · srážky 20 %",Weather.hourAt(hours,3599,true));
        assertEquals("9.0 °C · zrážky 40 %",Weather.hourAt(hours,3600,false));
        assertThrows(JSONException.class,()->Weather.hourAt(hours,7200,false));
    }
    @Test public void parkingOnlyAcceptsFreshPoints(){
        Location loc=new Location("gps");
        loc.setElapsedRealtimeNanos(100);
        assertFalse(Parking.recent(loc,120));
        loc.setAccuracy(14);
        assertTrue(Parking.recent(loc,120));
        assertFalse(Parking.recent(loc,10));
        assertFalse(Parking.recent(loc,61000000100L));
        loc.setLatitude(Double.NaN);
        assertFalse(Parking.recent(loc,120));
    }
    @Test public void explicitWalkingLink(){
        var uri=Parking.walking("50.0,14.4");
        assertEquals("walking",uri.getQueryParameter("travelmode"));
        assertEquals("50.0,14.4",uri.getQueryParameter("destination"));
        assertNull(uri.getQueryParameter("origin"));
    }
    private final Instant now=Instant.parse("2026-12-16T13:00:00Z");
    private final String xml="""
        <feed xmlns:cap="urn:test"><title>MeteoAlarm</title><updated>2026-12-16T12:55:00Z</updated>
        <entry><cap:status>Actual</cap:status><cap:scope>Public</cap:scope>
        <cap:message_type>Alert</cap:message_type><cap:areaDesc>Senica</cap:areaDesc>
        <cap:event>Fog</cap:event><cap:expires>2026-12-16T14:00:00Z</cap:expires>
        <cap:onset>2026-12-16T12:00:00Z</cap:onset></entry></feed>
        """;
    @Test public void warningsRespectTimeAndStatus()throws Exception{
        assertEquals(1,new Warnings(xml,now).areas.get("Senica").size());
        assertTrue(new Warnings(xml,now.plusSeconds(3600)).areas.isEmpty());
        assertTrue(new Warnings(xml.replace("Actual","Test"),now).areas.isEmpty());
        assertTrue(new Warnings(xml.replace(">Alert<",">Cancel<"),now).areas.isEmpty());
    }
    @Test public void staleAndPartialWarningsFailClosed(){
        assertThrows(java.io.IOException.class,()->new Warnings(xml,now.plusSeconds(10800)));
        assertThrows(java.io.IOException.class,()->new Warnings(xml.replace("</feed>",""),now));
    }
}
