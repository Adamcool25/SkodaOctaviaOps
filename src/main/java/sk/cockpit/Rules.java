package sk.cockpit;

import java.text.Normalizer;
import java.util.Locale;

final class Rules {
    static String clean(String input) {
        return Normalizer.normalize(input.toLowerCase(Locale.ROOT),Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").replaceAll("[.?!]","").trim();
    }
    static String command(String input) {
        String s=clean(input);
        if(s.equals("prehled pred cestou") || s.equals("prehlad pred cestou"))return "brief";
        if(s.contains("tank ono") || s.contains("tankono")) return s.contains("cen")?"prices":"fuel";
        if(s.contains("chatgpt") || s.contains("chat gpt")) return "chat";
        if(s.contains("pocasi")) return "weather";
        if(s.startsWith("dals")) return "next";
        if(s.startsWith("predch")) return "previous";
        if(s.startsWith("pozastav") || s.equals("pauza")) return "pause";
        if(s.startsWith("pokrac") || s.equals("pusti hudbu") || s.equals("pust hudbu")) return "play";
        if(s.contains("oblub") || s.contains("oblib")) return "star";
        if(s.contains("domov") || s.endsWith("domu")) return "home";
        if(s.startsWith("pust ") || s.startsWith("pusti ")) return "find:"+s.substring(s.indexOf(' ')+1);
        return "";
    }
    static boolean resume(boolean enabled,boolean previouslyPlaying,boolean projectedBefore,boolean projected) {
        return enabled && previouslyPlaying && !projectedBefore && projected;
    }
}
