package fr.ivorama.finder.core;

import java.util.*;

/** État système indépendant de la fraîcheur d'une annonce. Absence d'information n'implique pas déconnexion. */
public record SystemDevices(Map<String,String> bonded,Map<String,String> connected) {
    public SystemDevices{bonded=canonical(bonded);connected=canonical(connected);}
    private static Map<String,String> canonical(Map<String,String> input){
        var result=new TreeMap<String,String>();
        if(input!=null)input.forEach((key,name)->{
            String address=DevicePriority.address(key);
            if(!address.isEmpty())result.put(address,name==null?"":name);
        });
        return Collections.unmodifiableMap(result);
    }
    public static SystemDevices empty(){return new SystemDevices(Map.of(),Map.of());}
    public Map<String,String> known(){
        var map=new HashMap<>(bonded);
        connected.forEach((a,n)->map.merge(a,n,(oldName,nextName)->oldName.isBlank()?nextName:oldName));
        return Map.copyOf(map);
    }
    public boolean isBonded(String address){return bonded.containsKey(DevicePriority.address(address));}
    public boolean isConnected(String address){return connected.containsKey(DevicePriority.address(address));}
    public String label(String address){
        if(isConnected(address)&&isBonded(address))return "Associé · connecté (système)";
        if(isConnected(address))return "Connecté (système)";
        if(isBonded(address))return "Associé (système)";
        return "Association non établie";
    }
}
