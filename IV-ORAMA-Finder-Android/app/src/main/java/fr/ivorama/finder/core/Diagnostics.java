package fr.ivorama.finder.core;

import java.util.Locale;
import java.util.Map;

/** Indices radio uniquement : aucun décodage propriétaire ni attribution d'identité. */
public final class Diagnostics {
    public static final int APPLE = 0x004C;
    private static final char[] HEX = "0123456789ABCDEF".toCharArray();
    public static final Map<String,String> MODELS = Map.of(
        "A2564","AirPods 3", "A2565","AirPods 3",
        "A3050","AirPods 4", "A3053","AirPods 4", "A3054","AirPods 4",
        "A3055","AirPods 4 ANC", "A3056","AirPods 4 ANC", "A3057","AirPods 4 ANC");
    private Diagnostics() {}
    public static String hex(byte[] data) {
        if (data == null) return "";
        char[] result = new char[data.length * 2];
        for (int i=0;i<data.length;i++) {
            int b = data[i] & 255;
            result[i*2] = HEX[b >>> 4];
            result[i*2+1] = HEX[b & 15];
        }
        return new String(result);
    }
    public static String modelForReference(String reference) {
        return reference == null ? "Inconnu" :
            MODELS.getOrDefault(reference.trim().toUpperCase(Locale.ROOT),"Inconnu");
    }
    public static boolean airPodsName(String name) {
        return name != null && name.toLowerCase(Locale.ROOT).contains("airpods");
    }
    public static String evidence(boolean apple, String name) {
        if (apple && airPodsName(name)) return "Apple 0x004C + nom AirPods (indices)";
        if (airPodsName(name)) return "Nom AirPods (non vérifié)";
        if (apple) return "Constructeur annoncé Apple (type inconnu)";
        return "Appareil non identifié";
    }
    public static boolean validRssi(Integer rssi) {
        return rssi != null && rssi >= -127 && rssi <= 20;
    }
    public static String proximity(Integer rssi) {
        if (!validRssi(rssi)) return "Signal inconnu";
        if (rssi >= -50) return "Signal très fort";
        if (rssi >= -65) return "Signal fort";
        if (rssi >= -80) return "Signal faible";
        return "Signal très faible";
    }
    public static int strength(Integer rssi) {
        if (!validRssi(rssi)) return 0;
        return Math.max(0, Math.min(100, (rssi+100)*100/70));
    }
}
