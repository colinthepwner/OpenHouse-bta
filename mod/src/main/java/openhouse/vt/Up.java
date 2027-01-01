package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SimpleVerifier;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public final class Up {
    static final String BLK = "net/minecraft/core/block/Block", BL = "net/minecraft/core/block/BlockLogic", ITEM = "net/minecraft/core/item/Item",
            SIDE = "net/minecraft/core/util/helper/Side", AABB = "net/minecraft/core/util/phys/AABB", WORLD = "net/minecraft/core/world/World",
            H = "openhouse/v8/Block71", HL3 = "openhouse/v8/Hl3", HB = "turniplabs/halplibe/helper/BlockBuilder", HI = "turniplabs/halplibe/helper/ItemBuilder",
            V7 = "openhouse/v7/", FX = "net/minecraft/client/entity/fx/EntityFX", ENT = "net/minecraft/core/entity/Entity";

    static final Map<String, Map<String, ClassNode>> TREES = new HashMap<>();

    static Map<String, ClassNode> G73;
    static Map<String, List<String[]>> F73;
    static InputStream t73(String n) { return Vt.BACK ? Vt.table(n) : Up.class.getResourceAsStream("/openhouse/v8/g7" + n + ".txt"); }
    static synchronized Map<String, ClassNode> g73() {
        if (Vt.BACK) { if (Vt.G8.isEmpty()) Vt.load_g8_table(); return Vt.G8; }
        if (G73 == null) { G73 = new HashMap<>(); try (InputStream in = t73("tree")) { Vt.load_tree(in, G73); } catch (IOException ignored) { } }
        return G73;
    }
    static synchronized List<String[]> f73(String o) {
        if (Vt.BACK) return Vt.g8_fields(o);
        if (F73 == null) {
            F73 = new HashMap<>();
            try (InputStream in = t73("fields")) {
                if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                    String[] t = l.trim().split(" ");
                    List<String[]> fs = new ArrayList<>();
                    for (int i = 1; i < t.length; i++) { String[] q = t[i].split(":"); if (q.length >= 2) fs.add(new String[] { q[0], q[1], q.length > 2 ? "s" : "" }); }
                    F73.put(t[0], fs);
                }
            } catch (IOException ignored) { }
        }
        List<String[]> l = F73.get(o);
        ClassNode c = l == null ? g73().get(o) : null;
        if (c != null && !c.fields.isEmpty()) {
            l = new ArrayList<>();
            for (FieldNode f : c.fields) l.add(new String[] { f.name, f.desc, (f.access & Opcodes.ACC_STATIC) != 0 ? "s" : "" });
        }
        return l;
    }
    static Set<String> M73;

    static synchronized Map<String, ClassNode> tree(String v) {
        Map<String, ClassNode> t = TREES.get(v);
        if (t != null) return t;
        t = new HashMap<>();
        try (InputStream in = Up.class.getResourceAsStream("/openhouse/v8/g" + v + "tree.txt")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) {
                    String[] p = l.split(" ");
                    if (p.length < 2) continue;
                    ClassNode c = new ClassNode();
                    c.name = p[0];
                    c.superName = p[1].equals("-") ? null : p[1];
                    for (int i = 2; i < p.length; i++) {
                        if (p[i].equals("I")) c.access |= Opcodes.ACC_INTERFACE;
                        else if (p[i].startsWith("+")) c.interfaces.add(p[i].substring(1));
                    }
                    t.put(c.name, c);
                }
            }
        } catch (IOException ignored) { }
        TREES.put(v, t);
        return t;
    }

    static synchronized Set<String> m73set() {
        if (M73 != null) return M73;
        M73 = new HashSet<>();
        try (InputStream in = t73("prints")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) { int b = l.indexOf('|'); M73.add(b < 0 ? l : l.substring(0, b)); }
            }
        } catch (IOException ignored) { }
        return M73;
    }
    static Map<String, List<String>> CTORS;
    static synchronized Map<String, List<String>> ctors73() {
        if (CTORS != null) return CTORS;
        CTORS = new HashMap<>();
        try (InputStream in = t73("3ctors")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) { int b = l.indexOf(' '); if (b > 0) CTORS.computeIfAbsent(l.substring(0, b), z -> new ArrayList<>()).add(l.substring(b + 1)); }
            }
        } catch (IOException ignored) { }
        return CTORS;
    }

    static final String DYN = "net/minecraft/client/render/dynamictexture/DynamicTexture";
    static final Map<String, String> MADE = Map.ofEntries(
            Map.entry(V7 + "BlockTile71", BL), Map.entry(V7 + "BlockRot71", "net/minecraft/core/block/BlockLogicRotatable"),
            Map.entry(V7 + "BlockTileRot71", V7 + "BlockRot71"), Map.entry(V7 + "BlockVeryRot71", "net/minecraft/core/block/BlockLogicVeryRotatable"),
            Map.entry(V7 + "Cmd71", "java/lang/Object"), Map.entry(V7 + "CmdHandler71", "java/lang/Object"), Map.entry(V7 + "CmdSender71", "java/lang/Object"),
            Map.entry(V7 + "CmdPlayer71", "java/lang/Object"), Map.entry(V7 + "CmdClient71", "java/lang/Object"), Map.entry(V7 + "CmdServer71", "java/lang/Object"),
            Map.entry(V7 + "CmdError71", "java/lang/RuntimeException"), Map.entry(V7 + "AchPage71", "java/lang/Object"), Map.entry(V7 + "Dyn71", DYN), Map.entry(V7 + "Snow71", "net/minecraft/client/render/entity/EntityRendererSprite"), Map.entry(V7 + "Color71", "java/lang/Object"));

    static boolean draws(String n) {
        if (!Live.NO_CLIENT) return false;
        while (n != null && !n.startsWith("net/minecraft/")) n = MADE.get(n);
        return n != null && n.startsWith("net/minecraft/client/");
    }
    static final Set<String> MADE_M = Set.of("getNewBlockEntity", "setDefaultDirection");
    static ClassNode node73(String n) {
        String up = MADE.get(n);
        if (up == null) return g73().get(n);
        ClassNode c = new ClassNode();
        c.name = n; c.superName = up;
        return c;
    }

    static boolean m73(String owner, String name, String desc) {
        Set<String> s = m73set();
        for (String o = owner; o != null; ) {
            if (s.contains(o + " " + name + " " + desc)) return true;
            ClassNode c = node73(o);
            o = c == null ? null : c.superName;
        }
        return false;
    }
    static boolean f73(String owner, String name, String desc) {
        for (String o = owner; o != null; ) {
            List<String[]> fs = f73(o);
            if (fs != null) for (String[] f : fs) if (f[0].equals(name) && f[1].equals(desc)) return true;
            ClassNode c = node73(o);
            o = c == null ? null : c.superName;
        }
        return false;
    }

    public static String source(byte[] jar, Predicate<String> here) throws IOException {
        Map<String, ClassNode> g = g73();
        if (g.isEmpty()) return null;
        Map<String, byte[]> files = read(jar);
        Set<String> refs = new HashSet<>();

        boolean[] old_home = new boolean[1];
        Remapper grab = new Remapper() {
            @Override public String map(String n) { refs.add(n); return n; }
            @Override public String mapFieldName(String owner, String name, String desc) {
                if ((owner.equals(BLK) || owner.equals(ITEM)) && (desc.equals("L" + BLK + ";") || desc.equals("L" + ITEM + ";")) && !f73(owner, name, desc)) old_home[0] = true;

                if ((owner.equals(BLK) || owner.equals(ITEM)) && (desc.equals("[L" + BLK + ";") || desc.equals("[L" + ITEM + ";") || desc.equals("Ljava/util/Map;")) && !f73(owner, name, desc)) old_home[0] = true;
                return name;
            }

            @Override public String mapMethodName(String owner, String name, String desc) {
                if (owner.equals(BLK) && (name.equals("<init>") && desc.startsWith("(Ljava/lang/String;I") || name.equals("getBlockByName")) && !m73(owner, name, desc)) old_home[0] = true;
                return name;
            }
        };
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;

            try { ClassReader cr = new ClassReader(e.getValue()); if (!e.getKey().equals(cr.getClassName() + ".class")) continue; cr.accept(new ClassRemapper(new ClassNode(), grab), ClassReader.SKIP_FRAMES); } catch (RuntimeException ignored) { }
        }
        String json = files.containsKey("fabric.mod.json") ? new String(files.get("fabric.mod.json"), StandardCharsets.UTF_8) : "";
        int best = 0; String v = null;
        for (String c : new String[] { "72", "71" }) {
            Map<String, ClassNode> t = tree(c);
            int n = 0;
            for (String r : refs) if (r.startsWith("net/minecraft/") && t.containsKey(r) && !g.containsKey(r) && !here.test(r)) n++;

            if (n > best || n == best && n > 0 && c.equals("71") && json.contains("7.1")) { best = n; v = c; }
        }
        if (best < 2 && old_home[0]) return json.contains("7.1") ? "71" : "72";
        return best >= 2 ? v : null;
    }

    final String v, modid;
    final Map<String, ClassNode> mine, t71;
    final Consumer<String> log;
    final Map<String, String> cls = new HashMap<>(), inv_m = new HashMap<>(), inv_f = new HashMap<>();
    final Map<String, Set<String>> inv_m_any = new HashMap<>();
    final Map<String, List<String>> mix = new HashMap<>();
    int fixed, bridged, left;
    final Set<MethodNode> made = new HashSet<>();

    final Map<String, Object[]> ADAPT = new HashMap<>();

    Up(String v, String modid, Map<String, ClassNode> mine, String ren, Consumer<String> log) {
        this.v = v; this.modid = modid; this.mine = mine; this.log = log;
        t71 = tree(v);
        cls.putAll(class_map(ren, g73()::containsKey, t71.keySet()));
        Map<String, String> fwd = new HashMap<>();
        for (String l : ren.split("\n")) { String[] t = l.trim().split(" "); if (t.length == 3 && t[0].startsWith("C")) fwd.put(t[1], t[2]); }
        for (String l : ren.split("\n")) {
            String[] t = l.trim().split(" ");
            if (t.length != 5 || !(t[0].equals("M") || t[0].equals("F"))) continue;

            if (t[1].equals(BLK) || t[4].equals(t[2])) continue;
            String o = fwd.getOrDefault(t[1], t[1]);
            if (t[0].equals("M")) { inv_m.put(o + " " + t[4] + " " + t[3], t[2]); inv_m_any.computeIfAbsent(o + " " + t[4], k -> new HashSet<>()).add(t[2]); }
            else inv_f.put(o + " " + t[4] + " " + t[3], t[2]);
        }

        try (InputStream in = Up.class.getResourceAsStream("/openhouse/v8/g" + v + "mem.txt")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                if (t.length == 8 && t[0].equals("A")) { adapt_line(t); continue; }
                if (t.length != 5) continue;
                if (t[0].equals("M")) { inv_m.putIfAbsent(t[1] + " " + t[2] + " " + t[3], t[4]); inv_m_any.computeIfAbsent(t[1] + " " + t[2], k -> new HashSet<>()).add(t[4]); }
                else inv_f.putIfAbsent(t[1] + " " + t[2] + " " + t[3], t[4]);
            }
        } catch (IOException ignored) { }
        for (String[] e : UP_M) { inv_m.putIfAbsent(e[0] + " " + e[1] + " " + e[2], e[3]); inv_m_any.computeIfAbsent(e[0] + " " + e[1], k -> new HashSet<>()).add(e[3]); }
        for (String[] e : UP_F) inv_f.putIfAbsent(e[0] + " " + e[1] + " " + e[2], e[3]);
        for (Object[] e : T71) ADAPT.put(BLK + " " + e[0] + e[1], e);
        for (Object[] e : T_ANY) ADAPT.putIfAbsent(e[0] + " " + e[1] + e[2], Arrays.copyOfRange(e, 1, e.length));
        for (ClassNode c : mine.values()) {
            List<String> ts = mix_targets(c);
            if (!ts.isEmpty()) mix.put(c.name, ts);
        }
    }

    static Map<String, String> class_map(String ren, Predicate<String> has73, Set<String> olds) {
        Map<String, String> fwd = new HashMap<>(), cls = new HashMap<>();
        Map<String, Integer> hits = new HashMap<>();
        for (String l : ren.split("\n")) {
            String[] t = l.trim().split(" ");
            if (t.length == 3 && (t[0].equals("C") || t[0].equals("C!"))) { fwd.put(t[1], t[2]); hits.merge(t[2], 1, Integer::sum); }
        }
        for (Map.Entry<String, String> e : fwd.entrySet()) {
            String n73 = e.getKey(), old = e.getValue();

            if (n73.equals(old) || has73.test(old) || hits.get(old) > 1) continue;
            cls.put(old, n73);
        }

        for (String[] o : UP_C) if (has73.test(o[1]) || MADE.containsKey(o[1]) && !draws(o[1])) cls.put(o[0], o[1]);

        String bp = "net/minecraft/core/block/Block";
        for (String o : olds) if (o.startsWith(bp) && o.indexOf('/', bp.length()) < 0 && !cls.containsKey(o) && !has73.test(o) && has73.test(bp + "Logic" + o.substring(bp.length()))) cls.put(o, bp + "Logic" + o.substring(bp.length()));
        return cls;
    }

    public static String mem_table(Map<String, ClassNode> old, Map<String, ClassNode> n73, String ren) {
        Map<String, String> cm = class_map(ren, n73::containsKey, old.keySet());
        Remapper rm = new Remapper() { @Override public String map(String n) { return cm.getOrDefault(n, n); } };
        StringBuilder out = new StringBuilder();
        for (ClassNode o : new java.util.TreeMap<>(old).values()) {
            if (!o.name.startsWith("net/minecraft/")) continue;
            ClassNode t = n73.get(cm.getOrDefault(o.name, o.name));
            if (t == null) continue;

            List<FieldNode> of = inst(o.fields), tf = inst(t.fields);
            Set<String> tnames = new HashSet<>();
            for (FieldNode f : t.fields) tnames.add(f.name + " " + f.desc);
            Map<String, String> got = new LinkedHashMap<>();

            int same = 0;
            if (of.size() == tf.size()) for (int i = 0; i < of.size(); i++) if (rm.mapDesc(of.get(i).desc).equals(tf.get(i).desc)) same++;
            boolean line_up = of.size() == tf.size() && of.size() > 0 && same * 3 >= of.size() * 2;
            if (line_up) for (int i = 0; i < of.size(); i++) {
                FieldNode a = of.get(i), b = tf.get(i);
                if (!rm.mapDesc(a.desc).equals(b.desc)) continue;
                if (!a.name.equals(b.name) && !tnames.contains(a.name + " " + rm.mapDesc(a.desc))) got.put(a.name + " " + a.desc, b.name);
            }
            else {
                Map<String, List<FieldNode>> lo = new LinkedHashMap<>(), lt = new LinkedHashMap<>();
                Set<String> onames = new HashSet<>();
                for (FieldNode f : o.fields) onames.add(f.name);
                for (FieldNode f : of) if (!tnames.contains(f.name + " " + rm.mapDesc(f.desc))) lo.computeIfAbsent(rm.mapDesc(f.desc), k -> new ArrayList<>()).add(f);
                for (FieldNode f : tf) if (!onames.contains(f.name)) lt.computeIfAbsent(f.desc, k -> new ArrayList<>()).add(f);
                for (Map.Entry<String, List<FieldNode>> e : lo.entrySet()) {
                    List<FieldNode> b = lt.get(e.getKey());
                    if (b != null && b.size() == e.getValue().size()) for (int i = 0; i < b.size(); i++) got.put(e.getValue().get(i).name + " " + e.getValue().get(i).desc, b.get(i).name);
                }
            }
            for (Map.Entry<String, String> e : got.entrySet()) out.append("F ").append(o.name).append(' ').append(e.getKey().split(" ")[0]).append(' ').append(e.getKey().split(" ")[1]).append(' ').append(e.getValue()).append('\n');

            Set<String> tm = new HashSet<>(), om = new HashSet<>();
            for (MethodNode m : t.methods) tm.add(m.name + m.desc);
            for (MethodNode m : o.methods) om.add(m.name + rm.mapMethodDesc(m.desc));
            Map<String, List<MethodNode>> left73 = new HashMap<>();
            for (MethodNode m : t.methods) if (!m.name.startsWith("<") && (m.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) == 0 && !om.contains(m.name + m.desc)) left73.computeIfAbsent(m.desc, k -> new ArrayList<>()).add(m);
            Map<String, List<MethodNode>> leftold = new HashMap<>();
            for (MethodNode m : o.methods) {
                if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_PRIVATE)) != 0) continue;
                String d = rm.mapMethodDesc(m.desc);
                if (!tm.contains(m.name + d)) leftold.computeIfAbsent(d, k -> new ArrayList<>()).add(m);
            }
            Set<MethodNode> named = new HashSet<>();
            for (Map.Entry<String, List<MethodNode>> e : leftold.entrySet()) {
                List<MethodNode> b = left73.get(e.getKey());
                if (b == null || b.size() != 1 || e.getValue().size() != 1) continue;
                MethodNode a = e.getValue().get(0), c = b.get(0);
                if ((a.access & Opcodes.ACC_STATIC) != (c.access & Opcodes.ACC_STATIC)) continue;
                double sim = Print.sim(Print.of(a), Print.of(c)), nm = Fuzzy.name(a.name, c.name);
                if (sim >= 0.55 || nm >= 0.5) { out.append("M ").append(o.name).append(' ').append(a.name).append(' ').append(a.desc).append(' ').append(c.name).append('\n'); named.add(a); }
            }

            Map<MethodNode, Object[]> picks = new LinkedHashMap<>();

            Map<MethodNode, Object[]> ren_best = new HashMap<>();
            for (List<MethodNode> l : leftold.values()) for (MethodNode a : l) {
                if (named.contains(a)) continue;
                Type[] oa = Type.getArgumentTypes(rm.mapMethodDesc(a.desc));
                Type or = Type.getReturnType(rm.mapMethodDesc(a.desc));
                MethodNode hit = null;
                int[] hmap = null;
                int n = 0, fewest = Integer.MAX_VALUE;

                for (MethodNode c : t.methods) {
                    if (!c.name.equals(a.name) || (c.access & Opcodes.ACC_STATIC) != (a.access & Opcodes.ACC_STATIC) || (c.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                    if (!Type.getReturnType(c.desc).equals(or)) continue;
                    int[] mp = place(oa, Type.getArgumentTypes(c.desc), pnames(a), pnames(c));
                    if (mp == null) continue;
                    int extra = Type.getArgumentTypes(c.desc).length - oa.length;
                    if (extra < fewest) { fewest = extra; n = 1; hit = c; hmap = mp; }
                    else if (extra == fewest) n++;
                }
                if (n == 1) { picks.put(a, new Object[] { hit, hmap }); continue; }
                if (n != 0) continue;
                for (MethodNode c : t.methods) {
                    if (c.name.equals(a.name) || c.name.startsWith("<") || om.contains(c.name + c.desc) || (c.access & Opcodes.ACC_STATIC) != (a.access & Opcodes.ACC_STATIC) || (c.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                    if (!Type.getReturnType(c.desc).equals(or) || Type.getArgumentTypes(c.desc).length - oa.length > 2) continue;

                    if (!a.name.replaceFirst("^[a-z]+", "").equalsIgnoreCase(c.name)) continue;
                    double nm = Fuzzy.name(a.name, c.name);
                    int[] mp = place(oa, Type.getArgumentTypes(c.desc), pnames(a), pnames(c));
                    if (mp == null) continue;
                    Object[] was = ren_best.get(c);
                    if (was == null || nm > (Double) was[2]) ren_best.put(c, new Object[] { a, mp, nm, false });
                    else if (nm == (Double) was[2]) was[3] = true;
                }
            }
            for (Map.Entry<MethodNode, Object[]> e : ren_best.entrySet()) {
                Object[] v = e.getValue();
                MethodNode a = (MethodNode) v[0];
                if ((Boolean) v[3] || picks.containsKey(a)) continue;

                boolean best = true;
                for (Map.Entry<MethodNode, Object[]> f : ren_best.entrySet()) if (f != e && f.getValue()[0] == a && (Double) f.getValue()[2] >= (Double) v[2]) best = false;
                if (best) picks.put(a, new Object[] { e.getKey(), v[1] });
            }
            for (Map.Entry<MethodNode, Object[]> pe : picks.entrySet()) {
                MethodNode a = pe.getKey(), hit = (MethodNode) pe.getValue()[0];
                int[] hmap = (int[]) pe.getValue()[1];

                Type[] na = Type.getArgumentTypes(hit.desc), ao = Type.getArgumentTypes(a.desc);
                StringBuilder nd = new StringBuilder("(");
                boolean ok = true;
                for (int j = 0; j < na.length && ok; j++) {
                    int k = -1;
                    for (int i = 0; i < hmap.length; i++) if (hmap[i] == j) k = i;
                    if (k >= 0) { nd.append(ao[k].getDescriptor()); continue; }
                    String back = old_name(na[j], cm, old);
                    if (back == null) ok = false; else nd.append(back);
                }
                if (!ok) continue;
                nd.append(')').append(Type.getReturnType(a.desc).getDescriptor());
                StringBuilder mp = new StringBuilder(), ex = new StringBuilder();
                for (int i = 0; i < hmap.length; i++) mp.append(i > 0 ? "," : "").append(hmap[i]);
                Object[] ks = konsts(n73).get(t.name + " " + hit.name + hit.desc);
                for (int j = 0; j < na.length; j++) {
                    boolean mine_arg = false;
                    for (int v : hmap) if (v == j) mine_arg = true;
                    if (mine_arg || ks == null || ks[j] == null || ks[j] == MANY) continue;
                    ex.append(ex.length() > 0 ? "," : "").append(j).append('=').append(ks[j]);
                }
                out.append("A ").append(o.name).append(' ').append(a.name).append(' ').append(a.desc).append(' ').append(hit.name).append(' ').append(nd)
                        .append(' ').append(mp.length() == 0 ? "-" : mp).append(' ').append(ex.length() == 0 ? "-" : ex).append('\n');
            }
        }
        return out.toString();
    }

    static int[] place(Type[] a, Type[] b, String[] an, String[] bn) {
        if (b.length <= a.length) return null;
        int[] l = new int[a.length], r = new int[a.length];
        for (int i = 0, j = 0; i < a.length; i++) {
            while (j < b.length && !b[j].equals(a[i])) j++;
            if (j == b.length) return null;
            l[i] = j++;
        }
        for (int i = a.length - 1, j = b.length - 1; i >= 0; i--) {
            while (j >= 0 && !b[j].equals(a[i])) j--;
            r[i] = j--;
        }
        if (Arrays.equals(l, r)) return r;
        if (an == null || bn == null) {

            boolean front = true;
            for (int i = 0; i < l.length; i++) if (l[i] != i) front = false;
            return front ? l : r;
        }
        int[] n = new int[a.length];
        for (int i = 0, j = 0; i < a.length; i++) {
            while (j < b.length && !(b[j].equals(a[i]) && bn[j].equals(an[i]))) j++;
            if (j == b.length) return r;
            n[i] = j++;
        }
        return n;
    }

    static String[] pnames(MethodNode m) {
        if (m.localVariables == null || m.localVariables.isEmpty()) return null;
        Type[] at = Type.getArgumentTypes(m.desc);
        String[] r = new String[at.length];
        int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
        for (int i = 0; i < at.length; i++) {
            for (org.objectweb.asm.tree.LocalVariableNode v : m.localVariables) if (v.index == slot && r[i] == null) r[i] = v.name;
            if (r[i] == null) return null;
            slot += at[i].getSize();
        }
        return r;
    }

    public static Map<String, ClassNode> load_full(String jars) throws IOException {
        Map<String, ClassNode> g = new HashMap<>();
        for (String j : jars.split(";")) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
            for (java.util.Enumeration<? extends ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class")) continue;
                ClassNode c = new ClassNode();
                try (InputStream in = z.getInputStream(e)) { new ClassReader(in).accept(c, ClassReader.SKIP_FRAMES); }
                ClassNode have = g.get(c.name);
                if (have == null) { g.put(c.name, c); continue; }
                Set<String> ms = new HashSet<>(), fs = new HashSet<>();
                for (MethodNode m : have.methods) ms.add(m.name + m.desc);
                for (FieldNode f : have.fields) fs.add(f.name + " " + f.desc);
                for (MethodNode m : c.methods) if (ms.add(m.name + m.desc)) have.methods.add(m);
                for (FieldNode f : c.fields) if (fs.add(f.name + " " + f.desc)) have.fields.add(f);
            }
        }
        return g;
    }

    static String old_name(Type t, Map<String, String> cm, Map<String, ClassNode> old) {
        if (t.getSort() != Type.OBJECT) return t.getSort() == Type.ARRAY ? null : t.getDescriptor();
        String n = t.getInternalName();
        if (n.startsWith("java/") || old.containsKey(n) && !cm.containsKey(n)) return t.getDescriptor();
        String hit = null;
        for (Map.Entry<String, String> e : cm.entrySet()) if (e.getValue().equals(n)) { if (hit != null) return null; hit = e.getKey(); }
        return hit == null ? null : "L" + hit + ";";
    }

    static final Object MANY = new Object();
    static Map<String, ClassNode> KON_OF;
    static Map<String, Object[]> KON;
    static synchronized Map<String, Object[]> konsts(Map<String, ClassNode> n73) {
        if (KON_OF == n73) return KON;
        Map<String, Object[]> r = new HashMap<>();
        for (ClassNode c : n73.values()) for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode x : m.instructions) {
                if (!(x instanceof MethodInsnNode)) continue;
                MethodInsnNode mi = (MethodInsnNode) x;
                if (!mi.owner.startsWith("net/minecraft/")) continue;
                Type[] at = Type.getArgumentTypes(mi.desc);
                Object[] row = r.computeIfAbsent(mi.owner + " " + mi.name + mi.desc, k -> new Object[at.length]);
                AbstractInsnNode p = Tables.real_prev(mi);
                for (int i = at.length - 1; i >= 0; i--) {
                    String k = p == null ? null : konst(p);
                    if (row[i] != MANY) row[i] = k == null || row[i] != null && !row[i].equals(k) ? MANY : k;

                    if (p == null || k == null && !(p.getOpcode() >= Opcodes.ILOAD && p.getOpcode() <= Opcodes.ALOAD || p.getOpcode() == Opcodes.GETSTATIC)) { for (int z = i - 1; z >= 0; z--) row[z] = MANY; break; }
                    p = Tables.real_prev(p);
                }
            }
        }

        KON_OF = n73; KON = r;
        return r;
    }

    public static String mode_konsts(Map<String, ClassNode> n73) {
        Map<String, Map<Integer, Map<String, Integer>>> cnt = new HashMap<>();
        for (ClassNode c : n73.values()) for (MethodNode m : c.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode x : m.instructions) {
                if (!(x instanceof MethodInsnNode mi) || !mi.owner.startsWith("net/minecraft/")) continue;
                Type[] at = Type.getArgumentTypes(mi.desc);
                AbstractInsnNode p = Tables.real_prev(mi);
                for (int i = at.length - 1; i >= 0 && p != null; i--) {
                    String k = konst(p);
                    if (k != null) cnt.computeIfAbsent(mi.owner + " " + mi.name + mi.desc, z -> new HashMap<>()).computeIfAbsent(i, z -> new HashMap<>()).merge(k, 1, Integer::sum);
                    else if (!(p.getOpcode() >= Opcodes.ILOAD && p.getOpcode() <= Opcodes.ALOAD || p.getOpcode() == Opcodes.GETSTATIC)) break;
                    p = Tables.real_prev(p);
                }
            }
        }
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Map<Integer, Map<String, Integer>>> e : new java.util.TreeMap<>(cnt).entrySet()) {
            StringBuilder ex = new StringBuilder();
            for (Map.Entry<Integer, Map<String, Integer>> a : new java.util.TreeMap<>(e.getValue()).entrySet()) {
                String best = null; int n = 0;
                for (Map.Entry<String, Integer> k : a.getValue().entrySet()) if (k.getValue() > n || k.getValue() == n && k.getKey().compareTo(best) < 0) { best = k.getKey(); n = k.getValue(); }
                ex.append(ex.length() > 0 ? "," : "").append(a.getKey()).append('=').append(best);
            }
            out.append(e.getKey()).append(' ').append(ex).append('\n');
        }
        return out.toString();
    }
    static Map<String, Object[]> MODES;
    static synchronized Object[] modes73(String key, int n) {
        if (MODES == null) {
            MODES = new HashMap<>();
            try (InputStream in = t73("3modes")) {
                if (in != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    for (String l; (l = r.readLine()) != null; ) {
                        int b = l.lastIndexOf(' ');
                        if (b < 0) continue;
                        List<String[]> kv = new ArrayList<>();
                        int top = 0;
                        for (String x : l.substring(b + 1).split(",")) { String[] q = x.split("=", 2); if (q.length == 2) { kv.add(q); top = Math.max(top, Integer.parseInt(q[0]) + 1); } }
                        Object[] row = new Object[top];
                        for (String[] q : kv) row[Integer.parseInt(q[0])] = kval(q[1]);
                        MODES.put(l.substring(0, b), row);
                    }
                }
            } catch (IOException | RuntimeException ignored) { }
        }
        Object[] r = MODES.get(key);
        return r == null ? null : Arrays.copyOf(r, Math.max(n, r.length));
    }
    static Object kval(String v) {
        return v == null || v.equals("N") ? null : v.startsWith("I:") ? (Object) Integer.valueOf(v.substring(2)) : v.startsWith("F:") ? (Object) Float.valueOf(v.substring(2))
                : v.startsWith("D:") ? (Object) Double.valueOf(v.substring(2)) : v.startsWith("J:") ? (Object) Long.valueOf(v.substring(2)) : null;
    }
    static String konst(AbstractInsnNode p) {
        int op = p.getOpcode();
        if (op == Opcodes.ACONST_NULL) return "N";
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return "I:" + (op - Opcodes.ICONST_0);
        if (op == Opcodes.FCONST_0 || op == Opcodes.FCONST_1 || op == Opcodes.FCONST_2) return "F:" + (float) (op - Opcodes.FCONST_0);
        if (op == Opcodes.DCONST_0 || op == Opcodes.DCONST_1) return "D:" + (double) (op - Opcodes.DCONST_0);
        if (op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1) return "J:" + (op - Opcodes.LCONST_0);
        if (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH) return "I:" + ((org.objectweb.asm.tree.IntInsnNode) p).operand;
        if (p instanceof LdcInsnNode) {
            Object c = ((LdcInsnNode) p).cst;
            if (c instanceof Integer) return "I:" + c;
            if (c instanceof Float) return "F:" + c;
            if (c instanceof Double) return "D:" + c;
            if (c instanceof Long) return "J:" + c;
        }
        return null;
    }
    static List<FieldNode> inst(List<FieldNode> fs) {
        List<FieldNode> l = new ArrayList<>();
        for (FieldNode f : fs) if ((f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC)) == 0) l.add(f);
        return l;
    }

    static final String BC = "net/minecraft/client/render/block/color/BlockColor", CZ = "net/minecraft/client/render/colorizer/Colorizer";
    static final String[][] UP_C = {
        { "net/minecraft/core/world/generate/MapGenCaves", "net/minecraft/core/world/generate/CavesLargeFeature" },
        { "net/minecraft/core/world/generate/MapGenCavesHell", "net/minecraft/core/world/generate/CavesLargeFeature" },
        { "net/minecraft/core/block/BlockTileEntity", V7 + "BlockTile71" },
        { "net/minecraft/core/block/BlockTileEntityRotatable", V7 + "BlockTileRot71" },
        { "net/minecraft/core/block/BlockRotatableHorizontal", V7 + "BlockRot71" },
        { "net/minecraft/core/block/BlockRotatable", V7 + "BlockVeryRot71" },

        { "net/minecraft/client/render/entity/MobRenderer", "net/minecraft/client/render/entity/MobRendererBiped" },
        { BC + "Grass", BC + "Custom" },
        { BC + "Leaves", BC + "Custom" },
        { "net/minecraft/core/block/BlockDirtPath", "net/minecraft/core/block/BlockLogicPathDirt" },
        { "net/minecraft/core/item/block/ItemBlockLeaves", "net/minecraft/core/item/block/ItemBlock" },
        { "net/minecraft/core/item/ItemFoodStackable", "net/minecraft/core/item/ItemFood" },

        { "net/minecraft/core/net/command/Command", V7 + "Cmd71" },
        { "net/minecraft/core/net/command/CommandHandler", V7 + "CmdHandler71" },
        { "net/minecraft/core/net/command/ClientCommandHandler", V7 + "CmdClient71" },
        { "net/minecraft/core/net/command/ServerCommandHandler", V7 + "CmdServer71" },
        { "net/minecraft/core/net/command/CommandSender", V7 + "CmdSender71" },
        { "net/minecraft/core/net/command/PlayerCommandSender", V7 + "CmdPlayer71" },
        { "net/minecraft/core/net/command/CommandError", V7 + "CmdError71" },
        { "turniplabs/halplibe/util/achievements/AchievementPage", V7 + "AchPage71" },
        { "org/lwjgl/util/Color", V7 + "Color71" },
        { "net/minecraft/client/render/entity/SnowballRenderer", V7 + "Snow71" },
        { "org/lwjgl/util/ReadableColor", V7 + "Color71" },
    };

    static final String[][] UP_M = {
        { "net/minecraft/core/block/BlockRail", "func_4031_h", "(Lnet/minecraft/core/world/World;IIIZ)V", "performRailTurn" },
        { "net/minecraft/client/gui/GuiScreen", "onClosed", "()V", "removed" },
        { "net/minecraft/core/net/packet/Packet", "addIdClassMapping", "(IZZLjava/lang/Class;)V", "addMapping" },
        { "net/minecraft/client/gui/GuiScreen", "onGuiClosed", "()V", "removed" },
        { "net/minecraft/client/gui/GuiScreen", "drawDefaultBackground", "()V", "renderBackground" },
        { "net/minecraft/core/player/inventory/IInventory", "getSizeInventory", "()I", "getContainerSize" },
        { "net/minecraft/core/player/inventory/IInventory", "getInventoryStackLimit", "()I", "getMaxStackSize" },
        { "net/minecraft/core/player/inventory/IInventory", "onInventoryChanged", "()V", "setChanged" },
        { "net/minecraft/core/player/inventory/IInventory", "sortInventory", "()V", "sortContainer" },
        { "net/minecraft/core/block/entity/TileEntity", "onInventoryChanged", "()V", "setChanged" },

        { "net/minecraft/core/entity/Entity", "init", "()V", "defineSynchedData" },
        { "net/minecraft/core/world/World", "isBlockGettingPowered", "(III)Z", "hasDirectSignal" },

        { "net/minecraft/core/player/inventory/Container", "isUsableByPlayer", "(" + Up.EP + ")Z", "stillValid" },
        { "net/minecraft/core/player/inventory/slot/Slot", "onPickupFromSlot", "(Lnet/minecraft/core/item/ItemStack;)V", "onTake" },
        { "net/minecraft/core/block/BlockFlower", "canThisPlantGrowOnThisBlockID", "(I)Z", "mayPlaceOn" },
        { "net/minecraft/core/net/packet/Packet", "getPacketSize", "()I", "getEstimatedSize" },
        { "net/minecraft/core/entity/EntityLiving", "dropFewItems", "()V", "dropDeathItems" },
        { "net/minecraft/client/render/entity/LivingRenderer", "shouldRenderPass", "(" + Up.EL + "IF)Z", "prepareArmor" },
        { "net/minecraft/client/render/entity/EntityRenderer", "doRenderPreview", "(Lnet/minecraft/client/render/tessellator/Tessellator;" + Up.E + "DDDFF)V", "renderPreview" },
        { "net/minecraft/core/world/World", "isBlockIndirectlyGettingPowered", "(III)Z", "hasNeighborSignal" },

        { "net/minecraft/core/data/DataLoader", "loadRecipes", "(Ljava/lang/String;)V", "loadRecipesFromFile" },
    };

    static final String[][] UP_F = {
        { "net/minecraft/core/entity/EntityLiving", "prevLimbYaw", "F", "walkAnimSpeedO" },
        { "net/minecraft/core/entity/EntityLiving", "limbYaw", "F", "walkAnimSpeed" },
        { "net/minecraft/core/entity/EntityLiving", "limbSwing", "F", "walkAnimPos" },
        { "net/minecraft/core/world/World", "editingBlocks", "Z", "noNeighborUpdate" },

        { "net/minecraft/core/util/helper/DyeColor", "DYE_WHITE", "Lnet/minecraft/core/util/helper/DyeColor;", "WHITE" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_ORANGE", "Lnet/minecraft/core/util/helper/DyeColor;", "ORANGE" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_MAGENTA", "Lnet/minecraft/core/util/helper/DyeColor;", "MAGENTA" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_LIGHT_BLUE", "Lnet/minecraft/core/util/helper/DyeColor;", "LIGHT_BLUE" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_YELLOW", "Lnet/minecraft/core/util/helper/DyeColor;", "YELLOW" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_LIME", "Lnet/minecraft/core/util/helper/DyeColor;", "LIME" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_PINK", "Lnet/minecraft/core/util/helper/DyeColor;", "PINK" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_GRAY", "Lnet/minecraft/core/util/helper/DyeColor;", "GRAY" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_SILVER", "Lnet/minecraft/core/util/helper/DyeColor;", "SILVER" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_CYAN", "Lnet/minecraft/core/util/helper/DyeColor;", "CYAN" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_PURPLE", "Lnet/minecraft/core/util/helper/DyeColor;", "PURPLE" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_BLUE", "Lnet/minecraft/core/util/helper/DyeColor;", "BLUE" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_BROWN", "Lnet/minecraft/core/util/helper/DyeColor;", "BROWN" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_GREEN", "Lnet/minecraft/core/util/helper/DyeColor;", "GREEN" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_RED", "Lnet/minecraft/core/util/helper/DyeColor;", "RED" },
        { "net/minecraft/core/util/helper/DyeColor", "DYE_BLACK", "Lnet/minecraft/core/util/helper/DyeColor;", "BLACK" },
    };

    static String ren(String v) throws IOException {
        try (InputStream in = Up.class.getResourceAsStream("/openhouse-ren/" + v + ".txt")) {
            if (in == null) throw new IOException("no name table for " + v);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    static final Map<String, ClassNode> THEM = new HashMap<>();

    static List<ClassNode> shape(Map<String, ClassNode> cs, String v) throws IOException {
        Up u = new Up(v, "", cs, ren(v), l -> { });
        Remapper rm = u.remapper();
        List<ClassNode> out = new ArrayList<>();
        for (ClassNode c : cs.values()) {
            String sup = c.superName;
            if (u.was_block(c)) c.superName = BL;
            ClassNode o = new ClassNode();
            c.accept(new ClassRemapper(o, rm));
            c.superName = sup;

            Set<String> ds = Vt.SUPERS.get(c.name);
            if (ds != null) { Set<String> up = new java.util.LinkedHashSet<>(); for (String d : ds) up.add(u.up_desc(d)); Vt.SUPERS.put(c.name, up); }
            out.add(o);
        }
        return out;
    }

    boolean was_block(ClassNode c) {
        if (!BLK.equals(c.superName)) return false;
        List<String> ts = mix.get(c.name);
        return ts == null || ts.stream().allMatch(this::blocky);
    }

    public static byte[] run(byte[] jar, String v, String modid, Consumer<String> log) throws IOException {
        String ren = ren(v);
        Map<String, byte[]> files = read(jar);
        Map<String, ClassNode> mine = new LinkedHashMap<>();
        Map<String, String> where = new HashMap<>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            ClassNode c = new ClassNode();
            new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_FRAMES);
            mine.put(c.name, c);
            where.put(c.name, e.getKey());
        }
        Up u = new Up(v, modid, mine, ren, log);

        if (!Live.NO_CLIENT) for (ClassNode c : mine.values()) if ((Vt.BACK || !BMS.equals(c.superName)) && dragonfly(c) && !Vt.BACK) DF71 = true;
        u.sounds(files);
        for (ClassNode c : mine.values()) { u.bridges(c); u.own_init(c); u.server_lits(c); }
        u.narrowed();
        for (ClassNode c : mine.values()) for (MethodNode m : c.methods) { int base = m.maxLocals; u.code(c, m); tidy(m, base); }
        for (ClassNode c : mine.values()) { u.redirects(c); u.terrain_api(c); u.mixin_strings(c); }
        if (!draws(V7 + "Dyn71")) for (ClassNode c : mine.values()) dyn(c);

        for (ClassNode c : mine.values()) if (u.was_block(c)) c.superName = BL;
        Remapper rm = u.remapper();
        Map<String, ClassNode> out = new HashMap<>();
        for (ClassNode c : mine.values()) {
            ClassNode o = new ClassNode();
            c.accept(new ClassRemapper(o, rm));
            out.put(o.name, o);
        }
        for (ClassNode o : out.values()) {
            ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
                @Override protected String getCommonSuperClass(String a, String b) { return common(out, a, b); }
            };
            try { o.accept(w); }
            catch (RuntimeException ex) {

                log.accept("  older BTA: couldn't redo " + o.name + ": " + ex);
                w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
                o.accept(w);
            }
            files.remove(where.getOrDefault(o.name, o.name + ".class"));
            files.put(o.name + ".class", w.toByteArray());
        }

        u.assets(files);
        u.refmaps(files);
        log.accept("older BTA (" + (v.equals("71") ? "7.1" : "7.2") + ") mod " + modid + " brought up to 7.3: " + u.fixed + " uses moved, " + u.bridged + " methods bridged, " + u.left + " left as they were");
        return write(files);
    }

    void server_lits(ClassNode c) {
        for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof LdcInsnNode) || !(((LdcInsnNode) x).cst instanceof Type)) continue;
            Type t = (Type) ((LdcInsnNode) x).cst;
            if (t.getSort() != Type.OBJECT || !t.getInternalName().startsWith("net/minecraft/server/entity/player/")) continue;
            m.instructions.insertBefore(x, new LdcInsnNode(up_type(t.getInternalName()).replace('/', '.')));
            m.instructions.set(x, new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "lit", "(Ljava/lang/String;)Ljava/lang/Class;", false));
            fixed++;
        }
    }

    void own_init(ClassNode c) {
        List<String> ts = mix.get(c.name);
        if (ts == null || ts.isEmpty()) return;
        for (String t : ts) if (!m73set().contains(cls.getOrDefault(t, t) + " defineSynchedData ()V")) return;
        for (MethodNode m : c.methods) {
            if (!m.name.equals("init") || !m.desc.equals("()V") || m.instructions.size() == 0 || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            if (m.visibleAnnotations != null || m.invisibleAnnotations != null) continue;
            boolean sup = false;
            for (AbstractInsnNode x : m.instructions) if (x instanceof MethodInsnNode && x.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) x).name.equals("init")) sup = true;
            if (sup) continue;
            for (AbstractInsnNode x : m.instructions) {
                if (x instanceof VarInsnNode && ((VarInsnNode) x).var > 0) ((VarInsnNode) x).var++;
                if (x instanceof IincInsnNode) ((IincInsnNode) x).var++;
            }
            m.localVariables = null;
            m.maxLocals++;
            m.name = "rube$init"; m.desc = "(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;)V"; m.signature = null;
            m.access = Opcodes.ACC_PRIVATE;
            AnnotationNode in = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/Inject;"), at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
            at.values = new ArrayList<>(List.of("value", "TAIL"));
            in.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("defineSynchedData()V")), "at", new ArrayList<>(List.of(at)), "remap", false, "require", 0));
            m.visibleAnnotations = new ArrayList<>(List.of(in));
            fixed++;
        }
    }

    final Set<String> noises = new HashSet<>();
    void sounds(Map<String, byte[]> files) {
        String dir = "assets/" + modid + "/sound/", to = "assets/" + modid + "/sounds/";
        if (files.containsKey(to + "sounds.json")) return;
        Set<String> stream = new HashSet<>();
        for (ClassNode c : mine.values()) for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions)
            if (x instanceof MethodInsnNode && ((MethodInsnNode) x).owner.startsWith(SH) && ((MethodInsnNode) x).name.equals("addStreaming") && x.getPrevious() instanceof LdcInsnNode) stream.add(String.valueOf(((LdcInsnNode) x.getPrevious()).cst));
        Map<String, List<String>> by = new TreeMap<>();
        Map<String, byte[]> add = new HashMap<>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().startsWith(dir) || !e.getKey().matches(".*\\.(ogg|wav|mus)")) continue;
            String f = e.getKey().substring(dir.length());
            add.put(to + f, e.getValue());
            by.computeIfAbsent(f.substring(0, f.lastIndexOf('.')).replaceAll("[0-9]+$", "").replace('/', '.'), z -> new ArrayList<>()).add(stream.contains(f) ? "{\"name\": \"" + f + "\", \"stream\": true}" : "\"" + f + "\"");
        }
        if (by.isEmpty()) return;
        noises.addAll(by.keySet());
        StringJoiner j = new StringJoiner(",\n", "{\n", "\n}\n");
        for (Map.Entry<String, List<String>> e : by.entrySet()) j.add("  \"" + e.getKey() + "\": {\"sounds\": [" + String.join(", ", e.getValue()) + "]}");
        add.put(to + "sounds.json", j.toString().getBytes(StandardCharsets.UTF_8));
        files.putAll(add);
    }

    static void dyn(ClassNode c) {
        if (!DYN.equals(c.superName)) return;
        for (MethodNode m : c.methods) if (m.name.equals("<init>")) for (AbstractInsnNode x : m.instructions)
            if (x instanceof MethodInsnNode && ((MethodInsnNode) x).owner.equals(DYN) && ((MethodInsnNode) x).name.equals("<init>") && ((MethodInsnNode) x).desc.equals("()V")) { ((MethodInsnNode) x).owner = V7 + "Dyn71"; c.superName = V7 + "Dyn71"; }
    }

    boolean dyn_list(MethodNode m, FieldInsnNode fi) {
        if (fi.getOpcode() == Opcodes.GETSTATIC && fi.name.equals("instance") && fi.owner.startsWith("net/minecraft/core/crafting/LookupFuelFurnace")) {
            m.instructions.insert(fi, new TypeInsnNode(Opcodes.CHECKCAST, fi.owner));
            m.instructions.set(fi, new MethodInsnNode(Opcodes.INVOKESTATIC, O71, fi.owner.endsWith("Blast") ? "blast_fuels" : "fuels", "()Ljava/lang/Object;", false));
            fixed++;
            return true;
        }
        if (fi.getOpcode() != Opcodes.GETFIELD || !fi.name.equals("dynamicTextures") || !fi.desc.equals("Ljava/util/List;")) return false;
        if (!fi.owner.equals("net/minecraft/client/render/RenderEngine") && !parents(fi.owner).contains("net/minecraft/client/render/RenderEngine")) return false;
        m.instructions.set(fi, new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "dynamic_textures", "(Ljava/lang/Object;)Ljava/util/List;", false));
        fixed++;
        return true;
    }

    static final String RB = "net/minecraft/client/render/block/model/BlockModelRenderBlocks", BMS = "net/minecraft/client/render/block/model/BlockModelStandard", DF7 = "openhouse/v8/DfModel7";

    public static volatile boolean DF71;
    static boolean dragonfly(ClassNode c) {

        boolean std = BMS.equals(c.superName);
        if (!c.name.endsWith("useless/dragonfly/model/block/BlockModelDragonFly") || !std && !RB.equals(c.superName)) return false;
        String par = c.superName;
        c.superName = DF7;
        c.signature = null;
        Set<String> out = Set.of("render", "renderNoCulling", "renderWithOverrideTexture", "renderBlockOnInventory", "getParticleTexture");
        c.methods.removeIf(m -> out.contains(m.name));
        for (MethodNode m : c.methods) if (m.name.equals("<init>")) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof MethodInsnNode) || !((MethodInsnNode) x).owner.equals(par)) continue;
            if (!std) m.instructions.insertBefore(x, new InsnNode(Opcodes.POP));
            m.instructions.set(x, new MethodInsnNode(Opcodes.INVOKESPECIAL, DF7, "<init>", std ? "(Ljava/lang/Object;)V" : "()V", false));
        }
        return true;
    }

    List<String> parents(String n) {
        List<String> p = new ArrayList<>();
        ClassNode c = node71(n);
        if (c == null) return p;
        if (c.superName != null) p.add(c.superName);
        p.addAll(c.interfaces);
        List<String> ts = mix.get(n);
        if (ts != null) p.addAll(ts);
        return p;
    }

    String wide(String owner, String name, String desc) {
        Type[] a = Type.getArgumentTypes(desc);
        Deque<String> q = new ArrayDeque<>(); Set<String> seen = new HashSet<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            String pre = o + " " + name + " (";
            for (Map.Entry<String, String> e : inv_m.entrySet()) {
                if (!e.getKey().startsWith(pre)) continue;
                String d2 = e.getKey().substring(pre.length() - 1);
                Type[] b = Type.getArgumentTypes(d2);
                if (b.length != a.length || !Type.getReturnType(d2).equals(Type.getReturnType(desc))) continue;
                boolean ok = true;
                for (int i = 0; i < a.length && ok; i++) ok = a[i].equals(b[i]) || a[i].getSort() == Type.OBJECT && b[i].getSort() == Type.OBJECT && below(a[i].getInternalName(), b[i].getInternalName());
                if (ok) return e.getValue();
            }
            q.addAll(parents(o));
        }
        return null;
    }
    boolean below(String a, String b) {
        Deque<String> q = new ArrayDeque<>(); Set<String> seen = new HashSet<>();
        q.add(a);
        while (!q.isEmpty()) { String o = q.poll(); if (!seen.add(o)) continue; if (o.equals(b)) return true; q.addAll(parents(o)); }
        return false;
    }
    static final Map<String, String> HAND = new HashMap<>();
    static { for (String[] e : UP_M) HAND.put(e[0] + " " + e[1] + " " + e[2], e[3]); }

    String hand(String owner, String name, String desc) {
        Deque<String> q = new ArrayDeque<>(); Set<String> seen = new HashSet<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            if (desc != null) { String r = HAND.get(o + " " + name + " " + desc); if (r != null) return r; }
            else for (String[] e : UP_M) if (e[0].equals(o) && e[1].equals(name)) return e[3];
            q.addAll(parents(o));
        }
        return null;
    }
    String member(String owner, String name, String desc, boolean method) {
        Map<String, String> t = method ? inv_m : inv_f;

        if (method) { String h = hand(owner, name, desc); if (h != null) return h; }
        Deque<String> q = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            String r = t.get(o + " " + name + " " + desc);
            if (r != null) return r;
            q.addAll(parents(o));
        }
        return null;
    }
    Remapper remapper() {
        return new Remapper() {
            @Override public String map(String n) { String r = cls.get(n); return r != null ? r : n; }
            @Override public String mapMethodName(String owner, String name, String desc) {
                if (name.startsWith("<")) return name;
                String r = member(owner, name, desc, true);
                return r != null ? r : name;
            }
            @Override public String mapFieldName(String owner, String name, String desc) {
                String r = member(owner, name, desc, false);
                return r != null ? r : name;
            }
        };
    }
    String up_desc(String d) { return remapper().mapMethodDesc(d); }
    String up_fd(String d) { return remapper().mapDesc(d); }
    String up_type(String n) { return cls.getOrDefault(n, n); }

    static String common(Map<String, ClassNode> out, String a, String b) {
        Set<String> up = new HashSet<>();
        for (String o = a; o != null; o = sup73(out, o)) up.add(o);
        for (String o = b; o != null; o = sup73(out, o)) if (up.contains(o)) return o;
        return "java/lang/Object";
    }
    static String sup73(Map<String, ClassNode> out, String n) {
        ClassNode c = out.get(n);
        if (c == null) c = node73(n);
        if (c != null) return (c.access & Opcodes.ACC_INTERFACE) != 0 ? null : c.superName;
        if (n.startsWith("java/")) try {
            Class<?> k = Class.forName(n.replace('/', '.'), false, ClassLoader.getPlatformClassLoader());
            return k.isInterface() || k.getSuperclass() == null ? null : k.getSuperclass().getName().replace('.', '/');
        } catch (Throwable ignored) { }
        return null;
    }

    ClassNode node71(String n) { ClassNode c = modc(n); return c != null ? c : t71.get(n); }

    ClassNode modc(String n) { ClassNode c = mine.get(n); return c != null ? c : THEM.get(n); }
    String sup(String n) { ClassNode c = node71(n); return c == null ? null : c.superName; }
    boolean under(String n, String anc) { for (String o = n; o != null; o = sup(o)) if (o.equals(anc)) return true; return false; }

    boolean blocky(String n) { return n != null && !n.equals(BLK) && !n.startsWith("[") && under(n, BLK); }
    boolean itemy(String n) { return n != null && !n.startsWith("[") && under(n, ITEM); }

    boolean takes_any(MethodInsnNode mi) {
        String o = up_type(mi.owner);
        ClassNode s = Live.shim == null ? null : Live.shim.get("openhouse/v7/S" + o.substring(o.lastIndexOf('/') + 1));
        if (s != null) for (MethodNode m : s.methods) if (m.name.equals("over_" + mi.name) && m.desc.contains("Ljava/lang/Object;")) return true;
        return false;
    }

    static String tn(BasicValue v) { return v == null || v.getType() == null || v.getType().getSort() != Type.OBJECT ? null : v.getType().getInternalName(); }
    static final int NONE = 0, LOGIC = 1, BLOCK = 2, NOBODY = 3;
    int rep(BasicValue bv) {
        if (bv == null || bv.getType() == null || bv.getType().getSort() != Type.OBJECT) return NONE;
        String n = bv.getType().getInternalName();
        return n.equals(BLK) ? BLOCK : blocky(n) ? LOGIC : NONE;
    }
    boolean mod_declares(String owner, String name, String desc, boolean method) {
        for (String o = owner; o != null && modc(o) != null; o = sup(o)) {
            ClassNode c = modc(o);
            if (method) { for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return true; }
            else for (FieldNode f : c.fields) if (f.name.equals(name) && f.desc.equals(desc)) return true;
        }
        return false;
    }

    static final String BMOD = "net/minecraft/client/render/block/model/BlockModel";
    Object[] boxed(String go, String name, String desc) {
        if (!desc.contains("L" + BLK + ";") || m73(up_type(go), name, up_desc(desc))) return null;
        String nd = up_desc(desc).replace("L" + BLK + ";", AB);
        if (!m73(up_type(go), name, nd)) return null;
        int[] map = new int[Type.getArgumentTypes(desc).length];
        for (int k = 0; k < map.length; k++) map[k] = k;
        return new Object[] { name, desc, name, nd, map };
    }

    final class Lenient extends SimpleVerifier {
        Lenient(ClassNode c) {
            super(Opcodes.ASM9, Type.getObjectType(c.name), c.superName == null ? null : Type.getObjectType(c.superName), itfs(c), (c.access & Opcodes.ACC_INTERFACE) != 0);
        }
        @Override protected boolean isInterface(Type t) {
            if (t.getSort() != Type.OBJECT) return false;
            ClassNode k = node71(t.getInternalName());
            if (k != null) return (k.access & Opcodes.ACC_INTERFACE) != 0;
            Class<?> j = jdk(t.getInternalName());
            return j != null && j.isInterface();
        }
        @Override protected Type getSuperClass(Type t) {
            if (t.getSort() != Type.OBJECT) return Type.getObjectType("java/lang/Object");
            ClassNode k = node71(t.getInternalName());
            if (k != null) return k.superName == null ? null : Type.getObjectType(k.superName);
            Class<?> j = jdk(t.getInternalName());
            if (j != null) return j.getSuperclass() == null ? null : Type.getType(j.getSuperclass());
            return t.getInternalName().equals("java/lang/Object") ? null : Type.getObjectType("java/lang/Object");
        }
        @Override protected boolean isAssignableFrom(Type t, Type u) {
            if (t.equals(u)) return true;
            if (t.getSort() == Type.ARRAY || u.getSort() == Type.ARRAY) {
                if (t.getSort() == Type.ARRAY && u.getSort() == Type.ARRAY && t.getDimensions() == u.getDimensions()) {
                    Type te = t.getElementType(), ue = u.getElementType();
                    return te.getSort() == Type.OBJECT && ue.getSort() == Type.OBJECT ? isAssignableFrom(te, ue) : te.equals(ue);
                }
                return t.getSort() == Type.OBJECT;
            }
            if (t.getSort() != Type.OBJECT || u.getSort() != Type.OBJECT) return false;
            String want = t.getInternalName();
            if (want.equals("java/lang/Object")) return true;
            Deque<String> q = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            q.add(u.getInternalName());
            boolean lost = false;
            while (!q.isEmpty()) {
                String o = q.poll();
                if (!seen.add(o)) continue;
                if (o.equals(want)) return true;
                ClassNode k = node71(o);
                if (k != null) { if (k.superName != null) q.add(k.superName); q.addAll(k.interfaces); continue; }
                Class<?> j = jdk(o);
                if (j == null) { lost = true; continue; }
                Class<?> w = jdk(want);
                if (w != null) { if (w.isAssignableFrom(j)) return true; continue; }
                if (j.getSuperclass() != null) q.add(j.getSuperclass().getName().replace('.', '/'));
                for (Class<?> i : j.getInterfaces()) q.add(i.getName().replace('.', '/'));
            }

            return lost || isInterface(t);
        }
    }
    static List<Type> itfs(ClassNode c) { List<Type> l = new ArrayList<>(); for (String i : c.interfaces) l.add(Type.getObjectType(i)); return l; }
    static final Map<String, Class<?>> JDK = new HashMap<>();
    static synchronized Class<?> jdk(String n) {
        if (!n.startsWith("java/") && !n.startsWith("javax/")) return null;
        if (JDK.containsKey(n)) return JDK.get(n);
        Class<?> k = null;
        try { k = Class.forName(n.replace('/', '.'), false, ClassLoader.getPlatformClassLoader()); } catch (Throwable ignored) { }
        JDK.put(n, k);
        return k;
    }

    static final String W = "Lnet/minecraft/core/world/World;", WS = "Lnet/minecraft/core/world/WorldSource;", EP = "Lnet/minecraft/core/entity/player/EntityPlayer;",
            E = "Lnet/minecraft/core/entity/Entity;", EL = "Lnet/minecraft/core/entity/EntityLiving;", S = "L" + SIDE + ";", R = "Ljava/util/Random;",
            TE = "Lnet/minecraft/core/block/entity/TileEntity;", DC = "Lnet/minecraft/core/enums/EnumDropCause;", IT = "Lnet/minecraft/core/item/Item;",
            AB = "Lnet/minecraft/core/util/phys/AABB;", V3 = "Lnet/minecraft/core/util/phys/Vec3d;", HR = "Lnet/minecraft/core/util/phys/HitResult;";
    static final String NE = "net/minecraft/core/net/entity/", OTE = "Lnet/minecraft/server/entity/EntityTrackerEntry;", IS = "Lnet/minecraft/core/item/ItemStack;";
    static final Object[][] T71 = {
        { "tickRate", "()I", "tickDelay", "()I", new int[0] },
        { "randomDisplayTick", "(" + W + "III" + R + ")V", "animationTick", "(" + W + "III" + R + ")V", new int[] { 0, 1, 2, 3, 4 } },
        { "onBlockAdded", "(" + W + "III)V", "onBlockPlacedByWorld", "(" + W + "III)V", new int[] { 0, 1, 2, 3 } },
        { "blockActivated", "(" + W + "III" + EP + ")Z", "onBlockRightClicked", "(" + W + "III" + EP + S + "DD)Z", new int[] { 0, 1, 2, 3, 4 } },
        { "onBlockClicked", "(" + W + "III" + EP + ")V", "onBlockLeftClicked", "(" + W + "III" + EP + S + "DD)V", new int[] { 0, 1, 2, 3, 4 } },
        { "collidesWithEntity", "(" + E + ")Z", "collidesWithEntity", "(" + E + W + "III)Z", new int[] { 0 } },
        { "getPistonPushReaction", "()I", "getPistonPushReaction", "(" + W + "III)I", new int[0] },
        { "canProvidePower", "()Z", "isSignalSource", "()Z", new int[0] },
        { "isPoweringTo", "(" + WS + "IIII)Z", "getSignal", "(" + WS + "III" + S + ")Z", new int[] { 0, 1, 2, 3, 4 } },
        { "isIndirectlyPoweringTo", "(" + W + "IIII)Z", "getDirectSignal", "(" + W + "III" + S + ")Z", new int[] { 0, 1, 2, 3, 4 } },
        { "canPlaceBlockOnSide", "(" + W + "IIII)Z", "canPlaceBlockOnSide", "(" + W + "III" + S + ")Z", new int[] { 0, 1, 2, 3, 4 } },
        { "renderAsNormalBlock", "()Z", "isCubeShaped", "()Z", new int[0] },
        { "setBlockBounds", "(FFFFFF)V", "setBlockBounds", "(DDDDDD)V", new int[] { 0, 1, 2, 3, 4, 5 } },
        { "dropBlockWithCause", "(" + W + DC + "IIII" + TE + ")V", "dropBlockWithCause", "(" + W + DC + "IIII" + TE + EP + ")V", new int[] { 0, 1, 2, 3, 4, 5, 6 } },
        { "onBlockDestroyedByPlayer", "(" + W + "IIII" + EP + IT + ")V", "onBlockDestroyedByPlayer", "(" + W + "III" + S + "I" + EP + IT + ")V", new int[] { 0, 1, 2, 3, 5, 6, 7 } },
        { "blockStrength", "(" + EP + ")F", "blockStrength", "(" + W + "III" + S + EP + ")F", new int[] { 5 } },
        { "onBlockPlaced", "(" + W + "III" + S + EL + "D)V", "onBlockPlacedByMob", "(" + W + "III" + S + EL + "DD)V", new int[] { 0, 1, 2, 3, 4, 5, 6 } },
        { "getCollisionBoundingBoxFromPool", "(" + W + "III)" + AB, "getCollisionBoundingBoxFromPool", "(" + WS + "III)" + AB, new int[] { 0, 1, 2, 3 } },
        { "getSelectedBoundingBoxFromPool", "(" + W + "III)" + AB, "getSelectedBoundingBoxFromPool", "(" + WS + "III)" + AB, new int[] { 0, 1, 2, 3 } },
        { "renderAsNormalBlockOnCondition", "(" + W + "III)Z", "renderAsNormalBlockOnCondition", "(" + WS + "III)Z", new int[] { 0, 1, 2, 3 } },
        { "collisionRayTrace", "(" + W + "III" + V3 + V3 + ")" + HR, "collisionRayTrace", "(" + W + "III" + V3 + V3 + "Z)" + HR, new int[] { 0, 1, 2, 3, 4, 5 } },
    };

    Object[] adapt(String owner, String name, String desc) { return adapt(ADAPT, owner, name, desc); }
    Object[] adapt(Map<String, Object[]> t, String owner, String name, String desc) {
        Deque<String> q = new ArrayDeque<>();
        Set<String> seen = new HashSet<>();
        q.add(owner);
        while (!q.isEmpty()) {
            String o = q.poll();
            if (!seen.add(o)) continue;
            Object[] e = t.get(o + " " + name + desc);
            if (e != null) return e;
            q.addAll(parents(o));
        }
        return null;
    }

    void adapt_line(String[] t) {
        String[] ms = t[6].split(",");
        int[] map = new int[t[6].isEmpty() || t[6].equals("-") ? 0 : ms.length];
        for (int i = 0; i < map.length; i++) map[i] = Integer.parseInt(ms[i]);
        Object[] ex = new Object[Type.getArgumentTypes(t[5]).length];
        if (!t[7].equals("-")) for (String x : t[7].split(",")) {
            int eq = x.indexOf('=');
            int j = Integer.parseInt(x.substring(0, eq));
            String v = x.substring(eq + 1);
            ex[j] = kval(v);
        }
        ADAPT.putIfAbsent(t[1] + " " + t[2] + t[3], new Object[] { t[2], t[3], t[4], t[5], map, ex });
    }

    static final Object[][] T_ANY = {
        { "net/minecraft/client/entity/fx/EntityFX", "renderParticle", "(Lnet/minecraft/client/render/Tessellator;FFFFFF)V", "render", "(Lnet/minecraft/client/render/Tessellator;FDDDFFFFF)V", new int[] { 0, 1, 5, 6, 7, 8, 9 } },
        { "net/minecraft/client/entity/fx/EntityFX", "renderParticle", "(Lnet/minecraft/client/render/tessellator/Tessellator;FFFFFF)V", "render", "(Lnet/minecraft/client/render/tessellator/Tessellator;FDDDFFFFF)V", new int[] { 0, 1, 5, 6, 7, 8, 9 } },
        { NE + "IVehicleEntry", "getSpawnPacket", "(" + OTE + "Ljava/lang/Object;)Lnet/minecraft/core/net/packet/Packet23VehicleSpawn;", "getSpawnPacket", "(L" + NE + "EntityTrackerEntry;Ljava/lang/Object;)Lnet/minecraft/core/net/packet/Packet23VehicleSpawn;", new int[] { 0, 1 } },
        { NE + "IVehicleEntry", "getSpawnPacket", "(" + OTE + "Ljava/lang/Object;)Lnet/minecraft/core/net/packet/Packet;", "getSpawnPacket", "(L" + NE + "EntityTrackerEntry;Ljava/lang/Object;)Lnet/minecraft/core/net/packet/Packet;", new int[] { 0, 1 } },
        { NE + "ITrackedEntry", "onEntityTracked", "(Lnet/minecraft/server/entity/EntityTracker;" + OTE + "Ljava/lang/Object;)V", "onEntityTracked", "(L" + NE + "EntityTracker;L" + NE + "EntityTrackerEntry;Ljava/lang/Object;)V", new int[] { 0, 1, 2 } },
        { "net/minecraft/core/world/World", "isBlockProvidingPowerTo", "(IIII)Z", "getDirectSignal", "(III" + S + ")Z", new int[] { 0, 1, 2, 3 } },
        { "net/minecraft/core/world/World", "isBlockIndirectlyProvidingPowerTo", "(IIII)Z", "getSignal", "(III" + S + ")Z", new int[] { 0, 1, 2, 3 } },
    };

    static final Object[][] T_OVER = {
        { ITEM, "getPlacedBlockMetadata", "(I)I", "getPlacedBlockMetadata", "(" + EP + IS + W + "III" + S + "DD)I", new int[] { 1 } },

        { BLK, "setBlockBoundsBasedOnState", "(" + WS + "III)V", "getBlockBoundsFromState", "(" + WS + "III)" + AB, new int[] { 0, 1, 2, 3 } },
        { BLK, "setBlockBoundsBasedOnState", "(" + W + "III)V", "getBlockBoundsFromState", "(" + WS + "III)" + AB, new int[] { 0, 1, 2, 3 } },
    };
    static final Map<String, Object[]> OVER = new HashMap<>();
    static { for (Object[] e : T_OVER) OVER.put(e[0] + " " + e[1] + e[2], Arrays.copyOfRange(e, 1, e.length)); }
    static AbstractInsnNode push(Type t, Object v) {
        if (v == null) return dflt(t).getFirst();
        if (t.getSort() == Type.FLOAT) return new LdcInsnNode(((Number) v).floatValue());
        if (t.getSort() == Type.DOUBLE) return new LdcInsnNode(((Number) v).doubleValue());
        if (t.getSort() == Type.LONG) return new LdcInsnNode(((Number) v).longValue());
        return new LdcInsnNode(((Number) v).intValue());
    }

    static final Map<String, String> F71 = Map.of("movementScale", "friction");
    static final Set<String> BOUNDS = Set.of("minX", "minY", "minZ", "maxX", "maxY", "maxZ");

    static boolean only_null(MethodNode m) {
        int n = 0;
        for (AbstractInsnNode x : m.instructions) if (x.getOpcode() >= 0) { if (x.getOpcode() != (n == 0 ? Opcodes.ACONST_NULL : Opcodes.ARETURN) || n > 1) return false; n++; }
        return n == 2;
    }

    void bridges(ClassNode c) {
        if (mix.containsKey(c.name) || c.superName == null || (c.access & Opcodes.ACC_INTERFACE) != 0) return;
        boolean blk = blocky(c.name);
        List<MethodNode> add = new ArrayList<>();

        if (blk) for (MethodNode m : c.methods) if (m.name.equals("getNewBlockEntity") && m.desc.startsWith("()") && only_null(m)) add.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_SYNTHETIC, "oh_no_tile", "()V", null, null));
        for (MethodNode m : add) { m.instructions.add(new InsnNode(Opcodes.RETURN)); }
        for (MethodNode m : c.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0 || m.name.startsWith("<")) continue;

            if (blk && (m.access & Opcodes.ACC_PROTECTED) != 0 && m73(BL, m.name, up_desc(m.desc))) m.access = (m.access & ~Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC;
            Object[] e = adapt(c.name, m.name, m.desc);
            if (e == null) e = adapt(OVER, c.name, m.name, m.desc);
            if (e == null) continue;
            String nn = (String) e[2], nd = (String) e[3];
            boolean have = false;

            String ud = up_desc(nd);
            for (MethodNode o : c.methods) if (up_desc(o.desc).equals(ud)) { String on = member(c.name, o.name, o.desc, true); have |= o.name.equals(nn) || nn.equals(on); }
            for (MethodNode o : add) have |= o.name.equals(nn) && up_desc(o.desc).equals(ud);
            if (have) continue;
            MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, nn, nd, null, null);
            Type[] na = Type.getArgumentTypes(nd), oa = Type.getArgumentTypes(m.desc);
            int[] slot = new int[na.length];
            for (int i = 0, s = 1; i < na.length; i++) { slot[i] = s; s += na[i].getSize(); }
            int[] map = (int[]) e[4];
            b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            for (int k = 0; k < oa.length; k++) {
                int j = k < map.length ? map[k] : -1;
                if (j < 0) { b.instructions.add(dflt(oa[k])); continue; }
                b.instructions.add(new VarInsnNode(na[j].getOpcode(Opcodes.ILOAD), slot[j]));
                b.instructions.add(conv(na[j], oa[k]));
            }
            b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, m.name, m.desc, false));
            if (m.desc.endsWith(")V") && nd.endsWith(AB)) { b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, BL, "getBounds", "()" + AB, false)); }
            b.instructions.add(new InsnNode(Type.getReturnType(nd).getOpcode(Opcodes.IRETURN)));
            add.add(b);
            made.add(b);
            bridged++;
        }
        c.methods.addAll(add);
    }

    static InsnList conv(Type a, Type b) {
        InsnList l = new InsnList();
        if (a.equals(b)) return l;
        if (a.getSort() == Type.FLOAT && b.getSort() == Type.DOUBLE) l.add(new InsnNode(Opcodes.F2D));
        else if (a.getSort() == Type.DOUBLE && b.getSort() == Type.FLOAT) l.add(new InsnNode(Opcodes.D2F));

        else if (a.getSort() == Type.INT && b.getDescriptor().equals(S)) l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "side", "(I)" + S, false));
        else if (a.getDescriptor().equals(IS) && b.getSort() == Type.INT) l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, a.getInternalName(), "getMetadata", "()I", false));

        else if (a.getDescriptor().equals(WS) && b.getDescriptor().equals(W)) { l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "world", "(Ljava/lang/Object;)Ljava/lang/Object;", false)); l.add(new TypeInsnNode(Opcodes.CHECKCAST, b.getInternalName())); }
        else if (a.getDescriptor().equals(S) && b.getSort() == Type.INT) l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "side_id", "(" + S + ")I", false));

        else if (b.getSort() == Type.ARRAY && b.getDimensions() == 1 && b.getElementType().getSort() == Type.OBJECT && a.getSort() == Type.OBJECT && !a.getInternalName().equals("java/lang/Object")) {
            l.add(new InsnNode(Opcodes.ICONST_1)); l.add(new TypeInsnNode(Opcodes.ANEWARRAY, b.getElementType().getInternalName()));
            l.add(new InsnNode(Opcodes.DUP_X1)); l.add(new InsnNode(Opcodes.SWAP)); l.add(new InsnNode(Opcodes.ICONST_0)); l.add(new InsnNode(Opcodes.SWAP)); l.add(new InsnNode(Opcodes.AASTORE));
        }
        else if (b.getSort() == Type.OBJECT || b.getSort() == Type.ARRAY) l.add(new TypeInsnNode(Opcodes.CHECKCAST, b.getInternalName()));
        return l;
    }
    static InsnList dflt(Type t) {
        InsnList l = new InsnList();
        switch (t.getSort()) {
            case Type.FLOAT: l.add(new InsnNode(Opcodes.FCONST_0)); break;
            case Type.DOUBLE: l.add(new InsnNode(Opcodes.DCONST_0)); break;
            case Type.LONG: l.add(new InsnNode(Opcodes.LCONST_0)); break;
            case Type.OBJECT: case Type.ARRAY: l.add(new InsnNode(Opcodes.ACONST_NULL)); break;
            default: l.add(new InsnNode(Opcodes.ICONST_0));
        }
        return l;
    }
    static InsnList to_block() { InsnList l = new InsnList(); l.add(new TypeInsnNode(Opcodes.CHECKCAST, BL)); l.add(new FieldInsnNode(Opcodes.GETFIELD, BL, "block", "L" + BLK + ";")); return l; }
    static InsnList to_logic() { InsnList l = new InsnList(); l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, BLK, "getLogic", "()L" + BL + ";", false)); return l; }

    static final Object[][] CHAINS = {

        { new String[] { "F net/minecraft/client/option/GameSettings renderDistance Lnet/minecraft/client/option/EnumOption;", "F net/minecraft/client/option/EnumOption value Ljava/lang/Object;",
            "C net/minecraft/client/option/enums/RenderDistance", "F net/minecraft/client/option/enums/RenderDistance chunks I" }, "render_chunks", "(Ljava/lang/Object;)I" },
    };
    void chains(MethodNode m) {
        for (Object[] ch : CHAINS) {
            String[] want = (String[]) ch[0];
            for (AbstractInsnNode x = m.instructions.getFirst(); x != null; x = x.getNext()) {
                List<AbstractInsnNode> run = new ArrayList<>();
                AbstractInsnNode y = x;
                for (String w : want) {
                    while (y != null && y.getOpcode() < 0) y = y.getNext();
                    if (y == null || !w.equals(key(y))) { run = null; break; }
                    run.add(y);
                    y = y.getNext();
                }
                if (run == null) continue;
                m.instructions.insertBefore(run.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v8/Opt71", (String) ch[1], (String) ch[2], false));
                for (AbstractInsnNode r : run) m.instructions.remove(r);
                fixed++;
                x = m.instructions.getFirst();
            }
        }
    }
    static String key(AbstractInsnNode y) {
        if (y.getOpcode() == Opcodes.GETFIELD) { FieldInsnNode f = (FieldInsnNode) y; return "F " + f.owner + " " + f.name + " " + f.desc; }
        if (y.getOpcode() == Opcodes.CHECKCAST) return "C " + ((TypeInsnNode) y).desc;
        return "";
    }

    void there(MethodNode m, AbstractInsnNode x) {
        InsnList il = new InsnList();
        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "there", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
        il.add(new TypeInsnNode(Opcodes.CHECKCAST, BLK));
        m.instructions.insert(x, il);
    }

    Set<String> blocks_have, mixed;
    boolean on_game(String n) {
        if (blocks_have == null) {
            blocks_have = new HashSet<>(); mixed = new HashSet<>();
            Map<String, ClassNode> all = new HashMap<>(THEM);
            all.putAll(mine);
            for (ClassNode c : all.values()) {
                if ((c.access & Opcodes.ACC_INTERFACE) != 0) continue;
                boolean mx = !mix_targets(c).isEmpty();
                if (!mx && !blocky(c.name)) continue;
                Deque<String> q = new ArrayDeque<>(c.interfaces);
                while (!q.isEmpty()) {
                    String o = q.poll();
                    ClassNode i = modc(o);
                    if (i == null || !(mx ? mixed : blocks_have).add(o)) continue;
                    q.addAll(i.interfaces);
                }
            }
        }
        return blocks_have.contains(n) || mixed.contains(n);
    }

    void code(ClassNode c, MethodNode m) {
        if (m.instructions.size() == 0 || made.contains(m)) return;
        chains(m);
        AbstractInsnNode[] xs = m.instructions.toArray();
        Frame<BasicValue>[] fr = null;
        try { fr = new Analyzer<>(new Lenient(c)).analyze(c.name, m); }
        catch (AnalyzerException | RuntimeException ex) {

            log.accept("  older BTA: no types for " + c.name + "." + m.name + ": " + ex.getMessage());
        }
        boolean in_ctor = m.name.equals("<init>");
        boolean supered = false;
        Type ret = Type.getReturnType(m.desc);
        for (int i = 0; i < xs.length; i++) {
            AbstractInsnNode x = xs[i];
            Frame<BasicValue> f = fr == null ? null : fr[i];
            if (x instanceof MethodInsnNode) {
                MethodInsnNode mi = (MethodInsnNode) x;
                if (mi.name.equals("<init>") && mi.getOpcode() == Opcodes.INVOKESPECIAL) {
                    boolean sup_call = in_ctor && !supered && mi.owner.equals(c.superName);
                    if (sup_call) supered = true;
                    if (sup_call && mi.owner.equals(DYN) && mi.desc.equals("()V")) continue;
                    if (sup_call && world_ctor(m, mi) || color_ctor(m, mi)) continue;
                    if (repair_ctor(m, mi)) continue;
                    if (f != null) block_args(m, mi, f);
                    if (modc(mi.owner) == null) init(c, m, mi, sup_call);
                    continue;
                }
                if (mi.name.equals("getClass") && mi.desc.equals("()Ljava/lang/Class;") && f != null && f.getStackSize() > 0 && (rep(f.getStack(f.getStackSize() - 1)) == BLOCK || "java/lang/Object".equals(tn(f.getStack(f.getStackSize() - 1))))) {
                    mi.setOpcode(Opcodes.INVOKESTATIC); mi.owner = O71; mi.name = "kind"; mi.desc = "(Ljava/lang/Object;)Ljava/lang/Class;"; mi.itf = false;
                    fixed++;
                    continue;
                }
                if (halp(m, mi) || grid(c, m, mi)) continue;
                if (mi.name.equals("getBlock") && mi.desc.endsWith("I)L" + BLK + ";") && t71.containsKey(mi.owner)) there(m, mi);
                statics(mi);
                if (f != null) call(c, m, mi, f);
            } else if (x instanceof LdcInsnNode) {

                LdcInsnNode l = (LdcInsnNode) x;
                if (l.cst instanceof String && ((String) l.cst).startsWith(modid + ".") && noises.contains(((String) l.cst).substring(modid.length() + 1))) l.cst = modid + ":" + ((String) l.cst).substring(modid.length() + 1);
            } else if (x instanceof FieldInsnNode) {
                FieldInsnNode fi = (FieldInsnNode) x;
                if (grid_f(m, fi) || dyn_list(m, fi)) continue;
                if (gone_f(m, fi)) continue;
                statics(fi);

                if (fi.getOpcode() == Opcodes.GETSTATIC && fi.owner.equals(ITEM + "s") && fi.desc.equals("L" + ITEM + ";") && !fi.name.startsWith("BUCKET") && !m.name.equals("<clinit>")) {
                    InsnList il = new InsnList();
                    il.add(new LdcInsnNode(fi.name));
                    il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "item", "(" + fi.desc + "Ljava/lang/String;)" + fi.desc, false));
                    m.instructions.insert(fi, il);
                }
                if (f != null) field(c, m, fi, f);
            } else if (x instanceof TypeInsnNode) {
                TypeInsnNode t = (TypeInsnNode) x;
                if (t.getOpcode() == Opcodes.CHECKCAST || t.getOpcode() == Opcodes.INSTANCEOF) {

                    if (blocky(t.desc)) { m.instructions.insertBefore(t, new MethodInsnNode(Opcodes.INVOKESTATIC, H, "logic", "(Ljava/lang/Object;)Ljava/lang/Object;", false)); fixed++; }
                    else if (on_game(t.desc)) {
                        InsnList il = new InsnList();
                        il.add(new LdcInsnNode(Type.getObjectType(t.desc)));
                        il.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, t.getOpcode() == Opcodes.CHECKCAST && mixed.contains(t.desc) ? "stand" : "face", "(Ljava/lang/Object;Ljava/lang/Class;)Ljava/lang/Object;", false));
                        m.instructions.insertBefore(t, il);
                        fixed++;
                    }
                    else if (t.desc.equals(BLK)) { m.instructions.insertBefore(t, new MethodInsnNode(Opcodes.INVOKESTATIC, H, "block", "(Ljava/lang/Object;)Ljava/lang/Object;", false)); fixed++; }

                    else if (t.getOpcode() == Opcodes.INSTANCEOF && t.desc.startsWith("net/minecraft/server/entity/player/")) {
                        m.instructions.insertBefore(t, new LdcInsnNode(up_type(t.desc).replace('/', '.')));
                        m.instructions.set(t, new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "is", "(Ljava/lang/Object;Ljava/lang/String;)Z", false));
                        fixed++;
                    }
                } else if (t.getOpcode() == Opcodes.NEW && t.desc.equals("net/minecraft/client/render/block/model/BlockModelRenderBlocks")) {
                    new_to_factory(m, t, HL3, "renderBlocks");
                }
            } else if (f != null && x.getOpcode() == Opcodes.AALOAD && top(f, 1) != null && ("[L" + BLK + ";").equals(String.valueOf(top(f, 1).getType()))) {
                there(m, x);
            } else if (f != null && x.getOpcode() == Opcodes.ARETURN && ret.getSort() == Type.OBJECT && ret.getInternalName().equals(BLK)) {
                if (rep(top(f, 0)) == LOGIC) { m.instructions.insertBefore(x, to_block()); fixed++; }
            } else if (f != null && (x.getOpcode() == Opcodes.IF_ACMPEQ || x.getOpcode() == Opcodes.IF_ACMPNE)) {

                int l = rep(top(f, 1)), rr = rep(top(f, 0));
                if (l == LOGIC && rr == BLOCK) m.instructions.insertBefore(x, new InsnNode(Opcodes.SWAP));
                if (l + rr == LOGIC + BLOCK && l != NONE && rr != NONE) { m.instructions.insertBefore(x, a_block()); fixed++; }
            } else if (f != null && x.getOpcode() == Opcodes.AASTORE) {
                BasicValue arr = top(f, 2);
                if (arr != null && arr.getType() != null && arr.getType().getDescriptor().equals("[L" + BLK + ";") && rep(top(f, 0)) == LOGIC) { m.instructions.insertBefore(x, to_block()); fixed++; }
            }
        }
    }
    static final String DIM = "net/minecraft/core/world/Dimension";
    static BasicValue top(Frame<BasicValue> f, int d) { int n = f.getStackSize() - 1 - d; return n < 0 ? null : f.getStack(n); }

    void init(ClassNode c, MethodNode m, MethodInsnNode mi, boolean sup_call) {
        Type[] a = Type.getArgumentTypes(mi.desc);
        boolean blk = mi.owner.equals(BLK) || blocky(mi.owner), itm = !blk && itemy(mi.owner);
        if (!blk && !itm) { if (modc(mi.owner) == null) other_init(m, mi); return; }
        String head = a.length >= 2 ? a[0].getDescriptor() + a[1].getDescriptor() : "";
        if (blk && sup_call && mi.owner.equals(BLK) && mix.containsKey(c.name)) {

            InsnList pre = new InsnList();
            for (int k = a.length - 1; k >= 0; k--) pre.add(new InsnNode(a[k].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
            pre.add(new InsnNode(Opcodes.ACONST_NULL)); pre.add(new InsnNode(Opcodes.ACONST_NULL));
            m.instructions.insertBefore(mi, pre);
            mi.owner = BL; mi.desc = "(L" + BLK + ";Lnet/minecraft/core/block/material/Material;)V";
            fixed++;
            return;
        }
        if (blk) {

            boolean cut = head.equals("L" + BLK + ";I");
            String up = up_type(mi.owner);
            if (!head.equals("Ljava/lang/String;I") && !(cut && (up.contains("Slab") || up.contains("Stairs")))) { left++; log.accept("  older BTA: block constructor not (key, id, ..): " + mi.owner + mi.desc + " in " + c.name); return; }
            InsnList pre = new InsnList();
            int[] loc = spill(m, pre, a);
            pre.add(new LdcInsnNode(modid));
            if (cut) pre.add(new LdcInsnNode(up.contains("Slab") ? "slab." : "stairs."));
            pre.add(new VarInsnNode(Opcodes.ALOAD, loc[0]));
            pre.add(new VarInsnNode(Opcodes.ILOAD, loc[1]));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, cut ? "make_of" : "make", cut ? "(Ljava/lang/String;Ljava/lang/String;L" + BLK + ";I)L" + BLK + ";" : "(Ljava/lang/String;Ljava/lang/String;I)L" + BLK + ";", false));
            StringBuilder nd = new StringBuilder("(L" + BLK + ";");
            if (cut) { pre.add(new VarInsnNode(Opcodes.ALOAD, loc[0])); nd.append("L" + BLK + ";"); }

            else if (a.length == 2 && !have73(up, nd + ")V") && have73(up, nd + "L" + BLK + ";)V")) { pre.add(new InsnNode(Opcodes.DUP)); nd.append("L" + BLK + ";"); }

            boolean portal = up.equals("net/minecraft/core/block/BlockLogicPortal") && mi.desc.equals("(Ljava/lang/String;IIII)V");
            for (int k = 2; k < a.length; k++) {
                pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
                if (portal) pre.add(k == 2 ? new MethodInsnNode(Opcodes.INVOKESTATIC, H, "portal_to", "(I)L" + DIM + ";", false) : new MethodInsnNode(Opcodes.INVOKESTATIC, BLK + "s", "getBlock", "(I)L" + BLK + ";", false));
                nd.append(portal ? k == 2 ? "L" + DIM + ";" : "L" + BLK + ";" : a[k].getDescriptor());
            }
            m.instructions.insertBefore(mi, pre);
            boolean plain = mi.owner.equals(BLK);
            if (plain) {
                mi.owner = BL;

                if (!sup_call) for (AbstractInsnNode y = mi.getPrevious(); y != null; y = y.getPrevious())
                    if (y.getOpcode() == Opcodes.NEW && ((TypeInsnNode) y).desc.equals(BLK)) { ((TypeInsnNode) y).desc = BL; break; }
            }
            mi.desc = nd.append(")V").toString();
            InsnList post = new InsnList();
            if (sup_call) post.add(new VarInsnNode(Opcodes.ALOAD, 0));
            else post.add(new InsnNode(Opcodes.DUP));
            post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "bind", "(Ljava/lang/Object;)V", false));
            if (!sup_call && plain) post.add(to_block());
            m.instructions.insert(mi, post);
            fixed++;
            return;
        }

        String rest;
        InsnList pre = new InsnList();
        int[] loc = spill(m, pre, a);
        if (a.length >= 1 && a[0].getSort() == Type.INT) {
            pre.add(new LdcInsnNode(modid)); pre.add(new VarInsnNode(Opcodes.ILOAD, loc[0]));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HL3, "itemKey", "(Ljava/lang/String;I)Ljava/lang/String;", false));
            pre.add(new LdcInsnNode(modid)); pre.add(new VarInsnNode(Opcodes.ILOAD, loc[0]));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HL3, "itemNs", "(Ljava/lang/String;I)Ljava/lang/String;", false));
            rest = mi.desc.substring(1);
        } else if (head.equals("Ljava/lang/String;I")) {
            pre.add(new VarInsnNode(Opcodes.ALOAD, loc[0]));
            pre.add(new LdcInsnNode(modid)); pre.add(new VarInsnNode(Opcodes.ALOAD, loc[0]));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HL3, "itemNsOf", "(Ljava/lang/String;Ljava/lang/String;)Ljava/lang/String;", false));
            rest = mi.desc.substring(1 + "Ljava/lang/String;".length());

            for (int k = 1; k < a.length; k++) pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
            mi.desc = "(Ljava/lang/String;Ljava/lang/String;" + rest;
            food(mi, pre);
            m.instructions.insertBefore(mi, pre);
            fixed++;
            return;
        } else { left++; return; }
        for (int k = 0; k < a.length; k++) pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
        mi.desc = "(Ljava/lang/String;Ljava/lang/String;" + rest;
        food(mi, pre);
        m.instructions.insertBefore(mi, pre);
        fixed++;
    }

    static boolean have73(String owner, String desc) { List<String> l = ctors73().get(owner); return l != null && l.contains(desc); }

    void food(MethodInsnNode mi, InsnList pre) {
        if (!up_type(mi.owner).equals("net/minecraft/core/item/ItemFood")) return;
        String h = "(Ljava/lang/String;Ljava/lang/String;II", want = h + "IZI)V";
        if (!have73("net/minecraft/core/item/ItemFood", want)) return;
        if (mi.desc.equals(h + "Z)V")) { pre.add(new InsnNode(Opcodes.ICONST_0)); pre.add(new InsnNode(Opcodes.SWAP)); pre.add(new InsnNode(Opcodes.ICONST_1)); mi.desc = want; }
        else if (mi.desc.equals(h + "ZI)V")) {

            pre.add(new InsnNode(Opcodes.ICONST_0)); pre.add(new InsnNode(Opcodes.DUP_X2)); pre.add(new InsnNode(Opcodes.POP));
            mi.desc = want;
        }
    }

    static void tidy(MethodNode m, int base) {
        Map<Integer, Integer> st = new HashMap<>(), ld = new HashMap<>();
        for (AbstractInsnNode x : m.instructions) {
            if (x instanceof VarInsnNode v && v.var >= base) (v.getOpcode() >= Opcodes.ISTORE && v.getOpcode() <= Opcodes.ASTORE ? st : ld).merge(v.var, 1, Integer::sum);
            else if (x instanceof org.objectweb.asm.tree.IincInsnNode v && v.var >= base) ld.merge(v.var, 99, Integer::sum);
        }
        for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof VarInsnNode v) || v.var < base || v.getOpcode() < Opcodes.ISTORE || v.getOpcode() > Opcodes.ASTORE || st.get(v.var) != 1) continue;
            AbstractInsnNode p = v.getPrevious();
            if (p == null || p.getOpcode() != Opcodes.ACONST_NULL && konst(p) == null) continue;
            int n = ld.getOrDefault(v.var, 0);
            if (n == 1) {
                AbstractInsnNode use = null;
                for (AbstractInsnNode y : m.instructions) if (y instanceof VarInsnNode u && u.var == v.var && u != v) use = y;
                if (use == null) continue;
                m.instructions.set(use, p.clone(null));
            } else if (n != 0) continue;
            m.instructions.remove(p);
            m.instructions.remove(v);
        }
    }
    static int[] spill(MethodNode m, InsnList at, Type[] a) {
        int[] loc = new int[a.length];
        for (int k = 0; k < a.length; k++) { loc[k] = m.maxLocals; m.maxLocals += a[k].getSize(); }
        for (int k = a.length - 1; k >= 0; k--) at.add(new VarInsnNode(a[k].getOpcode(Opcodes.ISTORE), loc[k]));
        return loc;
    }

    void block_args(MethodNode m, MethodInsnNode mi, Frame<BasicValue> f) {
        Type[] a = Type.getArgumentTypes(mi.desc);
        InsnList[] fix = new InsnList[a.length];
        boolean any = false;
        for (int k = 0; k < a.length; k++) {
            if (a[k].getSort() != Type.OBJECT) continue;
            int have = rep(top(f, a.length - 1 - k));
            String want = a[k].getInternalName();
            if (want.equals(BLK) && have == LOGIC) fix[k] = to_block();
            else if (blocky(want) && have == BLOCK) { fix[k] = to_logic(); fix[k].add(new TypeInsnNode(Opcodes.CHECKCAST, want)); }
            any |= fix[k] != null;
        }
        if (!any) return;
        InsnList pre = new InsnList();
        int[] loc = spill(m, pre, a);
        for (int k = 0; k < a.length; k++) {
            pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
            if (fix[k] != null) pre.add(fix[k]);
        }
        m.instructions.insertBefore(mi, pre);
        fixed++;
    }

    static MethodInsnNode a_block() { return new MethodInsnNode(Opcodes.INVOKESTATIC, H, "block", "(Ljava/lang/Object;)Ljava/lang/Object;", false); }

    void call(ClassNode c, MethodNode m, MethodInsnNode mi, Frame<BasicValue> f) {
        Type[] a = Type.getArgumentTypes(mi.desc);
        boolean stat = mi.getOpcode() == Opcodes.INVOKESTATIC;
        int[] arep = new int[a.length];
        boolean args_fix = false;
        for (int k = 0; k < a.length; k++) {
            BasicValue bv = top(f, a.length - 1 - k);
            arep[k] = rep(bv);

            if (Vt.BACK && !takes_any(mi) && a[k].getSort() == Type.OBJECT && a[k].getInternalName().equals(ENT) && bv != null && bv.getType() != null && bv.getType().getSort() == Type.OBJECT && under(bv.getType().getInternalName(), FX)) { arep[k] = NOBODY; args_fix = true; }
            if (a[k].getSort() == Type.OBJECT && a[k].getInternalName().equals(BLK) && arep[k] == LOGIC) args_fix = true;
            else if (a[k].getSort() == Type.OBJECT && blocky(a[k].getInternalName()) && arep[k] == BLOCK) args_fix = true;
        }
        int rr = stat ? NONE : rep(top(f, a.length));
        String owner = mi.owner;
        boolean blockish = !stat && (owner.equals(BLK) || blocky(owner)) && !mod_declares(owner, mi.name, mi.desc, true);

        boolean from_old_block = blockish && rr != NONE && (owner.equals(BLK) || modc(owner) != null
                || !MADE_M.contains(mi.name) && member(owner, mi.name, mi.desc, true) == null && !m73(up_type(owner), mi.name, up_desc(mi.desc)));
        int op = mi.getOpcode();

        if (op == Opcodes.INVOKEVIRTUAL && under(c.name, BMOD) && (owner.equals(BLK) || blocky(owner))) {
            boolean st = mi.name.equals("setBlockBoundsBasedOnState") && a.length == 4;
            if (st || mi.name.equals("setBlockBounds") && mi.desc.equals("(DDDDDD)V")) {
                m.instructions.set(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, H, st ? "based" : "bounds", st ? "(Ljava/lang/Object;Ljava/lang/Object;III)V" : "(Ljava/lang/Object;DDDDDD)V", false));
                fixed++;
                return;
            }
        }
        String nown = owner, nname = mi.name, ndesc = mi.desc;
        int[] map = null;
        Object[] extra = null;
        InsnList recv = null;

        if (!from_old_block && !(owner.equals(BLK) || blocky(owner)) && !mod_declares(owner, mi.name, mi.desc, true)) {
            Object[] e = adapt(owner, mi.name, mi.desc);
            String go = game_owner(owner);
            if (e == null && go != null) e = boxed(go, mi.name, mi.desc);
            if (e == null && go != null && !m73(up_type(go), mi.name, up_desc(mi.desc))) e = guess(go, mi.name, mi.desc);
            if (e == null && go != null && !m73(up_type(go), mi.name, up_desc(mi.desc))) e = renamed(go, mi.name, mi.desc);
            if (e != null && go != null && !m73(up_type(go), mi.name, up_desc(mi.desc))) { nname = (String) e[2]; ndesc = (String) e[3]; map = (int[]) e[4]; extra = e.length > 5 ? (Object[]) e[5] : null; }
        }
        if (!from_old_block && !args_fix && map == null) return;
        if (from_old_block) {
            Object[] e = adapt(owner, mi.name, mi.desc);
            String up = up_desc(mi.desc);
            boolean on_block73 = m73(BLK, mi.name, up);
            if (rr == LOGIC) {
                if (e != null && m73(BL, (String) e[2], up_desc((String) e[3]))) { nname = (String) e[2]; ndesc = (String) e[3]; map = (int[]) e[4]; if (owner.equals(BLK)) nown = BL; }
                else if (m73(BL, mi.name, up)) { if (owner.equals(BLK)) nown = BL; }
                else {

                    if (!on_block73) { left++; if (!owner.equals(BLK)) return; }
                    recv = to_block(); nown = BLK; op = Opcodes.INVOKEVIRTUAL;
                }
            } else {
                if (on_block73) { if (!args_fix) return; }
                else if (e != null && m73(BL, (String) e[2], up_desc((String) e[3]))) { recv = to_logic(); nown = BL; nname = (String) e[2]; ndesc = (String) e[3]; map = (int[]) e[4]; op = Opcodes.INVOKEVIRTUAL; }
                else if (m73(BL, mi.name, up)) { recv = to_logic(); nown = BL; op = Opcodes.INVOKEVIRTUAL; }
                else { left++; return; }
            }
        }
        Type[] na = Type.getArgumentTypes(ndesc);
        InsnList pre = new InsnList();
        int[] loc = spill(m, pre, a);
        if (recv != null) pre.add(recv);
        int[] from = new int[na.length];
        Arrays.fill(from, -1);
        if (map == null) for (int k = 0; k < Math.min(a.length, na.length); k++) from[k] = k;
        else for (int k = 0; k < a.length && k < map.length; k++) if (map[k] >= 0) from[map[k]] = k;

        int mbox = -1;
        if (!stat && recv == null && under(owner, BMOD)) for (int j = 0; j < na.length && mbox < 0; j++) if (from[j] < 0 && na[j].getDescriptor().equals(AB)) {
            mbox = m.maxLocals++;
            pre.add(new InsnNode(Opcodes.DUP));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "model_box", "(Ljava/lang/Object;)" + AB, false));
            pre.add(new VarInsnNode(Opcodes.ASTORE, mbox));
        }
        for (int j = 0; j < na.length; j++) {
            int k = from[j];
            if (k < 0 && mbox >= 0 && na[j].getDescriptor().equals(AB)) { pre.add(new VarInsnNode(Opcodes.ALOAD, mbox)); continue; }
            if (k < 0) { if (extra != null && j < extra.length && extra[j] != null) pre.add(push(na[j], extra[j])); else pre.add(dflt(na[j])); continue; }
            if (arep[k] == NOBODY) { pre.add(new InsnNode(Opcodes.ACONST_NULL)); continue; }
            pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
            if (na[j].getDescriptor().equals(AB) && a[k].getSort() == Type.OBJECT && (a[k].getInternalName().equals(BLK) || blocky(a[k].getInternalName()))) pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "box", "(Ljava/lang/Object;)" + AB, false));
            else if (a[k].getSort() == Type.OBJECT && a[k].getInternalName().equals(BLK) && arep[k] == LOGIC) pre.add(to_block());
            else if (a[k].getSort() == Type.OBJECT && blocky(a[k].getInternalName()) && arep[k] == BLOCK) { pre.add(to_logic()); pre.add(new TypeInsnNode(Opcodes.CHECKCAST, a[k].getInternalName())); }
            else if (map != null) pre.add(conv(a[k], na[j]));
        }
        m.instructions.insertBefore(mi, pre);
        if (op == Opcodes.INVOKESPECIAL && !nown.equals(owner) && !nown.equals(c.superName) && !nown.equals(BL)) op = Opcodes.INVOKEVIRTUAL;
        mi.itf &= nown.equals(owner);
        mi.setOpcode(op); mi.owner = nown; mi.name = nname; mi.desc = ndesc;
        fixed++;
    }

    void other_init(MethodNode m, MethodInsnNode mi) {
        if (old_ctor(m, mi)) return;
        String o73 = up_type(mi.owner);
        List<String> have = ctors73().get(o73);
        if (have == null || have.contains(up_desc(mi.desc))) return;
        Object[] e = adapt(mi.owner, "<init>", mi.desc);
        if (e == null) e = guess(mi.owner, "<init>", mi.desc);
        if (e == null) return;
        Type[] a = Type.getArgumentTypes(mi.desc), na = Type.getArgumentTypes((String) e[3]);
        int[] map = (int[]) e[4];
        Object[] extra = e.length > 5 ? (Object[]) e[5] : null;
        InsnList pre = new InsnList();
        int[] loc = spill(m, pre, a);
        int[] from = new int[na.length];
        Arrays.fill(from, -1);
        for (int k = 0; k < a.length && k < map.length; k++) if (map[k] >= 0) from[map[k]] = k;
        for (int j = 0; j < na.length; j++) {
            int k = from[j];
            if (k < 0) { if (extra != null && j < extra.length && extra[j] != null) pre.add(push(na[j], extra[j])); else pre.add(dflt(na[j])); continue; }
            pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
            pre.add(conv(a[k], na[j]));
        }
        m.instructions.insertBefore(mi, pre);
        mi.desc = (String) e[3];
        fixed++;
    }

    static final String[][] OLD_CTORS = {
        {"net/minecraft/core/world/generate/feature/WorldFeatureOre (IIZ)V", "openhouse/v8/Ore71", "map", "(IZ)Ljava/lang/Object;",
         "net/minecraft/core/world/generate/feature/WorldFeatureOre$OreMap", "(Lnet/minecraft/core/world/generate/feature/WorldFeatureOre$OreMap;I)V", "0 2", "1"},
    };

    static final Map<String, String> COLORS = Map.of("Grass", "grass", "TallGrass", "grass", "LeavesOak", "oak", "Water", "water");
    boolean color_ctor(MethodNode m, MethodInsnNode mi) {
        if (!mi.owner.startsWith(BC)) return false;
        String n = mi.desc.equals("()V") ? COLORS.get(mi.owner.substring(BC.length())) : null;
        if (n != null) m.instructions.insertBefore(mi, new LdcInsnNode(n));
        else if (!mi.owner.equals(BC + "Leaves") || !mi.desc.equals("(Ljava/lang/String;)V")) return false;
        colorizer(m, mi);
        mi.desc = "(L" + CZ + ";)V";
        return true;
    }
    void colorizer(MethodNode m, AbstractInsnNode at) {
        m.instructions.insertBefore(at, new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "colorizer", "(Ljava/lang/String;)Ljava/lang/Object;", false));
        m.instructions.insertBefore(at, new TypeInsnNode(Opcodes.CHECKCAST, CZ));
        fixed++;
    }

    static final String ACH = "net/minecraft/core/achievement/Achievement", STAT = "net/minecraft/core/achievement/stat/Stat", A71 = "openhouse/v8/Ach71",
            NS = "net/minecraft/core/util/collection/NamespaceID";
    boolean stat_ctor(MethodNode m, MethodInsnNode mi) {
        boolean ach = mi.owner.equals(ACH) && mi.desc.startsWith("(ILjava/lang/String;II"), stat = mi.owner.equals(STAT) && mi.desc.startsWith("(ILjava/lang/String;"),
                mob = mi.owner.equals(STAT + "Mob") && mi.desc.equals("(ILjava/lang/String;Ljava/lang/String;)V");
        if (!ach && !stat && !mob) return false;
        Type[] a = Type.getArgumentTypes(mi.desc);
        InsnList pre = new InsnList();
        int[] loc = spill(m, pre, a);
        pre.add(new LdcInsnNode(modid));
        pre.add(new VarInsnNode(Opcodes.ALOAD, loc[1]));
        if (ach) { pre.add(new VarInsnNode(Opcodes.ILOAD, loc[2])); pre.add(new VarInsnNode(Opcodes.ILOAD, loc[3])); }
        pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, A71, ach ? "id" : "stat_id", "(Ljava/lang/String;Ljava/lang/String;" + (ach ? "II" : "") + ")L" + NS + ";", false));
        pre.add(new VarInsnNode(Opcodes.ALOAD, loc[1]));
        if (ach) {
            pre.add(new VarInsnNode(a[4].getOpcode(Opcodes.ILOAD), loc[4]));
            if (a[4].getSort() == Type.INT) pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "java/lang/Integer", "valueOf", "(I)Ljava/lang/Integer;", false));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, A71, "icon", "(Ljava/lang/Object;)Lnet/minecraft/core/item/IItemConvertible;", false));
            pre.add(new VarInsnNode(Opcodes.ALOAD, loc[5]));
            mi.desc = "(L" + NS + ";Ljava/lang/String;Lnet/minecraft/core/item/IItemConvertible;L" + ACH + ";)V";
        } else if (mob) {
            pre.add(new LdcInsnNode(modid)); pre.add(new VarInsnNode(Opcodes.ALOAD, loc[2]));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HL3, "entity_id", "(Ljava/lang/String;Ljava/lang/String;)L" + NS + ";", false));
            mi.desc = "(L" + NS + ";Ljava/lang/String;L" + NS + ";)V";
        } else {
            for (int k = 2; k < a.length; k++) pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k]));
            mi.desc = "(L" + NS + ";" + mi.desc.substring(2);
        }
        m.instructions.insertBefore(mi, pre);
        fixed++;
        return true;
    }

    static final String WT = "net/minecraft/core/world/type/WorldType";
    boolean world_ctor(MethodNode m, MethodInsnNode mi) {
        if (!mi.name.equals("<init>") || !mi.owner.startsWith("net/minecraft/core/world/type/")) return false;
        String w = "(Ljava/lang/String;Lnet/minecraft/core/world/weather/Weather;Lnet/minecraft/core/world/wind/";
        boolean full = mi.desc.startsWith(w + "WindManager;Z[F") || mi.desc.startsWith(w + "WindProvider;Z[F");

        boolean shrt = !full && Type.getArgumentTypes(mi.desc).length == 4 && (mi.desc.startsWith(w + "WindManager;") || mi.desc.startsWith(w + "WindProvider;"));
        if (!full && !shrt) return false;
        InsnList pre = new InsnList();
        if (full) pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "world_props", "(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;Z[FLjava/lang/Object;)Ljava/lang/Object;", false));
        else pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "world_props", "(Ljava/lang/String;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;", false));
        pre.add(new TypeInsnNode(Opcodes.CHECKCAST, WT + "$Properties"));
        m.instructions.insertBefore(mi, pre);
        mi.desc = "(L" + WT + "$Properties;)V";

        if (m.name.equals("<init>")) {
            InsnList post = new InsnList();
            post.add(new VarInsnNode(Opcodes.ALOAD, 0));
            post.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "world_fill", "(Ljava/lang/Object;)V", false));
            m.instructions.insert(mi, post);
        }
        fixed++;
        return true;
    }
    boolean old_ctor(MethodNode m, MethodInsnNode mi) {
        if (stat_ctor(m, mi)) return true;
        String key = up_type(mi.owner) + " " + mi.desc;
        for (String[] r : OLD_CTORS) {
            if (!r[0].equals(key)) continue;
            List<String> have = ctors73().get(up_type(mi.owner));
            if (have == null || !have.contains(r[5])) return false;
            Type[] a = Type.getArgumentTypes(mi.desc);
            InsnList pre = new InsnList();
            int[] loc = spill(m, pre, a);
            for (String s : r[6].split(" ")) { int k = Integer.parseInt(s); pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k])); }
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, r[1], r[2], r[3], false));
            pre.add(new TypeInsnNode(Opcodes.CHECKCAST, r[4]));
            for (String s : r[7].split(" ")) { int k = Integer.parseInt(s); pre.add(new VarInsnNode(a[k].getOpcode(Opcodes.ILOAD), loc[k])); }
            m.instructions.insertBefore(mi, pre);
            mi.desc = r[5];
            log.accept("  older BTA: " + key + " -> " + r[1] + "." + r[2]);
            fixed++;
            return true;
        }
        return false;
    }

    boolean packs(Type a, Type b) {
        return b.getSort() == Type.ARRAY && b.getDimensions() == 1 && a.getSort() == Type.OBJECT && b.getElementType().getSort() == Type.OBJECT
                && !a.getInternalName().equals("java/lang/Object") && under73(a.getInternalName(), b.getElementType().getInternalName());
    }
    boolean under73(String x, String y) {
        for (String o = x; o != null; ) {
            if (o.equals(y)) return true;
            ClassNode n = node73(o);
            if (n == null) return false;
            if (n.interfaces.contains(y)) return true;
            o = n.superName;
        }
        return false;
    }

    String narrow73(String owner, String name, String desc) {
        Type t = Type.getType(desc);
        if (t.getSort() != Type.OBJECT) return null;
        String want = up_type(t.getInternalName()), nn = member(owner, name, desc, false);

        if (nn != null) name = nn;
        for (String o = up_type(owner); o != null; ) {
            List<String[]> fs = f73(o);
            if (fs != null) for (String[] f : fs) {
                if (!f[0].equals(name)) continue;
                Type t73 = Type.getType(f[1]);
                if (t73.getSort() != Type.OBJECT || t73.getInternalName().equals(want) || !under73(t73.getInternalName(), want)) return null;
                String n73 = t73.getInternalName(), b = null;
                for (Map.Entry<String, String> e : cls.entrySet()) if (e.getValue().equals(n73)) { if (b != null) return null; b = e.getKey(); }
                return name + " L" + (b != null ? b : n73) + ";";
            }
            ClassNode c = node73(o);
            o = c == null ? null : c.superName;
        }
        return null;
    }
    void narrowed() {
        Map<String, String> shadow = new HashMap<>();
        for (ClassNode c : mine.values()) {
            List<String> ts = mix.get(c.name);
            if (ts == null || ts.isEmpty()) continue;
            for (FieldNode f : c.fields) {
                boolean sh = false;
                for (List<AnnotationNode> l : Arrays.asList(f.visibleAnnotations, f.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) sh |= a.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;");
                if (!sh) continue;
                String nd = narrow73(ts.get(0), f.name, f.desc);
                if (nd == null) continue;
                shadow.put(c.name + " " + f.name + " " + f.desc, nd);
                log.accept("  older BTA: @Shadow " + c.name + "." + f.name + " " + f.desc + " -> " + nd);
                f.name = nd.substring(0, nd.indexOf(' ')); f.desc = nd.substring(nd.indexOf(' ') + 1); f.signature = null;
            }
        }
        for (ClassNode c : mine.values()) for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof FieldInsnNode fi)) continue;
            String nd = shadow.get(fi.owner + " " + fi.name + " " + fi.desc);
            if (nd == null && modc(fi.owner) == null) nd = narrow73(fi.owner, fi.name, fi.desc);
            if (nd == null) continue;
            fi.name = nd.substring(0, nd.indexOf(' ')); nd = nd.substring(nd.indexOf(' ') + 1);
            if (fi.getOpcode() == Opcodes.PUTFIELD || fi.getOpcode() == Opcodes.PUTSTATIC) m.instructions.insertBefore(fi, new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(nd).getInternalName()));
            fi.desc = nd;
            fixed++;
        }
    }

    static Map<String, List<String>> BY_NAME;
    static synchronized Map<String, List<String>> by_name() {
        if (BY_NAME != null) return BY_NAME;
        BY_NAME = new HashMap<>();
        for (String k : m73set()) {
            String[] p = k.split(" ");
            if (p.length == 3) BY_NAME.computeIfAbsent(p[0] + " " + p[1], z -> new ArrayList<>()).add(p[2]);
        }
        return BY_NAME;
    }
    Object[] guess(String go, String name, String desc) {
        String key = go + " " + name + desc;
        if (ADAPT.containsKey(key)) return ADAPT.get(key);
        String ud = up_desc(desc);
        Type[] oa = Type.getArgumentTypes(ud);
        Type or = Type.getReturnType(ud);
        Map<String, String> back = new HashMap<>();
        for (Map.Entry<String, String> e : cls.entrySet()) back.merge(e.getValue(), e.getKey(), (x, y) -> "?");
        for (String o = up_type(go); o != null; ) {
            List<String> ds = name.equals("<init>") ? ctors73().get(o) : by_name().get(o + " " + name);
            String hit = null; int[] hmap = null; int n = 0, fewest = Integer.MAX_VALUE;
            if (ds != null) for (String d : ds) {
                if (!Type.getReturnType(d).equals(or)) continue;
                Type[] da = Type.getArgumentTypes(d);
                int[] mp = place(oa, da, null, null);
                if (mp == null && da.length == oa.length) {
                    boolean ok = true, any = false;
                    for (int i = 0; i < oa.length && ok; i++) { boolean p = packs(oa[i], da[i]); any |= p; ok = oa[i].equals(da[i]) || p; }
                    if (ok && any) { mp = new int[oa.length]; for (int i = 0; i < mp.length; i++) mp[i] = i; }
                }
                if (mp == null) continue;
                int extra = Type.getArgumentTypes(d).length - oa.length;
                if (extra < fewest) { fewest = extra; n = 1; hit = d; hmap = mp; } else if (extra == fewest) n++;
            }
            if (n == 1) {
                Type[] na = Type.getArgumentTypes(hit), ao = Type.getArgumentTypes(desc);
                StringBuilder nd = new StringBuilder("(");
                for (int j = 0; j < na.length; j++) {
                    int k = -1;
                    for (int i = 0; i < hmap.length; i++) if (hmap[i] == j) k = i;
                    if (k >= 0 && packs(oa[k], na[j])) {
                        String b = back.get(na[j].getElementType().getInternalName());
                        if ("?".equals(b)) return null;
                        nd.append("[L").append(b != null ? b : na[j].getElementType().getInternalName()).append(';');
                        continue;
                    }
                    if (k >= 0) { nd.append(ao[k].getDescriptor()); continue; }
                    if (na[j].getSort() != Type.OBJECT) { nd.append(na[j].getDescriptor()); continue; }
                    String b = back.get(na[j].getInternalName());
                    if ("?".equals(b)) return null;
                    nd.append(b != null ? "L" + b + ";" : na[j].getDescriptor());
                }
                nd.append(')').append(Type.getReturnType(desc).getDescriptor());
                Object[] e = { name, desc, name, nd.toString(), hmap, modes73(o + " " + name + hit, na.length) };
                ADAPT.put(key, e);
                log.accept("  older BTA: guessed " + go + "." + name + desc + " = 7.3's " + o + "." + name + hit);
                Fuzzy.guessed("older-args", go + "." + name + desc, o + "." + name + hit, 0.9);
                return e;
            }
            if (n > 1 || name.equals("<init>")) return null;
            ClassNode c = node73(o);
            o = c == null ? null : c.superName;
        }
        return null;
    }

    Object[] renamed(String go, String name, String desc) {
        String key = go + " " + name + desc + " ~";
        if (ADAPT.containsKey(key)) return ADAPT.get(key);
        String ud = up_desc(desc);
        Object[] e = null;
        for (String o = up_type(go); o != null && e == null; ) {
            String hit = null; int n = 0;
            String pre = o + " ";
            for (String k : m73set()) {
                if (!k.startsWith(pre)) continue;
                String[] p = k.split(" ");
                if (p.length != 3 || !p[2].equals(ud) || p[1].equals(name) || p[1].startsWith("<")) continue;
                String a = p[1], b = name;
                String lo = a.length() < b.length() ? a : b, hi = a.length() < b.length() ? b : a;
                if (lo.length() < 8 || !hi.startsWith(lo) || hi.length() - lo.length() > 4 || !Character.isUpperCase(hi.charAt(lo.length()))) continue;
                hit = p[1]; n++;
            }
            if (n == 1) {
                int[] mp = new int[Type.getArgumentTypes(desc).length];
                for (int i = 0; i < mp.length; i++) mp[i] = i;
                e = new Object[] { name, desc, hit, desc, mp };
                log.accept("  older BTA: renamed " + go + "." + name + desc + " = 7.3's " + o + "." + hit);
                Fuzzy.guessed("older-rename", go + "." + name + desc, o + "." + hit + ud, 0.8);
            }
            if (n > 1) break;
            ClassNode c = node73(o);
            o = c == null ? null : c.superName;
        }
        ADAPT.put(key, e);
        return e;
    }

    String game_owner(String n) { for (String o = n; o != null; o = sup(o)) if (modc(o) == null) return o; return null; }

    static final Set<String> SHUT = Set.of("id", "key", "blockMaterial");

    void field(ClassNode c, MethodNode m, FieldInsnNode fi, Frame<BasicValue> f) {
        int op = fi.getOpcode();
        if (op == Opcodes.PUTFIELD || op == Opcodes.PUTSTATIC) {

            if (fi.desc.equals("L" + BLK + ";") && rep(top(f, 0)) == LOGIC) { m.instructions.insertBefore(fi, to_block()); fixed++; }
        }
        if (op != Opcodes.GETFIELD && op != Opcodes.PUTFIELD) return;
        boolean get = op == Opcodes.GETFIELD;
        int rr = rep(top(f, get ? 0 : 1));
        if (rr == NONE || !(fi.owner.equals(BLK) || blocky(fi.owner)) || modc(fi.owner) == null && !(get && SHUT.contains(fi.name)) && f73(up_type(fi.owner), fi.name, up_fd(fi.desc))) return;
        if (mod_declares(fi.owner, fi.name, fi.desc, false)) return;
        String own73 = rr == LOGIC ? BL : BLK;
        InsnList l = new InsnList();
        if (get && fi.name.equals("id") && fi.desc.equals("I")) l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, own73, "id", "()I", false));
        else if (get && fi.name.equals("blockMaterial")) l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, own73, "getMaterial", "()" + fi.desc, false));
        else if (get && fi.name.equals("key") && fi.desc.equals("Ljava/lang/String;")) l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, own73, "getKey", "()Ljava/lang/String;", false));
        else if (BOUNDS.contains(fi.name) && fi.desc.equals("D")) {
            if (get) {
                if (under(c.name, BMOD)) l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "box", "(Ljava/lang/Object;)" + AB, false));
                else {
                    if (rr == BLOCK) l.add(to_logic());
                    l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, BL, "getBoundsRaw", "()L" + AABB + ";", false));
                }
                l.add(new FieldInsnNode(Opcodes.GETFIELD, AABB, fi.name, "D"));
            } else {
                l.add(new LdcInsnNode(new ArrayList<>(Arrays.asList("minX", "minY", "minZ", "maxX", "maxY", "maxZ")).indexOf(fi.name)));
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, H, "bound", "(Ljava/lang/Object;DI)V", false));
            }
        } else {
            String n73 = F71.getOrDefault(fi.name, fi.name);
            if (rr == LOGIC && f73(BL, n73, fi.desc)) { fi.owner = BL; fi.name = n73; fixed++; return; }
            if (!f73(BLK, n73, fi.desc)) { left++; return; }
            if (rr == BLOCK) { if (!n73.equals(fi.name)) { fi.name = n73; fixed++; } return; }
            Type ft = Type.getType(fi.desc);
            if (get) { l.add(to_block()); l.add(new FieldInsnNode(Opcodes.GETFIELD, BLK, n73, fi.desc)); }
            else if (ft.getSize() == 1) { l.add(new InsnNode(Opcodes.SWAP)); l.add(to_block()); l.add(new InsnNode(Opcodes.SWAP)); l.add(new FieldInsnNode(Opcodes.PUTFIELD, BLK, n73, fi.desc)); }
            else { left++; return; }
        }
        if (l.size() == 0) { left++; return; }
        m.instructions.insertBefore(fi, l);
        m.instructions.remove(fi);
        fixed++;
    }

    boolean gone_f(MethodNode m, FieldInsnNode fi) {
        boolean get = fi.getOpcode() == Opcodes.GETFIELD;
        InsnList l = new InsnList();
        if (get && fi.name.equals("blockID") && fi.desc.equals("I") && under(fi.owner, "net/minecraft/core/item/block/ItemBlock")) {
            if (mod_declares(fi.owner, fi.name, fi.desc, false)) return false;
            l.add(new FieldInsnNode(Opcodes.GETFIELD, fi.owner, "block", "L" + BLK + ";"));
            l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, BLK, "id", "()I", false));
        } else if (get && fi.name.equals("difficultySetting") && fi.desc.equals("I") && under(fi.owner, WORLD)) {
            l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, WORLD, "getDifficulty", "()Lnet/minecraft/core/enums/Difficulty;", false));
            l.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/core/enums/Difficulty", "id", "()I", false));
        } else if (fi.getOpcode() == Opcodes.GETSTATIC && fi.name.equals("dyeColors") && fi.owner.equals("net/minecraft/core/item/ItemDye")) {
            fi.owner = O71;
            fixed++;
            return true;
        } else if (fi.getOpcode() == Opcodes.GETSTATIC && fi.name.equals("field_31002_bk") && fi.owner.equals("net/minecraft/core/item/ItemDye")) {

            m.instructions.set(fi, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v8/SItemDye", "get_field_31002_bk", "()[I", false));
            fixed++;
            return true;
        }
        if (l.size() == 0) return false;
        m.instructions.insertBefore(fi, l);
        m.instructions.remove(fi);
        fixed++;
        return true;
    }
    void statics(AbstractInsnNode x) {
        String owner = x instanceof MethodInsnNode ? ((MethodInsnNode) x).owner : ((FieldInsnNode) x).owner;
        int op = x.getOpcode();
        if (op != Opcodes.GETSTATIC && op != Opcodes.PUTSTATIC && op != Opcodes.INVOKESTATIC) return;

        if (!owner.equals(BLK) && !owner.equals(ITEM)) {
            boolean fld = x instanceof FieldInsnNode;
            String nm = fld ? ((FieldInsnNode) x).name : ((MethodInsnNode) x).name, ds = fld ? ((FieldInsnNode) x).desc : ((MethodInsnNode) x).desc;
            String g = owner;
            while (g != null && modc(g) != null) g = sup(g);
            if (g == null || mod_declares(owner, nm, ds, !fld)) return;
            if (!(fld ? f73(up_type(g), nm, up_fd(ds)) : m73(up_type(g), nm, up_desc(ds)))) owner = g.equals(BLK) || blocky(g) ? BLK : itemy(g) ? ITEM : owner;
        }
        if (!owner.equals(BLK) && !owner.equals(ITEM)) { moved_const(x); return; }
        String many = owner + "s";
        if (node73(many) == null) return;
        if (x instanceof MethodInsnNode) {
            MethodInsnNode mi = (MethodInsnNode) x;
            String up = up_desc(mi.desc);
            if (m73(owner, mi.name, up) || !m73(many, mi.name, up)) return;
            mi.owner = many;
            fixed++;
            return;
        }
        FieldInsnNode fi = (FieldInsnNode) x;
        String fd = Type.getType(fi.desc).getSort() == Type.OBJECT ? "L" + up_type(Type.getType(fi.desc).getInternalName()) + ";" : fi.desc;
        if (f73(owner, fi.name, fd)) return;
        List<String[]> fs = f73(many);
        if (fs == null) return;
        String hit = null;
        for (String[] e : fs) if (e[0].equals(fi.name)) hit = e[0];
        if (hit == null) {
            String w = words(fi.name);
            for (String[] e : fs) if (e[2].equals("s") && words(e[0]).equals(w)) { hit = e[0]; break; }

            String sq = w.replace(" ", "");
            if (hit == null) for (String[] e : fs) if (e[2].equals("s") && words(e[0]).replace(" ", "").equals(sq)) { hit = e[0]; break; }
            if (hit == null && sq.length() > 4) {
                int n = 0;
                for (String[] e : fs) if (e[2].equals("s") && (" " + words(e[0])).endsWith(" " + w)) { hit = e[0]; n++; }
                if (n > 1) hit = null;
            }

            String was = hit == null ? OLD_F.get(owner + "." + fi.name) : null;
            if (was != null) for (String[] e : fs) if (e[2].equals("s") && e[0].equals(was)) hit = was;
        }
        if (hit == null) { left++; log.accept("  older BTA: no 7.3 " + many + " field for " + owner + "." + fi.name); return; }
        fi.owner = many; fi.name = hit;
        fixed++;
    }

    static final Map<String, String> OLD_F = new HashMap<>();
    static {
        OLD_F.put(BLK + ".slabPlanksOakPainted", "SLAB_PLANKS_PAINTED");
        OLD_F.put(BLK + ".stairsPlanksOakPainted", "STAIRS_PLANKS_PAINTED");
        OLD_F.put(BLK + ".trapdoorPlanksOakPainted", "TRAPDOOR_PLANKS_PAINTED");
        OLD_F.put(BLK + ".doorPlanksOakPaintedBottom", "DOOR_PLANKS_PAINTED_BOTTOM");
        OLD_F.put(BLK + ".doorPlanksOakPaintedTop", "DOOR_PLANKS_PAINTED_TOP");
        OLD_F.put(ITEM + ".toolFirestriker", "TOOL_FIRESTRIKER_IRON");
    }

    void moved_const(AbstractInsnNode x) {
        if (!(x instanceof FieldInsnNode) || x.getOpcode() != Opcodes.GETSTATIC) return;
        FieldInsnNode fi = (FieldInsnNode) x;
        if (!Vt.game(fi.owner) || modc(fi.owner) != null || Type.getType(fi.desc).getSort() != Type.OBJECT) return;
        String o = up_type(fi.owner), fd = up_fd(fi.desc);
        if (f73(o, fi.name, fd)) return;
        String w = any_order(words(fi.name));
        for (String at : new String[] { o, o + "s" }) {
            List<String[]> fs = f73(at);
            if (fs == null) continue;
            String hit = null;
            int n = 0;
            for (String[] e : fs) if (e[2].equals("s") && e[1].equals(fd) && any_order(words(e[0])).equals(w)) { hit = e[0]; n++; }
            if (n != 1) continue;
            if (!at.equals(o)) fi.owner = at;
            fi.name = hit;
            fixed++;
            return;
        }
    }
    static String any_order(String w) { String[] p = w.split(" "); Arrays.sort(p); return String.join(" ", p); }
    static String words(String n) {
        if (n.equals(n.toUpperCase())) return n.toLowerCase().replace("_", " ");
        return n.replaceAll("([a-z0-9])([A-Z])", "$1 $2").toLowerCase();
    }

    static final String EH = "turniplabs/halplibe/helper/EntityHelper", O71 = "openhouse/v8/Old71", SH = "turniplabs/halplibe/helper/SoundHelper";

    static final String LOOK = "openhouse/v8/Look71", CAM = "net/minecraft/client/render/camera/ICamera", VEC = "net/minecraft/core/util/phys/Vec3d";
    static final String[][] OLD_CALLS = {
        { "net/minecraft/client/render/RenderEngine", "getTexture", "(Ljava/lang/String;)I", O71, "texture" },

        { "java/lang/Class", "isAssignableFrom", "(Ljava/lang/Class;)Z", O71, "fits" },
        { "turniplabs/halplibe/helper/CommandHelper", "createCommand", "(Lnet/minecraft/core/net/command/Command;)V", "openhouse/v8/Cmd71", "createCommand" },
        { "turniplabs/halplibe/helper/CommandHelper$Core", "createCommand", "(Lnet/minecraft/core/net/command/Command;)V", "openhouse/v8/Cmd71", "createCommand" },
        { "turniplabs/halplibe/helper/AchievementHelper", "addPage", "(Lturniplabs/halplibe/util/achievements/AchievementPage;)V", "openhouse/v8/Ach71", "addPage" },
        { SH, "addSound", "(Ljava/lang/String;Ljava/lang/String;)V", O71, "sound" },
        { SH + "$Client", "addSound", "(Ljava/lang/String;Ljava/lang/String;)V", O71, "sound" },
        { SH, "addStreaming", "(Ljava/lang/String;Ljava/lang/String;)V", O71, "sound" },
        { SH + "$Client", "addStreaming", "(Ljava/lang/String;Ljava/lang/String;)V", O71, "sound" },

        { "net/minecraft/core/crafting/LookupFuelFurnaceBlast", "addFuelEntry", "(II)V", O71, "blast_fuel" },
        { "net/minecraft/core/crafting/LookupFuelFurnace", "addFuelEntry", "(II)V", O71, "fuel" },
        { "net/minecraft/core/world/Dimension", "setDefaultWorldType", "(Lnet/minecraft/core/world/type/WorldType;)Lnet/minecraft/core/world/Dimension;", O71, "default_type" },
        { ACH, "registerAchievement", "()L" + ACH + ";", A71, "reg_ach" },
        { ACH, "registerStat", "()L" + STAT + ";", A71, "reg" },
        { STAT, "registerStat", "()L" + STAT + ";", A71, "reg" },
        { "turniplabs/halplibe/helper/CreativeHelper", "setParent", "(Lnet/minecraft/core/item/IItemConvertible;Lnet/minecraft/core/item/IItemConvertible;)V", O71, "parent" },
        { "turniplabs/halplibe/helper/CreativeHelper", "setParent", "(Lnet/minecraft/core/item/IItemConvertible;ILnet/minecraft/core/item/IItemConvertible;I)V", O71, "parent" },
        { "turniplabs/halplibe/helper/CreativeHelper", "setParent", "(Lnet/minecraft/core/item/ItemStack;Lnet/minecraft/core/item/ItemStack;)V", O71, "parent" },
        { "turniplabs/halplibe/helper/CreativeHelper", "setPriority", "(Lnet/minecraft/core/item/IItemConvertible;I)V", O71, "priority" },
        { "turniplabs/halplibe/helper/CreativeHelper", "setPriority", "(Lnet/minecraft/core/item/IItemConvertible;II)V", O71, "priority" },
        { "turniplabs/halplibe/helper/CreativeHelper", "setPriority", "(Lnet/minecraft/core/item/ItemStack;I)V", O71, "priority" },
        { "net/minecraft/core/world/data/SynchedEntityData", "define", "(ILjava/lang/Object;)V", O71, "define" },

        { "net/minecraft/core/block/BlockRail", "func_27044_a", "(Lnet/minecraft/core/world/World;IIIIZI)Z", O71, "rail_powered" },
        { "net/minecraft/core/block/BlockPortal", "tryToCreatePortal", "(Lnet/minecraft/core/world/World;III)Z", O71, "light_portal" },

        { "com/mojang/nbt/CompoundTag", "put", "(Ljava/lang/String;Lcom/mojang/nbt/Tag;)V", O71, "put" },
        { "java/nio/file/FileSystems", "newFileSystem", "(Ljava/net/URI;Ljava/util/Map;)Ljava/nio/file/FileSystem;", O71, "open_zip" },
        { EH + "$Client", "assignEntityRenderer", "(Ljava/lang/Class;Lnet/minecraft/client/render/entity/EntityRenderer;)V", HL3, "entity_renderer" },
        { WT, "getDayNightCycleLengthTicks", "()I", O71, "day_ticks" },

        { WORLD, "getSkyColor", "(L" + CAM + ";F)L" + VEC + ";", LOOK, "sky" },
        { WORLD, "getFogColor", "(F)L" + VEC + ";", LOOK, "fog" },
        { WORLD, "getFogColor", "(L" + CAM + ";F)L" + VEC + ";", LOOK, "fog" },
        { WORLD, "getDimensionColor", "(F)L" + VEC + ";", LOOK, "clouds" },
        { WORLD, "getDimensionColor", "(L" + CAM + ";F)L" + VEC + ";", LOOK, "clouds" },
        { WT, "getCloudHeight", "()F", LOOK, "cloud_height" },
        { WT, "getSunriseColor", "(FF)[F", LOOK, "sunrise" },
        { WT, "getFogColor", "(FF)L" + VEC + ";", LOOK, "type_fog" },
        { WT, "getFogColor", "(L" + WORLD + ";DDDFF)L" + VEC + ";", LOOK, "type_fog" },
        { WT, "hasAurora", "()Z", LOOK, "aurora" },
        { WT, "hasGround", "()Z", LOOK, "ground" },
        { WT, "hasClouds", "()Z", LOOK, "has_clouds" },
        { WT, "hasSky", "()Z", LOOK, "has_sky" },
    };
    boolean halp(MethodNode m, MethodInsnNode mi) {
        if (mi.owner.equals(HB) && mi.getOpcode() == Opcodes.INVOKEVIRTUAL) {
            String d = null;
            if (mi.name.equals("build") && mi.desc.equals("(L" + BLK + ";)L" + BLK + ";")) d = "(L" + HB + ";L" + BLK + ";)L" + BLK + ";";
            else if (mi.name.equals("setBlockDrop") && Type.getArgumentTypes(mi.desc).length == 1) d = "(L" + HB + ";" + mi.desc.substring(1);
            else if (Set.of("setBlockModel", "setBlockColor", "setItemModel", "setItemBlock").contains(mi.name) && mi.desc.endsWith(")L" + HB + ";") && Type.getArgumentTypes(mi.desc).length == 1) d = "(L" + HB + ";Ljava/lang/Object;)L" + HB + ";";
            else if (mi.name.startsWith("set") && (mi.name.contains("Texture") || mi.name.equals("setIcon")) && mi.desc.matches("\\((II|(Ljava/lang/String;)+)\\)L" + HB + ";")) d = "(L" + HB + ";" + mi.desc.substring(1);
            if (d == null) return false;

            if (mi.name.equals("build")) m.instructions.insertBefore(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, H, "block", "(Ljava/lang/Object;)Ljava/lang/Object;", false));
            if (mi.name.equals("build")) m.instructions.insertBefore(mi, new TypeInsnNode(Opcodes.CHECKCAST, BLK));
            mi.setOpcode(Opcodes.INVOKESTATIC); mi.owner = HL3; mi.desc = d; mi.itf = false;
            fixed++;
            return true;
        }
        if (mi.owner.equals(HI) && mi.getOpcode() == Opcodes.INVOKEVIRTUAL && Set.of("setIcon", "setItemModel", "setContainerItem", "build").contains(mi.name) && Type.getArgumentTypes(mi.desc).length == 1) {
            mi.desc = "(L" + HI + ";" + (mi.name.equals("setItemModel") ? "Ljava/lang/Object;)L" + HI + ";" : mi.desc.substring(1));
            mi.setOpcode(Opcodes.INVOKESTATIC); mi.owner = HL3; mi.itf = false;
            fixed++;
            return true;
        }
        if (mi.owner.equals("turniplabs/halplibe/helper/ModVersionHelper") && mi.name.equals("isModPresent")) {
            String fl = "net/fabricmc/loader/api/FabricLoader";
            m.instructions.insertBefore(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, fl, "getInstance", "()L" + fl + ";", true));
            m.instructions.insertBefore(mi, new InsnNode(Opcodes.SWAP));
            m.instructions.set(mi, new MethodInsnNode(Opcodes.INVOKEINTERFACE, fl, "isModLoaded", "(Ljava/lang/String;)Z", true));
            fixed++;
            return true;
        }
        for (String[] r : OLD_CALLS) {
            if (!r[1].equals(mi.name) || !r[2].equals(mi.desc) || !(mi.owner.equals(r[0]) || mi.getOpcode() != Opcodes.INVOKESTATIC && (under(mi.owner, r[0]) || mix.getOrDefault(mi.owner, List.of()).stream().anyMatch(t -> t.equals(r[0]) || under(t, r[0]))))) continue;
            if (mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(STAT)) return false;

            if (mi.getOpcode() == Opcodes.INVOKESPECIAL && r[0].equals(WORLD) && mi.desc.contains(CAM)) return false;

            if (r[0].equals(WT) && !mix.containsKey(mi.owner) && mod_declares(mi.owner, mi.name, mi.desc, true)) return false;
            boolean sup = mi.getOpcode() == Opcodes.INVOKESPECIAL && r[0].equals(WT);
            mi.desc = (mi.getOpcode() == Opcodes.INVOKESTATIC ? "(" : "(Ljava/lang/Object;") + mi.desc.substring(1);
            mi.desc = mi.desc.replace("Lnet/minecraft/client/render/entity/EntityRenderer;", "Ljava/lang/Object;").replace("Lcom/mojang/nbt/Tag;", "Ljava/lang/Object;");
            mi.setOpcode(Opcodes.INVOKESTATIC); mi.owner = r[3]; mi.name = sup ? "game_" + r[4] : r[4]; mi.itf = false;
            fixed++;
            return true;
        }

        if (mi.getOpcode() == Opcodes.INVOKESTATIC && mi.owner.startsWith(EH) && mi.name.equals("createEntity") && mi.desc.startsWith("(Ljava/lang/Class;ILjava/lang/String;")) {
            m.instructions.insertBefore(mi, new LdcInsnNode(modid));
            mi.desc = mi.desc.replace(")V", "Ljava/lang/String;)V");
            mi.owner = HL3; mi.itf = false;
            fixed++;
            return true;
        }

        if (mi.getOpcode() == Opcodes.INVOKESTATIC && mi.owner.equals("turniplabs/halplibe/helper/ArmorHelper") && mi.name.equals("createArmorMaterial") && mi.desc.startsWith("(Ljava/lang/String;IFFFF)")) {
            m.instructions.insertBefore(mi, new LdcInsnNode(modid));
            mi.desc = mi.desc.replace(")", "Ljava/lang/String;)");
            mi.owner = O71; mi.name = "armor"; mi.itf = false;
            fixed++;
            return true;
        }

        if (mi.getOpcode() == Opcodes.INVOKESTATIC && mi.owner.startsWith("turniplabs/halplibe/helper/EntityHelper") && mi.name.matches("create(Special)?TileEntity") && mi.desc.contains("Ljava/lang/String;")) {
            m.instructions.insertBefore(mi, new LdcInsnNode(modid));
            mi.desc = mi.desc.replace("Lnet/minecraft/client/render/tileentity/TileEntityRenderer;", "Ljava/lang/Object;").replace(")V", "Ljava/lang/String;)V");
            mi.owner = HL3; mi.itf = false;
            fixed++;
            return true;
        }
        if (mi.getOpcode() == Opcodes.INVOKESTATIC && (mi.owner.equals("turniplabs/halplibe/helper/ItemHelper") && mi.name.equals("createItem")
                || mi.owner.equals("turniplabs/halplibe/helper/TextureHelper") && mi.name.startsWith("getOrCreate"))) {
            mi.owner = HL3;
            fixed++;
            return true;
        }
        return false;
    }

    static final String GRID = "openhouse/v8/Grid7";
    boolean grid(ClassNode c, MethodNode m, MethodInsnNode mi) {
        if (mi.name.equals("getBlockTextureFromSideAndMetadata") && mi.desc.equals("(L" + SIDE + ";I)I") && mi.getOpcode() != Opcodes.INVOKESTATIC
                && (mi.owner.equals(BLK) || blocky(mi.owner)) && !own_tex(mi.owner, mi.name, mi.desc) && !m73(up_type(mi.owner), mi.name, mi.desc)) {
            m.instructions.set(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, GRID, "block", "(Ljava/lang/Object;L" + SIDE + ";I)I", false));
            fixed++;
            return true;
        }

        AbstractInsnNode p = mi.getPrevious();
        if (mi.getOpcode() != Opcodes.INVOKESTATIC && p instanceof LdcInsnNode l && "/terrain.png".equals(l.cst)
                && (mi.desc.equals("(Ljava/lang/String;)V") || mi.desc.equals("(Ljava/lang/String;)I"))) {
            InsnList r = new InsnList();
            r.add(new InsnNode(Opcodes.POP)); r.add(new InsnNode(Opcodes.POP));
            r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, GRID, mi.desc.endsWith("V") ? "bind" : "id", "()" + Type.getReturnType(mi.desc).getDescriptor(), false));
            m.instructions.insert(mi, r);
            m.instructions.remove(mi);
            fixed++;
            return true;
        }
        return false;
    }

    boolean own_tex(String owner, String name, String desc) {
        for (String o = owner; o != null && modc(o) != null; o = modc(o).superName)
            for (MethodNode x : modc(o).methods) if (x.name.equals(name) && x.desc.equals(desc)) return true;
        return false;
    }
    boolean grid_f(MethodNode m, FieldInsnNode fi) {

        if (fi.getOpcode() == Opcodes.GETSTATIC && fi.owner.equals(CZ + "s") && fi.desc.equals("L" + CZ + ";")) {
            m.instructions.insertBefore(fi, new LdcInsnNode(fi.name));
            colorizer(m, fi);
            m.instructions.remove(fi);
            return true;
        }
        if (fi.getOpcode() == Opcodes.GETFIELD && fi.name.equals("atlasIndices") && fi.desc.equals("[I") && (fi.owner.equals(BLK) || blocky(fi.owner))) {
            m.instructions.set(fi, new MethodInsnNode(Opcodes.INVOKESTATIC, GRID, "indices", "(Ljava/lang/Object;)[I", false));
            fixed++;
            return true;
        }
        if (fi.getOpcode() != Opcodes.GETSTATIC || !fi.desc.equals("I")) return false;
        boolean w = fi.owner.equals("net/minecraft/core/Global") && fi.name.equals("TEXTURE_ATLAS_WIDTH_TILES"),
                t = fi.owner.equals("net/minecraft/client/render/TextureFX") && (fi.name.equals("tileWidthTerrain") || fi.name.equals("tileWidthItems"));
        if (!w && !t) return false;
        m.instructions.set(fi, new IntInsnNode(Opcodes.SIPUSH, w ? 1024 : 16));
        fixed++;
        return true;
    }

    static final String REP = "net/minecraft/core/data/registry/recipe/entry/RecipeEntryRepairable";
    boolean repair_ctor(MethodNode m, MethodInsnNode mi) {
        if (!mi.owner.equals(REP) || !mi.desc.equals("(Lnet/minecraft/core/item/Item;Lnet/minecraft/core/item/Item;)V")) return false;
        InsnList pre = new InsnList();
        pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "repair_mat", "(Ljava/lang/Object;)Lnet/minecraft/core/data/registry/recipe/RecipeSymbol;", false));
        pre.add(new InsnNode(Opcodes.SWAP));
        pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, O71, "repair_in", "(Ljava/lang/Object;)Lnet/minecraft/core/item/ItemStack;", false));
        pre.add(new InsnNode(Opcodes.SWAP));
        m.instructions.insertBefore(mi, pre);
        mi.desc = "(Lnet/minecraft/core/item/ItemStack;Lnet/minecraft/core/data/registry/recipe/RecipeSymbol;)V";
        fixed++;
        return true;
    }

    void new_to_factory(MethodNode m, TypeInsnNode t, String fac_owner, String fac) {
        AbstractInsnNode d = t.getNext();
        if (d == null || d.getOpcode() != Opcodes.DUP) { left++; return; }
        int depth = 0;
        for (AbstractInsnNode y = d.getNext(); y != null; y = y.getNext()) {
            if (y.getOpcode() == Opcodes.NEW && ((TypeInsnNode) y).desc.equals(t.desc)) depth++;
            if (y instanceof MethodInsnNode && ((MethodInsnNode) y).name.equals("<init>") && ((MethodInsnNode) y).owner.equals(t.desc)) {
                if (depth-- > 0) continue;
                MethodInsnNode mi = (MethodInsnNode) y;
                mi.setOpcode(Opcodes.INVOKESTATIC); mi.owner = fac_owner; mi.name = fac;
                mi.desc = mi.desc.substring(0, mi.desc.indexOf(')') + 1) + "Ljava/lang/Object;";
                m.instructions.remove(d); m.instructions.remove(t);
                fixed++;
                return;
            }
        }
        left++;
    }

    static List<String> mix_targets(ClassNode c) {
        List<String> ts = new ArrayList<>();
        List<AnnotationNode> as = new ArrayList<>();
        if (c.invisibleAnnotations != null) as.addAll(c.invisibleAnnotations);
        if (c.visibleAnnotations != null) as.addAll(c.visibleAnnotations);
        for (AnnotationNode a : as) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                Object val = a.values.get(i + 1);
                List<?> l = val instanceof List ? (List<?>) val : Arrays.asList(val);
                for (Object o : l) {
                    if (o instanceof Type) ts.add(((Type) o).getInternalName());
                    else if (o instanceof String) ts.add(((String) o).replace('.', '/'));
                }
            }
        }
        return ts;
    }

    void mixin_strings(ClassNode c) {
        List<String> ts = mix.get(c.name);
        if (ts == null) return;
        List<AnnotationNode> cas = new ArrayList<>();
        if (c.invisibleAnnotations != null) cas.addAll(c.invisibleAnnotations);
        if (c.visibleAnnotations != null) cas.addAll(c.visibleAnnotations);
        for (AnnotationNode a : cas) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) ann(a, ts);
        for (MethodNode m : c.methods) {
            List<AnnotationNode> as = new ArrayList<>();
            if (m.invisibleAnnotations != null) as.addAll(m.invisibleAnnotations);
            if (m.visibleAnnotations != null) as.addAll(m.visibleAnnotations);
            for (AnnotationNode a : as) { ann(a, ts); invoker(a, m, ts); }
        }
    }

    void invoker(AnnotationNode a, MethodNode m, List<String> ts) {
        boolean inv = a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;"), acc = a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;");
        if (!inv && !acc || a.values == null) return;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"value".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof String)) continue;
            String v = (String) a.values.get(i + 1);
            String d = inv ? m.desc : Type.getReturnType(m.desc).getSort() == Type.VOID ? Type.getArgumentTypes(m.desc)[Type.getArgumentTypes(m.desc).length - 1].getDescriptor() : Type.getReturnType(m.desc).getDescriptor();
            for (String t : ts) {
                String nn = member(t, v, d, inv);
                if (nn != null && !nn.equals(v)) { a.values.set(i + 1, nn); break; }
            }
        }
    }
    @SuppressWarnings("unchecked")
    void ann(AnnotationNode a, List<String> ts) {
        if (a.values == null) return;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            String k = (String) a.values.get(i);
            Object val = a.values.get(i + 1);
            if (val instanceof AnnotationNode) { ann((AnnotationNode) val, ts); continue; }
            if (val instanceof List) {
                List<Object> l = (List<Object>) val;
                for (int j = 0; j < l.size(); j++) {
                    Object o = l.get(j);
                    if (o instanceof AnnotationNode) ann((AnnotationNode) o, ts);
                    else if (o instanceof String) l.set(j, str(k, (String) o, ts));
                }
                continue;
            }
            if (val instanceof String) a.values.set(i + 1, str(k, (String) val, ts));
        }
    }
    static final Pattern REF = Pattern.compile("^L([^;]+);([^(:]+)(\\(.*|:.*)?$");
    String str(String key, String s, List<String> ts) {
        if (key.equals("targets")) return up_type(s.replace('.', '/')).replace('/', '.');
        if (!key.equals("method") && !key.equals("target")) return s;
        Matcher x = REF.matcher(s);
        if (x.matches()) {
            String o = x.group(1), n = x.group(2), d = x.group(3);
            if (d == null) return "L" + up_type(o) + ";" + n;
            boolean method = d.startsWith("(");
            String dd = method ? d : d.substring(1);
            String nn = member(o, n, dd, method);
            String ud = method ? up_desc(dd) : remapper().mapDesc(dd);
            return "L" + up_type(o) + ";" + (nn != null ? nn : n) + (method ? ud : ":" + ud);
        }

        int p = s.indexOf('(');
        String n = p < 0 ? s : s.substring(0, p), d = p < 0 ? null : s.substring(p);
        if (n.startsWith("<") || n.isEmpty()) return d == null ? s : n + up_desc(d);
        for (String t : ts) {
            String nn = null;
            if (d != null) { nn = member(t, n, d, true); if (nn == null) nn = wide(t, n, d); }
            else {
                Set<String> got = new HashSet<>();
                Deque<String> q = new ArrayDeque<>(); Set<String> seen = new HashSet<>();
                q.add(t);
                while (!q.isEmpty()) { String o = q.poll(); if (!seen.add(o)) continue; Set<String> g = inv_m_any.get(o + " " + n); if (g != null) got.addAll(g); q.addAll(parents(o)); }
                if (got.size() == 1) nn = got.iterator().next();
                else if (got.size() > 1) nn = hand(t, n, null);
            }
            if (nn != null) return nn + (d == null ? "" : up_desc(d));
        }
        return d == null ? s : n + up_desc(d);
    }

    static final String[][] ONE_OF = {
        { "doBlockGeneration", "Lnet/minecraft/core/world/generate/MapGenBase;generate(", "net/minecraft/core/world/generate/MapGenCaves" },
    };
    void redirects(ClassNode c) {
        if (!mix.containsKey(c.name)) return;
        for (MethodNode m : c.methods) {
            if ((m.access & Opcodes.ACC_STATIC) != 0) continue;

            List<AnnotationNode> as = new ArrayList<>();
            if (m.invisibleAnnotations != null) as.addAll(m.invisibleAnnotations);
            if (m.visibleAnnotations != null) as.addAll(m.visibleAnnotations);
            for (AnnotationNode a : as) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Redirect;")) continue;
                String meth = String.valueOf(vals(a, "method")), at = String.valueOf(vals(a, "at"));
                for (String[] o : ONE_OF) {
                    if (!meth.contains(o[0]) || !at.contains(o[1])) continue;
                    Type[] p = Type.getArgumentTypes(m.desc);
                    if (p.length == 0 || p[0].getSort() != Type.OBJECT) continue;
                    String rc = p[0].getInternalName();
                    String called = o[1].substring(1, o[1].indexOf(';'));
                    String name = o[1].substring(o[1].indexOf(';') + 1, o[1].indexOf('('));
                    if (!under(called, rc) && !rc.equals(called)) continue;
                    InsnList g = new InsnList();
                    LabelNode go = new LabelNode(new Label());
                    g.add(new VarInsnNode(Opcodes.ALOAD, 1));
                    g.add(new TypeInsnNode(Opcodes.INSTANCEOF, o[2]));
                    g.add(new JumpInsnNode(Opcodes.IFNE, go));
                    StringBuilder d = new StringBuilder("(");
                    int slot = 1;
                    for (int k = 0; k < p.length; k++) {
                        g.add(new VarInsnNode(p[k].getOpcode(Opcodes.ILOAD), slot));
                        slot += p[k].getSize();
                        if (k > 0) d.append(p[k].getDescriptor());
                    }
                    Type rt = Type.getReturnType(m.desc);
                    g.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, called, name, d + ")" + rt.getDescriptor(), false));
                    g.add(new InsnNode(rt.getOpcode(Opcodes.IRETURN)));
                    g.add(go);
                    m.instructions.insert(g);
                    fixed++;
                }
            }
        }
    }

    static final String TER = "openhouse/mod/Terrain71", TAPI = "useless/terrainapi/";
    void terrain_api(ClassNode c) {
        if (!c.name.startsWith(TAPI)) return;
        for (MethodNode m : c.methods) {
            AbstractInsnNode[] is = m.instructions.toArray();
            if (c.name.startsWith(TAPI + "mixin/worldtypes/")) {
                for (AbstractInsnNode i : is) {
                    if (!(i instanceof MethodInsnNode) || !((MethodInsnNode) i).name.equals("setReturnValue")) continue;
                    m.instructions.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, TER, "give", "(L" + ((MethodInsnNode) i).owner + ";Ljava/lang/Object;)V", false));
                    fixed++;
                }
            } else if (c.name.equals(TAPI + "initialization/TerrainInitialization") && m.name.equals("onInitialize")) {
                for (AbstractInsnNode i : is) {
                    if (i.getOpcode() != Opcodes.RETURN) continue;
                    m.instructions.insertBefore(i, new VarInsnNode(Opcodes.ALOAD, 0));
                    m.instructions.insertBefore(i, new MethodInsnNode(Opcodes.INVOKESTATIC, TER, "based", "(Ljava/lang/Object;)V", false));
                }
            } else if (c.name.equals(TAPI + "generation/ChunkDecoratorAPI") && m.name.equals("freezeSurface")) {

                InsnList g = new InsnList();
                LabelNode go = new LabelNode(new Label());
                g.add(new MethodInsnNode(Opcodes.INVOKESTATIC, TER, "more", "()Z", false));
                g.add(new JumpInsnNode(Opcodes.IFEQ, go));
                g.add(new InsnNode(Opcodes.RETURN));
                g.add(go);
                m.instructions.insert(g);
            } else if (c.name.contains("/api/ChunkDecorator") && m.name.startsWith("generate")) {
                FieldInsnNode l = null;
                for (AbstractInsnNode i : is) {
                    if (l == null && i.getOpcode() == Opcodes.GETSTATIC) l = (FieldInsnNode) i;
                    if (l == null || i.getOpcode() != Opcodes.ICONST_0 || i.getNext() == null || i.getNext().getOpcode() != Opcodes.ISTORE) continue;
                    m.instructions.insertBefore(i, new FieldInsnNode(Opcodes.GETSTATIC, l.owner, l.name, l.desc));
                    m.instructions.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, TER, "from", "(Ljava/lang/Object;)I", false));
                    fixed++;
                    break;
                }
            }
        }
    }
    static Object vals(AnnotationNode a, String k) {
        if (a.values == null) return null;
        for (int i = 0; i + 1 < a.values.size(); i += 2) if (k.equals(a.values.get(i))) {
            Object v = a.values.get(i + 1);
            if (v instanceof AnnotationNode) { StringBuilder b = new StringBuilder(); AnnotationNode n = (AnnotationNode) v; if (n.values != null) for (Object o : n.values) b.append(o).append(' '); return b.toString(); }
            return v;
        }
        return null;
    }

    void assets(Map<String, byte[]> files) {
        Map<String, byte[]> add = new HashMap<>();
        Pattern p = Pattern.compile("^assets/([^/]+)/(block|item)/(.+\\.png)$");
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            Matcher x = p.matcher(e.getKey());
            if (!x.matches()) continue;
            String to = "assets/" + x.group(1) + "/textures/" + x.group(2) + "/" + x.group(3);
            if (!files.containsKey(to)) add.put(to, e.getValue());

            if (strip(e.getValue()) && !files.containsKey(to + ".mcmeta") && !files.containsKey(e.getKey() + ".mcmeta")) add.put(to + ".mcmeta", "{\"animation\":{}}".getBytes(StandardCharsets.UTF_8));
        }

        Pattern j = Pattern.compile("^assets/(?!minecraft/)([^/]+)/model/(.+\\.json)$");
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            Matcher x = j.matcher(e.getKey());
            if (!x.matches()) continue;
            String to = "assets/" + x.group(1) + "/models/" + x.group(2);
            if (!files.containsKey(to)) add.put(to, e.getValue());
        }
        files.putAll(add);
    }

    static boolean strip(byte[] png) {
        if (png.length < 24 || png[1] != 'P' || png[2] != 'N' || png[3] != 'G') return false;
        int w = (png[16] & 255) << 24 | (png[17] & 255) << 16 | (png[18] & 255) << 8 | png[19] & 255, h = (png[20] & 255) << 24 | (png[21] & 255) << 16 | (png[22] & 255) << 8 | png[23] & 255;
        return w > 0 && h > w && h % w == 0;
    }

    void refmaps(Map<String, byte[]> files) {
        Pattern s = Pattern.compile("\"(L[^\";]+;[^\"(:]+(?:\\([^\"]*|:[^\"]*))\"");
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith("refmap.json")) continue;
            Matcher x = s.matcher(new String(e.getValue(), StandardCharsets.UTF_8));
            StringBuffer b = new StringBuffer();
            while (x.find()) x.appendReplacement(b, Matcher.quoteReplacement("\"" + str("target", x.group(1), new ArrayList<>()) + "\""));
            x.appendTail(b);
            e.setValue(b.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    static Map<String, byte[]> read(byte[] jar) throws IOException {
        Map<String, byte[]> m = new LinkedHashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (!e.isDirectory()) m.put(e.getName(), z.readAllBytes());
        }
        return m;
    }
    static byte[] write(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        Set<String> dirs = new HashSet<>();
        try (ZipOutputStream z = new ZipOutputStream(b)) {
            for (Map.Entry<String, byte[]> e : files.entrySet()) {
                String n = e.getKey();
                for (int i = n.indexOf('/'); i > 0; i = n.indexOf('/', i + 1)) {
                    String d = n.substring(0, i + 1);
                    if (dirs.add(d)) { z.putNextEntry(new ZipEntry(d)); z.closeEntry(); }
                }
                z.putNextEntry(new ZipEntry(n));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
        return b.toByteArray();
    }

    static final Set<String> OBJ_M = new HashSet<>(Arrays.asList("equals(Ljava/lang/Object;)Z", "hashCode()I", "toString()Ljava/lang/String;",
            "getClass()Ljava/lang/Class;", "notify()V", "notifyAll()V", "wait()V", "wait(J)V", "wait(JI)V", "clone()Ljava/lang/Object;", "finalize()V"));

    static final Set<String> STAND73 = new HashSet<>(Arrays.asList(BLK + ".getBlockByName(Ljava/lang/String;)L" + BLK + ";"));
    public static byte[] fit73(byte[] jar, Map<String, ClassNode> game, Consumer<String> log) throws IOException {
        Map<String, byte[]> files = read(jar);
        Map<String, ClassNode> own = new LinkedHashMap<>();
        Map<String, String> where = new HashMap<>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            if (!e.getKey().endsWith(".class") || e.getKey().startsWith("META-INF/")) continue;
            ClassNode c = new ClassNode();
            new ClassReader(e.getValue()).accept(c, ClassReader.SKIP_FRAMES);
            own.put(c.name, c);
            where.put(c.name, e.getKey());
        }
        Fit f = new Fit(own, game);
        Set<ClassNode> touched = new HashSet<>();

        for (ClassNode c : own.values()) if (mesh73(c)) touched.add(c);
        for (ClassNode c : own.values()) if (itemblock73(c, f)) touched.add(c);
        for (ClassNode c : own.values()) if (late73(c)) touched.add(c);
        for (ClassNode c : own.values()) for (MethodNode m : new ArrayList<>(c.methods)) if (f.method(c, m)) touched.add(c);
        for (ClassNode c : own.values()) if (f.abstracts(c)) touched.add(c);
        for (ClassNode c : own.values()) if (grid73(c)) touched.add(c);
        for (ClassNode c : own.values()) if (disp73(c)) touched.add(c);
        for (ClassNode c : own.values()) if (ach73(c)) touched.add(c);
        for (ClassNode c : touched) {
            ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES | ClassWriter.COMPUTE_MAXS) {
                @Override protected String getCommonSuperClass(String a, String b) { return common(own, a, b); }
            };
            try { c.accept(w); }
            catch (RuntimeException ex) { log.accept("  older BTA: couldn't finish " + c.name + " for 7.3: " + ex); continue; }
            files.put(where.get(c.name), w.toByteArray());
        }

        String aw = null;
        boolean hl3 = false;
        for (ClassNode c : own.values()) {
            for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode i : m.instructions)
                if (i instanceof MethodInsnNode && ((MethodInsnNode) i).owner.equals("openhouse/v7/Hl3")) { hl3 = true; break; }
            if (hl3) break;
        }
        for (Map.Entry<String, byte[]> e : files.entrySet()) {
            String n = e.getKey();
            if (!n.endsWith(".json") || n.endsWith("refmap.json")) continue;
            String s = new String(e.getValue(), StandardCharsets.UTF_8), t = s;
            if (n.equals("fabric.mod.json")) {
                t = t.replaceAll("(\"(?:minecraft|bta|fabricloader)\"\\s*:\\s*)(\"[^\"]*\"|\\[[^\\]]*\\])", "$1\"*\"");

                t = t.replaceFirst("\"beforeClientStart\"(\\s*:)", "\"openhouse_before_client71\"$1");
                t = t.replaceFirst("\"beforeGameStart\"(\\s*:)", "\"openhouse_before_game71\"$1");

                if (hl3) {
                    String ep = "\"openhouse.v7.Hl3Models\"";
                    Matcher im = Pattern.compile("\"initModels\"\\s*:\\s*\\[").matcher(t);
                    Matcher en = Pattern.compile("\"entrypoints\"\\s*:\\s*\\{").matcher(t);
                    if (im.find()) t = t.substring(0, im.end()) + ep + (t.substring(im.end()).trim().startsWith("]") ? "" : ", ") + t.substring(im.end());
                    else if (en.find()) t = t.substring(0, en.end()) + "\"initModels\": [" + ep + "]" + (t.substring(en.end()).trim().startsWith("}") ? "" : ", ") + t.substring(en.end());
                    else { int k = t.indexOf('{'); t = t.substring(0, k + 1) + "\"entrypoints\": {\"initModels\": [" + ep + "]}, " + t.substring(k + 1); }
                }
                Matcher m = Pattern.compile("\"(?:accessWidener|classTweaker)\"\\s*:\\s*\"([^\"]+)\"").matcher(t);
                if (m.find()) aw = m.group(1);
            } else if (t.contains("\"package\"")) {
                t = t.replaceAll("\"required\"\\s*:\\s*true", "\"required\": false").replaceAll("\"defaultRequire\"\\s*:\\s*\\d+", "\"defaultRequire\": 0");
            }
            if (!t.equals(s)) e.setValue(t.getBytes(StandardCharsets.UTF_8));
        }

        if (aw != null && files.containsKey(aw)) {
            String s = new String(files.get(aw), StandardCharsets.UTF_8);
            files.put(aw, s.replaceFirst("^(\\s*(?:accessWidener|classTweaker)\\s+v\\d+\\s+)\\S+", "$1" + Matcher.quoteReplacement(Vt.AW_NS)).getBytes(StandardCharsets.UTF_8));
        }
        if (!f.widen.isEmpty()) {
            if (aw == null || !files.containsKey(aw)) {
                byte[] j = files.get("fabric.mod.json");
                aw = null;
                if (j != null) {
                    aw = "openhouse-up.accesswidener";
                    String js = new String(j, StandardCharsets.UTF_8), key = "\"accessWidener\": \"" + aw + "\"";
                    Matcher o = Pattern.compile("\"(?:accessWidener|classTweaker)\"\\s*:\\s*\"[^\"]*\"").matcher(js);
                    Matcher sv = Pattern.compile("\"schemaVersion\"\\s*:\\s*\\d+\\s*,").matcher(js);
                    js = o.find() ? js.substring(0, o.start()) + key + js.substring(o.end())
                            : sv.find() ? js.substring(0, sv.end()) + "\n  " + key + "," + js.substring(sv.end())
                            : js.replaceFirst("\\{", Matcher.quoteReplacement("{\n  " + key + ","));
                    files.put("fabric.mod.json", js.getBytes(StandardCharsets.UTF_8));
                    files.put(aw, ("accessWidener v2 " + Vt.AW_NS + "\n").getBytes(StandardCharsets.UTF_8));
                }
            }
            if (aw != null) {
                StringBuilder b = new StringBuilder(new String(files.get(aw), StandardCharsets.UTF_8));
                if (b.length() > 0 && b.charAt(b.length() - 1) != '\n') b.append('\n');
                for (String l : f.widen) b.append(l).append('\n');
                files.put(aw, b.toString().getBytes(StandardCharsets.UTF_8));
            }
        }
        log.accept("finished for this 7.3 game: " + f.narrowed + " fields retyped, " + f.trimmed + " calls trimmed, " + f.bridged + " methods 7.3 wants bridged, " + f.gone.values().stream().mapToInt(Integer::intValue).sum() + " uses of things 7.3 hasn't got left out, " + f.guarded + " methods guarded");
        f.gone.forEach((k, n) -> log.accept("  not on this BTA: " + k + " x" + n));
        return write(files);
    }

    static boolean grid73(ClassNode c) {
        String g = "openhouse/v7/Grid7";
        boolean on = false;
        for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions) on |= x instanceof MethodInsnNode && ((MethodInsnNode) x).owner.equals(g);
        if (on) for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof MethodInsnNode)) continue;
            MethodInsnNode y = (MethodInsnNode) x;
            if (y.name.equals("addVertexWithUV") && y.desc.equals("(DDDDD)V") && y.owner.startsWith("net/minecraft/client/render/")) m.instructions.set(y, new MethodInsnNode(Opcodes.INVOKESTATIC, g, "vertex", "(Ljava/lang/Object;DDDDD)V", false));
            else if (y.name.equals("glPopMatrix")) m.instructions.insert(y, new MethodInsnNode(Opcodes.INVOKESTATIC, g, "popped", "()V", false));
        }
        return on;
    }

    static final String CR73 = "net/minecraft/client/render/terrain/ChunkRenderer";
    @SuppressWarnings("unchecked")
    static boolean mesh73(ClassNode c) {
        boolean on = false, mixin = false;
        if (c.invisibleAnnotations != null) for (AnnotationNode a : c.invisibleAnnotations) {
            if (!a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;") || a.values == null) continue;
            for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i + 1) instanceof List) for (Object v : (List<?>) a.values.get(i + 1))
                mixin |= v instanceof Type ? ((Type) v).getInternalName().equals(CR73) : String.valueOf(v).replace('.', '/').equals(CR73);
        }
        for (MethodNode m : c.methods) {
            for (AbstractInsnNode x : m.instructions.toArray()) {
                if (!(x instanceof MethodInsnNode) || x.getOpcode() != Opcodes.INVOKEVIRTUAL) continue;
                MethodInsnNode y = (MethodInsnNode) x;
                if (!y.owner.equals("net/minecraft/client/render/block/model/BlockModel") || !y.name.equals("render") || !y.desc.equals("(Lnet/minecraft/core/block/Block;III)Z")) continue;
                m.instructions.set(y, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Mesh71", "render", "(Ljava/lang/Object;Ljava/lang/Object;III)Z", false));
                on = true;
            }
            if (!mixin || m.visibleAnnotations == null) continue;
            for (AnnotationNode a : m.visibleAnnotations) {
                if (!a.desc.equals("Lorg/spongepowered/asm/mixin/injection/Inject;") || a.values == null) continue;
                boolean here = false;
                for (int i = 0; i + 1 < a.values.size(); i += 2) if (a.values.get(i).equals("method") && a.values.get(i + 1) instanceof List)
                    for (Object o : (List<?>) a.values.get(i + 1)) here |= String.valueOf(o).equals("updateRenderer") || String.valueOf(o).startsWith("updateRenderer(");
                if (!here) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if (!a.values.get(i).equals("at")) continue;
                    Object v = a.values.get(i + 1);
                    for (Object o : v instanceof List ? (List<Object>) v : java.util.Collections.singletonList(v)) {
                        if (!(o instanceof AnnotationNode) || ((AnnotationNode) o).values == null) continue;
                        AnnotationNode at = (AnnotationNode) o;
                        boolean gone = false;
                        for (int k = 0; k + 1 < at.values.size(); k += 2) gone |= at.values.get(k).equals("target") && String.valueOf(at.values.get(k + 1)).contains("getRenderBlockPass");
                        if (!gone) continue;
                        at.values = new ArrayList<>(Arrays.asList("value", "TAIL"));
                        on = true;
                    }
                }
            }
        }
        return on;
    }

    static final String IB73 = "net/minecraft/core/item/block/ItemBlock";
    static boolean itemblock73(ClassNode c, Fit f) {
        boolean on = false;
        for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof MethodInsnNode) || x.getOpcode() != Opcodes.INVOKESPECIAL) continue;
            MethodInsnNode y = (MethodInsnNode) x;
            if (!y.name.equals("<init>") || !y.desc.equals("(Lnet/minecraft/core/block/Block;)V")) continue;

            if (m.name.equals("<init>") && y.owner.equals(c.superName)) continue;
            boolean ib = false;
            ClassNode k = f.cls(y.owner);
            for (int d = 0; k != null && d < 12 && !ib; d++) { ib = k.name.equals(IB73); k = k.superName == null ? null : f.cls(k.superName); }
            if (!ib && !y.owner.equals(IB73)) continue;
            InsnList pre = new InsnList();
            pre.add(new InsnNode(Opcodes.DUP));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Ids71", "free", "(Ljava/lang/Object;)V", false));
            m.instructions.insertBefore(y, pre);
            on = true;
        }
        return on;
    }

    static boolean late73(ClassNode c) {
        boolean on = false;
        for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (x.getOpcode() != Opcodes.GETSTATIC) continue;
            FieldInsnNode y = (FieldInsnNode) x;
            if (!y.owner.startsWith("net/minecraft/")) continue;
            boolean map = y.desc.equals("Ljava/util/Map;");
            if (!map && !y.desc.equals("Ljava/util/List;")) continue;
            m.instructions.insert(y, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Ids71", map ? "map" : "list", map ? "(Ljava/util/Map;)Ljava/util/Map;" : "(Ljava/util/List;)Ljava/util/List;", false));
            on = true;
        }
        return on;
    }

    static final String BMD = "net/minecraft/client/render/block/model/BlockModelDispatcher";
    static boolean disp73(ClassNode c) {
        String d = "openhouse/v7/Disp71";
        boolean on = false;
        for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof MethodInsnNode) || !((MethodInsnNode) x).owner.equals(BMD)) continue;
            MethodInsnNode y = (MethodInsnNode) x;
            String to = null;
            if (y.name.equals("getInstance") && y.getOpcode() == Opcodes.INVOKESTATIC) to = "()L" + BMD + ";";
            else if (y.name.equals("addDispatch") && y.getOpcode() != Opcodes.INVOKESTATIC) to = y.desc.equals("(Ljava/lang/Object;)V") || y.desc.startsWith("(Lnet/minecraft/client/render/block/model/BlockModel;)") ? "(Ljava/lang/Object;Ljava/lang/Object;)V" : "(Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)V";
            else if (y.name.equals("getDispatch") && y.getOpcode() != Opcodes.INVOKESTATIC) to = "(Ljava/lang/Object;Ljava/lang/Object;)Ljava/lang/Object;";
            if (to == null) continue;
            MethodInsnNode z = new MethodInsnNode(Opcodes.INVOKESTATIC, d, y.name.equals("getInstance") ? "get" : y.name.equals("addDispatch") ? "add" : "dispatch", to, false);
            m.instructions.set(y, z);

            Type r = Type.getReturnType(y.desc);
            if (z.name.equals("dispatch") && r.getSort() == Type.OBJECT && !r.getInternalName().equals("java/lang/Object")) m.instructions.insert(z, new TypeInsnNode(Opcodes.CHECKCAST, r.getInternalName()));
            on = true;
        }
        return on;
    }

    static final String ACH73 = "net/minecraft/core/achievement/Achievement";
    static boolean ach73(ClassNode c) {
        String from = "(Lnet/minecraft/core/util/collection/NamespaceID;Ljava/lang/String;Lnet/minecraft/core/item/IItemConvertible;L" + ACH73 + ";)V";
        boolean on = false;
        for (MethodNode m : c.methods) for (AbstractInsnNode x : m.instructions.toArray()) {
            if (!(x instanceof MethodInsnNode) || x.getOpcode() != Opcodes.INVOKESPECIAL) continue;
            MethodInsnNode y = (MethodInsnNode) x;
            if (!y.owner.equals(ACH73) || !y.name.equals("<init>") || !y.desc.equals(from)) continue;
            InsnList pre = new InsnList();
            pre.add(new InsnNode(Opcodes.SWAP));
            pre.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Ids71", "icon", "(Ljava/lang/Object;)I", false));
            pre.add(new InsnNode(Opcodes.SWAP));
            m.instructions.insertBefore(y, pre);
            y.desc = "(Lnet/minecraft/core/util/collection/NamespaceID;Ljava/lang/String;IL" + ACH73 + ";)V";
            on = true;
        }
        return on;
    }

    static final class Fit {
        final Map<String, ClassNode> own, game;
        int narrowed, trimmed, guarded, bridged;
        final Map<String, Integer> gone = new java.util.TreeMap<>();
        Fit(Map<String, ClassNode> own, Map<String, ClassNode> game) { this.own = own; this.game = game; }

        ClassNode cls(String n) { ClassNode c = own.get(n); if (c == null) c = game.get(n); return c != null ? c : lib(n); }

        boolean known(String n) { return own.containsKey(n) || game.containsKey(n) || lib(n) != null; }
        final Map<String, ClassNode> libs = new HashMap<>();

        static java.io.InputStream open_lib(ClassLoader cl, String f) throws IOException {
            java.io.InputStream in = cl.getResourceAsStream(f);
            if (in != null) return in;

            try {
                Class<?> fl = Class.forName("net.fabricmc.loader.api.FabricLoader");
                Object ld = fl.getMethod("getInstance").invoke(null);
                java.util.Optional<?> mc = (java.util.Optional<?>) fl.getMethod("getModContainer", String.class).invoke(ld, "halplibe");
                if (mc.isPresent()) {
                    java.util.Optional<?> p = (java.util.Optional<?>) mc.get().getClass().getMethod("findPath", String.class).invoke(mc.get(), f);
                    if (p.isPresent()) return java.nio.file.Files.newInputStream((java.nio.file.Path) p.get());
                }
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) { }
            return null;
        }
        ClassNode lib(String n) {
            if (!n.startsWith("turniplabs/halplibe/")) return null;
            return libs.computeIfAbsent(n, k -> {
                ClassLoader cl = Thread.currentThread().getContextClassLoader();
                if (cl == null) cl = Up.class.getClassLoader();
                try (java.io.InputStream in = open_lib(cl, k + ".class")) {
                    if (in == null) return null;
                    ClassNode c = new ClassNode();
                    new ClassReader(in.readAllBytes()).accept(c, ClassReader.SKIP_CODE);
                    return c;
                } catch (IOException e) { return null; }
            });
        }

        boolean kin(String owner, String anc) {
            Set<String> seen = new HashSet<>();
            for (String o = owner; o != null && seen.add(o); o = cls(o) == null ? null : cls(o).superName) if (o.equals(anc)) return true;
            return false;
        }

        String up_get(FieldInsnNode fi) {
            if (Live.shim == null) return null;
            String d = "(Ljava/lang/Object;)" + fi.desc;
            Set<String> seen = new HashSet<>();
            for (String o = fi.owner; o != null && seen.add(o); o = cls(o) == null ? null : cls(o).superName) {
                ClassNode sc = Live.shim.get("openhouse/v7/S" + o.substring(o.lastIndexOf('/') + 1));
                if (sc != null) for (MethodNode x : sc.methods) if (x.name.equals("up_get_" + fi.name) && x.desc.equals(d) && (x.access & Opcodes.ACC_STATIC) != 0) return sc.name;
            }
            return null;
        }
        String one_like(String owner, String desc, boolean stat) {
            String hit = null;
            Set<String> seen = new HashSet<>();
            for (String o = owner; o != null && seen.add(o); ) {
                ClassNode c = cls(o);
                if (c == null) break;
                if (!own.containsKey(o)) for (FieldNode f : c.fields) {
                    if (!f.desc.equals(desc) || (f.access & Opcodes.ACC_PRIVATE) != 0 || ((f.access & Opcodes.ACC_STATIC) != 0) != stat) continue;
                    if (hit != null) return null;
                    hit = o + " " + f.name;
                }
                o = c.superName;
            }
            return hit;
        }
        boolean has_m(String owner, String name, String desc) {
            if (owner.startsWith("[")) return true;
            Deque<String> todo = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            todo.add(owner);
            while (!todo.isEmpty()) {
                String o = todo.poll();
                if (!seen.add(o)) continue;
                ClassNode c = cls(o);
                if (c == null) {
                    if (o.equals("java/lang/Object")) { if (OBJ_M.contains(name + desc)) return true; continue; }

                    if (o.equals("java/lang/Cloneable") || o.equals("java/io/Serializable")) continue;
                    return true;
                }
                for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return true;
                if (name.equals("<init>")) return false;
                if (c.superName != null) todo.add(c.superName);
                todo.addAll(c.interfaces);
            }
            return false;
        }

        String field(String owner, String name, String desc, boolean[] found) {
            for (String o = owner; o != null; ) {
                ClassNode c = cls(o);
                if (c == null) { found[0] = !o.equals("java/lang/Object"); return null; }
                for (FieldNode x : c.fields) if (x.name.equals(name)) { if (x.desc.equals(desc)) found[0] = true; return x.desc; }
                for (String it : c.interfaces) { ClassNode i = cls(it); if (i != null) for (FieldNode x : i.fields) if (x.name.equals(name)) { if (x.desc.equals(desc)) found[0] = true; return x.desc; } }
                o = c.superName;
            }
            return null;
        }

        String trimmed(String owner, String name, String desc) {
            String t = trimmed(owner, name, desc, false);
            return t != null ? t : trimmed(owner, name, desc, true);
        }

        String swapped(String owner, String desc) {
            ClassNode c = cls(owner);
            if (c == null) return null;
            Type[] want = Type.getArgumentTypes(desc);
            String hit = null;
            for (MethodNode m : c.methods) {
                if (!m.name.equals("<init>")) continue;
                Type[] got = Type.getArgumentTypes(m.desc);
                if (got.length < want.length || got.length > want.length + 2) continue;
                int same = 0;
                int conv = 0;
                for (int i = 0; i < want.length; i++) if (got[i].equals(want[i])) same++; else if (ids(want[i], got[i]) != null) conv++;
                boolean fits = got.length > want.length ? same + conv >= want.length || place(want, got) != null : (same + conv) * 2 >= got.length && same != got.length;
                if (!fits) continue;
                if (hit != null) return null;
                hit = m.desc;
            }
            return hit;
        }

        static int[] place(Type[] old, Type[] now) {
            int[] at = new int[old.length];
            int j = 0;
            for (int k = 0; k < old.length; k++) {
                while (j < now.length && !now[j].equals(old[k])) j++;
                if (j == now.length) return null;
                at[k] = j++;
            }
            return at;
        }

        static String ids(Type old, Type now) {
            if (old.getSort() != Type.INT || now.getSort() != Type.OBJECT) return null;
            if (now.getInternalName().equals("net/minecraft/core/block/Block")) return "block";
            if (now.getInternalName().equals("net/minecraft/core/world/Dimension")) return "dim";
            return null;
        }
        String trimmed(String owner, String name, String desc, boolean tail) {
            Type[] want = Type.getArgumentTypes(desc);
            Type ret = Type.getReturnType(desc);
            String best = null;
            int best_n = -1;
            for (String o = owner; o != null; ) {
                ClassNode c = cls(o);
                if (c == null) break;
                for (MethodNode m : c.methods) {
                    if (!m.name.equals(name) || !Type.getReturnType(m.desc).equals(ret)) continue;
                    Type[] got = Type.getArgumentTypes(m.desc);
                    if (got.length >= want.length || got.length <= best_n) continue;
                    boolean ok = true;
                    int off = tail ? want.length - got.length : 0;
                    for (int i = 0; i < got.length && ok; i++) ok = got[i].equals(want[off + i]);
                    if (ok) { best = m.desc; best_n = got.length; }
                }
                if (name.equals("<init>")) break;
                o = c.superName;
            }
            return best;
        }

        boolean under(String n, String anc) {
            for (String o = n; o != null; ) {
                if (o.equals(anc)) return true;
                ClassNode c = cls(o);
                if (c == null) return anc.equals("java/lang/Object");
                if (c.interfaces.contains(anc)) return true;
                o = c.superName;
            }
            return false;
        }
        void left(String what) { gone.merge(what, 1, Integer::sum); }

        static boolean is_mixin(ClassNode c) {
            for (List<AnnotationNode> l : Arrays.asList(c.visibleAnnotations, c.invisibleAnnotations)) if (l != null) for (AnnotationNode a : l) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return true;
            return false;
        }
        boolean abstracts(ClassNode c) {
            if ((c.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0 || is_mixin(c)) return false;
            Set<String> done = new HashSet<>();
            Map<String, MethodNode> want = new LinkedHashMap<>();
            Deque<String> todo = new ArrayDeque<>();
            Set<String> seen = new HashSet<>();
            todo.add(c.name);

            for (String o = c.name; o != null; ) {
                ClassNode k = cls(o);
                if (k == null) break;
                for (MethodNode m : k.methods) if ((m.access & Opcodes.ACC_ABSTRACT) == 0) done.add(m.name + m.desc);
                o = k.superName;
            }
            while (!todo.isEmpty()) {
                String o = todo.poll();
                if (!seen.add(o)) continue;
                ClassNode k = cls(o);
                if (k == null) continue;
                for (MethodNode m : k.methods) {
                    String key = m.name + m.desc;
                    if ((m.access & Opcodes.ACC_ABSTRACT) == 0 && (k.access & Opcodes.ACC_INTERFACE) != 0) done.add(key);
                    else if ((m.access & Opcodes.ACC_ABSTRACT) != 0 && !own.containsKey(k.name)) want.putIfAbsent(key, m);
                }
                if (k.superName != null) todo.add(k.superName);
                todo.addAll(k.interfaces);
            }
            boolean changed = false;
            for (Map.Entry<String, MethodNode> e : want.entrySet()) {
                if (done.contains(e.getKey())) continue;
                MethodNode a = e.getValue();
                Type[] at = Type.getArgumentTypes(a.desc);
                Type ret = Type.getReturnType(a.desc);
                MethodNode to = null;
                int hits = 0;
                for (MethodNode m : c.methods) {
                    if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0 || m.name.startsWith("<") || !Type.getReturnType(m.desc).equals(ret)) continue;
                    Type[] mt = Type.getArgumentTypes(m.desc);
                    if (mt.length == 0 || mt.length > at.length) continue;
                    boolean ok = true;
                    for (int i = 0; i < mt.length && ok; i++) ok = mt[i].equals(at[at.length - mt.length + i]);
                    if (ok) { to = m; hits++; }
                }
                if (hits != 1) to = null;
                MethodNode b = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_SYNTHETIC, a.name, a.desc, null, null);
                if (to != null) {
                    Type[] mt = Type.getArgumentTypes(to.desc);
                    b.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    int slot = 1;
                    for (int i = 0; i < at.length; i++) {
                        if (i >= at.length - mt.length) b.instructions.add(new VarInsnNode(at[i].getOpcode(Opcodes.ILOAD), slot));
                        slot += at[i].getSize();
                    }
                    b.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, to.name, to.desc, false));
                } else push_default(b.instructions, ret);
                b.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
                c.methods.add(b);
                done.add(e.getKey());
                bridged++;
                if (to == null) left("abstract " + a.name + a.desc + " (does nothing in " + c.name + ")");
                changed = true;
            }
            return changed;
        }
        static void push_default(InsnList l, Type t) {
            switch (t.getSort()) {
                case Type.VOID: break;
                case Type.LONG: l.add(new InsnNode(Opcodes.LCONST_0)); break;
                case Type.FLOAT: l.add(new InsnNode(Opcodes.FCONST_0)); break;
                case Type.DOUBLE: l.add(new InsnNode(Opcodes.DCONST_0)); break;
                case Type.OBJECT: case Type.ARRAY:

                    if (t.getDescriptor().equals("Lnet/minecraft/core/data/tag/Tag;")) l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Ids71", "no_tag", "()Lnet/minecraft/core/data/tag/Tag;", false));
                    else l.add(new InsnNode(Opcodes.ACONST_NULL));
                    break;
                default: l.add(new InsnNode(Opcodes.ICONST_0));
            }
        }
        static void pop(InsnList l, Type t) { l.add(new InsnNode(t.getSize() == 2 ? Opcodes.POP2 : Opcodes.POP)); }

        final Set<String> widen = new java.util.TreeSet<>();
        boolean shut(int acc, ClassNode c, String o) {
            if ((acc & Opcodes.ACC_PUBLIC) != 0 || !game.containsKey(o)) return false;
            return (acc & Opcodes.ACC_PROTECTED) == 0 || !under(c.name, o);
        }
        void open_f(ClassNode c, FieldInsnNode fi) {
            Set<String> seen = new HashSet<>();
            for (String o = fi.owner; o != null && seen.add(o); ) {
                ClassNode k = cls(o);
                if (k == null || own.containsKey(o)) return;
                for (FieldNode f : k.fields) if (f.name.equals(fi.name) && f.desc.equals(fi.desc)) {
                    if (shut(f.access, c, o)) widen.add("accessible field " + o + " " + f.name + " " + f.desc);
                    return;
                }
                o = k.superName;
            }
        }
        void open_m(ClassNode c, MethodInsnNode mi) {
            Set<String> seen = new HashSet<>();
            for (String o = mi.owner; o != null && !o.startsWith("[") && seen.add(o); ) {
                ClassNode k = cls(o);
                if (k == null || own.containsKey(o)) return;
                for (MethodNode x : k.methods) if (x.name.equals(mi.name) && x.desc.equals(mi.desc)) {
                    if (!shut(x.access, c, o)) return;
                    widen.add("accessible method " + o + " " + x.name + " " + x.desc);

                    if ((x.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC)) == Opcodes.ACC_PRIVATE && !x.name.equals("<init>")) widen.add("extendable method " + o + " " + x.name + " " + x.desc);
                    return;
                }
                o = k.superName;
            }
        }
        boolean method(ClassNode c, MethodNode m) {
            if (m.instructions == null || m.instructions.size() == 0) return false;
            boolean changed = false, stubbed = false;
            for (AbstractInsnNode i = m.instructions.getFirst(); i != null; ) {
                AbstractInsnNode next = i.getNext();
                if (i instanceof FieldInsnNode) {
                    FieldInsnNode fi = (FieldInsnNode) i;
                    if (known(fi.owner)) {
                        boolean[] found = { false };
                        String now = field(fi.owner, fi.name, fi.desc, found);
                        if (found[0]) open_f(c, fi);
                        if (!found[0]) {
                            Type t = Type.getType(fi.desc);
                            boolean put = fi.getOpcode() == Opcodes.PUTFIELD || fi.getOpcode() == Opcodes.PUTSTATIC;
                            if (now != null && now.startsWith("L") && fi.desc.startsWith("L") && under(Type.getType(now).getInternalName(), Type.getType(fi.desc).getInternalName())) {

                                if (put) m.instructions.insertBefore(fi, new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(now).getInternalName()));
                                fi.desc = now;
                                narrowed++;
                            } else if (fi.desc.startsWith("[") && (fi.getOpcode() == Opcodes.GETFIELD || fi.getOpcode() == Opcodes.GETSTATIC) && (now = one_like(fi.owner, fi.desc, fi.getOpcode() == Opcodes.GETSTATIC)) != null) {

                                fi.owner = now.substring(0, now.indexOf(' ')); fi.name = now.substring(now.indexOf(' ') + 1);
                                narrowed++;
                            } else if (fi.getOpcode() == Opcodes.GETFIELD && (now = up_get(fi)) != null) {

                                m.instructions.set(fi, new MethodInsnNode(Opcodes.INVOKESTATIC, now, "up_get_" + fi.name, "(Ljava/lang/Object;)" + fi.desc, false));
                                narrowed++;
                            } else {
                                InsnList l = new InsnList();
                                switch (fi.getOpcode()) {
                                    case Opcodes.GETFIELD: l.add(new InsnNode(Opcodes.POP)); push_default(l, t); break;
                                    case Opcodes.GETSTATIC: push_default(l, t); break;
                                    case Opcodes.PUTFIELD: pop(l, t); l.add(new InsnNode(Opcodes.POP)); break;
                                    default: pop(l, t);
                                }
                                m.instructions.insertBefore(fi, l);
                                m.instructions.remove(fi);
                                left("field " + fi.owner + "." + fi.name + " " + fi.desc);
                                stubbed = true;
                            }
                            changed = true;
                        }
                    }
                } else if (i instanceof MethodInsnNode) {
                    MethodInsnNode mi = (MethodInsnNode) i;

                    if (mi.getOpcode() == Opcodes.INVOKESTATIC && STAND73.contains(mi.owner + "." + mi.name + mi.desc)) { mi.owner = "openhouse/v7/S" + mi.owner.substring(mi.owner.lastIndexOf('/') + 1); changed = true; }
                    if (known(mi.owner)) open_m(c, mi);
                    if (known(mi.owner) && !has_m(mi.owner, mi.name, mi.desc)) {
                        String t = trimmed(mi.owner, mi.name, mi.desc);
                        Type[] args = Type.getArgumentTypes(mi.desc);
                        if (t != null) {
                            InsnList l = new InsnList();
                            Type[] kept = Type.getArgumentTypes(t);
                            int drop = args.length - kept.length;
                            boolean head = drop > 0 && kept.length > 0 && !java.util.Arrays.equals(kept, java.util.Arrays.copyOf(args, kept.length));
                            if (!head) for (int k = args.length - 1; k >= kept.length; k--) pop(l, args[k]);
                            else {

                                int[] at = new int[kept.length];
                                for (int k = kept.length - 1; k >= 0; k--) { at[k] = m.maxLocals; m.maxLocals += kept[k].getSize(); l.add(new VarInsnNode(kept[k].getOpcode(Opcodes.ISTORE), at[k])); }
                                for (int k = drop - 1; k >= 0; k--) pop(l, args[k]);
                                for (int k = 0; k < kept.length; k++) l.add(new VarInsnNode(kept[k].getOpcode(Opcodes.ILOAD), at[k]));
                            }
                            m.instructions.insertBefore(mi, l);
                            mi.desc = t;
                            trimmed++;
                            changed = true;
                        } else if (!mi.name.equals("<init>")) {
                            InsnList l = new InsnList();
                            for (int k = args.length - 1; k >= 0; k--) pop(l, args[k]);

                            boolean self = mi.getOpcode() != Opcodes.INVOKESTATIC && Type.getReturnType(mi.desc).getSort() == Type.OBJECT && kin(mi.owner, Type.getReturnType(mi.desc).getInternalName());
                            if (!self) {
                                if (mi.getOpcode() != Opcodes.INVOKESTATIC) l.add(new InsnNode(Opcodes.POP));
                                push_default(l, Type.getReturnType(mi.desc));
                            }
                            m.instructions.insertBefore(mi, l);
                            m.instructions.remove(mi);
                            left("method " + mi.owner + "." + mi.name + mi.desc);
                            stubbed = changed = true;
                        } else if ((t = swapped(mi.owner, mi.desc)) != null) {

                            Type[] now = Type.getArgumentTypes(t);
                            InsnList l = new InsnList();
                            int[] at = new int[args.length];
                            for (int k = args.length - 1; k >= 0; k--) { at[k] = m.maxLocals; m.maxLocals += args[k].getSize(); l.add(new VarInsnNode(args[k].getOpcode(Opcodes.ISTORE), at[k])); }
                            int[] pl = now.length > args.length ? place(args, now) : null;
                            if (pl != null && !java.util.Arrays.equals(pl, java.util.stream.IntStream.range(0, args.length).toArray())) {

                                int[] from = new int[now.length];
                                java.util.Arrays.fill(from, -1);
                                for (int k = 0; k < args.length; k++) from[pl[k]] = k;
                                for (int q = 0; q < now.length; q++) {
                                    if (from[q] >= 0) l.add(new VarInsnNode(args[from[q]].getOpcode(Opcodes.ILOAD), at[from[q]]));
                                    else push_default(l, now[q]);
                                }
                            } else {
                                for (int k = 0; k < args.length; k++) {
                                    String id = ids(args[k], now[k]);
                                    if (now[k].equals(args[k])) l.add(new VarInsnNode(args[k].getOpcode(Opcodes.ILOAD), at[k]));
                                    else if (id != null) { l.add(new VarInsnNode(Opcodes.ILOAD, at[k])); l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Ids71", id, "(I)" + now[k].getDescriptor(), false)); }
                                    else push_default(l, now[k]);
                                }
                                for (int k = args.length; k < now.length; k++) push_default(l, now[k]);
                            }
                            m.instructions.insertBefore(mi, l);
                            left("constructor " + mi.owner + mi.desc + " -> " + t + " (changed args left empty)");
                            mi.desc = t;
                            changed = true;
                        } else left("constructor " + mi.owner + mi.desc + " (kept, it'll throw if it's reached)");
                    }
                }
                i = next;
            }

            if (stubbed && !m.name.startsWith("<") && (m.access & Opcodes.ACC_ABSTRACT) == 0) {
                LabelNode a = new LabelNode(), b = new LabelNode(), h = new LabelNode();
                m.instructions.insert(a);
                m.instructions.add(b);
                m.instructions.add(h);
                m.instructions.add(new LdcInsnNode(c.name.substring(c.name.lastIndexOf('/') + 1) + "." + m.name));
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/v7/Miss", "caught", "(Ljava/lang/Throwable;Ljava/lang/String;)V", false));
                Type r = Type.getReturnType(m.desc);
                push_default(m.instructions, r);
                m.instructions.add(new InsnNode(r.getOpcode(Opcodes.IRETURN)));
                m.tryCatchBlocks.add(new TryCatchBlockNode(a, b, h, "java/lang/Throwable"));
                guarded++;
            }
            return changed;
        }
    }
}
