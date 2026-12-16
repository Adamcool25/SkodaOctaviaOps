package sk.cockpit;

import org.jsoup.Jsoup;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import java.io.IOException;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class FuelPricesTest {
    private static final String TABLE="""
        <table>
          <tr><th>Palivo</th><th>Cena (Kč/l)</th></tr>
          <tr><td>Natural 95</td><td>39,9</td></tr>
          <tr><td>Nafta</td><td>37.50</td></tr>
        </table>
        """;

    @Test public void twoColumnPrices() throws Exception {
        var data=FuelPrices.parse(Jsoup.parse(TABLE));
        assertEquals("39,90",data.get("Natural 95"));
        assertEquals("37,50",data.get("Nafta"));
    }

    @Test public void horizontalPrices() throws Exception {
        var data=FuelPrices.parse(Jsoup.parse("""
            <table><tr><th>Palivo</th><th>LPG</th><th>Motorová nafta</th></tr>
            <tr><td>Kč/l</td><td>16,90</td><td>36,50</td></tr></table>"""));
        assertEquals("16,90",data.get("LPG"));
        assertEquals("36,50",data.get("Nafta"));
    }

    @Test public void conflictingPricesNotPublished(){
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse(TABLE+TABLE.replace("39,9","35,9"))));
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse(TABLE.replace("Kč/l","EUR/l"))));
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse("<h2>Velkoobchodní ceník</h2>"+TABLE)));
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse(TABLE.replace("37.50","-"))));
    }

    @Test public void discoversOnlyOfficialLinks(){
        var home=Jsoup.parse("<a href='https://invalid.example/'>Ceník</a><a href='/aktualni'>Ceník PHM</a>",FuelPrices.SITE);
        assertEquals(FuelPrices.SITE+"aktualni",FuelPrices.discover(home));
    }

    @Test public void staleCacheExpires() throws Exception {
        var app=RuntimeEnvironment.getApplication();
        FuelPrices.Source offline=url->{throw new IOException();};
        var fresh=FuelPrices.load(app,5000,url->Jsoup.parse(TABLE));
        assertFalse(fresh.stale);
        var cached=FuelPrices.load(app,10000,offline);
        assertTrue(cached.stale);
        assertEquals(5000,cached.fetched);
        assertEquals(fresh.rows,cached.rows);
        assertThrows(IOException.class,()->FuelPrices.load(app,90000000,offline));
        assertThrows(IOException.class,()->FuelPrices.load(app,100,offline));
    }
    @Test public void rejectsUnknownUnitsAndMultipleColumns(){
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse(TABLE.replace("Kč/l","Kč/kg"))));
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse(TABLE.replace("39,9","00,00"))));
        assertThrows(IOException.class,()->FuelPrices.parse(Jsoup.parse(TABLE.replace("37.50","37.50</td><td>36.00"))));
    }
    private static final String PUMPS="""
        <h1>Aktuální ceník - platnost od: 14.12.2026</h1>
        <table><tr><th><img src="../images/ono_logo_cenik.gif"></th>
        <th><img src="../images/d_c.gif"> (CZK)</th><th><img src="../images/n95_c.gif"> (CZK)</th>
        <th><img src="../images/unknown.gif"> (CZK)</th></tr>
        <tr><td>ČS A</td><td>34,50</td><td>35,90</td><td>649,00</td></tr>
        <tr><td>ČS B</td><td>35,00</td><td>---</td><td>99,00</td></tr></table>""";

    @Test public void stationPricesSurviveOfflineWithoutMixingBranches() throws Exception {
        var app=RuntimeEnvironment.getApplication();
        var data=FuelPrices.load(app,5000,url->Jsoup.parse(PUMPS));
        assertEquals("14.12.2026",data.validFrom);
        assertEquals(java.util.Map.of("Nafta","34,50","Natural 95","35,90"),data.stations.get("ČS A"));
        assertEquals(java.util.Map.of("Nafta","35,00"),data.stations.get("ČS B"));
        assertTrue(data.rows.isEmpty());
        var cached=FuelPrices.load(app,6000,url->{throw new IOException();});
        assertTrue(cached.stale);
        assertEquals(data.validFrom,cached.validFrom);
        assertEquals(data.stations,cached.stations);
    }

    @Test public void stationTableRejectsAmbiguousValues(){
        for(String invalid:new String[]{PUMPS.replace("ČS B","ČS A"),PUMPS.replace("14.12","31.11"),
                PUMPS.replace("<td>---</td>",""),PUMPS.replace("35,90","35,90 EUR"),PUMPS.replace("(CZK)","(EUR)")})
            assertThrows(IOException.class,()->FuelPrices.load(RuntimeEnvironment.getApplication(),5000,url->Jsoup.parse(invalid)));
    }

    @Test public void eurSectionNeverOverridesKorunaPrices() throws Exception {
        String euros=PUMPS.replace("(CZK)","(EUR)").replace("34,50","1,50");
        var data=FuelPrices.load(RuntimeEnvironment.getApplication(),5000,url->Jsoup.parse(PUMPS+euros));
        assertEquals("34,50",data.stations.get("ČS A").get("Nafta"));
    }

    @Test public void briefNeverAssignsCommonPriceToMissingStation() throws Exception {
        var app=RuntimeEnvironment.getApplication();
        var data=FuelPrices.load(app,5000,url->Jsoup.parse(PUMPS));
        assertNull(Departure.price(data,"Nafta",""));
        assertEquals("35,00",Departure.price(data,"Nafta","ČS B"));
        assertNull(Departure.price(data,"Natural 95","ČS B"));
        var same=FuelPrices.load(app,6000,url->Jsoup.parse(PUMPS.replace("35,00","34,50")));
        assertEquals("34,50",Departure.price(same,"Nafta",""));
    }
}
