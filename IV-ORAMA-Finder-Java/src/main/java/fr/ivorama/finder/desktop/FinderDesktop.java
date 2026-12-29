package fr.ivorama.finder.desktop;

import fr.ivorama.finder.core.*;
import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

public final class FinderDesktop extends JFrame {
    private static final Color BG=new Color(11,23,37), PANEL=new Color(20,40,59), TEXT=new Color(234,243,250), MUTED=new Color(164,187,205), TEAL=new Color(57,222,194), BLUE=new Color(131,184,255), YELLOW=new Color(255,202,101);
    private final Capture capture=new Capture();
    private final WindowsScanner scanner=new WindowsScanner();
    private final ArrayBlockingQueue<Observation> incoming=new ArrayBlockingQueue<>(4096);
    private final AtomicInteger overflow=new AtomicInteger();
    private final JButton scan=new JButton("Scanner BLE Windows"),stop=new JButton("Arrêter"),open=new JButton("Importer CSV"),save=new JButton("Exporter CSV"),clear=new JButton("Effacer");
    private final JCheckBox candidate=new JCheckBox("Indices Apple pour les autres appareils",false), expertMode=new JCheckBox("Mode expert");
    private final JButton favoriteButton=new JButton("☆ Ajouter aux favoris");
    private Map<String,String> bondedNames=Map.of();
    private boolean associationsRead;
    private long scanStartedAt=Long.MAX_VALUE;
    private final FavoriteBook favorites=loadFavorites();
    private static FavoriteBook loadFavorites(){
        try{var prefs=java.util.prefs.Preferences.userNodeForPackage(FinderDesktop.class);
            return FavoriteBook.load(prefs.get("favorites-v1",""),a->prefs.get(FavoriteBook.aliasKey(a),""));}
        catch(RuntimeException e){return FavoriteBook.load("",a->"");}
    }
    private void saveFavorites(String address){
        try{
            var prefs=java.util.prefs.Preferences.userNodeForPackage(FinderDesktop.class);
            if(favorites.contains(address))prefs.put(FavoriteBook.aliasKey(address),favorites.alias(address));
            else prefs.remove(FavoriteBook.aliasKey(address));
            prefs.put("favorites-v1",favorites.legacy());prefs.flush();
        }catch(Exception e){status.setText("Favori en mémoire seulement : stockage indisponible.");}
        refresh();
    }
    private DeviceDirectory.Row<Capture.Track> chosenRow(){
        int row=table.getSelectedRow();
        return row<0?null:tableModel.rows.get(table.convertRowIndexToModel(row)).entry();
    }
    private void toggleFavorite(){
        var row=chosenRow();if(row==null||DevicePriority.address(row.address()).isEmpty())return;
        String address=row.address();boolean existing=favorites.contains(address);
        JTextField name=new JTextField(existing?favorites.alias(address):row.observed()?row.observation().name():bondedNames.getOrDefault(address,""),24);
        name.putClientProperty("html.disable",Boolean.TRUE);
        JPanel form=new JPanel(new BorderLayout(4,4));form.add(new JLabel("Nom personnalisé (facultatif, 48 caractères)"),BorderLayout.NORTH);form.add(name);
        Object[] options=existing?new Object[]{"Enregistrer","Retirer","Annuler"}:new Object[]{"Enregistrer","Annuler"};
        int answer=JOptionPane.showOptionDialog(this,form,existing?"Modifier le favori":"Ajouter aux favoris",
            JOptionPane.DEFAULT_OPTION,JOptionPane.PLAIN_MESSAGE,null,options,options[0]);
        if(answer==0){
            if(!favorites.put(address,name.getText())){status.setText("Adresse invalide ou limite de 200 favoris.");return;}
            saveFavorites(address);
        }else if(existing&&answer==1){favorites.remove(address);saveFavorites(address);}
    }
    private final JComboBox<String> scenario=new JComboBox<>(new String[]{"Non précisée","Écouteurs hors boîtier","Boîtier ouvert","Boîtier fermé","Non connectés","Témoin absent"});
    private final JComboBox<String> model=new JComboBox<>(new String[]{"Inconnu","AirPods 3 (A2564/A2565)","AirPods 4 (A3050/A3053/A3054)","AirPods 4 ANC (A3055/A3056/A3057)"});
    private final JLabel status=new JLabel("Prêt · Importer une capture Android ou scanner sous Windows");
    private final JLabel counter=new JLabel("0 mesure");
    private final JLabel signal=new JLabel("— dBm");
    private final JLabel targetName=new JLabel("Sélectionne un appareil");
    private final JTextArea details=new JTextArea();
    private final TrackTable tableModel=new TrackTable();
    private final JTable table=new JTable(tableModel);
    private final Graph graph=new Graph();
    private final JLabel range=new JLabel("Distance : —");
    private final JLabel calibrationState=new JLabel("Modèle générique (non calibré)");
    private final JProgressBar strength=new JProgressBar(0,100);
    private final TreeMap<Double,RangeModel.Point> points=new TreeMap<>();
    private RangeModel.Calibration calibration=RangeModel.DEFAULT;
    private String calibrationTarget;
    private final Map<Double,Capture.Key> pointSeries=new HashMap<>();
    private boolean busy, refreshing;
    private long lastPriorityRefresh;
    private Capture.Key selected;
    private String waitingAddress;
    private final JLabel associationInfo=new JLabel();
    private final JLabel displayCount=new JLabel();
    private int displayLimit=loadDisplayLimit();
    private static int loadDisplayLimit(){
        try{return DirectoryLimit.normalize(java.util.prefs.Preferences.userNodeForPackage(FinderDesktop.class).getInt("display-limit-v1",DirectoryLimit.DEFAULT));}
        catch(RuntimeException e){return DirectoryLimit.DEFAULT;}
    }
    private final javax.swing.Timer timer;

    public FinderDesktop(){
        super("IV-ORAMA Finder · Java Desktop 1.1.4");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);setMinimumSize(new Dimension(790,560));setSize(1150,770);setLocationByPlatform(true);
        JPanel base=new JPanel(new BorderLayout(12,12));base.setBackground(BG);base.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));setContentPane(base);
        JPanel top=new JPanel();top.setOpaque(false);top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        JPanel title=new JPanel(new BorderLayout());title.setOpaque(false);
        JLabel heading=new JLabel("IV-ORAMA Finder");heading.setForeground(TEXT);heading.setFont(heading.getFont().deriveFont(Font.BOLD,27f));title.add(heading,BorderLayout.WEST);
        JLabel version=new JLabel("JAVA DESKTOP · 1.1.4");version.setForeground(TEAL);title.add(version,BorderLayout.EAST);top.add(title);
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT,7,5));controls.setOpaque(false);
        styleButton(scan,TEAL);styleButton(stop,YELLOW);styleButton(open,BLUE);styleButton(save,BLUE);styleButton(clear,new Color(255,146,153));styleButton(favoriteButton,YELLOW);
        for(JButton b:List.of(scan,stop,open,favoriteButton))controls.add(b);
        expertMode.setOpaque(false);expertMode.setForeground(TEXT);controls.add(expertMode);top.add(controls);
        JPanel fields=new JPanel(new FlowLayout(FlowLayout.LEFT));fields.setOpaque(false);
        fields.add(label("Situation"));fields.add(scenario);fields.add(label("Modèle déclaré"));fields.add(model);fields.add(save);fields.add(clear);top.add(fields);
        candidate.setOpaque(false);candidate.setForeground(TEXT);counter.setForeground(MUTED);associationInfo.setForeground(MUTED);
        JPanel filter=new JPanel(new BorderLayout());filter.setOpaque(false);filter.add(candidate,BorderLayout.WEST);filter.add(associationInfo,BorderLayout.CENTER);filter.add(counter,BorderLayout.EAST);top.add(filter);
        JPanel limitBar=new JPanel(new FlowLayout(FlowLayout.LEFT,7,0));limitBar.setOpaque(false);
        limitBar.add(label("Appareils observés à afficher"));
        JComboBox<String> limitBox=new JComboBox<>(DirectoryLimit.OPTIONS.stream().map(DirectoryLimit::label).toArray(String[]::new));
        limitBox.setSelectedIndex(DirectoryLimit.OPTIONS.indexOf(displayLimit));limitBar.add(limitBox);
        displayCount.setForeground(MUTED);limitBar.add(displayCount);top.add(limitBar);
        limitBox.addActionListener(e->{displayLimit=DirectoryLimit.OPTIONS.get(limitBox.getSelectedIndex());
            try{java.util.prefs.Preferences.userNodeForPackage(FinderDesktop.class).putInt("display-limit-v1",displayLimit);}catch(RuntimeException ignored){}
            refresh();});
        base.add(top,BorderLayout.NORTH);
        table.setBackground(PANEL);table.setForeground(TEXT);table.setRowHeight(32);table.setSelectionBackground(new Color(35,80,90));table.setSelectionForeground(TEXT);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean sel,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,value,sel,focus,row,col);putClientProperty("html.disable",Boolean.TRUE);
                var item=tableModel.rows.get(t.convertRowIndexToModel(row));var entry=item.entry();
                if(entry==null){
                    setBackground(BG);setForeground(item.group()==DeviceDirectory.Group.ASSOCIATED?TEAL:item.group()==DeviceDirectory.Group.FAVORITE?YELLOW:TEXT);
                    setFont(t.getFont().deriveFont(Font.BOLD));
                }else{
                    setFont(t.getFont());setForeground(sel?TEXT:col==0&&entry.group()==DeviceDirectory.Group.ASSOCIATED?TEAL:col==0&&entry.favorite(favorites)?YELLOW:TEXT);
                    setBackground(sel?new Color(35,80,90):row%2==0?PANEL:new Color(24,46,66));
                }return this;
            }
        });
        JScrollPane list=new JScrollPane(table);list.setBorder(BorderFactory.createEmptyBorder());table.getTableHeader().setReorderingAllowed(false);
        configureColumns();
        JPanel right=new JPanel(new BorderLayout(6,6));right.setBackground(PANEL);right.setBorder(BorderFactory.createEmptyBorder(14,14,14,14));
        JPanel metric=new JPanel(new BorderLayout());metric.setOpaque(false);
        targetName.putClientProperty("html.disable",Boolean.TRUE);targetName.setForeground(TEXT);
        JPanel selectedSignal=new JPanel();selectedSignal.setOpaque(false);selectedSignal.setLayout(new BoxLayout(selectedSignal,BoxLayout.Y_AXIS));selectedSignal.add(targetName);
        signal.putClientProperty("html.disable",Boolean.TRUE);signal.setForeground(TEAL);signal.setFont(signal.getFont().deriveFont(Font.BOLD,25f));selectedSignal.add(signal);metric.add(selectedSignal,BorderLayout.NORTH);metric.add(graph,BorderLayout.CENTER);JPanel search=new JPanel();search.setOpaque(false);search.setLayout(new BoxLayout(search,BoxLayout.Y_AXIS));
        range.setForeground(TEXT);range.setFont(range.getFont().deriveFont(Font.BOLD,15f));search.add(range);
        strength.setStringPainted(true);strength.setForeground(TEAL);search.add(strength);
        calibrationState.setForeground(MUTED);search.add(calibrationState);
        JPanel actions=new JPanel(new FlowLayout(FlowLayout.LEFT,4,0));actions.setOpaque(false);
        JButton point=new JButton("Calibrer série"),reset=new JButton("Remise à zéro");
        styleButton(point,BLUE);styleButton(reset,YELLOW);actions.add(point);actions.add(reset);search.add(actions);
        point.addActionListener(e->calibrate());reset.addActionListener(e->{resetCalibration();showDetail();});
        metric.add(search,BorderLayout.SOUTH);right.add(metric,BorderLayout.NORTH);
        details.setBackground(PANEL);details.setForeground(TEXT);details.setFont(new Font(Font.MONOSPACED,Font.PLAIN,12));details.setLineWrap(true);details.setWrapStyleWord(true);details.setEditable(false);details.setText("Sélectionne une ligne pour voir ses mesures et les données radio.");
        JScrollPane detailScroll=new JScrollPane(details);detailScroll.setBorder(BorderFactory.createEmptyBorder());right.add(detailScroll,BorderLayout.CENTER);
        JSplitPane split=new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,list,right);split.setResizeWeight(.64);split.setBorder(null);base.add(split,BorderLayout.CENTER);
        status.setForeground(YELLOW);base.add(status,BorderLayout.SOUTH);
        Runnable mode=()->{
            boolean expert=expertMode.isSelected();
            fields.setVisible(expert);counter.setVisible(expert);graph.setVisible(expert);
            calibrationState.setVisible(expert);actions.setVisible(expert);detailScroll.setVisible(expert);
            refreshing=true;tableModel.fireTableStructureChanged();configureColumns();refreshing=false;refresh();
            base.revalidate();base.repaint();
        };
        fields.setVisible(false);counter.setVisible(false);graph.setVisible(false);calibrationState.setVisible(false);actions.setVisible(false);detailScroll.setVisible(false);
        expertMode.addActionListener(e->mode.run());
        scan.addActionListener(e->start());stop.addActionListener(e->scanner.stop());open.addActionListener(e->importCsv());save.addActionListener(e->exportCsv());
        clear.addActionListener(e->{if(JOptionPane.showConfirmDialog(this,"Effacer les mesures en mémoire ?","Effacer",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){capture.reset(List.of());resetCalibration();overflow.set(0);selected=null;waitingAddress=null;refresh();}});
        candidate.addActionListener(e->refresh());favoriteButton.addActionListener(e->toggleFavorite());
        table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&!refreshing){
            var row=chosenRow();
            selected=row!=null&&row.observed()?row.track().key():null;
            waitingAddress=row!=null&&!row.observed()?row.address():null;
            if(row==null){refreshing=true;table.clearSelection();refreshing=false;}
            showDetail();
        }});
        timer=new javax.swing.Timer(300,e->{
            ArrayList<Observation> batch=new ArrayList<>();incoming.drainTo(batch,1000);
            if(!batch.isEmpty()){batch.forEach(capture::add);refresh();}
            else if(System.currentTimeMillis()-lastPriorityRefresh>=5000)refresh();else showDetail();
            buttons();
        });timer.start();refresh();
        addWindowListener(new WindowAdapter(){public void windowClosed(WindowEvent e){timer.stop();scanner.stop();}});
    }
    private JLabel label(String s){JLabel l=new JLabel(s);l.setForeground(MUTED);return l;}
    private void styleButton(JButton b,Color c){b.setBackground(c);b.setForeground(BG);b.setFocusPainted(false);b.setOpaque(true);}
    private void buttons(){boolean idle=!scanner.active()&&incoming.isEmpty()&&!busy;scan.setEnabled(idle&&scanner.supported());stop.setEnabled(scanner.active());open.setEnabled(idle);save.setEnabled(idle&&capture.size()>0);clear.setEnabled(idle&&capture.size()>0);scenario.setEnabled(idle);model.setEnabled(idle);}
    private void configureColumns(){
        table.setAutoResizeMode(expertMode.isSelected()?JTable.AUTO_RESIZE_OFF:JTable.AUTO_RESIZE_ALL_COLUMNS);
        int[] widths=expertMode.isSelected()?new int[]{200,100,75,120,65,125,155,190}:new int[]{190,85,90,220};
        for(int i=0;i<widths.length;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
    }
    private boolean live(Observation o){
        long age=System.currentTimeMillis()-o.epochMs();
        return scanner.active()&&o.epochMs()>=scanStartedAt&&age>=0&&age<10000;
    }
    private void start(){
        if(scanner.active()||busy)return;
        bondedNames=Map.of();associationsRead=false;scanStartedAt=System.currentTimeMillis();refresh();
        scanner.start(o->{if(!incoming.offer(o))overflow.incrementAndGet();},s->SwingUtilities.invokeLater(()->status.setText(s)),pairs->SwingUtilities.invokeLater(()->{bondedNames=pairs;associationsRead=true;refresh();}),(String)scenario.getSelectedItem(),(String)model.getSelectedItem());buttons();
    }
    private void refresh(){
        refreshing=true;lastPriorityRefresh=System.currentTimeMillis();
        long now=lastPriorityRefresh, start=scanStartedAt;boolean scanning=scanner.active();
        java.util.function.Predicate<Observation> current=o->scanning&&o.epochMs()>=start&&now-o.epochMs()>=0&&now-o.epochMs()<10000;
        var directory=DeviceDirectory.build(capture.allTracks(),t->t.latest,t->t.candidate,bondedNames,favorites,candidate.isSelected(),!expertMode.isSelected(),lastPriorityRefresh,current);
        if(selected==null&&waitingAddress!=null){
            for(var entry:directory)if(entry.observed()&&entry.address().equals(waitingAddress)&&live(entry.observation())){
                selected=entry.track().key();waitingAddress=null;break;
            }
        }
        // Keep a selected series visible when the compact representative changes.
        if(selected!=null&&directory.stream().noneMatch(r->r.observed()&&r.track().key().equals(selected))){
            var expanded=DeviceDirectory.build(capture.allTracks(),t->t.latest,t->t.candidate,bondedNames,favorites,false,false,lastPriorityRefresh,current);
            var retained=expanded.stream().filter(r->r.observed()&&r.track().key().equals(selected)).findFirst();
            if(retained.isPresent()){var list=new ArrayList<>(directory);list.add(retained.get());directory=list;}
        }
        int totalObserved=DirectoryLimit.observedCount(directory);
        directory=DirectoryLimit.apply(directory,displayLimit,r->r.observed()&&Objects.equals(r.track().key(),selected),!expertMode.isSelected());
        displayCount.setText(DirectoryLimit.observedCount(directory)+"/"+totalObserved+" adresses affichées · mesures conservées");
        List<TableRow> next=new ArrayList<>();
        for(var group:DeviceDirectory.Group.values()){
            List<DeviceDirectory.Row<Capture.Track>> groupRows=new ArrayList<>();
            for(var row:directory)if(row.group()==group)groupRows.add(row);
            next.add(new TableRow(group,null,groupRows.size()));
            for(var row:groupRows)next.add(new TableRow(group,row,0));
        }
        tableModel.rows=List.copyOf(next);tableModel.fireTableDataChanged();
        table.clearSelection();
        for(int i=0;i<tableModel.rows.size();i++){
            var row=tableModel.rows.get(i).entry();
            if(row!=null&&(row.observed()?Objects.equals(selected,row.track().key()):Objects.equals(waitingAddress,row.address()))){table.setRowSelectionInterval(i,i);break;}
        }
        refreshing=false;counter.setText(capture.size()+" mesures · "+capture.trackCount()+" séries · "+(capture.dropped()+overflow.get())+" écartées");
        associationInfo.setText(scanner.supported()?(associationsRead?(bondedNames.isEmpty()?"  Aucune adresse Windows récupérée":"  "+bondedNames.size()+" adresses Windows reconnues"):"  Associations : lancer un scan"):"  Associations système non disponibles");
        showDetail();buttons();
    }
    private void showDetail(){
        var row=chosenRow();
        targetName.setText(row==null?"Sélectionne un appareil":row.name(bondedNames,favorites));
        boolean canFavorite=row!=null&&!DevicePriority.address(row.address()).isEmpty();
        favoriteButton.setEnabled(canFavorite);
        favoriteButton.setText(canFavorite&&row.favorite(favorites)?"✎ Modifier le favori":"☆ Ajouter aux favoris");
        Capture.Track t=row!=null&&row.observed()?row.track():null;
        if(t==null){
            range.setText(row==null?"Distance : —":"Aucun signal détecté");
            strength.setValue(0);signal.setText("— dBm");graph.setValues(List.of());
            details.setText(row==null?"Sélectionne un appareil.":row.name(bondedNames,favorites)+"\nAdresse : "+row.address()+"\nAucune mesure disponible.");
            return;
        }
        Observation o=t.latest;
        String target=o.transport()+"|"+o.address()+"|"+o.scenario();
        if(calibrationTarget!=null&&!calibrationTarget.equals(target))resetCalibration();
        List<Integer> values=List.copyOf(t.history);boolean current=live(o);
        signal.setText(o.rssi()==null?"— dBm":o.rssi()+" dBm"+(current?"": " · historique"));
        signal.setForeground(current?TEAL:MUTED);graph.setValues(values);
        var estimate=RangeModel.estimate(values,calibration);
        if(estimate.isPresent()){
            var e=estimate.get();
            range.setText(String.format(Locale.FRANCE,"%s%.1f m (%.1f–%.1f m)",current?"Estimation : ":"Historique : ",e.metres(),e.low(),e.high()));
            strength.setValue(current||expertMode.isSelected()?Diagnostics.strength((int)Math.round(e.filtered())):0);
        }else{range.setText("Distance : mesures insuffisantes");strength.setValue(0);}
        if(!expertMode.isSelected())return;
        String content=(estimate.map(e->e.describe(calibration)+"\n\n").orElse(""))+"Nom : "+row.name(bondedNames,favorites)+"\nNom annoncé : "+o.name()+"\nAssociation : "+(DevicePriority.paired(o,bondedNames)?"adresse associée Windows":"non identifiée")+"\nAdresse : "+o.address()+"\nTransport : "+o.transport()+"\nUTC : "+o.time()+"\nSession : "+o.session()+"\n\n"+o.identification().details()+"\n"+Diagnostics.proximity(o.rssi())+" (dernière mesure)\n"+SignalStats.of(values).describe()+"\n"+t.count+" observations dans cette série\n\nModèle déclaré : "+o.declaredModel()+"\nSituation : "+o.scenario()+"\nTx annoncé : "+(o.txPower()==null?"—":o.txPower()+" dBm")+"\n\nAPPLE PAYLOAD\n"+o.appleHex()+"\n\nCONSTRUCTEURS\n"+o.manufacturerHex()+"\n\nANNONCE BRUTE (si fournie)\n"+o.rawHex()+"\n\nUUID SERVICES\n"+o.serviceUuids();
        if(!details.getText().equals(content)){details.setText(content);details.setCaretPosition(0);}
    }
    private void resetCalibration(){
        points.clear();pointSeries.clear();calibration=RangeModel.DEFAULT;calibrationTarget=null;calibrationState.setText("Modèle générique (non calibré)");
    }
    private void calibrate(){
        if(selected==null)return;
        var row=chosenRow();Capture.Track t=row!=null&&row.observed()?row.track():null;
        if(t==null||t.history.size()<5){JOptionPane.showMessageDialog(this,"Choisis une série avec 5 mesures valides au minimum.");return;}
        String answer=JOptionPane.showInputDialog(this,"Distance connue en mètres pour cette série fixe (0,5 / 1 / 2 / 5).\nUtilise une série distincte du même appareil pour chaque distance.");
        if(answer==null)return;
        try{
            double metres=Double.parseDouble(answer.replace(',','.'));
            if(!List.of(0.5,1.0,2.0,5.0).contains(metres))throw new IllegalArgumentException("Distance : 0,5 / 1 / 2 / 5 m.");
            String target=t.latest.transport()+"|"+t.latest.address()+"|"+t.latest.scenario();
            if(calibrationTarget!=null&&!calibrationTarget.equals(target))resetCalibration();
            for(var entry:pointSeries.entrySet())if(!entry.getKey().equals(metres)&&entry.getValue().equals(t.key()))throw new IllegalArgumentException("Cette série est déjà utilisée pour une autre distance.");
            pointSeries.put(metres,t.key());calibrationTarget=target;points.put(metres,new RangeModel.Point(metres,SignalStats.of(List.copyOf(t.history)).median()));
            calibration=RangeModel.DEFAULT;
            String message=points.size()+"/4 points";
            if(points.size()>=3)try{calibration=RangeModel.fit(points.values());message+=String.format(Locale.FRANCE," · A=%.1f · n=%.2f",calibration.reference(),calibration.exponent());}
            catch(IllegalArgumentException ex){message+=" · "+ex.getMessage();}
            calibrationState.setText(message);showDetail();
        }catch(IllegalArgumentException ex){JOptionPane.showMessageDialog(this,"Point invalide : "+ex.getMessage());}
    }
    private void importCsv(){
        JFileChooser chooser=new JFileChooser();chooser.setFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Finder","csv"));
        if(chooser.showOpenDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path file=chooser.getSelectedFile().toPath();busy=true;buttons();status.setText("Lecture du CSV…");
        new SwingWorker<List<Observation>,Void>(){
            protected List<Observation> doInBackground()throws Exception{
                if(Files.size(file)>64L*1024*1024)throw new IOException("CSV supérieur à 64 Mio");
                try(Reader reader=Files.newBufferedReader(file,StandardCharsets.UTF_8)){return CsvImport.read(reader);}
            }
            protected void done(){try{List<Observation> rows=get();capture.reset(rows);bondedNames=Map.of();associationsRead=false;resetCalibration();overflow.set(0);selected=null;waitingAddress=null;refresh();status.setText("Importé : "+rows.size()+" mesures (remplace la capture précédente).");}
                catch(Exception e){status.setText("Import refusé : "+(e.getCause()==null?e.getMessage():e.getCause().getMessage()));}
                finally{busy=false;buttons();}}
        }.execute();
    }
    private void exportCsv(){
        JFileChooser chooser=new JFileChooser();chooser.setSelectedFile(new File("IV-ORAMA-Finder.csv"));
        if(chooser.showSaveDialog(this)!=JFileChooser.APPROVE_OPTION)return;
        Path path=chooser.getSelectedFile().toPath();
        if(Files.exists(path)&&JOptionPane.showConfirmDialog(this,"Remplacer ce fichier ?","Confirmation",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        List<Observation> snapshot=capture.snapshot();busy=true;buttons();
        new SwingWorker<Void,Void>(){
            protected Void doInBackground()throws IOException{try(Writer w=Files.newBufferedWriter(path,StandardCharsets.UTF_8)){CsvExport.write(w,snapshot);}return null;}
            protected void done(){try{get();status.setText("CSV exporté : "+snapshot.size()+" mesures. Les adresses radio sont privées.");}catch(Exception e){status.setText("Export échoué : "+e.getMessage());}finally{busy=false;buttons();}}
        }.execute();
    }
    private record TableRow(DeviceDirectory.Group group,DeviceDirectory.Row<Capture.Track> entry,int count){}
    private final class TrackTable extends AbstractTableModel{
        List<TableRow> rows=List.of();
        private final String[] simple={"Appareil","Signal","État","Indices"};
        private final String[] expert={"Appareil","Signal","État","Adresse","Radio","Session","Dernier UTC","Indice"};
        public int getRowCount(){return rows.size();}
        public int getColumnCount(){return expertMode.isSelected()?expert.length:simple.length;}
        public String getColumnName(int c){return (expertMode.isSelected()?expert:simple)[c];}
        public Object getValueAt(int r,int c){
            TableRow item=rows.get(r);var row=item.entry();
            if(row==null)return c==0?item.group().label()+" ("+item.count()+")":"";
            Observation o=row.observation();boolean current=o!=null&&live(o);
            return switch(c){
                case 0->(row.favorite(favorites)?"★ ":"")+row.name(bondedNames,favorites);
                case 1->o==null||(!current&&!expertMode.isSelected())||o.rssi()==null?"—":o.rssi()+" dBm";
                case 2->current?"Détecté":o==null?"Non détecté":"Historique";
                case 3->expertMode.isSelected()?row.address():o==null?"":o.evidence();case 4->o==null?"":o.transport();
                case 5->o==null?"":o.session().substring(0,Math.min(8,o.session().length()));
                case 6->o==null?"":o.time();case 7->o==null?"":o.evidence();default->"";
            };
        }
    }
    private static final class Graph extends JPanel{
        private List<Integer> values=List.of();
        Graph(){setPreferredSize(new Dimension(330,145));setBackground(PANEL);setToolTipText("60 derniers RSSI valides ; axe fixe de -100 à -30 dBm, valeurs hors axe bornées");}
        void setValues(List<Integer> next){if(!values.equals(next)){values=next;repaint();}}
        protected void paintComponent(Graphics g){
            super.paintComponent(g);Graphics2D p=(Graphics2D)g.create();try{
                p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                int l=42,r=getWidth()-12,t=12,b=getHeight()-25;if(r<=l||b<=t)return;
                for(int db:new int[]{-100,-80,-60,-40,-30}){int y=b-(db+100)*(b-t)/70;p.setColor(new Color(52,81,105));p.drawLine(l,y,r,y);p.setColor(MUTED);p.drawString(""+db,4,y+4);}
                p.setColor(MUTED);p.drawString("Échantillons radio (ordre reçu)",l,getHeight()-5);
                p.setColor(TEAL);p.setStroke(new BasicStroke(2));int px=0,py=0;
                for(int i=0;i<values.size();i++){int x=values.size()==1?(l+r)/2:l+i*(r-l)/(values.size()-1),y=b-(Math.max(-100,Math.min(-30,values.get(i)))+100)*(b-t)/70;if(i>0)p.drawLine(px,py,x,y);p.fillOval(x-2,y-2,4,4);px=x;py=y;}
            }finally{p.dispose();}
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length==2&&(args[0].equals("--analyse")||args[0].equals("--audit"))){
            try(Reader reader=Files.newBufferedReader(Path.of(args[1]),StandardCharsets.UTF_8)){
                List<Observation> data=CsvImport.read(reader);Capture c=new Capture();c.reset(data);
                System.out.println(data.size()+" mesures, "+c.tracks(false).size()+" séries distinctes par session/transport/adresse.");
                for(Capture.Track t:c.tracks(args[0].equals("--analyse")))System.out.println(t.latest.session()+" | "+t.latest.transport()+" | "+t.latest.address()+" | "+t.latest.evidence()+" | "+SignalStats.of(List.copyOf(t.history)).describe());
            }return;
        }
        if(GraphicsEnvironment.isHeadless()){System.err.println("Interface graphique indisponible. Usage : java -jar finder-desktop.jar --analyse capture.csv");return;}
        SwingUtilities.invokeLater(()->new FinderDesktop().setVisible(true));
    }
}
