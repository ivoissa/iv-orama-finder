package fr.ivorama.finder.desktop;
import fr.ivorama.finder.core.*;
import java.util.*;
import java.nio.file.*;
import java.security.*;
import java.nio.charset.StandardCharsets;
public class RadioFingerprint{
 public static void main(String[] args)throws Exception{
  var rows=CsvImport.read(Files.newBufferedReader(Path.of(args[0])));
  var capture=new Capture();capture.reset(rows);
  MessageDigest hash=MessageDigest.getInstance("SHA-256");
  for(var t:capture.tracks(false)){
   String s=t.latest.session()+"|"+t.latest.transport()+"|"+t.latest.address()+"|"+t.count+"|"+t.history+"|"+SignalStats.of(List.copyOf(t.history))+"|"+RangeModel.estimate(List.copyOf(t.history),RangeModel.DEFAULT);
   hash.update(s.getBytes(StandardCharsets.UTF_8));
  }
  System.out.println(HexFormat.of().formatHex(hash.digest()));
 }
}
