package fr.ivorama.finder;

import android.bluetooth.*;
import android.bluetooth.le.*;
import android.content.*;
import android.os.*;
import android.util.SparseArray;
import fr.ivorama.finder.core.*;
import java.util.*;
import java.util.function.Consumer;

/** Acquisition réelle, uniquement en premier plan. Appels publics sur le thread UI. */
final class BluetoothEngine {
    enum Mode { NONE, BLE, CLASSIC }
    private final Context context;
    private final BluetoothAdapter adapter;
    private final BluetoothManager manager;
    private final LinkedHashMap<String,BluetoothDevice> observedDevices=new LinkedHashMap<>(16,.75f,true);
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Consumer<Observation> receive;
    private final Consumer<String> status;
    private Mode mode=Mode.NONE;
    private BluetoothLeScanner scanner;
    private ScanCallback callback;
    private boolean registered;
    private String session="",scenario="",declaredModel="";
    private final Runnable timeout=()->stop("Session terminée (30 s maximum).");

    BluetoothEngine(Context context, Consumer<Observation> receive,Consumer<String> status) {
        this.context=context; this.receive=receive; this.status=status;
        manager=context.getSystemService(BluetoothManager.class);
        adapter=manager==null?null:manager.getAdapter();
    }
    boolean available() {return adapter!=null;}
    boolean enabled() {return adapter!=null && adapter.isEnabled();}
    Mode mode(){return mode;}

    void start(Mode requested,String scenario,String declaredModel) {
        if (mode!=Mode.NONE) {status.accept("Arrête le scan actuel avant de changer de mode.");return;}
        if (!enabled()) {status.accept("Active le Bluetooth dans les réglages.");return;}
        observedDevices.clear();
        this.session=UUID.randomUUID().toString();
        this.scenario=scenario; this.declaredModel=declaredModel;
        try {
            if (requested==Mode.BLE) {
                scanner=adapter.getBluetoothLeScanner();
                if (scanner==null) {status.accept("Scanner BLE indisponible.");return;}
                mode=Mode.BLE;
                callback=new ScanCallback(){
                    @Override public void onScanResult(int type,ScanResult result){
                        main.post(()->{if (callback==this && mode==Mode.BLE) safelyHandleBle(result);});
                    }
                    @Override public void onBatchScanResults(List<ScanResult> results){
                        main.post(()->{if (callback==this && mode==Mode.BLE) for(ScanResult r:results) safelyHandleBle(r);});
                    }
                    @Override public void onScanFailed(int code){
                        main.post(()->{if(callback==this) stop("Échec du scan BLE : code "+code+". Attends quelques secondes avant de relancer.");});
                    }
                };
                ScanSettings settings=new ScanSettings.Builder()
                    .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
                    .setReportDelay(0).build();
                scanner.startScan(Collections.emptyList(),settings,callback);
            } else if (requested==Mode.CLASSIC) {
                if (adapter.isDiscovering()) {
                    status.accept("Une découverte Classic est déjà en cours. Réessaie après sa fin.");return;
                }
                mode=Mode.CLASSIC;
                IntentFilter f=new IntentFilter(BluetoothDevice.ACTION_FOUND);
                f.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
                context.registerReceiver(classicReceiver,f,Context.RECEIVER_EXPORTED);
                registered=true;
                if(!adapter.startDiscovery()) {stop("Découverte Classic refusée par Android.");return;}
            } else return;
            if(requested==Mode.CLASSIC) main.postDelayed(timeout,30000);
            status.accept(requested==Mode.BLE?"BLE en continu · premier plan":"Discovery Classic en cours · 30 s maximum");
        } catch(SecurityException | IllegalStateException e) {
            stop("Bluetooth indisponible : "+e.getClass().getSimpleName());
        }
    }
    void stop(String message) {
        Mode old=mode; mode=Mode.NONE;
        main.removeCallbacks(timeout);
        ScanCallback previous=callback; callback=null;
        if(old==Mode.BLE && scanner!=null && previous!=null) {
            try {scanner.stopScan(previous);} catch(SecurityException | IllegalStateException ignored){}
        }
        scanner=null;
        if(registered) {
            try {context.unregisterReceiver(classicReceiver);} catch(IllegalArgumentException ignored){}
            registered=false;
        }
        if(old==Mode.CLASSIC && adapter!=null) {
            try {adapter.cancelDiscovery();} catch(SecurityException | IllegalStateException ignored){}
        }
        status.accept(message);
    }
    private String deviceName(BluetoothDevice device,String advertised) {
        if(advertised!=null && !advertised.isBlank()) return advertised;
        try {String n=device.getName(); return n==null?"":n;} catch(SecurityException e){return "";}
    }
    private void safelyHandleBle(ScanResult result) {
        try {handleBle(result);} catch(SecurityException e){stop("Autorisation Bluetooth révoquée.");}
    }
    private void handleBle(ScanResult result) {
        if(result==null || result.getDevice()==null)return;
        ScanRecord record=result.getScanRecord();
        byte[] apple=null;
        boolean hasApple=false;
        StringJoiner manufacturers=new StringJoiner(";");
        StringJoiner uuids=new StringJoiner(";");
        if(record!=null){
            SparseArray<byte[]> data=record.getManufacturerSpecificData();
            if(data!=null) for(int i=0;i<data.size();i++){
                int company=data.keyAt(i); byte[] payload=data.valueAt(i);
                if(company==Diagnostics.APPLE){hasApple=true;apple=payload;}
                manufacturers.add(String.format(Locale.ROOT,"0x%04X:%s",company,Diagnostics.hex(payload)));
            }
            if(record.getServiceUuids()!=null) for(ParcelUuid uuid:record.getServiceUuids()) uuids.add(uuid.toString());
        }
        int tx=result.getTxPower();
        if(tx==ScanResult.TX_POWER_NOT_PRESENT && record!=null) tx=record.getTxPowerLevel();
        Integer validTx=(tx==ScanResult.TX_POWER_NOT_PRESENT || tx==Integer.MIN_VALUE)?null:tx;
        Integer rssi=Diagnostics.validRssi(result.getRssi())?result.getRssi():null;
        BluetoothDevice device=result.getDevice();remember(device);
        receive.accept(new Observation(System.currentTimeMillis(),session,"BLE",device.getAddress(),
            deviceName(device,record==null?null:record.getDeviceName()),rssi,hasApple,Diagnostics.hex(apple),
            manufacturers.toString(),Diagnostics.hex(record==null?null:record.getBytes()),validTx,uuids.toString(),scenario,declaredModel));
    }
    private final BroadcastReceiver classicReceiver=new BroadcastReceiver(){
        @Override public void onReceive(Context c,Intent intent) {
            if(mode!=Mode.CLASSIC)return;
            if(BluetoothAdapter.ACTION_DISCOVERY_FINISHED.equals(intent.getAction())){
                stop("Découverte Classic terminée.");return;
            }
            if(!BluetoothDevice.ACTION_FOUND.equals(intent.getAction()))return;
            BluetoothDevice device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE,BluetoothDevice.class);
            if(device==null)return;
            remember(device);
            short value=intent.getShortExtra(BluetoothDevice.EXTRA_RSSI,Short.MIN_VALUE);
            Integer rssi=Diagnostics.validRssi((int)value)?(int)value:null;
            receive.accept(new Observation(System.currentTimeMillis(),session,"Classic",device.getAddress(),
                deviceName(device,intent.getStringExtra(BluetoothDevice.EXTRA_NAME)),rssi,false,"","","",null,"",scenario,declaredModel));
        }
    };
    /** Main-thread cache of actual platform objects, not reconstructed addresses. */
    private void remember(BluetoothDevice device){
        try{
            String address=device.getAddress();
            if(address==null||address.isEmpty())return;
            observedDevices.put(address,device);
            if(observedDevices.size()>200)observedDevices.remove(observedDevices.keySet().iterator().next());
        }catch(RuntimeException ignored){/* optional metadata never blocks radio observations */}
    }
    List<BluetoothDevice> observedSnapshot(){return List.copyOf(observedDevices.values());}
    private String systemName(BluetoothDevice device){
        try{String alias=device.getAlias();if(alias!=null&&!alias.isBlank())return alias;}
        catch(RuntimeException ignored){}
        return deviceName(device,null);
    }
    private void putSystem(Map<String,String> map,BluetoothDevice device){
        String key=DevicePriority.address(device.getAddress());if(!key.isEmpty())map.put(key,systemName(device));
    }
    /** Optional read-only metadata, called off the UI thread; never connects/pairs or starts a scan. */
    SystemDevices systemDevices(List<BluetoothDevice> observed){
        Map<String,String> bonded=new HashMap<>(),connected=new HashMap<>();
        if(adapter==null||!adapter.isEnabled())return SystemDevices.empty();
        // Keep working if one optional system query fails.
        try{for(BluetoothDevice device:adapter.getBondedDevices())putSystem(bonded,device);}catch(RuntimeException ignored){}
        for(BluetoothDevice device:observed)try{
            if(device.getBondState()==BluetoothDevice.BOND_BONDED)putSystem(bonded,device);
        }catch(RuntimeException ignored){}
        if(manager!=null)for(int profile:new int[]{BluetoothProfile.GATT,BluetoothProfile.GATT_SERVER})try{
            for(BluetoothDevice device:manager.getConnectedDevices(profile))putSystem(connected,device);
        }catch(RuntimeException ignored){}
        return new SystemDevices(bonded,connected);
    }
    Map<String,String> bondedNames() {
        Map<String,String> names=new HashMap<>();
        if(adapter!=null && adapter.isEnabled()) for(BluetoothDevice device:adapter.getBondedDevices()){
            String key=DevicePriority.address(device.getAddress());
            if(!key.isEmpty())names.put(key,deviceName(device,null));
        }
        return names;
    }
    List<String> bonded() {
        List<String> list=new ArrayList<>();
        if(adapter!=null && adapter.isEnabled()) for(BluetoothDevice device:adapter.getBondedDevices())
            list.add(deviceName(device,null)+"\n"+device.getAddress());
        Collections.sort(list);
        return list;
    }
}
