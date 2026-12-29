package fr.ivorama.finder.core;

import java.util.*;
import java.util.regex.Pattern;

/** Déduction explicable, jamais d'attribution matérielle par une seule trame. */
public final class IdentityEngine {
    private IdentityEngine(){}
    public enum Level { UNKNOWN, INDICES, CONCORDANT, DIVERGENT, DATA_CONFLICT }
    public record Result(Level level,List<Integer> companyIds,List<String> names,List<String> serviceNames,
                         List<String> functions,boolean findMyShape,List<String> reasons,String summary){
        public Result{companyIds=List.copyOf(companyIds);names=List.copyOf(names);serviceNames=List.copyOf(serviceNames);functions=List.copyOf(functions);reasons=List.copyOf(reasons);}
        public String details(){return summary+"\n"+String.join("\n",reasons)+(serviceNames.isEmpty()?"":"\nServices : "+String.join(", ",serviceNames))+(functions.isEmpty()?"":"\nFonctions possibles : "+String.join(", ",functions))+"\nIdentité matérielle non authentifiée.";}
    }
    private record Brand(int id,String name,Pattern pattern){}
    private static Brand brand(int id,String name,String expression){return new Brand(id,name,Pattern.compile("(?i)(?<![\\p{L}\\p{N}])(?:"+expression+")(?![\\p{L}\\p{N}])"));}
    private static final List<Brand> BRANDS=List.of(
        brand(0x004C,"Apple","Apple|AirPods|iPhone|iPad|Apple Watch|AirTag|MacBook"),
        brand(0x0075,"Samsung","Samsung|Galaxy"),
        brand(0x0006,"Microsoft","Microsoft|Surface|Xbox"),
        brand(0x00E0,"Google","Google|Pixel"),
        brand(0x0087,"Garmin","Garmin"),
        brand(0x00CC,"Beats","Beats"),
        brand(0x00C4,"LG","LG Electronics|LG"),
        brand(0x0065,"HP","HP|Hewlett Packard"),
        brand(0x006B,"Polar","Polar"),
        brand(0x00D6,"Timex","Timex"),
        brand(0x00D0,"Dexcom","Dexcom"),
        brand(0x0008,"Motorola","Motorola"),
        brand(0x005C,"Belkin","Belkin"),
        brand(0x0057,"Harman","Harman"),
        brand(0x0055,"Plantronics","Plantronics")
    );
    private static final Pattern HEX=Pattern.compile("[0-9A-Fa-f]*");
    private static final Pattern COMPANY=Pattern.compile("(?i)0x[0-9a-f]{4}");
    private static String value(String s){return s==null?"":s;}
    private static boolean hex(String s){return s.length()%2==0&&HEX.matcher(s).matches();}
    private static String upper(String s){return s.toUpperCase(Locale.ROOT);}
    private record Fields(Map<Integer,List<String>> entries,boolean invalid,boolean available){}
    private static void add(Map<Integer,Set<String>> map,int id,String payload){map.computeIfAbsent(id,k->new LinkedHashSet<>()).add(upper(payload));}
    private static void append(Map<Integer,List<String>> map,int id,String payload){map.computeIfAbsent(id,k->new ArrayList<>()).add(upper(payload));}
    private static Fields fields(String text){
        var map=new TreeMap<Integer,List<String>>();boolean invalid=false;
        if(!value(text).isBlank())for(String part:text.split(";",-1)){
            int colon=part.indexOf(':');if(colon<0||!COMPANY.matcher(part.substring(0,colon)).matches()||!hex(part.substring(colon+1))){invalid=true;continue;}
            append(map,Integer.parseInt(part.substring(2,colon),16),part.substring(colon+1));
        }
        return new Fields(map,invalid,!value(text).isBlank());
    }
    /** AD type 0xFF, little-endian. Does not read addresses or keys. */
    private static Fields rawFields(String raw){
        var map=new TreeMap<Integer,List<String>>();
        if(value(raw).isBlank())return new Fields(map,false,false);
        if(raw.length()>131072||!hex(raw))return new Fields(map,true,true);
        try{
            byte[] data=new byte[raw.length()/2];
            for(int i=0;i<data.length;i++)data[i]=(byte)Integer.parseInt(raw.substring(i*2,i*2+2),16);
            int pos=0;
            while(pos<data.length){
                int len=data[pos++]&255;
                if(len==0)break;
                if(pos+len>data.length)return new Fields(map,true,true);
                if((data[pos]&255)==255&&len>=3){
                    int id=(data[pos+1]&255)|((data[pos+2]&255)<<8);
                    append(map,id,Diagnostics.hex(Arrays.copyOfRange(data,pos+3,pos+len)));
                }
                pos+=len;
            }
            return new Fields(map,false,true);
        }catch(RuntimeException e){return new Fields(map,true,true);}
    }
    // Bound the cache; classification is independent of RSSI, time, target and calibration.
    private record Key(String name,boolean apple,String appleHex,String manufacturerHex,String rawHex,String serviceUuids){}
    private static final Map<Key,Result> CACHE=new LinkedHashMap<>(128,.75f,true);
    public static Result cached(Observation o){
        Key key=new Key(o.name(),o.apple(),o.appleHex(),o.manufacturerHex(),o.rawHex(),o.serviceUuids());
        synchronized(CACHE){Result found=CACHE.get(key);if(found!=null)return found;}
        Result result=classify(o);
        synchronized(CACHE){CACHE.put(key,result);if(CACHE.size()>512)CACHE.remove(CACHE.keySet().iterator().next());}
        return result;
    }
    public static Result classify(Observation o){
        Fields parsed=fields(o.manufacturerHex()),raw=rawFields(o.rawHex());
        List<String> reasons=new ArrayList<>();boolean conflict=parsed.invalid();
        var ids=new TreeMap<Integer,Set<String>>();
        // Android and Windows structured fields are primary; raw independently corroborates or fills missing fields.
        for(var e:parsed.entries().entrySet())ids.put(e.getKey(),new LinkedHashSet<>(e.getValue()));
        if(raw.available()&&!raw.invalid()){
            for(var e:raw.entries().entrySet()){
                if(ids.containsKey(e.getKey())&&Collections.disjoint(ids.get(e.getKey()),e.getValue())){
                    // Android may concatenate successive AD 0xFF values with the same company ID.
                    if(!ids.get(e.getKey()).contains(String.join("",e.getValue())))conflict=true;
                    else reasons.add("Champs AD du même identifiant concaténés dans les données structurées.");
                }
                for(String payload:e.getValue())add(ids,e.getKey(),payload);
            }
            if(parsed.available()&&!parsed.entries().keySet().equals(raw.entries().keySet()))conflict=true;
            if(!raw.entries().isEmpty())reasons.add("Données constructeur présentes dans l'annonce brute (AD 0xFF).");
        }else if(raw.invalid())reasons.add("Annonce brute incomplète ou illisible ; pas de corroboration brute.");
        String appleHex=value(o.appleHex());
        boolean structuredApple=ids.containsKey(0x004C);
        if(o.apple()){
            if((parsed.available()||raw.available()&&!raw.invalid())&&!structuredApple)conflict=true;
            if(!hex(appleHex))conflict=true;
            else{
                if(structuredApple&&!ids.get(0x004C).contains(upper(appleHex))&&!appleHex.isEmpty())conflict=true;
                if(!structuredApple)add(ids,0x004C,appleHex);
            }
        }else if(structuredApple||!appleHex.isEmpty())conflict=true;
        boolean find=ids.getOrDefault(0x004C,Set.of()).stream().anyMatch(RangeModel::findMy);
        List<String> companies=new ArrayList<>();
        for(int id:ids.keySet())companies.add(SigCatalog.company(id)+" ("+SigCatalog.hex(id)+")");
        if(!companies.isEmpty())reasons.add("Formats déclarés : "+String.join(", ",companies)+". Un format ne prouve pas le fabricant.");
        if(find)reasons.add("Structure 12/19 de 27 octets compatible avec une trame de type Find My ; réseau, marque et modèle non vérifiés.");
        String name=value(o.name());List<Brand> brands=new ArrayList<>();
        if(!name.isBlank())for(Brand b:BRANDS)if(b.pattern().matcher(name).find())brands.add(b);
        List<String> nameHints=brands.stream().map(Brand::name).distinct().collect(java.util.stream.Collectors.toList());
        if(!name.isBlank())reasons.add("Nom rapporté : "+name+(nameHints.isEmpty()?" (aucune marque reconnue)":" ; indices : "+String.join(", ",nameHints))+".");
        var services=new LinkedHashSet<String>();var functions=new LinkedHashSet<String>();
        for(String u:value(o.serviceUuids()).split("[;,\\s]+")){
            if(u.isBlank())continue;
            var id=SigCatalog.shortUuid(u);
            if(id.isPresent()){
                var svc=SigCatalog.SERVICES.get(id.getAsInt());
                if(svc!=null){services.add(svc.name()+" ("+SigCatalog.hex(id.getAsInt())+")");if(!svc.function().isBlank())functions.add(svc.function());}
                else services.add(SigCatalog.hex(id.getAsInt())+" (non répertorié)");
            }else services.add(u+" (UUID non classé)");
        }
        boolean nameMatch=brands.stream().anyMatch(b->ids.containsKey(b.id()));
        // Chipset/protocol vendor can differ legitimately from product brand. Flag divergence, don't reject it.
        boolean divergent=brands.size()>1||!brands.isEmpty()&&!ids.isEmpty()&&!nameMatch||ids.size()>1;
        Level level=conflict?Level.DATA_CONFLICT:divergent?Level.DIVERGENT:
            nameMatch&&ids.size()==1&&brands.size()==1?Level.CONCORDANT:
            !ids.isEmpty()||!name.isBlank()||!services.isEmpty()?Level.INDICES:Level.UNKNOWN;
        if(conflict)reasons.add("Incohérence entre champs radio ; vérifier la capture avant toute attribution.");
        else if(divergent)reasons.add("Indices de sources différentes ; une puce ou un protocole peut être fourni par une autre marque.");
        String formats=companies.isEmpty()?"": "Format "+String.join(" / ",companies);
        String summary=switch(level){
            case DATA_CONFLICT -> "Données radio incohérentes";
            case DIVERGENT -> "Indices divergents"+(formats.isEmpty()?"":" · "+formats);
            case CONCORDANT -> "Indices concordants "+nameHints.get(0)+" · non authentifié";
            case INDICES -> !formats.isEmpty()?formats+" · identité inconnue":!nameHints.isEmpty()?"Nom rapporté : "+String.join(" / ",nameHints)+" · non vérifié":!functions.isEmpty()?"Fonctions : "+String.join(" / ",functions):"Identité non vérifiée";
            case UNKNOWN -> "Appareil non identifié";
        };
        if(find)summary+=" · structure compatible Find My";
        return new Result(level,new ArrayList<>(ids.keySet()),nameHints,new ArrayList<>(services),new ArrayList<>(functions),find,reasons,summary);
    }
}
