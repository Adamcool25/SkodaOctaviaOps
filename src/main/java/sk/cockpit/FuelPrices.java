package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.Uri;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.json.JSONObject;
import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.*;

/** Keep the operator’s individual station prices separate from generic retail tables. */
final class FuelPrices {
    static final String SITE="https://www.tank-ono.cz/";
    static final String DEFAULT_PAGE=SITE+"cz/index.php?page=cenik";
    private static final String UNIT="(?:kc|czk)\\s*/\\s*(?:l|1\\s*l|litr)";
    private static final Pattern PRICE=Pattern.compile("^(\\d{1,2})[,.](\\d{1,2})\\s*("+UNIT+")?$");
    private static final Pattern EXCLUDED=Pattern.compile("velkoobchod|bez dph|histor|archiv|sleva|slevou|pro firmy|platnost do");
    private static String product(String value){
        return switch(value){
            case "natural 95","ba 95" -> "Natural 95";
            case "natural 95 e10" -> "Natural 95 E10";
            case "natural 98","ba 98" -> "Natural 98";
            case "natural 100" -> "Natural 100";
            case "nafta","motorova nafta","diesel" -> "Nafta";
            case "nafta plus","diesel plus" -> "Nafta Plus";
            case "lpg" -> "LPG";
            case "adblue" -> "AdBlue";
            default -> null;
        };
    }

    final Map<String,String> rows;
    final Map<String,Map<String,String>> stations;
    final String validFrom;
    final long fetched;
    final boolean stale;
    final String page;

    private FuelPrices(Map<String,String> rows,long fetched,boolean stale,String page,
            Map<String,Map<String,String>> stations,String validFrom){
        this.stations=stations;
        this.validFrom=validFrom;
        this.rows=Collections.unmodifiableMap(rows);
        this.fetched=fetched;
        this.stale=stale;
        this.page=page;
    }

    private static String normalize(String value){
        return java.text.Normalizer.normalize(value,java.text.Normalizer.Form.NFD)
            .replaceAll("\\p{M}","").toLowerCase(Locale.ROOT).replace('\u00a0',' ').replaceAll("\\s+"," ").trim();
    }

    static String discover(Document home){
        for(Element link:home.select("a[href]")){
            String title=normalize(link.text());
            String url=link.absUrl("href");
            if(title.matches("cenik( phm| pohonnych hmot| paliv)?|ceny (phm|paliv|pohonnych hmot)")
                    && FuelActivity.official(Uri.parse(url))) return url;
        }
        return DEFAULT_PAGE;
    }

    private static void add(Map<String,String> prices,String product,String value,boolean hasUnit) throws IOException {
        String name=product(product);
        if(name==null) return;
        Matcher match=PRICE.matcher(value);
        if(!match.matches() || (!hasUnit && match.group(3)==null))
            throw new IOException("Unclear price or unit");
        String price=match.group(1)+","+(match.group(2)+"0").substring(0,2);
        if(Integer.parseInt(match.group(1))==0) throw new IOException("Missing price");
        String previous=prices.putIfAbsent(name,price);
        if(previous!=null && !previous.equals(price)) throw new IOException("Conflicting prices");
    }

    static Map<String,String> parse(Document doc) throws IOException {
        Map<String,String> result=new LinkedHashMap<>();
        if(EXCLUDED.matcher(normalize(doc.title())).find()) throw new IOException("Unsupported price type");
        for(Element table:doc.select("table")){
            if(table.select("table").size()>1) continue;
            String context=normalize(table.text());
            Element prev=table.previousElementSibling();
            if(prev!=null && prev.tagName().matches("h[1-6]|p|strong")) context=normalize(prev.text())+" "+context;
            if(EXCLUDED.matcher(context).find()) continue;
            List<String> headers=null;
            boolean sharedUnit=false;
            for(Element row:table.select("tr")){
                List<String> cells=new ArrayList<>();
                for(Element cell:row.children()) if(cell.tagName().matches("td|th")) cells.add(normalize(cell.text()));
                if(cells.size()<2) continue;
                if(cells.stream().filter(v->product(v)!=null).count()>=2){
                    headers=cells;
                    continue;
                }
                if(headers!=null && headers.size()==cells.size()){
                    boolean rowUnit=cells.get(0).matches("(?:cena )?"+UNIT);
                    for(int i=0;i<cells.size();i++) add(result,headers.get(i),cells.get(i),rowUnit);
                } else if(cells.size()==2){
                    if(product(cells.get(0))!=null) add(result,cells.get(0),cells.get(1),sharedUnit);
                    else sharedUnit=cells.get(1).matches("(?:cena(?: s dph)? )?[(\\[]?"+UNIT+"[)\\]]?");
                } else if(cells.size()==3 && product(cells.get(0))!=null && cells.get(2).matches(UNIT)){
                    add(result,cells.get(0),cells.get(1),true);
                } else if(product(cells.get(0))!=null) throw new IOException("Multiple columns");
            }
        }
        if(result.size()<2) throw new IOException("No complete retail price table");
        return result;
    }

    // The operator identifies fuel columns with icons, including non-litre products.
    private static String iconName(String file){
        return switch(file){
            case "n95_c.gif" -> "Natural 95";
            case "n95p_c.gif" -> "Natural 95 Plus";
            case "n98_c.gif" -> "Natural 98";
            case "d_c.gif" -> "Nafta";
            case "d_plus.gif" -> "Nafta Plus";
            case "ab_c.gif" -> "AdBlue";
            case "lpg_c.gif" -> "LPG";
            default -> null;
        };
    }

    static String parseStations(Document doc,Map<String,Map<String,String>> stations) throws IOException {
        Matcher date=Pattern.compile("aktualni cenik\\s*-\\s*platnost od:\\s*(\\d{1,2}\\.\\d{1,2}\\.\\d{4})")
            .matcher(normalize(doc.body().text()));
        if(!date.find()) return "";
        String valid=date.group(1);
        try {
            java.time.LocalDate.parse(valid,java.time.format.DateTimeFormatter.ofPattern("d.M.uuuu")
                .withResolverStyle(java.time.format.ResolverStyle.STRICT));
        } catch(java.time.DateTimeException e){throw new IOException("Invalid validity date",e);}
        if(EXCLUDED.matcher(normalize(doc.title())).find()) throw new IOException("Unsupported price type");
        for(Element header:doc.select("tr")){
            if(header.select("th img[src$=ono_logo_cenik.gif]").isEmpty() || header.select("table").size()>0) continue;
            Map<Integer,String> columns=new LinkedHashMap<>();
            for(int i=1;i<header.childrenSize();i++){
                Element cell=header.child(i);
                Element icon=cell.selectFirst("img[src]");
                if(icon==null || !cell.text().equals("(CZK)")) continue;
                String src=icon.attr("src");
                String name=iconName(src.substring(src.lastIndexOf('/')+1));
                if(name==null) continue;
                if(columns.containsValue(name)) throw new IOException("Duplicate product");
                columns.put(i,name);
            }
            if(columns.size()<2) continue;
            for(Element row:header.closest("table").select("tr")){
                if(row.childrenSize()==0 || !row.child(0).text().startsWith("ČS ")) continue;
                if(row.childrenSize()!=header.childrenSize()) throw new IOException("Shifted columns");
                String station=row.child(0).text();
                Map<String,String> prices=new LinkedHashMap<>();
                for(var entry:columns.entrySet()){
                    String value=row.child(entry.getKey()).text();
                    if(value.equals("---") || value.isEmpty()) continue;
                    if(!value.matches("[1-9][0-9]?,[0-9]{2}")) throw new IOException("Invalid station price");
                    prices.put(entry.getValue(),value);
                }
                if(prices.isEmpty()) continue;
                var old=stations.putIfAbsent(station,prices);
                if(old!=null && !old.equals(prices)) throw new IOException("Conflicting station data");
            }
        }
        return valid;
    }

    interface Source { Document fetch(String url) throws IOException; }

    static Document download(String page) throws IOException {
        for(int hops=0;hops<4;hops++){
            if(!FuelActivity.official(Uri.parse(page))) throw new IOException("Unexpected origin");
            HttpURLConnection conn=(HttpURLConnection)new URL(page).openConnection();
            conn.setInstanceFollowRedirects(false);
            conn.setConnectTimeout(5000);
            conn.setReadTimeout(7000);
            conn.setUseCaches(false);
            conn.setRequestProperty("Cache-Control","no-cache");
            try {
                int status=conn.getResponseCode();
                if(status>=300 && status<400 && conn.getHeaderField("Location")!=null){
                    page=new URL(conn.getURL(),conn.getHeaderField("Location")).toString();
                    continue;
                }
                if(status!=200) throw new IOException("HTTP "+status);
                String type=conn.getContentType();
                if(type==null || !type.toLowerCase(Locale.ROOT).startsWith("text/html")) throw new IOException("Expected HTML");
                Matcher charset=Pattern.compile("(?i)charset=([a-z0-9._-]+)").matcher(type);
                try(InputStream input=conn.getInputStream(); ByteArrayOutputStream body=new ByteArrayOutputStream()){
                    byte[] buffer=new byte[8192];
                    for(int n;(n=input.read(buffer))!=-1;){
                        if(body.size()+n>1024*1024) throw new IOException("Oversized document");
                        body.write(buffer,0,n);
                    }
                    return Jsoup.parse(new ByteArrayInputStream(body.toByteArray()),charset.find()?charset.group(1):null,page);
                }
            } finally {conn.disconnect();}
        }
        throw new IOException("Too many redirects");
    }

    static FuelPrices load(Context context,long now,Source source) throws Exception {
        SharedPreferences store=context.getSharedPreferences("fuel-prices",Context.MODE_PRIVATE);
        String page=DEFAULT_PAGE;
        try {
            try {page=discover(source.fetch(SITE));} catch(IOException ignored){}
            Document doc=source.fetch(page);
            Map<String,Map<String,String>> stations=new TreeMap<>();
            String date=parseStations(doc,stations);
            Map<String,String> rows=stations.isEmpty()?parse(doc):Collections.emptyMap();
            store.edit().putLong("time",now).putString("page",page)
                .putString("stations",new JSONObject(stations).toString()).putString("date",date)
                .putString("prices",new JSONObject(rows).toString()).apply();
            return new FuelPrices(rows,now,false,page,stations,date);
        } catch(IOException|IllegalArgumentException ex){
            FuelPrices old=saved(context,now,-1);
            if(old==null) throw ex;
            return old;
        }
    }

    /**
     * Prices from the last successful download that is at most one day old, or null.
     * They count as stale when older than freshFor, so a car screen can show them at once.
     */
    static FuelPrices saved(Context context,long now,long freshFor){
        return saved(context,now,freshFor,TimeUnit.DAYS.toMillis(1));
    }

    /** Like saved(context,now,freshFor), but keeps prices up to maxAge old, e.g. for offline use. */
    static FuelPrices saved(Context context,long now,long freshFor,long maxAge){
        SharedPreferences store=context.getSharedPreferences("fuel-prices",Context.MODE_PRIVATE);
        long saved=store.getLong("time",0);
        if(saved<=0 || saved>now || now-saved>maxAge) return null;
        try {
            JSONObject json=new JSONObject(store.getString("prices","{}"));
            Map<String,String> rows=new TreeMap<>();
            for(Iterator<String> it=json.keys();it.hasNext();){
                String key=it.next();
                rows.put(key,json.getString(key));
            }
            Map<String,Map<String,String>> stations=new TreeMap<>();
            JSONObject data=new JSONObject(store.getString("stations","{}"));
            for(Iterator<String> it=data.keys();it.hasNext();){
                String station=it.next();
                JSONObject values=data.getJSONObject(station);
                Map<String,String> products=new LinkedHashMap<>();
                for(Iterator<String> keys=values.keys();keys.hasNext();){
                    String key=keys.next();
                    products.put(key,values.getString(key));
                }
                stations.put(station,products);
            }
            if(rows.isEmpty() && stations.isEmpty()) return null;
            return new FuelPrices(rows,saved,now-saved>freshFor,store.getString("page",DEFAULT_PAGE),stations,store.getString("date",""));
        } catch(org.json.JSONException broken){return null;}
    }
}
