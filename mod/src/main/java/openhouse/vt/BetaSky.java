package openhouse.vt;

import java.util.ArrayDeque;
import java.util.BitSet;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

final class BetaSky {
    final Predicate<String> world;
    final Predicate<FieldInsnNode> y_field;

    BetaSky(Predicate<String> world, Predicate<FieldInsnNode> y_field) { this.world = world; this.y_field = y_field; }

    int y_arg(String owner, String desc) {
        Type[] a = Type.getArgumentTypes(desc);
        boolean w = owner != null && world.test(owner);
        for (Type t : a) w |= t.getSort() == Type.OBJECT && world.test(t.getInternalName());
        if (!w) return -1;
        for (int i = 0; i + 2 < a.length; i++) if (a[i] == Type.INT_TYPE && a[i + 1] == Type.INT_TYPE && a[i + 2] == Type.INT_TYPE) return i + 1;
        return -1;
    }

    static final int TOP = 1, SEA = 2, OLD = 3, SET = 4;

    final Set<String> set = new HashSet<>();
    Map<String, ClassNode> mine = Map.of();
    void settings(Map<String, ClassNode> all) {
        mine = all;
        Set<String> bad = new HashSet<>();
        for (ClassNode c : all.values()) for (MethodNode m : c.methods) {
            boolean any = false;
            for (AbstractInsnNode i : m.instructions) any |= own_num(i, true) != null;
            if (!any) continue;
            Frame<SourceValue>[] fr;
            try { fr = new Analyzer<>(new SourceInterpreter()).analyze(c.name, m); } catch (AnalyzerException | RuntimeException e) { fr = null; }
            InsnList l = m.instructions;
            for (int k = 0; k < l.size(); k++) {
                String key = own_num(l.get(k), true);
                if (key == null) continue;
                if (fr != null && fr[k] != null && plain(fr[k].getStack(fr[k].getStackSize() - 1), l, fr)) set.add(key); else bad.add(key);
            }
        }
        set.removeAll(bad);
    }

    String own_num(AbstractInsnNode i, boolean put) {
        int op = i.getOpcode();
        if (put ? op != Opcodes.PUTSTATIC && op != Opcodes.PUTFIELD : op != Opcodes.GETSTATIC && op != Opcodes.GETFIELD) return null;
        FieldInsnNode f = (FieldInsnNode) i;
        if (!f.desc.equals("I") && !f.desc.equals("F") && !f.desc.equals("D")) return null;
        for (ClassNode c = mine.get(f.owner); c != null; c = mine.get(c.superName))
            for (FieldNode d : c.fields) if (d.name.equals(f.name) && d.desc.equals(f.desc)) return c.name + "." + f.name;
        return null;
    }
    static final Set<String> BOXES = Set.of("java/lang/Integer", "java/lang/Float", "java/lang/Double", "java/lang/Short", "java/lang/Byte", "java/lang/Long", "java/lang/Number");
    static boolean plain(SourceValue v, InsnList l, Frame<SourceValue>[] fr) {
        Deque<AbstractInsnNode> todo = new ArrayDeque<>(v.insns);
        Set<AbstractInsnNode> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            AbstractInsnNode i = todo.poll();
            if (!seen.add(i)) continue;
            int op = i.getOpcode();
            if (op >= Opcodes.ICONST_M1 && op <= Opcodes.SIPUSH || i instanceof LdcInsnNode && ((LdcInsnNode) i).cst instanceof Number) continue;
            if (i instanceof MethodInsnNode && BOXES.contains(((MethodInsnNode) i).owner)) continue;
            Frame<SourceValue> f = fr[l.indexOf(i)];
            if (f == null || op < Opcodes.I2L || op > Opcodes.I2S) return false;
            todo.addAll(f.getStack(f.getStackSize() - 1).insns);
        }
        return !seen.isEmpty();
    }

    Set<AbstractInsnNode> sets(SourceValue v, InsnList l, Frame<SourceValue>[] fr) {
        Set<AbstractInsnNode> out = new HashSet<>(), seen = new HashSet<>();
        if (set.isEmpty()) return out;
        Deque<AbstractInsnNode> todo = new ArrayDeque<>(v.insns);
        while (!todo.isEmpty()) {
            AbstractInsnNode i = todo.poll();
            if (!seen.add(i)) continue;
            int op = i.getOpcode();
            String k = own_num(i, false);
            if (k != null) { if (set.contains(k) && !y_field.test((FieldInsnNode) i)) out.add(i); continue; }
            Frame<SourceValue> f = fr[l.indexOf(i)];
            if (f != null && op >= Opcodes.I2L && op <= Opcodes.I2S) todo.addAll(f.getStack(f.getStackSize() - 1).insns);
        }
        return out;
    }

    Map<AbstractInsnNode, Integer> find(String cls, MethodNode m, boolean here) {
        Map<AbstractInsnNode, Integer> out = new LinkedHashMap<>();
        if (m.instructions == null || m.instructions.size() == 0) return out;
        here &= (m.access & Opcodes.ACC_STATIC) == 0 && !m.name.equals("<init>");
        boolean any = false;
        for (AbstractInsnNode i : m.instructions) any |= kind(i, here) != 0 || here && mul(i.getOpcode()) || !set.isEmpty() && set.contains(own_num(i, false));
        if (!any) return out;
        for (Type t : Type.getArgumentTypes(m.desc)) if (t.getDescriptor().equals("[B")) return out;
        Frame<SourceValue>[] fr;
        try { fr = new Analyzer<>(new SourceInterpreter()).analyze(cls, m); } catch (AnalyzerException | RuntimeException e) { return out; }
        InsnList l = m.instructions;
        BitSet ys = heights(m, l, fr);

        Set<AbstractInsnNode> no = new HashSet<>();
        Map<AbstractInsnNode, Integer> held = new LinkedHashMap<>();
        for (int k = 0; k < l.size(); k++) {
            AbstractInsnNode i = l.get(k);
            Frame<SourceValue> f = fr[k];
            if (f == null) continue;
            int op = i.getOpcode(), sp = f.getStackSize();
            if (op >= Opcodes.IF_ICMPEQ && op <= Opcodes.IF_ICMPLE || op >= Opcodes.FCMPL && op <= Opcodes.DCMPG) for (int s = 1; s <= 2; s++) {
                Set<AbstractInsnNode> c = kept(f.getStack(sp - s), l, fr);
                if (c.isEmpty()) continue;
                if (height(f.getStack(sp - 3 + s), l, fr, ys)) for (AbstractInsnNode p : c) held.put(p, TOP); else no.addAll(c);
            }
            if (op >= Opcodes.IF_ICMPEQ && op <= Opcodes.IF_ICMPLE || op >= Opcodes.FCMPL && op <= Opcodes.DCMPG) {
                for (int s = 1; s <= 2; s++) for (AbstractInsnNode p : f.getStack(sp - s).insns)
                    if (kind(p, here) != 0 && height(f.getStack(sp - 3 + s), l, fr, ys)) out.put(p, kind(p, here));
                for (int s = 1; s <= 2; s++) for (AbstractInsnNode p : sets(f.getStack(sp - s), l, fr))
                    if (height(f.getStack(sp - 3 + s), l, fr, ys)) out.put(p, SET);
            } else if (op == Opcodes.ISTORE && ys.get(((VarInsnNode) i).var)) {
                for (AbstractInsnNode p : f.getStack(sp - 1).insns) if (kind(p, false) == TOP && num(p) >= 126 && num(p) <= 128) out.put(p, TOP);
            } else if (here && mul(op)) {

                Set<AbstractInsnNode> a = tall(f.getStack(sp - 1), l, fr), b = tall(f.getStack(sp - 2), l, fr);
                if (a.isEmpty() == b.isEmpty() || constant(f.getStack(a.isEmpty() ? sp - 1 : sp - 2))) continue;
                for (AbstractInsnNode y : a) out.put(y, OLD);
                for (AbstractInsnNode y : b) out.put(y, OLD);
            }
        }
        held.keySet().removeAll(no);
        out.putAll(held);
        return out;
    }

    BitSet heights(MethodNode m, InsnList l, Frame<SourceValue>[] fr) {
        BitSet ys = new BitSet();
        int at = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1, n = 0, ya = y_arg(null, m.desc);
        for (Type t : Type.getArgumentTypes(m.desc)) { if (n++ == ya) ys.set(at); at += t.getSize(); }
        for (int k = 0; k < l.size(); k++) {
            if (!(l.get(k) instanceof MethodInsnNode) || fr[k] == null) continue;
            MethodInsnNode c = (MethodInsnNode) l.get(k);
            int a = y_arg(c.owner, c.desc);
            if (a < 0) continue;
            int args = Type.getArgumentTypes(c.desc).length;
            SourceValue v = fr[k].getStack(fr[k].getStackSize() - args + a);
            for (AbstractInsnNode s : v.insns) if (s.getOpcode() == Opcodes.ILOAD) ys.set(((VarInsnNode) s).var);
        }
        return ys;
    }
    boolean is_height(MethodNode m, SourceValue v, InsnList l, Frame<SourceValue>[] fr) { return height(v, l, fr, heights(m, l, fr)); }

    static final String SKY = "openhouse/mod/beta/Sky";
    void fix(String cls, MethodNode m, boolean here) {
        boolean me = here && (m.access & Opcodes.ACC_STATIC) == 0 && !m.name.equals("<init>");
        find(cls, m, here).forEach((i, k) -> {
            String t = i instanceof FieldInsnNode ? ((FieldInsnNode) i).desc : i instanceof LdcInsnNode ? ((LdcInsnNode) i).cst instanceof Double ? "D" : ((LdcInsnNode) i).cst instanceof Float ? "F" : "I" : "I";
            InsnList a = new InsnList();
            if (k == SET && !me) a.add(new InsnNode(Opcodes.ACONST_NULL));
            else if (k != TOP) a.add(new VarInsnNode(Opcodes.ALOAD, 0));
            a.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SKY, k == TOP ? "top" : k == SEA ? "sea" : k == SET ? "held" : "old", "(" + t + (k == TOP ? ")" : "Ljava/lang/Object;)") + t, false));
            m.instructions.insert(i, a);
        });
    }

    static boolean mul(int op) { return op == Opcodes.IMUL || op == Opcodes.DMUL || op == Opcodes.DDIV; }
    static boolean constant(SourceValue v) { for (AbstractInsnNode i : v.insns) if (!(i instanceof LdcInsnNode) && i.getOpcode() > Opcodes.SIPUSH) return false; return true; }
    static double num(AbstractInsnNode i) {
        if (i instanceof IntInsnNode && i.getOpcode() != Opcodes.NEWARRAY) return ((IntInsnNode) i).operand;
        return i instanceof LdcInsnNode && ((LdcInsnNode) i).cst instanceof Number ? ((Number) ((LdcInsnNode) i).cst).doubleValue() : 0;
    }
    static int kind(AbstractInsnNode i, boolean here) { double n = num(i); return n >= 120 && n <= 130 ? TOP : here && n >= 33 && n < 120 ? SEA : 0; }

    static Set<AbstractInsnNode> kept(SourceValue v, InsnList l, Frame<SourceValue>[] fr) {
        Deque<AbstractInsnNode> todo = new ArrayDeque<>(v.insns);
        Set<AbstractInsnNode> seen = new HashSet<>(), out = new HashSet<>();
        boolean local = false, sky = false;
        while (!todo.isEmpty()) {
            AbstractInsnNode i = todo.poll();
            if (!seen.add(i)) continue;
            int op = i.getOpcode();
            Frame<SourceValue> f = fr[l.indexOf(i)];
            if (f == null) return Set.of();
            int sp = f.getStackSize();
            if (num(i) != 0) { if (num(i) < 64 || num(i) > 130) return Set.of(); sky |= num(i) >= 126; out.add(i); }
            else if (load(op)) { local = true; if (!stored(i, f, todo, l, fr)) return Set.of(); }
            else if (op == Opcodes.I2D || op == Opcodes.I2F || op == Opcodes.F2D) todo.addAll(f.getStack(sp - 1).insns);
            else if (op == Opcodes.IADD || op == Opcodes.ISUB || op == Opcodes.DADD || op == Opcodes.DSUB) { if (!constant(f.getStack(sp - 1))) return Set.of(); todo.addAll(f.getStack(sp - 2).insns); }
            else return Set.of();
        }
        return local && sky ? out : Set.of();
    }
    static boolean load(int op) { return op == Opcodes.ILOAD || op == Opcodes.FLOAD || op == Opcodes.DLOAD; }

    static boolean stored(AbstractInsnNode i, Frame<SourceValue> f, Deque<AbstractInsnNode> to, InsnList l, Frame<SourceValue>[] fr) {
        Set<AbstractInsnNode> in = f.getLocal(((VarInsnNode) i).var).insns;
        for (AbstractInsnNode s : in) {
            Frame<SourceValue> g = s instanceof VarInsnNode && s.getOpcode() >= Opcodes.ISTORE ? fr[l.indexOf(s)] : null;
            if (g == null) return false;
            to.addAll(g.getStack(g.getStackSize() - 1).insns);
        }
        return !in.isEmpty();
    }

    Set<AbstractInsnNode> tall(SourceValue v, InsnList l, Frame<SourceValue>[] fr) {
        Deque<AbstractInsnNode> todo = new ArrayDeque<>(v.insns);
        Set<AbstractInsnNode> seen = new HashSet<>(), out = new HashSet<>();
        while (!todo.isEmpty()) {
            AbstractInsnNode i = todo.poll();
            int op = i.getOpcode();
            if (!seen.add(i)) continue;
            if (op == Opcodes.GETFIELD && y_field.test((FieldInsnNode) i) && ((FieldInsnNode) i).desc.equals("I")) out.add(i);
            Frame<SourceValue> f = fr[l.indexOf(i)];
            if (f == null || op != Opcodes.IADD && op != Opcodes.ISUB && op != Opcodes.I2D) continue;
            if (op != Opcodes.ISUB) todo.addAll(f.getStack(f.getStackSize() - 1).insns);
            if (op != Opcodes.I2D) todo.addAll(f.getStack(f.getStackSize() - 2).insns);
        }
        return out;
    }

    boolean height(SourceValue v, InsnList l, Frame<SourceValue>[] fr, BitSet ys) { return height(v, l, fr, ys, new HashSet<>()); }
    boolean height(SourceValue v, InsnList l, Frame<SourceValue>[] fr, BitSet ys, Set<AbstractInsnNode> seen) {
        Deque<AbstractInsnNode> todo = new ArrayDeque<>(v.insns);
        while (!todo.isEmpty()) {
            AbstractInsnNode i = todo.poll();
            if (!seen.add(i)) continue;
            int op = i.getOpcode();
            if (op == Opcodes.ILOAD && ys.get(((VarInsnNode) i).var)) return true;
            if (op == Opcodes.GETFIELD && y_field.test((FieldInsnNode) i)) return true;
            Frame<SourceValue> f = fr[l.indexOf(i)];
            if (f == null) continue;
            int sp = f.getStackSize();
            if (load(op)) stored(i, f, todo, l, fr);
            else if (op == Opcodes.IADD) { todo.addAll(f.getStack(sp - 1).insns); todo.addAll(f.getStack(sp - 2).insns); }
            else if (op == Opcodes.DADD) { todo.addAll(f.getStack(sp - 1).insns); todo.addAll(f.getStack(sp - 2).insns); }
            else if (op == Opcodes.DSUB) todo.addAll(f.getStack(sp - 2).insns);
            else if (op == Opcodes.ISUB) { if (!height(f.getStack(sp - 1), l, fr, ys, seen)) todo.addAll(f.getStack(sp - 2).insns); }
            else if (op == Opcodes.D2I || op == Opcodes.F2I || op == Opcodes.I2D || op == Opcodes.DUP) todo.addAll(f.getStack(sp - 1).insns);
        }
        return false;
    }
}
