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
                var detail=FuelPrices.download(FuelPrices.SITE+"cz/index.php?page=pumpcard&pump=1");
                var gps=java.util.regex.Pattern.compile("(?:49[.,°]|GPS|49°).{0,90}").matcher(detail.html().replaceAll("\\s+"," "));
                while(gps.find()) System.out.println("FuelCheck GPS "+gps.group());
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
