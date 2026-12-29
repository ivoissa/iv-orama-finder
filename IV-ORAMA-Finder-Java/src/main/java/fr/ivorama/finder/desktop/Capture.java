package fr.ivorama.finder.desktop;
import fr.ivorama.finder.core.*;
import java.util.*;
/** Groupement volontairement limité à une session, un transport et une adresse. */
final class Capture {
    record Key(String session,String transport,String address){}
    static final class Track {
        Observation latest;
        int count;
        boolean candidate;
        final ArrayDeque<Integer> history=new ArrayDeque<>();
        void add(Observation o){
            latest=o;count++;candidate|=o.candidate();
            if(Diagnostics.validRssi(o.rssi())){if(history.size()==60)history.removeFirst();history.addLast(o.rssi());}
        }
        Key key(){return new Key(latest.session(),latest.transport(),latest.address());}
    }
    private final ArrayList<Observation> rows=new ArrayList<>();
    private final LinkedHashMap<Key,Track> tracks=new LinkedHashMap<>();
    private int dropped;
    void add(Observation o){
        if(rows.size()>=CsvImport.MAX_ROWS){dropped++;return;}
        rows.add(o);
        Key key=new Key(o.session(),o.transport(),o.address());
        tracks.computeIfAbsent(key,k->new Track()).add(o);
    }
    void reset(List<Observation> observations){rows.clear();tracks.clear();dropped=0;observations.forEach(this::add);}
    List<Observation> snapshot(){return List.copyOf(rows);}
    int size(){return rows.size();}
    int dropped(){return dropped;}
    List<Track> priorityTracks(boolean filter,Map<String,String> names,Set<String> favorites,long now){
        return tracks.values().stream().filter(t->DevicePriority.visible(t.latest,t.candidate,filter,names,favorites))
            .sorted(Comparator.comparing((Track t)->t.latest,DevicePriority.order(names,favorites,now))).toList();
    }
    List<Track> allTracks(){return new ArrayList<>(tracks.values());}
    int trackCount(){return tracks.size();}
    List<Track> tracks(boolean filter){
        return tracks.values().stream().filter(t->!filter||t.candidate)
            .sorted(Comparator.comparingLong((Track t)->t.latest.epochMs()).reversed()).toList();
    }
}
