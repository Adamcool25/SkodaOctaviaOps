package sk.cockpit;

import android.app.Activity;
import android.content.*;
import android.net.Uri;
import android.widget.Toast;

final class Navigation {
    static final String[] APPS={"Google Maps","Waze","Mapy.com"};
    static Intent destination(int app,String target,boolean coordinates){
        String value=Uri.encode(target);
        return switch(app){
            case 1 -> new Intent(Intent.ACTION_VIEW,Uri.parse(coordinates?
                "https://waze.com/ul?ll="+value+"&navigate=yes":"https://waze.com/ul?q="+value+"&navigate=yes"))
                .setPackage("com.waze");
            case 2 -> new Intent(Intent.ACTION_VIEW,Uri.parse("geo:"+(coordinates?target:"0,0")+"?q="+value))
                .setPackage("cz.seznam.mapy");
            default -> new Intent(Intent.ACTION_VIEW,Uri.parse("google.navigation:q="+value))
                .setPackage("com.google.android.apps.maps");
        };
    }
    static void open(Activity activity,String target,boolean coordinates){
        int app=Library.prefs(activity).getInt("navigation",0);
        try{activity.startActivity(destination(app,target,coordinates));}
        catch(ActivityNotFoundException|SecurityException ex){
            // The user chooses another handler before any destination is shared.
            try{
                Intent geo=new Intent(Intent.ACTION_VIEW,Uri.parse("geo:0,0?q="+Uri.encode(target)));
                activity.startActivity(Intent.createChooser(geo,null));
            }catch(ActivityNotFoundException|SecurityException unavailable){
                Toast.makeText(activity,R.string.nav,Toast.LENGTH_LONG).show();
            }
        }
    }
}
