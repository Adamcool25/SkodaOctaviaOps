package sk.cockpit;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import java.io.*;
import java.net.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Warnings {
    static final String SITE="https://www.meteoalarm.org/";
    static final DateTimeFormatter CLOCK=DateTimeFormatter.ofPattern("d.M. HH:mm").withZone(ZoneId.of("Europe/Prague"));
    final Map<String,Set<String>> areas=new TreeMap<>();
    final Instant updated;
    static Warnings load(boolean slovakia)throws Exception{
        URL url=new URL("https://feeds.meteoalarm.org/feeds/meteoalarm-legacy-atom-"+(slovakia?"slovakia":"czechia"));
        var conn=(HttpURLConnection)url.openConnection();
        conn.setConnectTimeout(8000);
        conn.setReadTimeout(12000);
        conn.setInstanceFollowRedirects(false);
        try{
            if(conn.getResponseCode()!=200)throw new IOException();
            try(InputStream input=conn.getInputStream()){
                ByteArrayOutputStream data=new ByteArrayOutputStream();
                byte[] bytes=new byte[16384];
                for(int n;(n=input.read(bytes))!=-1;){
                    if(data.size()+n>6000000)throw new IOException();
                    data.write(bytes,0,n);
                }
                return new Warnings(data.toString("UTF-8"),Instant.now());
            }
        }finally{conn.disconnect();}
    }
    private static String child(Element node,String name)throws IOException{
        for(Element e:node.children())if(e.tagName().equals(name)||e.tagName().endsWith(":"+name)){
            if(!e.text().isEmpty())return e.text();
        }
        throw new IOException("Missing warning field");
    }
    Warnings(String xml,Instant now)throws IOException{
        if(!xml.trim().endsWith("</feed>"))throw new IOException("Incomplete feed");
        Element feed=Jsoup.parse(xml,"",Parser.xmlParser()).selectFirst("feed");
        if(feed==null||!child(feed,"title").contains("MeteoAlarm"))throw new IOException();
        updated=Instant.parse(child(feed,"updated"));
        if(updated.isBefore(now.minusSeconds(10800))||updated.isAfter(now.plusSeconds(600)))throw new IOException("Stale feed");
        for(Element e:feed.select("entry")){
            if(!child(e,"status").equals("Actual")||!child(e,"scope").equals("Public")||
                !Arrays.asList("Update","Alert").contains(child(e,"message_type")))continue;
            Instant end=Instant.parse(child(e,"expires"));
            if(!end.isAfter(now))continue;
            Instant onset=Instant.parse(child(e,"onset"));
            String line=child(e,"event")+"\n"+CLOCK.format(onset)+" – "+CLOCK.format(end);
            areas.computeIfAbsent(child(e,"areaDesc"),k->new LinkedHashSet<>()).add(line);
        }
    }
}
