package fr.ivorama.finder.core;

import java.util.*;
import java.util.function.Predicate;

/** Presentation only: a cap on distinct observed addresses, never on capture. */
public final class DirectoryLimit {
    private DirectoryLimit(){}
    public static final int DEFAULT=10;
    public static final List<Integer> OPTIONS=List.of(5,10,20,30,50,100,0);
    public static int normalize(int limit){return OPTIONS.contains(limit)?limit:DEFAULT;}
    public static String label(int limit){return limit==0?"Tous":Integer.toString(limit);}
    public static int observedCount(List<? extends DeviceDirectory.Row<?>> rows){
        Set<String> keys=new HashSet<>();
        for(var row:rows)if(row.observed())keys.add(row.address());
        return keys.size();
    }
    /** An exact selected series reserves one address; remembered-only rows don't use the radio quota. */
    public static <T> List<DeviceDirectory.Row<T>> apply(List<DeviceDirectory.Row<T>> rows,int limit,
            Predicate<DeviceDirectory.Row<T>> selected,boolean compact){
        limit=normalize(limit);
        Set<String> chosen=new LinkedHashSet<>();
        Map<String,DeviceDirectory.Row<T>> selectedRows=new HashMap<>();
        for(var row:rows)if(row.observed()&&selected.test(row)){
            chosen.add(row.address());selectedRows.put(row.address(),row);
        }
        for(var row:rows)if(row.observed()&&(limit==0||chosen.size()<limit))chosen.add(row.address());
        List<DeviceDirectory.Row<T>> out=new ArrayList<>();
        Set<String> emitted=new HashSet<>();
        for(var row:rows){
            if(!row.observed()){out.add(row);continue;}
            if(!chosen.contains(row.address()))continue;
            if(compact){
                if(selectedRows.containsKey(row.address())&&selectedRows.get(row.address())!=row)continue;
                if(!emitted.add(row.address()))continue;
            }
            out.add(row);
        }
        return List.copyOf(out);
    }
}
