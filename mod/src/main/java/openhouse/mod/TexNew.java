package openhouse.mod;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TexNew {
    private TexNew() { }
    static Map<String, String[]> tab;
    static final Map<String, String> DONE = new ConcurrentHashMap<>();

    public static String of(String name) {
        Map<String, String[]> t = tab;
        if (t == null) t = load();
        String[] l = t.get(name);
        if (l == null) return null;
        String r = DONE.get(name);
        if (r == null) DONE.put(name, r = find(name, l));
        return r.isEmpty() ? null : r;
    }
    static String find(String name, String[] l) {
        if (there(name)) return "";
        for (int i = 1; i < l.length; i++) if (there(l[i])) return l[i];
        return "";
    }
    static synchronized Map<String, String[]> load() {
        if (tab != null) return tab;
        Map<String, String[]> m = new HashMap<>();
        try (InputStream in = TexNew.class.getResourceAsStream("/openhouse/texnew.txt")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split("\t");
                if (t.length > 1) m.put(t[0], t);
            }
        } catch (Exception e) { OpenHouseMod.LOG.info("old texture names: {}", e.toString()); }
        return tab = m;
    }

    static boolean there(String k) { return TexNew.class.getResource("/assets/minecraft/textures/" + (k.startsWith("gui/") ? "gui/sprites/" + k.substring(4) : k) + ".png") != null; }
}
