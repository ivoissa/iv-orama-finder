package fr.ivorama.finder.desktop;

import fr.ivorama.finder.core.*;
import java.io.*;
import java.time.Instant;
import java.util.*;

/** Parseur strict du format Finder, y compris les champs CSV multi-lignes. */
public final class CsvImport {
    private CsvImport() {}
    public static final int MAX_ROWS=100_000, MAX_FIELD=65_536;
    public static List<Observation> read(Reader source) throws IOException {
        PushbackReader in=new PushbackReader(new BufferedReader(source),1);
        List<String> header=row(in);
        if(header==null)throw new IOException("CSV vide");
        if(!header.isEmpty())header.set(0,header.get(0).replaceFirst("^\uFEFF",""));
        if(!header.equals(Arrays.asList(CsvExport.HEADER.split(","))))throw new IOException("En-tête Finder incompatible");
        List<Observation> rows=new ArrayList<>();
        List<String> values;
        while((values=row(in))!=null){
            if(values.size()==1&&values.get(0).isEmpty())continue;
            if(rows.size()>=MAX_ROWS)throw new IOException("Limite de 100 000 mesures dépassée");
            if(values.size()!=15)throw new IOException("Nombre de colonnes invalide à la ligne logique "+(rows.size()+2));
            try {
                String type=values.get(2);
                if(!type.equals("BLE")&&!type.equals("Classic"))throw new IllegalArgumentException("transport");
                Integer rssi=intOrNull(values.get(5));
                if(rssi!=null&&!Diagnostics.validRssi(rssi))throw new IllegalArgumentException("RSSI");
                String company=values.get(6);
                if(!company.isEmpty()&&!company.equalsIgnoreCase("0x004C"))throw new IllegalArgumentException("apple_company");
                if(values.get(3).isBlank()||values.get(1).isBlank())throw new IllegalArgumentException("adresse/session");
                long epoch=Instant.parse(values.get(0)).toEpochMilli();
                rows.add(new Observation(epoch,values.get(1),type,values.get(3),values.get(4),rssi,!company.isEmpty(),values.get(7),values.get(8),values.get(9),intOrNull(values.get(10)),values.get(11),values.get(12),values.get(13)));
            }catch(RuntimeException e){throw new IOException("Valeurs invalides à la ligne logique "+(rows.size()+2),e);}
        }
        return List.copyOf(rows);
    }
    private static Integer intOrNull(String value){return value.isEmpty()?null:Integer.valueOf(value);}
    static List<String> row(PushbackReader in)throws IOException{
        ArrayList<String> fields=new ArrayList<>();
        StringBuilder field=new StringBuilder();
        boolean quoted=false,closed=false,seen=false;
        for(int ch;(ch=in.read())!=-1;){
            seen=true;
            if(quoted){
                if(ch=='"'){int next=in.read();if(next=='"')field.append('"');else{quoted=false;closed=true;if(next!=-1)in.unread(next);}}
                else field.append((char)ch);
            }else if(ch==','||ch=='\r'||ch=='\n'){
                fields.add(field.toString());field.setLength(0);closed=false;
                if(ch!=','){
                    if(ch=='\r'){int next=in.read();if(next!=-1&&next!='\n')in.unread(next);}
                    return fields;
                }
                if(fields.size()>15)throw new IOException("Trop de colonnes");
            }else if(ch=='"'&&field.length()==0&&!closed){quoted=true;}
            else if(closed||ch=='"')throw new IOException("Guillemets CSV invalides");
            else field.append((char)ch);
            if(field.length()>MAX_FIELD)throw new IOException("Champ CSV trop long");
        }
        if(quoted)throw new IOException("Champ CSV non fermé");
        if(!seen)return null;
        fields.add(field.toString());return fields;
    }
}
