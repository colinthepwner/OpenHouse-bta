package openhouse.vt;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

final class Print {
    private Print() { }

    final int[] hist = new int[10];
    int len;
    int[] feats = new int[0];

    static final int K_STR = 1, K_NUM = 2, K_FIELD = 3, K_CALL = 4, K_NEW = 5;
    static int feat(int kind, String s) { return (s.hashCode() * 31 + kind) & ~7 | kind; }
    static double weight(int f) { int k = f & 7; return k == K_STR ? 3 : k == K_NUM ? 2 : k == K_NEW ? 1.5 : 1; }

    static String shape(Type t) {
        switch (t.getSort()) {
            case Type.ARRAY: return shape(t.getElementType()) + "[]".repeat(t.getDimensions());
            case Type.OBJECT: { String n = t.getInternalName(); return n.startsWith("java/") ? n : n.substring(n.lastIndexOf('/') + 1); }
            default: return t.getDescriptor();
        }
    }
    static String mshape(String desc) {
        StringBuilder b = new StringBuilder("(");
        for (Type a : Type.getArgumentTypes(desc)) b.append(shape(a)).append(',');
        return b.append(')').append(shape(Type.getReturnType(desc))).toString();
    }

    static Print of(MethodNode m) {
        Print p = new Print();
        List<Integer> fs = new ArrayList<>();
        if (m.instructions == null) return p;
        for (AbstractInsnNode i : m.instructions) {
            int op = i.getOpcode();
            if (op < 0) continue;
            p.len++;
            if (op >= Opcodes.ILOAD && op <= Opcodes.SALOAD) p.hist[0]++;
            else if (op >= Opcodes.ISTORE && op <= Opcodes.SASTORE) p.hist[1]++;
            else if (op >= Opcodes.IADD && op <= Opcodes.I2S || i instanceof IincInsnNode) p.hist[2]++;
            else if (op >= Opcodes.LCMP && op <= Opcodes.LOOKUPSWITCH || op == Opcodes.IFNULL || op == Opcodes.IFNONNULL) p.hist[3]++;
            else if (op >= Opcodes.INVOKEVIRTUAL && op <= Opcodes.INVOKEDYNAMIC) p.hist[4]++;
            else if (op == Opcodes.GETFIELD || op == Opcodes.GETSTATIC) p.hist[5]++;
            else if (op == Opcodes.PUTFIELD || op == Opcodes.PUTSTATIC) p.hist[6]++;
            else if (op == Opcodes.NEW || op == Opcodes.NEWARRAY || op == Opcodes.ANEWARRAY || op == Opcodes.MULTIANEWARRAY) p.hist[7]++;
            else if (op >= Opcodes.IRETURN && op <= Opcodes.RETURN || op == Opcodes.ATHROW) p.hist[8]++;
            else p.hist[9]++;
            if (i instanceof LdcInsnNode) {
                Object c = ((LdcInsnNode) i).cst;
                if (c instanceof String) fs.add(feat(K_STR, (String) c));
                else if (c instanceof Number) fs.add(feat(K_NUM, c.toString()));
            } else if (i instanceof IntInsnNode && op != Opcodes.NEWARRAY) {
                int v = ((IntInsnNode) i).operand;
                if (v < -1 || v > 5) fs.add(feat(K_NUM, Integer.toString(v)));
            } else if (i instanceof FieldInsnNode) {
                FieldInsnNode f = (FieldInsnNode) i;
                fs.add(feat(K_FIELD, (op == Opcodes.GETFIELD || op == Opcodes.GETSTATIC ? "g" : "p") + (op == Opcodes.GETSTATIC || op == Opcodes.PUTSTATIC ? "s" : "") + shape(Type.getType(f.desc))));
            } else if (i instanceof MethodInsnNode) {
                MethodInsnNode c = (MethodInsnNode) i;

                fs.add(feat(K_CALL, c.owner.startsWith("java/") ? c.owner + "." + c.name : (op == Opcodes.INVOKESTATIC ? "s" : "v") + mshape(c.desc)));
            } else if (i instanceof TypeInsnNode && op == Opcodes.NEW) {
                fs.add(feat(K_NEW, shape(Type.getObjectType(((TypeInsnNode) i).desc))));
            }
        }
        p.feats = fs.stream().mapToInt(Integer::intValue).distinct().sorted().toArray();
        return p;
    }

    static double sim(Print a, Print b) {
        if (a.len == 0 || b.len == 0) return 0;
        double both = 0, all = 0;
        int i = 0, j = 0;
        while (i < a.feats.length || j < b.feats.length) {
            if (j >= b.feats.length || i < a.feats.length && a.feats[i] < b.feats[j]) all += weight(a.feats[i++]);
            else if (i >= a.feats.length || b.feats[j] < a.feats[i]) all += weight(b.feats[j++]);
            else { double w = weight(a.feats[i]); both += w; all += w; i++; j++; }
        }
        double touch = all == 0 ? 0.5 : both / all;
        double dot = 0, na = 0, nb = 0;
        for (int k = 0; k < 10; k++) { dot += a.hist[k] * b.hist[k]; na += a.hist[k] * a.hist[k]; nb += b.hist[k] * b.hist[k]; }
        double shape = na == 0 || nb == 0 ? 0 : dot / Math.sqrt(na * nb);
        double size = Math.min(a.len, b.len) / (double) Math.max(a.len, b.len);
        double s = 0.6 * touch + 0.25 * shape + 0.15 * size;
        int small = Math.min(a.len, b.len);
        return small < 6 ? Math.min(s, 0.6) : small < 12 ? Math.min(s, 0.8) : s;
    }

    String encode() {
        StringBuilder b = new StringBuilder(Integer.toHexString(len));
        for (int h : hist) b.append(' ').append(Integer.toHexString(h));
        b.append('|');
        for (int k = 0; k < feats.length; k++) { if (k > 0) b.append(' '); b.append(Integer.toHexString(feats[k])); }
        return b.toString();
    }
    static Print decode(String s) {
        Print p = new Print();
        int bar = s.indexOf('|');
        String[] h = s.substring(0, bar).split(" ");
        p.len = Integer.parseInt(h[0], 16);
        for (int k = 0; k < 10 && k + 1 < h.length; k++) p.hist[k] = Integer.parseInt(h[k + 1], 16);
        String fs = s.substring(bar + 1).trim();
        if (!fs.isEmpty()) p.feats = Arrays.stream(fs.split(" ")).mapToInt(x -> Integer.parseUnsignedInt(x, 16)).toArray();
        return p;
    }

    static String table(String[] jars) throws java.io.IOException {
        Map<String, String> rows = new java.util.TreeMap<>();
        for (int k = jars.length - 1; k >= 0; k--) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jars[k])) {
                for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                    java.util.zip.ZipEntry e = en.nextElement();
                    String n = e.getName();
                    if (!(n.startsWith("net/minecraft/") || Vt.lib(n)) || !n.endsWith(".class")) continue;
                    org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
                    try (InputStream in = z.getInputStream(e)) { new org.objectweb.asm.ClassReader(in).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES); }
                    for (MethodNode m : c.methods) {
                        if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) continue;
                        Print p = of(m);

                        rows.putIfAbsent(c.name + " " + m.name + " " + m.desc, p.len < 6 ? "-" : p.encode());
                    }
                }
            }
        }
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : rows.entrySet()) b.append(e.getKey()).append('|').append(e.getValue()).append('\n');
        return b.toString();
    }

    static String uses_table(String[] jars) throws java.io.IOException {
        Map<String, String> rows = new java.util.TreeMap<>();
        for (int k = jars.length - 1; k >= 0; k--) {
            try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(jars[k])) {
                for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                    java.util.zip.ZipEntry e = en.nextElement();
                    String n = e.getName();
                    if (!n.startsWith("net/minecraft/") || !n.endsWith(".class")) continue;
                    org.objectweb.asm.tree.ClassNode c = new org.objectweb.asm.tree.ClassNode();
                    try (InputStream in = z.getInputStream(e)) { new org.objectweb.asm.ClassReader(in).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES); }
                    for (MethodNode m : c.methods) {
                        if ((m.access & (Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0 || m.instructions == null) continue;
                        StringBuilder b = new StringBuilder();
                        int cnt = 0;
                        for (AbstractInsnNode i : m.instructions) {
                            if (!(i instanceof FieldInsnNode)) continue;
                            FieldInsnNode f = (FieldInsnNode) i;
                            if (!f.owner.startsWith("net/minecraft/")) continue;
                            if (cnt++ > 0) b.append(',');
                            b.append(op(f.getOpcode())).append(' ').append(f.owner.equals(c.name) ? "." : f.owner).append(' ').append(f.name).append(' ').append(f.desc);
                        }
                        if (cnt == 0 || cnt > 32) continue;
                        rows.putIfAbsent(c.name + " " + m.name + " " + m.desc, b.toString());
                    }
                }
            }
        }
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, String> e : rows.entrySet()) b.append(e.getKey()).append('|').append(e.getValue()).append('\n');
        return b.toString();
    }
    static char op(int o) { return o == Opcodes.GETFIELD ? 'g' : o == Opcodes.PUTFIELD ? 'p' : o == Opcodes.GETSTATIC ? 'G' : 'P'; }

    static Map<String, String[][]> USES;
    static Map<String, List<String>> USED_BY;
    static synchronized void load_uses() {
        if (USES != null) return;
        Map<String, String[][]> u = new HashMap<>();
        Map<String, List<String>> by = new HashMap<>();
        String file = System.getProperty("vt.g8uses");
        try (InputStream in = file != null ? new java.io.FileInputStream(file) : Vt.table("uses")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) {
                    int bar = l.indexOf('|');
                    if (bar < 0) continue;
                    String key = l.substring(0, bar);
                    String[] parts = l.substring(bar + 1).split(",");
                    String[][] seq = new String[parts.length][];
                    String own = key.substring(0, key.indexOf(' '));
                    for (int i = 0; i < parts.length; i++) {
                        seq[i] = parts[i].split(" ");
                        if (seq[i].length == 4 && seq[i][1].equals(".")) seq[i][1] = own;
                        if (seq[i].length == 4) by.computeIfAbsent(seq[i][2], x -> new ArrayList<>()).add(key);
                    }
                    u.put(key, seq);
                }
            }
        } catch (Exception ignored) { }
        for (List<String> l : by.values()) { List<String> d = new ArrayList<>(new java.util.LinkedHashSet<>(l)); l.clear(); l.addAll(d); }
        USED_BY = by;
        USES = u;
    }

    static synchronized void reset() { G8 = null; USES = null; USED_BY = null; }

    static Map<String, List<String[]>> G8;
    static synchronized Map<String, List<String[]>> g8() {
        if (G8 != null) return G8;
        Map<String, List<String[]>> m = new HashMap<>();
        String file = System.getProperty("vt.g8prints");
        try (InputStream in = file != null ? new java.io.FileInputStream(file) : Vt.table("prints")) {
            if (in != null) {
                BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                for (String l; (l = r.readLine()) != null; ) {
                    int bar = l.indexOf('|');
                    if (bar < 0) continue;
                    String[] k = l.substring(0, bar).split(" ");
                    if (k.length < 3) continue;
                    m.computeIfAbsent(k[0] + " " + k[1], x -> new ArrayList<>()).add(new String[] { k[2], l.substring(bar + 1) });
                }
            }
        } catch (Exception ignored) { }
        G8 = m;
        return m;
    }
}
