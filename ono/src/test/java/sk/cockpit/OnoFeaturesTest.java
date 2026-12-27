package sk.cockpit;

import android.Manifest;
import android.app.Application;
import android.content.pm.ApplicationInfo;
import android.location.Location;
import androidx.car.app.OnDoneCallback;
import androidx.car.app.model.*;
import androidx.car.app.serialization.Bundleable;
import androidx.car.app.testing.TestCarContext;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.io.IOException;
import java.time.LocalDate;
import java.util.*;
import static org.junit.Assert.*;
import static org.robolectric.Shadows.shadowOf;

/** The 0.19.0 additions: name, colours, fuel filter, offline, average, detour, savings, statistics. */
@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
public class OnoFeaturesTest {
    private Application app;
    private List<Station> points;
    private final OnDoneCallback done=new OnDoneCallback(){
        @Override public void onSuccess(Bundleable response){}
        @Override public void onFailure(Bundleable response){}
    };
    static final String CSV="\"Ukazatel\",\"IndicatorType\",\"Druh PHM\",\"CENPHM\",\"Území\",\"Uz0\",\"Týdny\",\"CASTPHM\",\"Hodnota\",\"MJ_TEXT\",\"MJ_SYMBOL\"\n"
        +"\"Průměrná cena pohonných hmot (Kč/litr)\",\"6621T\",\"Benzin automobilový bezolovnatý Natural 95 oktanu\",\"0722201\",\"Česko\",\"CZ\",\" 49. týden 2026\",\"2026-W49\",\"37.80\",\"koruna česká\",\"Kč\"\n"
        +"\"Průměrná cena pohonných hmot (Kč/litr)\",\"6621T\",\"Benzin automobilový bezolovnatý Natural 95 oktanu\",\"0722201\",\"Česko\",\"CZ\",\" 50. týden 2026\",\"2026-W50\",\"37.59\",\"koruna česká\",\"Kč\"\n"
        +"\"Průměrná cena pohonných hmot (Kč/litr)\",\"6621T\",\"Motorová nafta\",\"0722101\",\"Česko\",\"CZ\",\" 50. týden 2026\",\"2026-W50\",\"41.78\",\"koruna česká\",\"Kč\"\n"
        +"\"Index cen pohonných hmot (%)\",\"6622T\",\"Motorová nafta\",\"0722101\",\"Česko\",\"CZ\",\" 50. týden 2026\",\"2026-W50\",\"101.2\",\"procento\",\"%\"\n"
        +"\"Průměrná cena pohonných hmot (Kč/litr)\",\"6621T\",\"LPG\",\"0722301\",\"Česko\",\"CZ\",\" 49. týden 2026\",\"2026-W49\",\"25.30\",\"koruna česká\",\"Kč\"\n";

    @Before public void setup() throws Exception {
        app=RuntimeEnvironment.getApplication();
        points=Station.bundled(app,0,0).stations;
        Library.prefs(app).edit().clear().commit();
        for(String store:new String[]{"fuel-prices","ono-average","ono-savings","ono-stats"})
            app.getSharedPreferences(store,0).edit().clear().commit();
    }

    /** Five pumps with diesel; pump 1 has no LPG ("---"), the others do. */
    private FuelPrices prices(long time) throws Exception {
        JSONObject data=new JSONObject();
        for(int i=0;i<5;i++){
            JSONObject row=new JSONObject().put("Nafta","37,50").put("Natural 95","35,90");
            if(i!=1)row.put("LPG","23,50");
            data.put(points.get(i).name,row);
        }
        app.getSharedPreferences("fuel-prices",0).edit().putString("stations",data.toString()).putLong("time",time).commit();
        return FuelPrices.saved(app,time,60000,Long.MAX_VALUE);
    }
    private static Location at(double lat,double lon){
        Location fix=new Location("test");
        fix.setLatitude(lat);
        fix.setLongitude(lon);
        fix.setAccuracy(20);
        fix.setElapsedRealtimeNanos(android.os.SystemClock.elapsedRealtimeNanos());
        return fix;
    }

    @Test public void nameWithoutSkodaAndOnoIcon(){
        assertEquals("ONO v autě",app.getString(R.string.ono_app_name));
        assertFalse(app.getString(R.string.ono_app_name).toLowerCase(Locale.ROOT).contains("škoda"));
        assertFalse(app.getString(R.string.ono_no_stars).contains("Cockpit"));
        assertFalse(app.getString(R.string.ono_phone_intro).contains("Cockpit"));
        // The package keeps its id so the update installs over 0.18.0; it does not say "skoda".
        assertFalse(BuildConfig.APPLICATION_ID.contains("skoda"));
        assertEquals(0xFFF7D600,app.getColor(R.color.ono_yellow));
        assertEquals(0xFFAD2931,app.getColor(R.color.ono_red));
        assertEquals(0xFF1B1B1B,app.getColor(R.color.ono_graphite));
        assertNotNull(app.getDrawable(R.mipmap.ono_launcher));
        assertNotNull(app.getDrawable(R.drawable.ono_mark));
    }

    @Test public void pumpMarkersShowTheOnoLogo(){
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=points;
        screen.located(at(points.get(5).lat,points.get(5).lon));
        Row first=(Row)((PlaceListMapTemplate)screen.onGetTemplate()).getItemList().getItems().get(0);
        PlaceMarker marker=first.getMetadata().getPlace().getMarker();
        assertEquals(PlaceMarker.TYPE_IMAGE,marker.getIconType());
        assertNotNull(marker.getIcon());
    }

    @Test public void fuelFilterKeepsOnlyPumpsThatSellIt() throws Exception {
        FuelPrices list=prices(1000);
        var lpg=new OnoFilter(Set.of("LPG"),OnoFilter.Services.NONE,list);
        assertFalse(lpg.keeps(points.get(1)));
        assertTrue(lpg.keeps(points.get(0)));
        assertFalse("Not in the price list at all",lpg.keeps(points.get(30)));
        var board=new OnoBoard(points,null,Set.of(),"Nafta",list,Double.NaN,String::compareTo,lpg);
        assertEquals(4,board.all.size());
        assertNull(board.find(points.get(1).name));
        assertTrue(board.summary(app).contains("LPG"));
        // No filter: everything stays.
        assertEquals(points.size(),new OnoBoard(points,null,Set.of(),"Nafta",list,Double.NaN,String::compareTo,
            new OnoFilter(Set.of(),null,list)).all.size());
        // Without any price list the fuels cannot be checked, so no pump is hidden.
        var unknown=new OnoFilter(Set.of("LPG"),OnoFilter.Services.NONE,null);
        assertTrue(unknown.unknownFuels());
        assertEquals(points.size(),unknown.apply(points).size());
    }

    @Test public void cngAndCarWashFromOpenStreetMap(){
        var services=OnoFilter.Services.read(app);
        assertTrue(services.wash.contains("ČS Plzeň, Studentská"));
        assertTrue(services.cng.contains("ČS Řasnice-Strážný"));
        var wash=new OnoFilter(Set.of(OnoFilter.WASH),services,null);
        List<Station> kept=wash.apply(points);
        assertFalse(kept.isEmpty());
        for(Station s:kept)assertTrue(services.wash.contains(s.name));
        assertEquals(7,OnoFilter.NEEDS.length);
    }

    @Test public void emptyFilterResultTellsTheDriver() throws Exception {
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        Library.prefs(app).edit().putStringSet(OnoFilter.PREF,Set.of(OnoFilter.CNG,OnoFilter.WASH,"AdBlue")).commit();
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=points;
        screen.prices=prices(1000);
        screen.located(at(points.get(5).lat,points.get(5).lon));
        var template=(PlaceListMapTemplate)screen.onGetTemplate();
        assertTrue(template.getItemList().getItems().isEmpty());
        assertTrue(template.getItemList().getNoItemsMessage().toString().contains("Žádná pumpa"));
    }

    @Test public void offlineKeepsOldPricesWithTheirTime() throws Exception {
        long day=24L*3600*1000;
        prices(1000);
        long later=1000+10*day;
        assertNull("The music app keeps its one-day limit",FuelPrices.saved(app,later,60000));
        FuelPrices old=FuelPrices.saved(app,later,60000,Long.MAX_VALUE);
        assertNotNull(old);
        assertTrue(old.stale);
        // A failed download falls back without crashing: the screen keeps what it has.
        try{FuelPrices.load(app,later,url->{throw new IOException("offline");});fail();}catch(IOException expected){}
        String label=OnoBoard.staleLabel(app,old,later);
        assertTrue(label.startsWith("uložená cena z "));
        assertFalse("Today only the clock",OnoBoard.when(later,later).contains("."));
        assertTrue(OnoBoard.when(1000,later).contains(". "));
        // The car screen shows rows, not an endless loading state, with no position and no prices.
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.stations=points;
        screen.prices=old;
        screen.located(at(points.get(2).lat,points.get(2).lon));
        var template=(PlaceListMapTemplate)screen.onGetTemplate();
        assertFalse(template.isLoading());
        assertFalse(template.getItemList().getItems().isEmpty());
        assertTrue(template.getTitle().toString().contains("uložená cena z"));
    }

    @Test public void nationalAverageFromCzso() throws Exception {
        OnoAverage avg=OnoAverage.parse(CSV,5);
        assertEquals("2026-W50",avg.week);
        assertEquals("50/2026",avg.weekLabel());
        assertEquals(37.59,avg.of("Natural 95"),1e-9);
        assertEquals(41.78,avg.of("Nafta"),1e-9);
        assertNull("LPG only for an older week, so not mixed in",avg.of("LPG"));
        assertNull("No ČSÚ average for premium fuels",avg.of("Natural 98"));
        assertEquals(-4.28,OnoAverage.difference("37,50",41.78),1e-9);
        assertEquals("4,28",OnoAverage.money(4.28));
        try{OnoAverage.parse("a,b\n1,2",0);fail();}catch(IOException expected){}
        assertEquals(List.of("a","b,c","d\"e"),OnoAverage.cells("\"a\",\"b,c\",\"d\"\"e\""));
        // Downloaded once, then kept; offline the last week stays and the app still has a value.
        OnoAverage loaded=OnoAverage.load(app,10,()->CSV);
        assertEquals("2026-W50",loaded.week);
        OnoAverage offline=OnoAverage.load(app,10+OnoAverage.FRESH+1,()->{throw new IOException("offline");});
        assertEquals("2026-W50",offline.week);
        assertTrue(offline.stale);
        app.getSharedPreferences("ono-average",0).edit().clear().commit();
        assertSame(OnoAverage.BUNDLED,OnoAverage.load(app,10,()->{throw new IOException("offline");}));
        // The local average has an interface but no source yet.
        assertNull(OnoAverage.NO_NEARBY_SOURCE.average("Nafta",50,14,10));
    }

    @Test public void comparisonInTheCarTitleAndDetail() throws Exception {
        FuelPrices list=prices(1000);
        var board=new OnoBoard(points,null,Set.of(),"Nafta",list,Double.NaN,String::compareTo,null);
        board.average=OnoAverage.parse(CSV,5);
        assertEquals(-4.28,board.belowAverage(),1e-9);
        assertTrue(board.summary(app),board.summary(app).contains("ČR −4,28"));
        String line=OnoPages.compare(app,board.average,"Nafta","37,50",45);
        assertEquals("o 4,28 Kč/l levněji než průměr ČR · na 45\u00a0l ušetříte 193 Kč",line);
        assertTrue(OnoPages.compare(app,board.average,"Nafta","45,00",45).endsWith("dráž než průměr ČR · na 45\u00a0l připlatíte 145 Kč"));
        assertNull(OnoPages.compare(app,board.average,"Natural 98","37,90",45));
    }

    @Test public void detourWhileDriving(){
        Station a=points.get(3);
        // 3 km north, driving south: straight ahead, on the way.
        var ahead=new OnoBoard(points,new OnoBoard.Here(a.lat+0.027,a.lon,180),Set.of(),"Nafta",null,Double.NaN,String::compareTo);
        assertTrue(ahead.detourKm(a)<0.1);
        assertTrue(ahead.onTheWay(a));
        assertEquals(1,ahead.detourMinutes(a));
        // 3 km to the side while driving east: about 7.5 km more, ten minutes.
        var side=new OnoBoard(points,new OnoBoard.Here(a.lat+0.027,a.lon,90),Set.of(),"Nafta",null,Double.NaN,String::compareTo);
        assertEquals(2*3*OnoBoard.ROAD,side.detourKm(a),0.1);
        assertEquals(10,side.detourMinutes(a));
        assertFalse(side.onTheWay(a));
        // Standing car: no direction, no estimate.
        var parked=new OnoBoard(points,new OnoBoard.Here(a.lat+0.027,a.lon,Float.NaN),Set.of(),"Nafta",null,Double.NaN,String::compareTo);
        assertEquals(-1,parked.detourMinutes(a));
        assertTrue(OnoScreen.line(app,side,a).toString().contains("zajížďka ~10 min"));
        assertTrue(OnoScreen.line(app,ahead,a).toString().contains("po cestě"));
    }

    @Test public void savingsPerTankAndFilledUp() throws Exception {
        assertEquals(192.6,OnoSavings.perTank(-4.28,45),1e-9);
        assertNull(OnoSavings.perTank(null,45));
        assertEquals(45,OnoSavings.tank(app));
        LocalDate day=LocalDate.of(2026,12,17);
        OnoSavings.filled(app,day,192.6);
        OnoSavings.filled(app,day,100.0);
        OnoSavings.filled(app,LocalDate.of(2026,11,2),null);
        assertEquals(2,OnoSavings.fills(app,"2026-12"));
        assertEquals(292.6,OnoSavings.savedKc(app,"2026-12"),1e-9);
        assertEquals(3,OnoSavings.fills(app,"2026"));
        assertEquals("293 Kč",OnoSavings.kc(OnoSavings.savedKc(app,"2026")));
        assertTrue(OnoSavings.undo(app));
        assertFalse("Only the last tap can be taken back",OnoSavings.undo(app));
        assertEquals(2,OnoSavings.fills(app,"2026"));
        // In the car: one tap on Natankováno in the pump detail.
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen home=new OnoScreen(car,null,false);
        home.stations=points;
        home.prices=prices(1000);
        home.average=OnoAverage.parse(CSV,5);
        var detail=new OnoPages.Detail(car,app,home,points.get(0));
        var template=(PaneTemplate)detail.onGetTemplate();
        var mine=template.getPane().getRows().get(0);
        assertTrue(mine.getTexts().get(mine.getTexts().size()-1).toString().contains("levněji"));
        Action filled=template.getActionStrip().getActions().get(0);
        assertEquals("Natankováno",filled.getTitle().toString());
        String month=OnoSavings.month(LocalDate.now());
        int before=OnoSavings.fills(app,month);
        filled.getOnClickDelegate().sendClick(done);
        assertEquals(before+1,OnoSavings.fills(app,month));
    }

    @Test public void navigationStatisticsOnlyWithConsent(){
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen screen=new OnoScreen(car,null,false);
        screen.navigate(points.get(0),false);
        assertTrue("Nothing is counted without consent",OnoStats.counts(app).isEmpty());
        OnoStats.consent(app,true);
        screen.navigate(points.get(0),false);
        screen.navigate(points.get(0),false);
        screen.navigate(points.get(1),false);
        var counts=OnoStats.counts(app);
        assertEquals(List.of(points.get(0).name,points.get(1).name),new ArrayList<>(counts.keySet()));
        assertEquals(2,(int)counts.get(points.get(0).name));
        String csv=OnoStats.csv(counts);
        assertTrue(csv.startsWith("stanice;navigaci\n\""+points.get(0).name+"\";2\n"));
        OnoStats.consent(app,false);
        assertTrue("Withdrawing consent deletes the data",OnoStats.counts(app).isEmpty());
        // The app may not send anything: no network permission besides prices is new.
        assertEquals(0,app.getApplicationInfo().flags&ApplicationInfo.FLAG_ALLOW_BACKUP);
    }

    @Test public void settingsInTheCarShareThePhonePreferences() throws Exception {
        TestCarContext car=TestCarContext.createCarContext(app);
        OnoScreen home=new OnoScreen(car,null,false);
        home.stations=points;
        home.prices=prices(1000);
        var main=(ListTemplate)new OnoSettings(car,home).onGetTemplate();
        assertTrue(main.getSingleList().getItems().size()>=2);
        var tank=new OnoSettings(car,home,OnoSettings.Page.TANK,0);
        tank.onGetTemplate();
        tank.rows(app).get(1).getOnClickDelegate().sendClick(done);
        assertEquals(45,OnoSavings.tank(app));
        var needs=new OnoSettings(car,home,OnoSettings.Page.NEEDS,0);
        needs.rows(app).get(0).getToggle().getOnCheckedChangeDelegate().sendCheckedChange(true,done);
        assertEquals(Set.of("Nafta"),OnoFilter.needs(app));
        var fuel=new OnoSettings(car,home,OnoSettings.Page.FUEL,0);
        fuel.rows(app).get(3).getOnClickDelegate().sendClick(done);
        assertEquals("Natural 95",home.product());
        assertEquals("N95+",OnoScreen.shortFuel("Natural 95 Plus"));
    }

    @Test public void phoneScreenDrawsInDayAndNight(){
        var activity=Robolectric.buildActivity(OnoActivity.class).setup().get();
        assertNotNull(activity.palette);
        assertEquals(0xffffffff,new OnoActivity.Palette(false).background);
        assertEquals(0xff1b1b1b,new OnoActivity.Palette(true).background);
        assertEquals(0xfff7d600,new OnoActivity.Palette(true).accent);
        assertEquals(0xffad2931,new OnoActivity.Palette(false).accent);
    }

    /** Phone screen in day and night colours with a price, the average and savings. */
    @Test @org.robolectric.annotation.GraphicsMode(org.robolectric.annotation.GraphicsMode.Mode.NATIVE)
    @Config(sdk=35,qualifiers="cs-w411dp-h891dp-xxhdpi")
    public void phoneSnapshots() throws Exception {
        prices(System.currentTimeMillis());
        OnoAverage.load(app,System.currentTimeMillis(),()->CSV);
        OnoSavings.filled(app,LocalDate.now(),192.6);
        for(String mode:new String[]{"notnight","night"}){
            RuntimeEnvironment.setQualifiers("+"+mode);
            var controller=Robolectric.buildActivity(OnoActivity.class).setup();
            android.view.View root=controller.get().findViewById(android.R.id.content);
            int w=root.getResources().getDisplayMetrics().widthPixels,h=root.getResources().getDisplayMetrics().heightPixels;
            root.measure(android.view.View.MeasureSpec.makeMeasureSpec(w,android.view.View.MeasureSpec.EXACTLY),
                android.view.View.MeasureSpec.makeMeasureSpec(h,android.view.View.MeasureSpec.EXACTLY));
            root.layout(0,0,w,h);
            android.graphics.Bitmap bitmap=android.graphics.Bitmap.createBitmap(w,h,android.graphics.Bitmap.Config.ARGB_8888);
            root.draw(new android.graphics.Canvas(bitmap));
            int expected=mode.equals("night")?0xff1b1b1b:0xffffffff;
            assertEquals(expected,bitmap.getPixel(2,h-2));
            String dir=System.getenv("ONO_SNAPSHOT_DIR");
            if(dir!=null)try(var file=new java.io.FileOutputStream(new java.io.File(dir,"ono-phone-"+mode+".png"))){
                assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,file));
            }
            controller.pause().stop().destroy();
        }
    }

    /** 0.19.1: a pump tap offers navigation in the detail; Navigovat hands the pump to Android Auto. */
    @Test public void pumpTapOffersNavigationFirst(){
        shadowOf(app).grantPermissions(Manifest.permission.ACCESS_FINE_LOCATION);
        TestCarContext car=TestCarContext.createCarContext(app);
        var screens=car.getCarService(androidx.car.app.testing.TestScreenManager.class);
        OnoScreen home=new OnoScreen(car,null,false);
        screens.push(home);
        home.stations=points;
        Station near=points.get(5);
        home.located(at(near.lat+0.002,near.lon));
        Row first=(Row)((PlaceListMapTemplate)home.onGetTemplate()).getItemList().getItems().get(0);
        assertEquals(near.name,first.getTitle().toString());
        assertTrue(first.isBrowsable());
        assertEquals("One line per pump keeps the list short",1,first.getTexts().size());
        first.getOnClickDelegate().sendClick(done);
        assertTrue("Nothing starts before the driver chooses",car.getStartCarAppIntents().isEmpty());
        assertTrue(screens.getTop() instanceof OnoPages.Detail);
        var pane=((PaneTemplate)screens.getTop().onGetTemplate()).getPane();
        Action go=pane.getActions().get(0);
        assertEquals("Navigovat",go.getTitle().toString());
        go.getOnClickDelegate().sendClick(done);
        var started=car.getStartCarAppIntents();
        assertEquals(1,started.size());
        assertEquals(androidx.car.app.CarContext.ACTION_NAVIGATE,started.get(0).getAction());
        assertEquals("geo:"+near.coordinates(),started.get(0).getDataString());
        assertNull("Android Auto chooses the navigation app",started.get(0).getPackage());
    }
}