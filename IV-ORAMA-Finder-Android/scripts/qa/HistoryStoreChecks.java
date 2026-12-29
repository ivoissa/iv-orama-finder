package fr.ivorama.finder;
import fr.ivorama.finder.core.AssociatedHistory;
import android.content.*;
import java.util.*;
public class HistoryStoreChecks {
 static class Prefs implements SharedPreferences {
   Map<String,Object> data=new HashMap<>();
   public boolean getBoolean(String k,boolean d){return (boolean)data.getOrDefault(k,d);}
   public int getInt(String k,int d){return (int)data.getOrDefault(k,d);}
   public long getLong(String k,long d){return (long)data.getOrDefault(k,d);}
   public String getString(String k,String d){return (String)data.getOrDefault(k,d);}
   public Editor edit(){return new Editor(){
     Map<String,Object> pending=new HashMap<>();
     public Editor putBoolean(String k,boolean v){pending.put(k,v);return this;}
     public Editor putInt(String k,int v){pending.put(k,v);return this;}
     public Editor putLong(String k,long v){pending.put(k,v);return this;}
     public Editor putString(String k,String v){pending.put(k,v);return this;}
     public Editor remove(String k){pending.put(k,null);return this;}
     public boolean commit(){pending.forEach((k,v)->{if(v==null)data.remove(k);else data.put(k,v);});return true;}
     public void apply(){commit();}
   };}
 }
 static class ContextDouble extends Context {
   Prefs prefs=new Prefs();int serviceCalls=0;
   public SharedPreferences getSharedPreferences(String n,int m){return prefs;}
   public int checkSelfPermission(String p){return -1;}
   public <T> T getSystemService(Class<T> c){serviceCalls++;return null;}
 }
 static void check(boolean b){if(!b)throw new AssertionError();}
 public static void main(String[] args){
   var c=new ContextDouble();String a="AA:BB:CC:DD:EE:01",b="AA:BB:CC:DD:EE:02";
   var seen=AssociatedHistory.Kind.SEEN;var acl=AssociatedHistory.Kind.CONNECTED;
   long t=1000000,gen=AssociatedHistoryStore.generation(c);
   check(!AssociatedHistoryStore.enabled(c));
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t,0,true,gen));
   check(AssociatedHistoryStore.setEnabled(c,true));gen=AssociatedHistoryStore.generation(c);
   check(AssociatedHistoryStore.favoriteHistory(c).isEmpty());
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t,0,true,gen));
   check(AssociatedHistoryStore.setFavoriteHistory(c,a,true));long enabledGen=AssociatedHistoryStore.generation(c);
   check(enabledGen!=gen);check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t,0,true,gen));
   check(!AssociatedHistoryStore.record(c,false,false,a,"Pods",seen,t,0,true,enabledGen));
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",acl,t,0,true,enabledGen));
   check(!AssociatedHistoryStore.record(c,false,true,b,"Pods",seen,t,0,true,enabledGen));
   check(AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t,0,true,enabledGen));
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t+59999,0,true,enabledGen));
   check(AssociatedHistoryStore.read(c).get(a).connected()==0);
   check(AssociatedHistoryStore.read(c).get(a).located()==null);
   check(c.serviceCalls==0);
   check(AssociatedHistoryStore.setFavoriteHistory(c,a,false));gen=AssociatedHistoryStore.generation(c);
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t+60000,0,true,enabledGen));
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t+60000,0,true,gen));
   check(AssociatedHistoryStore.read(c).get(a).seen()==t);
   check(AssociatedHistoryStore.record(c,true,b,"Watch",acl,t+60000,0,false,gen));
   check(AssociatedHistoryStore.setFavoriteHistory(c,a,true));gen=AssociatedHistoryStore.generation(c);
   check(AssociatedHistoryStore.clear(c));check(AssociatedHistoryStore.favoriteHistory(c).contains(a));
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t+120000,0,true,gen));
   check(AssociatedHistoryStore.read(c).entries().isEmpty());
   check(AssociatedHistoryStore.setEnabled(c,false));gen=AssociatedHistoryStore.generation(c);
   check(!AssociatedHistoryStore.record(c,false,true,a,"Pods",seen,t+120000,0,true,gen));
   System.out.println("PASS store integration: explicit consent, no ACL for favorites, no cross-address, generation invalidation, pause, clearing, throttling, no location without permission.");
 }
}
