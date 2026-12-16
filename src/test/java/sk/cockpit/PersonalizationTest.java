package sk.cockpit;

import android.content.Context;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;
import java.util.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class PersonalizationTest {
    private final Context c=RuntimeEnvironment.getApplication();

    @Test public void totalsUseDecimalArithmeticAndCzechSeparators(){
        assertEquals(" · 40 l ≈ 1400,00 Kč",FillCost.total(FillCost.litres("40"),"35,00"));
        assertEquals(" · 0,5 l ≈ 17,50 Kč",FillCost.total(FillCost.litres("0,5"),"34,99"));
        assertEquals(" · 1,25 l ≈ 42,50 Kč",FillCost.total(FillCost.litres("1.250"),"34.00"));
    }
    @Test public void noEstimateForMissingOrInvalidValues(){
        for(String invalid:new String[]{"","-1","0","0,0001","1000","2e4","3 Kč"})
            assertNull(FillCost.litres(invalid));
        assertEquals("",FillCost.total(FillCost.litres("10"),null));
        assertEquals("",FillCost.total(null,"35,00"));
    }
    @Test public void recordingsResumeIndependently(){
        var books=new Bookmarks(c);
        books.mark("a",120000);
        books.mark("b",4000);
        books.remember("unmarked",9000,15000);
        assertFalse(books.has("unmarked"));
        books=new Bookmarks(c);
        assertEquals(120000,books.start("a",0));
        assertEquals(4000,books.start("b",0));
        assertEquals(6200,books.start("b",6200));
        books.remove("a");
        assertEquals(0,books.start("a",0));
    }
    @Test public void finishedRecordingAndShortRewindStartAtZero(){
        var books=new Bookmarks(c);
        books.mark("a",37000);
        books.remember("a",39999,40000);
        assertEquals(0,books.start("a",0));
        assertEquals(0,Bookmarks.back(11000));
        assertEquals(25000,Bookmarks.back(40000));
    }
    @Test public void layoutKeepsPlayerAndRepairsUnknownCards(){
        var prefs=Library.prefs(c);
        prefs.edit().putString("cards","weather,unknown,weather,tools")
            .putStringSet("hiddenCards",Set.of("player","shortcuts")).commit();
        PanelOrder layout=new PanelOrder(prefs);
        assertEquals(List.of("weather","tools","player","shortcuts"),layout.order);
        assertFalse(layout.hidden.contains("player"));
        Collections.swap(layout.order,1,3);
        layout.save(prefs);
        assertEquals(layout.order,new PanelOrder(prefs).order);
    }
    @Test public void driveModeRestoresWeatherEvenWhenHidden(){
        Library.prefs(c).edit().putStringSet("hiddenCards",Set.of("weather","tools","shortcuts")).commit();
        var panel=new CockpitPanel(c,false,()->null,event->{});
        assertNull(panel.weather.getParent().getParent());
        panel.connection(true);
        assertNotNull(panel.weather.getParent().getParent());
        assertTrue(panel.quiet());
        panel.connection(false);
        assertNull(panel.weather.getParent().getParent());
    }
}
