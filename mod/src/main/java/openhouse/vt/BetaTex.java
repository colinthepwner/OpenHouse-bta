package openhouse.vt;

import java.util.Locale;

public final class BetaTex {
    private BetaTex() { }

    public static String name(String image) {
        String n = image.replace('\\', '/');
        while (n.startsWith("/")) n = n.substring(1);
        if (n.toLowerCase(Locale.ROOT).endsWith(".png")) n = n.substring(0, n.length() - 4);
        n = n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
        return n.isEmpty() ? "x" : n;
    }

    public static String sheet(String path) { return path != null && path.contains("items") ? "item" : "block"; }

    public static String ns(String mod) { return "beta_" + mod; }

    public static String cell(String path, int slot) {
        String n = path.startsWith("/") ? path.substring(1) : path;
        if (n.toLowerCase(Locale.ROOT).endsWith(".png")) n = n.substring(0, n.length() - 4);
        return n.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_") + "_" + slot;
    }
}
