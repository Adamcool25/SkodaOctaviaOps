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
}
