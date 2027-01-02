package sk.cockpit;

import android.graphics.*;
import java.util.*;

/**
 * Draws ONO's own map view: tiles, price labels of the pumps, the driver and the map's
 * credit. Everything that matters stays inside the area the host leaves uncovered.
 */
final class OnoMapRenderer {
    static final int TILE=256;
    /** The first rows get a price label, farther ones a dot, so that the map stays readable. */
    static final int LABELS=6;
    static final double MIN_ZOOM=6,MAX_ZOOM=17;
    static final String CREDIT="© OpenStreetMap contributors";

    /** A loaded tile, or null while it is on the way. */
    interface Tiles {
        Bitmap tile(int zoom,int x,int y);
        /** Whom the map has to name. */
        default String credit(){return CREDIT;}
        /** Whether a dark car screen gets the map inverted. */
        default boolean darkens(){return true;}
    }

    /** One pump on the map. */
    static final class Pin {
        final double lat,lon;
        final String price,name;
        final boolean star,cheapest;
        Pin(double lat,double lon,String price,String name,boolean star,boolean cheapest){
            this.lat=lat;
            this.lon=lon;
            this.price=price;
            this.name=name;
            this.star=star;
            this.cheapest=cheapest;
        }
    }

    /** The middle of the uncovered area and the zoom. */
    static final class Camera {
        final double lat,lon,zoom;
        Camera(double lat,double lon,double zoom){
            this.lat=Math.max(-85,Math.min(85,lat));
            this.lon=lon;
            this.zoom=Math.max(MIN_ZOOM,Math.min(MAX_ZOOM,zoom));
        }
    }

    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG|Paint.FILTER_BITMAP_FLAG);
    /** Screen pixels per map pixel, so that the map's own names stay readable on dense screens. */
    private final float density;
    /** The map owner's logo, drawn in the lower left corner, or null. */
    Bitmap logo;
    /** Where the labels were drawn last, for taps. The index matches the pin list. */
    private final Map<Integer,RectF> touch=new HashMap<>();

    OnoMapRenderer(int dpi){density=Math.max(1f,dpi/160f);}

    static double worldX(double lon,double zoom){return (lon+180)/360*TILE*Math.pow(2,zoom);}
    static double worldY(double lat,double zoom){
        double sin=Math.sin(Math.toRadians(lat));
        return (0.5-Math.log((1+sin)/(1-sin))/(4*Math.PI))*TILE*Math.pow(2,zoom);
    }
    static double lon(double worldX,double zoom){return worldX/(TILE*Math.pow(2,zoom))*360-180;}
    static double lat(double worldY,double zoom){
        double n=Math.PI-2*Math.PI*worldY/(TILE*Math.pow(2,zoom));
        return Math.toDegrees(Math.atan(Math.sinh(n)));
    }

    /** The closest view that shows every point inside the area, with room for the labels. */
    Camera fit(List<double[]> points,Rect area){
        if(points.isEmpty())return new Camera(49.8,15.5,7);
        double minX=Double.MAX_VALUE,minY=Double.MAX_VALUE,maxX=-Double.MAX_VALUE,maxY=-Double.MAX_VALUE;
        for(double[] p:points){
            double x=worldX(p[1],0),y=worldY(p[0],0);
            minX=Math.min(minX,x);maxX=Math.max(maxX,x);
            minY=Math.min(minY,y);maxY=Math.max(maxY,y);
        }
        // A narrow area beside the list keeps most of its width; labels may reach its edges.
        double width=Math.max(1,Math.max(area.width()*0.6,area.width()-200*density));
        double height=Math.max(1,Math.max(area.height()*0.6,area.height()-110*density));
        double zoom=Math.log(Math.min(width/density/Math.max(1e-9,maxX-minX),height/density/Math.max(1e-9,maxY-minY)))/Math.log(2);
        zoom=Math.min(14,zoom);
        return new Camera(lat((minY+maxY)/2,0),lon((minX+maxX)/2,0),zoom);
    }

    /** Where a place lands on the screen. */
    PointF screen(double lat,double lon,Camera camera,Rect area){
        return new PointF((float)(area.exactCenterX()+(worldX(lon,camera.zoom)-worldX(camera.lon,camera.zoom))*density),
            (float)(area.exactCenterY()+(worldY(lat,camera.zoom)-worldY(camera.lat,camera.zoom))*density));
    }

    /** The camera after the finger moved the map by the given screen pixels. */
    Camera moved(Camera camera,float dx,float dy){
        double x=worldX(camera.lon,camera.zoom)+dx/density,y=worldY(camera.lat,camera.zoom)+dy/density;
        return new Camera(lat(y,camera.zoom),lon(x,camera.zoom),camera.zoom);
    }

    void draw(Canvas canvas,int width,int height,Rect area,Camera camera,Tiles tiles,
              List<Pin> pins,double[] here,float heading,boolean dark){
        canvas.drawColor(dark?0xFF1F2428:0xFFE8E4DC);
        tiles(canvas,width,height,area,camera,tiles,dark);
        pins(canvas,area,camera,pins,dark);
        if(here!=null)driver(canvas,screen(here[0],here[1],camera,area),heading);
        credit(canvas,area,tiles.credit(),dark);
        if(logo!=null){
            RectF at=logoBox(area),plate=new RectF(at);
            plate.inset(-4*density,-2*density);
            paint.setColor(Color.WHITE);
            canvas.drawRoundRect(plate,6*density,6*density,paint);
            canvas.drawBitmap(logo,null,at,paint);
        }
    }

    private void tiles(Canvas canvas,int width,int height,Rect area,Camera camera,Tiles tiles,boolean dark){
        int level=(int)Math.round(camera.zoom);
        double size=TILE*density*Math.pow(2,camera.zoom-level);
        double left=worldX(camera.lon,level)/TILE*size-area.exactCenterX();
        double top=worldY(camera.lat,level)/TILE*size-area.exactCenterY();
        int count=1<<level;
        paint.setColorFilter(dark && tiles.darkens()?night():null);
        for(int x=(int)Math.floor(left/size);x*size<left+width;x++){
            for(int y=(int)Math.floor(top/size);y*size<top+height;y++){
                if(y<0 || y>=count)continue;
                Bitmap tile=tiles.tile(level,Math.floorMod(x,count),y);
                if(tile==null)continue;
                // Rounded outwards, so that no seam shows between neighbours.
                canvas.drawBitmap(tile,null,new RectF((float)Math.floor(x*size-left),(float)Math.floor(y*size-top),
                    (float)Math.ceil((x+1)*size-left),(float)Math.ceil((y+1)*size-top)),paint);
            }
        }
        paint.setColorFilter(null);
    }

    /** The light map inverted and turned back to its hues: dark ground, light names. */
    private static ColorMatrixColorFilter night(){
        return new ColorMatrixColorFilter(new float[]{
             0.45f,-1.10f,-0.11f,0,225,
            -0.33f,-0.31f,-0.11f,0,228,
            -0.33f,-1.10f, 0.67f,0,232,
             0,0,0,1,0});
    }

    /** Labels in list order: the first row is never hidden by a later one. */
    private void pins(Canvas canvas,Rect area,Camera camera,List<Pin> pins,boolean dark){
        touch.clear();
        List<RectF> taken=new ArrayList<>();
        List<Integer> labels=new ArrayList<>(),dots=new ArrayList<>();
        for(int i=0;i<pins.size();i++){
            RectF box=box(pins.get(i),screen(pins.get(i).lat,pins.get(i).lon,camera,area));
            boolean free=i<LABELS;
            for(RectF other:taken)if(RectF.intersects(box,other)){free=false;break;}
            if(free){
                taken.add(box);
                touch.put(i,box);
                labels.add(i);
            }else dots.add(i);
        }
        for(int i:dots){
            Pin pin=pins.get(i);
            PointF at=screen(pin.lat,pin.lon,camera,area);
            circle(canvas,at.x,at.y,9*density,Color.WHITE);
            circle(canvas,at.x,at.y,7*density,fill(pin));
            touch.put(i,new RectF(at.x-14*density,at.y-14*density,at.x+14*density,at.y+14*density));
        }
        for(int k=labels.size()-1;k>=0;k--){
            Pin pin=pins.get(labels.get(k));
            label(canvas,pin,screen(pin.lat,pin.lon,camera,area),touch.get(labels.get(k)),dark);
        }
    }

    private static int fill(Pin pin){return pin.cheapest?0xFF1E7B34:0xFFF7D600;}

    private String title(Pin pin){return (pin.star?"★ ":"")+(pin.price==null?"bez ceny":pin.price+" Kč");}

    private void text(float size,boolean bold,int color){
        paint.setTextSize(size*density);
        paint.setTypeface(bold?Typeface.DEFAULT_BOLD:Typeface.DEFAULT);
        paint.setColor(color);
    }

    private RectF box(Pin pin,PointF at){
        text(20,true,Color.BLACK);
        float wide=paint.measureText(title(pin));
        text(12,false,Color.BLACK);
        wide=Math.max(wide,paint.measureText(pin.name))+18*density;
        float tall=44*density,tip=10*density;
        return new RectF(at.x-wide/2,at.y-tip-tall,at.x+wide/2,at.y-tip);
    }

    private void label(Canvas canvas,Pin pin,PointF at,RectF box,boolean dark){
        float edge=2.5f*density;
        int border=dark?0xFFECECEC:0xFF2B2B2B;
        paint.setColor(border);
        canvas.drawRoundRect(new RectF(box.left-edge,box.top-edge,box.right+edge,box.bottom+edge),9*density,9*density,paint);
        Path tip=new Path();
        tip.moveTo(at.x-8*density,box.bottom);
        tip.lineTo(at.x,at.y);
        tip.lineTo(at.x+8*density,box.bottom);
        tip.close();
        canvas.drawPath(tip,paint);
        paint.setColor(fill(pin));
        canvas.drawRoundRect(box,7*density,7*density,paint);
        int ink=pin.cheapest?Color.WHITE:0xFFAD2931;
        paint.setTextAlign(Paint.Align.CENTER);
        text(20,true,ink);
        canvas.drawText(title(pin),box.centerX(),box.top+22*density,paint);
        text(12,false,pin.cheapest?Color.WHITE:0xFF2B2B2B);
        canvas.drawText(pin.name,box.centerX(),box.top+38*density,paint);
        paint.setTextAlign(Paint.Align.LEFT);
    }

    private void circle(Canvas canvas,float x,float y,float radius,int color){
        paint.setColor(color);
        canvas.drawCircle(x,y,radius,paint);
    }

    /** A blue dot, with an arrow tip in the direction of travel while the car moves. */
    private void driver(Canvas canvas,PointF at,float heading){
        circle(canvas,at.x,at.y,13*density,Color.WHITE);
        circle(canvas,at.x,at.y,10*density,0xFF1565C0);
        if(Float.isNaN(heading))return;
        canvas.save();
        canvas.rotate(heading,at.x,at.y);
        Path arrow=new Path();
        arrow.moveTo(at.x,at.y-24*density);
        arrow.lineTo(at.x+8*density,at.y-12*density);
        arrow.lineTo(at.x-8*density,at.y-12*density);
        arrow.close();
        paint.setColor(0xFF1565C0);
        canvas.drawPath(arrow,paint);
        canvas.restore();
    }

    /** The map's owners ask for a visible credit on the map. */
    private void credit(Canvas canvas,Rect area,String credit,boolean dark){
        text(11,false,0);
        float wide=paint.measureText(credit),pad=4*density;
        paint.setColor(dark?0xCC000000:0xCCFFFFFF);
        canvas.drawRect(area.right-wide-2*pad,area.bottom-18*density,area.right,area.bottom,paint);
        paint.setColor(dark?0xFFECECEC:0xFF222222);
        canvas.drawText(credit,area.right-wide-pad,area.bottom-5*density,paint);
    }

    /**
     * Mapy.com asks for its logo, at least 30 pixels high, visibly above its maps. It is dark,
     * so it lies on a white plate that also keeps it readable on aerial and night maps.
     */
    RectF logoBox(Rect area){
        float tall=30*density,wide=tall*logo.getWidth()/logo.getHeight(),gap=6*density;
        return new RectF(area.left+gap,area.bottom-gap-tall,area.left+gap+wide,area.bottom-gap);
    }

    /** The pin under a tap, or -1. */
    int hit(float x,float y){
        for(Map.Entry<Integer,RectF> e:touch.entrySet())if(e.getValue().contains(x,y))return e.getKey();
        return -1;
    }
}
