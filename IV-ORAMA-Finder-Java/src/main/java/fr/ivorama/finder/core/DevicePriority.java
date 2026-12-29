package fr.ivorama.finder.core;

import java.util.*;

/** Classement par adresse exacte. Ni nom ni indice Apple ne prouve une association. */
public final class DevicePriority {
    private DevicePriority(){}
    public static final int FAVORITE_LIMIT=200;
    private static final java.util.regex.Pattern MAC=java.util.regex.Pattern.compile("[0-9A-F]{12}|[0-9A-F]{2}(:[0-9A-F]{2}){5}|[0-9A-F]{2}(-[0-9A-F]{2}){5}");
    public static String address(String value){
        if(value==null)return "";
        String s=value.trim().toUpperCase(Locale.ROOT);
        if(!MAC.matcher(s).matches())return "";
        s=s.replace(":","").replace("-","");
        if(s.equals("000000000000")||s.equals("FFFFFFFFFFFF"))return "";
        return String.join(":",s.substring(0,2),s.substring(2,4),s.substring(4,6),s.substring(6,8),s.substring(8,10),s.substring(10,12));
    }
    public static boolean paired(Observation o,Map<String,String> names){String key=address(o.address());return !key.isEmpty()&&names.containsKey(key);}
    public static boolean favorite(Observation o,Set<String> favorites){String key=address(o.address());return !key.isEmpty()&&favorites.contains(key);}
    public static String displayName(Observation o,Map<String,String> names){
        String name=names.get(address(o.address()));
        return name!=null&&!name.isBlank()?name:o.name().isBlank()?"Sans nom":o.name();
    }
    public static boolean visible(Observation o,boolean appleCandidate,boolean appleOnly,Map<String,String> names,Set<String> favorites){
        return !appleOnly||appleCandidate||paired(o,names)||favorite(o,favorites);
    }
    public static Comparator<Observation> order(Map<String,String> names,Set<String> favorites,long now){
        Map<String,Integer> ranks=new HashMap<>();
        return Comparator.comparingInt((Observation o)->ranks.computeIfAbsent(o.address(),raw->{
                String key=address(raw);return !key.isEmpty()&&names.containsKey(key)?0:!key.isEmpty()&&favorites.contains(key)?1:2;
            }))
            .thenComparing(o->now-o.epochMs()>=10000)
            .thenComparing(Comparator.comparingInt((Observation o)->Diagnostics.validRssi(o.rssi())?o.rssi():Integer.MIN_VALUE).reversed())
            .thenComparing(Comparator.comparingLong(Observation::epochMs).reversed())
            .thenComparing(Observation::address).thenComparing(Observation::transport).thenComparing(Observation::session);
    }
    public static Set<String> decodeFavorites(String saved){
        Set<String> result=new LinkedHashSet<>();
        if(saved!=null)for(String value:saved.split(",")){
            String key=address(value);
            if(!key.isEmpty()&&result.size()<FAVORITE_LIMIT)result.add(key);
        }
        return result;
    }
    public static boolean toggle(Set<String> favorites,String raw){
        String key=address(raw);
        if(key.isEmpty())return false;
        if(favorites.remove(key))return true;
        if(favorites.size()>=FAVORITE_LIMIT)return false;
        favorites.add(key);return true;
    }
    public static String encodeFavorites(Set<String> favorites){return String.join(",",favorites);}
}
