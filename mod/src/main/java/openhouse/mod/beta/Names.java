package openhouse.mod.beta;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class Names {
    private Names() { }

    static Map<String, String> mcp2obf, fields, bta_fields;
    static Map<String, java.util.List<String>> order;
    static Map<String, String> bta2obf;

    static synchronized void load() {
        if (fields != null) return;
        mcp2obf = new HashMap<>(); fields = new HashMap<>(); bta_fields = new HashMap<>(); order = new HashMap<>(); bta2obf = new HashMap<>();
        try (InputStream in = Names.class.getResourceAsStream("/openhouse/beta/names.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length >= 3 && t[0].equals("C")) { mcp2obf.put(t[2], t[1]); if (t.length > 3 && t[3].length() > 1) bta2obf.putIfAbsent(t[3].replace('/', '.'), t[1]); }
                else if (t.length >= 5 && t[0].equals("F")) {
                    fields.put(t[1] + " " + t[2], t[4]);
                    order.computeIfAbsent(t[1], k -> new java.util.ArrayList<>()).add(t[2]);

                    if (t.length >= 8 && !t[5].equals("-") && !t[6].equals("-")) bta_fields.put(t[5].replace('/', '.') + " " + t[2], t[6]);
                }
            }
        } catch (Exception e) { Beta.log("no name table: " + e); }
    }

    public static String nth(Class<?> c, int idx) {
        load();
        String o = c.getName().startsWith(Beta.GAME) ? mcp2obf.get(c.getSimpleName()) : bta2obf.get(c.getName());
        java.util.List<String> l = o == null ? null : order.get(o);
        return l == null || idx < 0 || idx >= l.size() ? null : l.get(idx);
    }

    public static String field(Class<?> c, String obf) {
        load();
        if (!c.getName().startsWith(Beta.GAME)) return bta_fields.get(c.getName() + " " + obf);
        String o = mcp2obf.get(c.getSimpleName());
        return o == null ? null : fields.get(o + " " + obf);
    }
}
