package sk.cockpit;

import android.graphics.*;
import android.graphics.drawable.Drawable;

/** Static mountain pass illustration. Rendered only as the parked player's backdrop. */
final class PassArtwork extends Drawable {
    private final Paint brush=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final boolean day;
    PassArtwork(boolean day){ this.day=day; }
    private void layer(Canvas c,int color,float... xy){
        brush.setColor(color);
        Path path=new Path();
        path.moveTo(xy[0],xy[1]);
        for(int i=2;i<xy.length;i+=2) path.lineTo(xy[i],xy[i+1]);
        path.close();
        c.drawPath(path,brush);
    }
    private void fill(Canvas c,Shader shade){
        brush.setShader(shade);
        c.drawRect(0,0,600,200,brush);
        brush.setShader(null);
    }
    @Override public void draw(Canvas c){
        Rect b=getBounds();
        c.save();
        c.translate(b.left,b.top);
        c.scale(b.width()/600f,b.height()/200f);
        fill(c,new LinearGradient(0,0,0,148,day?0xff398681:0xff153e50,day?0xffffde9e:0xff8ce6c8,Shader.TileMode.CLAMP));
        fill(c,new RadialGradient(449,67,103,0x68ffdc94,0x00ffeaab,Shader.TileMode.CLAMP));
        brush.setColor(day?0xfffff1ae:0xffe6ffdc);
        float aspect=3f*b.height()/Math.max(1,b.width());
        float radius=29/Math.max(1,aspect);
        c.drawOval(449-radius*aspect,67-radius,449+radius*aspect,67+radius,brush);
        layer(c,0xff599e97,0,80,180,73,262,94,334,47,359,51,400,86,427,76,453,89,528,46,600,82,600,200,0,200);
        layer(c,0xff317777,0,75,210,41,300,98,364,71,418,110,449,93,471,99,544,33,600,58,600,200,0,200);
        layer(c,0xffacceba,490,82,544,33,580,49,548,42,538,58,533,54,524,64,524,57);
        layer(c,0xff185557,0,26,135,2,238,53,335,116,380,103,430,119,520,82,600,63,600,200,0,200);
        layer(c,0xff103f40,0,40,216,57,339,124,449,137,600,92,600,200,0,200);
        layer(c,0xff34776c,290,130,600,130,600,200,290,200);
        layer(c,0xff163739,280,126,464,141,357,200,0,200,0,70);
        layer(c,0xff0a2e31,600,78,600,200,493,200,418,155,500,118);
        for(int i=0;i<30;i++){
            float x=473+i*4.6f,h=(i*17%23)+i*1.35f,y=133-i*1.25f;
            layer(c,0xff0b3031,x-h*.19f,y,x,y-h,x+h*.19f,y);
        }
        Path road=new Path();
        road.moveTo(420,130);
        road.cubicTo(533,142,344,157,551,200);
        road.lineTo(373,200);
        road.cubicTo(308,163,511,148,420,130);
        brush.setColor(0xff597979);
        c.drawPath(road,brush);
        layer(c,0xffc7dcc2,448,200,458,200,424,187,418,187);
        layer(c,0xffb5caba,406,180,411,180,403,174,400,174);
        layer(c,0xffb5caba,401,169,404,169,408,165,406,165);
        fill(c,new LinearGradient(40,0,460,0,0xff102326,0x00102326,Shader.TileMode.CLAMP));
        fill(c,new LinearGradient(0,100,0,200,0x00102326,0x99102326,Shader.TileMode.CLAMP));
        c.restore();
    }
    @Override public void setAlpha(int alpha){brush.setAlpha(alpha);}
    @Override public void setColorFilter(ColorFilter filter){brush.setColorFilter(filter);}
    @Override public int getOpacity(){return PixelFormat.OPAQUE;}
}
