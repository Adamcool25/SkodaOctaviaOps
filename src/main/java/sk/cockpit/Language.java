package sk.cockpit;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

final class Language {
    /** The pump app has its own package id; only the music app is "sk.cockpit". */
    static boolean pumpApp(Context base){return !"sk.cockpit".equals(base.getPackageName());}

    static Context context(Context base){
        // The separate pump app follows the phone language until the driver picks one.
        String tag=Library.prefs(base).getString("language",pumpApp(base)?"system":"sk");
        if("system".equals(tag)) return base;
        Configuration config=new Configuration(base.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(tag));
        return base.createConfigurationContext(config);
    }
}
