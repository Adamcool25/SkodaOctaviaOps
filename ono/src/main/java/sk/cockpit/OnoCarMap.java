package sk.cockpit;

import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Rect;
import android.os.Handler;
import android.view.Surface;
import androidx.car.app.AppManager;
import androidx.car.app.CarContext;
import androidx.car.app.SurfaceCallback;
import androidx.car.app.SurfaceContainer;
import java.util.*;
import java.util.function.IntConsumer;

/** ONO's own map on the car's surface: it follows the list until the driver moves the map. */
final class OnoCarMap implements SurfaceCallback {
    private final CarContext car;
    private final Handler main;
    private final IntConsumer tapped;
    private OnoTiles tiles;
    private Bitmap mapyLogo;
    private Surface surface;
    private OnoMapRenderer renderer;
    private int width,height;
    private Rect visible;
    private List<OnoMapRenderer.Pin> pins=Collections.emptyList();
    private double[] here;
    private float heading=Float.NaN;
    /** Null while the map frames the driver and the nearest pumps by itself. */
    private OnoMapRenderer.Camera manual;
    private boolean active,queued;

    OnoCarMap(CarContext car,Handler main,IntConsumer tapped){
        this.car=car;
        this.main=main;
        this.tapped=tapped;
    }

    /** Takes or gives back the car's surface. A host that refuses leaves the screen usable. */
    void use(boolean on){
        if(on==active)return;
        try{
            car.getCarService(AppManager.class).setSurfaceCallback(on?this:null);
        }catch(RuntimeException refused){
            return;
        }
        active=on;
        if(!on)close();
    }

    void close(){
        if(tiles!=null)tiles.close();
        tiles=null;
        surface=null;
        manual=null;
    }

    void show(List<OnoMapRenderer.Pin> next,double[] position,float course){
        OnoBaseMap chosen=OnoBaseMap.current(car);
        if(tiles==null || tiles.map()!=chosen){
            if(tiles!=null)tiles.close();
            tiles=new OnoTiles(car.getCacheDir(),BuildConfig.VERSION_NAME,()->main.post(this::redraw),chosen,OnoBaseMap.key(car));
        }
        if(renderer!=null)renderer.logo=logo();
        pins=next;
        here=position;
        heading=course;
        redraw();
    }

    /** Only Mapy.com maps carry the Mapy.com logo. */
    private Bitmap logo(){
        if(tiles==null || tiles.map().mapset==null)return null;
        if(mapyLogo==null)mapyLogo=BitmapFactory.decodeResource(car.getResources(),R.drawable.ono_mapy_logo);
        return mapyLogo;
    }

    @Override public void onSurfaceAvailable(SurfaceContainer container){
        surface=container.getSurface();
        width=container.getWidth();
        height=container.getHeight();
        renderer=new OnoMapRenderer(container.getDpi());
        renderer.logo=logo();
        redraw();
    }
    @Override public void onVisibleAreaChanged(Rect area){
        visible=new Rect(area);
        redraw();
    }
    @Override public void onSurfaceDestroyed(SurfaceContainer container){surface=null;}

    @Override public void onScroll(float distanceX,float distanceY){
        if(renderer==null)return;
        manual=renderer.moved(camera(),distanceX,distanceY);
        redraw();
    }
    @Override public void onScale(float focusX,float focusY,float scale){
        if(renderer!=null && scale>0)zoom(Math.log(scale)/Math.log(2));
    }
    @Override public void onClick(float x,float y){
        if(renderer==null)return;
        int pin=renderer.hit(x,y);
        if(pin>=0)tapped.accept(pin);
    }

    void zoom(double step){
        if(renderer==null)return;
        OnoMapRenderer.Camera now=camera();
        manual=new OnoMapRenderer.Camera(now.lat,now.lon,now.zoom+step);
        redraw();
    }

    /** Back to the automatic view. */
    void recenter(){
        manual=null;
        redraw();
    }

    private Rect area(){
        return visible==null || visible.isEmpty()?new Rect(0,0,width,height):visible;
    }

    private OnoMapRenderer.Camera camera(){
        if(manual!=null)return manual;
        List<double[]> points=new ArrayList<>();
        if(here!=null)points.add(here);
        // The three first rows frame the view; farther pumps are reached by zooming out.
        for(int i=0;i<Math.min(3,pins.size());i++)points.add(new double[]{pins.get(i).lat,pins.get(i).lon});
        return renderer.fit(points,area());
    }

    /** Several tiles arriving at once draw one frame. */
    void redraw(){
        if(queued || surface==null)return;
        queued=true;
        main.post(this::frame);
    }

    private void frame(){
        queued=false;
        if(surface==null || tiles==null || !surface.isValid())return;
        Canvas canvas;
        try{
            canvas=surface.lockCanvas(null);
        }catch(RuntimeException gone){
            return;
        }
        try{
            renderer.draw(canvas,width,height,area(),camera(),tiles,pins,here,heading,car.isDarkMode());
        }finally{
            surface.unlockCanvasAndPost(canvas);
        }
    }
}
