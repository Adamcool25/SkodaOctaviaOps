package sk.cockpit;

import android.content.Context;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import androidx.car.app.CarContext;
import androidx.car.app.CarToast;
import androidx.car.app.Screen;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.model.*;
import androidx.car.app.versioning.CarAppApiLevels;
import java.util.*;

/** The few screens behind the Cockpit ONO home screen. Each is at most one tap from a pump. */
final class OnoPages {
    private OnoPages(){}

    static int limit(CarContext car,int type,int fallback){
        try{return Math.max(1,car.getCarService(ConstraintManager.class).getContentLimit(type));}
        catch(RuntimeException unavailable){return fallback;}
    }

    /** Fuel choice in the car, with the shared price of each fuel. One tap selects and returns. */
    static final class Fuel extends Screen {
        private final Context strings;
        private final FuelPrices prices;
        private final String current;
        Fuel(CarContext car,Context strings,FuelPrices prices,String current){
            super(car);
            this.strings=strings;
            this.prices=prices;
            this.current=current;
        }
        static List<String> choices(FuelPrices prices,String current){
            Set<String> fuels=new LinkedHashSet<>(Arrays.asList(OnoBoard.FUELS));
            if(prices!=null)for(Map<String,String> row:prices.stations.values())fuels.addAll(row.keySet());
            fuels.add(current);
            return new ArrayList<>(fuels);
        }
        @SuppressWarnings("deprecation")
        @Override public Template onGetTemplate(){
            List<String> fuels=choices(prices,current);
            int max=limit(getCarContext(),ConstraintManager.CONTENT_LIMIT_TYPE_LIST,6);
            if(fuels.size()>max){
                fuels=new ArrayList<>(fuels.subList(0,max));
                if(!fuels.contains(current))fuels.set(max-1,current);
            }
            List<String> shown=fuels;
            ItemList.Builder list=new ItemList.Builder();
            for(String fuel:shown){
                Row.Builder row=new Row.Builder().setTitle(fuel);
                String price=OnoBoard.commonPrice(prices,fuel);
                if(price!=null)row.addText(price+" Kč/l");
                list.addItem(row.build());
            }
            list.setSelectedIndex(Math.max(0,shown.indexOf(current)));
            list.setOnSelectedListener(index->{
                Library.prefs(getCarContext()).edit().putString("onoProduct",shown.get(index)).apply();
                getScreenManager().pop();
            });
            return new ListTemplate.Builder().setTitle(strings.getString(R.string.ono_fuel_title))
                .setHeaderAction(Action.BACK).setSingleList(list.build()).build();
        }
    }

    /** Favourite pumps on the map, nearest first; a tap navigates like on the home screen. */
    static final class Favorites extends Screen {
        private final Context strings;
        private final OnoScreen home;
        Favorites(CarContext car,Context strings,OnoScreen home){
            super(car);
            this.strings=strings;
            this.home=home;
        }
        @Override public Template onGetTemplate(){
            OnoBoard board=home.board();
            ItemList.Builder list=new ItemList.Builder().setNoItemsMessage(strings.getString(R.string.ono_no_stars));
            int max=limit(getCarContext(),ConstraintManager.CONTENT_LIMIT_TYPE_PLACE_LIST,6);
                        for(Station s:board.favorites()){
                if(max--<=0)break;
                if(board.here==null)list.addItem(new Row.Builder().setTitle("★ "+s.name).setBrowsable(true)
                    .setOnClickListener(()->home.detail(s)).build());
                else list.addItem(OnoScreen.pumpRow(strings,OnoScreen.logo(getCarContext()),board,s,()->home.tap(s)));
            }
            return new PlaceListMapTemplate.Builder().setHeaderAction(Action.BACK).setTitle(strings.getString(R.string.ono_stars))
                .setCurrentLocationEnabled(board.here!=null).setItemList(list.build()).build();
        }
    }

    /** Every station, nearest first with a position and A–Z without. A tap opens the detail. */
    static final class All extends Screen {
        private final Context strings;
        private final OnoScreen home;
        All(CarContext car,Context strings,OnoScreen home){
            super(car);
            this.strings=strings;
            this.home=home;
        }
        @SuppressWarnings("deprecation")
        @Override public Template onGetTemplate(){
            OnoBoard board=home.board();
            ItemList.Builder list=new ItemList.Builder().setNoItemsMessage(strings.getString(R.string.ono_missing));
            int max=limit(getCarContext(),ConstraintManager.CONTENT_LIMIT_TYPE_LIST,6);
            for(Station s:board.all){
                if(max--<=0)break;
                Row.Builder row=new Row.Builder().setTitle((board.starred(s)?"★ ":"")+s.name).setBrowsable(true)
                    .setOnClickListener(()->home.detail(s));
                CharSequence line=board.here==null?null:OnoScreen.line(strings,board,s);
                if(line==null && board.exception(s)!=null)line=board.exception(s)+" Kč/l";
                if(line!=null)row.addText(line);
                list.addItem(row.build());
            }
            String title=strings.getString(R.string.ono_all_title)+(board.here==null?" · A–Z":"");
            return new ListTemplate.Builder().setTitle(title).setHeaderAction(Action.BACK).setSingleList(list.build()).build();
        }
    }

    /** One pump: my fuel price with validity, distance, other fuels, Navigate and the star. */
    static final class Detail extends Screen {
        private final Context strings;
        private final OnoScreen home;
        private final Station station;
        Detail(CarContext car,Context strings,OnoScreen home,Station station){
            super(car);
            this.strings=strings;
            this.home=home;
            this.station=station;
        }
        @SuppressWarnings("deprecation")
        @Override public Template onGetTemplate(){
            // Road kilometres when the pump is on the shared route.
            OnoBoard listed=home.listed();
            OnoBoard board=listed.find(station.name)!=null?listed:home.board();
            Pane.Builder pane=new Pane.Builder();
            String price=board.price(station);
            Row.Builder mine=new Row.Builder().setTitle(board.product+" · "+(price==null?strings.getString(R.string.ono_no_price):price+" Kč/l"));
            if(price!=null && board.prices!=null && !board.prices.validFrom.isEmpty()){
                String stale=OnoBoard.staleLabel(strings,board.prices,System.currentTimeMillis());
                mine.addText(strings.getString(R.string.valid_from,board.prices.validFrom)+(stale==null?"":" · "+stale));
            }
            CharSequence compare=compare(strings,board.average,board.product,price,OnoSavings.tank(getCarContext()));
            if(compare!=null)mine.addText(compare);
            pane.addRow(mine.build());
            if(!Double.isNaN(board.km(station))){
                SpannableStringBuilder distance=new SpannableStringBuilder("km");
                distance.setSpan(DistanceSpan.create(OnoScreen.distance(board.km(station))),0,distance.length(),Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
                Row.Builder far=new Row.Builder().setTitle(strings.getString(board.alongRoute()?R.string.ono_distance_route:R.string.ono_distance)).addText(distance);
                if(board.behind(station))far.addText(strings.getString(R.string.ono_behind));
                else if(board.onTheWay(station))far.addText(strings.getString(R.string.ono_on_way));
                else if(board.detourMinutes(station)>0)far.addText(strings.getString(R.string.ono_detour,board.detourMinutes(station)));
                String next=OnoScreen.next(strings,board,station);
                if(next!=null)far.addText(next);
                pane.addRow(far.build());
            }
            Map<String,String> all=board.prices==null?null:board.prices.stations.get(station.name);
            if(all!=null && all.size()>1){
                StringJoiner others=new StringJoiner(" · ");
                all.forEach((fuel,value)->{if(!fuel.equals(board.product))others.add(fuel+" "+value);});
                pane.addRow(new Row.Builder().setTitle(strings.getString(R.string.ono_other_prices)).addText(others.toString()).build());
            }
            Action.Builder go=new Action.Builder().setTitle(strings.getString(R.string.ono_navigate))
                .setOnClickListener(()->home.navigate(station,false));
            if(OnoScreen.api(getCarContext())>=CarAppApiLevels.LEVEL_4)go.setFlags(Action.FLAG_PRIMARY);
            pane.addAction(go.build());
            pane.addAction(new Action.Builder().setTitle(strings.getString(board.starred(station)?R.string.ono_star_remove:R.string.ono_star_add))
                .setOnClickListener(()->{home.toggleStar(station);invalidate();}).build());
            Double saving=OnoSavings.perTank(OnoAverage.difference(price,board.average==null?null:board.average.of(board.product)),OnoSavings.tank(getCarContext()));
            ActionStrip strip=new ActionStrip.Builder().addAction(new Action.Builder().setTitle(strings.getString(R.string.ono_filled))
                .setOnClickListener(()->filled(saving)).build()).build();
            return new PaneTemplate.Builder(pane.build()).setTitle((board.starred(station)?"★ ":"")+station.name)
                .setHeaderAction(Action.BACK).setActionStrip(strip).build();
        }

        /** One tap after filling up adds one tank to this month's and year's savings. */
        void filled(Double saving){
            OnoSavings.filled(getCarContext(),java.time.LocalDate.now(),saving);
            String text=saving==null?strings.getString(R.string.ono_filled_counted)
                :strings.getString(R.string.ono_filled_saved,OnoSavings.kc(saving));
            CarToast.makeText(getCarContext(),text,CarToast.LENGTH_LONG).show();
        }
    }

    /** "o 4,28 Kč/l levněji než průměr ČR · na 45 l ušetříte 193 Kč", or null without an average. */
    static String compare(Context strings,OnoAverage average,String fuel,String price,int tank){
        if(average==null)return null;
        Double diff=OnoAverage.difference(price,average.of(fuel));
        if(diff==null)return null;
        String line=strings.getString(diff<=0?R.string.ono_cheaper:R.string.ono_dearer,OnoAverage.money(Math.abs(diff)));
        Double saving=OnoSavings.perTank(diff,tank);
        if(saving!=null && Math.round(saving)!=0)line+=" · "+strings.getString(saving>0?R.string.ono_tank_saving:R.string.ono_tank_extra,tank,OnoSavings.kc(Math.abs(saving)));
        return line;
    }
}
