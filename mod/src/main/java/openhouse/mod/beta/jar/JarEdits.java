package openhouse.mod.beta.jar;

import openhouse.vt.BetaShape;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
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
import org.objectweb.asm.tree.analysis.BasicVerifier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

public final class JarEdits {
    private static final java.util.regex.Pattern GAMES = java.util.regex.Pattern.compile("net/minecraft/[\\w/$]+");
    private static final Map<String, String> SHIM = new HashMap<>();

    private static final String[][] OLD = { { "checkAndPushInTile\t(DDD)Z", "checkInTile\t(DDD)Z" }, { "calcBrightness\t(F)F", "getBrightness\t(F)F" }, { "wantSneak\t()Z", "isSneaking\t()Z" } };
    static final String RUN = here("openhouse/mod/beta/jar/JarRun");

    static String here(String l) {
        String v = openhouse.gate.Gate.copy();
        if (v.isEmpty()) return l;
        if (v.equals("7")) for (String[] o : OLD) l = l.replace("\t" + o[0], "\t" + o[1]);
        java.util.regex.Matcher m = GAMES.matcher(l.replace("openhouse/mod/", "openhouse/mod" + v + "/"));
        return m.replaceAll(x -> java.util.regex.Matcher.quoteReplacement(SHIM.computeIfAbsent(x.group(), n -> {
            String in = "openhouse/v" + v + "/shim/" + n;
            return JarEdits.class.getResource("/" + in + ".class") != null ? in : n;
        })));
    }
    static final Map<String, Map<String, List<String[]>>> BY = new HashMap<>();
    static final Set<String> DONE = new HashSet<>();
    public static Consumer<String> log = s -> System.out.println("[RUBE beta] " + s);

    static void read(String mod) {
        try (InputStream in = JarEdits.class.getResourceAsStream("/openhouse_jar/" + mod + ".edits")) {
            if (in != null) add(mod, new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) { log.accept("jar edits of " + mod + ": " + e); }
    }
    public static synchronized void add(String mod, String lines) {
        for (String l : here(lines).split("\n")) {

            boolean papi = l.startsWith("papi ");
            if (papi && !PAPI.add(l)) continue;
            String[] t = (papi ? l.substring(5) : l).split("\t", -1);
            if (t.length > 2) BY.computeIfAbsent(t[1], k -> new LinkedHashMap<>()).computeIfAbsent(papi ? "papi" : mod, k -> new ArrayList<>()).add(t);
        }
    }
    static final Set<String> PAPI = new HashSet<>();
    static void once(ClassNode c) {
        synchronized (DONE) { if (!DONE.add(c.name)) return; }
        Map<String, List<String[]>> by = BY.get(c.name);
        if (by != null) apply(c, by);
    }

    public static int apply(ClassNode c, Map<String, List<String[]>> by) {
        int n = 0;
        Map<String, Map<String, List<String[]>>> code = new LinkedHashMap<>();
        for (Map.Entry<String, List<String[]>> e : by.entrySet()) for (String[] t : e.getValue())
            if (t[0].equals("C") || t[0].equals("G")) code.computeIfAbsent(t[2] + " " + t[3], k -> new LinkedHashMap<>()).computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(t);
        for (Map.Entry<String, Map<String, List<String[]>>> e : code.entrySet()) try { n += inside(c, e.getKey(), e.getValue()); } catch (RuntimeException x) { log.accept("jar edits in " + c.name + "." + e.getKey() + " are out: " + x); }
        for (Map.Entry<String, List<String[]>> e : by.entrySet()) try { members(c, e.getKey(), e.getValue()); } catch (RuntimeException x) { log.accept("jar members of " + e.getKey() + " in " + c.name + ": " + x); }
        return n;
    }

    static MethodNode find(ClassNode c, String name, String desc) { for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m; return null; }
    static void args(InsnList l, String desc, int at) { for (Type t : Type.getArgumentTypes(desc)) { l.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += t.getSize(); } }
    static InsnNode ret(String desc) { return new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)); }

    static void members(ClassNode c, String mod, List<String[]> lines) {
        Map<String, String> was = new HashMap<>();
        for (String[] t : lines) switch (t[0]) {
            case "I": if (!c.interfaces.contains(t[2])) c.interfaces.add(t[2]); break;
            case "F": { boolean had = false; for (FieldNode f : c.fields) had |= f.name.equals(t[2]); if (!had) c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, t[2], t[3], null, null)); break; }
            case "M": {
                if (find(c, t[2], t[3]) != null) break;
                MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, t[2], t[3], null, null);
                m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); args(m.instructions, t[3], 1);
                m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, t[4], t[5], t[6], false)); m.instructions.add(ret(t[3]));
                size(m); c.methods.add(m);
                break;
            }
            case "O": over(c, mod, t, was); break;
            case "K": ours(c, mod, t); break;
            case "N": for (MethodNode m : c.methods) if (m.name.equals("<init>")) for (AbstractInsnNode i : m.instructions.toArray()) if (i.getOpcode() == Opcodes.RETURN) {
                InsnList l = new InsnList();
                l.add(new VarInsnNode(Opcodes.ALOAD, 0)); l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, t[2], t[3], t[4], false));
                m.instructions.insertBefore(i, l);
            }
                break;
            default:
        }
        for (String[] t : lines) if (t[0].equals("S") && find(c, t[2], t[4]) == null) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, t[2], t[4], null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); args(m.instructions, t[4], 1);
            String w = t[5].equals("own") ? was.get(t[3] + " " + t[4]) : null;

            boolean here = w == null ? t[5].equals("own") && find(c, t[3], t[4]) != null : !w.isEmpty();
            String[] up = here ? null : above(c, t[3], t[4]);
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, here ? c.name : up != null ? up[0] : c.superName, w == null || w.isEmpty() ? t[3] : w, t[4], up != null && up[1] != null));
            m.instructions.add(ret(t[4]));
            size(m); c.methods.add(m);
        }
    }
    static void size(MethodNode m) { int n = 1; for (Type t : Type.getArgumentTypes(m.desc)) n += t.getSize(); m.maxLocals = n + 2; m.maxStack = n + 4; }

    static void ours(ClassNode c, String mod, String[] t) {
        MethodNode m = find(c, t[2], t[3]);
        if (m == null) { m = new MethodNode(Opcodes.ACC_PUBLIC, t[2], t[3], null, null); m.instructions.add(new InsnNode(Opcodes.RETURN)); size(m); c.methods.add(m); }
        InsnList l = new InsnList();
        LabelNode a = lab(), z = lab(), h = lab(), on = lab();
        gone(l, mod, a, on);
        l.add(a); l.add(new VarInsnNode(Opcodes.ALOAD, 0)); args(l, t[3], 1);
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, t[4], t[5], t[6], false)); l.add(z); l.add(new JumpInsnNode(Opcodes.GOTO, on));
        l.add(h); oops(l, mod + ": " + c.name + "." + t[2]); l.add(on);
        m.tryCatchBlocks.add(new TryCatchBlockNode(a, z, h, "java/lang/Throwable"));
        m.instructions.insert(l);
    }

    static void gone(InsnList l, String mod, LabelNode live, LabelNode was) {
        l.add(new org.objectweb.asm.tree.FieldInsnNode(Opcodes.GETSTATIC, RUN, "gone_any", "Z")); l.add(new JumpInsnNode(Opcodes.IFEQ, live));
        l.add(new LdcInsnNode(mod)); l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "gone", "(Ljava/lang/String;)Z", false)); l.add(new JumpInsnNode(Opcodes.IFNE, was));
    }
    static void oops(InsnList l, String what) { l.add(new LdcInsnNode(what)); l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "oops", "(Ljava/lang/Throwable;Ljava/lang/String;)Z", false)); l.add(new InsnNode(Opcodes.POP)); }

    static void over(ClassNode c, String mod, String[] t, Map<String, String> was) {
        MethodNode o = find(c, t[2], t[3]);
        if (o != null && (o.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) { log.accept(mod + ": " + c.name + "." + t[2] + " can't be overridden"); return; }
        MethodNode m = new MethodNode(o == null ? Opcodes.ACC_PUBLIC : o.access & ~(Opcodes.ACC_FINAL | Opcodes.ACC_SYNTHETIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNCHRONIZED), t[2], t[3], null, null);
        if (o != null) { o.name = "was$" + mod + "$" + t[2]; o.access = o.access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PUBLIC; was.put(t[2] + " " + t[3], o.name); }
        else was.put(t[2] + " " + t[3], "");
        InsnList l = m.instructions;
        LabelNode a = lab(), z = lab(), h = lab(), fb = lab();
        String[] up = o == null ? above(c, t[2], t[3]) : null;
        if (o != null || up != null) gone(l, mod, a, fb);
        l.add(a); l.add(new VarInsnNode(Opcodes.ALOAD, 0)); args(l, t[3], 1);
        l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, t[4], t[5], t[6], false)); l.add(z); l.add(ret(t[3]));
        l.add(h);

        if (o == null && up == null) { l.add(new InsnNode(Opcodes.DUP)); oops(l, mod + ": " + c.name + "." + t[2]); l.add(new InsnNode(Opcodes.ATHROW)); }
        else {
            oops(l, mod + ": " + c.name + "." + t[2]);
            l.add(fb);
            l.add(new VarInsnNode(Opcodes.ALOAD, 0)); args(l, t[3], 1);
            l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, o == null ? up[0] : c.name, o == null ? t[2] : o.name, t[3], o == null && up[1] != null)); l.add(ret(t[3]));
        }
        m.tryCatchBlocks.add(new TryCatchBlockNode(a, z, h, "java/lang/Throwable"));
        size(m); c.methods.add(m);
    }

    static String[] above(ClassNode c, String name, String desc) {
        if (has(c.superName, name, desc, new java.util.HashSet<>())) return new String[] { c.superName, null };
        for (String i : c.interfaces) if (has(i, name, desc, new java.util.HashSet<>())) return new String[] { i, "itf" };
        return null;
    }
    static boolean has(String n, String name, String desc, java.util.Set<String> seen) {
        if (n == null || !seen.add(n)) return false;
        ClassNode k = new ClassNode();
        try (InputStream in = JarEdits.class.getResourceAsStream("/" + n + ".class")) {
            if (in == null) return false;
            new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(k, org.objectweb.asm.ClassReader.SKIP_CODE);
        } catch (Exception e) { return false; }
        MethodNode m = find(k, name, desc);
        if (m != null) return (m.access & Opcodes.ACC_ABSTRACT) == 0;
        if (has(k.superName, name, desc, seen)) return true;
        for (String i : k.interfaces) if (has(i, name, desc, seen)) return true;
        return false;
    }

    static LabelNode lab() { return new LabelNode(new Label()); }
    static MethodNode copy(MethodNode m) {
        MethodNode r = new MethodNode(Opcodes.ASM9, m.access, m.name, m.desc, m.signature, m.exceptions == null ? null : m.exceptions.toArray(new String[0]));
        m.accept(r);
        return r;
    }

    static void put(MethodNode m, MethodNode r) {
        m.instructions.clear();
        m.instructions.add(r.instructions);
        m.tryCatchBlocks = r.tryCatchBlocks; m.localVariables = r.localVariables;
        m.maxLocals = r.maxLocals; m.maxStack = r.maxStack;
    }

    static int inside(ClassNode c, String key, Map<String, List<String[]>> by) {
        int sp = key.indexOf(' ');
        MethodNode m = find(c, key.substring(0, sp), key.substring(sp + 1));
        if (m == null) { log.accept("no " + c.name + "." + key + " here, jar edits for it are out"); return 0; }
        MethodNode was = copy(m);
        List<String[]> all = new ArrayList<>(); Map<String[], String> mod = new java.util.IdentityHashMap<>();
        for (Map.Entry<String, List<String[]>> e : by.entrySet()) for (String[] t : e.getValue()) { all.add(t); mod.put(t, e.getKey()); }
        List<String[]> good = all;
        MethodNode r = build(c, was, all, mod);
        if (r == null) {

            good = new ArrayList<>();
            Map<String, List<String[]>> sets = new LinkedHashMap<>(); int k = 0;
            for (String[] t : all) sets.computeIfAbsent(mod.get(t) + " " + (t[6].equals("-") ? "-" + k++ : t[6].substring(0, t[6].indexOf('_'))), x -> new ArrayList<>()).add(t);
            Map<String, String> bad = new LinkedHashMap<>();
            for (boolean more = true; more; ) {
                more = false; bad.clear();
                for (java.util.Iterator<Map.Entry<String, List<String[]>>> it = sets.entrySet().iterator(); it.hasNext(); ) {
                    Map.Entry<String, List<String[]>> e = it.next();
                    List<String[]> next = new ArrayList<>(good); next.addAll(e.getValue());
                    MethodNode x = build(c, was, next, mod);
                    if (x == null) { bad.put(e.getKey(), why); continue; }
                    r = x; good = next; it.remove(); more = true;
                }
            }
            for (Map.Entry<String, String> e : bad.entrySet()) log.accept("jar: an edit of " + e.getKey().replace(" u", "'s (") + ") in " + c.name + "." + m.name + " doesn't fit, left out: " + e.getValue());
        }
        if (r != null) put(m, r);
        if (r != null) for (String[] t : good) JarBeat.EDITED.computeIfAbsent(c.name.replace('/', '.') + "." + m.name, k -> java.util.concurrent.ConcurrentHashMap.newKeySet()).add(mod.get(t));
        return good.size();
    }

    static MethodNode build(ClassNode c, MethodNode from, List<String[]> edits, Map<String[], String> mod) {
        MethodNode m = copy(from);
        try { new Build(c, m, edits, mod).go(); new Analyzer<>(new BasicVerifier()).analyze(c.name, m); }
        catch (AnalyzerException | IllegalArgumentException | IndexOutOfBoundsException e) { why = e.getMessage(); return null; }
        return m;
    }
    static String why;

    static final class Build {
        final ClassNode c; final MethodNode m; final List<String[]> edits; final Map<String[], String> mod;
        final InsnList l; AbstractInsnNode[] a; List<BetaShape.Stmt> st;
        final Map<String, LabelNode> at = new HashMap<>(), units = new HashMap<>();
        final Map<String, Integer> own = new LinkedHashMap<>();
        int next;
        Build(ClassNode c, MethodNode m, List<String[]> edits, Map<String[], String> mod) { this.c = c; this.m = m; this.edits = edits; this.mod = mod; l = m.instructions; next = m.maxLocals; }

        void go() {
            a = l.toArray();
            st = BetaShape.of(c, m);
            if (st == null) throw new IllegalArgumentException("no code");
            for (String[] t : edits) if (!t[6].equals("-")) units.put(mod.get(t) + " " + t[6], lab());
            int[] move = null;
            for (String[] t : edits) if (Integer.parseInt(t[4]) != st.size()) { if (move == null) move = moved(Integer.parseInt(t[4])); }
            if (move != null) { for (int i = 0; i < edits.size(); i++) { String[] t = edits.get(i).clone(); mod.put(t, mod.get(edits.get(i))); shift(t, move); one(t); } }
            else for (String[] t : edits) one(t);
            if (at.containsKey("a" + (st.size() - 1))) {
                Type r = Type.getReturnType(m.desc);
                if (r.getSort() != Type.VOID) l.add(new InsnNode(r.getSort() >= Type.ARRAY ? Opcodes.ACONST_NULL : r.getSort() == Type.LONG ? Opcodes.LCONST_0 : r.getSort() == Type.FLOAT ? Opcodes.FCONST_0 : r.getSort() == Type.DOUBLE ? Opcodes.DCONST_0 : Opcodes.ICONST_0));
                l.add(new InsnNode(r.getOpcode(Opcodes.IRETURN)));
            }
            InsnList top = new InsnList();
            for (Map.Entry<String, Integer> e : own.entrySet()) {
                char k = e.getKey().charAt(e.getKey().length() - 1);
                top.add(new InsnNode(k == 'A' ? Opcodes.ACONST_NULL : k == 'I' ? Opcodes.ICONST_0 : k == 'J' ? Opcodes.LCONST_0 : k == 'F' ? Opcodes.FCONST_0 : Opcodes.DCONST_0));
                top.add(new VarInsnNode(type(k).getOpcode(Opcodes.ISTORE), e.getValue()));
            }
            l.insert(top);
            m.maxLocals = next + 2; m.maxStack += 12;
            m.localVariables = null;
        }

        int[] moved(int n) {
            try (InputStream in = JarEdits.class.getResourceAsStream("/" + c.name + ".class")) {
                if (in == null) throw new IllegalArgumentException("not the method it was made for");
                ClassNode k = new ClassNode();
                new org.objectweb.asm.ClassReader(in.readAllBytes()).accept(k, 0);
                MethodNode o = find(k, m.name, m.desc);
                List<BetaShape.Stmt> s = o == null ? null : BetaShape.of(k, o);
                if (s == null || s.size() != n) throw new IllegalArgumentException("not the method it was made for");
                int[] x = new int[s.size()], y = new int[st.size()];
                for (int i = 0; i < x.length; i++) x[i] = s.get(i).words.hashCode();
                for (int i = 0; i < y.length; i++) y[i] = st.get(i).words.hashCode();
                return BetaShape.lcs(y, x);
            } catch (IOException e) { throw new IllegalArgumentException(e); }
        }
        void shift(String[] t, int[] move) {
            t[5] = shift(t[5], move);
            if (t[0].equals("G")) { t[7] = shift(t[7], move); return; }
            if (!t[12].equals("-")) { StringBuilder s = new StringBuilder(); for (String x : t[12].split(" ")) { int e = x.indexOf('='); s.append(s.length() == 0 ? "" : " ").append(x, 0, e + 1).append(shift(x.substring(e + 1), move)); } t[12] = s.toString(); }
            if (!t[14].equals("-") && !t[14].startsWith("u")) t[14] = shift("a" + t[14], move).substring(1);
        }
        String shift(String s, int[] move) {
            if (s.length() < 2 || "ABab".indexOf(s.charAt(0)) < 0) return s;
            int q = move[Integer.parseInt(s.substring(1))];
            if (q < 0) throw new IllegalArgumentException("another mod took out what it hangs on");
            return s.charAt(0) + "" + q;
        }

        LabelNode spot(char k, int q) {
            return at.computeIfAbsent(k + "" + q, x -> {
                LabelNode r = lab();
                if (k == 'b') l.insertBefore(a[st.get(q).at], r); else l.insert(a[st.get(q).end - 1], r);
                return r;
            });
        }
        LabelNode dest(String[] t, String w) {
            if (w.charAt(0) == 'u') { LabelNode r = units.get(mod.get(t) + " " + w); if (r == null || !placed(t, w)) throw new IllegalArgumentException("goes to one that isn't in"); return r; }
            return spot(w.charAt(0), Integer.parseInt(w.substring(1)));
        }
        boolean placed(String[] t, String w) { for (String[] x : edits) if (x[6].equals(w) && mod.get(x).equals(mod.get(t))) return true; return false; }

        void one(String[] t) {
            char k = t[5].charAt(0);
            int q = t[5].length() > 1 ? Integer.parseInt(t[5].substring(1)) : 0;
            LabelNode u = t[6].equals("-") ? null : units.get(mod.get(t) + " " + t[6]);
            if (k == 'A' || k == 'B') { l.insertBefore(spot(k == 'A' ? 'a' : 'b', q), block(t, u)); return; }
            if (k == 'H') { LabelNode h = at.computeIfAbsent("H", x -> { LabelNode r = lab(); l.insert(r); return r; }); l.insertBefore(h, block(t, u)); return; }
            if (k == 'S') {
                for (AbstractInsnNode i : a) if (i.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) i).name.equals("<init>") && (((MethodInsnNode) i).owner.equals(c.superName) || ((MethodInsnNode) i).owner.equals(c.name))) {
                    LabelNode h = at.computeIfAbsent("S", x -> { LabelNode r = lab(); l.insert(i, r); return r; });
                    l.insertBefore(h, block(t, u));
                    return;
                }
                return;
            }
            for (AbstractInsnNode i : a) if (i.getOpcode() == Opcodes.RETURN) { l.insertBefore(i, block(t, u)); u = null; }
        }

        static Type type(char k) { return k == 'A' ? Type.getObjectType("java/lang/Object") : Type.getType("" + k); }
        int slot(String[] t, String w) {
            if (w.charAt(0) != 'n') return Integer.parseInt(w.substring(1));
            char k = w.charAt(w.length() - 1);
            return own.computeIfAbsent(mod.get(t) + " " + w, x -> { int r = next; next += type(k).getSize(); return r; });
        }
        static char kind(String w) { return w.charAt(0) == 'n' ? w.charAt(w.length() - 1) : w.charAt(0); }

        InsnList block(String[] t, LabelNode u) {
            InsnList r = new InsnList();
            if (u != null) r.add(u);
            if (t[0].equals("G")) { r.add(new JumpInsnNode(Opcodes.GOTO, dest(t, t[7]))); return r; }
            String[] take = t[10].equals("-") ? new String[0] : t[10].split(" "), give = t[11].equals("-") || t[11].equals(".") ? new String[0] : t[11].split(" ");
            boolean bag = !t[11].equals("-");
            int code = next++, box = bag ? next++ : 0;
            if (bag) { r.add(new IntInsnNode(Opcodes.BIPUSH, give.length + 1)); r.add(new TypeInsnNode(Opcodes.ANEWARRAY, "java/lang/Object")); r.add(new VarInsnNode(Opcodes.ASTORE, box)); }
            int s = 0;
            if ((m.access & Opcodes.ACC_STATIC) == 0) { r.add(new VarInsnNode(Opcodes.ALOAD, 0)); s = 1; }
            args(r, m.desc, s);
            for (String w : take) r.add(new VarInsnNode(type(kind(w)).getOpcode(Opcodes.ILOAD), slot(t, w)));
            if (bag) r.add(new VarInsnNode(Opcodes.ALOAD, box));
            r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, t[7], t[8], t[9], false));
            r.add(new VarInsnNode(Opcodes.ISTORE, code));
            LabelNode skip = lab();
            r.add(new VarInsnNode(Opcodes.ILOAD, code)); r.add(new JumpInsnNode(Opcodes.IFLT, skip));
            if (!t[13].equals("-")) {
                LabelNode no = lab();
                r.add(new VarInsnNode(Opcodes.ILOAD, code)); r.add(new InsnNode(Opcodes.ICONST_1)); r.add(new JumpInsnNode(Opcodes.IF_ICMPNE, no));
                if (t[13].equals("V")) r.add(new InsnNode(Opcodes.RETURN));
                else { from_bag(r, box, 0, t[13].charAt(0), t[13].length() > 2 ? t[13].substring(2) : null); r.add(new InsnNode(type(t[13].charAt(0)).getOpcode(Opcodes.IRETURN))); }
                r.add(no);
            }
            for (int i = 0; i < give.length; i++) {
                int d = give[i].indexOf(':');
                String w = d < 0 ? give[i] : give[i].substring(0, d);
                from_bag(r, box, i + 1, kind(w), d < 0 ? null : give[i].substring(d + 1));
                r.add(new VarInsnNode(type(kind(w)).getOpcode(Opcodes.ISTORE), slot(t, w)));
            }
            if (!t[12].equals("-")) for (String x : t[12].split(" ")) {
                int e = x.indexOf('=');
                r.add(new VarInsnNode(Opcodes.ILOAD, code)); r.add(new IntInsnNode(Opcodes.BIPUSH, Integer.parseInt(x.substring(0, e)))); r.add(new JumpInsnNode(Opcodes.IF_ICMPEQ, dest(t, x.substring(e + 1))));
            }
            if (!t[14].equals("-") && !local_only(t, give)) r.add(new JumpInsnNode(Opcodes.GOTO, dest(t, t[14].startsWith("u") ? t[14] : "a" + t[14])));
            r.add(skip);
            return r;
        }

        boolean local_only(String[] t, String[] give) {
            if (t[14].startsWith("u") || t[5].charAt(0) != 'B' || !t[5].substring(1).equals(t[14])) return false;
            BetaShape.Stmt s = st.get(Integer.parseInt(t[14]));
            int var = -1;
            for (int i = s.at; i < s.end; i++) {
                int op = a[i].getOpcode();
                if (op < 0) continue;
                if (var >= 0) return false;
                if (op >= Opcodes.ISTORE && op <= Opcodes.ASTORE) { var = ((VarInsnNode) a[i]).var; continue; }
                boolean maths = op >= Opcodes.ACONST_NULL && op <= Opcodes.ALOAD || op >= Opcodes.IADD && op <= Opcodes.LXOR || op >= Opcodes.I2L && op <= Opcodes.DCMPG
                    || op == Opcodes.GETSTATIC || op == Opcodes.GETFIELD || op == Opcodes.INVOKESTATIC && ((MethodInsnNode) a[i]).owner.equals("java/lang/Math");
                if (!maths) return false;
            }
            if (var < 0) return false;
            for (String g : give) { String w = g.indexOf(':') < 0 ? g : g.substring(0, g.indexOf(':')); if (w.charAt(0) != 'n' && Integer.parseInt(w.substring(1)) == var) return false; }
            return true;
        }
        static void from_bag(InsnList r, int box, int i, char k, String type) {
            r.add(new VarInsnNode(Opcodes.ALOAD, box)); r.add(new IntInsnNode(Opcodes.BIPUSH, i)); r.add(new InsnNode(Opcodes.AALOAD));
            if (k == 'A') { if (type != null && !type.equals("java/lang/Object")) r.add(new TypeInsnNode(Opcodes.CHECKCAST, type)); }
            else r.add(new MethodInsnNode(Opcodes.INVOKESTATIC, RUN, "un" + Character.toLowerCase(k), "(Ljava/lang/Object;)" + k, false));
        }
    }
}
