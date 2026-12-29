package fr.ivorama.finder.core;

import java.time.Instant;

/** Mesure brute, horodatée à la réception par l'application. */
public record Observation(long epochMs, String session, String transport, String address,
    String name, Integer rssi, boolean apple, String appleHex, String manufacturerHex,
    String rawHex, Integer txPower, String serviceUuids, String scenario, String declaredModel) {
    public boolean candidate() { return apple || Diagnostics.airPodsName(name); }
    public String evidence() { return apple && RangeModel.findMy(appleHex) ? "Signature compatible Find My (type inconnu)" : Diagnostics.evidence(apple,name); }
    public String time() { return Instant.ofEpochMilli(epochMs).toString(); }
}
