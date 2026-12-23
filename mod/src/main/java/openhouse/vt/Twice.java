package openhouse.vt;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public final class Twice {
    private Twice() { }

    public static Map<File, File> losers(List<File> jars, Predicate<File> fits, Predicate<File> asked) {
        Map<String, List<File>> by = new LinkedHashMap<>();
        Map<File, String> ver = new HashMap<>();
        for (File j : jars) {
            String[] m = meta(j);
            if (m == null) continue;
            by.computeIfAbsent(Live.pack_id(m[0], j), k -> new ArrayList<>()).add(j);
            ver.put(j, m[1]);
        }
        Map<File, File> out = new LinkedHashMap<>();
        Map<File, Boolean> fit = new HashMap<>();
        Predicate<File> f1 = x -> fit.computeIfAbsent(x, fits::test);
        for (List<File> l : by.values()) {
            if (l.size() < 2) continue;
            File best = l.get(0);
            for (int i = 1; i < l.size(); i++) {
                File x = l.get(i);
                int v = compare(ver.get(x), ver.get(best));
                boolean ax = asked.test(x), ab = asked.test(best), win;
                boolean sx = no_code(x), sb = no_code(best);
                if (sx != sb) win = sb;
                else if (ax != ab && (ax ? v > 0 : v < 0)) win = ax;
                else if (f1.test(x) != f1.test(best)) win = f1.test(x);
                else win = v > 0;
                if (win) best = x;
            }
            for (File x : l) if (x != best) out.put(x, best);
        }
        return out;
    }

    public static boolean no_code(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            if (z.getEntry("fabric.mod.json") == null) return false;
            boolean src = false;
            for (java.util.Enumeration<? extends ZipEntry> e = z.entries(); e.hasMoreElements(); ) {
                String n = e.nextElement().getName();
                if (n.endsWith(".class")) return false;
                src |= n.endsWith(".java") || n.endsWith(".kt");
            }
            return src;
        } catch (IOException | RuntimeException bad) {
            return false;
        }
    }

    public static String[] meta(File jar) {
        try (ZipFile z = new ZipFile(jar)) {
            ZipEntry e = z.getEntry("fabric.mod.json");
            if (e == null) return null;
            String j;
            try (InputStream in = z.getInputStream(e)) { j = new String(in.readAllBytes(), StandardCharsets.UTF_8); }
            Matcher id = Pattern.compile("\"id\"\\s*:\\s*\"([^\"]+)\"").matcher(j), v = Pattern.compile("\"version\"\\s*:\\s*\"([^\"]*)\"").matcher(j);
            return id.find() ? new String[] { id.group(1), v.find() ? v.group(1) : "" } : null;
        } catch (IOException | RuntimeException bad) {
            return null;
        }
    }

    public static int compare(String a, String b) {
        String[] p = base(a).split("\\."), q = base(b).split("\\.");
        for (int i = 0; i < Math.max(p.length, q.length); i++) {
            long m = i < p.length ? num(p[i]) : 0, n = i < q.length ? num(q[i]) : 0;
            if (m != n) return m < n ? -1 : 1;
        }
        return 0;
    }
    static String base(String v) {
        if (v == null) return "";
        v = v.trim();
        if (v.startsWith("v") || v.startsWith("V")) v = v.substring(1);
        int cut = v.length();
        for (int i = 0; i < v.length(); i++) if (v.charAt(i) == '+' || v.charAt(i) == '-') { cut = i; break; }
        return v.substring(0, cut);
    }
    static long num(String s) {
        long n = 0;
        for (int i = 0; i < s.length() && i < 15 && Character.isDigit(s.charAt(i)); i++) n = n * 10 + (s.charAt(i) - '0');
        return n;
    }
}
