package fr.ivorama.finder;

import android.Manifest;
import android.bluetooth.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.location.Location;
import android.location.LocationManager;
import android.os.SystemClock;
import fr.ivorama.finder.core.*;
import java.util.*;

/** Private preference storage; event-driven and no active location request. */
final class AssociatedHistoryStore {
    private static final String PREFS="associated-history-v1", KEY="entries", ENABLED="enabled", GENERATION="generation", FAVORITES="favorite-history-v1";
    private static final Object LOCK=new Object();
    private AssociatedHistoryStore(){}
    private static SharedPreferences prefs(Context c){return c.getSharedPreferences(PREFS,Context.MODE_PRIVATE);}
    static boolean enabled(Context c){return prefs(c).getBoolean(ENABLED,false);}
    static long generation(Context c){return prefs(c).getLong(GENERATION,0);}
    // Separate opt-in list. Legacy favorites are not automatically authorized.
    static Set<String> favoriteHistory(Context c){
        synchronized(LOCK){return Set.copyOf(DevicePriority.decodeFavorites(prefs(c).getString(FAVORITES,"")));}
    }
    static boolean setFavoriteHistory(Context c,String address,boolean on){
        String key=DevicePriority.address(address);if(key.isEmpty())return false;
        synchronized(LOCK){
            Set<String> keys=DevicePriority.decodeFavorites(prefs(c).getString(FAVORITES,""));
            if(keys.contains(key)==on)return true;
            if(on&&keys.size()>=DevicePriority.FAVORITE_LIMIT)return false;
            if(on)keys.add(key);else keys.remove(key);
            // Invalidates all in-flight observations when consent is changed.
            return prefs(c).edit().putString(FAVORITES,DevicePriority.encodeFavorites(keys)).putLong(GENERATION,generation(c)+1).commit();
        }
    }
    static boolean allowed(Context c,String permission){return c.checkSelfPermission(permission)==PackageManager.PERMISSION_GRANTED;}
    static boolean setEnabled(Context c,boolean on){
        synchronized(LOCK){
            if(!prefs(c).edit().putBoolean(ENABLED,on).putLong(GENERATION,generation(c)+1).commit())return false;
            try{
                c.getPackageManager().setComponentEnabledSetting(new ComponentName(c,AssociatedHistoryReceiver.class),
                    on?PackageManager.COMPONENT_ENABLED_STATE_ENABLED:PackageManager.COMPONENT_ENABLED_STATE_DISABLED,PackageManager.DONT_KILL_APP);
                return true;
            }catch(RuntimeException e){
                if(on)prefs(c).edit().putBoolean(ENABLED,false).commit();return false;
            }
        }
    }
    static AssociatedHistory read(Context c){
        synchronized(LOCK){return AssociatedHistory.decode(prefs(c).getString(KEY,""));}
    }
    static boolean clear(Context c){synchronized(LOCK){return prefs(c).edit().remove(KEY).putLong(GENERATION,generation(c)+1).commit();}}
    static boolean record(Context c,boolean bonded,String address,String name,AssociatedHistory.Kind kind,long when,long elapsed,boolean foreground,long generation){
        return record(c,bonded,false,address,name,kind,when,elapsed,foreground,generation);
    }
    static boolean record(Context c,boolean bonded,boolean manualFavorite,String address,String name,AssociatedHistory.Kind kind,long when,long elapsed,boolean foreground,long generation){
        if(!enabled(c))return false;
        synchronized(LOCK){
            if(!enabled(c)||generation(c)!=generation)return false;
            try{
                String key=DevicePriority.address(address);
                // Only an explicit consent for this exact address, and only for manual sightings.
                boolean favorite=manualFavorite&&kind==AssociatedHistory.Kind.SEEN&&!key.isEmpty()&&favoriteHistory(c).contains(key);
                if(!AssociatedHistory.eligible(bonded,favorite,kind))return false;
                var history=AssociatedHistory.decode(prefs(c).getString(KEY,""));
                var old=history.get(address);
                if(old!=null&&(when<=old.time(kind)||kind==AssociatedHistory.Kind.SEEN&&old.seen()>0&&when-old.seen()<AssociatedHistory.SEEN_INTERVAL_MS))return false;
                var fix=lastFix(c,when,elapsed,foreground);
                if(!history.record(bonded,favorite,address,name,kind,when,fix))return false;
                return prefs(c).edit().putString(KEY,history.encode()).commit();
            }catch(RuntimeException e){android.util.Log.w("FinderHistory","History write unavailable ("+e.getClass().getSimpleName()+")");return false;}
        }
    }
    /** Exact real system bond, no name matching; unavailable permission fails closed. */
    static boolean isBonded(Context c,String address){
        if(!allowed(c,Manifest.permission.BLUETOOTH_CONNECT))return false;
        String key=DevicePriority.address(address);if(key.isEmpty())return false;
        try{
            BluetoothManager manager=c.getSystemService(BluetoothManager.class);
            BluetoothAdapter adapter=manager==null?null:manager.getAdapter();
            if(adapter==null)return false;
            for(BluetoothDevice d:adapter.getBondedDevices())if(key.equals(DevicePriority.address(d.getAddress()))&&d.getBondState()==BluetoothDevice.BOND_BONDED)return true;
        }catch(RuntimeException ignored){}
        return false;
    }
    private static AssociatedHistory.Fix lastFix(Context c,long when,long elapsed,boolean foreground){
        if(!allowed(c,Manifest.permission.ACCESS_COARSE_LOCATION)&&!allowed(c,Manifest.permission.ACCESS_FINE_LOCATION))return null;
        if(!foreground&&!allowed(c,Manifest.permission.ACCESS_BACKGROUND_LOCATION))return null;
        LocationManager manager=c.getSystemService(LocationManager.class);
        if(manager==null)return null;
        AssociatedHistory.Fix best=null;
        try{
            if(!manager.isLocationEnabled())return null;
            // Last-known cache only. Never requests a new fix or subscribes to location updates.
            for(String provider:manager.getProviders(true))try{
                Location loc=manager.getLastKnownLocation(provider);
                if(loc==null||!loc.hasAccuracy()||loc.isMock())continue;
                long sample=loc.getElapsedRealtimeNanos();
                if(sample<=0||sample>elapsed)continue;
                long age=(elapsed-sample)/1_000_000L;
                if(age>AssociatedHistory.MAX_FIX_AGE_MS||when<=age)continue;
                var candidate=new AssociatedHistory.Fix(loc.getLatitude(),loc.getLongitude(),loc.getAccuracy(),when-age);
                if(best==null||candidate.epochMs()>best.epochMs()||candidate.epochMs()==best.epochMs()&&candidate.accuracy()<best.accuracy())best=candidate;
            }catch(RuntimeException ignored){}
        }catch(RuntimeException ignored){}
        return best;
    }
}
