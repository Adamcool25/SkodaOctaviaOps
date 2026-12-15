package sk.cockpit;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class LiveFuelTest {
    @BeforeClass public static void liveOnly(){
        Assume.assumeTrue("true".equals(System.getenv("COCKPIT_LIVE_FUEL")));
    }

    @Test public void prices() throws Exception {
        var result=FuelPrices.load(RuntimeEnvironment.getApplication(),System.currentTimeMillis(),url->{
            System.out.println("FuelCheck requesting "+url);
            var doc=FuelPrices.download(url);
            System.out.println("FuelCheck "+doc.location()+" "+doc.title()+" "+doc.select("a[href]").stream()
                .filter(a->a.text().toLowerCase(java.util.Locale.ROOT).contains("cen"))
                .map(a->a.text()+" "+a.attr("href")).limit(6).toList());
            System.out.println("FuelCheck content "+doc.body().text());
            doc.select("tr").stream().filter(r->r.text().length()<300).limit(5)
                .forEach(r->System.out.println("FuelCheck row "+r.children().eachText()));
            return doc;
        });
        assertFalse(result.stale);
        assertTrue(result.rows.size()>=2);
        System.out.println("FuelCheck prices "+result.rows);
    }

    @Test public void stations() throws Exception {
        var result=Station.nearest(RuntimeEnvironment.getApplication(),50.08,14.43,
            System.currentTimeMillis(),Station::download);
        assertFalse(result.stale);
        Station first=result.stations.get(0);
        System.out.println("FuelCheck stations "+result.stations.size()+" nearest Prague "+first.name);
        assertTrue(first.km(50.08,14.43)<50);
    }
}
