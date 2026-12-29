package fr.ivorama.finder.desktop;
import fr.ivorama.finder.core.*;
import java.util.*;
import java.io.*;
import java.nio.file.*;
public class ReplayChecks {
 public static void main(String[] args)throws Exception{
  List<Observation> rows;try(var r=Files.newBufferedReader(Path.of(args[0]))){rows=CsvImport.read(r);}
  var counts=new TreeMap<String,Integer>();var ids=new TreeMap<Integer,Integer>();int recognized=0,find=0,legacy=0;
  for(var o:rows){var result=o.identification();counts.merge(result.level().name(),1,Integer::sum);
   for(int id:result.companyIds())ids.merge(id,1,Integer::sum);
   if(result.companyIds().stream().anyMatch(SigCatalog.COMPANIES::containsKey))recognized++;
   if(result.findMyShape())find++;if(o.legacyEvidence().contains("Find My"))legacy++;
   if(!result.equals(IdentityEngine.classify(o)))throw new AssertionError("cache");
  }
  var w=new StringWriter();CsvExport.write(w,rows);var reread=CsvImport.read(new StringReader(w.toString()));
  if(!rows.equals(reread))throw new AssertionError("CSV roundtrip");
  var store=new SessionStore(100000,1000);rows.forEach(store::add);
  System.out.println("rows="+rows.size()+"; catalog="+SigCatalog.COMPANIES.size()+" companies / "+SigCatalog.SERVICES.size()+" services; levels="+counts+"; ids="+ids+"; recognized="+recognized+"; legacyFindMy="+legacy+"; newFindMy="+find+"; csvRoundtrip=exact; candidates="+rows.stream().filter(Observation::candidate).count()+"; tracks="+store.tracks(false).size());
 }
}
