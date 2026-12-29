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
    public static void range(){
        var c=RangeModel.fit(List.of(new RangeModel.Point(.5,-53.0),new RangeModel.Point(1,-59),new RangeModel.Point(2,-65),new RangeModel.Point(5,-73)));
        yes(c.calibrated());yes(Math.abs(c.reference()+59)<.3);yes(Math.abs(c.exponent()-2)<.1);
        yes(Math.abs(RangeModel.distance(-59,c)-1)<.05);
        var e=RangeModel.estimate(List.of(-60,-61,-58,-59,-60),c).orElseThrow();
        yes(e.low()<e.metres()&&e.high()>e.metres());yes(e.deviation()>0);
        yes(RangeModel.estimate(List.of(-50,-60),c).isEmpty());
        yes(RangeModel.findMy("1219"+"AB".repeat(25)));yes(!RangeModel.findMy("1219AB"));yes(!RangeModel.findMy("1219"+"GG".repeat(25)));
        try{RangeModel.fit(List.of(new RangeModel.Point(.5,-80),new RangeModel.Point(1,-70),new RangeModel.Point(2,-60)));throw new AssertionError("calibration incohérente acceptée");}catch(IllegalArgumentException expected){}
        SessionStore store=new SessionStore(10,2);
        store.add(obs("BLE","AA","",-50,true));
        var old=store.find("BLE|AA");equal(List.of(-50),old.recent(0));equal(List.of(),old.recent(1));
        var fresh=new Observation(20000,"next","BLE","AA","",-70,true,"","","",null,"","","");
        store.add(fresh);equal(List.of(-70),store.find("BLE|AA").history());
    }
    public static void priority(){
        final long now=20000;
        String a="AA:BB:CC:DD:EE:01", b="AA:BB:CC:DD:EE:02", c="AA:BB:CC:DD:EE:03", f="AA:BB:CC:DD:EE:04";
        var known=java.util.Map.of(a,"AirPods personnels",b,"");
        var favorites=DevicePriority.decodeFavorites("aabbccddee04,garbage,000000000000,AA:BB:CC:DD:EE:04");
        equal(java.util.Set.of(f),favorites);
        equal(a,DevicePriority.address("aa-bb-cc-dd-ee-01"));
        equal("",DevicePriority.address("AA:BB:CC:DD:EE:XX"));equal("",DevicePriority.address("FFFFFFFFFFFF"));
        var old=new Observation(0,"s","BLE",a,"Annonce",-30,false,"","","",null,"","","");
        var fresh=new Observation(19500,"s","BLE",b,"Local",-95,false,"","","",null,"","","");
        var ordinary=new Observation(19999,"s","BLE",c,"AirPods personnels",-31,true,"","","",null,"","","");
        var star=new Observation(19000,"s","BLE",f,"",-85,false,"","","",null,"","","");
        var weak=new Observation(19990,"s","BLE","AA:BB:CC:DD:EE:05","",-90,true,"","","",null,"","","");
        var noRssi=new Observation(19990,"s","BLE","AA:BB:CC:DD:EE:06","",null,true,"","","",null,"","","");
        var tracks=new java.util.ArrayList<>(List.of(ordinary,star,old,noRssi,fresh,weak));
        tracks.sort(DevicePriority.order(known,favorites,now));
        equal(List.of(fresh,old,star,ordinary,weak,noRssi),tracks);
        equal("AirPods personnels",DevicePriority.displayName(old,known));equal("Local",DevicePriority.displayName(fresh,known));
        yes(!DevicePriority.paired(ordinary,known));yes(!DevicePriority.paired(star,known));
        yes(DevicePriority.visible(fresh,false,true,known,favorites));yes(DevicePriority.visible(star,false,true,known,favorites));
        yes(!DevicePriority.visible(weak,false,true,known,favorites));yes(DevicePriority.visible(weak,false,false,known,favorites));
        yes(DevicePriority.toggle(favorites,f));yes(!DevicePriority.favorite(star,favorites));
        yes(DevicePriority.toggle(favorites,f));equal(favorites,DevicePriority.decodeFavorites(DevicePriority.encodeFavorites(favorites)));
        yes(!DevicePriority.toggle(favorites,"wrong"));
        tracks.sort(DevicePriority.order(java.util.Map.of(),java.util.Set.of(),now));
        equal(ordinary,tracks.get(0));equal(old,tracks.get(tracks.size()-1));
        var store=new SessionStore(10,10); for(var o:tracks)store.add(o);
        equal(6,store.snapshot().size());equal(3,store.tracks(true).size());
        var capped=new java.util.LinkedHashSet<String>();
        for(int i=1;i<=200;i++)yes(DevicePriority.toggle(capped,String.format("AA000000%04X",i)));
        yes(!DevicePriority.toggle(capped,"AA000000FFFF"));yes(DevicePriority.toggle(capped,"AA0000000001"));
        equal(199,capped.size());
    }
    public static void favoriteNames(){
        String a="AA:BB:CC:DD:EE:01", b="AA:BB:CC:DD:EE:02";
        var prefs=new java.util.HashMap<String,String>();
        prefs.put(FavoriteBook.aliasKey(a),"Boîtier, écouteurs 🎧");
        var book=FavoriteBook.load("aabbccddee01,AA:BB:CC:DD:EE:02,INVALID",key->prefs.get(FavoriteBook.aliasKey(key)));
        equal(java.util.Set.of(a,b),book.addresses());
        equal("Boîtier, écouteurs 🎧",book.alias(a));equal("",book.alias(b));
        equal("Boîtier, écouteurs 🎧",book.displayName(a,"Nom Android","Nom radio"));
        equal("Nom Android",book.displayName(b,"Nom Android","Nom radio"));
        equal("Nom radio",book.displayName(b,"","Nom radio"));
        equal("Sans nom · EE:02",book.displayName(b,"",""));
        yes(book.put(a,"  Nouveau nom  "));equal("Nouveau nom",book.alias(a));
        yes(book.put(b,""));equal("",book.alias(b));
        for(String key:book.addresses())prefs.put(FavoriteBook.aliasKey(key),book.alias(key));
        var reloaded=FavoriteBook.load(book.legacy(),key->prefs.get(FavoriteBook.aliasKey(key)));
        equal("Nouveau nom",reloaded.alias(a));equal("",reloaded.alias(b));
        yes(reloaded.remove(a));yes(!reloaded.contains(a));yes(!reloaded.put("invalid","bad"));
        equal(48,FavoriteBook.sanitize("🎧".repeat(55)).codePointCount(0,FavoriteBook.sanitize("🎧".repeat(55)).length()));
        equal("A B C",FavoriteBook.sanitize("A\nB\tC"));
    }
    public static void directory(){
        String a="AA:BB:CC:DD:EE:01",b="AA:BB:CC:DD:EE:02",c="AA:BB:CC:DD:EE:03",d="AA:BB:CC:DD:EE:04",e="AA:BB:CC:DD:EE:05";
        var known=java.util.Map.of(a,"Associé",b,"Hors de portée");
        var book=FavoriteBook.load("",k->"");yes(book.put(a,"Mon associé"));yes(book.put(c,"Mon favori"));
        Observation old=new Observation(0,"old","Classic",a,"ancien",-30,false,"","","",null,"","","");
        Observation live=new Observation(19500,"now","BLE",a,"actuel",-70,false,"","","",null,"","","");
        Observation apple=new Observation(19999,"now","BLE",d,"Apple",-31,true,"","","",null,"","","");
        Observation other=new Observation(19999,"now","BLE",e,"Autre",-20,false,"","","",null,"","","");
        var observations=List.of(old,live,apple,other);
        var rows=DeviceDirectory.build(observations,java.util.function.Function.identity(),Observation::candidate,known,book,true,true,20000);
        equal(4,rows.size());equal(DeviceDirectory.Group.ASSOCIATED,rows.get(0).group());
        equal(live,rows.get(0).observation());yes(rows.get(0).favorite(book));equal("Mon associé",rows.get(0).name(known,book));
        equal(b,rows.get(1).address());yes(!rows.get(1).observed());equal(null,rows.get(1).track());equal(null,rows.get(1).observation());
        equal(DeviceDirectory.Group.FAVORITE,rows.get(2).group());equal(c,rows.get(2).address());yes(!rows.get(2).observed());
        equal(DeviceDirectory.Group.OTHER,rows.get(3).group());equal(apple,rows.get(3).observation());
        var expanded=DeviceDirectory.build(observations,java.util.function.Function.identity(),Observation::candidate,known,book,false,false,20000);
        equal(6,expanded.size());yes(expanded.stream().anyMatch(r->r.observation()==old&&!r.fresh(20000)));
        yes(expanded.stream().anyMatch(r->r.observation()==live&&r.fresh(20000)));
        var preferred=DeviceDirectory.build(observations,java.util.function.Function.identity(),Observation::candidate,known,book,false,true,20000,o->o==old);
        equal(old,preferred.get(0).observation()); // caller's current-series predicate wins over RSSI/age
        equal(4,observations.size()); // no synthetic measurements
        var empty=DeviceDirectory.build(List.<Observation>of(),java.util.function.Function.identity(),Observation::candidate,known,book,true,true,20000);
        equal(3,empty.size());yes(empty.stream().noneMatch(DeviceDirectory.Row::observed));
        var noAssociation=DeviceDirectory.build(observations,java.util.function.Function.identity(),Observation::candidate,java.util.Map.of(),book,true,true,20000);
        yes(noAssociation.stream().noneMatch(r->r.group()==DeviceDirectory.Group.ASSOCIATED));
    }
    private static Observation id(String name,boolean apple,String payload,String mfg,String raw,String uuid){
        return new Observation(0,"s","BLE","AA:BB:CC:DD:EE:01",name,-65,apple,payload,mfg,raw,null,uuid,"","");
    }
    public static void identity(){
        var tv=id("Samsung TV",false,"","0x0075:AB","04FF7500AB","");
        equal(IdentityEngine.Level.CONCORDANT,tv.identification().level());
        yes(tv.evidence().contains("non authentifié"));
        String find="1219"+"AB".repeat(25);
        var watch=id("Galaxy Watch6",true,find,"0x004C:"+find,"1EFF4C00"+find,"");
        equal(IdentityEngine.Level.DIVERGENT,watch.identification().level());
        yes(watch.identification().findMyShape());yes(watch.identification().details().contains("non authentifiée"));
        var unknown=id("",true,find,"0x004C:"+find,"1EFF4C00"+find,"");
        equal(IdentityEngine.Level.INDICES,unknown.identification().level());
        yes(unknown.identification().findMyShape());yes(unknown.legacyEvidence().contains("Find My"));
        yes(!id("",false,"","0x0075:"+find,"","").identification().findMyShape());
        equal(IdentityEngine.Level.UNKNOWN,id("",false,"","","","").identification().level());
        yes(id("",false,"","0xF123:AB","","").evidence().contains("non répertorié"));
        yes(id("NotAirPods",false,"","","","").identification().names().isEmpty());
        equal(IdentityEngine.Level.INDICES,id("AirPods",false,"","","","").identification().level());
        yes(id("",false,"","","","0000180d-0000-1000-8000-00805f9b34fb").identification().functions().contains("Fréquence cardiaque"));
        yes(id("",false,"","","","0000180d-1111-1000-8000-00805f9b34fb").identification().functions().isEmpty());
        equal(IdentityEngine.Level.DATA_CONFLICT,id("",false,"","0x0075:AB","04FF0600AB","").identification().level());
        equal(IdentityEngine.Level.DATA_CONFLICT,id("",false,"","0x0075:AB","04FF7500CD","").identification().level());
        equal(IdentityEngine.Level.INDICES,id("",false,"","0x0075:ABCD","04FF7500AB04FF7500CD","").identification().level());
        equal(IdentityEngine.Level.INDICES,id("",false,"","0x0075:ABAB","04FF7500AB04FF7500AB","").identification().level());
        yes(id("",false,"","0x0006:AB","04FF0600AB","").evidence().contains("Microsoft"));
        equal(IdentityEngine.Level.INDICES,id("",false,"","0x0075:AB","FFFF","").identification().level());
        equal(IdentityEngine.Level.DATA_CONFLICT,id("",false,"","0x0075:ZZ","","").identification().level());
        equal(IdentityEngine.Level.DIVERGENT,id("",false,"","0x0075:AB;0x0006:CD","","").identification().level());
        equal(tv.identification(),IdentityEngine.classify(tv));
    }
    public static void systemMetadata(){
        String a="AA:BB:CC:DD:EE:01",b="AA:BB:CC:DD:EE:02",c="AA:BB:CC:DD:EE:03";
        var devices=new SystemDevices(java.util.Map.of(a,"",b,"B"),java.util.Map.of(a,"Alias",c,"C"));
        equal(java.util.Map.of(a,"Alias",b,"B",c,"C"),devices.known());
        yes(devices.isBonded(a)&&devices.isConnected(a));yes(devices.isBonded(b)&&!devices.isConnected(b));
        yes(!devices.isBonded(c)&&devices.isConnected(c));yes(!devices.isBonded("AA:BB:CC:DD:EE:04"));
        var rows=DeviceDirectory.build(List.<Observation>of(),java.util.function.Function.identity(),Observation::candidate,devices.known(),FavoriteBook.load("",k->""),false,true,0);
        equal(3,rows.size());yes(rows.stream().noneMatch(DeviceDirectory.Row::observed));
    }
    public static void displayLimit(){
        String paired="AA:BB:CC:DD:EE:01",favorite="AA:BB:CC:DD:EE:02",remembered="AA:BB:CC:DD:EE:FE";
        var book=FavoriteBook.load("",k->"");yes(book.put(favorite,"Favori"));yes(book.put(remembered,"Non détecté"));
        var known=java.util.Map.of(paired,"Associé");
        var data=new java.util.ArrayList<Observation>();var store=new SessionStore(100,50);
        for(int i=1;i<=16;i++){
            String address=String.format("AA:BB:CC:DD:EE:%02X",i);
            data.add(new Observation(10000,"s","BLE",address,"Nom identique",-30-i,false,"","","",null,"","",""));
        }
        var sameAddress=new Observation(10001,"s","Classic",paired,"Autre transport",-20,false,"","","",null,"","","");
        data.add(sameAddress);data.forEach(store::add);
        var directory=DeviceDirectory.build(data,java.util.function.Function.identity(),Observation::candidate,known,book,false,false,10002);
        equal(16,DirectoryLimit.observedCount(directory));
        var limited=DirectoryLimit.apply(directory,10,r->false,true);
        equal(10,DirectoryLimit.observedCount(limited));equal(11,limited.size());
        equal(paired,limited.get(0).address());equal(favorite,limited.get(1).address());
        yes(limited.stream().anyMatch(r->r.address().equals(remembered)&&!r.observed()));
        var chosen=data.get(15);
        var keep=DirectoryLimit.apply(directory,10,r->r.observation()==chosen,true);
        equal(10,DirectoryLimit.observedCount(keep));yes(keep.stream().anyMatch(r->r.observation()==chosen));
        var exact=DirectoryLimit.apply(directory,10,r->r.observation()==data.get(0),true);
        yes(exact.stream().anyMatch(r->r.observation()==data.get(0)));yes(exact.stream().noneMatch(r->r.observation()==sameAddress));
        var expert=DirectoryLimit.apply(directory,10,r->false,false);
        equal(10,DirectoryLimit.observedCount(expert));equal(12,expert.size()); // two transports for one address
        equal(16,DirectoryLimit.observedCount(DirectoryLimit.apply(directory,0,r->false,true)));
        equal(5,DirectoryLimit.observedCount(DirectoryLimit.apply(directory,5,r->false,true)));
        equal(10,DirectoryLimit.normalize(-1));equal(17,store.size());equal(17,store.tracks(false).size());
        equal(data,store.snapshot());yes(store.find(SessionStore.key(chosen))!=null);
    }
    public static void proximityFeedback(){
        long now=20000;
        var weak=new Observation(now-10,"s","BLE","AA:BB:CC:DD:EE:01","",-90,false,"","","",null,"","","");
        var strong=new Observation(now-10,"s","BLE","AA:BB:CC:DD:EE:01","",-45,false,"","","",null,"","","");
        var none=java.util.Optional.<RangeModel.Estimate>empty();
        yes(RangeModel.estimate(List.of(-90),RangeModel.DEFAULT).isEmpty());
        equal(Diagnostics.strength(-90),ProximityFeedback.level(true,weak,now,none).orElseThrow());
        equal(Diagnostics.strength(-45),ProximityFeedback.level(true,strong,now,none).orElseThrow());
        yes(ProximityFeedback.level(false,strong,now,none).isEmpty());yes(ProximityFeedback.level(true,null,now,none).isEmpty());
        yes(ProximityFeedback.level(true,strong,now+4990,none).isEmpty());
        yes(ProximityFeedback.level(true,strong,now-11,none).isEmpty());
        var invalid=new Observation(now,"s","BLE","AA:BB:CC:DD:EE:01","",null,false,"","","",null,"","","");
        yes(ProximityFeedback.level(true,invalid,now,none).isEmpty());
        var e=RangeModel.estimate(List.of(-85,-90,-45),RangeModel.DEFAULT);
        equal(Diagnostics.strength((int)Math.round(e.orElseThrow().filtered())),ProximityFeedback.level(true,strong,now,e).orElseThrow());
        yes(ProximityFeedback.interval(90)<ProximityFeedback.interval(10));
        var gate=new ProximityFeedback.Gate();yes(gate.due(0,100));yes(!gate.due(399,100));yes(gate.due(400,100));
        gate.reset();yes(gate.due(401,0));yes(!gate.due(2200,0));yes(gate.due(2201,0));
        gate.mark(5000);yes(!gate.due(5001,100));yes(gate.due(10,100));
    }
    public static void associatedHistory(){
        var h=new AssociatedHistory();String a="AA:BB:CC:DD:EE:01",b="AA:BB:CC:DD:EE:02";
        long t=1_000_000;
        var fix=new AssociatedHistory.Fix(48.0,2.0,12f,t-10000);
        var connected=AssociatedHistory.Kind.CONNECTED;var disconnected=AssociatedHistory.Kind.DISCONNECTED;var seen=AssociatedHistory.Kind.SEEN;
        yes(!h.record(false,a,"Favori non associé",connected,t,fix));equal(0,h.entries().size());
        yes(!h.record(true,"invalid","Nom",connected,t,fix));
        yes(h.record(true,a,"AirPods",connected,t,fix));equal(t,h.get(a).connected());
        equal(0L,h.get(a).disconnected());equal(fix,h.get(a).located().fix());
        yes(!h.record(true,a,"AirPods",connected,t-1,null));
        yes(h.record(true,a,"",disconnected,t+1000,null));equal("AirPods",h.get(a).name());
        equal(t,h.get(a).located().eventMs());equal(t+1000,h.get(a).latest());
        yes(h.record(true,a,"AirPods",seen,t+2000,null));
        yes(!h.record(true,a,"AirPods",seen,t+2000+59999,null));
        yes(h.record(true,a,"AirPods",seen,t+62000,null));
        yes(h.record(true,b,"Montre",connected,t+1,new AssociatedHistory.Fix(47,1,100,t-120000)));
        equal(null,h.get(b).located()); // older than max age
        yes(h.record(true,b,"Montre",disconnected,t+5000,new AssociatedHistory.Fix(47,1,15,t+5001)));
        equal(null,h.get(b).located()); // future fix
        yes(h.record(true,b,"Montre",seen,t+7000,new AssociatedHistory.Fix(47,1,15,t+6999)));
        equal(seen,h.get(b).located().kind());
        equal(h.entries(),AssociatedHistory.decode(h.encode()).entries());equal(0,AssociatedHistory.decode("").entries().size());
        try{AssociatedHistory.decode("garbage");throw new AssertionError("Corruption accepted");}catch(IllegalArgumentException expected){}
        try{new AssociatedHistory.Fix(91,1,15,t);throw new AssertionError("Bad latitude");}catch(IllegalArgumentException expected){}
        try{new AssociatedHistory.Fix(0,0,Float.NaN,t);throw new AssertionError("Bad accuracy");}catch(IllegalArgumentException expected){}
        for(int i=1;i<=201;i++)yes(h.record(true,String.format("AB:12:34:56:%02X:%02X",i/256,i%256),"x",connected,t+100000+i,null));
        equal(AssociatedHistory.MAX_DEVICES,h.entries().size());equal(null,h.get(a));equal(h.entries(),AssociatedHistory.decode(h.encode()).entries());
        h.clear();equal(0,AssociatedHistory.decode(h.encode()).entries().size());
    }
    public static void favoriteHistory(){
        var h=new AssociatedHistory();String a="AA:BB:CC:DD:EE:01",b="AA:BB:CC:DD:EE:02";
        long t=1_000_000;
        var seen=AssociatedHistory.Kind.SEEN;var connected=AssociatedHistory.Kind.CONNECTED;var disconnected=AssociatedHistory.Kind.DISCONNECTED;
        var fix=new AssociatedHistory.Fix(48,2,12,t-100);
        yes(!h.record(false,false,a,"Favori sans accord",seen,t,fix));equal(0,h.entries().size());
        yes(!h.record(false,true,a,"Favori avec accord",connected,t,fix));
        yes(!h.record(false,true,a,"Favori avec accord",disconnected,t,fix));
        yes(!h.record(false,true,"invalid","Nom",seen,t,fix));
        yes(h.record(false,true,a,"AirPods",seen,t,fix));equal(0L,h.get(a).connected());equal(0L,h.get(a).disconnected());
        equal(t,h.get(a).seen());equal(fix,h.get(a).located().fix());
        yes(!h.record(false,true,a,"AirPods",seen,t+59999,null));
        yes(h.record(false,true,a,"AirPods",seen,t+60000,null));equal(t,h.get(a).located().eventMs());
        yes(!h.record(false,false,a,"Accord révoqué",seen,t+120000,null));
        yes(!h.record(false,false,b,"Même nom AirPods",seen,t+120000,null));equal(null,h.get(b));
        yes(h.record(true,false,b,"Watch",connected,t+1,fix));yes(h.record(true,false,b,"Watch",disconnected,t+2,null));
        equal(h.entries(),AssociatedHistory.decode(h.encode()).entries());
        for(var kind:AssociatedHistory.Kind.values()){
            yes(AssociatedHistory.eligible(true,false,kind));yes(!AssociatedHistory.eligible(false,false,kind));
            equal(kind==seen,AssociatedHistory.eligible(false,true,kind));
        }
    }
    public static void main(String[] args)throws Exception{
        models();System.out.println("PASS catalogue des 8 références");
        evidence();System.out.println("PASS indices et hexadécimal");
        signal();System.out.println("PASS RSSI, limites et seuils");
        limits();System.out.println("PASS mémoire bornée, filtre, transports");
        history();System.out.println("PASS historique borné et RSSI absent");
        csv();System.out.println("PASS export CSV, échappement, injection");
        stats();System.out.println("PASS statistiques descriptives RSSI");
        range();System.out.println("PASS estimation, calibration, signal récent et signature Find My");
        priority();System.out.println("PASS associations exactes, priorité, fraîcheur, favoris et mode dégradé");
        favoriteNames();System.out.println("PASS favoris nommés, migration V1.1.1 et relecture");
        directory();System.out.println("PASS répertoire groupé, hors portée, filtre, mode compact et absence de mesures fictives");
        identity();System.out.println("PASS identité générique, formats, conflits, UUID et cache");
        systemMetadata();System.out.println("PASS métadonnées système sans RSSI fictif");
        displayLimit();System.out.println("PASS limite distincte, sélection, favoris, expert et données intactes");
        proximityFeedback();System.out.println("PASS retour sonore dès 1 RSSI, fraîcheur et cadence monotone");
        associatedHistory();System.out.println("PASS historique associé, limites, cache position, ordre, persistance et effacement");
        favoriteHistory();System.out.println("PASS favoris autorisés à la détection seulement, révocation, adresse exacte, limitation et persistance");
        System.out.println("17 groupes de tests réussis.");
    }
}
