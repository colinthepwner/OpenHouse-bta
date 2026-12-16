package openhouse;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

public final class MadeServer {
    private MadeServer() { }

    static final String PINS = "bta-server-made.properties";
    static final long TIME = 946684800000L;
    static final String MADE_V = "2";

    public static File file(File dir, String version) { return new File(dir, "bta-server-" + version + "-made.jar"); }

    public static File if_there(File dir, String version) {
        Properties p = pins(dir);
        String[] s = p.getProperty(version, "").split(" ");
        File f = file(dir, version);
        try { return s.length >= 1 && f.isFile() && s[0].equals(Rtc.sha256(f)) ? f : null; } catch (IOException e) { return null; }
    }

    public static void forget(File dir, String version) {
        Properties p = pins(dir);
        if (p.remove(version) != null) save(dir, p);
        File f = file(dir, version);
        if (f.isFile() && f.delete()) System.out.println("[openhouse] BTA " + version + "'s own server is out, the one made from the game is gone");
    }

    public static synchronized File make(File dir, Bta.V v, Consumer<String> status) throws IOException {
        File game = game_jar(v.name, dir);
        if (game == null) throw new IOException("BTA hasn't put up the " + v.name + " server yet, and the game's own jar to make one from wasn't found");
        Bta.V base = null;
        for (Bta.V b : Bta.ALL) if (b.fam == v.fam && b.server_sha != null && !b.beta()) { base = b; break; }
        if (base == null) throw new IOException("no official server of BTA " + v.name + "'s family to make one from");
        String game_sha = Rtc.sha256(game);
        Properties p = pins(dir);
        String[] was = p.getProperty(v.name, "").split(" ");
        File out = file(dir, v.name);
        if (was.length >= 4 && was[1].equals(game_sha) && was[2].equals(base.name) && was[3].equals(MADE_V) && out.isFile() && was[0].equals(Rtc.sha256(out))) return out;
        File base_jar = Rtc.btaServer(dir, base.name, status);
        status.accept("BTA hasn't put up the " + v.name + " server yet. Making one from your game...");
        File tmp = new File(dir, out.getName() + ".part");
        build(game, base_jar, base.proto, tmp);
        if (out.exists()) out.delete();
        if (!tmp.renameTo(out)) throw new IOException("can't move " + tmp + " to " + out);
        p.setProperty(v.name, Rtc.sha256(out) + " " + game_sha + " " + base.name + " " + MADE_V);
        save(dir, p);
        System.out.println("[openhouse] made a BTA " + v.name + " server from " + game.getName() + " + the " + base.name + " server");
        return out;
    }

    public static File game_jar(String version, File dir) {
        Set<File> c = new LinkedHashSet<>();
        try {
            Class<?> k = Class.forName("net.minecraft.core.Version", false, MadeServer.class.getClassLoader());
            java.security.CodeSource cs = k.getProtectionDomain().getCodeSource();
            if (cs != null && cs.getLocation() != null) c.add(new File(cs.getLocation().toURI()));
        } catch (Throwable ignored) { }
        for (String s : System.getProperty("java.class.path", "").split(File.pathSeparator)) if (s.endsWith(".jar")) c.add(new File(s));

        File d = dir;
        for (int up = 0; up < 3 && d != null; up++, d = d.getParentFile()) {
            File[] fs = d.listFiles((q, n) -> n.endsWith(".jar"));
            if (fs != null) { Arrays.sort(fs); c.addAll(Arrays.asList(fs)); }
        }
        for (File f : c) {
            if (!f.isFile() || f.getName().contains("-made.jar") || f.getName().startsWith("bta-server-")) continue;
            try (ZipFile z = new ZipFile(f)) {
                if (z.getEntry("net/minecraft/client/Minecraft.class") == null) continue;
                String gv = (String) constant(z, "VERSION");
                if (gv != null && (gv.equals(version) || Bta.byName(gv) != null && Bta.byName(gv).name.equals(version))) return f;
            } catch (Exception ignored) { }
        }
        return null;
    }

    static Object constant(ZipFile z, String name) throws IOException {
        for (String k : new String[] { "net/minecraft/core/Version.class", "net/minecraft/core/Global.class" }) {
            ZipEntry e = z.getEntry(k);
            if (e == null) continue;
            Object o;
            try (InputStream in = z.getInputStream(e)) { o = Cls.read(in.readAllBytes()).constant(name); }
            if (o != null) return o;
        }
        return null;
    }

    static void build(File game, File base, int base_proto, File out) throws IOException {
        try (ZipFile g = new ZipFile(game); ZipFile s = new ZipFile(base)) {
            Object pr = constant(g, "MP_PROTOCOL_VERSION");
            if (!(pr instanceof Integer)) throw new IOException(game.getName() + " doesn't say its protocol");
            int proto = (Integer) pr;
            Set<String> gnames = new HashSet<>(), gdirs = new HashSet<>(), sdirs = new HashSet<>();
            for (java.util.Enumeration<? extends ZipEntry> en = g.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.endsWith("/") || meta(n)) continue;
                gnames.add(n);
                if (n.indexOf('/') > 0) gdirs.add(dir_of(n));
            }

            Map<String, Boolean> pick = new TreeMap<>();
            Set<String> dropped = new HashSet<>();
            for (java.util.Enumeration<? extends ZipEntry> en = s.entries(); en.hasMoreElements(); ) {
                String n = en.nextElement().getName();
                if (n.endsWith("/")) continue;
                boolean root = n.indexOf('/') < 0;
                if (!root) sdirs.add(dir_of(n));
                if (meta(n) || root) { if (!n.endsWith(".SF") && !n.endsWith(".RSA") && !n.endsWith(".DSA")) pick.put(n, false); continue; }
                if (gnames.contains(n)) pick.put(n, true);
                else if (gdirs.contains(dir_of(n))) { if (n.endsWith(".class")) dropped.add(cls_of(n)); }
                else pick.put(n, false);
            }

            for (String n : gnames) if (n.indexOf('/') > 0 && !pick.containsKey(n) && sdirs.contains(dir_of(n))) pick.put(n, true);

            Link l = new Link(g, s, pick);
            List<String> bad = new ArrayList<>();
            for (Map.Entry<String, Boolean> e : pick.entrySet()) {
                if (e.getValue() || !e.getKey().endsWith(".class")) continue;
                Cls c = l.info(cls_of(e.getKey()));
                if (c == null) continue;
                for (String sup : c.supers()) if (dropped.contains(sup)) bad.add(c.name + " extends " + sup + ", which BTA removed");
                for (String[] r : c.refs) {
                    if (dropped.contains(r[0])) { bad.add(c.name + " uses " + r[0] + ", which BTA removed"); continue; }
                    if (!l.from_game(r[0]) || r[1] == null) continue;
                    if (!l.has(r[0], r[1] + " " + r[2], 0)) bad.add(c.name + " uses " + r[0] + "." + r[1] + r[2] + ", which BTA changed");
                }
                if (bad.size() > 20) break;
            }
            if (!bad.isEmpty()) {
                for (String b : bad) System.out.println("[openhouse] made server: " + b);
                throw new IOException("BTA changed too much since " + base.getName() + " to make its server from the game (" + bad.get(0) + "). Waiting for BTA's own");
            }

            int swapped = 0;
            try (ZipOutputStream o = new ZipOutputStream(new FileOutputStream(out))) {

                Set<String> dirs = new java.util.TreeSet<>();
                for (String n : pick.keySet()) for (int i = n.indexOf('/'); i > 0; i = n.indexOf('/', i + 1)) dirs.add(n.substring(0, i + 1));

                List<String> order = new ArrayList<>();
                if (pick.containsKey("META-INF/MANIFEST.MF")) { order.add("META-INF/"); order.add("META-INF/MANIFEST.MF"); dirs.remove("META-INF/"); }
                order.addAll(dirs);
                for (String n : pick.keySet()) if (!n.equals("META-INF/MANIFEST.MF")) order.add(n);
                for (String n : order) {
                    ZipEntry z = new ZipEntry(n);
                    z.setTime(TIME);
                    o.putNextEntry(z);
                    if (!n.endsWith("/")) {
                        boolean from_game = pick.get(n);
                        byte[] b = read(from_game ? g : s, n);
                        if (!from_game && n.endsWith(".class") && proto != base_proto) swapped += Cls.swap_int(b, base_proto, proto);
                        o.write(b);
                    }
                    o.closeEntry();
                }
            }
            System.out.println("[openhouse] made server: " + pick.size() + " entries, " + dropped.size() + " removed classes left out, protocol " + base_proto + " -> " + proto + " in " + swapped + " place(s)");
            if (proto != base_proto && swapped == 0) System.out.println("[openhouse] made server: no inlined protocol number found, the server reads it itself now");
        } catch (IOException e) {
            out.delete();
            throw e;
        }
    }

    static boolean meta(String n) { return n.startsWith("META-INF/") || n.equals("module-info.class"); }
    static String dir_of(String n) { int i = n.lastIndexOf('/'); return i < 0 ? "" : n.substring(0, i); }
    static String cls_of(String n) { return n.substring(0, n.length() - 6); }
    static byte[] read(ZipFile z, String n) throws IOException { try (InputStream in = z.getInputStream(z.getEntry(n))) { return in.readAllBytes(); } }

    static final class Link {
        final ZipFile g, s;
        final Map<String, Boolean> pick;
        final Map<String, Cls> seen = new HashMap<>();
        Link(ZipFile g, ZipFile s, Map<String, Boolean> pick) { this.g = g; this.s = s; this.pick = pick; }
        boolean from_game(String cls) { return Boolean.TRUE.equals(pick.get(cls + ".class")); }
        Cls info(String cls) {
            if (seen.containsKey(cls)) return seen.get(cls);
            Boolean w = pick.get(cls + ".class");
            Cls c = null;
            if (w != null) try { c = Cls.read(read(w ? g : s, cls + ".class")); } catch (Exception ignored) { }
            seen.put(cls, c);
            return c;
        }

        boolean has(String cls, String nd, int depth) {
            if (depth > 60) return true;
            if (cls.equals("java/lang/Object")) return OBJECT.contains(nd);
            Cls c = info(cls);
            if (c == null) return true;
            if (c.members.contains(nd)) return true;
            for (String sup : c.supers()) if (has(sup, nd, depth + 1)) return true;
            return c.sup == null && OBJECT.contains(nd);
        }
    }
    static final Set<String> OBJECT = new HashSet<>(Arrays.asList("<init> ()V", "toString ()Ljava/lang/String;", "hashCode ()I",
        "equals (Ljava/lang/Object;)Z", "getClass ()Ljava/lang/Class;", "clone ()Ljava/lang/Object;", "notify ()V", "notifyAll ()V",
        "wait ()V", "wait (J)V", "wait (JI)V", "finalize ()V"));

    static final class Cls {
        String name, sup;
        String[] ifs = new String[0];
        final Set<String> members = new HashSet<>();
        final List<String[]> refs = new ArrayList<>();
        final Map<String, Object> consts = new HashMap<>();

        List<String> supers() { List<String> l = new ArrayList<>(); if (sup != null) l.add(sup); l.addAll(Arrays.asList(ifs)); return l; }
        Object constant(String n) { return consts.get(n); }

        static Cls read(byte[] b) {
            ByteBuffer bb = ByteBuffer.wrap(b);
            if (bb.getInt() != 0xCAFEBABE) throw new IllegalArgumentException("not a class");
            bb.position(8);
            int n = bb.getShort() & 0xFFFF;
            byte[] tag = new byte[n];
            int[] x = new int[n], y = new int[n];
            String[] utf = new String[n];
            Object[] val = new Object[n];
            for (int i = 1; i < n; i++) {
                int t = bb.get();
                tag[i] = (byte) t;
                switch (t) {
                    case 1: { int l = bb.getShort() & 0xFFFF; utf[i] = new String(b, bb.position(), l, StandardCharsets.UTF_8); bb.position(bb.position() + l); break; }
                    case 3: val[i] = bb.getInt(); break;
                    case 4: val[i] = bb.getFloat(); break;
                    case 5: val[i] = bb.getLong(); i++; break;
                    case 6: val[i] = bb.getDouble(); i++; break;
                    case 7: case 8: case 16: case 19: case 20: x[i] = bb.getShort() & 0xFFFF; break;
                    case 9: case 10: case 11: case 12: case 17: case 18: x[i] = bb.getShort() & 0xFFFF; y[i] = bb.getShort() & 0xFFFF; break;
                    case 15: bb.get(); x[i] = bb.getShort() & 0xFFFF; break;
                    default: throw new IllegalArgumentException("odd constant " + t);
                }
            }
            Cls c = new Cls();
            bb.getShort();
            c.name = utf[x[bb.getShort() & 0xFFFF]];
            int si = bb.getShort() & 0xFFFF;
            c.sup = si == 0 ? null : utf[x[si]];
            c.ifs = new String[bb.getShort() & 0xFFFF];
            for (int i = 0; i < c.ifs.length; i++) c.ifs[i] = utf[x[bb.getShort() & 0xFFFF]];
            for (int pass = 0; pass < 2; pass++) {
                int cnt = bb.getShort() & 0xFFFF;
                for (int m = 0; m < cnt; m++) {
                    bb.getShort();
                    String nm = utf[bb.getShort() & 0xFFFF], ds = utf[bb.getShort() & 0xFFFF];
                    c.members.add(nm + " " + ds);
                    int ac = bb.getShort() & 0xFFFF;
                    for (int a = 0; a < ac; a++) {
                        String an = utf[bb.getShort() & 0xFFFF];
                        int al = bb.getInt();
                        if (pass == 0 && "ConstantValue".equals(an)) {
                            int ci = bb.getShort(bb.position()) & 0xFFFF;
                            c.consts.put(nm, tag[ci] == 8 ? utf[x[ci]] : val[ci]);
                        }
                        bb.position(bb.position() + al);
                    }
                }
            }
            for (int i = 1; i < n; i++) {
                if (tag[i] == 7) {
                    String cn = utf[x[i]];
                    if (!cn.startsWith("[")) c.refs.add(new String[] { cn, null, null });
                } else if (tag[i] >= 9 && tag[i] <= 11) {
                    String ow = utf[x[x[i]]];
                    if (ow.startsWith("[")) continue;
                    c.refs.add(new String[] { ow, utf[x[y[i]]], utf[y[y[i]]] });
                }
            }
            return c;
        }

        static int swap_int(byte[] b, int a, int to) {
            ByteBuffer bb = ByteBuffer.wrap(b);
            bb.position(8);
            int n = bb.getShort() & 0xFFFF, k = 0;
            for (int i = 1; i < n; i++) {
                int t = bb.get();
                switch (t) {
                    case 1: bb.position(bb.position() + 2 + (bb.getShort(bb.position()) & 0xFFFF)); break;
                    case 3: if (bb.getInt(bb.position()) == a) { bb.putInt(bb.position(), to); k++; } bb.position(bb.position() + 4); break;
                    case 4: bb.position(bb.position() + 4); break;
                    case 5: case 6: bb.position(bb.position() + 8); i++; break;
                    case 7: case 8: case 16: case 19: case 20: bb.position(bb.position() + 2); break;
                    case 9: case 10: case 11: case 12: case 17: case 18: bb.position(bb.position() + 4); break;
                    case 15: bb.position(bb.position() + 3); break;
                    default: return k;
                }
            }
            return k;
        }
    }

    static Properties pins(File dir) {
        Properties p = new Properties();
        File f = new File(dir, PINS);
        if (f.isFile()) try (InputStream in = new FileInputStream(f)) { p.load(in); } catch (IOException ignored) { }
        return p;
    }
    static void save(File dir, Properties p) {
        try (OutputStream o = new FileOutputStream(new File(dir, PINS))) { p.store(o, "BTA servers made from the game while BTA hadn't put them up: made jar sha, game jar sha, base server"); }
        catch (IOException e) { System.out.println("[openhouse] couldn't save " + PINS + ": " + e.getMessage()); }
    }
}
