package openhouse.vt;

import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.*;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.function.Consumer;
import java.util.zip.GZIPInputStream;

public final class BetaOlder {
    private BetaOlder() { }

    static final class Ver {
        final String name;
        final Map<String, String[]> tree = new HashMap<>();
        final Map<String, String> cls = new HashMap<>();
        final Map<String, String> mem = new HashMap<>();
        Ver(String n) { name = n; }
    }

    private static List<Ver> vers;

    private static synchronized List<Ver> vers() {
        if (vers != null) return vers;
        List<Ver> out = new ArrayList<>();
        Map<String, Ver> by = new HashMap<>();
        try (InputStream raw = BetaOlder.class.getResourceAsStream("/openhouse/beta/olderbeta.gz")) {
            if (raw != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(new GZIPInputStream(raw), StandardCharsets.UTF_8));
                Ver cur = null;
                for (String l; (l = r.readLine()) != null; ) {
                    String[] t = l.split(" ");
                    if (t[0].equals("V")) { cur = t.length == 4 ? null : new Ver(t[1]); if (cur != null) { out.add(cur); by.put(cur.name, cur); } continue; }
                    if (cur == null || t.length < 5) continue;
                    if (t[0].equals("H")) {
                        cur.tree.put(t[1], t[4].equals("-") ? new String[] { t[3] } : (t[3] + "," + t[4]).split(","));
                        if (!t[2].equals(t[1])) cur.cls.put(t[1], t[2]);
                    } else cur.mem.put(t[0] + " " + t[1] + " " + t[2] + " " + t[3], t[4]);
                }
            }
        } catch (IOException e) { out.clear(); }
        vers = out;
        return out;
    }

    static Ver which(Map<String, ClassNode> mine, Consumer<String> say) {
        List<String[]> refs = new ArrayList<>();
        for (ClassNode c : mine.values()) for (MethodNode m : c.methods) if (m.instructions != null)
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof MethodInsnNode x) refs.add(new String[] { "M", x.owner, x.name, x.desc });
                else if (i instanceof FieldInsnNode x) refs.add(new String[] { "F", x.owner, x.name, x.desc });
            }
        Ver best = null, b173 = null;
        double best_r = -1, r173 = -1;
        for (Ver v : vers()) {
            int tot = 0, ok = 0;
            for (String[] r : refs) {
                if (r[1].indexOf('/') >= 0 || r[1].startsWith("[") || mine.containsKey(r[1]) || !v.tree.containsKey(r[1])) continue;
                tot++;
                if (find(v, mine, r[0], r[1], r[2], r[3]) != null) ok++;
            }
            double q = tot < 3 ? -1 : (double) ok / tot;
            if (v.name.equals("b1.7.3")) { b173 = v; r173 = q; }
            if (q > best_r) { best_r = q; best = v; }
        }

        if (best == null || best == b173 || best_r < 0.5 || best_r < r173 + 0.15) return null;
        say.accept(String.format("made for Beta %s, not 1.7.3 (%d%% of its calls fit that one, %d%% fit 1.7.3): read with that version's names",
            best.name.replaceFirst("^b", ""), Math.round(best_r * 100), Math.round(Math.max(r173, 0) * 100)));
        return best;
    }

    static String find(Ver v, Map<String, ClassNode> mine, String kind, String owner, String name, String desc) {
        Deque<String> todo = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        todo.add(owner);
        while (!todo.isEmpty()) {
            String c = todo.poll();
            if (c == null || !seen.add(c)) continue;
            ClassNode own = mine.get(c);
            if (own != null && !v.tree.containsKey(c)) { todo.add(own.superName); if (own.interfaces != null) todo.addAll(own.interfaces); continue; }
            String[] up = v.tree.get(c);
            if (up == null) continue;
            String hit = v.mem.get(kind + " " + c + " " + name + " " + desc);
            if (hit != null) return hit;
            for (String s : up) if (!s.equals("-")) todo.add(s);
        }
        return null;
    }

    static Map<String, ClassNode> fit(Map<String, ClassNode> mine, Consumer<String> say) {
        Ver v = which(mine, say);
        if (v == null) return mine;
        Map<String, ClassNode> before = new HashMap<>(mine);
        Remapper rm = new Remapper() {
            @Override public String map(String n) { return v.cls.getOrDefault(n, n); }
            @Override public String mapMethodName(String owner, String name, String desc) {
                if (name.startsWith("<")) return name;
                String h = find(v, before, "M", owner, name, desc);
                return h != null ? h : name;
            }
            @Override public String mapFieldName(String owner, String name, String desc) {
                String h = find(v, before, "F", owner, name, desc);
                return h != null ? h : name;
            }
        };
        Map<String, ClassNode> out = new LinkedHashMap<>();
        for (ClassNode c : mine.values()) {
            ClassNode n = new ClassNode();
            c.accept(new ClassRemapper(n, rm));
            out.put(n.name, n);
        }
        return out;
    }
}
