package sk.cockpit;

import android.content.*;
import java.util.*;

final class PanelOrder {
    static final List<String> CARDS=Arrays.asList("player","tools","weather","shortcuts");
    final List<String> order=new ArrayList<>();
    final Set<String> hidden=new HashSet<>();
    PanelOrder(SharedPreferences prefs){
        for(String key:prefs.getString("cards","").split(",")){
            if(CARDS.contains(key)&&!order.contains(key))order.add(key);
        }
        for(String key:CARDS)if(!order.contains(key))order.add(key);
        hidden.addAll(prefs.getStringSet("hiddenCards",Collections.emptySet()));
        hidden.retainAll(CARDS);
        hidden.remove("player");
    }
    void save(SharedPreferences prefs){
        prefs.edit().putString("cards",String.join(",",order)).putStringSet("hiddenCards",new HashSet<>(hidden)).apply();
    }
    void edit(Dashboard a){
        List<String> labels=new ArrayList<>();
        for(String id:order){
            String name=switch(id){
                case "player"->a.tr("Prehrávač","Přehrávač");
                case "tools"->a.tr("Hudobné nástroje","Hudební nástroje");
                case "weather"->a.tr("Počasie","Počasí");
                default->a.tr("Skratky a cesty","Zkratky a cesty");
            };
            labels.add((hidden.contains(id)?"○  ":"✓  ")+name);
        }
        a.dialog().setTitle(a.tr("Karty panela","Karty panelu"))
            .setItems(labels.toArray(new String[0]),(d,n)->{
                String id=order.get(n);
                List<String> moves=new ArrayList<>();
                if(n>0)moves.add("↑  "+a.tr("Vyššie","Výš"));
                if(n<order.size()-1)moves.add("↓  "+a.tr("Nižšie","Níž"));
                if(!id.equals("player"))moves.add(hidden.contains(id)?a.tr("Ukázať","Zobrazit"):a.tr("Skryť","Skrýt"));
                a.dialog().setTitle(labels.get(n)).setItems(moves.toArray(new String[0]),(dialog,i)->{
                    String move=moves.get(i);
                    if(move.startsWith("↑"))Collections.swap(order,n,n-1);
                    else if(move.startsWith("↓"))Collections.swap(order,n,n+1);
                    else if(!hidden.remove(id))hidden.add(id);
                    edit(a);
                }).setNegativeButton(android.R.string.cancel,(dialog,i)->edit(a)).show();
            }).setPositiveButton(R.string.save,(d,n)->{
                if(a.inDrive())return;
                save(Library.prefs(a));
                a.recreate();
            }).setNeutralButton(a.tr("Pôvodné","Výchozí"),(d,n)->{
                order.clear();order.addAll(CARDS);hidden.clear();edit(a);
            }).setNegativeButton(android.R.string.cancel,null).show();
    }
}
