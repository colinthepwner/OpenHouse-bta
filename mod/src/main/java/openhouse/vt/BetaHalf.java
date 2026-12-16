package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

final class BetaHalf {
    static final Map<String, String> CLS = new HashMap<>(), MEM = new HashMap<>();
    static final Map<String, List<String>> UP = new HashMap<>();
    static final String PLAYER = "gs", PLAYER_MP = "srv$EntityPlayerMP";
    private static final List<String[]> NEW = new ArrayList<>();
    static {
        try (InputStream in = BetaHalf.class.getResourceAsStream("/openhouse/beta/srv.txt")) {
            if (in != null) for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\n")) {
                String[] t = l.trim().split(" ");
                switch (t[0]) {
                    case "C": CLS.put(t[1], t[2]); break;
                    case "P": UP.put(t[1], List.of(t).subList(2, t.length)); break;
                    case "M": case "F": MEM.put(t[0] + " " + t[1] + " " + t[2] + (t[0].equals("M") ? " " + t[3] : ""), t[4]); break;
                    case "N": NEW.add(t); break;
                }
            }
        } catch (IOException e) { throw new IllegalStateException(e); }
    }
    static final Remapper MAP = new Remapper() {
        @Override public String map(String n) { return CLS.getOrDefault(n, n); }
        @Override public String mapMethodName(String o, String n, String d) { return find("M", o, n, " " + d, new HashSet<>()); }
        @Override public String mapFieldName(String o, String n, String d) { return find("F", o, n, "", new HashSet<>()); }
    };
    static String find(String k, String o, String n, String d, Set<String> seen) {
        String r = MEM.get(k + " " + o + " " + n + d);
        if (r != null) return r;
        List<String> up = UP.get(o);
        if (up != null && seen.add(o)) for (String u : up) if (!(r = find(k, u, n, d, seen)).equals(n)) return r;
        return n;
    }

    static void names(Map<String, String> c, Map<String, String> m, Map<String, String> f, Map<String, String> f_desc, Map<String, String> up, Map<String, List<String>> ifs) {
        for (String[] t : NEW) switch (t[1]) {
            case "C": c.put(t[2], t[3]); break;
            case "M": m.put(t[2] + " " + t[3] + " " + MAP.mapMethodDesc(t[4]), t[5]); break;
            case "F": f.put(t[2] + " " + t[3], t[5]); f_desc.put(t[2] + " " + t[3], MAP.mapDesc(t[4])); break;
        }
        for (Map.Entry<String, List<String>> e : UP.entrySet()) {
            String n = MAP.map(e.getKey());
            if (!n.startsWith("srv$") && !n.startsWith("net/minecraft/server/")) continue;
            List<String> l = new ArrayList<>();
            for (String s : e.getValue()) l.add(MAP.map(s));
            up.put(n, l.get(0)); ifs.put(n, l.subList(1, l.size()));
        }
    }

    static boolean is(String where, Map<String, byte[]> cls) {
        if (where.toLowerCase(java.util.Locale.ROOT).contains("bukkit")) return false;
        boolean mod = false, srv = where.toLowerCase(java.util.Locale.ROOT).contains("server");
        for (byte[] b : cls.values()) { mod |= BetaIn.base_mod(b); srv |= BetaIn.server(b); }
        return mod && (srv || letters(cls));
    }

    static boolean letters(Map<String, byte[]> cls) {
        BetaIn.names();
        int mine = 0, its = 0;
        for (byte[] b : cls.values()) for (MethodNode m : read(b).methods) for (AbstractInsnNode i : m.instructions) {
            String k, o, n, d;
            if (i instanceof MethodInsnNode) { MethodInsnNode x = (MethodInsnNode) i; k = "M"; o = x.owner; n = x.name; d = " " + x.desc; if (n.startsWith("<")) continue; }
            else if (i instanceof FieldInsnNode) { FieldInsnNode x = (FieldInsnNode) i; k = "F"; o = x.owner; n = x.name; d = ""; }
            else continue;
            boolean c = client(k, o, n + d), s = there(k, o, n + d, new HashSet<>());
            if (c != s) { if (c) mine++; else its++; }
        }
        return its > mine;
    }
    private static boolean client(String k, String o, String m) {
        for (; o != null; o = BetaIn.P_SUPER.get(o)) if ((k.equals("M") ? BetaIn.M_ALL : BetaIn.F_ALL).contains(o + " " + m)) return true;
        return false;
    }
    private static boolean there(String k, String o, String m, Set<String> seen) {
        if (MEM.containsKey(k + " " + o + " " + m)) return true;
        List<String> up = UP.get(o);
        if (up != null && seen.add(o)) for (String u : up) if (there(k, u, m, seen)) return true;
        return false;
    }

    static Map<String, byte[]> only(byte[] zip) {
        Map<String, byte[]> all = new HashMap<>(), r = new HashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                if (e.getName().equals("fabric.mod.json") || e.getName().matches("(?i).*\\.(zip|jar)")) return null;
                if (e.getName().endsWith(".class")) all.put(e.getName().replace('\\', '/'), z.readAllBytes());
            }
            if (!letters(all)) return null;
            String dir = null;
            for (Map.Entry<String, byte[]> e : all.entrySet()) {
                if (!BetaIn.base_mod(e.getValue())) continue;
                String c = new ClassReader(e.getValue()).getClassName() + ".class", d = e.getKey().endsWith(c) ? e.getKey().substring(0, e.getKey().length() - c.length()) : null;
                if (d == null || dir != null && !d.equals(dir)) return null;
                dir = d;
            }
            for (Map.Entry<String, byte[]> e : all.entrySet()) if (e.getKey().startsWith(dir)) r.put(e.getKey().substring(dir.length()), e.getValue());
            return r;
        } catch (IOException | RuntimeException e) { return null; }
    }
    static Set<String> mods(Map<String, byte[]> cls) {
        Set<String> r = new HashSet<>();
        for (Map.Entry<String, byte[]> e : cls.entrySet()) if (BetaIn.base_mod(e.getValue())) r.add(new ClassReader(e.getValue()).getClassName());
        return r;
    }
    static Map<String, byte[]> classes(byte[] zip) throws IOException {
        Map<String, byte[]> r = new HashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) if (e.getName().endsWith(".class")) r.put(e.getName(), z.readAllBytes());
        }
        return r;
    }

    static void twice(List<ClassNode> l) {
        for (ClassNode c : l) {
            Set<String> seen = new HashSet<>();
            c.methods.removeIf(m -> !seen.add(m.name + m.desc));
            c.fields.removeIf(f -> !seen.add(f.name + " " + f.desc));
        }
    }

    static byte[] alone(byte[] zip) throws IOException {
        Map<String, byte[]> all = new java.util.LinkedHashMap<>(), cls = new HashMap<>();
        try (ZipInputStream z = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry e; (e = z.getNextEntry()) != null; ) {
                byte[] b = e.isDirectory() ? new byte[0] : z.readAllBytes();
                all.put(e.getName(), b);
                if (e.getName().endsWith(".class")) cls.put(e.getName(), b);
            }
        }
        if (!letters(cls)) return zip;
        List<ClassNode> got = new ArrayList<>();
        for (byte[] b : cls.values()) { ClassNode c = read(b); if (!CLS.containsKey(c.name)) { UP.put(c.name, up(c)); got.add(c); } }
        Map<String, byte[]> out = new java.util.LinkedHashMap<>();
        for (Map.Entry<String, byte[]> e : all.entrySet()) {
            if (!cls.containsKey(e.getKey())) { out.put(e.getKey(), e.getValue()); continue; }
            ClassNode s = read(e.getValue()), c = new ClassNode();
            s.accept(new ClassRemapper(c, MAP));
            for (MethodNode m : c.methods) player(m, BetaIn.api(c.superName) != null);
            out.put(e.getKey().endsWith(s.name + ".class") ? e.getKey().substring(0, e.getKey().length() - s.name.length() - 6) + c.name + ".class" : e.getKey(), write(c));
        }
        for (ClassNode c : got) UP.remove(c.name);
        return BetaIn.jar(out);
    }

    static void join(Map<String, byte[]> files, Map<String, byte[]> srv) {
        Map<String, ClassNode> mine = new HashMap<>();
        Map<String, String> at = new HashMap<>();
        for (Map.Entry<String, byte[]> e : files.entrySet()) if (e.getKey().endsWith(".class")) { ClassNode c = read(e.getValue()); mine.put(c.name, c); at.put(c.name, e.getKey()); }
        List<ClassNode> got = new ArrayList<>();
        boolean same = false;
        for (byte[] b : srv.values()) {
            ClassNode c = read(b);
            if (CLS.containsKey(c.name)) continue;
            same |= mine.containsKey(c.name) && BetaIn.base_mod(b);
            UP.put(c.name, up(c));
            got.add(c);
        }

        if (!same) return;
        for (ClassNode s : got) {
            ClassNode c = new ClassNode();
            s.accept(new ClassRemapper(c, MAP));
            for (MethodNode m : c.methods) player(m, BetaIn.api(c.superName) != null);
            ClassNode to = mine.get(c.name);
            if (to == null) { files.put(c.name + ".class", write(c)); continue; }
            boolean any = false;
            for (FieldNode f : c.fields) if (to.fields.stream().noneMatch(x -> x.name.equals(f.name))) { to.fields.add(f); any = true; }
            for (MethodNode m : c.methods) {
                MethodNode x = to.methods.stream().filter(k -> k.name.equals(m.name) && k.desc.equals(m.desc)).findFirst().orElse(null);
                if (x != null) any |= by_side(x, m);
                else if (!m.name.startsWith("<")) { to.methods.add(m); any = true; }
            }
            for (MethodNode x : to.methods) if (s.methods.stream().noneMatch(m -> m.name.equals(x.name))) any |= not_there(x, to);
            if (any) files.put(at.get(c.name), write(to));
        }
        for (ClassNode c : got) UP.remove(c.name);
    }

    static boolean by_side(MethodNode x, MethodNode srv) {
        if (x.instructions.size() == 0 || srv.instructions.size() == 0 || code(x).equals(code(srv))) return false;
        LabelNode mine = new LabelNode();
        InsnList l = new InsnList();
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/mod/beta/Beta", "server", "()Z", false));
        l.add(new JumpInsnNode(Opcodes.IFEQ, mine));
        for (AbstractInsnNode i : srv.instructions.toArray()) if (i instanceof FrameNode || i instanceof LineNumberNode) srv.instructions.remove(i);
        l.add(srv.instructions);
        l.add(mine);
        x.instructions.insert(l);
        x.tryCatchBlocks.addAll(srv.tryCatchBlocks);
        x.localVariables = null;
        x.maxLocals = Math.max(x.maxLocals, srv.maxLocals);
        x.maxStack = Math.max(1, Math.max(x.maxStack, srv.maxStack));
        return true;
    }

    static boolean not_there(MethodNode x, ClassNode in) {
        boolean init = x.name.equals("<clinit>");
        String up = BetaIn.api(in.superName);
        int args = Type.getArgumentTypes(x.desc).length;
        if (x.instructions.size() == 0 || !init && (up == null || (x.access & Opcodes.ACC_STATIC) != 0 || !has(up, x.name, args))) return false;
        LabelNode mine = new LabelNode();
        InsnList l = new InsnList();
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/mod/beta/Beta", "server", "()Z", false));
        l.add(new JumpInsnNode(Opcodes.IFEQ, mine));
        int at = 1;
        if (!init) {
            l.add(new VarInsnNode(Opcodes.ALOAD, 0));
            for (Type t : Type.getArgumentTypes(x.desc)) { l.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += t.getSize(); }
            l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, in.superName, x.name, x.desc, false));
        }
        l.add(new InsnNode(Type.getReturnType(x.desc).getOpcode(Opcodes.IRETURN)));
        l.add(mine);
        x.instructions.insert(l);
        x.maxStack = Math.max(x.maxStack, Math.max(2, at));
        return true;
    }
    static boolean has(String c, String name, int args) {
        for (ClassNode k = BetaIn.res(c); k != null && !k.name.equals("java/lang/Object"); k = BetaIn.res(k.superName))
            for (MethodNode m : k.methods) if (m.name.equals(name) && (m.access & Opcodes.ACC_ABSTRACT) == 0 && Type.getArgumentTypes(m.desc).length == args) return true;
        return false;
    }
    static String code(MethodNode m) {
        StringBuilder b = new StringBuilder();
        Map<LabelNode, Integer> at = new HashMap<>();
        int n = 0;
        for (AbstractInsnNode i : m.instructions) if (i instanceof LabelNode) at.put((LabelNode) i, n); else if (i.getOpcode() >= 0) n++;
        for (AbstractInsnNode i : m.instructions) {
            if (i.getOpcode() < 0) continue;
            b.append('\n').append(i.getOpcode()).append(' ');
            if (i instanceof MethodInsnNode) b.append(((MethodInsnNode) i).owner).append(((MethodInsnNode) i).name).append(((MethodInsnNode) i).desc);
            else if (i instanceof FieldInsnNode) b.append(((FieldInsnNode) i).owner).append(((FieldInsnNode) i).name);
            else if (i instanceof TypeInsnNode) b.append(((TypeInsnNode) i).desc);
            else if (i instanceof VarInsnNode) b.append(((VarInsnNode) i).var);
            else if (i instanceof LdcInsnNode) b.append(((LdcInsnNode) i).cst);
            else if (i instanceof IntInsnNode) b.append(((IntInsnNode) i).operand);
            else if (i instanceof IincInsnNode) b.append(((IincInsnNode) i).var).append('+').append(((IincInsnNode) i).incr);
            else if (i instanceof JumpInsnNode) b.append(at.get(((JumpInsnNode) i).label));
        }
        return b.toString();
    }
    static List<String> up(ClassNode c) { List<String> l = new ArrayList<>(); l.add(c.superName); l.addAll(c.interfaces); return l; }

    static void player(MethodNode m, boolean hook) {
        for (AbstractInsnNode q : m.instructions) if (q instanceof MethodInsnNode && BetaIn.api(((MethodInsnNode) q).owner) != null) ((MethodInsnNode) q).desc = ((MethodInsnNode) q).desc.replace("L" + PLAYER_MP + ";", "L" + PLAYER + ";");
        if (!hook || !m.name.startsWith("Handle") || !m.desc.contains("L" + PLAYER_MP + ";")) return;
        InsnList l = new InsnList();
        int at = 1;
        for (Type t : Type.getArgumentTypes(m.desc)) {
            if (t.getDescriptor().equals("L" + PLAYER_MP + ";")) { l.add(new VarInsnNode(Opcodes.ALOAD, at)); l.add(new TypeInsnNode(Opcodes.CHECKCAST, PLAYER_MP)); l.add(new VarInsnNode(Opcodes.ASTORE, at)); }
            at += t.getSize();
        }
        m.instructions.insert(l);
        m.maxStack = Math.max(1, m.maxStack);
        m.desc = m.desc.replace("L" + PLAYER_MP + ";", "L" + PLAYER + ";");
    }
    static ClassNode read(byte[] b) { ClassNode c = new ClassNode(); new ClassReader(b).accept(c, 0); return c; }
    static byte[] write(ClassNode c) { ClassWriter w = new ClassWriter(0); c.accept(w); return w.toByteArray(); }

    private BetaHalf() { }

    static ClassNode faces(List<ClassNode> l, String name) {
        ClassNode f = new ClassNode();
        f.version = Opcodes.V1_8; f.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER; f.name = name; f.superName = "java/lang/Object";
        Set<String> have = new HashSet<>();
        for (ClassNode c : l) if ((c.version & 0xFFFF) < Opcodes.V1_8) for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) {
            if (i.getOpcode() != Opcodes.INVOKESTATIC || !((MethodInsnNode) i).itf) continue;
            MethodInsnNode q = (MethodInsnNode) i;
            String n = q.name + "_" + Integer.toHexString(q.owner.hashCode());
            if (have.add(n + q.desc)) {
                MethodNode g = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, n, q.desc, null, null);
                int at = 0;
                for (Type t : Type.getArgumentTypes(q.desc)) { g.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += t.getSize(); }
                g.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, q.owner, q.name, q.desc, true));
                g.instructions.add(new InsnNode(Type.getReturnType(q.desc).getOpcode(Opcodes.IRETURN)));
                f.methods.add(g);
            }
            q.owner = name; q.name = n; q.itf = false;
        }
        return f.methods.isEmpty() ? null : f;
    }
}
