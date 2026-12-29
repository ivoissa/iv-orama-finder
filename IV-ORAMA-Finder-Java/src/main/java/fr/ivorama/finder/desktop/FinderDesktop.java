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
    private final JCheckBox candidate=new JCheckBox("Indices Apple, associés et favoris",true);
    private final JButton favoriteButton=new JButton("☆ Favori");
    private Map<String,String> bondedNames=Map.of();
    private final Set<String> favorites=loadFavorites();
    private static Set<String> loadFavorites(){
        try{return DevicePriority.decodeFavorites(java.util.prefs.Preferences.userNodeForPackage(FinderDesktop.class).get("favorites-v1",""));}
        catch(RuntimeException e){return new LinkedHashSet<>();}
    }
    private void toggleFavorite(){
        int row=table.getSelectedRow();if(row<0)return;
        Observation o=tableModel.rows.get(table.convertRowIndexToModel(row)).latest;
        if(!DevicePriority.toggle(favorites,o.address())){status.setText("Adresse invalide ou limite de 200 favoris.");return;}
        try{var prefs=java.util.prefs.Preferences.userNodeForPackage(FinderDesktop.class);prefs.put("favorites-v1",DevicePriority.encodeFavorites(favorites));prefs.flush();}
        catch(Exception e){status.setText("Favori en mémoire seulement : stockage indisponible.");}
        refresh();
    }
    private final JComboBox<String> scenario=new JComboBox<>(new String[]{"Non précisée","Écouteurs hors boîtier","Boîtier ouvert","Boîtier fermé","Non connectés","Témoin absent"});
    private final JComboBox<String> model=new JComboBox<>(new String[]{"Inconnu","AirPods 3 (A2564/A2565)","AirPods 4 (A3050/A3053/A3054)","AirPods 4 ANC (A3055/A3056/A3057)"});
    private final JLabel status=new JLabel("Prêt · Importer une capture Android ou scanner sous Windows");
    private final JLabel counter=new JLabel("0 mesure");
    private final JLabel signal=new JLabel("— dBm");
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
    private final javax.swing.Timer timer;

    public FinderDesktop(){
        super("IV-ORAMA Finder · Java Desktop 1.1.1");
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);setMinimumSize(new Dimension(790,560));setSize(1150,770);setLocationByPlatform(true);
        JPanel base=new JPanel(new BorderLayout(12,12));base.setBackground(BG);base.setBorder(BorderFactory.createEmptyBorder(18,18,18,18));setContentPane(base);
        JPanel top=new JPanel();top.setOpaque(false);top.setLayout(new BoxLayout(top,BoxLayout.Y_AXIS));
        JPanel title=new JPanel(new BorderLayout());title.setOpaque(false);
        JLabel heading=new JLabel("IV-ORAMA Finder");heading.setForeground(TEXT);heading.setFont(heading.getFont().deriveFont(Font.BOLD,27f));title.add(heading,BorderLayout.WEST);
        JLabel version=new JLabel("JAVA DESKTOP · 1.1.1");version.setForeground(TEAL);title.add(version,BorderLayout.EAST);top.add(title);
        JPanel controls=new JPanel(new FlowLayout(FlowLayout.LEFT,7,5));controls.setOpaque(false);
        styleButton(scan,TEAL);styleButton(stop,YELLOW);styleButton(open,BLUE);styleButton(save,BLUE);styleButton(clear,new Color(255,146,153));styleButton(favoriteButton,YELLOW);
        for(JButton b:List.of(scan,stop,open,save,clear,favoriteButton))controls.add(b);
        top.add(controls);
        JPanel fields=new JPanel(new FlowLayout(FlowLayout.LEFT));fields.setOpaque(false);
        fields.add(label("Situation"));fields.add(scenario);fields.add(label("Modèle déclaré"));fields.add(model);top.add(fields);
        candidate.setOpaque(false);candidate.setForeground(TEXT);counter.setForeground(MUTED);
        JPanel filter=new JPanel(new BorderLayout());filter.setOpaque(false);filter.add(candidate,BorderLayout.WEST);filter.add(counter,BorderLayout.EAST);top.add(filter);
        base.add(top,BorderLayout.NORTH);
        table.setBackground(PANEL);table.setForeground(TEXT);table.setRowHeight(29);table.setSelectionBackground(new Color(35,80,90));table.setSelectionForeground(TEXT);
        table.setAutoCreateRowSorter(true);table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);table.setFillsViewportHeight(true);
        table.setDefaultRenderer(Object.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean sel,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,value,sel,focus,row,col);putClientProperty("html.disable",Boolean.TRUE);
                int modelRow=t.convertRowIndexToModel(row);
                Observation o=tableModel.rows.get(modelRow).latest;
                setForeground(sel?TEXT:col==7&&DevicePriority.paired(o,bondedNames)?TEAL:col==7&&DevicePriority.favorite(o,favorites)?YELLOW:col==4?TEAL:TEXT);setBackground(sel?new Color(35,80,90):row%2==0?PANEL:new Color(24,46,66));return this;
            }
        });
        JScrollPane list=new JScrollPane(table);list.setBorder(BorderFactory.createEmptyBorder());table.getTableHeader().setReorderingAllowed(false);
        int[] widths={70,55,120,145,65,110,150,115};for(int i=0;i<widths.length;i++)table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        JPanel right=new JPanel(new BorderLayout(6,6));right.setBackground(PANEL);right.setBorder(BorderFactory.createEmptyBorder(14,14,14,14));
        JPanel metric=new JPanel(new BorderLayout());metric.setOpaque(false);
        signal.setForeground(TEAL);signal.setFont(signal.getFont().deriveFont(Font.BOLD,32f));metric.add(signal,BorderLayout.NORTH);metric.add(graph,BorderLayout.CENTER);JPanel search=new JPanel();search.setOpaque(false);search.setLayout(new BoxLayout(search,BoxLayout.Y_AXIS));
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
        scan.addActionListener(e->start());stop.addActionListener(e->scanner.stop());open.addActionListener(e->importCsv());save.addActionListener(e->exportCsv());
        clear.addActionListener(e->{if(JOptionPane.showConfirmDialog(this,"Effacer les mesures en mémoire ?","Effacer",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION){capture.reset(List.of());resetCalibration();overflow.set(0);selected=null;refresh();}});
        candidate.addActionListener(e->refresh());favoriteButton.addActionListener(e->toggleFavorite());
        table.getSelectionModel().addListSelectionListener(e->{if(!e.getValueIsAdjusting()&&!refreshing){int i=table.getSelectedRow();selected=i<0?null:tableModel.rows.get(table.convertRowIndexToModel(i)).key();showDetail();}});
        timer=new javax.swing.Timer(300,e->{
            ArrayList<Observation> batch=new ArrayList<>();incoming.drainTo(batch,1000);
            if(!batch.isEmpty()){batch.forEach(capture::add);refresh();}
            else if(System.currentTimeMillis()-lastPriorityRefresh>=5000)refresh();else showDetail();
            buttons();
        });timer.start();favoriteButton.setEnabled(false);buttons();
        addWindowListener(new WindowAdapter(){public void windowClosed(WindowEvent e){timer.stop();scanner.stop();}});
    }
    private JLabel label(String s){JLabel l=new JLabel(s);l.setForeground(MUTED);return l;}
    private void styleButton(JButton b,Color c){b.setBackground(c);b.setForeground(BG);b.setFocusPainted(false);b.setOpaque(true);}
    private void buttons(){boolean idle=!scanner.active()&&incoming.isEmpty()&&!busy;scan.setEnabled(idle&&scanner.supported());stop.setEnabled(scanner.active());open.setEnabled(idle);save.setEnabled(idle&&capture.size()>0);clear.setEnabled(idle&&capture.size()>0);scenario.setEnabled(idle);model.setEnabled(idle);}
    private void start(){
        if(scanner.active()||busy)return;
        bondedNames=Map.of();table.getRowSorter().setSortKeys(List.of());refresh();
        scanner.start(o->{if(!incoming.offer(o))overflow.incrementAndGet();},s->SwingUtilities.invokeLater(()->status.setText(s)),pairs->SwingUtilities.invokeLater(()->{bondedNames=pairs;refresh();}),(String)scenario.getSelectedItem(),(String)model.getSelectedItem());buttons();
    }
    private void refresh(){
        refreshing=true;lastPriorityRefresh=System.currentTimeMillis();
        tableModel.rows=capture.priorityTracks(candidate.isSelected(),bondedNames,favorites,lastPriorityRefresh);tableModel.fireTableDataChanged();
        table.clearSelection();
        if(selected!=null)for(int i=0;i<tableModel.rows.size();i++)if(tableModel.rows.get(i).key().equals(selected)){int view=table.convertRowIndexToView(i);if(view>=0)table.setRowSelectionInterval(view,view);break;}
        refreshing=false;counter.setText(capture.size()+" mesures · "+tableModel.rows.size()+" séries · "+(capture.dropped()+overflow.get())+" écartées");
        showDetail();buttons();
    }
    private void showDetail(){
        Capture.Track t=null;
        if(selected!=null)for(Capture.Track a:tableModel.rows)if(a.key().equals(selected)){t=a;break;}
        if(t==null){favoriteButton.setEnabled(false);favoriteButton.setText("☆ Favori");range.setText("Distance : —");strength.setValue(0);signal.setText("— dBm");graph.setValues(List.of());details.setText("Sélectionne un appareil.");return;}
        Observation o=t.latest;
        favoriteButton.setEnabled(!DevicePriority.address(o.address()).isEmpty());favoriteButton.setText(DevicePriority.favorite(o,favorites)?"★ Retirer favori":"☆ Favori");
        String target=o.transport()+"|"+o.address()+"|"+o.scenario();
        if(calibrationTarget!=null&&!calibrationTarget.equals(target))resetCalibration();
        List<Integer> values=List.copyOf(t.history);
        boolean stale=System.currentTimeMillis()-o.epochMs()>=10000;
        signal.setText(o.rssi()==null?"— dBm":o.rssi()+" dBm"+(stale?" · ancien":""));signal.setForeground(stale?MUTED:TEAL);graph.setValues(values);
        var estimate=RangeModel.estimate(values,calibration);
        if(estimate.isPresent()){
            var e=estimate.get();
            range.setText(String.format(Locale.FRANCE,"%s%.1f m (%.1f–%.1f m)",stale?"Historique : ":"Estimation : ",e.metres(),e.low(),e.high()));
            strength.setValue(Diagnostics.strength((int)Math.round(e.filtered())));
        }else{range.setText("Distance : mesures insuffisantes");strength.setValue(0);}
        String content=(estimate.map(e->e.describe(calibration)+"\n\n").orElse(""))+"Nom : "+DevicePriority.displayName(o,bondedNames)+"\nAssociation : "+(DevicePriority.paired(o,bondedNames)?"adresse associée Windows": "non identifiée")+"\nAdresse : "+o.address()+"\nTransport : "+o.transport()+"\nUTC : "+o.time()+"\nSession : "+o.session()+"\n\n"+o.evidence()+"\n"+Diagnostics.proximity(o.rssi())+" (dernière mesure)\n"+SignalStats.of(values).describe()+"\n"+t.count+" observations dans cette série\n\nModèle déclaré : "+o.declaredModel()+"\nSituation : "+o.scenario()+"\nTx annoncé : "+(o.txPower()==null?"—":o.txPower()+" dBm")+"\n\nAPPLE PAYLOAD\n"+o.appleHex()+"\n\nCONSTRUCTEURS\n"+o.manufacturerHex()+"\n\nANNONCE BRUTE (si fournie)\n"+o.rawHex()+"\n\nUUID SERVICES\n"+o.serviceUuids();
        if(!details.getText().equals(content)){details.setText(content);details.setCaretPosition(0);}
    }
    private void resetCalibration(){
        points.clear();pointSeries.clear();calibration=RangeModel.DEFAULT;calibrationTarget=null;calibrationState.setText("Modèle générique (non calibré)");
    }
    private void calibrate(){
        if(selected==null)return;
        Capture.Track t=null;for(Capture.Track item:tableModel.rows)if(item.key().equals(selected)){t=item;break;}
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
            protected void done(){try{List<Observation> rows=get();capture.reset(rows);bondedNames=Map.of();table.getRowSorter().setSortKeys(List.of());resetCalibration();overflow.set(0);selected=null;refresh();status.setText("Importé : "+rows.size()+" mesures (remplace la capture précédente).");}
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
    private final class TrackTable extends AbstractTableModel{
        List<Capture.Track> rows=List.of();
        private final String[] columns={"Session","Radio","Adresse","Nom","RSSI dBm","Dernier UTC","Indice","Statut"};
        public int getRowCount(){return rows.size();}public int getColumnCount(){return columns.length;}public String getColumnName(int c){return columns[c];}
        public Class<?> getColumnClass(int c){return c==4?Integer.class:String.class;}
        public Object getValueAt(int r,int c){Observation o=rows.get(r).latest;return switch(c){case 0->o.session().substring(0,Math.min(8,o.session().length()));case 1->o.transport();case 2->o.address();case 3->DevicePriority.displayName(o,bondedNames);case 4->o.rssi();case 5->o.time();case 6->o.evidence();case 7->DevicePriority.paired(o,bondedNames)?(DevicePriority.favorite(o,favorites)?"Associé ★":"Associé"):DevicePriority.favorite(o,favorites)?"★ Favori":"Non identifié";default->"";};}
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
        if(args.length==2&&args[0].equals("--analyse")){
            try(Reader reader=Files.newBufferedReader(Path.of(args[1]),StandardCharsets.UTF_8)){
                List<Observation> data=CsvImport.read(reader);Capture c=new Capture();c.reset(data);
                System.out.println(data.size()+" mesures, "+c.tracks(false).size()+" séries distinctes par session/transport/adresse.");
                for(Capture.Track t:c.tracks(true))System.out.println(t.latest.session()+" | "+t.latest.transport()+" | "+t.latest.address()+" | "+t.latest.evidence()+" | "+SignalStats.of(List.copyOf(t.history)).describe());
            }return;
        }
        if(GraphicsEnvironment.isHeadless()){System.err.println("Interface graphique indisponible. Usage : java -jar finder-desktop.jar --analyse capture.csv");return;}
        SwingUtilities.invokeLater(()->new FinderDesktop().setVisible(true));
    }
}
