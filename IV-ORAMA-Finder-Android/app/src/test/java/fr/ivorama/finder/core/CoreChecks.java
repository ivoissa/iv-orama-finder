package fr.ivorama.finder.core;

import java.io.StringWriter;
import java.util.List;
import java.util.Objects;

/** Tests sans dépendance Android ni JUnit; exécutables aussi hors Gradle. */
public final class CoreChecks {
    private static void equal(Object expected,Object actual){
        if(!Objects.equals(expected,actual))throw new AssertionError("Attendu :"+expected+" ; réel :"+actual);
    }
    private static void yes(boolean value){equal(true,value);}
    private static Observation obs(String transport,String address,String name,Integer rssi,boolean apple){
        return new Observation(0,"test-session",transport,address,name,rssi,apple,"ABCD","0x004C:ABCD","01FF",null,"","test","Inconnu");
    }
    public static void models(){
        equal(8,Diagnostics.MODELS.size());
        for(String s:List.of("A2564","A2565"))equal("AirPods 3",Diagnostics.modelForReference(s));
        for(String s:List.of("A3050","A3053","A3054"))equal("AirPods 4",Diagnostics.modelForReference(s));
        for(String s:List.of("A3055","A3056","A3057"))equal("AirPods 4 ANC",Diagnostics.modelForReference(s));
        equal("Inconnu",Diagnostics.modelForReference(null));
        equal("Inconnu",Diagnostics.modelForReference("A9999"));
        equal("AirPods 4",Diagnostics.modelForReference(" a3053 "));
    }
    public static void evidence(){
        equal("00FF8041",Diagnostics.hex(new byte[]{0,-1,-128,65}));
        equal("",Diagnostics.hex(null));
        yes(Diagnostics.evidence(true,"iPhone").contains("type inconnu"));
        yes(Diagnostics.evidence(false,"AIRPODS d'Issa").contains("non vérifié"));
        yes(Diagnostics.evidence(true,"AirPods").contains("indices"));
        equal("Appareil non identifié",Diagnostics.evidence(false,null));
    }
    public static void signal(){
        yes(Diagnostics.validRssi(-127));yes(!Diagnostics.validRssi(127));yes(!Diagnostics.validRssi(null));
        equal(0,Diagnostics.strength(-120));equal(100,Diagnostics.strength(-30));
        yes(Diagnostics.strength(-45)>Diagnostics.strength(-80));
        equal("Signal très fort",Diagnostics.proximity(-50));
        equal("Signal fort",Diagnostics.proximity(-65));
        equal("Signal faible",Diagnostics.proximity(-80));
        equal("Signal très faible",Diagnostics.proximity(-81));
    }
    public static void limits(){
        SessionStore store=new SessionStore(2,2);
        store.add(obs("BLE","AA","AirPods",-80,true));
        store.add(obs("Classic","AA","",null,false));
        equal(2,store.tracks(false).size());
        store.add(obs("BLE","BB","iPhone",-45,true));
        equal(2,store.size());equal(1L,store.dropped());
        equal(2,store.tracks(false).size());equal(1,store.tracks(true).size());
        equal("BB",store.tracks(false).get(0).latest().address());
        equal(null,store.find("BLE|AA"));
        List<Observation> old=store.snapshot();store.clear();
        equal(0,store.size());equal(2,old.size());equal(0L,store.dropped());
    }
    public static void history(){
        SessionStore store=new SessionStore(100,10);
        for(int i=0;i<80;i++)store.add(obs("BLE","AA","AirPods",-80+i/2,true));
        store.add(obs("BLE","AA","AirPods",null,true));
        SessionStore.Track t=store.find("BLE|AA");
        equal(81L,t.count());equal(60,t.history().size());equal(-70,t.history().get(0));
        equal(null,t.latest().rssi());
    }
    public static void csv()throws Exception{
        StringWriter w=new StringWriter();
        CsvExport.write(w,List.of(obs("BLE","AA","=SUM(1,2) \"A\"", -61,true),obs("Classic","BB","x",null,false)));
        String result=w.toString();
        yes(result.startsWith(CsvExport.HEADER+"\r\n"));
        yes(result.contains("\"1970-01-01T00:00:00Z\""));
        yes(result.contains("\"'=SUM(1,2) \"\"A\"\"\""));
        yes(result.contains(",-61,0x004C,"));
        yes(result.contains("\"x\",,,"));
        equal("\"a,b\"",CsvExport.safe("a,b"));
        equal("\"'+x\"",CsvExport.safe("+x"));
        equal("\"\"",CsvExport.safe(null));
    }
    public static void stats(){
        var s=SignalStats.of(java.util.Arrays.asList(-80,-70,-60,-50,null,127));
        equal(4,s.count()); equal(-65.0,s.mean()); equal(-65.0,s.median());
        equal(-80,s.min()); equal(-50,s.max());
        yes(Double.isNaN(SignalStats.of(List.of()).median()));
    }
    public static void main(String[] args)throws Exception{
        models();System.out.println("PASS catalogue des 8 références");
        evidence();System.out.println("PASS indices et hexadécimal");
        signal();System.out.println("PASS RSSI, limites et seuils");
        limits();System.out.println("PASS mémoire bornée, filtre, transports");
        history();System.out.println("PASS historique borné et RSSI absent");
        csv();System.out.println("PASS export CSV, échappement, injection");
        stats();System.out.println("PASS statistiques descriptives RSSI");
        System.out.println("7 groupes de tests réussis.");
    }
}
