package sk.cockpit;

import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.net.Uri;
import android.os.*;
import androidx.core.os.CancellationSignal;
import androidx.car.app.*;
import androidx.car.app.constraints.ConstraintManager;
import androidx.car.app.model.*;
import androidx.core.location.LocationManagerCompat;
import androidx.lifecycle.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Consumer;

final class OnoScreen extends Screen {
    private final ExecutorService io=Executors.newSingleThreadExecutor();
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Context strings;
    private CancellationSignal signal;
    private int generation;
    private Location position;
    private List<Station> stations;
    private FuelPrices prices;
    private boolean locating,fetching,waitForPrices;

    OnoScreen(CarContext car){
        super(car);
        strings=Language.context(car);
        getLifecycle().addObserver(new DefaultLifecycleObserver(){
            @Override public void onCreate(LifecycleOwner owner){refresh();}
            @Override public void onDestroy(LifecycleOwner owner){
                generation++;
                if(signal!=null)signal.cancel();
                main.removeCallbacksAndMessages(null);
                io.shutdownNow();
            }
        });
    }

    private void refresh(){
        int request=++generation;
        position=null;
        prices=null;
        fetching=true;
        waitForPrices=true;
        // Allow browsing even if the price website takes longer than the location fix.
        main.postDelayed(()->{
            if(request==generation && fetching){
                waitForPrices=false;
                invalidate();
            }
        },5000);
        locating=true;
        Context app=getCarContext().getApplicationContext();
        io.execute(()->{
            List<Station> points=Collections.emptyList();
            try{points=Station.bundled(app,0,0).stations;}catch(java.io.IOException ignored){}
            List<Station> directory=points;
            main.post(()->{if(request==generation){stations=directory;invalidate();}});
            FuelPrices fresh=null;
            try{fresh=FuelPrices.load(app,System.currentTimeMillis(),FuelPrices::download);}
            catch(Exception unavailable){ /* The station directory also works offline. */ }
            FuelPrices result=fresh;
            main.post(()->{
                if(request!=generation)return;
                prices=result;
                fetching=false;
                invalidate();
            });
        });
        locate(request);
        invalidate();
    }

    private void locate(int request){
        CarContext car=getCarContext();
        LocationManager manager=car.getSystemService(LocationManager.class);
        if(manager!=null && car.checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)
                ==PackageManager.PERMISSION_GRANTED){
            try{
                String provider=manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                    ?LocationManager.NETWORK_PROVIDER:LocationManager.GPS_PROVIDER;
                if(manager.isProviderEnabled(provider)){
                    signal=new CancellationSignal();
                    LocationManagerCompat.getCurrentLocation(manager,provider,signal,main::post,
                        fix->finishLocation(request,fix));
                    main.postDelayed(()->finishLocation(request,null),5000);
                    return;
                }
            }catch(SecurityException|IllegalArgumentException ignored){}
        }
        finishLocation(request,null);
    }

    private void finishLocation(int request,Location fix){
        if(request!=generation || !locating)return;
        locating=false;
        if(signal!=null)signal.cancel();
        position=fix;
        invalidate();
    }

    @Override public Template onGetTemplate(){
        ListTemplate.Builder menu=new ListTemplate.Builder().setTitle("TANK ONO").setHeaderAction(Action.APP_ICON);
        if(stations==null || locating || (fetching && waitForPrices))return menu.setLoading(true).build();
        var prefs=Library.prefs(getCarContext());
        String product=prefs.getString("onoProduct","Nafta");
        Set<String> stars=prefs.getStringSet("onoStars",Collections.emptySet());
        Board board=new Board(strings,stations,position,product,stars,prices);
        ItemList.Builder items=new ItemList.Builder();
        if(!stations.isEmpty()){
            items.addItem(new Row.Builder().setTitle(strings.getString(position==null?R.string.ono_alpha:R.string.ono_near))
                .addText(fetching?strings.getString(R.string.prices_loading):board.summary())
                .setOnClickListener(()->open(board,false)).build());
            if(!board.favorites.isEmpty())items.addItem(new Row.Builder()
                .setTitle(strings.getString(R.string.ono_stars)+" · "+board.favorites.size())
                .setOnClickListener(()->open(board,true)).build());
        }
        if(stations.isEmpty())items.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_missing)).build());
        items.addItem(new Row.Builder().setTitle(strings.getString(R.string.ono_refresh))
            .setOnClickListener(()->{if(!fetching)refresh();}).build());
        return menu.setSingleList(items.build()).build();
    }

    private void open(Board board,boolean stars){
        getScreenManager().push(new Screen(getCarContext()){
            @Override public Template onGetTemplate(){
                int limit=getCarContext().getCarService(ConstraintManager.class)
                    .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST);
                return board.list(stars,limit,s->detail(board,s));
            }
        });
    }

    private void detail(Board board,Station station){
        getScreenManager().push(new Screen(getCarContext()){
            @Override public Template onGetTemplate(){
                return board.detail(station,()->{
                    try{getCarContext().startCarApp(navigate(station));}
                    catch(RuntimeException ex){
                        CarToast.makeText(getCarContext(),strings.getString(R.string.ono_nav_error),CarToast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    static Intent navigate(Station s){
        return new Intent(CarContext.ACTION_NAVIGATE,Uri.parse("geo:"+s.coordinates()));
    }

    static final class Board {
        final Context c;
        final List<Station> all,favorites=new ArrayList<>();
        final Location fix;
        final String product;
        final FuelBoard board;
        final FuelPrices prices;
        Board(Context c,List<Station> stations,Location fix,String product,Set<String> stars,FuelPrices prices){
            this.c=c;
            this.fix=fix;
            this.product=product;
            this.prices=prices;
            all=new ArrayList<>(stations);
            if(fix==null)all.sort(Comparator.comparing(s->s.name,java.text.Collator.getInstance(c.getResources().getConfiguration().getLocales().get(0))));
            else all.sort(Comparator.comparingDouble(this::distance));
            for(Station s:all)if(stars.contains(s.name))favorites.add(s);
            board=new FuelBoard(prices==null?Collections.emptyMap():prices.stations,product,stars,Collections.emptyMap(),false,false);
        }
        private double distance(Station s){return s.km(fix.getLatitude(),fix.getLongitude());}
        private String amount(String price){
            return price+" Kč/l"+(prices.stale?" · "+c.getString(R.string.ono_cached):"");
        }
        String summary(){
            if(board.common!=null)return product+" · "+amount(board.common);
            return product+" · "+c.getString(board.prices.isEmpty()?R.string.ono_no_price:R.string.ono_varies);
        }
        ListTemplate list(boolean starred,int limit,Consumer<Station> select){
            List<Station> choices=starred?favorites:all;
            ItemList.Builder list=new ItemList.Builder().setNoItemsMessage(c.getString(R.string.ono_missing));
            for(int i=0;i<Math.min(choices.size(),limit);i++){
                Station s=choices.get(i);
                Row.Builder row=new Row.Builder().setTitle(s.name).setOnClickListener(()->select.accept(s));
                StringJoiner line=new StringJoiner(" · ");
                if(fix!=null)line.add(c.getString(R.string.ono_km,distance(s)));
                String price=board.prices.get(s.name);
                if(price==null)line.add(c.getString(R.string.ono_no_price));
                else if(!price.equals(board.common))line.add(amount(price));
                if(line.length()>0)row.addText(line.toString());
                list.addItem(row.build());
            }
            return new ListTemplate.Builder().setHeaderAction(Action.BACK).setTitle(summary())
                .setSingleList(list.build()).build();
        }
        PaneTemplate detail(Station s,Runnable start){
            String price=board.prices.get(s.name);
            Row.Builder row=new Row.Builder().setTitle(product+" · "+(price==null?c.getString(R.string.ono_no_price):amount(price)));
            if(price!=null && !prices.validFrom.isEmpty())row.addText(c.getString(R.string.valid_from,prices.validFrom));
            Pane pane=new Pane.Builder().addRow(row.build()).addAction(new Action.Builder()
                .setTitle(c.getString(R.string.ono_navigate)).setOnClickListener(start::run).build()).build();
            return new PaneTemplate.Builder(pane).setTitle(s.name).setHeaderAction(Action.BACK).build();
        }
    }
}
