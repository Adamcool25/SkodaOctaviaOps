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
            var doc=FuelPrices.download(url);
            if(url.contains("cenik")){
                System.out.println("FuelCheck links "+doc.select("a[href]").stream().limit(8).map(a->a.text()+" "+a.attr("href")).toList());
                System.out.println("FuelCheck row "+doc.select("tr").stream().filter(r->r.text().startsWith("ČS")).findFirst().map(r->r.outerHtml().replaceAll("\\s+"," ")).orElse("no row"));
                try{
                    var pumps=FuelPrices.download(FuelPrices.SITE+"cz/index.php?page=pumpy");
                    System.out.println("FuelCheck stations "+pumps.location()+" "+pumps.body().text());
                    pumps.select("a[href]").stream().skip(4).limit(2).forEach(a->System.out.println("FuelCheck port "+a.outerHtml().replaceAll("\\s+"," ")));
                    pumps.select("script").stream().filter(a->a.data().length()>100).limit(1).forEach(a->System.out.println("FuelCheck js "+a.data().replaceAll("\\s+"," ")));
                } catch(Exception ignored){}
            }
            return doc;
        });
        assertFalse(result.stale);
        assertTrue(result.stations.size()>10);
        System.out.println("FuelCheck stations with prices "+result.stations.size()+" valid "+result.validFrom);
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
