package sk.cockpit;

import android.Manifest;
import android.content.Context;
import android.content.SharedPreferences;
import android.location.Location;
import android.os.*;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import androidx.car.app.*;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.navigation.model.MapController;
import androidx.car.app.navigation.model.MapWithContentTemplate;
import androidx.car.app.model.*;
import androidx.car.app.versioning.CarAppApiLevels;
import androidx.core.graphics.drawable.IconCompat;
import androidx.lifecycle.*;
import java.util.*;
import java.util.concurrent.*;

/**
 * The Cockpit ONO home screen: a map drawn by Android Auto with the driver's position and the
 * best TANK ONO pumps. The first row is the nearest pump ahead; tapping any pump row starts
 * navigation at once. The list follows the car while the screen is open.
 */
final class OnoScreen extends Screen {
    static final long PRICES_FRESH=TimeUnit.MINUTES.toMillis(20);
    /** How long the screen waits for a position and prices before it shows what it has. */
    static final long WAIT=3500;
    /** While the screen is open: how often it looks whether prices are due, and how old they may grow. */
    static final long PRICES_CHECK=TimeUnit.MINUTES.toMillis(1),PRICES_AGAIN=TimeUnit.MINUTES.toMillis(30);
    /** Automatic reorders per visit; each one counts against the host's template limit. */
    static final int REORDERS=2;
    /** A stopped car keeps its direction this long and this near to where it last moved. */
    static final long HEADING_KEEP=TimeUnit.MINUTES.toMillis(3);
    static final double HEADING_KEEP_KM=0.3;
    /** The last position with a direction. */
    private Location moving;

    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private Context strings;
    private final OnoLocator locator;
    final OnoCar car=new OnoCar();
    private final boolean load;
    private final Runnable priceCheck=new Runnable(){
        @Override public void run(){
            if(stations!=null && pricesDue(prices,System.currentTimeMillis()))refreshPrices(true);
            main.postDelayed(this,PRICES_CHECK);
        }
    };
    List<Station> stations;
    FuelPrices prices;
    OnoAverage average=OnoAverage.BUNDLED;
    OnoFilter.Services services=OnoFilter.Services.NONE;
    Location fix;
    private boolean waited,fetching,lastLoading=true,resort=true,autoDone;
    private long visibleSince;
    private int reorders=REORDERS;
    private List<String> shown=Collections.emptyList();
    /** The former switch of the OpenStreetMap trial, still read for drivers who turned it on. */
    static final String OSM="onoOsmMap";
    private OnoCarMap map;
    private final Map<String,Double> drawn=new HashMap<>();

    OnoTrip trip;
    /** Whether the list shows the pumps along the shared route. */
    private boolean onRoute;
    private OnoTrip.State tripState=OnoTrip.State.NONE;
    /** A new share or key on the phone shows at once on an open car screen. */
    private final SharedPreferences.OnSharedPreferenceChangeListener tripChanged=(prefs,key)->{
        if(OnoTrip.DESTINATION.equals(key) || OnoTrip.LINK.equals(key) || OnoTrip.KEY.equals(key)){
            trip.retry();
            tripMoved();
        }
    };

    OnoScreen(CarContext car,Lifecycle visibility){this(car,visibility,true);}

    /** load=false keeps the screen from reading files and the network, for tests. */
    OnoScreen(CarContext car,Lifecycle visibility,boolean load){
        super(car);
        this.load=load;
        strings=Language.context(car);
        locator=new OnoLocator(car,main,this::located);
        trip=new OnoTrip(car,io,main::post,OnoTrip.NETWORK,this::tripMoved);
        Library.prefs(car).registerOnSharedPreferenceChangeListener(tripChanged);
        getLifecycle().addObserver(new DefaultLifecycleObserver(){
            @Override public void onCreate(LifecycleOwner owner){if(load)loadData();}
            @Override public void onDestroy(LifecycleOwner owner){
                locator.stop();
                OnoScreen.this.car.stop();
                Library.prefs(getCarContext()).unregisterOnSharedPreferenceChangeListener(tripChanged);
                if(map!=null)map.use(false);
                main.removeCallbacksAndMessages(null);
                io.shutdownNow();
            }
        });
        // Position and car data follow the whole app on the car screen, not only this screen.
        (visibility==null?getLifecycle():visibility).addObserver(new DefaultLifecycleObserver(){
            @Override public void onStart(LifecycleOwner owner){visible();}
            @Override public void onStop(LifecycleOwner owner){
                locator.stop();
                OnoScreen.this.car.stop();
                main.removeCallbacks(priceCheck);
            }
        });
    }

    private void loadData(){
        Context app=getCarContext().getApplicationContext();
        io.execute(()->{
            List<Station> points=Collections.emptyList();
            try{points=Station.bundled(app,0,0).stations;}catch(java.io.IOException ignored){}
            long now=System.currentTimeMillis();
            // Offline the last price list stays usable whatever its age; the title shows its time.
            FuelPrices saved=FuelPrices.saved(app,now,PRICES_FRESH,Long.MAX_VALUE);
            OnoAverage known=OnoAverage.saved(app,now);
            OnoFilter.Services extras=OnoFilter.Services.read(app);
            List<Station> directory=points;
            main.post(()->{
                stations=directory;
                services=extras;
                average=known;
                if(prices==null)prices=saved;
                // Start the download first, so the list waits for prices instead of changing its title later.
                refreshPrices(false);
                update(true);
            });
        });
    }

    private void visible(){
        visibleSince=SystemClock.elapsedRealtime();
        reorders=REORDERS;
        resort=true;
        if(!load)return;
        trip.retry();
        locator.start();
        car.start(getCarContext(),main::post,()->update(true));
        if(stations!=null)refreshPrices(false);
        main.postDelayed(()->{waited=true;update(true);},WAIT);
        main.removeCallbacks(priceCheck);
        main.postDelayed(priceCheck,PRICES_CHECK);
    }

    private void refreshPrices(boolean force){
        if(fetching || !load)return;
        if(!force && prices!=null && !prices.stale)return;
        fetching=true;
        Context app=getCarContext().getApplicationContext();
        io.execute(()->{
            FuelPrices fresh=null;
            try{fresh=FuelPrices.load(app,System.currentTimeMillis(),FuelPrices::download);}
            catch(Exception unavailable){ /* The stations and saved prices still work offline. */ }
            FuelPrices result=fresh;
            OnoAverage national=OnoAverage.load(app,System.currentTimeMillis(),OnoAverage::download);
            main.post(()->{
                fetching=false;
                average=national;
                pricesArrived(result);
            });
        });
    }

    static boolean pricesDue(FuelPrices prices,long now){
        return prices==null || prices.stale || now-prices.fetched>PRICES_AGAIN;
    }

    /** A failed download gives null or the saved list: neither replaces prices already shown. */
    void pricesArrived(FuelPrices result){
        if(result!=null && (prices==null || !result.stale))prices=result;
        update(true);
    }

    private void tripMoved(){
        if(!load || io.isShutdown())return;
        resort=true;
        trip.update(fix);
        update(true);
    }

    void located(Location next){
        fix=next;
        OnoBoard.Here here=OnoBoard.Here.of(next);
        if(here!=null && !Float.isNaN(here.heading))moving=next;
        if(load && !io.isShutdown())trip.update(next);
        update(false);
    }

    boolean ready(){
        return stations!=null && (fix!=null || waited || !locator.permitted()) && (prices!=null || waited || !fetching);
    }

    private int api(){return api(getCarContext());}
    static int api(CarContext car){
        try{return car.getCarAppApiLevel();}catch(RuntimeException early){return CarAppApiLevels.LEVEL_1;}
    }
    private int limit(int type,int fallback){
        try{return Math.max(1,getCarContext().getCarService(ConstraintManager.class).getContentLimit(type));}
        catch(RuntimeException unavailable){return fallback;}
    }

    String product(){
        return Library.prefs(getCarContext()).getString("onoProduct",car.fuel==null?"Nafta":car.fuel);
    }
    Set<String> stars(){
        return new HashSet<>(Library.prefs(getCarContext()).getStringSet("onoStars",Collections.emptySet()));
    }
    private OnoBoard.Here here(){
        OnoBoard.Here here=OnoBoard.Here.of(fix);
        if(here==null || !Float.isNaN(here.heading) || moving==null)return here;
        long stopped=TimeUnit.NANOSECONDS.toMillis(fix.getElapsedRealtimeNanos()-moving.getElapsedRealtimeNanos());
        if(stopped>HEADING_KEEP || fix.distanceTo(moving)>HEADING_KEEP_KM*1000)return here;
        return new OnoBoard.Here(here.lat,here.lon,moving.getBearing());
    }

    OnoBoard board(){
        java.text.Collator collator=java.text.Collator.getInstance(strings.getResources().getConfiguration().getLocales().get(0));
        OnoFilter filter=new OnoFilter(OnoFilter.needs(getCarContext()),services,prices);
        OnoBoard board=new OnoBoard(stations==null?Collections.emptyList():stations,here(),stars(),product(),prices,car.rangeKm,collator::compare,filter);
        board.average=average;
        return board;
    }

    /** The pumps ahead on the shared route, or the usual choice when there is none. */
    OnoBoard listed(){
        OnoBoard board=board();
        onRoute=false;
        if(trip.state()==OnoTrip.State.READY){
            OnoBoard route=board();
            route.alongRoute(trip.ahead(route.all));
            if(!route.all.isEmpty()){
                onRoute=true;
                return route;
            }
        }
        return board;
    }

    /**
     * Decides the order of the pump rows. A new order counts against the host's template limit,
     * so it changes freely only after loading, on a new visit or on the driver's refresh, and
     * otherwise a few times when another pump becomes the best one. Distances always update.
     */
    void update(boolean content){
        if(!ready()){invalidate();return;}
        boolean changed=content;
        if(trip.state()!=tripState){
            // Another kind of list: build it anew.
            tripState=trip.state();
            resort=true;
            changed=true;
        }
        if(fix!=null){
            OnoBoard board=listed();
            List<String> best=new ArrayList<>();
            for(Station s:board.top(rowLimit()))best.add(s.name);
            if(resort || lastLoading || shown.isEmpty()){
                changed|=!best.equals(shown);
                shown=best;
                resort=false;
            }else if(!best.isEmpty() && !best.get(0).equals(shown.get(0)) && reorders>0){
                reorders--;
                shown=best;
                changed=true;
            }
            for(String name:shown){
                Station s=board.find(name);
                Double before=drawn.get(name);
                if(s!=null && (before==null || Math.abs(before-board.km(s))>=0.05))changed=true;
            }
            autoNavigate(board);
        }
        if(changed || lastLoading)invalidate();
    }

    /** Optional: once per drive, a fresh position starts navigation to the best pump by itself. */
    private void autoNavigate(OnoBoard board){
        if(autoDone || trip.active() || shown.isEmpty() || !OnoLocator.fresh(fix) || fix.getAccuracy()>2000)return;
        if(!Library.prefs(getCarContext()).getBoolean("onoAutoNav",false))return;
        autoDone=true;
        // Only right after opening; a driver who is already browsing is not interrupted.
        if(SystemClock.elapsedRealtime()-visibleSince>20000)return;
        Station s=board.find(shown.get(0));
        if(s!=null)navigate(s,true);
    }

    /** ONO's own map needs a host with Car API 7; older ones keep the host's own map. */
    boolean osm(){
        return api()>=CarAppApiLevels.LEVEL_7 && OnoBaseMap.current(getCarContext())!=OnoBaseMap.GOOGLE;
    }

    private Template osmTemplate(){
        if(map==null)map=new OnoCarMap(getCarContext(),main,this::pinTapped);
        map.use(true);
        ListTemplate.Builder list=new ListTemplate.Builder().setHeaderAction(Action.APP_ICON);
        if(!ready()){
            lastLoading=true;
            list.setTitle("TANK ONO").setLoading(true);
        }else{
            lastLoading=false;
            OnoBoard board=listed();
            list.setTitle(title(board)).setSingleList(items(board));
            map.show(pins(board),fix==null?null:new double[]{fix.getLatitude(),fix.getLongitude()},
                fix!=null && fix.hasBearing() && fix.getSpeed()>2?fix.getBearing():Float.NaN);
        }
        ActionStrip controls=new ActionStrip.Builder().addAction(Action.PAN)
            .addAction(action(R.drawable.ono_zoom_in,()->map.zoom(1)))
            .addAction(action(R.drawable.ono_zoom_out,()->map.zoom(-1)))
            .addAction(action(R.drawable.ono_recenter,()->{map.recenter();driverRefresh();})).build();
        return new MapWithContentTemplate.Builder().setContentTemplate(list.build())
            .setMapController(new MapController.Builder().setMapActionStrip(controls).build())
            .setActionStrip(actions()).build();
    }

    /** The listed pumps in row order; the lowest price among different ones is marked. */
    List<OnoMapRenderer.Pin> pins(OnoBoard board){
        List<Station> listed=new ArrayList<>();
        for(String name:shown){
            Station s=board.find(name);
            if(s!=null)listed.add(s);
        }
        double low=Double.MAX_VALUE,high=-Double.MAX_VALUE;
        for(Station s:listed)if(board.price(s)!=null){
            low=Math.min(low,OnoBoard.value(board.price(s)));
            high=Math.max(high,OnoBoard.value(board.price(s)));
        }
        List<OnoMapRenderer.Pin> pins=new ArrayList<>();
        for(Station s:listed)pins.add(new OnoMapRenderer.Pin(s.lat,s.lon,board.price(s),s.name.replace("ČS ",""),
            board.starred(s),board.price(s)!=null && low<high && OnoBoard.value(board.price(s))==low));
        return pins;
    }

    private void pinTapped(int index){
        if(!ready())return;
        List<OnoMapRenderer.Pin> pins=pins(listed());
        if(index>=pins.size())return;
        OnoMapRenderer.Pin pin=pins.get(index);
        for(Station s:stations)if(s.lat==pin.lat && s.lon==pin.lon){
            detail(s);
            return;
        }
    }

    @Override public Template onGetTemplate(){
        strings=Language.context(getCarContext()); // the language can change in the settings
        if(osm())return osmTemplate();
        if(map!=null)map.use(false);
        PlaceListMapTemplate.Builder template=new PlaceListMapTemplate.Builder().setHeaderAction(Action.APP_ICON)
            .setCurrentLocationEnabled(locator.permitted()).setActionStrip(actions());
        if(api()>=CarAppApiLevels.LEVEL_5)template.setOnContentRefreshListener(this::driverRefresh);
        if(!ready()){
            lastLoading=true;
            return template.setTitle("TANK ONO").setLoading(true).build();
        }
        lastLoading=false;
        OnoBoard board=listed();
        return template.setTitle(title(board)).setItemList(items(board)).build();
    }

    CharSequence title(OnoBoard board){
        // The car header is narrow: a short fuel name keeps the price and comparison visible.
        String text=board.summary(strings).replace(board.product+" "+board.board.common+" Kč/l",
            shortFuel(board.product)+" "+board.board.common);
        // Mapy.com asks to be named next to its routes.
        if(onRoute)text=strings.getString(R.string.ono_route_title,text);
        if(Double.isNaN(car.rangeKm))return car.low?text+" · "+strings.getString(R.string.ono_low):text;
        SpannableStringBuilder title=new SpannableStringBuilder(text).append(" · ")
            .append(strings.getString(car.low?R.string.ono_low:R.string.ono_range)).append(" ");
        int start=title.length();
        title.append("km");
        title.setSpan(DistanceSpan.create(distance(car.rangeKm)),start,title.length(),Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        return title;
    }

    static CarIcon logo(CarContext car){
        return new CarIcon.Builder(IconCompat.createWithResource(car,R.drawable.ono_mark)).build();
    }

    static String shortFuel(String fuel){return fuel.replace("Natural ","N").replace(" Plus","+");}

    private ItemList items(OnoBoard board){
        ItemList.Builder list=new ItemList.Builder().setNoItemsMessage(board.filter!=null && board.filter.active() && board.all.isEmpty()
            && stations!=null && !stations.isEmpty()?strings.getString(R.string.ono_filter_empty,board.filter.label()):strings.getString(R.string.ono_missing));
        int limit=limit(ConstraintManager.CONTENT_LIMIT_TYPE_PLACE_LIST,6);
        if(!locator.permitted()){
            list.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_allow))
                .addText(strings.getString(R.string.ono_allow_text)).setBrowsable(true)
                .setOnClickListener(ParkedOnlyOnClickListener.create(this::askLocation)).build());
        }
        if(fix==null){
            if(locator.permitted())list.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_no_fix))
                .addText(strings.getString(R.string.ono_no_fix_text)).setBrowsable(true).setOnClickListener(this::driverRefresh).build());
            // Without a position the rows cannot show a distance, so they open the station detail.
            int room=Math.max(0,limit-3);
            for(Station s:board.favorites()){
                if(room--<=0)break;
                list.addItem(new Row.Builder().setTitle("★ "+s.name).setBrowsable(true).setOnClickListener(()->detail(s)).build());
            }
            list.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_alpha)).setBrowsable(true)
                .setOnClickListener(this::all).build());
            drawn.clear();
            return list.build();
        }
        drawn.clear();
        if(showOnward())list.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_drive_on))
            .addText(strings.getString(R.string.ono_drive_on_text)).setBrowsable(true).setOnClickListener(this::driveOn).build());
        for(String name:shown){
            Station s=board.find(name);
            OnoBoard from=board;
            // A passed pump of the route keeps its row until the list may change again.
            if(s==null && onRoute){
                from=board();
                s=from.find(name);
            }
            if(s==null)continue;
            Station pump=s;
            drawn.put(name,from.km(pump));
            list.addItem(pumpRow(strings,logo(getCarContext()),from,pump,()->tap(pump)));
        }
        if(trip.active())list.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_trip_row))
            .addText(tripText()).setBrowsable(true).setOnClickListener(()->push(new TripScreen())).build());
        return list.build();
    }

    /** Rows are kept for the trip itself and for driving on. */
    private int rowLimit(){
        int limit=limit(ConstraintManager.CONTENT_LIMIT_TYPE_PLACE_LIST,6);
        if(trip.active())limit--;
        if(showOnward())limit--;
        return Math.max(1,limit);
    }

    String tripText(){
        int text=switch(trip.state()){
            case NO_KEY -> R.string.ono_trip_no_key;
            case BAD_KEY -> R.string.ono_trip_bad_key;
            case LINK_WAITING -> R.string.ono_trip_link;
            case FAILED -> R.string.ono_trip_failed;
            case READY -> onRoute?R.string.ono_trip_ready:R.string.ono_trip_no_pump;
            case WAITING_FOR_POSITION, NONE -> R.string.ono_no_fix;
            case LOADING -> R.string.ono_trip_loading;
        };
        return trip.state()==OnoTrip.State.READY && onRoute?strings.getString(text,Math.round(trip.left())):strings.getString(text);
    }

    /** What the trip is doing, and the way to drop it. */
    private final class TripScreen extends Screen {
        TripScreen(){super(OnoScreen.this.getCarContext());}
        @SuppressWarnings("deprecation")
        @Override public Template onGetTemplate(){
            return new MessageTemplate.Builder(tripText()).setTitle(strings.getString(R.string.ono_trip_row))
                .setHeaderAction(Action.BACK)
                .addAction(new Action.Builder().setTitle(strings.getString(R.string.ono_trip_cancel)).setOnClickListener(()->{
                    OnoTrip.clear(getCarContext());
                    tripMoved();
                    getScreenManager().pop();
                }).build()).build();
        }
    }

    /** A pump with its marker on the map, distance, exceptions and a direct tap action. */
    /**
     * A pump row tap opens the detail with price, distance, detour and a large Navigate button;
     * navigation starts only from there (the owner's choice in 0.19.1).
     */
    void tap(Station s){detail(s);}

    static Row pumpRow(Context strings,CarIcon logo,OnoBoard board,Station s,OnClickListener tap){
        boolean star=board.starred(s);
        Row.Builder row=new Row.Builder().setTitle((star?"★ ":"")+s.name).addText(line(strings,board,s));
        // The row opens another screen, so it is browsable.
        row.setBrowsable(true);
        // The ONO logo stands out on the map far better than the host's small numbers.
        PlaceMarker.Builder marker=new PlaceMarker.Builder().setIcon(logo,PlaceMarker.TYPE_IMAGE);
        row.setMetadata(new Metadata.Builder().setPlace(new Place.Builder(CarLocation.create(s.lat,s.lon))
            .setMarker(marker.build()).build()).build());
        return row.setOnClickListener(tap).build();
    }

    /** Distance, then only what the driver should notice: a different price, behind, out of range. */
    static CharSequence line(Context strings,OnoBoard board,Station s){
        SpannableStringBuilder text=new SpannableStringBuilder();
        if(!Double.isNaN(board.km(s))){
            text.append("km");
            text.setSpan(DistanceSpan.create(distance(board.km(s))),0,text.length(),Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
        }
        String price=board.exception(s);
        if(price!=null)append(text,price+" Kč/l",board.compareToCommon(s)<0?CarColor.GREEN:board.compareToCommon(s)>0?CarColor.RED:null);
        else if(board.price(s)==null && !board.board.prices.isEmpty())append(text,strings.getString(R.string.ono_no_price),null);
        if(board.behind(s))append(text,strings.getString(R.string.ono_behind),null);
        else if(board.onTheWay(s))append(text,strings.getString(R.string.ono_on_way),CarColor.GREEN);
        else if(board.detourMinutes(s)>0)append(text,strings.getString(R.string.ono_detour,board.detourMinutes(s)),null);
        if(board.far(s))append(text,strings.getString(R.string.ono_far),CarColor.RED);
        String next=next(strings,board,s);
        if(next!=null)append(text,next,null);
        if(text.length()==0)text.append(board.price(s)==null?strings.getString(R.string.ono_no_price):board.price(s)+" Kč/l");
        return text;
    }
    /** On a shared route: how far the following pump is, so the driver knows whether to fill up now. */
    static String next(Context strings,OnoBoard board,Station s){
        if(!board.alongRoute() || board.find(s.name)==null)return null;
        double km=board.nextAfter(s);
        return Double.isNaN(km)?strings.getString(R.string.ono_last_pump)
            :strings.getString(R.string.ono_next_pump,Math.max(1,Math.round(km)));
    }
    private static void append(SpannableStringBuilder text,String part,CarColor color){
        if(text.length()>0)text.append(" · ");
        int start=text.length();
        text.append(part);
        if(color!=null)text.setSpan(ForegroundCarColorSpan.create(color),start,text.length(),Spanned.SPAN_INCLUSIVE_EXCLUSIVE);
    }

    /** Metres below one kilometre, one decimal below ten, whole kilometres above. */
    static Distance distance(double km){
        if(km<1)return Distance.create(Math.max(10,Math.round(km*100)*10),Distance.UNIT_METERS);
        if(km<10)return Distance.create(Math.round(km*10)/10.0,Distance.UNIT_KILOMETERS_P1);
        return Distance.create(Math.round(km),Distance.UNIT_KILOMETERS);
    }

    private ActionStrip actions(){
        // Icons only, so that all four fit beside the list. Four is the host's maximum: on old hosts
        // Refresh takes the place of the fuel shortcut, which is also in the settings.
        ActionStrip.Builder strip=new ActionStrip.Builder()
            .addAction(action(R.drawable.ono_gear,()->push(new OnoSettings(getCarContext(),this))));
        if(api()>=CarAppApiLevels.LEVEL_5)
            strip.addAction(action(R.drawable.ic_fuel,()->push(new OnoPages.Fuel(getCarContext(),strings,prices,product()))));
        strip.addAction(action(R.drawable.ono_star,()->push(new OnoPages.Favorites(getCarContext(),strings,this))))
            .addAction(action(R.drawable.ono_list,this::all));
        if(api()<CarAppApiLevels.LEVEL_5)strip.addAction(new Action.Builder().setTitle(strings.getString(R.string.ono_refresh))
            .setOnClickListener(this::driverRefresh).build());
        return strip.build();
    }
    private Action action(int icon,OnClickListener click){
        return new Action.Builder().setIcon(new CarIcon.Builder(IconCompat.createWithResource(getCarContext(),icon))
            .setTint(CarColor.DEFAULT).build()).setOnClickListener(click).build();
    }
    private void push(Screen screen){
        autoDone=true;
        getScreenManager().push(screen);
    }
    private void all(){push(new OnoPages.All(getCarContext(),strings,this));}
    void detail(Station s){push(new OnoPages.Detail(getCarContext(),strings,this,s));}

    /** The driver's refresh does not count against the template limit, so the order may change. */
    void driverRefresh(){
        autoDone=true;
        resort=true;
        trip.retry();
        locator.refresh();
        if(prices==null || System.currentTimeMillis()-prices.fetched>TimeUnit.MINUTES.toMillis(2))refreshPrices(true);
        update(true);
    }

    private void askLocation(){
        autoDone=true;
        CarToast.makeText(getCarContext(),strings.getString(R.string.ono_look_phone),CarToast.LENGTH_LONG).show();
        try{
            getCarContext().requestPermissions(Arrays.asList(Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION),(granted,rejected)->{
                    resort=true;
                    locator.start();
                    update(true);
                });
        }catch(RuntimeException unavailable){
            CarToast.makeText(getCarContext(),strings.getString(R.string.ono_perm_denied),CarToast.LENGTH_LONG).show();
        }
    }

    void navigate(Station s,boolean automatic){
        autoDone=true;
        try{
            getCarContext().startCarApp(OnoBoard.navigation(s));
            OnoStats.navigated(getCarContext(),s.name);
            if(trip.active()){
                OnoTrip.stopped(getCarContext(),true);
                settingsChanged();
            }
            if(automatic)CarToast.makeText(getCarContext(),strings.getString(R.string.ono_auto_started,s.name),CarToast.LENGTH_LONG).show();
        }catch(RuntimeException ex){
            CarToast.makeText(getCarContext(),strings.getString(R.string.ono_nav_error),CarToast.LENGTH_LONG).show();
        }
    }

    /** The shared destination to lead to again after a pump, or null. */
    private OnoShare.Destination onward(){
        return OnoTrip.saved(getCarContext(),System.currentTimeMillis());
    }

    /** Navigation to the destination again; stops of the shared route cannot be handed over. */
    private void driveOn(){
        autoDone=true;
        OnoShare.Destination to=onward();
        if(to==null)return;
        try{
            getCarContext().startCarApp(OnoBoard.navigation(to.lat,to.lon));
            OnoTrip.stopped(getCarContext(),false);
            settingsChanged();
        }catch(RuntimeException ex){
            CarToast.makeText(getCarContext(),strings.getString(R.string.ono_nav_error),CarToast.LENGTH_LONG).show();
        }
    }

    private boolean showOnward(){return OnoTrip.stopped(getCarContext()) && onward()!=null;}

    /** Fuel, filters or language changed in the settings: the list is built anew. */
    void settingsChanged(){
        resort=true;
        update(true);
    }

    void toggleStar(Station s){
        SharedPreferences prefs=Library.prefs(getCarContext());
        Set<String> stars=stars();
        if(!stars.remove(s.name))stars.add(s.name);
        prefs.edit().putStringSet("onoStars",stars).apply();
        update(true);
    }
}
