package sk.cockpit;

import android.content.SharedPreferences;
import android.widget.*;
import java.util.*;

final class DriverSettings {
    private final Dashboard a;
    private final DriverProfiles profiles;
    private final SharedPreferences prefs;
    private final Runnable changed;
    DriverSettings(Dashboard screen,Runnable changed){
        a=screen;
        profiles=new DriverProfiles(a);
        prefs=Library.prefs(a);
        this.changed=changed;
    }
    private String tr(String sk,String cs){return a.tr(sk,cs);}
    void profiles(){
        List<String> names=profiles.names();
        List<String> choices=new ArrayList<>();
        for(String name:names)choices.add((name.equals(profiles.current())?"✓ ":"")+
            (name.isEmpty()?tr("Pôvodný profil","Původní profil"):name));
        choices.add(tr("＋ Nový profil","＋ Nový profil"));
        a.dialog().setTitle(tr("Profily vodičov","Profily řidičů")).setItems(choices.toArray(new String[0]),(d,i)->{
            if(i==names.size()){create();return;}
            String name=names.get(i);
            if(name.equals(profiles.current()))return;
            var confirm=a.dialog().setTitle(choices.get(i))
                .setMessage(tr("Prepnúť vzhľad, jazyk a hudobné nastavenia? Knižnica je spoločná.",
                    "Přepnout vzhled, jazyk a nastavení hudby? Knihovna je společná."))
                .setPositiveButton(tr("Prepnúť","Přepnout"),(dialog,n)->{
                    if(a.inDrive())return;
                    profiles.select(name);
                    changed.run();
                }).setNegativeButton(android.R.string.cancel,null);
            if(!name.isEmpty())confirm.setNeutralButton(tr("Zmazať","Smazat"),(dialog,n)->
                a.dialog().setMessage(tr("Zmazať profil ","Smazat profil ")+name+"?")
                    .setPositiveButton(android.R.string.ok,(popup,j)->profiles.remove(name))
                    .setNegativeButton(android.R.string.cancel,null).show());
            confirm.show();
        }).show();
    }
    private void create(){
        EditText name=new EditText(a);
        name.setSingleLine();
        name.setHint(tr("Meno vodiča","Jméno řidiče"));
        a.dialog().setTitle(tr("Nový profil","Nový profil"))
            .setMessage(tr("Otvorí sa s pôvodnými nastaveniami. Hudba aj cesty sú spoločné.",
                "Otevře se s výchozím nastavením. Hudba i cesty jsou společné."))
            .setView(name).setPositiveButton(R.string.save,(d,i)->{
                if(a.inDrive())return;
                if(profiles.create(name.getText().toString()))changed.run();
                else a.notice(a.getString(R.string.invalid_name));
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    void night(){
        int start=prefs.getInt("nightStart",1200),end=prefs.getInt("nightEnd",360);
        boolean enabled=prefs.getBoolean("nightEnabled",false);
        a.dialog().setTitle(tr("Automatická noc","Automatická noc"))
            .setMessage((enabled?tr("Zapnuté","Zapnuto"):tr("Vypnuté","Vypnuto"))+" · "+clock(start)+" – "+clock(end)+"\n"+
                tr("Stlmí iba panel Cockpitu a zvýši kontrast.","Ztlumí jen panel Cockpitu a zvýší kontrast."))
            .setPositiveButton(tr("Nastaviť čas","Nastavit čas"),(d,i)->
                pick(tr("Začiatok noci","Začátek noci"),start,from->
                    pick(tr("Koniec noci","Konec noci"),end,to->{
                        if(from==to){a.notice(tr("Vyberte rôzne časy","Vyber různé časy"));return;}
                        prefs.edit().putInt("nightStart",from).putInt("nightEnd",to).putBoolean("nightEnabled",true).apply();
                        a.recreate();
                    })))
            .setNeutralButton(enabled?tr("Vypnúť","Vypnout"):tr("Zapnúť","Zapnout"),(d,i)->{
                prefs.edit().putBoolean("nightEnabled",!enabled).apply();
                a.recreate();
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
    private String clock(int time){return String.format(Locale.ROOT,"%02d:%02d",time/60,time%60);}
    private void pick(String label,int time,java.util.function.IntConsumer done){
        TimePicker picker=new TimePicker(a);
        picker.setIs24HourView(true);
        picker.setHour(time/60);
        picker.setMinute(time%60);
        a.dialog().setTitle(label).setView(picker).setPositiveButton(android.R.string.ok,(d,i)->{
            picker.clearFocus();
            if(!a.inDrive())done.accept(picker.getHour()*60+picker.getMinute());
        }).setNegativeButton(android.R.string.cancel,null).show();
    }
}
