package fr.ivorama.finder;

import android.Manifest;
import android.bluetooth.BluetoothDevice;
import android.content.*;
import android.os.SystemClock;
import fr.ivorama.finder.core.AssociatedHistory;
import java.util.concurrent.*;

/** Receives system ACL events, including when the UI is absent if Android delivers them. */
public final class AssociatedHistoryReceiver extends BroadcastReceiver {
    private static final ExecutorService WORK=Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"finder-associated-event");t.setDaemon(true);return t;});
    /** True only while the activity is resumed, not merely while its process exists. */
    static volatile boolean foreground;
    @Override public void onReceive(Context context,Intent intent){
        if(intent==null||!AssociatedHistoryStore.enabled(context)||!AssociatedHistoryStore.allowed(context,Manifest.permission.BLUETOOTH_CONNECT))return;
        AssociatedHistory.Kind kind;
        if(BluetoothDevice.ACTION_ACL_CONNECTED.equals(intent.getAction()))kind=AssociatedHistory.Kind.CONNECTED;
        else if(BluetoothDevice.ACTION_ACL_DISCONNECTED.equals(intent.getAction()))kind=AssociatedHistory.Kind.DISCONNECTED;
        else return;
        BluetoothDevice device;
        try{device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE,BluetoothDevice.class);}catch(RuntimeException e){return;}
        if(device==null)return;
        long when=System.currentTimeMillis(),elapsed=SystemClock.elapsedRealtimeNanos();
        final Context app=context.getApplicationContext();
        long generation=AssociatedHistoryStore.generation(app);
        final PendingResult pending=goAsync();
        try{WORK.execute(()->{
            try{
                if(!AssociatedHistoryStore.enabled(app)||device.getBondState()!=BluetoothDevice.BOND_BONDED)return;
                String address=device.getAddress(),name="";
                if(!AssociatedHistoryStore.isBonded(app,address))return;
                try{name=device.getAlias();if(name==null||name.isBlank())name=device.getName();}catch(RuntimeException ignored){}
                AssociatedHistoryStore.record(app,true,address,name,kind,when,elapsed,foreground,generation);
            }catch(RuntimeException e){android.util.Log.w("FinderHistory","Bluetooth event unavailable ("+e.getClass().getSimpleName()+")");}
            finally{pending.finish();}
        });}catch(RuntimeException e){pending.finish();}
    }
}
