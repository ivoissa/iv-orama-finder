package fr.ivorama.finder.core;

import java.util.*;
import java.util.function.*;

/** Vue du répertoire, sans ajout de mesure, sans fusion de séries ni inférence d'identité. */
public final class DeviceDirectory {
    private DeviceDirectory(){}
    public enum Group {
        ASSOCIATED("Appareils associés"), FAVORITE("Mes favoris"), OTHER("Autres appareils détectés");
        private final String label;
        Group(String label){this.label=label;}
        public String label(){return label;}
    }
    public record Row<T>(Group group,String address,T track,Observation observation){
        public boolean observed(){return observation!=null;}
        public String name(Map<String,String> paired,FavoriteBook book){
            return book.displayName(address,paired.get(address),observed()?observation.name():"");
        }
        public boolean favorite(FavoriteBook book){return book.contains(address);}
        /** Une observation passée n'est pas une détection actuelle. */
        public boolean fresh(long now){return observed()&&now-observation.epochMs()>=0&&now-observation.epochMs()<10000;}
    }
    private static Group group(String key,Map<String,String> paired,FavoriteBook book){
        return !key.isEmpty()&&paired.containsKey(key)?Group.ASSOCIATED:book.contains(key)?Group.FAVORITE:Group.OTHER;
    }
    public static <T> List<Row<T>> build(List<T> tracks,Function<T,Observation> latest,Predicate<T> candidate,
             Map<String,String> paired,FavoriteBook book,boolean onlyApple,boolean compact,long now){
        return build(tracks,latest,candidate,paired,book,onlyApple,compact,now,o->now-o.epochMs()>=0&&now-o.epochMs()<10000);
    }
    public static <T> List<Row<T>> build(List<T> tracks,Function<T,Observation> latest,Predicate<T> candidate,
             Map<String,String> paired,FavoriteBook book,boolean onlyApple,boolean compact,long now,Predicate<Observation> current){
        List<T> ordered=new ArrayList<>(tracks);
        ordered.removeIf(t->!DevicePriority.visible(latest.apply(t),candidate.test(t),onlyApple,paired,book.addresses()));
        // Prefer a current scan series over a recent series from a previous scan/transport.
        ordered.sort(Comparator.comparing((T t)->!current.test(latest.apply(t)))
            .thenComparing(Comparator.comparing(latest,DevicePriority.order(paired,book.addresses(),now))));
        Set<String> seen=new HashSet<>();
        List<Row<T>> rows=new ArrayList<>();
        for(T t:ordered){
            Observation o=latest.apply(t);
            String key=DevicePriority.address(o.address());
            if(!key.isEmpty()&&!seen.add(key)&&compact)continue;
            rows.add(new Row<>(group(key,paired,book),key.isEmpty()?o.address():key,t,o));
        }
        Set<String> remembered=new TreeSet<>(paired.keySet());remembered.addAll(book.addresses());
        for(String key:remembered)if(!seen.contains(key)){
            rows.add(new Row<>(group(key,paired,book),key,null,null));
        }
        // Stable regrouping: observed rows retain signal order, remembered-only rows follow.
        rows.sort(Comparator.comparing(Row::group));
        return List.copyOf(rows);
    }
}
