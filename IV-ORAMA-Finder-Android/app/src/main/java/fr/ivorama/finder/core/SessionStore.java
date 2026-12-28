package fr.ivorama.finder.core;

import java.util.*;

/** Mémoire bornée; pas de fusion BLE/Classic ni de rapprochement d'adresses tournantes. */
public final class SessionStore {
    private final int limit, deviceLimit;
    private final ArrayDeque<Observation> rows = new ArrayDeque<>();
    private final LinkedHashMap<String, Track> devices = new LinkedHashMap<>(16,.75f,true);
    private long dropped;
    public SessionStore(int limit,int deviceLimit) {
        if (limit < 1 || deviceLimit < 1) throw new IllegalArgumentException();
        this.limit=limit; this.deviceLimit=deviceLimit;
    }
    public static String key(Observation o) {return o.transport()+"|"+o.address();}
    public void add(Observation o) {
        if (rows.size()==limit) { rows.removeFirst(); dropped++; }
        rows.addLast(o);
        String key=key(o);
        Track track=devices.get(key);
        if (track==null) {
            if (devices.size()==deviceLimit) devices.remove(devices.keySet().iterator().next());
            track=new Track();
            devices.put(key,track);
        }
        track.latest=o; track.count++;
        if (Diagnostics.validRssi(o.rssi())) {
            if (track.history.size()==60) track.history.removeFirst();
            track.history.addLast(o.rssi());
        }
    }
    public List<Observation> snapshot() {return List.copyOf(rows);}
    public long dropped() {return dropped;}
    public int size() {return rows.size();}
    public List<Track> tracks(boolean candidatesOnly) {
        List<Track> list=new ArrayList<>(devices.values());
        if (candidatesOnly) list.removeIf(t -> !t.latest.candidate());
        list.sort(Comparator.comparingInt((Track t)->Diagnostics.validRssi(t.latest.rssi())?t.latest.rssi():Integer.MIN_VALUE).reversed());
        return list;
    }
    public Track find(String key) {return devices.get(key);}
    public void clear() {rows.clear(); devices.clear(); dropped=0;}
    public static final class Track {
        private Observation latest;
        private long count;
        private final ArrayDeque<Integer> history=new ArrayDeque<>();
        public Observation latest() {return latest;}
        public long count() {return count;}
        public List<Integer> history() {return List.copyOf(history);}
    }
}
