package sk.cockpit;

import android.app.Activity;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.net.Uri;
import android.os.*;
import android.view.*;
import android.webkit.*;
import android.widget.*;
import java.util.*;
import java.util.concurrent.*;
import java.text.DateFormat;

public final class FuelActivity extends Activity {
    static final String SITE=FuelPrices.SITE;
    static final String PRICES=FuelPrices.DEFAULT_PAGE;
    private String pricePage=PRICES;
    private TextView priceSummary;
    private String nearestName,priceTitle;
    private FuelPrices currentPrices;
    private Button fetch,find,choose;
    static final String MAP="https://www.google.com/maps/search/?api=1&query=Tank%20ONO";
    private final ExecutorService io=Executors.newFixedThreadPool(2);
    private final Handler timer=new Handler(Looper.getMainLooper());
    private CancellationSignal signal;
    private LinearLayout results;
    private TextView message;
    private WebView web;
    private android.app.Dialog priceDialog;
    private int generation;

    @Override protected void attachBaseContext(Context base){
        super.attachBaseContext(Language.context(base));
    }
    private int dp(int px){return Math.round(px*getResources().getDisplayMetrics().density);}
    private LinearLayout column(){
        LinearLayout l=new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        return l;
    }
    private TextView label(LinearLayout parent,String text,int size){
        TextView t=new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(0xffe6f4f0);
        t.setPadding(dp(6),dp(10),dp(6),dp(10));
        parent.addView(t,-1,-2);
        return t;
    }
    private Button action(LinearLayout parent,String text,boolean primary,Runnable task){
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setTextSize(17);
        b.setText(text);
        b.setTextColor(primary?0xff09291a:0xffe6f4f0);
        b.setMinHeight(dp(54));
        b.setPadding(dp(12),dp(10),dp(12),dp(10));
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(primary?0xff75edac:0xff1d3534);
        bg.setCornerRadius(dp(15));
        b.setBackground(bg);
        b.setOnClickListener(v->task.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);
        lp.bottomMargin=dp(8);
        parent.addView(b,lp);
        return b;
    }

    @Override public void onCreate(Bundle bundle){
        super.onCreate(bundle);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(0xff091516);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(dp(16)+i.getSystemWindowInsetLeft(),dp(12)+i.getSystemWindowInsetTop(),
                dp(16)+i.getSystemWindowInsetRight(),dp(12)+i.getSystemWindowInsetBottom());
            return i;
        });
        LinearLayout content=column();
        scroll.addView(content);
        label(content,"TANK ONO",28).setTextColor(0xff75edac);
        fetch=action(content,getString(R.string.fetch_prices),true,this::fetchPrices);
        fuelControls(content);
        choose=action(content,getString(R.string.choose_station),false,()->{});
        choose.setVisibility(View.GONE);
        priceSummary=label(content,"",17);
        priceSummary.setVisibility(View.GONE);
        action(content,getString(R.string.prices),false,this::prices);
        find=action(content,getString(R.string.find_station),false,this::locate);
        message=label(content,getString(R.string.station_info),16);
        results=column();
        content.addView(results,-1,-2);
        action(content,getString(R.string.fuel_map),false,()->open(MAP));
        action(content,getString(R.string.station_directory),false,()->open(SITE+"cz/index.php?page=pumpy"));
        action(content,getString(R.string.official),false,()->open(SITE));
        // The separate Cockpit ONO app has no music screen to return to.
        if(!getPackageName().endsWith(".ono"))action(content,getString(R.string.back_music),false,this::finish);
        TextView credit=label(content,"© OpenStreetMap contributors · ODbL 1.0 ↗",15);
        credit.setOnClickListener(v->open("https://www.openstreetmap.org/copyright"));
        setContentView(scroll);
        if(getIntent().getBooleanExtra("prices",false)) fetchPrices();
        else if(getIntent().getBooleanExtra("nearest",false)) locate();
    }

    private void open(String url){
        try {startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(url)));}
        catch(ActivityNotFoundException|SecurityException ex){
            Toast.makeText(this,R.string.nav,Toast.LENGTH_LONG).show();
        }
    }

    static boolean official(Uri uri){
        return "https".equalsIgnoreCase(uri.getScheme()) && uri.getUserInfo()==null &&
            (uri.getPort()==-1 || uri.getPort()==443) &&
            ("www.tank-ono.cz".equalsIgnoreCase(uri.getHost()) || "tank-ono.cz".equalsIgnoreCase(uri.getHost()));
    }

    private void fetchPrices(){
        fetch.setEnabled(false);
        currentPrices=null;
        refreshBoard();
        choose.setVisibility(View.GONE);
        priceSummary.setVisibility(View.VISIBLE);
        priceSummary.setText(R.string.prices_loading);
        io.execute(()->{
            try {
                FuelPrices data=FuelPrices.load(getApplicationContext(),System.currentTimeMillis(),FuelPrices::download);
                runOnUiThread(()->{
                    if(isDestroyed() || isFinishing()) return;
                    if(official(Uri.parse(data.page))) pricePage=data.page;
                    String time=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(data.fetched));
                    String stamp=getString(data.stale?R.string.prices_stale:R.string.prices_fetched,time);
                    if(data.stations.isEmpty()){currentPrices=data;priceTitle=stamp;refreshBoard();}
                    else {
                        currentPrices=data;
                        priceTitle=getString(R.string.valid_from,data.validFrom)+" · "+stamp;
                        refreshBoard();
                    }
                    fetch.setEnabled(true);
                });
            } catch(Exception error){
                runOnUiThread(()->{
                    if(isDestroyed() || isFinishing()) return;
                    priceSummary.setText(R.string.no_summary);
                    fetch.setEnabled(true);
                });
            }
        });
    }

    private final Map<String,Double> distances=new HashMap<>();
    private boolean byPrice,availableOnly=true;
    private Button productButton,sortButton,filterButton,favButton;
    private String product;
    private Button amount;
    private java.math.BigDecimal litres;
    private void enterLitres(){
        EditText field=new EditText(this);
        field.setHint("40,5");
        field.setInputType(android.text.InputType.TYPE_CLASS_NUMBER|android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL);
        if(litres!=null)field.setText(litres.toPlainString());
        new android.app.AlertDialog.Builder(this).setTitle(lang("Množstvo v litroch","Množství v litrech"))
            .setView(field).setPositiveButton("OK",(d,i)->{
                var value=FillCost.litres(field.getText().toString());
                if(value==null){
                    Toast.makeText(this,lang("Zadajte 0,001 až 999,999 l","Zadej 0,001 až 999,999 l"),Toast.LENGTH_LONG).show();
                    return;
                }
                litres=value;
                refreshBoard();
            }).setNegativeButton(android.R.string.cancel,null)
            .setNeutralButton(lang("Vymazať","Vymazat"),(d,i)->{litres=null;refreshBoard();}).show();
    }
    private Set<String> favorites;
    private String lang(String sk,String cs){
        return getResources().getConfiguration().getLocales().get(0).getLanguage().equals("cs")?cs:sk;
    }
    private void fuelControls(LinearLayout content){
        var prefs=Library.prefs(this);
        product=prefs.getString("onoProduct","Nafta");
        favorites=new HashSet<>(prefs.getStringSet("onoStars",Collections.emptySet()));
        productButton=action(content,"",false,()->{
            Set<String> fuels=new LinkedHashSet<>(Arrays.asList("Nafta","Nafta Plus","Natural 95","Natural 95 Plus","Natural 98","LPG","AdBlue"));
            if(currentPrices!=null)currentPrices.stations.values().forEach(row->fuels.addAll(row.keySet()));
            String[] options=fuels.toArray(new String[0]);
            new android.app.AlertDialog.Builder(this).setTitle("Moje palivo")
                .setSingleChoiceItems(options,Arrays.asList(options).indexOf(product),(d,index)->{
                    product=options[index];
                    prefs.edit().putString("onoProduct",product).apply();
                    d.dismiss();
                    refreshBoard();
                }).show();
        });
        favButton=action(content,"",false,()->{
            TreeSet<String> all=new TreeSet<>(favorites);
            if(currentPrices!=null)all.addAll(currentPrices.stations.keySet());
            try{for(Station s:Station.bundled(this,0,0).stations)all.add(s.name);}
            catch(java.io.IOException ignored){}
            String[] names=all.toArray(new String[0]);
            boolean[] selected=new boolean[names.length];
            for(int i=0;i<names.length;i++)selected[i]=favorites.contains(names[i]);
            new android.app.AlertDialog.Builder(this).setTitle(lang("Obľúbené stanice","Oblíbené stanice"))
                .setMultiChoiceItems(names,selected,(d,i,on)->selected[i]=on)
                .setNegativeButton(android.R.string.cancel,null).setPositiveButton("OK",(d,i)->{
                    favorites.clear();
                    for(int n=0;n<names.length;n++)if(selected[n])favorites.add(names[n]);
                    prefs.edit().putStringSet("onoStars",new HashSet<>(favorites)).apply();
                    refreshBoard();
                }).show();
        });
        amount=action(content,"",false,this::enterLitres);
        sortButton=action(content,"",false,()->{byPrice=!byPrice;refreshBoard();});
        filterButton=action(content,"",false,()->{availableOnly=!availableOnly;refreshBoard();});
        refreshBoard();
    }
    private void refreshBoard(){
        productButton.setText("Moje palivo  ·  "+product+"  ▾");
        favButton.setText("★  "+lang("Obľúbené stanice","Oblíbené stanice")+"  ·  "+favorites.size());
        amount.setVisibility(currentPrices==null?View.GONE:View.VISIBLE);
        amount.setText(litres==null?lang("Koľko zaplatím?","Kolik zaplatím?"):litres.toPlainString().replace('.',',')+" l  ▾");
        if(currentPrices!=null&&currentPrices.stations.isEmpty())showPrices(priceTitle,"",currentPrices.rows);
        boolean loaded=currentPrices!=null&&!currentPrices.stations.isEmpty();
        sortButton.setVisibility(loaded&&!distances.isEmpty()?View.VISIBLE:View.GONE);
        filterButton.setVisibility(View.GONE);
        if(!loaded)return;
        FuelBoard board=new FuelBoard(currentPrices.stations,product,favorites,distances,byPrice||distances.isEmpty(),availableOnly);
        sortButton.setText(byPrice?lang("Zoradené podľa ceny","Řazení podle ceny"):lang("Zoradené podľa vzdialenosti","Řazení podle vzdálenosti"));
        if(board.missing>0){
            filterButton.setVisibility(View.VISIBLE);
            filterButton.setText(availableOnly?lang("Ukázať aj bez ceny","Ukázat i bez ceny")+" · "+board.missing:
                lang("Skryť stanice bez ceny","Skrýt stanice bez ceny"));
        }
        String header=product+"  ·  "+(board.common==null?
            (board.prices.isEmpty()?lang("Bez ceny","Cena chybí"):lang("Ceny podľa stanice","Ceny podle stanice")):board.common+" Kč/l"+FillCost.total(litres,board.common));
        StringBuilder text=new StringBuilder(header).append("\n").append(priceTitle);
        if(board.missing>0)text.append("\n").append("Stanice s cenou").append(" · ")
            .append(board.prices.size()).append("/").append(currentPrices.stations.size());
        List<String> labels=new ArrayList<>();
        for(String name:board.names){
            String price=board.prices.get(name);
            String line=(favorites.contains(name)?"★ ":"")+name;
            if(distances.containsKey(name))line+=String.format(Locale.getDefault()," · %.1f km",distances.get(name));
            if(price==null)line+=" · "+"bez ceny";
            else if(!price.equals(board.common))line+=" · "+price+" Kč/l"+FillCost.total(litres,price);
            labels.add(line);
            if(favorites.contains(name)||name.equals(nearestName)||(price!=null&&board.common!=null&&!price.equals(board.common)))
                text.append("\n").append(line);
        }
        priceSummary.setText(text.append("\n").append(getString(R.string.price_notice)));
        choose.setVisibility(board.names.isEmpty()?View.GONE:View.VISIBLE);
        choose.setText(getString(R.string.choose_station)+"  ·  "+board.names.size());
        choose.setOnClickListener(v->new android.app.AlertDialog.Builder(this).setTitle(header)
            .setItems(labels.toArray(new String[0]),(dialog,i)->{
                String name=board.names.get(i);
                StringBuilder details=new StringBuilder(priceTitle);
                currentPrices.stations.get(name).forEach((fuel,amount)->details.append("\n").append(fuel).append("    ").append(amount).append(" Kč/l").append(FillCost.total(litres,amount)));
                var info=new android.app.AlertDialog.Builder(this).setTitle(name).setMessage(details)
                    .setNegativeButton(android.R.string.cancel,null);
                try {
                    for(Station s:Station.bundled(this,0,0).stations)
                        if(s.name.equals(name))info.setPositiveButton(lang("Navigovať","Navigovat"),
                            (a,n)->Navigation.open(this,s.coordinates(),true));
                } catch(java.io.IOException ignored){}
                info.show();
            }).setNegativeButton(android.R.string.cancel,null).show());
    }

    private void showPrices(String stamp,String station,Map<String,String> rows){
        StringBuilder summary=new StringBuilder(stamp);
        if(!station.isEmpty()) summary.append("\n\n").append(station);
        rows.forEach((name,price)->summary.append("\n").append(name).append("    ").append(price).append(" Kč/l").append(FillCost.total(litres,price)));
        priceSummary.setText(summary.append("\n").append(getString(R.string.price_notice)).toString());
    }

    private void prices(){
        if(web!=null) return;
        try {web=new WebView(this);} catch(RuntimeException e){open(pricePage);return;}
        WebSettings settings=web.getSettings();
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setJavaScriptEnabled(false);
        settings.setGeolocationEnabled(false);
        settings.setCacheMode(WebSettings.LOAD_NO_CACHE);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        settings.setBuiltInZoomControls(true);
        settings.setDisplayZoomControls(false);
        android.app.Dialog dialog=new android.app.Dialog(this,android.R.style.Theme_Material_NoActionBar);
        priceDialog=dialog;
        LinearLayout frame=column();
        frame.setBackgroundColor(0xff091516);
        frame.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());
            return i;
        });
        TextView state=label(frame,getString(R.string.prices_loading),16);
        frame.addView(web,new LinearLayout.LayoutParams(-1,0,1));
        action(frame,getString(R.string.official),false,()->open(SITE));
        action(frame,getString(R.string.back_fuel),true,dialog::dismiss);
        dialog.setContentView(frame);
        dialog.setOnDismissListener(d->{
            priceDialog=null;
            if(web!=null){web.stopLoading();frame.removeView(web);web.destroy();web=null;}
        });
        web.setWebViewClient(new WebViewClient(){
            private boolean failed;
            @Override public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){
                return !official(r.getUrl());
            }
            @Override public WebResourceResponse shouldInterceptRequest(WebView v,WebResourceRequest r){
                return official(r.getUrl())?null:new WebResourceResponse("text/plain","utf-8",null);
            }
            @Override public void onReceivedError(WebView v,WebResourceRequest r,WebResourceError e){
                if(r.isForMainFrame()) fail(v);
            }
            @Override public void onReceivedHttpError(WebView v,WebResourceRequest r,WebResourceResponse e){
                if(r.isForMainFrame()) fail(v);
            }
            private void fail(WebView v){
                failed=true;
                v.setVisibility(View.INVISIBLE);
                state.setText(R.string.price_failed);
            }
            @Override public void onPageFinished(WebView v,String url){
                if(!official(Uri.parse(url))) fail(v);
                if(!failed) state.setText(R.string.price_notice);
            }
        });
        dialog.show();
        web.loadUrl(pricePage);
    }

    private void locate(){
        if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=PackageManager.PERMISSION_GRANTED){
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},9);
            return;
        }
        cancel();
        int request=generation;
        nearestName=null;
        distances.clear();
        refreshBoard();
        results.removeAllViews();
        LocationManager manager=getSystemService(LocationManager.class);
        message.setText(R.string.locating);
        try {
            if(Build.VERSION.SDK_INT>=30 && manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)){
                signal=new CancellationSignal();
                timer.postDelayed(()->{cancel();message.setText(R.string.fuel_location_failed);},20000);
                manager.getCurrentLocation(LocationManager.NETWORK_PROVIDER,signal,getMainExecutor(),loc->{
                    if(request!=generation) return;
                    timer.removeCallbacksAndMessages(null);
                    if(loc==null) message.setText(R.string.fuel_location_failed);
                    else lookup(loc,request);
                });
            } else {
                Location last=manager.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
                if(last!=null && SystemClock.elapsedRealtimeNanos()-last.getElapsedRealtimeNanos()<TimeUnit.MINUTES.toNanos(2))
                    lookup(last,request);
                else message.setText(R.string.fuel_location_failed);
            }
        } catch(SecurityException|IllegalArgumentException ex){cancel();message.setText(R.string.fuel_location_failed);}
    }
    @Override public void onRequestPermissionsResult(int code,String[] permissions,int[] grants){
        super.onRequestPermissionsResult(code,permissions,grants);
        if(code!=9) return;
        if(grants.length>0 && grants[0]==PackageManager.PERMISSION_GRANTED) locate();
        else message.setText(R.string.fuel_location_failed);
    }

    private void lookup(Location location,int request){
        find.setEnabled(false);
        message.setText(R.string.fuel_loading);
        double lat=location.getLatitude(),lon=location.getLongitude();
        io.execute(()->{
            try {
                display(Station.bundled(getApplicationContext(),lat,lon),request,lat,lon,true);
            } catch(Exception missingAsset){
                try {
                    display(Station.nearest(getApplicationContext(),lat,lon,System.currentTimeMillis(),Station::download),
                        request,lat,lon,false);
                } catch(Exception e){
                    runOnUiThread(()->{
                        if(request==generation) message.setText(R.string.station_error);
                    });
                }
            } finally {
                runOnUiThread(()->{if(request==generation) find.setEnabled(true);});
            }
        });
    }

    private void display(Station.Result data,int request,double lat,double lon,boolean bundled){
        runOnUiThread(()->{
            if(request!=generation) return;
            results.removeAllViews();
            String time=DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(new Date(data.fetched));
            if(bundled){
                nearestName=data.stations.get(0).name;
                for(Station s:data.stations)distances.put(s.name,s.km(lat,lon));
                refreshBoard();
            }
            int status=bundled?R.string.station_snapshot:data.stale?R.string.station_stale:R.string.station_stamp;
            message.setText(getString(status,time));
            for(int i=0;i<Math.min(3,data.stations.size());i++){
                Station s=data.stations.get(i);
                String text=getString(R.string.station_distance,s.name,s.km(lat,lon));
                action(results,text,i==0,()->Navigation.open(this,s.coordinates(),true));
            }
        });
    }
    private void cancel(){
        generation++;
        timer.removeCallbacksAndMessages(null);
        if(signal!=null){signal.cancel();signal=null;}
    }
    @Override protected void onDestroy(){
        cancel();
        io.shutdownNow();
        if(priceDialog!=null) priceDialog.dismiss();
        if(web!=null){web.stopLoading();web.destroy();web=null;}
        super.onDestroy();
    }
}
