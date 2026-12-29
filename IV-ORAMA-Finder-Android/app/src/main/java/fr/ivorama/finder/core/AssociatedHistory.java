package fr.ivorama.finder.core;

import java.io.*;
import java.util.*;

/** Locally persisted latest events, restricted to confirmed bonds or individually authorized favorite sightings. */
public final class AssociatedHistory {
    public static final int MAX_DEVICES=200;
    public static final long MAX_FIX_AGE_MS=120_000L, SEEN_INTERVAL_MS=60_000L;
    public enum Kind { CONNECTED, DISCONNECTED, SEEN }
    public record Fix(double latitude,double longitude,float accuracy,long epochMs){
        public Fix {
            if(!Double.isFinite(latitude)||Math.abs(latitude)>90||!Double.isFinite(longitude)||Math.abs(longitude)>180||
                !Float.isFinite(accuracy)||accuracy<=0||epochMs<=0)throw new IllegalArgumentException("Invalid fix");
        }
        public boolean usableAt(long eventMs){return eventMs>=epochMs&&eventMs-epochMs<=MAX_FIX_AGE_MS;}
    }
    public record Located(Kind kind,long eventMs,Fix fix){
        public Located{Objects.requireNonNull(kind);Objects.requireNonNull(fix);if(!fix.usableAt(eventMs))throw new IllegalArgumentException("Invalid location time");}
    }
    public record Entry(String address,String name,long connected,long disconnected,long seen,Located located){
        public long latest(){return Math.max(connected,Math.max(disconnected,seen));}
        public long time(Kind kind){return switch(kind){case CONNECTED->connected;case DISCONNECTED->disconnected;case SEEN->seen;};}
    }
    private final Map<String,Entry> entries=new HashMap<>();
    public List<Entry> entries(){
        var out=new ArrayList<>(entries.values());out.sort(Comparator.comparingLong(Entry::latest).reversed().thenComparing(Entry::address));return List.copyOf(out);
    }
    public Entry get(String address){return entries.get(DevicePriority.address(address));}
    public void clear(){entries.clear();}
    public boolean remove(String address){return entries.remove(DevicePriority.address(address))!=null;}
    /** A favorite can authorize only a manual-scan SEEN event, never an ACL connection. */
    public static boolean eligible(boolean bonded,boolean favoriteOptIn,Kind kind){
        return kind!=null&&(bonded||favoriteOptIn&&kind==Kind.SEEN);
    }
    public boolean record(boolean bonded,String address,String name,Kind kind,long eventMs,Fix fix){
        return record(bonded,false,address,name,kind,eventMs,fix);
    }
    public boolean record(boolean bonded,boolean favoriteOptIn,String address,String name,Kind kind,long eventMs,Fix fix){
        String key=DevicePriority.address(address);
        if(!eligible(bonded,favoriteOptIn,kind)||key.isEmpty()||eventMs<=0)return false;
        Entry old=entries.get(key);
        if(old!=null&&eventMs<=old.time(kind))return false;
        if(old!=null&&kind==Kind.SEEN&&old.seen()>0&&eventMs-old.seen()<SEEN_INTERVAL_MS)return false;
        String cleaned=FavoriteBook.sanitize(name);
        if(cleaned.isBlank()&&old!=null)cleaned=old.name();
        long connect=old==null?0:old.connected(), disconnect=old==null?0:old.disconnected(), seen=old==null?0:old.seen();
        switch(kind){case CONNECTED->connect=eventMs;case DISCONNECTED->disconnect=eventMs;case SEEN->seen=eventMs;}
        Located located=old==null?null:old.located();
        if(fix!=null&&fix.usableAt(eventMs)&&(located==null||eventMs>=located.eventMs()))located=new Located(kind,eventMs,fix);
        entries.put(key,new Entry(key,cleaned,connect,disconnect,seen,located));
        if(entries.size()>MAX_DEVICES){var sorted=entries();entries.remove(sorted.get(sorted.size()-1).address());}
        return true;
    }
    /** Versioned bounded serialization, no Java deserialization or external storage. */
    public String encode(){
        try{
            var bytes=new ByteArrayOutputStream();var out=new DataOutputStream(bytes);out.writeInt(1);out.writeInt(entries.size());
            for(var e:entries()){
                out.writeUTF(e.address());out.writeUTF(e.name());out.writeLong(e.connected());out.writeLong(e.disconnected());out.writeLong(e.seen());
                out.writeBoolean(e.located()!=null);
                if(e.located()!=null){var l=e.located();out.writeByte(l.kind().ordinal());out.writeLong(l.eventMs());out.writeDouble(l.fix().latitude());out.writeDouble(l.fix().longitude());out.writeFloat(l.fix().accuracy());out.writeLong(l.fix().epochMs());}
            }
            out.flush();return Base64.getEncoder().encodeToString(bytes.toByteArray());
        }catch(IOException e){throw new IllegalStateException(e);}
    }
    public static AssociatedHistory decode(String encoded){
        var result=new AssociatedHistory();if(encoded==null||encoded.isEmpty())return result;
        if(encoded.length()>262144)throw new IllegalArgumentException("History too large");
        try(var in=new DataInputStream(new ByteArrayInputStream(Base64.getDecoder().decode(encoded)))){
            if(in.readInt()!=1)throw new IOException("Version");
            int count=in.readInt();if(count<0||count>MAX_DEVICES)throw new IOException("Count");
            for(int i=0;i<count;i++){
                String key=in.readUTF(),name=in.readUTF();long connected=in.readLong(),disconnected=in.readLong(),seen=in.readLong();
                if(!key.equals(DevicePriority.address(key))||key.isEmpty()||result.entries.containsKey(key)||connected<0||disconnected<0||seen<0||Math.max(connected,Math.max(disconnected,seen))==0)throw new IOException("Entry");
                Located located=null;
                if(in.readBoolean()){
                    int k=in.readUnsignedByte();if(k>=Kind.values().length)throw new IOException("Kind");
                    long event=in.readLong();
                    located=new Located(Kind.values()[k],event,new Fix(in.readDouble(),in.readDouble(),in.readFloat(),in.readLong()));
                    long last=switch(located.kind()){case CONNECTED->connected;case DISCONNECTED->disconnected;case SEEN->seen;};
                    if(event>last)throw new IOException("Location after event");
                }
                result.entries.put(key,new Entry(key,FavoriteBook.sanitize(name),connected,disconnected,seen,located));
            }
            if(in.read()!=-1)throw new IOException("Trailing data");return result;
        }catch(IOException|RuntimeException e){throw new IllegalArgumentException("History unreadable",e);}
    }
}
