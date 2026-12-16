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
        var result=FuelPrices.load(RuntimeEnvironment.getApplication(),System.currentTimeMillis(),FuelPrices::download);
        assertFalse(result.stale);
        assertTrue(result.stations.size()>10);
        var fuels=new java.util.TreeSet<String>();
        result.stations.values().forEach(row->fuels.addAll(row.keySet()));
        for(String fuel:fuels){
            var board=new FuelBoard(result.stations,fuel,java.util.Set.of(),java.util.Map.of(),true,true);
            assertEquals(result.stations.size(),board.prices.size()+board.missing);
            assertEquals(board.prices.keySet(),new java.util.HashSet<>(board.names));
            var distinct=new java.util.TreeSet<>(board.prices.values());
            if(distinct.size()==1)assertEquals(distinct.first(),board.common);
            System.out.println("FuelCheck "+fuel+" count="+board.prices.size()+" distinct="+distinct.size()+" common="+board.common);
        }
        System.out.println("FuelCheck stations with prices "+result.stations.size()+" valid "+result.validFrom);
    }

    @Test public void stations() throws Exception {
        var app=RuntimeEnvironment.getApplication();
        var result=Station.bundled(app,50.08,14.43);
        var prices=FuelPrices.load(app,System.currentTimeMillis(),FuelPrices::download);
        var missing=result.stations.stream().map(s->s.name).filter(n->!prices.stations.containsKey(n)).toList();
        System.out.println("FuelCheck unmatched "+missing);
        assertTrue(missing.isEmpty());
        Station first=result.stations.get(0);
        System.out.println("FuelCheck stations "+result.stations.size()+" nearest Prague "+first.name);
        assertTrue(first.km(50.08,14.43)<50);
    }
}
