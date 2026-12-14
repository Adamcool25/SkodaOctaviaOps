package sk.cockpit;

import android.content.Context;
import android.media.AudioDeviceInfo;
import android.media.AudioManager;
import java.util.*;

/** A route name is only an optional guard on resumption, never proof of projection. */
final class Vehicle {
    static Set<String> outputs(Context c) {
        Set<String> names=new TreeSet<>();
        AudioManager audio=c.getSystemService(AudioManager.class);
        if(audio==null) return names;
        for(AudioDeviceInfo d:audio.getDevices(AudioManager.GET_DEVICES_OUTPUTS)){
            if(d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
               d.getType()==AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
               d.getType()==AudioDeviceInfo.TYPE_USB_DEVICE ||
               d.getType()==AudioDeviceInfo.TYPE_USB_ACCESSORY){
                String name=d.getProductName().toString().trim();
                if(!name.isEmpty()) names.add(name);
            }
        }
        return names;
    }
    static boolean accepts(Context c) {
        String preferred=Library.prefs(c).getString("vehicle","");
        return preferred.isEmpty() || outputs(c).contains(preferred);
    }
}
