package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BetaVeins {
    private BetaVeins() { }

    static MethodNode of(BetaIn b, ClassNode c, MethodNode x, java.util.function.Consumer<String> no) {
        MethodNode r = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "veins$", "(" + world(c) + "Ljava/util/Random;II)V", null, null);
        x.accept(r);
        for (AbstractInsnNode i : r.instructions.toArray()) if (i instanceof FrameNode || i instanceof LineNumberNode) r.instructions.remove(i);
        r.localVariables = null; r.visibleAnnotations = null; r.invisibleAnnotations = null; r.tryCatchBlocks.clear();
        MethodNode q = new MethodNode(x.access, x.name, x.desc, null, null);
        q.instructions = r.instructions; q.maxLocals = x.maxLocals; q.maxStack = x.maxStack;
        List<BetaShape.Stmt> l = BetaShape.of(c, q);
        if (l == null) return null;
        AbstractInsnNode[] a = r.instructions.toArray();
        int n = l.size();
        Map<AbstractInsnNode, Integer> at = new HashMap<>();
        for (int s = 0; s < n; s++) for (int i = s == 0 ? 0 : l.get(s - 1).end; i < l.get(s).end; i++) at.put(a[i], s);
        for (int i = l.get(n - 1).end; i < a.length; i++) at.put(a[i], n);

        int[][] next = new int[n][];
        for (int s = 0; s < n; s++) {
            AbstractInsnNode e = a[l.get(s).end - 1];
            for (int i = l.get(s).at; i < l.get(s).end - 1; i++) if (a[i] instanceof JumpInsnNode && at.get(((JumpInsnNode) a[i]).label) != s) { no.accept("a jump out of the middle of a line"); return null; }
            if (e instanceof TableSwitchInsnNode || e instanceof LookupSwitchInsnNode) { no.accept("a switch"); return null; }
            if (e.getOpcode() == Opcodes.RETURN || e.getOpcode() == Opcodes.ATHROW) next[s] = new int[] { n };
            else if (e instanceof JumpInsnNode) { int t = at.get(((JumpInsnNode) e).label); next[s] = e.getOpcode() == Opcodes.GOTO ? new int[] { t } : new int[] { s + 1, t }; }
            else next[s] = new int[] { s + 1 };
        }
        BitSet[] after = after(next, n);

        BitSet keep = new BitSet();
        for (int s = 0; s < n; s++) {
            if (!theirs(b, l.get(s), a)) continue;
            BitSet need = need(c, l, a, next, after, s);
            if (need == null) no.accept("it needs more of the generator than its world and dice"); else keep.or(need);
        }
        if (keep.isEmpty()) return null;

        InsnList o = r.instructions;
        LabelNode[] lab = new LabelNode[n + 1];
        for (int s = 0; s <= n; s++) { lab[s] = new LabelNode(); if (s < n) o.insertBefore(a[l.get(s).at], lab[s]); else o.add(lab[s]); }
        o.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        for (int s = 0; s < n; s++) {
            AbstractInsnNode e = a[l.get(s).end - 1];
            boolean k = keep.get(s);
            if (!k) {

                if (next[s].length > 1) o.insert(e, new JumpInsnNode(Opcodes.GOTO, lab[meet(next, after, s, n)]));
                for (int i = l.get(s).at; i < l.get(s).end; i++) if (a[i].getOpcode() >= 0 && !(a[i] == e && next[s].length == 1 && e.getOpcode() == Opcodes.GOTO) && a[i].getOpcode() != Opcodes.RETURN) o.remove(a[i]);
                continue;
            }
            for (int i = l.get(s).at; i < l.get(s).end; i++) {
                if (!(a[i] instanceof VarInsnNode) || ((VarInsnNode) a[i]).var != 0) continue;
                FieldInsnNode f = (FieldInsnNode) a[i + 1];
                o.remove(f);
                o.set(a[i], new VarInsnNode(Opcodes.ALOAD, f.desc.equals("Ljava/util/Random;") ? 1 : 0));
            }
        }
        return r;
    }
    static String world(ClassNode c) { for (org.objectweb.asm.tree.FieldNode f : c.fields) if ("World".equals(mcp(f.desc))) return f.desc; return "Ljava/lang/Object;"; }
    static String mcp(String d) { return d.length() > 2 && d.charAt(0) == 'L' ? BetaIn.C.get(d.substring(1, d.length() - 1)) : null; }

    private static boolean theirs(BetaIn b, BetaShape.Stmt s, AbstractInsnNode[] a) {
        boolean r = false, block = false, own = false;
        for (int i = s.at; i < s.end; i++) {
            if (a[i] instanceof FieldInsnNode && ((FieldInsnNode) a[i]).getOpcode() == Opcodes.GETSTATIC) { if (b.has(((FieldInsnNode) a[i]).owner)) own = r = true; else block |= "Block".equals(BetaIn.C.get(((FieldInsnNode) a[i]).owner)); }
            if (a[i] instanceof TypeInsnNode && a[i].getOpcode() == Opcodes.NEW) r |= b.has(((TypeInsnNode) a[i]).desc);
            if (a[i] instanceof MethodInsnNode && a[i].getOpcode() == Opcodes.INVOKESTATIC) r |= b.has(((MethodInsnNode) a[i]).owner);
        }
        return r && (own || !block);
    }

    private static BitSet need(ClassNode c, List<BetaShape.Stmt> l, AbstractInsnNode[] a, int[][] next, BitSet[] after, int s) {
        int n = l.size();
        BitSet k = new BitSet();
        Deque<Integer> todo = new ArrayDeque<>();
        todo.add(s); k.set(s);
        while (!todo.isEmpty()) {
            int x = todo.poll();
            for (int i = l.get(x).at; i < l.get(x).end; i++) {
                if (a[i] instanceof IincInsnNode) stores(l, a, next, ((IincInsnNode) a[i]).var, x, k, todo);
                if (!(a[i] instanceof VarInsnNode) || a[i].getOpcode() > Opcodes.ALOAD) continue;
                int v = ((VarInsnNode) a[i]).var;
                if (v == 1) return null;
                if (v == 0) {
                    if (!(a[i + 1] instanceof FieldInsnNode) || a[i + 1].getOpcode() != Opcodes.GETFIELD) return null;
                    String d = ((FieldInsnNode) a[i + 1]).desc;
                    if (!d.equals("Ljava/util/Random;") && !"World".equals(mcp(d))) return null;
                } else stores(l, a, next, v, x, k, todo);
            }

            for (int j = 0; j < n; j++) {
                if (next[j].length < 2 || k.get(j) || x != j && after[j].get(x)) continue;
                for (int t : next[j]) if (t == x || t < n && after[t].get(x)) { k.set(j); todo.add(j); break; }
            }
        }
        return k;
    }

    private static void stores(List<BetaShape.Stmt> l, AbstractInsnNode[] a, int[][] next, int v, int x, BitSet k, Deque<Integer> todo) {
        int n = l.size();
        List<List<Integer>> prev = new ArrayList<>();
        for (int i = 0; i <= n; i++) prev.add(new ArrayList<>());
        for (int i = 0; i < n; i++) for (int t : next[i]) prev.get(t).add(i);
        BitSet seen = new BitSet();
        Deque<Integer> q = new ArrayDeque<>(prev.get(x));
        while (!q.isEmpty()) {
            int s = q.poll();
            if (seen.get(s)) continue;
            seen.set(s);
            boolean put = false, full = false;
            for (int i = l.get(s).at; i < l.get(s).end; i++) {
                if (a[i] instanceof VarInsnNode && a[i].getOpcode() >= Opcodes.ISTORE && a[i].getOpcode() <= Opcodes.ASTORE && ((VarInsnNode) a[i]).var == v) put = full = true;
                if (a[i] instanceof IincInsnNode && ((IincInsnNode) a[i]).var == v) put = true;
            }
            if (put && !k.get(s)) { k.set(s); todo.add(s); }
            if (!full) q.addAll(prev.get(s));
        }
    }

    private static BitSet[] after(int[][] next, int n) {
        BitSet[] r = new BitSet[n + 1];
        for (int i = 0; i <= n; i++) { r[i] = new BitSet(); if (i < n) r[i].set(0, n + 1); else r[i].set(n); }
        for (boolean more = true; more; ) {
            more = false;
            for (int i = n - 1; i >= 0; i--) {
                BitSet s = (BitSet) r[next[i][0]].clone();
                for (int t : next[i]) s.and(r[t]);
                s.set(i);
                if (!s.equals(r[i])) { r[i] = s; more = true; }
            }
        }
        return r;
    }

    private static int meet(int[][] next, BitSet[] after, int s, int n) {
        BitSet c = (BitSet) after[s].clone();
        c.clear(s);
        for (int i = c.nextSetBit(0); i >= 0; i = c.nextSetBit(i + 1)) {
            BitSet o = (BitSet) after[i].clone();
            o.and(c);
            if (o.equals(c)) return i;
        }
        return n;
    }
}
