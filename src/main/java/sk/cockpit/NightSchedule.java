package sk.cockpit;

import android.content.SharedPreferences;
import java.time.LocalTime;

final class NightSchedule {
    static boolean active(int start,int end,int minute){
        if(start==end)return false;
        return start<end ? minute>=start && minute<end : minute>=start || minute<end;
    }
    static boolean now(SharedPreferences prefs){
        return prefs.getBoolean("nightEnabled",false) &&
            active(prefs.getInt("nightStart",1200),prefs.getInt("nightEnd",360),LocalTime.now().toSecondOfDay()/60);
    }
}
