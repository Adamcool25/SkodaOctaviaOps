package sk.cockpit;

import android.content.Context;
import android.content.res.Configuration;
import java.util.Locale;

final class Language {
    static Context context(Context base){
        // The separate Cockpit ONO app follows the phone language until the driver picks one.
        String tag=Library.prefs(base).getString("language",base.getPackageName().endsWith(".ono")?"system":"sk");
        if("system".equals(tag)) return base;
        Configuration config=new Configuration(base.getResources().getConfiguration());
        config.setLocale(Locale.forLanguageTag(tag));
        return base.createConfigurationContext(config);
    }
}
