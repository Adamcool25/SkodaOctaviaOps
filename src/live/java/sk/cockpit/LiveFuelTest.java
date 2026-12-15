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
                doc.select("tr").stream().filter(r->r.select("th img[src$=ono_logo_cenik.gif]").size()>0 && r.select("table").size()==0).limit(4).forEach(r->System.out.println("FuelCheck columns "+r.children().stream().map(c->c.text()+" "+c.select("img").attr("src")).toList()));
                var pumps=FuelPrices.download(FuelPrices.SITE+"cz/index.php?page=pumpy");
                var names=pumps.select("a[href]").stream().filter(a->a.text().contains("Plzeň")).toList();
                System.out.println("FuelCheck station link "+names);
                System.out.println("FuelCheck directory "+pumps.body().text().substring(Math.max(0,pumps.body().text().length()-450)));
                if(!names.isEmpty()){
                    var detail=FuelPrices.download(names.get(0).absUrl("href"));
                    System.out.println("FuelCheck detail "+detail.body().text());
                    System.out.println("FuelCheck maps "+detail.select("a[href]").stream().map(a->a.attr("href")).filter(a->a.contains("map")).toList());
                }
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
