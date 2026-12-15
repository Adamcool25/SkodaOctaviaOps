package sk.cockpit;

import android.content.Context;
import java.time.Instant;

/** Local, bounded diagnostics. Never include URIs, addresses, searches or track names. */
final class Events {
    enum Event { CONNECT, DISCONNECT, PAUSE, PLAY, NOISY, PLAYER_ERROR, RESTORE_FAILED, ROUTE_TIMEOUT, CHAT_OPEN, CHAT_MISSING, WEATHER_FAILED }
    static synchronized void record(Context context, Event event) {
        String history = history(context);
        String[] lines = history.split("\n");
        if (lines.length >= 50) history=history.substring(history.indexOf('\n')+1);
        Library.prefs(context).edit().putString("events",history+Instant.now()+" "+event+"\n").apply();
    }
    static String history(Context context) {
        return Library.prefs(context).getString("events","");
    }
}
