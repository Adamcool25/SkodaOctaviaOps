package sk.cockpit;

import java.util.*;
import org.junit.Test;
import static org.junit.Assert.*;

public class FuelBoardTest {
    private final Map<String,Map<String,String>> data=Map.of("A",Map.of("Nafta","34,90"),"B",Map.of("Nafta","34,90"),
        "C",Map.of("Nafta","33,90","LPG","17,50"),"D",Map.of("LPG","18,90"));
    @Test public void sharedPriceDoesNotOverrideExceptions(){
        var b=new FuelBoard(data,"Nafta",Set.of(),Map.of(),true,true);
        assertEquals("34,90",b.common);
        assertEquals("33,90",b.prices.get("C"));
        assertEquals(List.of("C","A","B"),b.names);
        assertEquals(1,b.missing);
        assertFalse(b.prices.containsKey("D"));
    }
    @Test public void noMajorityNoSharedPrice(){
        var b=new FuelBoard(data,"LPG",Set.of(),Map.of(),true,false);
        assertNull(b.common);
        assertEquals(4,b.names.size());
        assertTrue(new FuelBoard(data,"AdBlue",Set.of(),Map.of(),false,true).names.isEmpty());
    }
    @Test public void favoriteThenNearest(){
        var b=new FuelBoard(data,"Nafta",Set.of("A"),Map.of("B",10.0,"A",22.0,"C",2.0),false,true);
        assertEquals(List.of("A","C","B"),b.names);
    }
}
