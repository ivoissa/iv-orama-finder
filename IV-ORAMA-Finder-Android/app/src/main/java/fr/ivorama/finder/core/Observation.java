package fr.ivorama.finder.core;

import java.time.Instant;

/** Mesure brute, horodatée à la réception par l'application. */
public record Observation(long epochMs, String session, String transport, String address,
    String name, Integer rssi, boolean apple, String appleHex, String manufacturerHex,
    String rawHex, Integer txPower, String serviceUuids, String scenario, String declaredModel) {
    public boolean candidate() { return apple || Diagnostics.airPodsName(name); }
    /** Historique V1.1.2, utile pour comparaison et validation. */
    public String legacyEvidence() { return apple && RangeModel.findMy(appleHex) ? "Signature compatible Find My (type inconnu)" : Diagnostics.evidence(apple,name); }
    public IdentityEngine.Result identification(){return IdentityEngine.cached(this);}
    public String evidence(){return identification().summary();}
    public String time() { return Instant.ofEpochMilli(epochMs).toString(); }
}
