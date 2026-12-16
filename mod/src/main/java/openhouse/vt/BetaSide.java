package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.BasicInterpreter;
import org.objectweb.asm.tree.analysis.BasicValue;
import org.objectweb.asm.tree.analysis.Frame;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BetaSide {
    private final Map<String, Boolean> ONE = new HashMap<>();
    private final Map<String, String> UP = new HashMap<>();
    private BetaSide() { }

    boolean one(String n) {
        Boolean b = ONE.get(n);
        if (b != null) return b;
        boolean r = false;
        for (String k = n; k != null && !k.startsWith("java/") && !r; ) {
            r = k.startsWith("net/minecraft/client/") || k.startsWith("net/minecraft/server/");
            ClassNode c = UP.containsKey(k) ? null : BetaIn.res(k);
            k = UP.containsKey(k) ? UP.get(k) : c == null ? null : c.superName;
        }
        ONE.put(n, r);
        return r;
    }
    boolean one(Type t) { return t != null && t.getSort() == Type.OBJECT && one(t.getInternalName()); }

    static void casts(List<ClassNode> l) {
        BetaSide s = new BetaSide();
        for (ClassNode c : l) s.UP.put(c.name, c.superName);
        for (ClassNode c : l) if (!s.one(c.name)) s.casts(c);
    }
    void casts(ClassNode c) {
        for (MethodNode m : c.methods) {
            if (m.instructions.size() == 0 || !talks(m)) continue;
            Frame<BasicValue>[] f;
            try { f = new Analyzer<>(new Typed()).analyze(c.name, m); } catch (AnalyzerException | RuntimeException e) { continue; }
            AbstractInsnNode[] all = m.instructions.toArray();
            for (int i = 0; i < all.length; i++) if (f[i] != null) fit(m, all[i], f[i]);
        }
    }
    boolean talks(MethodNode m) {
        if (in(m.desc)) return true;
        for (AbstractInsnNode i : m.instructions) {
            if (i instanceof TypeInsnNode && one(Type.getObjectType(((TypeInsnNode) i).desc))) return true;
            if (i instanceof MethodInsnNode && in(((MethodInsnNode) i).desc) || i instanceof FieldInsnNode && one(Type.getType(((FieldInsnNode) i).desc))) return true;
        }
        return false;
    }
    boolean in(String desc) { for (Type t : Type.getArgumentTypes(desc)) if (one(t)) return true; return one(Type.getReturnType(desc)); }
    void fit(MethodNode m, AbstractInsnNode i, Frame<BasicValue> f) {
        Type[] want;
        if (i instanceof MethodInsnNode) {
            MethodInsnNode k = (MethodInsnNode) i;
            Type[] a = Type.getArgumentTypes(k.desc);
            int me = k.getOpcode() == Opcodes.INVOKESTATIC ? 0 : 1;
            want = new Type[a.length + me];
            System.arraycopy(a, 0, want, me, a.length);
            if (me == 1 && !k.name.equals("<init>") && k.getOpcode() != Opcodes.INVOKESPECIAL) want[0] = Type.getObjectType(k.owner);
        } else if (i instanceof FieldInsnNode) {
            FieldInsnNode k = (FieldInsnNode) i;
            Type o = Type.getObjectType(k.owner), v = Type.getType(k.desc);
            want = k.getOpcode() == Opcodes.GETFIELD ? new Type[]{ o } : k.getOpcode() == Opcodes.PUTFIELD ? new Type[]{ o, v } : k.getOpcode() == Opcodes.PUTSTATIC ? new Type[]{ v } : new Type[0];
        } else if (i.getOpcode() == Opcodes.ARETURN) want = new Type[]{ Type.getReturnType(m.desc) };
        else return;
        int base = f.getStackSize() - want.length, low = -1;
        for (int k = want.length - 1; k >= 0; k--) if (off(f.getStack(base + k).getType(), want[k])) low = k;
        if (low < 0) return;

        InsnList l = new InsnList(), back = new InsnList();
        int at = m.maxLocals;
        for (int k = want.length - 1; k >= low; k--) {
            BasicValue v = f.getStack(base + k);
            Type t = v.getType() == null ? Type.getObjectType("java/lang/Object") : v.getType();
            InsnList one = new InsnList();
            if (k > low) { l.add(new VarInsnNode(t.getOpcode(Opcodes.ISTORE), at)); one.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += v.getSize(); }
            if (off(v.getType(), want[k])) one.add(new TypeInsnNode(Opcodes.CHECKCAST, want[k].getInternalName()));
            back.insert(one);
        }
        m.maxLocals = Math.max(m.maxLocals, at);
        l.add(back);
        m.instructions.insertBefore(i, l);
    }
    boolean off(Type is, Type want) {
        return is != null && want != null && want.getSort() == Type.OBJECT && is.getSort() == Type.OBJECT && !is.equals(want) && (one(is) || one(want)) && !want.getInternalName().equals("java/lang/Object");
    }

    static final class Typed extends BasicInterpreter {
        static final Type OBJ = Type.getObjectType("java/lang/Object");
        Typed() { super(Opcodes.ASM9); }
        @Override public BasicValue newValue(Type t) { return t != null && (t.getSort() == Type.OBJECT || t.getSort() == Type.ARRAY) ? new BasicValue(t) : super.newValue(t); }

        static boolean none(BasicValue v) { return v.getType() != null && v.getType().getDescriptor().equals("Lnull;"); }
        @Override public BasicValue merge(BasicValue a, BasicValue b) {
            if (a.equals(b) || none(b) && a.isReference()) return a;
            if (none(a) && b.isReference()) return b;
            return a.isReference() && b.isReference() ? new BasicValue(OBJ) : BasicValue.UNINITIALIZED_VALUE;
        }
    }
}
