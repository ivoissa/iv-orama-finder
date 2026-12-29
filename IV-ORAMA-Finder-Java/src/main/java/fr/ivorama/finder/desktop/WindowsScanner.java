package fr.ivorama.finder.desktop;

import fr.ivorama.finder.core.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.Consumer;

/** Pont WinRT via Windows PowerShell. Aucune valeur simulée ni adresse reconstruite. */
final class WindowsScanner {
    private Process child;
    private volatile boolean cancelled;
    private Thread worker;
    boolean supported(){return System.getProperty("os.name","").toLowerCase(Locale.ROOT).startsWith("windows");}
    synchronized boolean active(){return worker!=null;}
    synchronized void start(Consumer<Observation> receive,Consumer<String> status,Consumer<Map<String,String>> associations,String scenario,String model){
        if(!supported()){status.accept("Scan BLE direct réservé à Windows 10/11 ; utilise un CSV Android.");return;}
        if(worker!=null)return;
        cancelled=false;
        String session=UUID.randomUUID().toString();
        worker=new Thread(()->{
            Path script=null;Process process=null;String outcome="Scan terminé.";
            try {
                try(InputStream source=WindowsScanner.class.getResourceAsStream("/windows-ble.ps1")){
                    if(source==null)throw new IOException("Script WinRT absent");
                    script=Files.createTempFile("ivorama-ble-",".ps1");Files.copy(source,script,StandardCopyOption.REPLACE_EXISTING);
                }
                synchronized(this){
                    if(cancelled)return;
                    String windows=System.getenv("SystemRoot");
                    if(windows==null)throw new IOException("SystemRoot absent");
                    Path exe=Path.of(windows,"System32","WindowsPowerShell","v1.0","powershell.exe");
                    process=new ProcessBuilder(exe.toString(),"-NoProfile","-NonInteractive","-File",script.toString())
                        .redirectErrorStream(true).start();
                    child=process;
                }
                Process watched=process;
                // Watchdog indépendant : les erreurs du pilote ne bloquent pas le programme.
                Thread watchdog=new Thread(()->{try{Thread.sleep(45000);if(watched.isAlive())watched.destroyForcibly();}catch(InterruptedException ignored){}});
                watchdog.setDaemon(true);watchdog.start();
                status.accept("Initialisation du scanner Windows…");
                int accepted=0,invalid=0;String last=""; Map<String,String> pairs=new HashMap<>();boolean partial=false;
                try(BufferedReader reader=process.inputReader(StandardCharsets.UTF_8)){
                    String line;
                    while(!cancelled&&(line=reader.readLine())!=null){
                        if(line.equals("READY")){associations.accept(Map.copyOf(pairs));status.accept("BLE Windows en cours (30 s maximum) · "+pairs.size()+" adresses associées connues"+(partial?" (liste incomplète)":""));continue;}
                        if(line.startsWith("PAIR\t")){try{var pair=parsePair(line);pairs.put(pair.getKey(),pair.getValue());}catch(RuntimeException ignored){}continue;}
                        if(line.equals("PAIRS_UNAVAILABLE")){partial=true;status.accept("Associations Windows incomplètes ou indisponibles ; le scan continue.");continue;}
                        if(line.startsWith("OBS\t")){
                            try{receive.accept(parse(line,session,scenario,model));accepted++;}catch(RuntimeException e){invalid++;}
                        }else if(!line.isBlank())last=line.substring(0,Math.min(400,line.length()));
                    }
                }
                int exit=process.waitFor();watchdog.interrupt();
                if(cancelled)outcome="Scan arrêté.";
                else if(exit!=0)outcome="Échec du scanner Windows ("+exit+"). "+last;
                else outcome="Scan terminé : "+accepted+" annonces, "+invalid+" lignes non valides · "+pairs.size()+" adresses associées connues"+(partial?" (liste incomplète).":".");
            }catch(Exception e){outcome="Scanner indisponible : "+e.getMessage();}
            finally{
                if(process!=null&&process.isAlive())process.destroyForcibly();
                if(script!=null)try{Files.deleteIfExists(script);}catch(IOException ignored){}
                synchronized(this){worker=null;child=null;}
                status.accept(cancelled?"Scan arrêté.":outcome);
            }
        },"finder-windows-ble");
        worker.setDaemon(true);worker.start();
    }
    synchronized void stop(){cancelled=true;if(child!=null)child.destroyForcibly();}
    static Map.Entry<String,String> parsePair(String line){
        String[] f=line.split("\t",-1);
        if(f.length!=3||!f[0].equals("PAIR"))throw new IllegalArgumentException("protocole association");
        String address=DevicePriority.address(f[1]);
        if(address.isEmpty())throw new IllegalArgumentException("adresse association invalide");
        return Map.entry(address,new String(Base64.getDecoder().decode(f[2]),StandardCharsets.UTF_8));
    }
    static Observation parse(String line,String session,String scenario,String model){
        String[] f=line.split("\t",-1);
        if(f.length!=9||!f[0].equals("OBS"))throw new IllegalArgumentException("protocole");
        long epoch=Long.parseLong(f[1]);
        if(!f[2].matches("[0-9A-Fa-f]{12}")||f[2].equals("000000000000"))throw new IllegalArgumentException("adresse indisponible");
        String address=f[2].toUpperCase(Locale.ROOT).replaceAll("(.{2})(?!$)","$1:");
        int rs=Integer.parseInt(f[3]);
        String name=new String(Base64.getDecoder().decode(f[4]),StandardCharsets.UTF_8);
        boolean apple=f[5].equals("1");
        Integer tx=f[8].isEmpty()?null:Integer.valueOf(f[8]);
        return new Observation(epoch,session,"BLE",address,name,Diagnostics.validRssi(rs)?rs:null,apple,f[6],f[7],"",tx,"",scenario,model);
    }
}
