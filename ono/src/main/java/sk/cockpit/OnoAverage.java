package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.TimeUnit;

/**
 * Average retail fuel prices in Czechia from the Czech Statistical Office (ČSÚ), open data set
 * CENPHMT, weekly, licensed CC BY 4.0. It covers Natural 95, diesel and LPG only.
 */
final class OnoAverage {
    static final String URL_CSV="https://data.csu.gov.cz/opendata/sady/CENPHMT/distribuce/csv";
    static final String CREDIT="ČSÚ, CENPHMT, CC BY 4.0";
    static final String PRICE_INDICATOR="6621T";
    /** ČSÚ product codes for the TANK ONO fuels that have a national average. */
    static final Map<String,String> CODES=Map.of("Natural 95","0722201","Nafta","0722101","LPG","0722301");
    static final long FRESH=TimeUnit.DAYS.toMillis(3);
    /** Week 50 of 2026, read on 17 Dec 2026; used only until the first successful download. */
    static final OnoAverage BUNDLED=new OnoAverage("2026-W50",Map.of("0722201",37.59,"0722101",41.78,"0722301",25.32),0,true);

    /**
     * Average of other pumps around the car. No source is wired in: Czechia has no open data of
     * single station prices, and private price maps forbid automated reading in their terms.
     */
    interface Nearby {
        /** Average price in Kč/l of pumps within radiusKm, or null when unknown. */
        Double average(String fuel,double lat,double lon,double radiusKm);
    }
    static final Nearby NO_NEARBY_SOURCE=(fuel,lat,lon,radius)->null;

    final String week;
    final Map<String,Double> byCode;
    final long fetched;
    final boolean stale;

    OnoAverage(String week,Map<String,Double> byCode,long fetched,boolean stale){
        this.week=week;
        this.byCode=Collections.unmodifiableMap(new HashMap<>(byCode));
        this.fetched=fetched;
        this.stale=stale;
    }

    /** National average for the fuel, or null when ČSÚ does not publish one for it. */
    Double of(String fuel){
        String code=CODES.get(fuel);
        return code==null?null:byCode.get(code);
    }

    /** "50/2026" from "2026-W50". */
    String weekLabel(){
        if(week==null || !week.matches("\\d{4}-W\\d{2}"))return week==null?"":week;
        return Integer.parseInt(week.substring(6))+"/"+week.substring(0,4);
    }

    /** Latest week of every fuel in the CSV. Rejects files without any usable row. */
    static OnoAverage parse(String csv,long now) throws IOException {
        Map<String,String> latestWeek=new HashMap<>();
        Map<String,Double> value=new HashMap<>();
        List<String> header=null;
        int indicator=-1,code=-1,area=-1,week=-1,price=-1;
        for(String line:csv.split("\r?\n")){
            if(line.isBlank())continue;
            List<String> cells=cells(line);
            if(header==null){
                header=cells;
                indicator=header.indexOf("IndicatorType");
                code=header.indexOf("CENPHM");
                area=header.indexOf("Uz0");
                week=header.indexOf("CASTPHM");
                price=header.indexOf("Hodnota");
                if(Math.min(Math.min(indicator,code),Math.min(Math.min(area,week),price))<0)throw new IOException("Unknown columns");
                continue;
            }
            if(cells.size()!=header.size())continue;
            if(!PRICE_INDICATOR.equals(cells.get(indicator)) || !"CZ".equals(cells.get(area)))continue;
            String c=cells.get(code),w=cells.get(week);
            if(!CODES.containsValue(c) || !w.matches("\\d{4}-W\\d{2}"))continue;
            double v;
            try{v=Double.parseDouble(cells.get(price).replace(',','.'));}catch(NumberFormatException bad){continue;}
            if(!(v>5 && v<200))continue;
            String old=latestWeek.get(c);
            if(old==null || w.compareTo(old)>0){latestWeek.put(c,w);value.put(c,v);}
        }
        if(value.isEmpty())throw new IOException("No average prices");
        String newest=Collections.max(latestWeek.values());
        // Keep only fuels published for the newest week, so one week is compared.
        value.keySet().removeIf(c->!latestWeek.get(c).equals(newest));
        return new OnoAverage(newest,value,now,false);
    }

    /** Splits one CSV line with double-quoted fields. */
    static List<String> cells(String line){
        List<String> out=new ArrayList<>();
        StringBuilder cell=new StringBuilder();
        boolean quoted=false;
        for(int i=0;i<line.length();i++){
            char ch=line.charAt(i);
            if(quoted){
                if(ch=='"'){
                    if(i+1<line.length() && line.charAt(i+1)=='"'){cell.append('"');i++;}
                    else quoted=false;
                }else cell.append(ch);
            }else if(ch=='"')quoted=true;
            else if(ch==','){out.add(cell.toString().trim());cell.setLength(0);}
            else cell.append(ch);
        }
        out.add(cell.toString().trim());
        return out;
    }

    interface Source { String fetch() throws IOException; }

    static String download() throws IOException {
        HttpURLConnection conn=(HttpURLConnection)new URL(URL_CSV).openConnection();
        conn.setInstanceFollowRedirects(false);
        conn.setConnectTimeout(6000);
        conn.setReadTimeout(15000);
        try{
            if(conn.getResponseCode()!=200)throw new IOException("HTTP "+conn.getResponseCode());
            try(InputStream in=conn.getInputStream();ByteArrayOutputStream body=new ByteArrayOutputStream()){
                byte[] buffer=new byte[16384];
                for(int n;(n=in.read(buffer))!=-1;){
                    if(body.size()+n>4*1024*1024)throw new IOException("Oversized");
                    body.write(buffer,0,n);
                }
                return body.toString(StandardCharsets.UTF_8.name());
            }
        }finally{conn.disconnect();}
    }

    private static SharedPreferences store(Context c){return c.getSharedPreferences("ono-average",Context.MODE_PRIVATE);}

    /** The saved average of any age, or the bundled week; never null. */
    static OnoAverage saved(Context c,long now){
        SharedPreferences p=store(c);
        long time=p.getLong("time",0);
        if(time<=0)return BUNDLED;
        try{
            JSONObject json=new JSONObject(p.getString("values","{}"));
            Map<String,Double> map=new HashMap<>();
            for(Iterator<String> it=json.keys();it.hasNext();){String k=it.next();map.put(k,json.getDouble(k));}
            if(map.isEmpty())return BUNDLED;
            return new OnoAverage(p.getString("week",""),map,time,now-time>FRESH);
        }catch(JSONException broken){return BUNDLED;}
    }

    /** Fresh saved data, else a download; offline it keeps the last saved week. */
    static OnoAverage load(Context c,long now,Source source){
        OnoAverage old=saved(c,now);
        if(old!=BUNDLED && !old.stale)return old;
        try{
            OnoAverage fresh=parse(source.fetch(),now);
            store(c).edit().putLong("time",now).putString("week",fresh.week)
                .putString("values",new JSONObject(fresh.byCode).toString()).apply();
            return fresh;
        }catch(IOException|RuntimeException unavailable){return old;}
    }

    /** ONO price minus the national average, in Kč/l; negative means ONO is cheaper. Null if unknown. */
    static Double difference(String onoPrice,Double average){
        if(onoPrice==null || average==null)return null;
        try{return Math.round((OnoBoard.value(onoPrice)-average)*100)/100.0;}
        catch(NumberFormatException bad){return null;}
    }

    /** Czech number with two decimals: 4,28. */
    static String money(double value){
        return String.format(Locale.ROOT,"%.2f",value).replace('.',',');
    }
}
