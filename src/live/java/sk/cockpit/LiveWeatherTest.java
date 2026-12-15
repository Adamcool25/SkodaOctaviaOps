package sk.cockpit;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
public class LiveWeatherTest {
    @Test public void city() throws Exception {
        String text=Weather.city("Praha",true);
        assertTrue(text.contains("CZ") && text.contains("pocitově") && text.contains("srážky"));
        assertFalse(text.contains("null"));
        System.out.println("WeatherCheck "+text.replace('\n',' '));
    }
    @Test public void coordinates() throws Exception {
        String text=Weather.forecast("Bratislava",48.15,17.11,false);
        assertTrue(text.contains("pocitovo") && text.contains("zrážky"));
        assertFalse(text.contains("null"));
        System.out.println("WeatherCheck "+text.replace('\n',' '));
    }
}
