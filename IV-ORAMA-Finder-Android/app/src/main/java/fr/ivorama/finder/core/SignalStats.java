package fr.ivorama.finder.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Statistiques descriptives, aucune conversion en distance ou identité. */
public final class SignalStats {
    private SignalStats() {}
    public record Summary(int count, double mean, double median, int min, int max) {
        public String describe() {
            if(count==0)return "Aucune mesure valide";
            return String.format(java.util.Locale.FRANCE, "n=%d · médiane %.1f · moyenne %.1f · min %d · max %d dBm", count,median,mean,min,max);
        }
    }
    public static Summary of(List<Integer> input) {
        List<Integer> values=new ArrayList<>();
        for(Integer v:input)if(Diagnostics.validRssi(v))values.add(v);
        if(values.isEmpty())return new Summary(0,Double.NaN,Double.NaN,0,0);
        Collections.sort(values);
        int n=values.size(); long total=0;
        for(int v:values)total+=v;
        double median=n%2==1?values.get(n/2):(values.get(n/2-1)+values.get(n/2))/2.0;
        return new Summary(n,(double)total/n,median,values.get(0),values.get(n-1));
    }
}
