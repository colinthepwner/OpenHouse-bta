package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

public final class Tables {
    private Tables() { }

    public static String tree(Map<String, ClassNode> src) {
        StringBuilder tree = new StringBuilder();
        for (ClassNode c : new TreeMap<>(src).values()) if (c.superName != null && Vt.game(c.name)) {
            tree.append(c.name).append(' ').append(c.superName);
            if ((c.access & Opcodes.ACC_INTERFACE) != 0) tree.append(" I");
            if ((c.access & Opcodes.ACC_FINAL) != 0) tree.append(" F");
            if (c.interfaces != null) for (String i : c.interfaces) tree.append(" +").append(i);
            List<String> en = Vt.enum_names(c);
            if (en != null && !en.isEmpty()) tree.append(" E=").append(String.join(",", en));
            tree.append('\n');
        }
        return tree.toString();
    }

    public static String fields(Map<String, ClassNode> src, Map<String, ClassNode> tgt) {
        StringBuilder fl = new StringBuilder();
        for (ClassNode c : new TreeMap<>(src).values()) {
            if (!tgt.containsKey(c.name) || c.fields.isEmpty()) continue;
            fl.append(c.name);
            for (FieldNode f : c.fields) if ((f.access & Opcodes.ACC_SYNTHETIC) == 0) fl.append(' ').append(f.name).append(':').append(f.desc).append((f.access & Opcodes.ACC_STATIC) != 0 ? ":s" : "");
            fl.append('\n');
        }
        return fl.toString();
    }

    public static String renames(Map<String, ClassNode> src, Map<String, ClassNode> tgt) {
        StringBuilder rn = new StringBuilder();
        Map<String, String> best = new HashMap<>();
        Map<String, List<String>> fits = new HashMap<>();
        for (ClassNode cs : src.values()) {
            if (tgt.containsKey(cs.name) || !cs.name.startsWith("net/minecraft/") || cs.name.contains("$") || cs.fields.size() < 2) continue;
            String pkg = cs.name.substring(0, cs.name.lastIndexOf('/') + 1);
            Set<String> fs = new HashSet<>();
            for (FieldNode f : cs.fields) fs.add(f.name);
            List<String> fit = new ArrayList<>();
            for (ClassNode ct : tgt.values()) {
                if (src.containsKey(ct.name) || !ct.name.startsWith(pkg) || ct.name.indexOf('/', pkg.length()) >= 0 || ct.name.contains("$")) continue;
                if (!Objects.equals(ct.superName, cs.superName) || !new HashSet<>(ct.interfaces).equals(new HashSet<>(cs.interfaces))) continue;
                if (((ct.access ^ cs.access) & (Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT)) != 0) continue;
                int same = 0;
                for (FieldNode f : ct.fields) if (fs.contains(f.name)) same++;
                if (same >= 2 && same * 3 >= Math.max(fs.size(), ct.fields.size()) * 2) fit.add(ct.name);
            }
            if (fit.size() == 1) { best.put(cs.name, fit.get(0)); fits.computeIfAbsent(fit.get(0), k -> new ArrayList<>()).add(cs.name); }
        }
        for (Map.Entry<String, String> e : new TreeMap<>(best).entrySet()) if (fits.get(e.getValue()).size() == 1) rn.append(e.getKey()).append(' ').append(e.getValue()).append('\n');
        return rn.toString();
    }

    public static String defaults(String[] jars) throws java.io.IOException {
        TreeMap<String, String> rows = new TreeMap<>();
        for (String j : jars) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class")) continue;
                ClassNode c = new ClassNode();
                new org.objectweb.asm.ClassReader(z.getInputStream(e)).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                if (!Vt.game(c.name)) continue;
                for (org.objectweb.asm.tree.MethodNode m : c.methods) {
                    String row = default_row(c, m);
                    if (row != null) rows.putIfAbsent(row.substring(0, row.indexOf('|')), row);
                }
            }
        }
        return String.join("\n", rows.values()) + "\n";
    }

    static String default_row(ClassNode c, org.objectweb.asm.tree.MethodNode m) {
        if (m.instructions == null || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE)) != 0) return null;
        List<org.objectweb.asm.tree.AbstractInsnNode> code = new ArrayList<>();
        for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) if (x.getOpcode() >= 0) code.add(x);
        boolean stat = (m.access & Opcodes.ACC_STATIC) != 0;
        org.objectweb.asm.Type[] own = org.objectweb.asm.Type.getArgumentTypes(m.desc);
        int k = 0;
        if (!stat) { if (code.isEmpty() || code.get(0).getOpcode() != Opcodes.ALOAD || ((org.objectweb.asm.tree.VarInsnNode) code.get(0)).var != 0) return null; k = 1; }

        int next = 0, slot = stat ? 0 : 1;
        List<String> konst = new ArrayList<>();
        List<org.objectweb.asm.tree.AbstractInsnNode> args = new ArrayList<>();
        while (k < code.size() && !(code.get(k) instanceof org.objectweb.asm.tree.MethodInsnNode)) args.add(code.get(k++));
        if (k + 2 != code.size()) return null;
        org.objectweb.asm.tree.MethodInsnNode call = (org.objectweb.asm.tree.MethodInsnNode) code.get(k);
        int ret = code.get(k + 1).getOpcode();
        if (ret < Opcodes.IRETURN || ret > Opcodes.RETURN) return null;
        if (!call.owner.equals(c.name) || !call.name.equals(m.name)) return null;
        if (!org.objectweb.asm.Type.getReturnType(call.desc).equals(org.objectweb.asm.Type.getReturnType(m.desc))) return null;
        org.objectweb.asm.Type[] long_args = org.objectweb.asm.Type.getArgumentTypes(call.desc);
        if (long_args.length <= own.length || args.size() != long_args.length) return null;
        for (int i = 0; i < args.size(); i++) {
            org.objectweb.asm.tree.AbstractInsnNode x = args.get(i);
            if (x instanceof org.objectweb.asm.tree.VarInsnNode && next < own.length && ((org.objectweb.asm.tree.VarInsnNode) x).var == slot && x.getOpcode() == own[next].getOpcode(Opcodes.ILOAD) && long_args[i].equals(own[next])) {
                slot += own[next].getSize();
                next++;
                continue;
            }
            String v = konst_of(x);
            if (v == null) return null;
            konst.add(i + "=" + long_args[i].getDescriptor() + "=" + v);
        }
        if (next != own.length) return null;
        String la = call.desc.substring(0, call.desc.indexOf(')') + 1), sa = m.desc.substring(0, m.desc.indexOf(')') + 1);
        return c.name + " " + m.name + " " + la + "|" + sa + "|" + String.join(",", konst);
    }

    static String konst_of(org.objectweb.asm.tree.AbstractInsnNode x) {
        int op = x.getOpcode();
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return String.valueOf(op - Opcodes.ICONST_0);
        if (op == Opcodes.LCONST_0 || op == Opcodes.LCONST_1) return String.valueOf(op - Opcodes.LCONST_0);
        if (op >= Opcodes.FCONST_0 && op <= Opcodes.FCONST_2) return String.valueOf(op - Opcodes.FCONST_0);
        if (op == Opcodes.DCONST_0 || op == Opcodes.DCONST_1) return String.valueOf(op - Opcodes.DCONST_0);
        if (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH) return String.valueOf(((org.objectweb.asm.tree.IntInsnNode) x).operand);
        if (op == Opcodes.ACONST_NULL) return "null";
        if (op == Opcodes.LDC) {
            Object v = ((org.objectweb.asm.tree.LdcInsnNode) x).cst;
            if (v instanceof Number) return v.toString();
            if (v instanceof String && !((String) v).contains(",") && !((String) v).contains("|") && !((String) v).contains("\n")) return "\"" + v;
        }
        return null;
    }

    public static String picks(String[] jars) throws java.io.IOException {

        Map<String, List<String[]>> seen = new TreeMap<>();
        for (String j : jars) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
            for (java.util.Enumeration<? extends java.util.zip.ZipEntry> en = z.entries(); en.hasMoreElements(); ) {
                java.util.zip.ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".class")) continue;
                ClassNode c = new ClassNode();
                new org.objectweb.asm.ClassReader(z.getInputStream(e)).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                if (!Vt.game(c.name)) continue;
                for (org.objectweb.asm.tree.MethodNode m : c.methods) {
                    if (m.instructions == null) continue;
                    for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) {
                        if (!(x instanceof org.objectweb.asm.tree.MethodInsnNode)) continue;
                        org.objectweb.asm.tree.MethodInsnNode call = (org.objectweb.asm.tree.MethodInsnNode) x;
                        if (!Vt.game(call.owner)) continue;
                        String[] site = site(call);
                        if (site != null) seen.computeIfAbsent(call.owner + " " + call.name + " " + call.desc, k -> new ArrayList<>()).add(site);
                    }
                }
            }
        }
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, List<String[]>> e : seen.entrySet()) {
            List<String[]> sites = e.getValue();
            int n = sites.get(0).length;
            for (int a = 0; a < n; a++) {

                boolean all = true;
                Map<String, Integer> ks = new TreeMap<>();
                for (String[] s : sites) { if (s[a] == null || !s[a].startsWith("K")) { all = false; break; } ks.merge(s[a].substring(1), 1, Integer::sum); }
                if (!all) continue;
                String most = null;
                for (Map.Entry<String, Integer> k : ks.entrySet()) if (most == null || k.getValue() > ks.get(most)) most = k.getKey();
                if (ks.size() == 1 && sites.size() < 2) continue;
                if (ks.size() == 1) { out.append(e.getKey()).append('|').append(a).append("|-1||").append(most).append('\n'); continue; }

                int key = -1, best = 0;
                Map<String, String> pick = null;
                for (int b = 0; b < n; b++) {
                    if (b == a) continue;
                    Map<String, String> p = new TreeMap<>();
                    boolean ok = true;
                    for (String[] s : sites) {
                        if (s[b] == null || !s[b].startsWith("S")) { ok = false; break; }
                        String had = p.putIfAbsent(s[b].substring(1), s[a].substring(1));
                        if (had != null && !had.equals(s[a].substring(1))) { ok = false; break; }
                    }
                    if (ok && p.size() > best) { key = b; best = p.size(); pick = p; }
                }
                if (pick == null || new HashSet<>(pick.values()).size() < 2) continue;
                List<String> l = new ArrayList<>();
                for (Map.Entry<String, String> p : pick.entrySet()) l.add(p.getKey() + "=" + p.getValue());
                out.append(e.getKey()).append('|').append(a).append('|').append(key).append('|').append(String.join(",", l)).append('|').append(most).append('\n');
            }
        }
        return out.toString();
    }

    static String[] site(org.objectweb.asm.tree.MethodInsnNode call) {
        org.objectweb.asm.Type[] at = org.objectweb.asm.Type.getArgumentTypes(call.desc);
        String[] r = new String[at.length];
        org.objectweb.asm.tree.AbstractInsnNode p = real_prev(call);
        for (int i = at.length - 1; i >= 0; i--) {
            if (p == null) return null;
            int op = p.getOpcode();
            if (op == Opcodes.INVOKESPECIAL && ((org.objectweb.asm.tree.MethodInsnNode) p).name.equals("<init>") && ((org.objectweb.asm.tree.MethodInsnNode) p).desc.equals("()V")) {
                org.objectweb.asm.tree.AbstractInsnNode d = real_prev(p), nw = d == null ? null : real_prev(d);
                if (d == null || d.getOpcode() != Opcodes.DUP || nw == null || nw.getOpcode() != Opcodes.NEW) return null;
                String k = ((org.objectweb.asm.tree.TypeInsnNode) nw).desc;
                if (!k.equals(((org.objectweb.asm.tree.MethodInsnNode) p).owner)) return null;
                r[i] = "K" + k;
                p = real_prev(nw);
                continue;
            }
            if (op == Opcodes.GETSTATIC) {
                org.objectweb.asm.tree.FieldInsnNode f = (org.objectweb.asm.tree.FieldInsnNode) p;
                r[i] = "S" + f.owner + "." + f.name + " " + f.desc;
            } else if (op >= Opcodes.ACONST_NULL && op <= Opcodes.ALOAD || op == Opcodes.LDC) r[i] = "";
            else return null;
            p = real_prev(p);
        }
        return r;
    }
    static org.objectweb.asm.tree.AbstractInsnNode real_prev(org.objectweb.asm.tree.AbstractInsnNode x) {
        for (x = x.getPrevious(); x != null && x.getOpcode() < 0; x = x.getPrevious()) { }
        return x;
    }

    public static String consts(String[] jars) throws java.io.IOException {
        StringBuilder out = new StringBuilder();
        String[][] holders = { { "net/minecraft/core/block/Blocks", "B", "Lnet/minecraft/core/block/Block;" }, { "net/minecraft/core/item/Items", "I", "Lnet/minecraft/core/item/Item;" } };
        for (String[] h : holders) {
            ClassNode c = null;
            for (String j : jars) try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(j)) {
                java.util.zip.ZipEntry e = z.getEntry(h[0] + ".class");
                if (e == null) continue;
                c = new ClassNode();
                new org.objectweb.asm.ClassReader(z.getInputStream(e)).accept(c, org.objectweb.asm.ClassReader.SKIP_DEBUG | org.objectweb.asm.ClassReader.SKIP_FRAMES);
                break;
            }
            if (c == null) continue;
            TreeMap<String, String> rows = new TreeMap<>();
            for (org.objectweb.asm.tree.MethodNode m : c.methods) {
                String ns = null;
                Integer id = null;
                for (org.objectweb.asm.tree.AbstractInsnNode x : m.instructions) {
                    if (x instanceof org.objectweb.asm.tree.LdcInsnNode) {
                        Object v = ((org.objectweb.asm.tree.LdcInsnNode) x).cst;
                        if (v instanceof String && ((String) v).indexOf(':') > 0 && ns == null) ns = (String) v;
                        else if (v instanceof Integer && ns != null && id == null) id = (Integer) v;
                    } else if (x instanceof org.objectweb.asm.tree.IntInsnNode && x.getOpcode() != Opcodes.NEWARRAY) {
                        if (ns != null && id == null) id = ((org.objectweb.asm.tree.IntInsnNode) x).operand;
                    } else if (x.getOpcode() >= Opcodes.ICONST_0 && x.getOpcode() <= Opcodes.ICONST_5) {
                        if (ns != null && id == null) id = x.getOpcode() - Opcodes.ICONST_0;
                    } else if (x.getOpcode() == Opcodes.PUTSTATIC) {
                        org.objectweb.asm.tree.FieldInsnNode f = (org.objectweb.asm.tree.FieldInsnNode) x;
                        if (f.owner.equals(h[0]) && f.desc.equals(h[2]) && ns != null && id != null) rows.putIfAbsent(f.name, h[1] + " " + f.name + " " + id + " " + ns);
                        ns = null;
                        id = null;
                    }
                }
            }
            for (String r : rows.values()) out.append(r).append('\n');
        }
        return out.toString();
    }
}
