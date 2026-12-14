package sk.cockpit;

import android.app.*;
import android.graphics.*;
import android.view.View;
import android.widget.Button;
import org.junit.*;
import org.junit.runner.RunWith;
import org.robolectric.*;
import org.robolectric.annotation.*;
import org.robolectric.shadows.ShadowAlertDialog;
import java.io.*;
import static org.junit.Assert.*;

@RunWith(RobolectricTestRunner.class)
@Config(sdk=35)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class DashboardTest {
    @Test public void firstStart(){
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            AlertDialog welcome=ShadowAlertDialog.getLatestAlertDialog();
            assertTrue(welcome.isShowing());
            assertEquals("Povoliť hudbu",welcome.getButton(AlertDialog.BUTTON_POSITIVE).getText().toString());
            welcome.getButton(AlertDialog.BUTTON_NEGATIVE).performClick();
            assertFalse(welcome.isShowing());
        }
    }
    @Test @Config(qualifiers="w412dp-h892dp-port-xhdpi")
    public void phone() throws IOException { render("phone"); }
    @Test @Config(qualifiers="w892dp-h412dp-land-xhdpi")
    public void landscape() throws IOException { render("landscape"); }

    private void render(String name) throws IOException {
        Library.prefs(RuntimeEnvironment.getApplication()).edit().putBoolean("intro",true).commit();
        try(var controller=Robolectric.buildActivity(Dashboard.class).setup()){
            View root=controller.get().findViewById(android.R.id.content);
            int w=root.getResources().getDisplayMetrics().widthPixels;
            int h=root.getResources().getDisplayMetrics().heightPixels;
            root.measure(View.MeasureSpec.makeMeasureSpec(w,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(h,View.MeasureSpec.EXACTLY));
            root.layout(0,0,w,h);
            Bitmap bitmap=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
            root.draw(new Canvas(bitmap));
            assertTrue(bitmap.getPixel(0,0)!=0);
            try(FileOutputStream file=new FileOutputStream("build/"+name+".png")){
                assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG,100,file));
            }
        }
    }
}
