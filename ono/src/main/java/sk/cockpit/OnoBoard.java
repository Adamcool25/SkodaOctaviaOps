package sk.cockpit;

import android.content.Context;
import android.content.Intent;
import android.location.Location;
import android.net.Uri;
import androidx.car.app.CarContext;
import androidx.car.app.hardware.info.EnergyProfile;
import java.util.*;

/**
 * Orders TANK ONO stations for a driver. With a known position the best pump comes first:
 * the nearest one ahead of a moving car, then the others by distance. Stations behind the car,
 * or beyond the range the car reports, move down but stay in the list.
 */
final class OnoBoard {
    /** About 22 km/h: slower cars turn easily, so the direction does not matter yet. */
    static final float MOVING=6f;
    /** Pumps this close count as near whatever the direction. */
    static final double NEAR_KM=2;
    /** A straight line is shorter than the road; used only to compare with the car's range. */
    static final double ROAD=1.25;
    static final String[] FUELS={"Nafta","Nafta Plus","Natural 95","Natural 95 Plus","Natural 98","LPG","AdBlue"};

    /** Where the car is. The heading is NaN when unknown or when the car stands or crawls. */
    static final class Here {
        final double lat,lon;
        final float heading;
        Here(double lat,double lon,float heading){
            this.lat=lat;
            this.lon=lon;
            this.heading=heading;
        }
        static Here of(Location fix){
            if(fix==null)return null;
            boolean moving=fix.hasBearing() && fix.hasSpeed() && fix.getSpeed()>=MOVING;
            return new Here(fix.getLatitude(),fix.getLongitude(),moving?fix.getBearing():Float.NaN);
        }
    }

    final List<Station> all;
    final Here here;
    final Set<String> stars;
    final String product;
    final FuelPrices prices;
    final FuelBoard board;
    final double rangeKm;
    final OnoFilter filter;
    /** National average for the comparison, or null. */
    OnoAverage average;
    private final Map<String,Double> km=new HashMap<>();

    OnoBoard(List<Station> stations,Here here,Set<String> stars,String product,FuelPrices prices,double rangeKm,Comparator<String> names){
        this(stations,here,stars,product,prices,rangeKm,names,null);
    }

    OnoBoard(List<Station> stations,Here here,Set<String> stars,String product,FuelPrices prices,double rangeKm,Comparator<String> names,OnoFilter filter){
        this.here=here;
        this.stars=stars;
        this.product=product;
        this.prices=prices;
        this.rangeKm=rangeKm;
        this.filter=filter;
        all=new ArrayList<>(filter==null?stations:filter.apply(stations));
        if(here!=null)for(Station s:all)km.put(s.name,s.km(here.lat,here.lon));
        Comparator<Station> byName=Comparator.comparing(s->s.name,names);
        all.sort(here==null?byName:Comparator.comparingDouble(this::score).thenComparing(byName));
        board=new FuelBoard(prices==null?Collections.emptyMap():prices.stations,product,stars,Collections.emptyMap(),false,false);
    }

    private boolean alongRoute;
    /** Kilometres are road kilometres of the shared route. */
    boolean alongRoute(){return alongRoute;}

    /** Keeps only the pumps ahead on the route, nearest first, with road kilometres. */
    void alongRoute(Map<String,Double> ahead){
        alongRoute=true;
        km.clear();
        km.putAll(ahead);
        all.removeIf(s->!ahead.containsKey(s.name));
        all.sort(Comparator.comparingDouble(this::km));
    }

    /** Road kilometres from this pump to the next one on the route, NaN after the last one. */
    double nextAfter(Station s){
        int at=all.indexOf(s);
        return at<0 || at+1>=all.size()?Double.NaN:km(all.get(at+1))-km(s);
    }

    double km(Station s){
        Double value=km.get(s.name);
        return value==null?Double.NaN:value;
    }
    boolean starred(Station s){return stars.contains(s.name);}

    /** A moving car would have to turn around for this pump. */
    boolean behind(Station s){
        if(alongRoute || here==null || Float.isNaN(here.heading) || km(s)<=NEAR_KM)return false;
        return angle(bearing(here.lat,here.lon,s.lat,s.lon),here.heading)>100;
    }
    /** Probably out of reach with the fuel the car reports. */
    boolean far(Station s){return !Double.isNaN(rangeKm) && here!=null && km(s)*(alongRoute?1:ROAD)>rangeKm;}

    /** Average speed on the way to a pump and back, for the detour estimate. */
    static final double DETOUR_KMH=50;

    /**
     * Extra road kilometres if the driver keeps the current direction, leaves for this pump and
     * comes back: twice the sideways offset ahead, or there and back for a pump behind.
     * NaN when the car stands or the direction is unknown. A guess: the app does not see the route.
     */
    double detourKm(Station s){
        if(alongRoute || here==null || Float.isNaN(here.heading))return Double.NaN;
        double d=km(s);
        if(behind(s))return 2*d*ROAD;
        double off=angle(bearing(here.lat,here.lon,s.lat,s.lon),here.heading);
        return 2*d*Math.sin(Math.toRadians(Math.min(90,off)))*ROAD;
    }
    /** Detour in whole minutes, at least one for leaving the road; -1 when unknown. */
    int detourMinutes(Station s){
        double extra=detourKm(s);
        if(Double.isNaN(extra))return -1;
        return (int)Math.round(extra/DETOUR_KMH*60)+1;
    }
    /** On the way: at most two minutes off the current direction. */
    boolean onTheWay(Station s){int m=detourMinutes(s);return m>=0 && m<=2;}

    double score(Station s){
        double d=km(s);
        if(behind(s))d=d*2+4;
        else if(!Double.isNaN(detourKm(s)) && d>NEAR_KM)d+=detourKm(s);
        if(far(s))d+=10000;
        return d;
    }

    String price(Station s){return board.prices.get(s.name);}
    String common(){return board.common;}
    /** Price shown next to the station only when it differs from the shared price. */
    String exception(Station s){
        String price=price(s);
        return price==null || price.equals(board.common)?null:price;
    }
    /** Negative when the station is cheaper than the shared price. */
    int compareToCommon(Station s){
        String price=price(s);
        if(price==null || board.common==null)return 0;
        return Double.compare(value(price),value(board.common));
    }
    static double value(String price){return Double.parseDouble(price.replace(',','.'));}

    List<Station> top(int max){return new ArrayList<>(all.subList(0,Math.min(Math.max(0,max),all.size())));}
    List<Station> favorites(){
        List<Station> list=new ArrayList<>();
        for(Station s:all)if(starred(s))list.add(s);
        return list;
    }
    Station find(String name){
        for(Station s:all)if(s.name.equals(name))return s;
        return null;
    }

    /** "uložená cena z 16. 12. 14:05" when the prices are older than a fresh download. */
    static String staleLabel(Context c,FuelPrices prices,long now){
        if(prices==null || !prices.stale)return null;
        return c.getString(R.string.ono_cached_at,when(prices.fetched,now));
    }
    /** "14:05" today, otherwise "16. 12. 14:05". */
    static String when(long time,long now){
        java.time.ZoneId zone=java.time.ZoneId.systemDefault();
        java.time.LocalDateTime t=java.time.Instant.ofEpochMilli(time).atZone(zone).toLocalDateTime();
        String clock=String.format(Locale.ROOT,"%d:%02d",t.getHour(),t.getMinute());
        if(t.toLocalDate().equals(java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()))return clock;
        return t.getDayOfMonth()+". "+t.getMonthValue()+". "+clock;
    }

    /** Shared price minus the national average, Kč/l; null when either is unknown. */
    Double belowAverage(){
        return average==null?null:OnoAverage.difference(board.common,average.of(product));
    }

    String summary(Context c){
        String label=staleLabel(c,prices,System.currentTimeMillis());
        String stale=label==null?"":" · "+label;
        if(filter!=null && filter.active())stale=" · "+filter.label()+stale;
        Double diff=belowAverage();
        String vs=diff==null?"":" · "+c.getString(R.string.ono_vs_cz_short,(diff<=0?"−":"+")+OnoAverage.money(Math.abs(diff)));
        if(board.common!=null)return product+" "+board.common+" Kč/l"+vs+stale;
        return product+" · "+c.getString(board.prices.isEmpty()?R.string.ono_no_price:R.string.ono_varies);
    }

    /** Shared price of every fuel, for the fuel choice in the car. */
    static String commonPrice(FuelPrices prices,String fuel){
        if(prices==null)return null;
        return new FuelBoard(prices.stations,fuel,Collections.emptySet(),Collections.emptyMap(),false,false).common;
    }

    /** Hands the station to the navigation app the driver uses in Android Auto. */
    static Intent navigation(Station s){
        return new Intent(CarContext.ACTION_NAVIGATE,Uri.parse("geo:"+s.coordinates()));
    }
    static Intent navigation(double lat,double lon){
        return new Intent(CarContext.ACTION_NAVIGATE,Uri.parse("geo:"+lat+","+lon));
    }

    /** The TANK ONO fuel that matches what the car reports, or null. */
    static String fuelOf(List<Integer> types){
        if(types==null)return null;
        if(types.contains(EnergyProfile.FUEL_TYPE_DIESEL_1) || types.contains(EnergyProfile.FUEL_TYPE_DIESEL_2)
            || types.contains(EnergyProfile.FUEL_TYPE_BIODIESEL))return "Nafta";
        if(types.contains(EnergyProfile.FUEL_TYPE_UNLEADED) || types.contains(EnergyProfile.FUEL_TYPE_E85))return "Natural 95";
        if(types.contains(EnergyProfile.FUEL_TYPE_LPG))return "LPG";
        return null;
    }

    /** Initial great-circle bearing in degrees from north. */
    static double bearing(double lat1,double lon1,double lat2,double lon2){
        double f1=Math.toRadians(lat1),f2=Math.toRadians(lat2),dl=Math.toRadians(lon2-lon1);
        double y=Math.sin(dl)*Math.cos(f2);
        double x=Math.cos(f1)*Math.sin(f2)-Math.sin(f1)*Math.cos(f2)*Math.cos(dl);
        return (Math.toDegrees(Math.atan2(y,x))+360)%360;
    }
    /** Smallest angle between two bearings, 0 to 180 degrees. */
    static double angle(double a,double b){
        double d=Math.abs(a-b)%360;
        return d>180?360-d:d;
    }
}
