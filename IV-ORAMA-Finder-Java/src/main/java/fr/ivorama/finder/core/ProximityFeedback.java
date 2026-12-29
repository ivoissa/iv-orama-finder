package fr.ivorama.finder.core;

import java.util.Optional;
import java.util.OptionalInt;

/** Pure feedback rules: a recent valid RSSI suffices; distance remains independently calibrated. */
public final class ProximityFeedback {
    private ProximityFeedback(){}
    public static OptionalInt level(boolean active,Observation latest,long now,Optional<RangeModel.Estimate> estimate){
        if(!active||latest==null||now-latest.epochMs()<0||now-latest.epochMs()>=5000||!Diagnostics.validRssi(latest.rssi()))return OptionalInt.empty();
        return OptionalInt.of(Diagnostics.strength(estimate.isPresent()?(int)Math.round(estimate.get().filtered()):latest.rssi()));
    }
    public static long interval(int level){return Math.max(350,1800-Math.max(0,Math.min(100,level))*14L);}
    /** Monotonic time avoids wall-clock changes affecting pulse cadence. */
    public static final class Gate {
        private long last=-1;
        public boolean due(long elapsed,int level){
            if(last<0||elapsed<last||elapsed-last>=interval(level)){last=elapsed;return true;}
            return false;
        }
        public void reset(){last=-1;}
        public void mark(long elapsed){last=elapsed;}
    }
}
