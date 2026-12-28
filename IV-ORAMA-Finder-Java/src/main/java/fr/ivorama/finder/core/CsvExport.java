package fr.ivorama.finder.core;

import java.io.*;
import java.util.List;

public final class CsvExport {
    private CsvExport() {}
    public static final String HEADER="utc,session,transport,address,name,rssi_dbm,apple_company,apple_payload_hex,manufacturer_data_hex,scan_record_hex,tx_power_dbm,service_uuids,scenario,declared_model,evidence";
    public static void write(Writer out,List<Observation> observations) throws IOException {
        out.write(HEADER+"\r\n");
        for (Observation o: observations) {
            String[] fields={safe(o.time()),safe(o.session()),safe(o.transport()),safe(o.address()),safe(o.name()),
                o.rssi()==null?"":o.rssi().toString(),o.apple()?"0x004C":"",safe(o.appleHex()),safe(o.manufacturerHex()),
                safe(o.rawHex()),o.txPower()==null?"":o.txPower().toString(),safe(o.serviceUuids()),
                safe(o.scenario()),safe(o.declaredModel()),safe(o.evidence())};
            out.write(String.join(",",fields)+"\r\n");
        }
        out.flush();
    }
    /** Neutralise les formules de tableur dans les champs textuels, conserve les mesures numériques. */
    static String safe(String value) {
        String s=value==null?"":value;
        String t=s.stripLeading();
        if ((!t.isEmpty() && "=+-@".indexOf(t.charAt(0))>=0) ||
            (!s.isEmpty() && "\t\r\n".indexOf(s.charAt(0))>=0)) s="'"+s;
        return "\""+s.replace("\"","\"\"")+"\"";
    }
}
