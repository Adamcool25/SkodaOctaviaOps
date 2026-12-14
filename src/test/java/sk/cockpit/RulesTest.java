package sk.cockpit;
import org.junit.Test;
import static org.junit.Assert.*;

public class RulesTest {
    @Test public void resumeOnlyAfterReconnect(){
        assertTrue(Rules.resume(true,true,false,true));
        assertFalse(Rules.resume(true,true,true,true));
        assertFalse(Rules.resume(true,true,true,false));
    }
    @Test public void preservePauseAndConsent(){
        assertFalse(Rules.resume(false,true,false,true));
        assertFalse(Rules.resume(true,false,false,true));
    }
    @Test public void slovak(){
        assertEquals("next",Rules.command("Ďalšia skladba."));
        assertEquals("previous",Rules.command("Predchádzajúca skladba."));
        assertEquals("play",Rules.command("Pokračuj v prehrávaní."));
        assertEquals("weather",Rules.command("Aké je počasie?"));
        assertEquals("chat",Rules.command("Chcem hovoriť s ChatGPT."));
    }
    @Test public void czech(){
        assertEquals("weather",Rules.command("Jaké je počasí?"));
        assertEquals("star",Rules.command("Pusť můj oblíbený playlist"));
        assertEquals("home",Rules.command("Spusť navigaci domů"));
        assertEquals("pause",Rules.command("Pozastav hudbu"));
    }
    @Test public void search(){
        assertEquals("find:whitney houston",Rules.command("Pusti Whitney Houston."));
        assertEquals("",Rules.command("Dobré ráno"));
    }
}
