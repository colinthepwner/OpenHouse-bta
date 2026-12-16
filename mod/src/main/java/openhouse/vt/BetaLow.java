package openhouse.vt;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.*;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

final class BetaLow {
    final Predicate<String> world;
    final BetaSky sky;

    final Map<String, Integer> flat = new HashMap<>();
    BetaLow(Predicate<String> world, BetaSky sky) { this.world = world; this.sky = sky; }

    static String key(FieldInsnNode f) { return f.owner + "." + f.name; }
    void arrays(ClassNode c) {
        for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) {
            if (!(i instanceof MultiANewArrayInsnNode)) continue;
            AbstractInsnNode to = i.getNext();
            while (to != null && to.getOpcode() < 0) to = to.getNext();
            if (!(to instanceof FieldInsnNode)) continue;
            int d = ((MultiANewArrayInsnNode) i).dims;
            AbstractInsnNode p = i.getPrevious();
            for (int k = d - 1; k >= 0 && p != null; p = p.getPrevious()) {
                if (p.getOpcode() < 0) continue;
                if (p.getOpcode() > Opcodes.SIPUSH && !(p instanceof LdcInsnNode)) break;
                if (BetaSky.num(p) == 128) flat.put(key((FieldInsnNode) to), k);
                k--;
            }
        }
    }

    String why(String cls, MethodNode m) {
        if (m.instructions == null || m.instructions.size() == 0) return null;
        for (Type t : Type.getArgumentTypes(m.desc)) if (t.getDescriptor().equals("[B")) return null;
        boolean any = false;
        for (AbstractInsnNode i : m.instructions) any |= i.getOpcode() == Opcodes.I2B || i.getOpcode() == Opcodes.BALOAD || i instanceof FieldInsnNode && flat.containsKey(key((FieldInsnNode) i));
        if (!any) return null;
        Frame<SourceValue>[] fr;
        try { fr = new Analyzer<>(new SourceInterpreter()).analyze(cls, m); } catch (Exception e) { return null; }
        InsnList l = m.instructions;
        for (int k = 0; k < l.size(); k++) {
            if (fr[k] == null || !(l.get(k) instanceof MethodInsnNode)) continue;
            MethodInsnNode c = (MethodInsnNode) l.get(k);
            Type[] a = Type.getArgumentTypes(c.desc);
            int y = -1;
            if (world.test(c.owner)) for (int i = 0; i + 2 < a.length && y < 0; i++) if (a[i] == Type.INT_TYPE && a[i + 1] == Type.INT_TYPE && a[i + 2] == Type.INT_TYPE) y = i + 1;
            if (y >= 0 && cut(fr[k].getStack(fr[k].getStackSize() - a.length + y), l, fr)) return "a height in a byte";
        }
        for (int k = 0; k < l.size(); k++) {
            int op = l.get(k).getOpcode();
            if (fr[k] == null || op < Opcodes.IALOAD || op > Opcodes.SALOAD) continue;
            SourceValue arr = fr[k].getStack(fr[k].getStackSize() - 2);
            int d = 0;
            while (arr.insns.size() == 1 && arr.insns.iterator().next().getOpcode() == Opcodes.AALOAD) { int at = l.indexOf(arr.insns.iterator().next()); d++; arr = fr[at].getStack(fr[at].getStackSize() - 2); }
            for (AbstractInsnNode f : arr.insns) if (f instanceof FieldInsnNode && flat.getOrDefault(key((FieldInsnNode) f), -1) == d && sky.is_height(m, fr[k].getStack(fr[k].getStackSize() - 1), l, fr)) return "a height into an array of 128";
        }
        return null;
    }

    static boolean cut(SourceValue v, InsnList l, Frame<SourceValue>[] fr) {
        Deque<AbstractInsnNode> todo = new ArrayDeque<>(v.insns);
        Set<AbstractInsnNode> seen = new HashSet<>();
        while (!todo.isEmpty()) {
            AbstractInsnNode i = todo.poll();
            if (!seen.add(i)) continue;
            int op = i.getOpcode();
            if (op == Opcodes.I2B || op == Opcodes.BALOAD) return true;
            Frame<SourceValue> f = fr[l.indexOf(i)];
            if (f == null) continue;
            if (op == Opcodes.ILOAD) { for (AbstractInsnNode s : f.getLocal(((VarInsnNode) i).var).insns) if (s.getOpcode() == Opcodes.ISTORE) todo.add(s); }
            else if (op == Opcodes.ISTORE) todo.addAll(f.getStack(f.getStackSize() - 1).insns);
            else if (op == Opcodes.IADD || op == Opcodes.ISUB) todo.addAll(f.getStack(f.getStackSize() - 2).insns);
        }
        return false;
    }
}
