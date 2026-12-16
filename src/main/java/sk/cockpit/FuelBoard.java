package sk.cockpit;

import java.util.*;

final class FuelBoard {
    final String common;
    final Map<String,String> prices=new HashMap<>();
    final List<String> names=new ArrayList<>();
    final int missing;
    FuelBoard(Map<String,Map<String,String>> stations,String product,Set<String> favorites,
              Map<String,Double> distances,boolean byPrice,boolean availableOnly){
        Map<String,Integer> counts=new HashMap<>();
        stations.forEach((name,row)->{
            String price=row.get(product);
            if(price!=null){
                prices.put(name,price);
                counts.merge(price,1,Integer::sum);
            }
            if(price!=null || !availableOnly)names.add(name);
        });
        missing=stations.size()-prices.size();
        // Only a strict majority can be shown as the shared price.
        common=counts.entrySet().stream().filter(e->e.getValue()*2>prices.size())
            .map(Map.Entry::getKey).findFirst().orElse(null);
        Comparator<String> distance=Comparator.comparingDouble(n->distances.getOrDefault(n,Double.MAX_VALUE));
        Comparator<String> price=Comparator.comparingDouble(n->prices.containsKey(n)?
            Double.parseDouble(prices.get(n).replace(',','.')):Double.MAX_VALUE);
        names.sort(Comparator.comparing((String n)->!favorites.contains(n))
            .thenComparing(byPrice?price.thenComparing(distance):distance)
            .thenComparing(Comparator.naturalOrder()));
    }
}
