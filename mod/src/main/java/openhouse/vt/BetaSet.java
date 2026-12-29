package openhouse.vt;

import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Consumer;

public final class BetaSet {
    private BetaSet() { }

    static final class One { byte[] raw; BetaIn in; final List<String> log = new ArrayList<>(); byte[] out; Throwable err; final Set<One> uses = new LinkedHashSet<>(); }
    private static List<One> now;

    public static synchronized void begin(List<File> jars) {
        List<byte[]> l = new ArrayList<>();
        for (File f : jars) try { if (f.length() < 64L << 20) l.add(Files.readAllBytes(f.toPath())); } catch (IOException ignored) { }
        begin_bytes(l);
    }

    public static synchronized boolean has(byte[] jar) {
        if (now != null) for (One o : now) if (Arrays.equals(o.raw, jar)) return true;
        return false;
    }

    static Map<String, ClassNode> lib(byte[] jar) {
        Map<String, ClassNode> r = new HashMap<>();
        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (java.util.zip.ZipEntry e; (e = z.getNextEntry()) != null; ) {
                String n = e.getName();
                if (n.equals("fabric.mod.json") || n.equals("quilt.mod.json")) return new HashMap<>();
                if (!n.endsWith(".class") || n.startsWith("META-INF/")) continue;
                byte[] b = z.readAllBytes();
                ClassNode c = new ClassNode();
                new org.objectweb.asm.ClassReader(b).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                if (!n.equals(c.name + ".class") || BetaIn.server(b)) return new HashMap<>();
                r.put(c.name, c);
            }
        } catch (IOException | RuntimeException e) { return new HashMap<>(); }
        r.keySet().removeIf(n -> BetaIn.C.containsKey(n) || BetaIn.api(n) != null || !foreign(n));
        return r;
    }

    static Map<Integer, Integer> halves(List<byte[]> jars) {
        Map<Integer, Integer> r = new LinkedHashMap<>();
        for (int k = 0; k < jars.size(); k++) {
            Map<String, byte[]> h = BetaHalf.only(jars.get(k));
            if (h == null) continue;
            Set<String> m = BetaHalf.mods(h);
            for (int i = 0; i < jars.size() && !r.containsKey(k); i++) try {
                byte[] flat = i == k || BetaHalf.only(jars.get(i)) != null ? null : BetaIn.unwrap(jars.get(i));
                if (flat != null && !java.util.Collections.disjoint(BetaHalf.mods(BetaHalf.classes(flat)), m)) r.put(k, i);
            } catch (IOException ignored) { }
        }
        return r;
    }
    static byte[] join(byte[] flat, byte[] half) throws IOException {
        Map<String, byte[]> f = new LinkedHashMap<>();
        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(flat))) {
            for (java.util.zip.ZipEntry e; (e = z.getNextEntry()) != null; ) f.put(e.getName(), e.isDirectory() ? new byte[0] : z.readAllBytes());
        }
        BetaHalf.join(f, BetaHalf.only(half));
        return BetaIn.jar(f);
    }

    static Set<Integer> libs(List<byte[]> jars) {
        BetaIn.names();
        Set<Integer> r = new LinkedHashSet<>(halves(jars).keySet()), rest = new LinkedHashSet<>();
        Set<String> want = new HashSet<>();
        for (int k = 0; k < jars.size(); k++) {
            byte[] flat = BetaIn.unwrap(jars.get(k));
            if (flat == null) { rest.add(k); continue; }
            Map<String, ClassNode> m = lib(flat);
            for (ClassNode c : m.values()) want.addAll(refs(c));
            want.removeAll(m.keySet());
        }
        if (want.isEmpty()) return r;
        for (int k : rest) { Map<String, ClassNode> m = lib(jars.get(k)); if (!java.util.Collections.disjoint(m.keySet(), want)) r.add(k); }
        return r;
    }
    public static Set<File> lib_files(List<File> files) {
        List<byte[]> l = new ArrayList<>();
        List<File> f = new ArrayList<>();
        for (File x : files) try { if (x.isFile() && x.length() < 64L << 20) { l.add(Files.readAllBytes(x.toPath())); f.add(x); } } catch (IOException ignored) { }
        Set<File> r = new HashSet<>();
        for (int k : libs(l)) r.add(f.get(k));
        return r;
    }
    public static synchronized void end() { now = null; }

    public static synchronized void begin_bytes(List<byte[]> jars) {
        now = null; USED.clear();
        if (jars.size() < 2) return;
        BetaIn.names();
        List<One> all = new ArrayList<>();
        Set<Integer> libs = libs(jars);
        Map<Integer, Integer> halves = halves(jars);
        List<One> rest = new ArrayList<>();
        Set<One> joined = new HashSet<>();
        for (int k = 0; k < jars.size(); k++) try {
            byte[] b = jars.get(k), flat = libs.contains(k) ? b : BetaIn.unwrap(b);
            if (flat == null) continue;
            One o = new One();
            o.raw = b;
            if (halves.containsKey(k)) {
                String id = BetaIn.id_of(jars.get(halves.get(k)));
                o.out = BetaIn.jar(Map.of("fabric.mod.json", ("{ \"schemaVersion\": 1, \"id\": \"" + BetaTex.ns(id) + "_server\", \"version\": \"1.0.0\", \"name\": \"" + id + " (beta 1.7.3, server half)\" }").getBytes(java.nio.charset.StandardCharsets.UTF_8)));
                o.log.add("the server's half of " + id + ": it's in there now");
                rest.add(o);
                continue;
            }
            for (Map.Entry<Integer, Integer> h : halves.entrySet()) if (h.getValue() == k) { flat = join(flat, jars.get(h.getKey())); joined.add(o); }
            o.in = new BetaIn(BetaIn.id_of(flat), o.log::add);
            o.in.load(flat);
            all.add(o);
        } catch (Exception e) { System.out.println("[RUBE beta] a beta mod didn't read: " + e); }
        now = new ArrayList<>();
        for (List<One> group : groups(all)) if (group.size() > 1 || joined.contains(group.get(0))) { now.addAll(group); together(group); }
        now.addAll(rest);
    }

    static synchronized byte[] done(byte[] jar, Consumer<String> log) throws IOException {
        if (now == null) return null;
        for (One o : now) {
            if (!Arrays.equals(o.raw, jar)) continue;
            for (String s : o.log) log.accept(s);
            if (o.err != null) throw new IOException("translating " + o.in.id + " failed: " + o.err, o.err);
            return o.out;
        }
        return null;
    }

    static Set<String> refs(ClassNode c) {
        Set<String> s = new HashSet<>();
        if (c.superName != null) s.add(c.superName);
        s.addAll(c.interfaces);
        for (FieldNode f : c.fields) type(Type.getType(f.desc), s);
        for (MethodNode m : c.methods) {
            type(Type.getMethodType(m.desc), s);
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof TypeInsnNode) type(Type.getObjectType(((TypeInsnNode) i).desc), s);
                else if (i instanceof MethodInsnNode) { type(Type.getObjectType(((MethodInsnNode) i).owner), s); type(Type.getMethodType(((MethodInsnNode) i).desc), s); }
                else if (i instanceof FieldInsnNode) { type(Type.getObjectType(((FieldInsnNode) i).owner), s); type(Type.getType(((FieldInsnNode) i).desc), s); }
                else if (i instanceof LdcInsnNode && ((LdcInsnNode) i).cst instanceof Type) type((Type) ((LdcInsnNode) i).cst, s);
            }
        }
        return s;
    }
    static void type(Type t, Set<String> s) {
        switch (t.getSort()) {
            case Type.METHOD: for (Type a : t.getArgumentTypes()) type(a, s); type(t.getReturnType(), s); break;
            case Type.ARRAY: type(t.getElementType(), s); break;
            case Type.OBJECT: s.add(t.getInternalName()); break;
        }
    }

    static List<List<One>> groups(List<One> all) {
        Map<One, Set<One>> near = new LinkedHashMap<>();
        for (One o : all) near.put(o, new LinkedHashSet<>());
        Map<One, Set<String>> r = new HashMap<>();
        for (One o : all) { Set<String> s = new HashSet<>(); for (ClassNode c : o.in.mine.values()) s.addAll(refs(c)); r.put(o, s); }
        for (One a : all) for (One b : all) {
            if (a == b) continue;
            for (String n : b.in.mine.keySet()) {
                boolean both = a.in.mine.containsKey(n);

                if (both ? n.indexOf('/') >= 0 || same(a.in.mine.get(n), b.in.mine.get(n)) : r.get(a).contains(n) && fits(a.in, b.in, n)) { near.get(a).add(b); near.get(b).add(a); if (!both) a.uses.add(b); }
            }
        }
        List<List<One>> out = new ArrayList<>();
        Set<One> seen = new HashSet<>();
        for (One o : all) {
            if (seen.contains(o)) continue;
            List<One> g = new ArrayList<>();
            Deque<One> todo = new ArrayDeque<>();
            todo.add(o);
            while (!todo.isEmpty()) { One x = todo.poll(); if (seen.add(x)) { g.add(x); todo.addAll(near.get(x)); } }
            out.add(g);
        }
        return out;
    }
    static boolean same(ClassNode a, ClassNode b) { return Arrays.equals(BetaIn.write(a), BetaIn.write(b)); }

    static List<One> order(List<One> g) {
        List<One> l = new ArrayList<>(g), out = new ArrayList<>();
        l.sort(java.util.Comparator.comparing(o -> o.in.id));
        Set<One> seen = new HashSet<>();
        for (One o : l) visit(o, seen, out);
        return out;
    }
    static void visit(One o, Set<One> seen, List<One> out) {
        if (!seen.add(o)) return;
        List<One> u = new ArrayList<>(o.uses);
        u.sort(java.util.Comparator.comparing(x -> x.in.id));
        for (One x : u) visit(x, seen, out);
        out.add(o);
    }

    static void together(List<One> g) {
        List<One> l = order(g);
        BetaIn host = l.get(0).in;
        Map<String, BetaIn> first = new HashMap<>();
        for (One o : l) {
            int n = 0;
            for (java.util.Iterator<Map.Entry<String, ClassNode>> it = o.in.mine.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<String, ClassNode> e = it.next();
                BetaIn had = first.get(e.getKey());
                if (had == null) { first.put(e.getKey(), o.in); continue; }
                if (e.getKey().indexOf('/') < 0 && !same(had.mine.get(e.getKey()), e.getValue())) continue;
                it.remove(); n++;
                o.in.libs.put(e.getKey(), had);
            }
            if (n > 0) o.in.say(n + " classes another mod here ships too: that one's are used");
        }
        for (One o : l) {
            Set<String> names = new HashSet<>();
            Set<One> seen = new HashSet<>(), todo = new LinkedHashSet<>(o.uses);

            while (!todo.isEmpty()) { One x = todo.iterator().next(); todo.remove(x); if (x == o || !seen.add(x)) continue; todo.addAll(x.uses); for (String n : x.in.mine.keySet()) if (!o.in.mine.containsKey(n) && fits(o.in, x.in, n) && names.add(n)) o.in.libs.putIfAbsent(n, x.in); }
            for (BetaIn b : new HashSet<>(o.in.libs.values())) for (String n : b.mine.keySet()) if (!o.in.mine.containsKey(n) && fits(o.in, b, n)) o.in.libs.putIfAbsent(n, b);
            o.in.gone = host.gone; o.in.gone_pkg = host.pkg;
            for (ClassNode c : o.in.mine.values()) open(c);
        }
        BetaIn.GONE.set(host.gone);
        try {
            for (One o : l) try { o.in.prep(); } catch (Throwable t) { o.err = t; }
            Map<One, Map<String, byte[]>> outs = new LinkedHashMap<>();

            for (int k = l.size() - 1; k >= 0; k--) if (l.get(k).err == null) try { outs.put(l.get(k), l.get(k).in.make()); } catch (Throwable t) { l.get(k).err = t; }
            for (Map.Entry<One, Map<String, byte[]>> e : outs.entrySet()) try { e.getKey().out = BetaIn.jar(e.getValue()); } catch (IOException x) { e.getKey().err = x; }
        } finally { BetaIn.GONE.remove(); }
    }

    static void open(ClassNode c) {
        c.access = pub(c.access);
        for (MethodNode m : c.methods) m.access = pub(m.access);
        for (FieldNode f : c.fields) f.access = pub(f.access);
    }
    static int pub(int a) { return (a & Opcodes.ACC_PRIVATE) != 0 ? a : (a & ~Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC; }

    static final Map<BetaIn, Map<String, Set<String>>> USED = new java.util.IdentityHashMap<>();
    static boolean fits(BetaIn a, BetaIn b, String n) {
        if (n.indexOf('/') >= 0) return true;
        ClassNode k = b.node(n);
        if (k == null) return true;
        for (String m : USED.computeIfAbsent(a, BetaSet::used).getOrDefault(n, Set.of())) if (!there(b, k, m)) return false;
        return true;
    }

    static Map<String, Set<String>> used(BetaIn a) {
        Map<String, Set<String>> r = new HashMap<>();
        for (ClassNode c : a.mine.values()) for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) {
            if (i instanceof MethodInsnNode) { MethodInsnNode x = (MethodInsnNode) i; r.computeIfAbsent(x.owner, q -> new HashSet<>()).add(x.name.equals("<init>") ? "C " + x.desc : "M " + x.name + " " + x.desc); }
            else if (i instanceof FieldInsnNode) { FieldInsnNode x = (FieldInsnNode) i; r.computeIfAbsent(x.owner, q -> new HashSet<>()).add("F " + x.name + " " + x.desc); }
        }
        return r;
    }
    static final Set<String> OBJ = Set.of("toString", "hashCode", "equals", "getClass", "wait", "notify", "notifyAll", "clone", "finalize");

    static boolean there(BetaIn b, ClassNode k, String m) {
        String[] t = m.split(" ");
        if (t[0].equals("C")) { for (MethodNode x : k.methods) if (x.name.equals("<init>") && x.desc.equals(t[1])) return true; return false; }
        for (ClassNode c = k; c != null; ) {
            if (t[0].equals("M")) { for (MethodNode x : c.methods) if (x.name.equals(t[1]) && x.desc.equals(t[2])) return true; }
            else for (FieldNode x : c.fields) if (x.name.equals(t[1]) && x.desc.equals(t[2])) return true;
            if (!c.interfaces.isEmpty()) return true;
            if ("java/lang/Object".equals(c.superName)) return t[0].equals("M") && OBJ.contains(t[1]);
            ClassNode up = c.superName == null ? null : b.node(c.superName);
            if (up == null) return true;
            c = up;
        }
        return true;
    }

    static boolean foreign(String n) {
        for (String p : new String[] { "java/", "javax/", "sun/", "com/sun/", "org/lwjgl/", "paulscode/", "com/jcraft/", "net/minecraft/", "org/w3c/", "org/xml/", "argo/", "openhouse/", "org/objectweb/", "rubeb/" }) if (n.startsWith(p)) return false;
        return BetaIn.res_cp(n) == null;
    }
    static Map<String, String> known;

    public static synchronized String whose(String cls) {
        if (known == null) {
            known = new TreeMap<>(java.util.Comparator.comparingInt(String::length).reversed().thenComparing(x -> x));
            try (InputStream in = BetaSet.class.getResourceAsStream("/openhouse/beta/libs.txt")) {
                if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) { int i = l.indexOf(' '); if (i > 0 && !l.startsWith("#")) known.put(l.substring(0, i), l.substring(i + 1).trim()); }
            } catch (IOException ignored) { }
        }
        String n = cls.replace('.', '/');
        if (n.startsWith("rubeb/")) n = n.substring(n.indexOf('/', 6) + 1);
        for (Map.Entry<String, String> e : known.entrySet()) if (e.getKey().endsWith("/") ? n.startsWith(e.getKey()) : n.equals(e.getKey())) return e.getValue();
        return n.replace('/', '.');
    }

    static String lib_of(byte[] c) {
        String n = new org.objectweb.asm.ClassReader(c).getClassName();
        if (n.indexOf('/') >= 0 || BetaIn.api(n) != null) return null;
        whose(n);
        return known.get(n);
    }
    static void needs(BetaIn b) {
        if (b.absent.isEmpty()) return;
        Map<String, Integer> by = new TreeMap<>();
        for (String n : b.absent) by.merge(whose(n), 1, Integer::sum);
        StringBuilder s = new StringBuilder();
        int k = 0;
        for (Map.Entry<String, Integer> e : by.entrySet()) { if (k++ == 6) { s.append(" and ").append(by.size() - 6).append(" more"); break; } s.append(k > 1 ? ", " : "").append(e.getKey()).append(e.getValue() > 1 ? " (" + e.getValue() + " classes)" : ""); }
        b.say("uses another mod that isn't here: " + s + ". what needs it won't work without it");
    }

    static Set<String> sheets(BetaIn b) {
        Set<String> s = new HashSet<>();
        Set<BetaIn> all = new LinkedHashSet<>();
        all.add(b);
        if (now != null) for (One o : now) all.add(o.in);
        for (BetaIn x : all) for (ClassNode c : x.mine.values()) for (MethodNode m : c.methods) {
            if (!m.name.equals("getTextureFile") || !m.desc.equals("()Ljava/lang/String;")) continue;
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof LdcInsnNode && ((LdcInsnNode) i).cst instanceof String) s.add((String) ((LdcInsnNode) i).cst);
                else if (i instanceof FieldInsnNode) for (BetaIn y : all) for (ClassNode k : y.mine.values()) {
                    FieldInsnNode f = (FieldInsnNode) i;
                    if (!f.owner.equals(k.name) && !f.owner.equals(y.cls(k.name))) continue;
                    for (FieldNode v : k.fields) if (v.name.equals(f.name) && v.value instanceof String) s.add((String) v.value);
                    for (MethodNode w : k.methods) for (AbstractInsnNode j : w.instructions)
                        if (j.getOpcode() == Opcodes.PUTSTATIC && ((FieldInsnNode) j).name.equals(f.name) && j.getPrevious() instanceof LdcInsnNode && ((LdcInsnNode) j.getPrevious()).cst instanceof String) s.add((String) ((LdcInsnNode) j.getPrevious()).cst);
                }
            }
        }
        return s;
    }

    static boolean cut(String path, byte[] png, String to, Map<String, byte[]> out) {
        try {
            java.awt.image.BufferedImage im = read(png);
            if (im == null || im.getWidth() != im.getHeight() || im.getWidth() < 256 || im.getWidth() % 16 != 0) return false;
            int n = im.getWidth() / 16;
            for (int k = 0; k < 256; k++) {
                java.awt.image.BufferedImage c = new java.awt.image.BufferedImage(n, n, java.awt.image.BufferedImage.TYPE_INT_ARGB);
                boolean any = false;
                for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) { int p = im.getRGB(k % 16 * n + x, k / 16 * n + y); any |= p >>> 24 != 0; c.setRGB(x, y, p); }
                if (!any) continue;
                java.io.ByteArrayOutputStream o = new java.io.ByteArrayOutputStream();
                try (javax.imageio.stream.ImageOutputStream s = new javax.imageio.stream.MemoryCacheImageOutputStream(o)) { javax.imageio.ImageIO.write(c, "png", s); }
                out.put(to + BetaTex.cell(path, k) + ".png", o.toByteArray());
            }
            return true;
        } catch (IOException | RuntimeException e) { return false; }
    }
    static java.awt.image.BufferedImage read(byte[] png) throws IOException {
        return javax.imageio.ImageIO.read(new javax.imageio.stream.MemoryCacheImageInputStream(new java.io.ByteArrayInputStream(png)));
    }

    static void forge_names(Map<String, String> m, Map<String, String> f, Map<String, String> fd) {
        try (InputStream in = BetaSet.class.getResourceAsStream("/openhouse/beta/forge-names.txt")) {
            if (in == null) return;
            for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length < 4 || l.startsWith("#")) continue;
                if (t[0].equals("M")) m.put(t[1] + " " + t[2] + " " + t[3], t[2]);
                else { f.put(t[1] + " " + t[2], t[2]); fd.put(t[1] + " " + t[2], t[3]); }
            }
        } catch (IOException ignored) { }
    }
}
