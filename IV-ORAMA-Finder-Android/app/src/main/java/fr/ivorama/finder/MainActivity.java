package fr.ivorama.finder;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.content.res.Configuration;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.widget.*;
import fr.ivorama.finder.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff0b1725, PANEL=0xff14283b, INK=0xffeaf3fa,
        MUTED=0xffa4bbcd, TEAL=0xff39dec2, YELLOW=0xffffca65, RED=0xffff8591, BLUE=0xff83b8ff;
    private static final int PERMISSIONS=100, EXPORT=101, ASSOCIATIONS=102, HISTORY_CONNECT=103, HISTORY_LOCATION=104, HISTORY_BACKGROUND=105;
    private final SessionStore store=new SessionStore(5000,200);
    private final Handler handler=new Handler(Looper.getMainLooper());
    private BluetoothEngine engine;
    private LinearLayout root, rows, details, discovery, expertPanel;
    private TextView status,counters,detailText,detailRssi;
    private ProgressBar detailBar;
    private Sparkline spark;
    private Spinner scenario,model;
    private Button ble,classic,stop,export;
    private Switch filter;
    private int displayLimit=DirectoryLimit.DEFAULT;
    private boolean historyEnabled;
    private Set<String> favoriteHistory=Set.of();
    private final Map<String,Long> historyAttempts=new HashMap<>();
    private TextView historyStatus;
    private TextView displayCount, audioStatus;
    private Map<String,String> bondedNames=Map.of();
    private SystemDevices systemDevices=SystemDevices.empty();
    private boolean systemReading, associatedExpanded=true;
    private int systemGeneration;
    private final java.util.concurrent.ExecutorService systemWorker=java.util.concurrent.Executors.newSingleThreadExecutor(r->{Thread t=new Thread(r,"finder-system-metadata");t.setDaemon(true);return t;});
    private FavoriteBook favorites;
    private long lastBondRefresh=-5000;
    private boolean associationsAvailable;
    private TextView associationStatus;
    private Button refreshBonded;
    private long scanStartedAt=Long.MAX_VALUE;
    private String selected,pairedAddress;
    private ScrollView scroll;
    private long lastRender;
    private TextView targetText,rangeText,calText;
    private Radar radar;
    private Switch audio,haptic,expertMode;
    private android.media.ToneGenerator tone;
    private final ProximityFeedback.Gate pulseGate=new ProximityFeedback.Gate();
    private String lastAudioResult="";
    private long testFeedbackUntil;
    private final TreeMap<Double,RangeModel.Point> points=new TreeMap<>();
    private RangeModel.Calibration calibration=RangeModel.DEFAULT;
    private boolean collecting;
    private int calibrationGeneration;
    private String calibrationScenario;
    private BluetoothEngine.Mode pending=BluetoothEngine.Mode.NONE;
    private List<Observation> exportSnapshot;
    private boolean running;
    private boolean dirty=true;
    private final Runnable refresh=new Runnable(){public void run(){
        if(!running)return;
        if(SystemClock.elapsedRealtime()-lastRender>=1500 && (dirty||engine.mode()!=BluetoothEngine.Mode.NONE||SystemClock.elapsedRealtime()-lastBondRefresh>=5000)) render();
        else updateDetail();
        handler.postDelayed(this,350);
    }};

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        setVolumeControlStream(android.media.AudioManager.STREAM_MUSIC);
        engine=new BluetoothEngine(this,o->{store.add(o);dirty=true;recordAssociatedSeen(o);},this::setStatus);
        historyEnabled=AssociatedHistoryStore.enabled(this);
        var prefs=getPreferences(MODE_PRIVATE);
        displayLimit=DirectoryLimit.normalize(prefs.getInt("display-limit-v1",DirectoryLimit.DEFAULT));
        favorites=FavoriteBook.load(prefs.getString("favorites-v1",""),a->prefs.getString(FavoriteBook.aliasKey(a),""));
        reloadFavoriteHistory();
        build();
        setStatus(engine.available()?"Prêt · Lance le scan BLE.":"Bluetooth non disponible sur ce téléphone.");
    }
    private int dp(float x){return (int)(getResources().getDisplayMetrics().density*x+.5f);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private LinearLayout vertical(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);return l;}
    private LinearLayout horizontal(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private TextView label(String text,int size,int color){
        TextView v=new TextView(this);v.setText(text);v.setTextSize(size);v.setTextColor(color);v.setTextIsSelectable(false);return v;
    }
    private TextView heading(String text,int size,int color){TextView v=label(text,size,color);v.setTypeface(null,Typeface.BOLD);return v;}
    private void add(LinearLayout parent,View view,int margin){
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(margin);parent.addView(view,lp);
    }
    private LinearLayout panel(){LinearLayout l=vertical();l.setBackground(shape(PANEL,18));l.setPadding(dp(16),dp(14),dp(16),dp(14));return l;}
    private Button button(String text,int color,Runnable f){
        Button b=new Button(this);b.setText(text);b.setAllCaps(false);b.setTextSize(14);b.setTextColor(BG);
        b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(color));b.setOnClickListener(v->f.run());return b;
    }
    private void pair(LinearLayout p,View a,View b){
        LinearLayout line=horizontal();
        LinearLayout.LayoutParams left=new LinearLayout.LayoutParams(0,-2,1);left.rightMargin=dp(6);
        line.addView(a,left);
        LinearLayout.LayoutParams right=new LinearLayout.LayoutParams(0,-2,1);right.leftMargin=dp(6);line.addView(b,right);add(p,line,4);
    }
    private Spinner spinner(String[] values){
        Spinner s=new Spinner(this);
        ArrayAdapter<String> a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,values);
        a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);
        s.setMinimumHeight(dp(48));return s;
    }
    private void build(){
        scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=vertical();root.setPadding(dp(16),dp(14),dp(16),dp(28));scroll.addView(root);setContentView(scroll);
        add(root,heading("IV-ORAMA Finder",28,INK),0);
        add(root,label("V1.2.1 · Recherche de proximité",14,TEAL),4);
        LinearLayout search=panel();add(root,search,12);
        ble=button("Scanner BLE",TEAL,()->requestScan(BluetoothEngine.Mode.BLE));
        stop=button("Arrêter",YELLOW,()->engine.stop("Scan arrêté."));pair(search,ble,stop);
        status=label("",13,MUTED);add(search,status,4);
        add(search,heading("Recherche de proximité",20,INK),8);
        targetText=label("Sélectionne un appareil.",15,INK);add(search,targetText,4);
        radar=new Radar();search.addView(radar,new LinearLayout.LayoutParams(-1,dp(156)));
        rangeText=heading("En attente de mesures",16,INK);add(search,rangeText,2);
        add(search,label("Distance indicative · le radar ne donne pas une direction.",12,MUTED),4);
        audio=new Switch(this);audio.setText("Bips téléphone");audio.setTextColor(INK);
        haptic=new Switch(this);haptic.setText("Vibrations");haptic.setTextColor(INK);pair(search,audio,haptic);
        audioStatus=label("Bips désactivés · volume média",12,MUTED);add(search,audioStatus,2);
        add(search,button("Tester le bip",BLUE,this::testBip),2);
        audio.setOnCheckedChangeListener((b,c)->{pulseGate.reset();lastAudioResult="";testFeedbackUntil=0;if(!c)stopTone();updateDetail();});
        haptic.setOnCheckedChangeListener((b,c)->{pulseGate.reset();updateDetail();});
        add(search,button("Voir mes appareils",BLUE,()->scrollTo(discovery)),5);
        expertMode=new Switch(this);expertMode.setText("Mode expert");expertMode.setTextColor(INK);add(search,expertMode,4);

        expertPanel=vertical();add(root,expertPanel,12);
        discovery=panel();add(root,discovery,12);
        add(discovery,heading("Mes appareils",21,INK),0);
        associationStatus=label("",13,MUTED);add(discovery,associationStatus,4);
        add(discovery,button("Historique de mes appareils",BLUE,this::showHistory),4);
        historyStatus=label("",12,MUTED);add(discovery,historyStatus,1);refreshHistoryStatus();
        refreshBonded=button("Lire les associations",BLUE,this::requestAssociations);add(discovery,refreshBonded,4);
        add(discovery,label("Les favoris mémorisent une adresse qui peut changer.",12,MUTED),4);
        filter=new Switch(this);filter.setText("Filtrer les autres appareils (indices Apple)");filter.setTextColor(INK);filter.setChecked(false);
        filter.setOnCheckedChangeListener((b,c)->{dirty=true;render();});add(discovery,filter,6);
        LinearLayout limitRow=horizontal();TextView limitLabel=label("Appareils observés à afficher",13,INK);
        limitRow.addView(limitLabel,new LinearLayout.LayoutParams(0,-2,1));
        String[] limits=DirectoryLimit.OPTIONS.stream().map(DirectoryLimit::label).toArray(String[]::new);
        Spinner limitSpinner=spinner(limits);limitSpinner.setContentDescription("Nombre d'appareils observés à afficher");
        limitSpinner.setSelection(DirectoryLimit.OPTIONS.indexOf(displayLimit));limitRow.addView(limitSpinner,new LinearLayout.LayoutParams(dp(100),-2));add(discovery,limitRow,4);
        displayCount=label("",12,MUTED);add(discovery,displayCount,1);
        rows=vertical();add(discovery,rows,4);
        limitSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){
            public void onItemSelected(AdapterView<?> parent,View view,int position,long id){
                int next=DirectoryLimit.OPTIONS.get(position);if(next==displayLimit)return;
                displayLimit=next;getPreferences(MODE_PRIVATE).edit().putInt("display-limit-v1",next).apply();dirty=true;render();
            }
            public void onNothingSelected(AdapterView<?> parent){}
        });

        LinearLayout control=panel();add(expertPanel,control,0);
        add(control,heading("Outils expert",20,INK),0);
        add(control,label("Situation du test",13,MUTED),8);
        scenario=spinner(new String[]{"Non précisée","Écouteurs hors boîtier","Boîtier ouvert","Boîtier fermé","Non connectés au téléphone","Témoin : AirPods éloignés/absents"});add(control,scenario,0);
        add(control,label("Modèle déclaré (manuel, non détecté)",13,MUTED),4);
        model=spinner(new String[]{"Inconnu","AirPods 3 (A2564 / A2565)","AirPods 4 (A3050 / A3053 / A3054)","AirPods 4 ANC (A3055 / A3056 / A3057)"});add(control,model,0);
        classic=button("Scanner Classic",BLUE,()->requestScan(BluetoothEngine.Mode.CLASSIC));add(control,classic,4);
        export=button("Exporter CSV",TEAL,this::export);Button clear=button("Effacer session",RED,this::confirmClear);pair(control,export,clear);
        counters=label("",13,MUTED);add(control,counters,6);
        add(control,label("Le scan s'arrête hors écran. Les mesures restent en mémoire jusqu'à fermeture du processus ou effacement.",12,MUTED),4);
        add(control,heading("Calibration",16,INK),10);
        calText=label("Modèle générique : A = −59 dBm, n = 3. Calibre la cible réelle.",13,MUTED);add(control,calText,4);
        pair(control,button("Mesurer un point",BLUE,this::chooseCalibration),button("Réinitialiser",YELLOW,()->{resetCalibration();updateDetail();}));

        details=panel();add(expertPanel,details,12);add(details,heading("Signal sélectionné",20,INK),0);
        detailRssi=heading("— dBm",34,TEAL);add(details,detailRssi,8);
        detailBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);detailBar.setMax(100);
        detailBar.setProgressTintList(android.content.res.ColorStateList.valueOf(TEAL));add(details,detailBar,6);
        spark=new Sparkline();details.addView(spark,new LinearLayout.LayoutParams(-1,dp(100)));
        add(details,label("RSSI brut · 60 dernières mesures valides · axe −100 à −30 dBm (borné)",12,MUTED),4);
        detailText=label("Sélectionne un appareil détecté.",13,INK);detailText.setTextIsSelectable(true);add(details,detailText,8);
        LinearLayout learn=panel();add(expertPanel,learn,12);add(learn,heading("Comprendre le diagnostic",18,INK),0);
        add(learn,label("RSSI : puissance reçue en dBm. −45 est plus fort que −85. La main, les murs et le boîtier perturbent la mesure. Distance estimée par atténuation radio, avec incertitude ; aucune direction.",14,INK),8);
        add(learn,label("0x004C : format déclaré Apple, 0x0075 : format Samsung. Un format, un nom ou un service ne prouve pas la marque. Les indices divergents restent visibles.",14,INK),8);
        add(learn,label("BLE : annonces diffusées. Classic : appareils découvrables. Une association n'est pas une présence et les adresses BLE peuvent changer.",14,INK),8);
        expertPanel.setVisibility(View.GONE);
        expertMode.setOnCheckedChangeListener((b,c)->{expertPanel.setVisibility(c?View.VISIBLE:View.GONE);dirty=true;render();});
        render();
    }

    private void scrollTo(View view){
        if(view!=null)scroll.post(()->{Rect rect=new Rect();view.getDrawingRect(rect);scroll.offsetDescendantRectToMyCoords(view,rect);scroll.smoothScrollTo(0,rect.top);});
    }
    private void setStatus(String message){status.setText(message);dirty=true;updateButtons();if(engine.mode()==BluetoothEngine.Mode.NONE){stopTone();pulseGate.reset();lastAudioResult="";testFeedbackUntil=0;if(running)updateDetail();}}
    private void updateButtons(){
        boolean idle=engine.mode()==BluetoothEngine.Mode.NONE;
        ble.setEnabled(idle && engine.available());classic.setEnabled(idle && engine.available());
        stop.setEnabled(!idle);scenario.setEnabled(idle);model.setEnabled(idle);
        export.setEnabled(store.size()>0);
    }
    private boolean granted(String p){return checkSelfPermission(p)==PackageManager.PERMISSION_GRANTED;}
    private boolean bluetoothPermissions(){return granted(Manifest.permission.BLUETOOTH_SCAN)&&granted(Manifest.permission.BLUETOOTH_CONNECT);}
    private boolean permissions(){return bluetoothPermissions()&&granted(Manifest.permission.ACCESS_FINE_LOCATION);}
    private void requestScan(BluetoothEngine.Mode mode){
        if(!permissions()){
            pending=mode;
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT,Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},PERMISSIONS);
            return;
        }
        start(mode);
    }
    @Override public void onRequestPermissionsResult(int request,String[] p,int[] results){
        super.onRequestPermissionsResult(request,p,results);
        if(request==PERMISSIONS){
            BluetoothEngine.Mode mode=pending;pending=BluetoothEngine.Mode.NONE;
            if(mode!=BluetoothEngine.Mode.NONE && permissions())start(mode);
            else if(mode!=BluetoothEngine.Mode.NONE)setStatus("Autorisations nécessaires : appareils à proximité et position précise pour la recherche de proximité. Vérifie les réglages.");
            else setStatus("Autorisation Bluetooth refusée.");
        }else if(request==HISTORY_CONNECT){
            if(granted(Manifest.permission.BLUETOOTH_CONNECT))toggleHistory(true);
            else Toast.makeText(this,"Autorisation Bluetooth manquante : historique désactivé.",Toast.LENGTH_LONG).show();
        }else if(request==HISTORY_LOCATION||request==HISTORY_BACKGROUND){
            refreshHistoryStatus();
            if(request==HISTORY_BACKGROUND&&!granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION))
                Toast.makeText(this,"Position hors écran non autorisée ; les dates restent enregistrables.",Toast.LENGTH_LONG).show();
        }else if(request==ASSOCIATIONS){
            lastBondRefresh=-5000;dirty=true;render();
            if(!granted(Manifest.permission.BLUETOOTH_CONNECT))setStatus("Autorisation Bluetooth refusée.");
        }
    }
    private void start(BluetoothEngine.Mode mode){
        try {
            if(!engine.enabled()){setStatus("Active Bluetooth dans les réglages puis relance.");return;}
            String situation=scenario.getSelectedItem().toString()+"|"+model.getSelectedItem().toString();
            if(calibrationScenario!=null&&!calibrationScenario.equals(situation))resetCalibration();
            lastBondRefresh=-5000;
            scanStartedAt=System.currentTimeMillis();
            engine.start(mode,scenario.getSelectedItem().toString(),model.getSelectedItem().toString());
        }catch(SecurityException e){setStatus("Autorisation Bluetooth manquante.");}
    }
    private void requestAssociations(){
        if(!granted(Manifest.permission.BLUETOOTH_CONNECT)){
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},ASSOCIATIONS);return;
        }
        lastBondRefresh=-5000;dirty=true;render();
        if(!associationsAvailable)setStatus("Active Bluetooth pour lire les associations.");
    }
    private void confirmClear(){
        new AlertDialog.Builder(this).setTitle("Effacer les observations ?").setMessage("Les mesures non exportées seront perdues.")
            .setNegativeButton("Annuler",null).setPositiveButton("Effacer",(d,w)->{
                if(engine.mode()!=BluetoothEngine.Mode.NONE)engine.stop("Scan arrêté.");
                store.clear();selected=null;pairedAddress=null;resetCalibration();dirty=true;render();
            }).show();
    }
    private void refreshAssociations(){
        long now=SystemClock.elapsedRealtime();
        if(now-lastBondRefresh<5000)return;
        lastBondRefresh=now;
        try{associationsAvailable=granted(Manifest.permission.BLUETOOTH_CONNECT)&&engine.enabled();}
        catch(RuntimeException e){associationsAvailable=false;}
        if(!associationsAvailable){
            systemGeneration++;systemReading=false;systemDevices=SystemDevices.empty();bondedNames=Map.of();return;
        }
        if(systemReading||systemWorker.isShutdown())return;
        systemReading=true;
        final int generation=++systemGeneration;
        final var devices=engine.observedSnapshot();
        systemWorker.execute(()->{
            SystemDevices read;boolean ok;
            try{read=engine.systemDevices(devices);ok=true;}
            catch(RuntimeException e){read=SystemDevices.empty();ok=false;}
            final SystemDevices result=read;final boolean success=ok;
            handler.post(()->{
                if(generation!=systemGeneration||isDestroyed())return;
                systemReading=false;
                try{associationsAvailable=success&&granted(Manifest.permission.BLUETOOTH_CONNECT)&&engine.enabled();}
                catch(RuntimeException e){associationsAvailable=false;}
                systemDevices=associationsAvailable?result:SystemDevices.empty();
                bondedNames=systemDevices.known();dirty=true;
                if(running)render();
            });
        });
    }
    private void refreshHistoryStatus(){
        if(historyStatus==null)return;
        String state=historyEnabled?"Historique activé · associés + "+favoriteHistory.size()+" favori(s) autorisé(s)":"Historique désactivé";
        if(historyEnabled&&!granted(Manifest.permission.BLUETOOTH_CONNECT))state+=" · autorisation Bluetooth nécessaire";
        historyStatus.setText(state);
    }
    private void toggleHistory(boolean on){
        if(on&&!granted(Manifest.permission.BLUETOOTH_CONNECT)){
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_CONNECT},HISTORY_CONNECT);return;
        }
        boolean ok=AssociatedHistoryStore.setEnabled(this,on);
        historyEnabled=AssociatedHistoryStore.enabled(this);historyAttempts.clear();refreshHistoryStatus();
        if(!ok)Toast.makeText(this,"Modification de l'historique indisponible.",Toast.LENGTH_LONG).show();
        else Toast.makeText(this,on?"Historique activé pour les associés et favoris autorisés.":"Historique en pause.",Toast.LENGTH_SHORT).show();
    }
    private void recordAssociatedSeen(Observation o){
        if(!historyEnabled||!running||engine.mode()!=BluetoothEngine.Mode.BLE||!"BLE".equals(o.transport()))return;
        String key=DevicePriority.address(o.address());
        if(key.isEmpty())return;
        boolean bonded=systemDevices.isBonded(key);
        boolean opted=favorites.contains(key)&&favoriteHistory.contains(key);
        if(!AssociatedHistory.eligible(bonded,opted,AssociatedHistory.Kind.SEEN))return;
        long elapsed=SystemClock.elapsedRealtime();
        Long last=historyAttempts.get(key);
        if(last!=null&&elapsed>=last&&elapsed-last<AssociatedHistory.SEEN_INTERVAL_MS)return;
        if(historyAttempts.size()>=200&&!historyAttempts.containsKey(key))historyAttempts.clear();
        historyAttempts.put(key,elapsed);
        long eventElapsed=SystemClock.elapsedRealtimeNanos(),when=o.epochMs(),generation=AssociatedHistoryStore.generation(this);
        String name=favorites.displayName(key,bondedNames.get(key),o.name());
        if(systemWorker.isShutdown())return;
        try{systemWorker.execute(()->{
            if(!AssociatedHistoryStore.enabled(this))return;
            // Do not query bond state for an opted-in non-associated favorite.
            boolean confirmedBond=bonded&&AssociatedHistoryStore.isBonded(this,key);
            AssociatedHistoryStore.record(this,confirmedBond,opted,key,name,AssociatedHistory.Kind.SEEN,when,eventElapsed,AssociatedHistoryReceiver.foreground,generation);
        });}catch(java.util.concurrent.RejectedExecutionException ignored){}
    }
    private static String historyDate(long epoch){
        if(epoch<=0)return "Non enregistré";
        return java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss",Locale.FRANCE)
            .withZone(java.time.ZoneId.systemDefault()).format(java.time.Instant.ofEpochMilli(epoch));
    }
    private static String historyKind(AssociatedHistory.Kind kind){
        return switch(kind){case CONNECTED->"connexion";case DISCONNECTED->"déconnexion";case SEEN->"détection BLE";};
    }
    private void historyMap(AssociatedHistory.Fix fix){
        String coords=String.format(Locale.ROOT,"%.6f,%.6f",fix.latitude(),fix.longitude());
        try{startActivity(new Intent(Intent.ACTION_VIEW,android.net.Uri.parse("geo:"+coords+"?q="+coords)));}
        catch(ActivityNotFoundException e){Toast.makeText(this,"Aucune application de carte. Coordonnées : "+coords,Toast.LENGTH_LONG).show();}
    }
    private void historyLocationPermission(){
        boolean foreground=granted(Manifest.permission.ACCESS_COARSE_LOCATION)||granted(Manifest.permission.ACCESS_FINE_LOCATION);
        if(!foreground){
            new AlertDialog.Builder(this).setTitle("Mémoriser une position")
                .setMessage("Finder lit uniquement une position récente déjà en cache lorsque ton appareil associé se connecte, se déconnecte ou est détecté, ou lorsqu’un favori autorisé est détecté pendant ton scan. Aucun GPS permanent. Tu peux conserver seulement les dates.")
                .setNegativeButton("Annuler",null).setPositiveButton("Autoriser",(d,w)->requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION,Manifest.permission.ACCESS_FINE_LOCATION},HISTORY_LOCATION)).show();
        }else if(!granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)){
            String option=getPackageManager().getBackgroundPermissionOptionLabel().toString();
            new AlertDialog.Builder(this).setTitle("Position hors écran (facultative)")
                .setMessage("Pour mémoriser une position déjà disponible lors d'une connexion hors écran, autorise la localisation « "+option+" ». Aucune demande GPS active. Si tu refuses, Finder peut mémoriser les dates sans position hors écran.")
                .setNegativeButton("Annuler",null).setPositiveButton("Autoriser",(d,w)->requestPermissions(new String[]{Manifest.permission.ACCESS_BACKGROUND_LOCATION},HISTORY_BACKGROUND))
                .setNeutralButton("Réglages",(d,w)->startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())))).show();
        }else Toast.makeText(this,"Localisation hors écran déjà autorisée.",Toast.LENGTH_SHORT).show();
    }
    private void showHistory(){
        LinearLayout content=vertical();content.setPadding(dp(16),dp(10),dp(16),dp(10));
        ScrollView viewport=new ScrollView(this);viewport.addView(content);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("Historique de mes appareils").setView(viewport).setPositiveButton("Fermer",null).create();
        add(content,label(historyEnabled?"Enregistrement activé · associés et favoris autorisés":"Enregistrement en pause",15,INK),0);
        add(content,label("Les dates sont celles des événements reçus. La position est celle du téléphone, issue du cache Android (âge maximal : 2 min). Les favoris autorisés sont enregistrés uniquement pendant un scan BLE manuel, au plus une fois par minute. Les connexions et déconnexions restent réservées aux associés.",12,MUTED),4);
        add(content,button(historyEnabled?"Mettre en pause":"Activer l'historique",historyEnabled?YELLOW:TEAL,()->{dialog.dismiss();toggleHistory(!historyEnabled);}),4);
        boolean location=granted(Manifest.permission.ACCESS_COARSE_LOCATION)||granted(Manifest.permission.ACCESS_FINE_LOCATION);
        String locationState=granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION)?"Position hors écran autorisée":location?"Position autorisée uniquement au premier plan":"Position non autorisée · dates seules";
        add(content,label(locationState,13,MUTED),4);
        if(!granted(Manifest.permission.ACCESS_BACKGROUND_LOCATION))add(content,button(location?"Autoriser la position hors écran":"Autoriser la position",BLUE,()->{dialog.dismiss();historyLocationPermission();}),4);
        try{
            var history=AssociatedHistoryStore.read(this);
            if(history.entries().isEmpty())add(content,label("Aucun événement enregistré. Une connexion future ou un scan BLE pourra alimenter cet historique.",14,MUTED),8);
            for(var entry:history.entries()){
                LinearLayout item=panel();add(content,item,8);
                add(item,heading(favorites.displayName(entry.address(),entry.name(),""),16,INK),0);
                if(favoriteHistory.contains(entry.address()))add(item,label("★ Favori autorisé · détections BLE",12,YELLOW),2);
                else if(!systemDevices.isBonded(entry.address()))add(item,label("Historique mémorisé · association non confirmée actuellement",12,MUTED),2);
                add(item,label("Connexion reçue : "+historyDate(entry.connected())+"\nDéconnexion reçue : "+historyDate(entry.disconnected())+"\nDétection BLE mémorisée : "+historyDate(entry.seen()),13,INK),4);
                if(entry.located()!=null){
                    var l=entry.located();var f=l.fix();
                    add(item,label("Dernière position connue du téléphone · "+historyKind(l.kind())+" reçue le "+historyDate(l.eventMs())+"\nPosition du "+historyDate(f.epochMs())+String.format(Locale.FRANCE," · précision indicative ±%.0f m\n%.6f, %.6f",f.accuracy(),f.latitude(),f.longitude()),12,MUTED),4);
                    if(l.eventMs()<entry.latest())add(item,label("Aucune position disponible pour l'événement plus récent.",12,YELLOW),4);
                    add(item,button("Voir sur une carte",BLUE,()->historyMap(f)),4);
                }else add(item,label("Position indisponible",13,MUTED),4);
            }
        }catch(RuntimeException e){add(content,label("Historique illisible. Tu peux l'effacer volontairement.",13,YELLOW),6);}
        add(content,button("Effacer l'historique",RED,()->{
            dialog.dismiss();
            new AlertDialog.Builder(this).setTitle("Effacer l'historique ?").setMessage("Les dates et positions mémorisées seront supprimées. Les favoris et mesures radio ne sont pas modifiés.")
                .setNegativeButton("Annuler",null).setPositiveButton("Effacer",(d,w)->{
                    if(!AssociatedHistoryStore.clear(this))Toast.makeText(this,"Effacement non confirmé.",Toast.LENGTH_LONG).show();
                    historyAttempts.clear();showHistory();
                }).show();
        }),10);
        dialog.show();
    }
    private void reloadFavoriteHistory(){
        Set<String> keys=new HashSet<>(AssociatedHistoryStore.favoriteHistory(this));
        keys.retainAll(favorites.addresses());
        favoriteHistory=Set.copyOf(keys);
    }
    private boolean changeFavoriteHistory(String address,boolean on){
        boolean ok=AssociatedHistoryStore.setFavoriteHistory(this,address,on);
        reloadFavoriteHistory();historyAttempts.remove(DevicePriority.address(address));refreshHistoryStatus();
        if(!ok)Toast.makeText(this,"Réglage d'historique non enregistré.",Toast.LENGTH_LONG).show();
        return ok;
    }
    private boolean saveFavorites(String changed){
        var editor=getPreferences(MODE_PRIVATE).edit().putString("favorites-v1",favorites.legacy());
        String key=DevicePriority.address(changed);
        if(favorites.contains(key))editor.putString(FavoriteBook.aliasKey(key),favorites.alias(key));
        else editor.remove(FavoriteBook.aliasKey(key));
        boolean saved=editor.commit();dirty=true;render();
        if(!saved)Toast.makeText(this,"Écriture du favori non confirmée.",Toast.LENGTH_LONG).show();
        return saved;
    }
    private void editFavorite(DeviceDirectory.Row<SessionStore.Track> row){
        String address=row.address();if(DevicePriority.address(address).isEmpty())return;
        boolean existing=favorites.contains(address);
        EditText name=new EditText(this);name.setSingleLine(true);name.setHint("Ex. Boîtier AirPods");
        name.setInputType(android.text.InputType.TYPE_CLASS_TEXT|android.text.InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        name.setText(existing?favorites.alias(address):row.observed()?row.observation().name():bondedNames.getOrDefault(address,""));
        name.setSelectAllOnFocus(true);
        LinearLayout content=vertical();content.setPadding(dp(20),dp(8),dp(20),0);
        add(content,label("Nom personnalisé (facultatif, 48 caractères). Il ne prouve pas l'identité de l'appareil.",13,MUTED),0);
        add(content,name,4);
        CheckBox remember=new CheckBox(this);
        remember.setText("Mémoriser la dernière position connue");
        remember.setTextColor(INK);remember.setChecked(existing&&favoriteHistory.contains(address));
        add(content,remember,4);
        add(content,label("Uniquement pendant un scan BLE manuel, si l’historique général est activé. Aucun scan supplémentaire. Décoche pour arrêter les futures mémorisations.",12,MUTED),2);
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle(existing?"Modifier le favori":"Ajouter aux favoris").setView(content)
            .setNegativeButton("Annuler",null).setPositiveButton("Enregistrer",(d,w)->{
                // Revoke first, before any edit that turns consent off. Never authorize a failed favorite save.
                if(!remember.isChecked()&&!changeFavoriteHistory(address,false))return;
                if(favorites.put(address,name.getText().toString())){
                    boolean saved=saveFavorites(address);
                    if(saved&&remember.isChecked())changeFavoriteHistory(address,true);
                    dirty=true;render();
                    if(saved&&remember.isChecked()&&!historyEnabled)
                        Toast.makeText(this,"Active aussi l’historique général dans Mes appareils.",Toast.LENGTH_LONG).show();
                }else Toast.makeText(this,"Limite de 200 favoris atteinte.",Toast.LENGTH_SHORT).show();
            });
        if(existing)dialog.setNeutralButton("Retirer",(d,w)->{if(changeFavoriteHistory(address,false)){favorites.remove(address);saveFavorites(address);}});
        dialog.show();
    }
    private void selectRow(DeviceDirectory.Row<SessionStore.Track> row){
        String next=row.observed()?SessionStore.key(row.observation()):null;
        if(!Objects.equals(next,selected)||!Objects.equals(row.observed()?null:row.address(),pairedAddress)){resetCalibration();pulseGate.reset();lastAudioResult="";stopTone();}
        selected=next;pairedAddress=row.observed()?null:row.address();dirty=true;render();scroll.smoothScrollTo(0,0);
    }
    private boolean live(Observation o,long now){
        return o!=null&&engine.mode()!=BluetoothEngine.Mode.NONE&&o.epochMs()>=scanStartedAt&&
            now-o.epochMs()>=0&&now-o.epochMs()<10000&&
            (engine.mode()==BluetoothEngine.Mode.BLE?"BLE":"Classic").equals(o.transport());
    }
    private void render(){
        dirty=false;lastRender=SystemClock.elapsedRealtime();updateButtons();refreshAssociations();
        associationStatus.setText(associationsAvailable?(systemReading?"Lecture système… · ":"")+systemDevices.bonded().size()+" association(s) reconnue(s) · "+systemDevices.connected().size()+" connexion(s) GATT reconnue(s)":"Associations indisponibles · autorise Bluetooth");
        refreshBonded.setVisibility(associationsAvailable?View.GONE:View.VISIBLE);
        long now=System.currentTimeMillis();
        List<SessionStore.Track> tracks=store.tracks(false);
        var directory=DeviceDirectory.build(tracks,SessionStore.Track::latest,t->t.latest().candidate(),bondedNames,favorites,filter.isChecked(),!expertMode.isChecked(),now,o->live(o,now));
        if(selected==null&&pairedAddress!=null){
            for(var row:directory)if(row.observed()&&row.address().equals(pairedAddress)&&live(row.observation(),now)){
                selected=SessionStore.key(row.observation());pairedAddress=null;pulseGate.reset();lastAudioResult="";break;
            }
        }
        // Keep the selected exact radio series accessible across mode changes.
        if(selected!=null&&directory.stream().noneMatch(r->r.observed()&&SessionStore.key(r.observation()).equals(selected))){
            var selectedTrack=store.find(selected);
            if(selectedTrack!=null){
                var expanded=DeviceDirectory.build(tracks,SessionStore.Track::latest,t->t.latest().candidate(),bondedNames,favorites,false,false,now,o->live(o,now));
                var extra=expanded.stream().filter(r->r.observed()&&SessionStore.key(r.observation()).equals(selected)).findFirst();
                if(extra.isPresent()){
                    var list=new ArrayList<>(directory);list.add(0,extra.get());directory=list;
                }
            }
        }
        int totalObserved=DirectoryLimit.observedCount(directory);
        directory=DirectoryLimit.apply(directory,displayLimit,r->r.observed()&&Objects.equals(SessionStore.key(r.observation()),selected),!expertMode.isChecked());
        displayCount.setText(DirectoryLimit.observedCount(directory)+"/"+totalObserved+" adresses affichées · mesures conservées");
        counters.setText(store.size()+" mesures · "+tracks.size()+" séries · "+store.dropped()+" anciennes mesures écartées");
        rows.removeAllViews();
        for(DeviceDirectory.Group group:DeviceDirectory.Group.values()){
            List<DeviceDirectory.Row<SessionStore.Track>> groupRows=new ArrayList<>();
            for(var row:directory)if(row.group()==group)groupRows.add(row);
            int color=group==DeviceDirectory.Group.ASSOCIATED?TEAL:group==DeviceDirectory.Group.FAVORITE?YELLOW:INK;
            if(group==DeviceDirectory.Group.ASSOCIATED){
                long detected=groupRows.stream().filter(r->live(r.observation(),now)).count();
                Button fold=button((associatedExpanded?"▾ ":"▸ ")+"Associés / connectés ("+groupRows.size()+") · "+detected+" détecté(s)",TEAL,()->{associatedExpanded=!associatedExpanded;dirty=true;render();});
                add(rows,fold,14);
                if(!associatedExpanded)continue;
            }else add(rows,heading(group.label()+" ("+groupRows.size()+")",17,color),14);
            if(groupRows.isEmpty()){
                String message=group==DeviceDirectory.Group.ASSOCIATED?(associationsAvailable?"Aucune association ou connexion GATT reconnue par Android.":"Associations non disponibles."):
                    group==DeviceDirectory.Group.FAVORITE?"Ajoute un favori avec ☆. Un associé favori reste dans la section précédente.":"Aucun autre signal correspondant au filtre.";
                add(rows,label(message,13,MUTED),4);continue;
            }
            for(var row:groupRows)renderRow(row,now);
        }
        updateDetail();
    }
    private void renderRow(DeviceDirectory.Row<SessionStore.Track> row,long now){
        Observation o=row.observation();String key=row.observed()?SessionStore.key(o):null;
        boolean active=live(o,now), favorite=row.favorite(favorites);
        boolean chosen=row.observed()?Objects.equals(key,selected):Objects.equals(row.address(),pairedAddress);
        LinearLayout item=vertical();item.setPadding(dp(12),dp(8),dp(12),dp(8));
        item.setBackground(shape(chosen?0xff23505a:0xff1a3348,12));
        LinearLayout head=horizontal();TextView name=heading(row.name(bondedNames,favorites),16,INK);
        head.addView(name,new LinearLayout.LayoutParams(0,-2,1));
        String value=active&&Diagnostics.validRssi(o.rssi())?o.rssi()+" dBm":"—";
        head.addView(heading(value,15,active?TEAL:MUTED));add(item,head,0);
        LinearLayout actions=horizontal();
        String state=active?"Détecté":row.observed()?"Non détecté actuellement · "+age(o):"Non détecté";
        if(systemDevices.isBonded(row.address())||systemDevices.isConnected(row.address()))state=systemDevices.label(row.address())+" · "+state;
        TextView mark=label((favorite?(favoriteHistory.contains(row.address())?"★ Favori · historique autorisé · ":"★ Favori · "):"")+state,12,row.group()==DeviceDirectory.Group.ASSOCIATED?TEAL:favorite?YELLOW:MUTED);
        actions.addView(mark,new LinearLayout.LayoutParams(0,-2,1));
        Button star=button(favorite?"✎":"☆",favorite?YELLOW:BLUE,()->editFavorite(row));
        star.setContentDescription(favorite?"Renommer ou retirer le favori":"Ajouter aux favoris");
        star.setEnabled(!DevicePriority.address(row.address()).isEmpty());
        actions.addView(star,new LinearLayout.LayoutParams(dp(54),dp(48)));add(item,actions,0);
        if(o!=null){
            var identification=o.identification();
            int evidenceColor=identification.level()==IdentityEngine.Level.DATA_CONFLICT||identification.level()==IdentityEngine.Level.DIVERGENT?YELLOW:BLUE;
            add(item,label(identification.summary(),12,evidenceColor),2);
        }
        if(expertMode.isChecked()){
            add(item,label(row.address()+(o==null?"":" · "+o.transport()),12,BLUE),2);
            if(o!=null)add(item,label("Dernier RSSI : "+(o.rssi()==null?"—":o.rssi()+" dBm")+" · "+o.time(),12,MUTED),2);
        }
        item.setContentDescription("Sélectionner "+name.getText());item.setFocusable(true);
        item.setOnClickListener(v->selectRow(row));add(rows,item,5);
    }
    private String age(Observation o){long seconds=Math.max(0,(System.currentTimeMillis()-o.epochMs())/1000);return "vu il y a "+seconds+" s"+(seconds>=10?" (ancien)":"");}
    private void updateDetail(){
        SessionStore.Track t=selected==null?null:store.find(selected);
        updateSearch(t);
        if(!expertMode.isChecked())return;
        if(t==null){detailRssi.setText("— dBm");detailRssi.setTextColor(TEAL);detailText.setText("Sélectionne un appareil détecté.");detailBar.setProgress(0);spark.values=List.of();spark.invalidate();return;}
        Observation o=t.latest();
        boolean stale=System.currentTimeMillis()-o.epochMs()>=10000;
        detailRssi.setText(o.rssi()==null?"— dBm":o.rssi()+" dBm"+(stale?" · ancien":""));
        detailRssi.setTextColor(stale?MUTED:TEAL);
        detailBar.setProgress(stale?0:Diagnostics.strength(o.rssi()));
        spark.values=t.history();spark.invalidate();
        detailText.setText((o.name().isBlank()?"Sans nom":o.name())+"  ·  "+o.transport()+"\n"+o.address()+"\n"+
            o.identification().details()+"\n"+Diagnostics.proximity(o.rssi())+" · "+age(o)+"\n"+t.count()+" observations pour cette adresse\n"+SignalStats.of(t.history()).describe()+"\n"+
            "Tx annoncé : "+(o.txPower()==null?"indisponible":o.txPower()+" dBm")+"\n"+
            "Apple (payload) : "+display(o.appleHex())+"\nConstructeurs : "+display(o.manufacturerHex())+"\n"+
            "Annonce BLE brute : "+display(o.rawHex())+"\nUUID services : "+display(o.serviceUuids())+"\n"+
            "Modèle déclaré durant le test : "+o.declaredModel()+"\nSituation : "+o.scenario());
    }
    private void resetCalibration(){
        calibrationGeneration++;collecting=false;points.clear();calibration=RangeModel.DEFAULT;calibrationScenario=null;
        if(calText!=null)calText.setText("Modèle générique : A = −59 dBm, n = 3. Calibre la cible réelle.");
    }
    private void chooseCalibration(){
        if(collecting){calText.setText("Mesure en cours, attends la fin.");return;}
        if(selected==null||engine.mode()!=BluetoothEngine.Mode.BLE){calText.setText("Sélectionne la cible puis lance le scan BLE.");return;}
        String[] options={"0,5 m","1 m","2 m","5 m"};
        double[] metres={0.5,1,2,5};
        new AlertDialog.Builder(this).setTitle("Place la cible à distance connue")
            .setItems(options,(dialog,i)->capturePoint(metres[i])).setNegativeButton("Annuler",null).show();
    }
    private void capturePoint(double metres){
        if(collecting)return;
        SessionStore.Track before=selected==null?null:store.find(selected);
        if(before==null||engine.mode()!=BluetoothEngine.Mode.BLE||!"BLE".equals(before.latest().transport())){calText.setText("Cible BLE requise.");return;}
        final String key=selected,session=before.latest().session();
        final long start=System.currentTimeMillis();
        final int generation=++calibrationGeneration;
        collecting=true;calText.setText("Mesure de 6 s à "+metres+" m : garde la position.");
        handler.postDelayed(()->{
            if(generation!=calibrationGeneration)return;
            collecting=false;
            SessionStore.Track current=store.find(key);
            if(!running||engine.mode()!=BluetoothEngine.Mode.BLE||!key.equals(selected)||current==null||!session.equals(current.latest().session())||System.currentTimeMillis()-current.latest().epochMs()>3000){calText.setText("Mesure interrompue, recommence.");return;}
            List<Integer> samples=current.recent(start);
            if(samples.size()<5){calText.setText("Moins de 5 mesures valides : recommence.");return;}
            calibrationScenario=current.latest().scenario()+"|"+current.latest().declaredModel();
            points.put(metres,new RangeModel.Point(metres,SignalStats.of(samples).median()));
            calibration=RangeModel.DEFAULT;
            String message=points.size()+"/4 points enregistrés";
            if(points.size()>=3)try{calibration=RangeModel.fit(points.values());message+=String.format(Locale.FRANCE," · A=%.1f dBm · n=%.2f · erreur %.1f dB",calibration.reference(),calibration.exponent(),calibration.residual());}
            catch(IllegalArgumentException ex){message+=" · "+ex.getMessage();}
            calText.setText(message);updateDetail();
        },6000);
    }
    private void stopTone(){
        if(tone!=null)try{tone.stopTone();}catch(RuntimeException ignored){}
    }
    private void releaseTone(){
        if(tone!=null){try{tone.release();}catch(RuntimeException ignored){}tone=null;}
    }
    private String playBip(int duration){
        try{
            android.media.AudioManager manager=getSystemService(android.media.AudioManager.class);
            if(manager!=null&&(manager.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)==0||manager.isStreamMute(android.media.AudioManager.STREAM_MUSIC)))
                return "Volume média à zéro ou coupé · augmente-le.";
            if(tone==null)tone=new android.media.ToneGenerator(android.media.AudioManager.STREAM_MUSIC,70);
            if(!tone.startTone(android.media.ToneGenerator.TONE_PROP_BEEP,duration)){
                releaseTone();return "Bip refusé par Android · réessaie le test.";
            }
            return "Bip envoyé au canal média";
        }catch(RuntimeException e){releaseTone();return "Audio indisponible : "+e.getClass().getSimpleName();}
    }
    private void testBip(){
        lastAudioResult=playBip(180);
        long now=SystemClock.elapsedRealtime();testFeedbackUntil=now+1200;pulseGate.mark(now);
        audioStatus.setText("Test : "+lastAudioResult+". Vérifie le volume et la sortie audio.");
        Toast.makeText(this,"Test : "+lastAudioResult,Toast.LENGTH_LONG).show();
    }
    private void feedback(OptionalInt level,String waiting){
        long elapsed=SystemClock.elapsedRealtime();
        if(elapsed<testFeedbackUntil)return; // don't overwrite the independent test or replace its tone
        if(!running||level.isEmpty()||(!audio.isChecked()&&!haptic.isChecked())){
            pulseGate.reset();
            if(audio.isChecked())audioStatus.setText("Bips activés · "+waiting);
            else audioStatus.setText("Bips désactivés · volume média");
            return;
        }
        if(pulseGate.due(elapsed,level.getAsInt())){
            if(audio.isChecked())lastAudioResult=playBip(120);
            if(haptic.isChecked())try{
                Vibrator vibrator=getSystemService(Vibrator.class);
                if(vibrator!=null&&vibrator.hasVibrator())vibrator.vibrate(VibrationEffect.createOneShot(50,VibrationEffect.DEFAULT_AMPLITUDE));
            }catch(RuntimeException ignored){}
        }
        audioStatus.setText(audio.isChecked()?(lastAudioResult.isEmpty()?"Bips activés · signal reçu":lastAudioResult):"Bips désactivés · volume média");
    }
    private void updateSearch(SessionStore.Track t){
        if(t==null){targetText.setText(pairedAddress==null?"Sélectionne une cible dans Mes appareils.":favorites.displayName(pairedAddress,bondedNames.get(pairedAddress),"")+" · en attente d'un signal");rangeText.setText("Aucune mesure actuelle");radar.level=-1;radar.invalidate();feedback(OptionalInt.empty(),"sélectionne une cible détectée");return;}
        Observation o=t.latest();
        String name=favorites.displayName(o.address(),bondedNames.get(DevicePriority.address(o.address())),o.name());
        targetText.setText(name+(expertMode.isChecked()?" · "+o.address()+"\n"+o.evidence():""));
        long now=System.currentTimeMillis();
        boolean current=live(o,now);
        if(!current||now-o.epochMs()>=5000||!Diagnostics.validRssi(o.rssi())){rangeText.setText(engine.mode()==BluetoothEngine.Mode.NONE?"Scan arrêté · aucune estimation actuelle":"Signal absent ou ancien · aucune estimation actuelle");radar.level=-1;radar.invalidate();feedback(OptionalInt.empty(),engine.mode()==BluetoothEngine.Mode.NONE?"lance le scan BLE":"en attente d'un signal récent de la cible");return;}
        var estimate=RangeModel.estimate(t.recent(now-6000),calibration);
        // Audio can guide the user on the first recent RSSI, without inventing a distance.
        feedback(ProximityFeedback.level(current,o,now,estimate),"en attente du signal");
        if(estimate.isEmpty()){rangeText.setText("Acquisition : au moins 3 mesures valides");radar.level=-1;radar.invalidate();return;}
        var e=estimate.get();
        radar.level=Diagnostics.strength((int)Math.round(e.filtered()));radar.db=(int)Math.round(e.filtered());radar.invalidate();
        rangeText.setText(expertMode.isChecked()?e.describe(calibration):String.format(Locale.FRANCE,"Distance indicative : %.1f m (%.1f–%.1f m)",e.metres(),e.low(),e.high()));
    }
    private final class Radar extends View {
        int level=-1,db=-100;
        final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
        Radar(){super(MainActivity.this);setContentDescription("Intensité relative du signal, pas une direction");}
        protected void onDraw(Canvas c){
            float x=getWidth()/2f,y=getHeight()/2f,r=Math.min(x,y)-dp(12);
            if(r<=0)return;
            paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(1));paint.setColor(0xff345169);
            for(int i=1;i<=4;i++)c.drawCircle(x,y,r*i/4,paint);
            if(level>=0){paint.setStyle(Paint.Style.FILL);paint.setColor(0x3339dec2);c.drawCircle(x,y,r*level/100f,paint);
                paint.setStyle(Paint.Style.STROKE);paint.setStrokeWidth(dp(6));paint.setColor(level>60?TEAL:level>35?YELLOW:RED);
                c.drawArc(x-r,y-r,x+r,y+r,-90,360*level/100f,false,paint);}
            paint.setStyle(Paint.Style.FILL);paint.setColor(level<0?MUTED:INK);paint.setTextAlign(Paint.Align.CENTER);paint.setTextSize(dp(27));c.drawText(level<0?"—":db+" dBm",x,y,paint);
            paint.setTextSize(dp(13));c.drawText(level<0?"Signal indisponible":level+" % · intensité",x,y+dp(24),paint);
        }
    }

    private String display(String value){return value.isEmpty()?"—":value;}
    private void export(){
        if(store.size()==0)return;
        if(engine.mode()!=BluetoothEngine.Mode.NONE)engine.stop("Scan arrêté pour exporter.");
        new AlertDialog.Builder(this).setTitle("Exporter les mesures ?").setMessage("Le CSV contient les adresses et données radio des appareils à proximité, y compris d'autres appareils. Partage-le uniquement avec une personne de confiance.")
            .setNegativeButton("Annuler",null).setPositiveButton("Exporter",(d,w)->{
                exportSnapshot=store.snapshot();
                Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("text/csv")
                    .putExtra(Intent.EXTRA_TITLE,"IV-ORAMA-Finder-"+System.currentTimeMillis()+".csv");
                try{startActivityForResult(intent,EXPORT);}catch(ActivityNotFoundException e){exportSnapshot=null;setStatus("Sélecteur de fichiers indisponible.");}
            }).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request!=EXPORT)return;
        List<Observation> snapshot=exportSnapshot;exportSnapshot=null;
        if(result!=RESULT_OK || data==null || data.getData()==null){setStatus("Export annulé.");return;}
        if(snapshot==null){setStatus("Session d'export perdue ; recommence.");return;}
        // Disk operation off main thread, immutable snapshot.
        new Thread(()->{
            String message;
            try(OutputStream stream=getContentResolver().openOutputStream(data.getData(),"wt")){
                if(stream==null)throw new IOException("Canal indisponible");
                try(Writer writer=new OutputStreamWriter(stream,StandardCharsets.UTF_8)){CsvExport.write(writer,snapshot);}
                message="CSV exporté · "+snapshot.size()+" mesures.";
            }catch(IOException|SecurityException e){message="Échec export : "+e.getClass().getSimpleName();}
            final String resultMessage=message;
            runOnUiThread(()->{if(!isDestroyed())setStatus(resultMessage);});
        },"finder-export").start();
    }
    @Override protected void onResume(){super.onResume();AssociatedHistoryReceiver.foreground=true;historyEnabled=AssociatedHistoryStore.enabled(this);reloadFavoriteHistory();refreshHistoryStatus();}
    @Override protected void onPause(){AssociatedHistoryReceiver.foreground=false;super.onPause();}
    @Override protected void onStart(){super.onStart();lastBondRefresh=-5000;running=true;dirty=true;handler.post(refresh);}
    @Override protected void onStop(){running=false;systemGeneration++;systemReading=false;if(collecting){calibrationGeneration++;collecting=false;calText.setText("Mesure interrompue hors écran.");}handler.removeCallbacks(refresh);if(engine.mode()!=BluetoothEngine.Mode.NONE)engine.stop("Scan arrêté : application hors écran.");releaseTone();pulseGate.reset();testFeedbackUntil=0;lastAudioResult="";super.onStop();}
    @Override protected void onDestroy(){systemGeneration++;systemWorker.shutdownNow();releaseTone();super.onDestroy();}
    @Override public void onConfigurationChanged(Configuration config){super.onConfigurationChanged(config);dirty=true;}
    private final class Sparkline extends View {
        private List<Integer> values=List.of();
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Sparkline(){super(MainActivity.this);setContentDescription("Graphique des mesures RSSI brutes");}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float left=dp(38),right=getWidth()-dp(5),top=dp(13),bottom=getHeight()-dp(10);
            if(right<=left||bottom<=top)return;
            p.setColor(0xff345169);p.setStrokeWidth(dp(1));
            for(int db:new int[]{-100,-80,-60,-40,-30}){float y=bottom-(bottom-top)*(db+100)/70f;p.setColor(0xff345169);c.drawLine(left,y,right,y,p);p.setTextSize(dp(10));p.setColor(MUTED);c.drawText(""+db,dp(2),y+dp(3),p);}
            if(values.isEmpty())return;
            p.setColor(TEAL);p.setStrokeWidth(dp(2));
            float px=left,py=0;
            for(int i=0;i<values.size();i++){
                float x=values.size()==1?(left+right)/2:left+(right-left)*i/(values.size()-1);
                float y=bottom-(bottom-top)*(Math.max(-100,Math.min(-30,values.get(i)))+100)/70f;
                if(i>0)c.drawLine(px,py,x,y,p);
                c.drawCircle(x,y,dp(2),p);px=x;py=y;
            }
        }
    }
}
