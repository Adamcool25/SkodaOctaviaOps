package sk.cockpit;

import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class LiveFuelTest {

    @Test public void prices() throws Exception {
        var result=FuelPrices.load(RuntimeEnvironment.getApplication(),System.currentTimeMillis(),url->{
            System.out.println("FuelCheck requesting "+url);
            var doc=FuelPrices.download(url);
            doc.select("tr").stream().filter(r->r.text().contains("(CZK)") && r.text().length()<100).limit(1)
                .forEach(r->r.children().forEach(c->System.out.println("FuelCheck header "+c.outerHtml().replaceAll("\\s+"," "))));
            doc.select("a[href]").stream().filter(a->a.text().equals("Pumpy") || a.text().startsWith("ČS")).limit(3)
                .forEach(a->System.out.println("FuelCheck link "+a.outerHtml()));
            if(url.contains("cenik")){
                var pumps=FuelPrices.download(FuelPrices.SITE+"cz/index.php?page=pumpy");
                System.out.println("FuelCheck stations "+pumps.body().text());
                pumps.select("a[href]").stream().skip(4).limit(6).forEach(a->System.out.println("FuelCheck port "+a.outerHtml().replaceAll("\\s+"," ")));
                pumps.select("script").stream().filter(a->a.data().length()>100).limit(3).forEach(a->System.out.println("FuelCheck js "+a.data().replaceAll("\\s+"," ")));
            }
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
