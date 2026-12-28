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
    private static final int PERMISSIONS=100, EXPORT=101;
    private final SessionStore store=new SessionStore(5000,200);
    private final Handler handler=new Handler(Looper.getMainLooper());
    private BluetoothEngine engine;
    private LinearLayout root, rows, details;
    private TextView status,counters,detailText,detailRssi;
    private ProgressBar detailBar;
    private Sparkline spark;
    private Spinner scenario,model;
    private Button ble,classic,stop,export;
    private Switch filter;
    private String selected;
    private BluetoothEngine.Mode pending=BluetoothEngine.Mode.NONE;
    private List<Observation> exportSnapshot;
    private boolean running;
    private boolean dirty=true;
    private final Runnable refresh=new Runnable(){public void run(){
        if(!running)return;
        if(dirty) render();
        else updateDetail();
        handler.postDelayed(this,750);
    }};

    @Override public void onCreate(Bundle saved) {
        super.onCreate(saved);
        engine=new BluetoothEngine(this,o->{store.add(o);dirty=true;},this::setStatus);
        build();
        setStatus(engine.available()?"Prêt · Choisis un mode de scan.":"Bluetooth non disponible sur ce téléphone.");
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
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setBackgroundColor(BG);
        root=vertical();root.setPadding(dp(16),dp(14),dp(16),dp(28));scroll.addView(root);setContentView(scroll);
        add(root,heading("IV-ORAMA Finder",28,INK),0);
        add(root,label("V1.0.1  ·  Diagnostic radio local",14,TEAL),4);
        LinearLayout control=panel();add(root,control,16);
        add(control,heading("Acquisition",19,INK),0);
        status=label("",15,YELLOW);add(control,status,8);
        add(control,label("Situation du test",13,MUTED),12);
        scenario=spinner(new String[]{"Non précisée","Écouteurs hors boîtier","Boîtier ouvert","Boîtier fermé","Non connectés au téléphone","Témoin : AirPods éloignés/absents"});add(control,scenario,0);
        add(control,label("Modèle déclaré (manuel, non détecté)",13,MUTED),4);
        model=spinner(new String[]{"Inconnu","AirPods 3 (A2564 / A2565)","AirPods 4 (A3050 / A3053 / A3054)","AirPods 4 ANC (A3055 / A3056 / A3057)"});add(control,model,0);
        ble=button("Scanner BLE",TEAL,()->requestScan(BluetoothEngine.Mode.BLE));
        classic=button("Scanner Classic",BLUE,()->requestScan(BluetoothEngine.Mode.CLASSIC));pair(control,ble,classic);
        stop=button("Arrêter",YELLOW,()->engine.stop("Scan arrêté."));Button bonded=button("Appareils associés",BLUE,this::showBonded);pair(control,stop,bonded);
        export=button("Exporter CSV",TEAL,this::export);Button clear=button("Effacer session",RED,this::confirmClear);pair(control,export,clear);
        counters=label("",13,MUTED);add(control,counters,6);
        add(control,label("Le scan s'arrête hors de l'écran. Les données restent en mémoire jusqu'à fermeture du processus ou effacement ; exporter ne les efface pas.",12,MUTED),8);

        details=panel();add(root,details,14);add(details,heading("Signal sélectionné",20,INK),0);
        detailRssi=heading("— dBm",34,TEAL);add(details,detailRssi,8);
        detailBar=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);detailBar.setMax(100);
        detailBar.setProgressTintList(android.content.res.ColorStateList.valueOf(TEAL));add(details,detailBar,6);
        spark=new Sparkline();details.addView(spark,new LinearLayout.LayoutParams(-1,dp(100)));
        add(details,label("RSSI brut · 60 dernières mesures valides · axe −100 à −30 dBm (borné)",12,MUTED),4);
        detailText=label("Sélectionne un appareil détecté.",13,INK);detailText.setTextIsSelectable(true);add(details,detailText,8);

        LinearLayout discovery=panel();add(root,discovery,14);
        add(discovery,heading("Appareils observés",20,INK),0);
        filter=new Switch(this);filter.setText("Indices Apple ou nom AirPods uniquement");filter.setTextColor(INK);filter.setChecked(true);
        filter.setOnCheckedChangeListener((b,c)->{dirty=true;render();});add(discovery,filter,8);
        add(discovery,label("Tri par dernier RSSI. Une adresse n'est pas une identité permanente.",12,MUTED),5);
        rows=vertical();add(discovery,rows,4);
        LinearLayout learn=panel();add(root,learn,14);add(learn,heading("Comprendre le diagnostic",18,INK),0);
        add(learn,label("RSSI : puissance reçue en dBm. −45 est plus fort que −85. La main, les murs et le boîtier perturbent la mesure. Aucun indicateur ne donne ici une distance ou une direction.",14,INK),8);
        add(learn,label("0x004C : identifiant constructeur annoncé d'Apple ; ni preuve d'AirPods, ni garantie de propriété. Les octets hexadécimaux sont les données reçues, pas une identification décodée.",14,INK),8);
        add(learn,label("BLE : annonces diffusées. Classic : appareils découvrables. Un appareil associé peut être absent ou hors de portée. Les adresses BLE peuvent changer.",14,INK),8);
        render();
    }

    private void setStatus(String message){status.setText(message);dirty=true;updateButtons();}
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
            else if(bluetoothPermissions())showBonded();
            else setStatus("Autorisation Bluetooth refusée.");
        }
    }
    private void start(BluetoothEngine.Mode mode){
        try {
            if(!engine.enabled()){setStatus("Active Bluetooth dans les réglages puis relance.");return;}
            engine.start(mode,scenario.getSelectedItem().toString(),model.getSelectedItem().toString());
        }catch(SecurityException e){setStatus("Autorisation Bluetooth manquante.");}
    }
    private void showBonded(){
        if(!bluetoothPermissions()){
            pending=BluetoothEngine.Mode.NONE;
            requestPermissions(new String[]{Manifest.permission.BLUETOOTH_SCAN,Manifest.permission.BLUETOOTH_CONNECT},PERMISSIONS);return;
        }
        try {
            if(!engine.enabled()){setStatus("Active Bluetooth pour lire les associations.");return;}
            List<String> list=engine.bonded();
            String message=list.isEmpty()?"Aucun appareil associé.":String.join("\n\n",list);
            new AlertDialog.Builder(this).setTitle("Associations Bluetooth").setMessage(message+"\n\nUne association n'est pas une détection radio actuelle.").setPositiveButton("Fermer",null).show();
        }catch(SecurityException e){setStatus("Autorisation Bluetooth manquante.");}
    }
    private void confirmClear(){
        new AlertDialog.Builder(this).setTitle("Effacer les observations ?").setMessage("Les mesures non exportées seront perdues.")
            .setNegativeButton("Annuler",null).setPositiveButton("Effacer",(d,w)->{
                if(engine.mode()!=BluetoothEngine.Mode.NONE)engine.stop("Scan arrêté.");
                store.clear();selected=null;dirty=true;render();
            }).show();
    }
    private void render(){
        dirty=false;updateButtons();
        List<SessionStore.Track> tracks=store.tracks(filter.isChecked());
        counters.setText(store.size()+" mesures conservées · "+tracks.size()+" appareils affichables · "+store.dropped()+" anciennes mesures écartées");
        rows.removeAllViews();
        if(tracks.isEmpty())add(rows,label("Aucune observation correspondant au filtre. Désactive-le pour voir tous les appareils.",14,MUTED),8);
        int limit=Math.min(40,tracks.size());
        for(int i=0;i<limit;i++){
            SessionStore.Track track=tracks.get(i);Observation o=track.latest();
            LinearLayout item=vertical();item.setPadding(dp(12),dp(10),dp(12),dp(10));
            String key=SessionStore.key(o);
            item.setBackground(shape(key.equals(selected)?0xff23505a:0xff1a3348,12));
            LinearLayout head=horizontal();TextView name=heading(o.name().isBlank()?"Sans nom":o.name(),16,INK);
            head.addView(name,new LinearLayout.LayoutParams(0,-2,1));
            head.addView(heading(o.rssi()==null?"—":o.rssi()+" dBm",16,o.rssi()!=null&&o.rssi()>=-65?TEAL:YELLOW));add(item,head,0);
            add(item,label(o.transport()+" · "+o.evidence(),12,BLUE),4);
            add(item,label(o.address()+" · "+o.time().substring(11,19)+" UTC",12,MUTED),4);
            item.setContentDescription("Sélectionner "+name.getText()+" "+o.address());item.setFocusable(true);
            item.setOnClickListener(v->{selected=key;dirty=true;render();});add(rows,item,7);
        }
        if(tracks.size()>limit)add(rows,label("40 premiers affichés ; le CSV peut contenir davantage de mesures.",12,MUTED),8);
        updateDetail();
    }
    private String age(Observation o){long seconds=Math.max(0,(System.currentTimeMillis()-o.epochMs())/1000);return "vu il y a "+seconds+" s"+(seconds>=10?" (ancien)":"");}
    private void updateDetail(){
        SessionStore.Track t=selected==null?null:store.find(selected);
        if(t==null){detailRssi.setText("— dBm");detailRssi.setTextColor(TEAL);detailText.setText("Sélectionne un appareil détecté.");detailBar.setProgress(0);spark.values=List.of();spark.invalidate();return;}
        Observation o=t.latest();
        boolean stale=System.currentTimeMillis()-o.epochMs()>=10000;
        detailRssi.setText(o.rssi()==null?"— dBm":o.rssi()+" dBm"+(stale?" · ancien":""));
        detailRssi.setTextColor(stale?MUTED:TEAL);
        detailBar.setProgress(stale?0:Diagnostics.strength(o.rssi()));
        spark.values=t.history();spark.invalidate();
        detailText.setText((o.name().isBlank()?"Sans nom":o.name())+"  ·  "+o.transport()+"\n"+o.address()+"\n"+
            o.evidence()+"\n"+Diagnostics.proximity(o.rssi())+" · "+age(o)+"\n"+t.count()+" observations pour cette adresse\n"+SignalStats.of(t.history()).describe()+"\n"+
            "Tx annoncé : "+(o.txPower()==null?"indisponible":o.txPower()+" dBm")+"\n"+
            "Apple (payload) : "+display(o.appleHex())+"\nConstructeurs : "+display(o.manufacturerHex())+"\n"+
            "Annonce BLE brute : "+display(o.rawHex())+"\nUUID services : "+display(o.serviceUuids())+"\n"+
            "Modèle déclaré durant le test : "+o.declaredModel()+"\nSituation : "+o.scenario());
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
    @Override protected void onStart(){super.onStart();running=true;dirty=true;handler.post(refresh);}
    @Override protected void onStop(){running=false;handler.removeCallbacks(refresh);if(engine.mode()!=BluetoothEngine.Mode.NONE)engine.stop("Scan arrêté : application hors écran.");super.onStop();}
    @Override public void onConfigurationChanged(Configuration config){super.onConfigurationChanged(config);dirty=true;}
    private final class Sparkline extends View {
        private List<Integer> values=List.of();
        private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        Sparkline(){super(MainActivity.this);setContentDescription("Graphique des mesures RSSI brutes");}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);float left=dp(5),right=getWidth()-dp(5),top=dp(10),bottom=getHeight()-dp(10);
            if(right<=left||bottom<=top)return;
            p.setColor(0xff345169);p.setStrokeWidth(dp(1));
            for(int i=0;i<4;i++){float y=top+(bottom-top)*i/3;c.drawLine(left,y,right,y,p);}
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
