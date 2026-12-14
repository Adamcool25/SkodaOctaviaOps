package sk.cockpit;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.*;

final class Playlists {
    static Map<String,String> names(Context c) {
        Map<String,String> result = new LinkedHashMap<>();
        result.put("star",Language.context(c).getString(R.string.favorite));
        result.put("mix",Language.context(c).getString(R.string.mix));
        for (String name : new TreeSet<>(Library.prefs(c).getStringSet("names",Collections.emptySet())))
            result.put("list/"+name,name);
        return result;
    }

    static boolean create(Context c,String value) {
        String name = value.trim();
        if (name.isEmpty() || name.length()>60 || name.contains(":")) return false;
        for (String existing : names(c).values()) if (existing.equalsIgnoreCase(name)) return false;
        Set<String> set = new HashSet<>(Library.prefs(c).getStringSet("names",Collections.emptySet()));
        set.add(name);
        Library.prefs(c).edit().putStringSet("names",set).apply();
        return true;
    }

    static void remove(Context c,String key) {
        if (!key.startsWith("list/")) return;
        SharedPreferences p=Library.prefs(c);
        Set<String> set = new HashSet<>(p.getStringSet("names",Collections.emptySet()));
        set.remove(key.substring(5));
        SharedPreferences.Editor change=p.edit().putStringSet("names",set).remove(key).remove("order:"+key);
        if (key.equals(p.getString("preferred",""))) change.remove("preferred");
        if (key.equals(p.getString("queue",""))) change.remove("queue");
        change.apply();
    }
}
