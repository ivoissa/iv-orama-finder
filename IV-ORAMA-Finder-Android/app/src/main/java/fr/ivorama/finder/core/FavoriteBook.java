package fr.ivorama.finder.core;

import java.util.*;
import java.util.function.Function;

/** Favoris locaux par adresse exacte. Compatible avec la liste V1.1.1. */
public final class FavoriteBook {
    public static final int NAME_LIMIT=48;
    private final Map<String,String> names=new LinkedHashMap<>();
    public static FavoriteBook load(String legacy,Function<String,String> readAlias){
        FavoriteBook book=new FavoriteBook();
        for(String a:DevicePriority.decodeFavorites(legacy))book.names.put(a,sanitize(readAlias.apply(a)));
        return book;
    }
    public static String aliasKey(String address){return "favorite-name-"+address;}
    public static String sanitize(String name){
        if(name==null)return "";
        String clean=name.replaceAll("[\\p{Cntrl}\\p{Zl}\\p{Zp}]"," ").strip();
        int limit=Math.min(NAME_LIMIT,clean.codePointCount(0,clean.length()));
        return clean.substring(0,clean.offsetByCodePoints(0,limit)).strip();
    }
    public Set<String> addresses(){return Collections.unmodifiableSet(names.keySet());}
    public boolean contains(String raw){return names.containsKey(DevicePriority.address(raw));}
    public String alias(String raw){return names.getOrDefault(DevicePriority.address(raw),"");}
    public boolean put(String raw,String name){
        String address=DevicePriority.address(raw);
        if(address.isEmpty()||(!names.containsKey(address)&&names.size()>=DevicePriority.FAVORITE_LIMIT))return false;
        names.put(address,sanitize(name));return true;
    }
    public boolean remove(String raw){return names.remove(DevicePriority.address(raw))!=null;}
    public String legacy(){return DevicePriority.encodeFavorites(addresses());}
    public String displayName(String raw,String system,String announced){
        String alias=alias(raw);
        if(!alias.isBlank())return alias;
        if(system!=null&&!system.isBlank())return system;
        if(announced!=null&&!announced.isBlank())return announced;
        String address=DevicePriority.address(raw);
        return address.isEmpty()?"Sans nom":"Sans nom · "+address.substring(12);
    }
}
