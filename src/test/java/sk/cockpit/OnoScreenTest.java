package sk.cockpit;

import android.content.Context;
import android.content.Intent;
import android.location.Location;
import androidx.car.app.CarAppService;
import androidx.car.app.CarContext;
import androidx.car.app.model.*;
import org.json.JSONObject;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.Config;
import java.io.IOException;
import java.util.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35,qualifiers="cs")
public class OnoScreenTest {
    private Context c;
    private List<Station> points;
    @Before public void setup() throws Exception {
        c=RuntimeEnvironment.getApplication();
        points=Station.bundled(c,0,0).stations.subList(0,5);
    }
    @Test public void twoSeparateServices(){
        var pm=c.getPackageManager();
        var poi=pm.resolveService(new Intent("androidx.car.app.CarAppService")
            .addCategory(CarAppService.CATEGORY_POI_APP).setPackage(c.getPackageName()),0);
        assertEquals(OnoService.class.getName(),poi.serviceInfo.name);
        assertTrue(poi.serviceInfo.exported);
        assertEquals("Cockpit ONO",poi.serviceInfo.loadLabel(pm).toString());
        assertEquals(Music.class.getName(),pm.resolveService(new Intent("android.media.browse.MediaBrowserService")
            .setPackage(c.getPackageName()),0).serviceInfo.name);
        var controller=Robolectric.buildService(OnoService.class).create();
        try{
            assertNotNull(controller.get().createHostValidator());
            assertNotNull(controller.get().onCreateSession());
        }finally{controller.destroy();}
    }
    @Test public void closestAndFavoriteUseDifferentOrder(){
        Station near=points.get(3),star=points.get(0);
        Location location=new Location("test");
        location.setLatitude(near.lat);
        location.setLongitude(near.lon);
        var board=new OnoScreen.Board(c,points,location,"Nafta",Set.of(star.name),null);
        var list=board.list(false,2,s->{}).getSingleList().getItems();
        assertEquals(2,list.size());
        var first=(Row)list.get(0);
        assertEquals(near.name,first.getTitle().toString());
        assertTrue(first.getTexts().get(0).toString().contains("km"));
        var favorites=board.list(true,5,s->{}).getSingleList().getItems();
        assertEquals(1,favorites.size());
        assertEquals(star.name,((Row)favorites.get(0)).getTitle().toString());
    }
    @Test public void offlineNoLocationStillNavigable(){
        var board=new OnoScreen.Board(c,points,null,"Nafta",Set.of(),null);
        var rows=board.list(false,5,s->{}).getSingleList().getItems();
        for(Item item:rows)assertFalse(((Row)item).getTexts().get(0).toString().contains("km"));
        Station s=board.all.get(0);
        assertEquals(1,board.detail(s,()->{}).getPane().getActions().size());
        Intent nav=OnoScreen.navigate(s);
        assertEquals(CarContext.ACTION_NAVIGATE,nav.getAction());
        assertEquals("geo:"+s.coordinates(),nav.getDataString());
        assertNull(nav.getComponent());
    }
    @Test public void staleCommonPriceWithExceptionAndMissingFuel() throws Exception {
        JSONObject data=new JSONObject();
        for(int i=0;i<4;i++)data.put(points.get(i).name,new JSONObject().put("Nafta",i==3?"36,90":"35,50"));
        c.getSharedPreferences("fuel-prices",0).edit().putString("stations",data.toString()).putLong("time",1000).commit();
        FuelPrices saved=FuelPrices.load(c,2000,url->{throw new IOException();});
        var board=new OnoScreen.Board(c,points,null,"Nafta",Set.of(),saved);
        assertTrue(board.summary().contains("35,50"));
        assertTrue(board.summary().contains("uložená"));
        var rows=board.list(false,5,s->{}).getSingleList().getItems();
        for(Item item:rows){
            var row=(Row)item;
            if(row.getTitle().toString().equals(points.get(3).name))assertTrue(row.getTexts().toString().contains("36,90"));
            else if(row.getTitle().toString().equals(points.get(4).name))assertTrue(row.getTexts().toString().contains("nezjištěna"));
            else assertTrue(row.getTexts().isEmpty());
        }
        assertFalse(board.detail(points.get(4),()->{}).getPane().getRows().get(0).getTitle().toString().contains("35,50"));
    }
}
