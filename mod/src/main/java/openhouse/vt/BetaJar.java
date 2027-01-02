package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.lang.ref.SoftReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

final class BetaJar {
    static final String RUN = BetaIn.RT + "jar/JarRun", OBJ = "java/lang/Object";
    final BetaIn b;
    final Map<String, ClassNode> cls = new LinkedHashMap<>(), mirror = new HashMap<>();

    final Map<String, MethodNode> add_m = new LinkedHashMap<>();
    final Map<String, FieldNode> add_f = new LinkedHashMap<>();
    final Set<String> edits = new java.util.LinkedHashSet<>(), targets = new TreeSet<>();
    int want, done;
    final List<String[]> tally = new ArrayList<>();
    final Map<String, Integer> why = new TreeMap<>();

    BetaJar(BetaIn b) { this.b = b; }

    static final class V { int[] key, at; String cls, name, desc; int n; final List<Set<Integer>> more = new ArrayList<>(), less = new ArrayList<>(); }
    static final class Sh { String heir; final Map<String, V> v = new HashMap<>(); final Set<String> loaders = new HashSet<>(); }
    private static SoftReference<Map<String, Sh>> SHAPES;
    static synchronized Map<String, Sh> shapes() {
        Map<String, Sh> r = SHAPES == null ? null : SHAPES.get();
        if (r != null) return r;
        r = new HashMap<>();
        try (InputStream in = BetaJar.class.getResourceAsStream("/openhouse/beta/shapes.txt")) {
            Sh s = null;
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                switch (t[0]) {
                    case "K": s = new Sh(); s.heir = t[2]; r.put(t[1], s); break;
                    case "A": s.loaders.add(t[1] + " " + t[2]); break;
                    case "L": { V v = s.v.get(t[1] + " " + t[2]); v.more.add(hexes(t[3])); v.less.add(hexes(t[4])); break; }
                    case "V": {
                        V v = new V();
                        if (!t[4].equals("-")) { v.cls = t[3]; v.name = t[4]; v.desc = t[5]; }
                        v.n = Integer.parseInt(t[6]);
                        String[] k = t.length > 7 ? t[7].split(",") : new String[0];
                        v.key = new int[k.length]; v.at = new int[k.length];
                        for (int i = 0; i < k.length; i++) {
                            int c = k[i].indexOf(':');
                            v.key[i] = Integer.parseUnsignedInt(c < 0 ? k[i] : k[i].substring(0, c), 16);
                            v.at[i] = c < 0 ? -1 : Integer.parseInt(k[i].substring(c + 1), 16);
                        }
                        s.v.put(t[1] + " " + t[2], v);
                    }
                }
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
        SHAPES = new SoftReference<>(r);
        return r;
    }
    private static Set<Integer> hexes(String s) { Set<Integer> r = new HashSet<>(); if (!s.equals("-")) for (String x : s.split(",")) r.add(Integer.parseUnsignedInt(x, 16)); return r; }
    static V at(String cls, String name, String desc) { Sh s = shapes().get(cls); return s == null ? null : s.v.get(name + " " + desc); }

    static final Map<String, SoftReference<ClassNode>> CODE = new HashMap<>();
    static synchronized ClassNode code(String n) {
        SoftReference<ClassNode> r = CODE.get(n);
        ClassNode c = r == null ? null : r.get();
        if (c != null) return c;
        try (InputStream in = BetaIn.open(n)) {
            if (in == null) return null;
            c = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(c, 0);
        } catch (IOException e) { return null; }
        CODE.put(n, new SoftReference<>(c));
        return c;
    }

    static boolean games(String n, byte[] d) {
        if (n.length() > 3 && !n.equals("net/minecraft/client/Minecraft")) return false;
        BetaIn.names();
        if (!BetaIn.C.containsKey(n) && n.length() < 4) return false;
        ClassNode c = new ClassNode();
        new ClassReader(d).accept(c, ClassReader.SKIP_CODE);
        if (!c.name.equals(n) || !BetaIn.P_SUPER.getOrDefault(n, OBJ).equals(c.superName)) return false;
        int had = 0;
        for (MethodNode m : c.methods) if (BetaIn.M_ALL.contains(n + " " + m.name + " " + m.desc)) had++;
        for (FieldNode f : c.fields) if (BetaIn.F_ALL.contains(n + " " + f.name)) had++;
        return had * 2 >= size(n);
    }
    private static Map<String, Integer> SIZE;

    static synchronized int size(String n) {
        if (SIZE == null) { SIZE = new HashMap<>(); for (Set<String> s : Arrays.asList(BetaIn.M_ALL, BetaIn.F_ALL)) for (String k : s) SIZE.merge(k.substring(0, k.indexOf(' ')), 1, Integer::sum); }
        return SIZE.getOrDefault(n, 0);
    }

    static List<String> dirs(Map<String, byte[]> all) {
        Map<String, Integer> r = new TreeMap<>();
        for (Map.Entry<String, byte[]> e : all.entrySet()) {
            String n = e.getKey();
            if (!n.endsWith(".class")) continue;
            String c = n.endsWith("net/minecraft/client/Minecraft.class") ? "net/minecraft/client/Minecraft" : n.substring(n.lastIndexOf('/') + 1, n.length() - 6), d = n.substring(0, n.length() - c.length() - 6);
            try { if (games(c, e.getValue())) r.merge(d, 1, Integer::sum); } catch (RuntimeException ignored) { }
        }
        r.entrySet().removeIf(e -> e.getValue() > 500 || all.containsKey(e.getKey() + "ModLoader.class") || all.containsKey(e.getKey() + "BaseModMp.class") || all.containsKey(e.getKey() + "forge/ForgeHooks.class"));
        return new ArrayList<>(r.keySet());
    }

    static String id_of(byte[] jar) throws IOException {
        Set<String> own = new TreeSet<>(), game = new TreeSet<>();
        java.util.zip.CRC32 crc = new java.util.zip.CRC32();
        try (java.util.zip.ZipInputStream z = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(jar))) {
            for (java.util.zip.ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (!e.getName().endsWith(".class")) continue;
                byte[] d = z.readAllBytes();
                String n = new ClassReader(d).getClassName();
                boolean g = games(n, d);
                (g ? game : own).add(n);
                if (g) crc.update(d);
            }
        }
        for (String n : own) if (n.indexOf('/') < 0 && n.length() > 3 && n.indexOf('$') < 0) return n;
        for (String n : own) if (n.indexOf('/') > 0) return n.substring(0, n.indexOf('/', n.indexOf('/') + 1) < 0 ? n.length() : n.indexOf('/', n.indexOf('/') + 1)).replace('/', '_');
        return game.isEmpty() ? "mod" : mcp(game.iterator().next()) + "_" + Long.toHexString(crc.getValue());
    }

    static String simple(String n) { return n.substring(n.lastIndexOf('/') + 1); }
    static String mcp(String n) { return n.equals("net/minecraft/client/Minecraft") ? "Minecraft" : BetaIn.C.getOrDefault(n, n); }
    static Type ret(String d) { return Type.getReturnType(d); }

    static final String MC = "net/minecraft/client/Minecraft", MC_BTA = "bta/Minecraft";
    static String bta_mc(String desc) { return desc.replace("L" + MC + ";", "L" + MC_BTA + ";"); }
    static MethodNode stat(String name, String desc) { return new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name, desc, null, null); }
    static String front(String cls, String desc) { return "(L" + cls + ";" + desc.substring(1); }
    static void loads(InsnList l, int at, Type[] t) { for (Type a : t) { l.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), at)); at += a.getSize(); } }

    static void take(BetaIn b, ClassNode c) {
        if (b.jar == null) b.jar = new BetaJar(b);
        b.jar.take(c);
    }
    void take(ClassNode c) {
        cls.put(c.name, c);
        Sh s = shapes().get(c.name);
        for (MethodNode m : c.methods) {
            String k = m.name + " " + m.desc;
            if (BetaIn.M_ALL.contains(c.name + " " + k) || m.name.startsWith("<") || s != null && s.loaders.contains(k)) continue;
            if (over(c, m) == null) add_m.put(c.name + " " + k, m);
        }
        for (FieldNode f : c.fields) if (!BetaIn.F_ALL.contains(c.name + " " + f.name) && !(s != null && s.loaders.contains(f.name + " -"))) add_f.put(c.name + " " + f.name, f);
        ClassNode m = new ClassNode();
        m.version = Opcodes.V1_5; m.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER; m.name = "Jar_" + b.id + "_" + simple(c.name); m.superName = OBJ;
        mirror.put(c.name, m);
        b.mine.put(m.name, m);
        BetaPop.take(b, c);
    }

    static String over(ClassNode c, MethodNode m) {
        if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0) return null;
        for (String k = BetaIn.P_SUPER.get(c.name); k != null; k = BetaIn.P_SUPER.get(k)) {
            if (BetaIn.M_ALL.contains(k + " " + m.name + " " + m.desc)) return k;
            for (String i : BetaIn.P_IFS.getOrDefault(k, Collections.emptyList())) if (BetaIn.M_ALL.contains(i + " " + m.name + " " + m.desc)) return i;
        }
        return null;
    }

    ClassNode hooks(ClassNode m) {
        if (!starts.contains(m.name)) return m;
        return side.computeIfAbsent(m.name, k -> {
            ClassNode h = new ClassNode();
            h.version = m.version; h.access = m.access; h.name = m.name + "_h"; h.superName = OBJ;

            b.mine.putIfAbsent(h.name, h);
            return h;
        });
    }
    final Map<String, ClassNode> side = new LinkedHashMap<>();

    static String heir(String n) { Sh s = shapes().get(n); return s == null || BetaIn.res(s.heir) == null ? null : s.heir; }

    boolean plain(String n) { String h = heir(n); return h != null && BetaIn.sub(h, b.cls(n)); }

    static void prep(BetaIn b) {
        List<BetaJar> all = new ArrayList<>();
        if (b.jar != null) all.add(b.jar);
        for (BetaIn x : new HashSet<>(b.libs.values())) if (x.jar != null && x.jar != b.jar) { all.add(x.jar); for (ClassNode m : x.jar.mirror.values()) b.libs.put(m.name, x); }
        if (all.isEmpty()) return;
        if (b.jar != null) for (ClassNode c : b.jar.cls.values()) try { b.jar.carry(c); } catch (RuntimeException e) { b.say("jar: the edits of " + mcp(c.name) + " broke: " + e + " at " + (e.getStackTrace().length > 0 ? e.getStackTrace()[0] : "?")); }
        if (b.jar != null) { for (ClassNode h : b.jar.side.values()) b.mine.put(h.name, h); BetaSub.go(b.jar); }
        for (ClassNode c : b.mine.values()) for (MethodNode m : c.methods) uses(b, c, m, all);
    }

    void carry(ClassNode c) {
        int d = done, w = want;
        carry_(c);
        String h = heir(c.name);
        d = done - d; w = want - w;
        for (int i = 0; i < w; i++) tally.add(new String[] { i < d ? "+" : "-", mcp(c.name) + ".#" + (tally.size() + 1), h == null ? "" : h });
    }
    void carry_(ClassNode c) {
        ClassNode m = mirror.get(c.name);
        String heir = heir(c.name);
        Sh s = shapes().get(c.name);
        for (MethodNode x : c.methods) {
            String k = c.name + " " + x.name + " " + x.desc;
            if (add_m.containsKey(k)) added(c, m, x, heir);
            else if (!BetaIn.M_ALL.contains(k) && !x.name.startsWith("<") && !(s != null && s.loaders.contains(x.name + " " + x.desc))) override(c, m, x, heir, over(c, x));
        }
        for (FieldNode f : c.fields) if (add_f.containsKey(c.name + " " + f.name)) added(c, m, f, heir);
        MethodNode ci = null;
        for (MethodNode x : c.methods) if (x.name.equals("<clinit>")) ci = x;
        if (ci != null) statics(c, m, ci);
        for (MethodNode x : c.methods) if (x.name.equals("<init>") && !BetaIn.M_ALL.contains(c.name + " <init> " + x.desc)) {
            MethodNode r = made(c, x);
            if (r != null) m.methods.add(r);
        }
        boolean book = BOOK.contains(mcp(c.name));
        for (MethodNode x : c.methods) if (book && x.name.equals("<init>") && x.desc.equals("()V") || into_book(x)) {
            MethodNode r = rest(c, x, "book$", front(c.name, x.desc), Collections.emptySet());
            if (r != null) { m.methods.add(r); starts.add(m.name); if (!book) self(c, m); }
        }
        String dim = VEINS.get(mcp(c.name));
        if (dim != null) for (MethodNode x : c.methods) if (x.desc.endsWith(";II)V") && x.desc.startsWith("(L") && "IChunkProvider".equals(BetaIn.C.get(x.desc.substring(2, x.desc.length() - 5)))) {
            MethodNode r = BetaVeins.of(b, c, x, y -> fail(mcp(c.name) + ".populate (some of what it places)", y));
            if (r != null) { r.name = dim; m.methods.add(r); starts.add(m.name); }
        }
        if (heir == null) { if ((s == null || s.heir.equals("-")) && !b.mine.containsKey(BetaPop.name(b, c))) b.say("jar: bta has no class for " + mcp(c.name) + ", the edits in it are left out"); return; }
        List<String> had = BetaIn.P_IFS.getOrDefault(c.name, Collections.emptyList());
        for (String i : c.interfaces) if (!had.contains(i) && b.has(i)) {
            edit(heir, "I", b.cls(i));
            for (MethodNode im : b.node(i).methods) alias(c, im, heir);
        }
        for (MethodNode x : c.methods) {
            V v = s.v.get(x.name + " " + x.desc);
            if (v != null && v.key.length > 0 && !x.name.equals("<clinit>") && !(book && x.name.equals("<init>"))) new BetaJarCode(this, c, x, v, heir).go();
        }
    }

    void edit(String target, String... t) { targets.add(target); edits.add(t[0] + "\t" + target + "\t" + String.join("\t", Arrays.asList(t).subList(1, t.length))); }
    void fail(String what, String y) { why.merge(y, 1, Integer::sum); b.say("jar: " + what + " not carried: " + y); }

    void added(ClassNode c, ClassNode m, MethodNode x, String heir) {
        if ((x.access & Opcodes.ACC_ABSTRACT) != 0) return;
        if ((x.access & Opcodes.ACC_STATIC) != 0) { m.methods.add(copy(c, x, x.name, x.desc)); return; }
        String d = front(c.name, x.desc);
        m.methods.add(copy(c, x, "do$" + x.name, d));
        MethodNode k = stat("call$" + x.name, d);
        InsnList l = k.instructions;
        if (heir != null && plain(c.name)) {
            l.add(new VarInsnNode(Opcodes.ALOAD, 0)); l.add(new TypeInsnNode(Opcodes.CHECKCAST, heir));
            loads(l, 1, Type.getArgumentTypes(x.desc));
            l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, heir, b.id + "$" + x.name, x.desc, false));
            edit(heir, "M", b.id + "$" + x.name, b.map_desc(x.desc), b.cls(m.name), "do$" + x.name, b.map_desc(d));
        } else { loads(l, 0, Type.getArgumentTypes(d)); l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, m.name, "do$" + x.name, d, false)); }
        l.add(new InsnNode(ret(d).getOpcode(Opcodes.IRETURN)));
        m.methods.add(k);
    }

    void alias(ClassNode c, MethodNode im, String heir) {
        for (MethodNode x : c.methods) if (x.name.equals(im.name) && x.desc.equals(im.desc) && add_m.containsKey(c.name + " " + x.name + " " + x.desc) && plain(c.name)) {
            String d = front(c.name, x.desc);
            edit(heir, "M", x.name, b.map_desc(x.desc), b.cls(mirror.get(c.name).name), "call$" + x.name, b.map_desc(d));
        }
    }
    void added(ClassNode c, ClassNode m, FieldNode f, String heir) {
        if ((f.access & Opcodes.ACC_STATIC) != 0) { m.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, f.name, f.desc, null, f.value)); return; }
        Type t = Type.getType(f.desc);
        MethodNode g = stat("get$" + f.name, "(L" + c.name + ";)" + f.desc), s = stat("set$" + f.name, "(L" + c.name + ";" + f.desc + ")V");
        InsnList gl = g.instructions, sl = s.instructions;
        gl.add(new VarInsnNode(Opcodes.ALOAD, 0)); sl.add(new VarInsnNode(Opcodes.ALOAD, 0));
        if (heir != null && plain(c.name)) {
            String n = b.id + "$" + f.name;
            edit(heir, "F", n, b.map_desc(f.desc));
            gl.add(new TypeInsnNode(Opcodes.CHECKCAST, heir)); sl.add(new TypeInsnNode(Opcodes.CHECKCAST, heir));
            gl.add(new FieldInsnNode(Opcodes.GETFIELD, heir, n, f.desc));
            sl.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), 1));
            sl.add(new FieldInsnNode(Opcodes.PUTFIELD, heir, n, f.desc));
        } else {

            gl.add(new LdcInsnNode(m.name + "." + f.name)); sl.add(new LdcInsnNode(m.name + "." + f.name));
            gl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "get", "(Ljava/lang/Object;Ljava/lang/String;)Ljava/lang/Object;", false));
            unbox(gl, t);
            sl.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), 1)); box(sl, t);
            sl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "set", "(Ljava/lang/Object;Ljava/lang/String;Ljava/lang/Object;)V", false));
        }
        gl.add(new InsnNode(t.getOpcode(Opcodes.IRETURN))); sl.add(new InsnNode(Opcodes.RETURN));
        m.methods.add(g); m.methods.add(s);
    }

    void statics(ClassNode c, ClassNode m, MethodNode ci) {
        Set<String> mine = new HashSet<>();
        for (FieldNode f : c.fields) if ((f.access & Opcodes.ACC_STATIC) != 0 && add_f.containsKey(c.name + " " + f.name)) mine.add("P " + c.name + "." + f.name);
        boolean first = mcp(c.name).equals("Block") || mcp(c.name).equals("Item");
        if (mine.isEmpty() && !first) return;
        MethodNode r = rest(c, ci, "<clinit>", "()V", mine);
        if (r == null) return;

        r.name = "statics$"; r.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
        for (FieldNode f : m.fields) f.access &= ~Opcodes.ACC_FINAL;
        m.methods.add(r);
        MethodNode s = new MethodNode(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        s.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(Type.getObjectType(m.name)));
        s.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "statics", "(Ljava/lang/Class;)V", false));
        s.instructions.add(new InsnNode(Opcodes.RETURN));
        m.methods.add(s);
        if (first) starts.add(m.name);
    }

    final List<String> starts = new ArrayList<>();
    static final Map<String, String> VEINS = Map.of("ChunkProviderGenerate", "veins$", "ChunkProviderHell", "nether$");
    static final List<String> BOOK = Arrays.asList("FurnaceRecipes", "CraftingManager");

    static boolean into_book(MethodNode x) { return (x.access & Opcodes.ACC_STATIC) == 0 && x.desc.startsWith("(L") && x.desc.endsWith(";)V") && "CraftingManager".equals(BetaIn.C.get(x.desc.substring(2, x.desc.length() - 3))); }

    void self(ClassNode c, ClassNode m) {
        for (MethodNode x : c.methods) if (x.name.equals("<init>") && x.desc.equals("()V")) {
            MethodNode r = copy(c, x, "self$", front(c.name, x.desc));
            for (AbstractInsnNode i : r.instructions.toArray()) if (i.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) i).owner.equals(OBJ)) { r.instructions.insertBefore(i, new InsnNode(Opcodes.POP)); r.instructions.remove(i); break; }
            m.methods.add(r);
        }
    }
    List<String> starts() {
        List<String> l = new ArrayList<>(), first = new ArrayList<>(Arrays.asList("Block", "Item"));
        first.addAll(BOOK);
        for (Map.Entry<String, ClassNode> e : mirror.entrySet()) if (!first.contains(mcp(e.getKey()))) first.add(mcp(e.getKey()));
        for (String k : first) for (Map.Entry<String, ClassNode> e : mirror.entrySet()) if (mcp(e.getKey()).equals(k) && starts.contains(e.getValue().name)) l.add("!" + b.cls(e.getValue().name).replace('/', '.'));
        return l;
    }

    MethodNode made(ClassNode c, MethodNode x) {
        String own = b.cls(c.name);
        if (!own.startsWith(BetaIn.GAME)) return null;
        MethodNode r = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "new$", x.desc.substring(0, x.desc.length() - 1) + "L" + c.name + ";", null, null);
        x.accept(r);
        r.localVariables = null; r.visibleAnnotations = null; r.invisibleAnnotations = null;
        InsnList l = r.instructions;
        AbstractInsnNode self = null;
        MethodInsnNode up = null;
        int fresh = 0;
        for (AbstractInsnNode i : l) {
            if (self == null && i.getOpcode() == Opcodes.ALOAD && ((VarInsnNode) i).var == 0) self = i;
            if (i.getOpcode() == Opcodes.NEW) fresh++;
            if (up == null && i.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) i).name.equals("<init>") && --fresh < 0) up = (MethodInsnNode) i;
        }
        if (self == null || up == null || BetaIn.method(own, "<init>", b.map_desc(up.desc)) == null) return null;
        for (AbstractInsnNode i : l.toArray()) {
            if (i instanceof VarInsnNode && i != self) ((VarInsnNode) i).var = ((VarInsnNode) i).var == 0 ? x.maxLocals : ((VarInsnNode) i).var - 1;
            if (i instanceof IincInsnNode) ((IincInsnNode) i).var--;
            if (i.getOpcode() == Opcodes.RETURN) { l.insertBefore(i, new VarInsnNode(Opcodes.ALOAD, x.maxLocals)); l.set(i, new InsnNode(Opcodes.ARETURN)); }
        }
        l.insertBefore(self, new TypeInsnNode(Opcodes.NEW, c.name));
        l.set(self, new InsnNode(Opcodes.DUP));
        up.owner = c.name;
        l.insert(up, new VarInsnNode(Opcodes.ASTORE, x.maxLocals));
        clean(c, l, x);
        return r;
    }

    static String maker(BetaIn b, String owner, String desc) {
        List<BetaJar> all = new ArrayList<>();
        if (b.jar != null) all.add(b.jar);
        for (BetaIn x : b.libs.values()) if (x.jar != null && !all.contains(x.jar)) all.add(x.jar);
        for (BetaJar j : all) {
            ClassNode m = j.mirror.get(owner);
            if (m != null) for (MethodNode x : m.methods) if (x.name.equals("new$") && x.desc.startsWith(desc.substring(0, desc.length() - 1))) return m.name;
        }
        return null;
    }

    MethodNode rest(ClassNode c, MethodNode x, String name, String desc, Set<String> mine) {
        List<BetaShape.Stmt> l = BetaShape.of(c, x);
        if (l == null) return null;
        V v = at(c.name, x.name, x.desc);
        Set<Integer> had = new HashSet<>();
        if (v != null) for (int k : v.key) had.add(k);
        MethodNode r = copy(c, x, name, desc);

        AbstractInsnNode[] a = x.instructions.toArray(), z = new AbstractInsnNode[a.length];
        AbstractInsnNode q = r.instructions.getFirst();
        for (int i = 0; i < a.length; i++) { if (a[i] instanceof FrameNode || a[i] instanceof LineNumberNode) continue; z[i] = q; q = q == null ? null : q.getNext(); }
        boolean[] go = vanilla(a, l, had, mine);
        int left = 0;
        for (int k = 0; k < go.length; k++) if (go[k]) { for (int i = l.get(k).at; i < l.get(k).end; i++) if (z[i] != null && z[i].getOpcode() >= 0) r.instructions.remove(z[i]); } else left++;
        if (left < 2) return null;

        if (name.equals("<clinit>")) for (int n = 0; n < go.length; n++) if (!go[n] && z[l.get(n).at] != null && a[l.get(n).end - 1].getOpcode() != Opcodes.RETURN) {
            boolean alone = true;
            for (int i = l.get(n).at; i < l.get(n).end; i++) alone &= !(a[i] instanceof VarInsnNode) && !(a[i] instanceof IincInsnNode) && !(a[i] instanceof org.objectweb.asm.tree.JumpInsnNode);
            AbstractInsnNode end = z[l.get(n).end - 1];
            if (!alone || end == null || r.instructions.indexOf(end) < 0 || r.instructions.indexOf(z[l.get(n).at]) < 0) continue;
            org.objectweb.asm.tree.LabelNode t0 = new org.objectweb.asm.tree.LabelNode(), t1 = new org.objectweb.asm.tree.LabelNode(), h = new org.objectweb.asm.tree.LabelNode(), on = new org.objectweb.asm.tree.LabelNode();
            r.instructions.insertBefore(z[l.get(n).at], t0);
            InsnList k = new InsnList();
            k.add(t1); k.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.GOTO, on)); k.add(h);
            k.add(new LdcInsnNode(b.id + ": " + mcp(c.name) + " statics"));
            k.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "oops", "(Ljava/lang/Throwable;Ljava/lang/String;)Z", false));
            k.add(new InsnNode(Opcodes.POP)); k.add(on);
            r.instructions.insert(end, k);
            r.tryCatchBlocks.add(new org.objectweb.asm.tree.TryCatchBlockNode(t0, t1, h, "java/lang/Throwable"));
        }
        return r;
    }

    static boolean[] vanilla(AbstractInsnNode[] a, List<BetaShape.Stmt> l, Set<Integer> had, Set<String> mine) {
        boolean[] go = new boolean[l.size()];
        Map<AbstractInsnNode, Integer> at = new HashMap<>();
        for (int x = 0; x < go.length; x++) {
            BetaShape.Stmt s = l.get(x);
            go[x] = (had.contains(BetaShape.key(s)) || BetaJarCode.dull(s)) && s.words.stream().noneMatch(mine::contains) && a[s.end - 1].getOpcode() != Opcodes.RETURN;
            for (int i = s.at; i < s.end; i++) at.put(a[i], x);
            for (int i = s.at - 1; i >= 0 && a[i].getOpcode() < 0; i--) at.putIfAbsent(a[i], x);
        }
        for (boolean more = true; more; ) {
            more = false;
            BitSet read = new BitSet();
            for (int x = 0; x < go.length; x++) if (!go[x]) for (int i = l.get(x).at; i < l.get(x).end; i++) {
                if (a[i] instanceof VarInsnNode && a[i].getOpcode() <= Opcodes.ALOAD) read.set(((VarInsnNode) a[i]).var);
                if (a[i] instanceof IincInsnNode) read.set(((IincInsnNode) a[i]).var);
            }
            for (int x = 0; x < go.length; x++) if (go[x]) {
                boolean stay = false;
                for (int i = l.get(x).at; i < l.get(x).end; i++) {
                    stay |= a[i] instanceof VarInsnNode && a[i].getOpcode() >= Opcodes.ISTORE && read.get(((VarInsnNode) a[i]).var) || a[i] instanceof IincInsnNode && read.get(((IincInsnNode) a[i]).var);
                    if (!(a[i] instanceof org.objectweb.asm.tree.JumpInsnNode)) continue;
                    int t = at.getOrDefault(((org.objectweb.asm.tree.JumpInsnNode) a[i]).label, go.length);
                    for (int y = Math.min(t, x); y < Math.max(t, x); y++) stay |= !go[y];
                }
                if (stay) { go[x] = false; more = true; }
            }
        }
        return go;
    }

    static final Map<String, String[]> OURS = new HashMap<>();
    static { OURS.put("EntityPlayerSP.handleKeyPress", new String[] { "beta$handleKeyPress", BetaIn.RT + "jar/BetaKeys" }); }
    boolean ours(ClassNode c, MethodNode x, String heir, String nice) {
        String[] o = OURS.get(nice);
        if (o == null || !plain(c.name)) return false;
        ClassNode m = mirror.get(c.name);
        String d = front(c.name, x.desc), n = "ours$" + x.name;
        m.methods.add(copy(c, x, n, d));
        edit(heir, "I", o[1]);
        edit(heir, "K", o[0], b.map_desc(x.desc), b.cls(m.name), n, b.map_desc(d));
        return true;
    }

    boolean drops(ClassNode c, MethodNode x, String heir) {
        String n = x.name + x.desc;
        if (heir == null || !n.equals("j()I") && !n.equals("q()V") || (x.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) return false;
        if (heir.equals(MOB) || !BetaIn.sub(heir, MOB) || !plain(c.name)) return false;
        ClassNode m = mirror.get(c.name);
        String to = "drop$" + x.name;
        m.methods.add(copy(c, x, to, front(c.name, x.desc)));
        b.drops.add((x.name.equals("j") ? "item " : "all ") + m.name + " " + to + " " + heir);
        return true;
    }
    private static final String MOB = "net/minecraft/core/entity/Mob";

    boolean override(ClassNode c, ClassNode m, MethodNode x, String heir, String p) {
        if (p == null || (x.access & Opcodes.ACC_ABSTRACT) != 0) return false;
        V v = at(p, x.name, x.desc);
        String nice = mcp(c.name) + "." + BetaIn.M.getOrDefault(p + " " + x.name + " " + x.desc, x.name);
        want++;
        if (heir == null) { fail(nice, "no class for it here"); return false; }
        if ((v == null || v.name == null) && drops(c, x, heir)) { done++; return true; }
        if (v == null || v.name == null) { fail(nice, "bta has no such method to override"); return false; }
        MethodNode up = BetaIn.method(heir, v.name, v.desc);
        if (up == null || (up.access & (Opcodes.ACC_FINAL | Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE)) != 0) { fail(nice, "bta doesn't let anyone override it"); return false; }
        Wrap w = new Wrap(c, heir, false, v.desc, x.desc);
        String bad = w.missing(reads(x));
        if (bad == null && !gives(ret(x.desc), ret(v.desc))) bad = "bta wants something else back";
        if (bad != null) { fail(nice, bad); return false; }
        String d = front(c.name, x.desc);
        m.methods.add(copy(c, x, "do$" + x.name, d));
        MethodNode k = stat("over" + edits.size() + "$" + x.name, bta_mc(w.desc("", ret(v.desc))));
        InsnList kl = k.instructions;
        int was = w.size();
        if (w.extra()) {
            push(kl, w.ht.length); kl.add(new TypeInsnNode(Opcodes.ANEWARRAY, OBJ));
            for (int i = 0; i < w.ht.length; i++) { kl.add(new InsnNode(Opcodes.DUP)); push(kl, i); kl.add(new VarInsnNode(w.ht[i].getOpcode(Opcodes.ILOAD), w.hslot[i])); box(kl, w.ht[i]); kl.add(new InsnNode(Opcodes.AASTORE)); }
            kl.add(new LdcInsnNode(v.name + v.desc)); kl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "in", "([Ljava/lang/Object;Ljava/lang/String;)[Ljava/lang/Object;", false)); kl.add(new VarInsnNode(Opcodes.ASTORE, was));
        }
        w.load(kl);
        kl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, m.name, "do$" + x.name, d, false));
        give(kl, ret(x.desc), ret(v.desc));
        if (w.extra()) { kl.add(new VarInsnNode(Opcodes.ALOAD, was)); kl.add(new LdcInsnNode(v.name + v.desc)); kl.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "out", "([Ljava/lang/Object;Ljava/lang/String;)V", false)); }
        k.instructions.add(new InsnNode(ret(v.desc).getOpcode(Opcodes.IRETURN)));
        m.methods.add(k);
        edit(heir, "O", v.name, v.desc, b.cls(m.name), k.name, w.desc("", ret(v.desc)));
        done++;
        return true;
    }

    MethodNode copy(ClassNode c, MethodNode x, String name, String desc) {
        MethodNode r = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name, desc, null, null);
        x.accept(r);
        r.localVariables = null; r.visibleAnnotations = null; r.invisibleAnnotations = null;
        clean(c, r.instructions, x);
        return r;
    }
    void clean(ClassNode c, InsnList l, MethodNode from) {
        for (AbstractInsnNode i = l.getFirst(), nx; i != null; i = nx) {
            nx = i.getNext();
            if (i instanceof FrameNode || i instanceof LineNumberNode) { l.remove(i); continue; }
            if (i.getOpcode() != Opcodes.INVOKESPECIAL) continue;
            MethodInsnNode q = (MethodInsnNode) i;
            if (q.name.equals("<init>")) continue;
            if (q.owner.equals(c.name)) { q.setOpcode(Opcodes.INVOKEVIRTUAL); continue; }
            l.set(q, new MethodInsnNode(Opcodes.INVOKESTATIC, mirror.get(c.name).name, sup(c, q, from), front(c.name, q.desc), false));
        }
    }

    final Map<String, String> sups = new HashMap<>();
    String sup(ClassNode c, MethodInsnNode q, MethodNode from) {
        boolean own = from != null && from.name.equals(q.name) && from.desc.equals(q.desc);
        String k = c.name + " " + q.name + " " + q.desc + own;
        if (sups.containsKey(k)) return sups.get(k);
        String n = "sup" + sups.size() + "$" + q.name;
        sups.put(k, n);
        MethodNode a = stat(n, front(c.name, q.desc));
        mirror.get(c.name).methods.add(a);
        String heir = heir(c.name), p = null;
        for (String u = q.owner; u != null && p == null; u = BetaIn.P_SUPER.get(u)) if (BetaIn.M_ALL.contains(u + " " + q.name + " " + q.desc)) p = u;
        V v = p == null ? null : at(p, q.name, q.desc);
        InsnList l = a.instructions;
        if (heir != null && plain(c.name) && v != null && v.name != null && BetaIn.method(heir, v.name, v.desc) != null) {
            InsnList args = new InsnList();
            if (to_bta(args, Type.getArgumentTypes(q.desc), Type.getArgumentTypes(v.desc), v.name + v.desc) && gives_back(ret(v.desc), ret(q.desc))) {
                l.add(new VarInsnNode(Opcodes.ALOAD, 0)); l.add(new TypeInsnNode(Opcodes.CHECKCAST, heir));
                l.add(args);
                l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, heir, b.id + "$" + n, v.desc, false));
                edit(heir, "S", b.id + "$" + n, v.name, v.desc, own ? "own" : "up");
                conv_back(l, ret(v.desc), ret(q.desc));
                l.add(new InsnNode(ret(q.desc).getOpcode(Opcodes.IRETURN)));
                return n;
            }
        }
        b.say("jar: super." + (p == null ? q.name : BetaIn.M.getOrDefault(p + " " + q.name + " " + q.desc, q.name)) + " in " + mcp(c.name) + " does nothing here");
        BetaIn.def_return(l, ret(q.desc));
        return n;
    }

    static void uses(BetaIn b, ClassNode c, MethodNode m, List<BetaJar> all) {
        InsnList l = m.instructions;
        for (AbstractInsnNode i = l.getFirst(), nx; i != null; i = nx) {
            nx = i.getNext();
            if (i instanceof MethodInsnNode) {
                MethodInsnNode q = (MethodInsnNode) i;
                if (q.name.equals("<init>") || q.owner.startsWith("[")) continue;
                String[] k = who(b, q.owner, q.name + " " + q.desc, all, false);
                if (k == null) continue;
                if (q.getOpcode() == Opcodes.INVOKESTATIC) { q.owner = k[0]; continue; }
                l.set(q, new MethodInsnNode(Opcodes.INVOKESTATIC, k[0], (q.getOpcode() == Opcodes.INVOKESPECIAL ? "do$" : "call$") + q.name, front(k[1], q.desc), false));
            } else if (i instanceof FieldInsnNode) {
                FieldInsnNode q = (FieldInsnNode) i;
                String[] k = who(b, q.owner, q.name, all, true);
                if (k == null) continue;
                if (q.getOpcode() == Opcodes.GETSTATIC || q.getOpcode() == Opcodes.PUTSTATIC) { q.owner = k[0]; continue; }
                boolean get = q.getOpcode() == Opcodes.GETFIELD;
                l.set(q, new MethodInsnNode(Opcodes.INVOKESTATIC, k[0], (get ? "get$" : "set$") + q.name, get ? "(L" + k[1] + ";)" + q.desc : "(L" + k[1] + ";" + q.desc + ")V", false));
            }
        }
    }

    static String[] who(BetaIn b, String owner, String k, List<BetaJar> all, boolean field) {
        for (String o = owner; o != null; ) {
            if (b.has(o)) {
                ClassNode n = b.node(o);
                if (field) { for (FieldNode f : n.fields) if (f.name.equals(k)) return null; }
                else for (MethodNode x : n.methods) if ((x.name + " " + x.desc).equals(k)) return null;
                o = b.sup(n);
                continue;
            }
            for (BetaJar j : all) if ((field ? j.add_f : j.add_m).containsKey(o + " " + k)) return new String[]{ j.mirror.get(o).name, o };
            if ((field ? BetaIn.F_ALL : BetaIn.M_ALL).contains(o + " " + k)) return null;
            o = BetaIn.P_SUPER.get(o);
        }
        return null;
    }

    static final String POSC = "net/minecraft/core/world/pos/TilePosc", POS = "net/minecraft/core/world/pos/TilePos";
    static boolean num(Type t) { return t.getSort() >= Type.BOOLEAN && t.getSort() <= Type.DOUBLE; }
    static boolean ints(Type t) { return t.getSort() >= Type.BOOLEAN && t.getSort() <= Type.INT; }
    static boolean pos(Type t) { return t.getSort() == Type.OBJECT && (t.getInternalName().equals(POSC) || t.getInternalName().equals(POS)); }
    static boolean trio(Type[] t, int i) { return i + 2 < t.length && t[i].getSort() == Type.INT && t[i + 1].getSort() == Type.INT && t[i + 2].getSort() == Type.INT; }
    static void conv(InsnList l, Type from, Type to) {
        char a = ints(from) ? 'I' : from.getDescriptor().charAt(0), z = ints(to) ? 'I' : to.getDescriptor().charAt(0);
        if (a == z) return;
        String k = "IJFD";
        int[][] op = { { 0, Opcodes.I2L, Opcodes.I2F, Opcodes.I2D }, { Opcodes.L2I, 0, Opcodes.L2F, Opcodes.L2D }, { Opcodes.F2I, Opcodes.F2L, 0, Opcodes.F2D }, { Opcodes.D2I, Opcodes.D2L, Opcodes.D2F, 0 } };
        l.add(new InsnNode(op[k.indexOf(a)][k.indexOf(z)]));
    }

    static final Map<String, String> PAIR = new HashMap<>();
    static {
        String c = "net/minecraft/core/";
        for (String[] p : new String[][] { { "Block", c + "block/Block" }, { "Material", c + "block/material/Material" }, { "IInventory", c + "player/inventory/container/Container" }, { "EnumStatus", c + "enums/EnumSleepStatus" },
            { "StepSound", c + "sound/BlockSound" }, { "Chunk", c + "world/chunk/Chunk" }, { "EnumSkyBlock", c + "enums/LightLayer" }, { "ChunkCoordinates", POS }, { "MovingObjectPosition", c + "util/phys/HitResult" } }) PAIR.put(BetaIn.GAME + p[0], p[1]);
    }
    static boolean pair(String own, String bta) { String p = own.startsWith(BetaIn.GAME) ? PAIR.get(own) : null; return p != null && res_(p) && (BetaIn.sub(p, bta) || BetaIn.sub(bta, p)); }
    static boolean res_(String n) { return BetaIn.res(n) != null; }

    String way(Type h, Type t) {
        if (num(h) && num(t)) return (h.getSort() == Type.BOOLEAN) == (t.getSort() == Type.BOOLEAN) ? "" : null;
        if (h.getSort() < Type.ARRAY || t.getSort() < Type.ARRAY) return null;
        Type m = Type.getType(b.map_desc(t.getDescriptor()));
        if (h.equals(m)) return "";
        if (h.getSort() == Type.ARRAY || m.getSort() == Type.ARRAY) return null;
        String a = h.getInternalName(), z = m.getInternalName();
        if (BetaIn.sub(a, z)) return "";
        if (z.equals(BetaIn.GAME + "Minecraft") && a.equals("net/minecraft/client/Minecraft")) return RUN + ".mc(Ljava/lang/Object;)Ljava/lang/Object;";
        if (BetaIn.sub(z, BetaIn.GAME + "Block") && (a.equals("net/minecraft/core/block/Block") || BetaIn.sub(a, "net/minecraft/core/block/BlockLogic"))) return RUN + ".block(Ljava/lang/Object;)Ljava/lang/Object;";
        if (pair(z, a)) return RUN + ".beta(Ljava/lang/Object;)Ljava/lang/Object;";
        ClassNode o = z.startsWith(BetaIn.GAME) ? BetaIn.res(z) : null;
        if (o != null) for (MethodNode x : o.methods) if (x.name.equals("of") && (x.access & Opcodes.ACC_STATIC) != 0 && ret(x.desc).equals(m)) {
            Type[] p = Type.getArgumentTypes(x.desc);
            if (p.length == 1 && p[0].getSort() == Type.OBJECT && BetaIn.sub(a, p[0].getInternalName())) return z + ".of" + x.desc;
        }

        return BetaIn.sub(z, a) && !z.startsWith(BetaIn.RT) ? "cast" : null;
    }
    static void cross(InsnList l, String way, Type h, Type t) {
        if (num(h)) { conv(l, h, t); return; }
        if (way.indexOf('(') > 0) { int p = way.indexOf('('), d = way.lastIndexOf('.', p); l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, way.substring(0, d), way.substring(d + 1, p), way.substring(p), false)); }
        if (!way.isEmpty()) l.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getInternalName()));
    }

    boolean gives(Type t, Type h) {
        if (h.getSort() == Type.VOID || t.getSort() == Type.VOID) return t.getSort() == h.getSort();
        if (num(t) || num(h)) return num(t) && num(h);
        Type m = Type.getType(b.map_desc(t.getDescriptor()));
        return m.equals(h) || m.getSort() == Type.OBJECT && h.getSort() == Type.OBJECT && (BetaIn.sub(m.getInternalName(), h.getInternalName()) || pair(m.getInternalName(), h.getInternalName()));
    }
    void give(InsnList l, Type t, Type h) {
        if (num(h)) { conv(l, t, h); return; }
        if (h.getSort() != Type.OBJECT || !pair(Type.getType(b.map_desc(t.getDescriptor())).getInternalName(), h.getInternalName())) return;
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "bta", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        l.add(new TypeInsnNode(Opcodes.CHECKCAST, h.getInternalName()));
    }
    boolean gives_back(Type h, Type t) { return t.getSort() == Type.VOID || h.getSort() != Type.VOID && way(h, t) != null; }
    void conv_back(InsnList l, Type h, Type t) {
        if (t.getSort() == Type.VOID) { if (h.getSort() != Type.VOID) l.add(new InsnNode(h.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP)); return; }
        cross(l, way(h, t), h, t);
    }

    boolean to_bta(InsnList l, Type[] bt, Type[] ht, String key) {
        int[] slot = new int[bt.length];
        for (int i = 0, s = 1; i < bt.length; i++) { slot[i] = s; s += bt[i].getSize(); }
        boolean[] used = new boolean[bt.length];
        for (int j = 0; j < ht.length; j++) {
            Type h = ht[j];
            int k = -1;
            for (int i = 0; i < bt.length && k < 0; i++) if (!used[i] && (pos(h) ? trio(bt, i) && !used[i + 1] : num(h) == num(bt[i]) && gives(bt[i], h))) k = i;
            if (k < 0) {
                l.add(new LdcInsnNode(key)); push(l, j); l.add(new LdcInsnNode(h.getSort() == Type.OBJECT ? h.getInternalName() : h.getDescriptor()));
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "arg", "(Ljava/lang/String;ILjava/lang/String;)Ljava/lang/Object;", false));
                unbox(l, h);
                continue;
            }
            used[k] = true;
            if (pos(h)) {
                used[k + 1] = used[k + 2] = true;
                l.add(new TypeInsnNode(Opcodes.NEW, POS)); l.add(new InsnNode(Opcodes.DUP));
                for (int q = 0; q < 3; q++) l.add(new VarInsnNode(Opcodes.ILOAD, slot[k + q]));
                l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, POS, "<init>", "(III)V", false));
            } else { l.add(new VarInsnNode(bt[k].getOpcode(Opcodes.ILOAD), slot[k])); give(l, bt[k], h); }
        }
        for (boolean u : used) if (!u) return false;
        return true;
    }
    static void push(InsnList l, int n) { l.add(new org.objectweb.asm.tree.IntInsnNode(Opcodes.BIPUSH, n)); }
    static void box(InsnList l, Type t) {
        if (t.getSort() >= Type.ARRAY) return;
        String o = ints(t) ? "Integer" : t.getSort() == Type.LONG ? "Long" : t.getSort() == Type.FLOAT ? "Float" : "Double";
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/" + o, "valueOf", "(" + (ints(t) ? "I" : t.getDescriptor()) + ")Ljava/lang/" + o + ";", false));
    }
    static void unbox(InsnList l, Type t) {
        if (t.getSort() >= Type.ARRAY) { l.add(new TypeInsnNode(Opcodes.CHECKCAST, t.getInternalName())); return; }
        String d = ints(t) ? "I" : t.getDescriptor();
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "un" + d.toLowerCase(Locale.ROOT), "(Ljava/lang/Object;)" + d, false));
    }

    final class Wrap {
        final ClassNode c; final String heir, self;
        final boolean stat;
        final Type[] bt, ht;
        final int[] from, part, hslot, bslot;
        final String[] way;
        Wrap(ClassNode c, String heir, boolean stat, String hdesc, String desc) {
            this.c = c; this.heir = heir; this.stat = stat;
            bt = Type.getArgumentTypes(desc); ht = Type.getArgumentTypes(hdesc);
            from = new int[bt.length]; part = new int[bt.length]; way = new String[bt.length]; hslot = new int[ht.length]; bslot = new int[bt.length];
            for (int i = 0, s = stat ? 0 : 1; i < ht.length; i++) { hslot[i] = s; s += ht[i].getSize(); }
            for (int i = 0, s = stat ? 0 : 1; i < bt.length; i++) { bslot[i] = s; s += bt[i].getSize(); }
            Arrays.fill(from, -1); Arrays.fill(part, -1);
            boolean[] used = new boolean[ht.length];
            for (int i = 0; i < bt.length; i++) {
                int k = -1;
                for (int j = 0; j < ht.length && k < 0 && trio(bt, i); j++) if (!used[j] && pos(ht[j])) k = j;
                if (k >= 0) { used[k] = true; for (int q = 0; q < 3; q++) { from[i + q] = k; part[i + q] = q; way[i + q] = ""; } i += 2; continue; }
                for (int j = 0; j < ht.length; j++) { String w = used[j] ? null : way(ht[j], bt[i]); if (w != null) { used[j] = true; from[i] = j; way[i] = w; break; } }
            }
            self = stat ? null : plain(c.name) ? "" : way(Type.getObjectType(heir), Type.getObjectType(c.name));
        }

        String missing(BitSet reads) {
            for (int i = 0; i < bt.length; i++) if (reads.get(bslot[i]) && from[i] < 0) return "bta's has no " + (bt[i].getSort() == Type.OBJECT ? mcp(bt[i].getInternalName()) : bt[i].getClassName()) + " there";
            return null;
        }

        String desc(String more, Type r) {
            StringBuilder s = new StringBuilder("(");
            if (!stat) s.append("L").append(heir).append(";");
            for (Type t : ht) s.append(t.getDescriptor());
            return s.toString().replace("Lnet/minecraft/client/Minecraft;", "L" + OBJ + ";") + more + ")" + r.getDescriptor();
        }
        boolean extra() { java.util.Set<Integer> s = new HashSet<>(); for (int f : from) if (f >= 0) s.add(f); return s.size() < ht.length; }
        int size() { int s = stat ? 0 : 1; for (Type t : ht) s += t.getSize(); return s; }
        void load(InsnList l) {
            if (!stat) {
                if (self == null) l.add(new InsnNode(Opcodes.ACONST_NULL));
                else { l.add(new VarInsnNode(Opcodes.ALOAD, 0)); cross(l, self, Type.getObjectType(heir), Type.getObjectType(c.name)); }
            }
            for (int i = 0; i < bt.length; i++) {
                if (from[i] < 0) { BetaIn.def_value(l, bt[i]); continue; }
                Type h = ht[from[i]];
                l.add(new VarInsnNode(h.getOpcode(Opcodes.ILOAD), hslot[from[i]]));
                if (part[i] >= 0) l.add(new MethodInsnNode(Opcodes.INVOKEINTERFACE, POSC, part[i] == 0 ? "x" : part[i] == 1 ? "y" : "z", "()I", true));
                else cross(l, way[i], h, bt[i]);
            }
        }
    }
    static BitSet reads(MethodNode m) {
        BitSet r = new BitSet();
        for (AbstractInsnNode i : m.instructions) if (i instanceof VarInsnNode && i.getOpcode() <= Opcodes.ALOAD) r.set(((VarInsnNode) i).var); else if (i instanceof IincInsnNode) r.set(((IincInsnNode) i).var);
        return r;
    }

    void out(Map<String, byte[]> out) {
        if (b.papi) papi();
        if (want + edits.size() == 0) return;
        if (want > 0) b.say("jar: " + done + " of " + want + " edits to the game's classes carried" + (why.isEmpty() ? "" : " (left out: " + why + ")"));
        if (edits.isEmpty()) return;
        out.put("openhouse_jar/" + b.id + ".edits", (String.join("\n", edits) + "\n").getBytes(StandardCharsets.UTF_8));
        StringBuilder both = new StringBuilder(), client = new StringBuilder();
        int n = 0;
        for (String t : targets) {
            ClassNode m = new ClassNode();
            m.version = Opcodes.V1_8; m.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | Opcodes.ACC_SUPER; m.name = b.pkg + "mix/M" + n; m.superName = OBJ;
            org.objectweb.asm.tree.AnnotationNode a = new org.objectweb.asm.tree.AnnotationNode("Lorg/spongepowered/asm/mixin/Mixin;");
            a.values = new ArrayList<>(Arrays.asList("targets", new ArrayList<>(Collections.singletonList(t.replace('/', '.'))), "remap", false));
            m.invisibleAnnotations = new ArrayList<>(Collections.singletonList(a));
            out.put(m.name + ".class", BetaIn.write(m));
            StringBuilder s = t.startsWith("net/minecraft/client/") ? client : both;
            s.append(s.length() == 0 ? "" : ", ").append("\"M").append(n++).append('"');
        }
        out.put(json(), ("{\n  \"required\": false,\n  \"package\": \"" + b.pkg.replace('/', '.') + "mix\",\n  \"plugin\": \"" + BetaIn.RT.replace('/', '.') + "jar.JarPlugin\",\n  \"compatibilityLevel\": \"JAVA_8\",\n  \"mixins\": ["
            + both + "],\n  \"client\": [" + client + "]\n}\n").getBytes(StandardCharsets.UTF_8));
    }

    void papi() {
        try (InputStream in = BetaJar.class.getResourceAsStream("/openhouse/beta/papi.edits")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) { String[] t = l.trim().split("\t"); if (BetaIn.res(t[1]) == null) continue; targets.add(t[1]); edits.add("papi " + l.trim()); }
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    String json() { return "rubeb_" + b.id + ".mixins.json"; }
}
