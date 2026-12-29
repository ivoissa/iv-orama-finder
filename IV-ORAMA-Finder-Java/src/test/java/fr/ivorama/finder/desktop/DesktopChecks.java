package fr.ivorama.finder.desktop;
import fr.ivorama.finder.core.*;
import java.io.*;
import java.util.*;
public final class DesktopChecks{
    private static void yes(boolean v){if(!v)throw new AssertionError();}
    private static void eq(Object a,Object b){if(!Objects.equals(a,b))throw new AssertionError(a+" != "+b);}
    private static Observation obs(String session,String name,Integer rssi){return new Observation(0,session,"BLE","AA:BB:CC:DD:EE:FF",name,rssi,true,"FF","0x004C:FF","0201FF",null,"","test","Inconnu");}
    public static void main(String[] args)throws Exception{
        // Synthetic test values strictly in tests. No runtime demo.
        StringWriter w=new StringWriter();CsvExport.write(w,List.of(obs("A","AirPods, \"test\"\nligne",-60),obs("B","Normal",null)));
        List<Observation> back=CsvImport.read(new StringReader(w.toString()));
        eq(2,back.size());eq("AirPods, \"test\"\nligne",back.get(0).name());eq(-60,back.get(0).rssi());eq(null,back.get(1).rssi());
        eq(2,CsvImport.read(new StringReader("\uFEFF"+w)).size());
        for(String bad:List.of("bad",CsvExport.HEADER+"\r\n\"unfinished",CsvExport.HEADER+"\r\ninvalid")){
            try{CsvImport.read(new StringReader(bad));throw new AssertionError("invalid accepted");}catch(IOException expected){}
        }
        System.out.println("PASS import CSV, aller-retour, BOM, valeurs manquantes, rejets");
        Capture c=new Capture();c.reset(back);eq(2,c.tracks(false).size());eq(2,c.size());
        for(int i=0;i<65;i++)c.add(obs("A","",-70));eq(60,c.tracks(true).stream().filter(t->t.latest.session().equals("A")).findFirst().orElseThrow().history.size());
        System.out.println("PASS séparation des sessions et historique");
        var stats=SignalStats.of(Arrays.asList(-80,-70,-60,-50,null,127));eq(4,stats.count());eq(-65.0,stats.median());eq(-65.0,stats.mean());eq(-80,stats.min());eq(-50,stats.max());
        yes(Double.isNaN(SignalStats.of(List.of()).median()));System.out.println("PASS statistiques RSSI");
        var x=WindowsScanner.parse("OBS\t0\tAABBCCDDEEFF\t-65\tQWlyUG9kcw==\t1\tAB\t0x004C:AB\t","S","test","Inconnu");
        eq("AA:BB:CC:DD:EE:FF",x.address());eq("AirPods",x.name());eq(-65,x.rssi());eq(true,x.apple());eq("",x.rawHex());
        try{WindowsScanner.parse("OBS\t0\t000000000000\t-65\t\t0\t\t\t","S","test","Inconnu");throw new AssertionError();}catch(IllegalArgumentException expected){}
        eq(Map.entry("AA:BB:CC:DD:EE:FF","AirPods"),WindowsScanner.parsePair("PAIR\taabbccddeeff\tQWlyUG9kcw=="));
        eq(Map.entry("AA:BB:CC:DD:EE:FF",""),WindowsScanner.parsePair("PAIR\tAA-BB-CC-DD-EE-FF\t"));
        for(String invalid:List.of("PAIR\t000000000000\t", "PAIR\tUNKNOWN\t","PAIR\tAABBCCDDEEFF\t!", "OBS\tAABBCCDDEEFF\t")){
            try{WindowsScanner.parsePair(invalid);throw new AssertionError("invalid paired address accepted");}catch(IllegalArgumentException expected){}
        }
        Capture priority=new Capture();
        priority.add(new Observation(100,"A","BLE","AA:BB:CC:DD:EE:FF","", -90,false,"","","",null,"","",""));
        priority.add(new Observation(100,"B","BLE","AA:BB:CC:DD:EE:01","", -20,false,"","","",null,"","",""));
        var ordered=priority.priorityTracks(true,Map.of("AA:BB:CC:DD:EE:FF","AirPods"),Set.of(),100);
        eq(1,ordered.size());eq("A",ordered.get(0).latest.session());
        eq(2,priority.priorityTracks(true,Map.of("AA:BB:CC:DD:EE:FF","AirPods"),Set.of("AA:BB:CC:DD:EE:01"),100).size());
        System.out.println("PASS protocole associations Windows et filtrage capture");
        System.out.println("PASS protocole scanner Windows (données de test ; matériel non testé)");
    }
}
