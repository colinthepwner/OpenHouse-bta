package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.Map;
import java.util.Set;

final class BetaPop {
    private BetaPop() { }

    static final Map<String, String> WHAT = Map.of("ChunkProviderGenerate", "surface", "ChunkProviderHell", "nether", "BiomeGenHell", "hell");

    static String name(BetaIn b, ClassNode c) { return "Pop_" + b.id + "_" + BetaJar.simple(c.name); }
    static void take(BetaIn b, ClassNode c) {
        String what = WHAT.get(BetaJar.mcp(c.name));
        if (what == null) return;
        ClassNode n = new ClassNode();
        c.accept(new ClassRemapper(n, new SimpleRemapper(c.name, name(b, c))));
        if (!what.equals("hell")) {
            int left = 0;
            if (what.equals("nether")) ground(b, n);
            for (MethodNode m : n.methods) if (m.name.equals("a") && m.desc.equals("(Lcl;II)V")) left = strip(b, m);
            if (left == 0) return;
        }
        b.mine.put(n.name, n);
        b.pops.add(what + " " + n.name);
    }

    private static void ground(BetaIn b, ClassNode n) {
        boolean his = false;
        for (MethodNode m : n.methods) if (m.name.equals("b") && m.desc.equals("(II[B)V")) for (AbstractInsnNode i : m.instructions) his |= own(b, i);
        if (!his) return;
        MethodNode g = new MethodNode(Opcodes.ACC_PUBLIC, "ground$", "(II[B)V", null, null);
        g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0)); g.instructions.add(new VarInsnNode(Opcodes.ILOAD, 1)); g.instructions.add(new VarInsnNode(Opcodes.ILOAD, 2)); g.instructions.add(new VarInsnNode(Opcodes.ALOAD, 3));
        g.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, n.name, "b", "(II[B)V", false)); g.instructions.add(new InsnNode(Opcodes.RETURN));
        g.maxStack = 4; g.maxLocals = 4;
        n.methods.add(g);
        b.mine.put(n.name, n);
        b.pops.add("ground " + n.name);
    }

    private static int strip(BetaIn b, MethodNode m) {
        int left = 0;
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (!(i instanceof MethodInsnNode) || i.getOpcode() != Opcodes.INVOKEVIRTUAL) continue;
            MethodInsnNode k = (MethodInsnNode) i;
            boolean gen = k.name.equals("a") && k.desc.equals("(Lfd;Ljava/util/Random;III)Z"), set = k.owner.equals("fd") && SETS.contains(k.name + k.desc);
            if (!gen && !set) continue;
            if (his(b, i)) { left++; continue; }
            InsnList l = new InsnList();
            Type[] t = Type.getArgumentTypes(k.desc);
            for (int x = t.length - 1; x >= 0; x--) l.add(new InsnNode(t[x].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
            l.add(new InsnNode(Opcodes.POP));
            if (!k.desc.endsWith("V")) l.add(new InsnNode(Opcodes.ICONST_0));
            m.instructions.insertBefore(i, l);
            m.instructions.remove(i);
        }
        return left;
    }
    private static final Set<String> SETS = Set.of("a(IIIII)Z", "c(IIII)Z", "d(IIII)V", "e(IIII)Z", "f(IIII)Z", "b(IIIII)Z");

    private static boolean his(BetaIn b, AbstractInsnNode call) {
        int var = -1;
        for (AbstractInsnNode i = call.getPrevious(); i != null; i = i.getPrevious()) {
            if (own(b, i)) return true;
            if (i.getOpcode() == Opcodes.NEW) return false;
            if (var < 0 && i.getOpcode() == Opcodes.ALOAD && i.getNext() != null && i.getNext().getOpcode() == Opcodes.ALOAD && ((VarInsnNode) i).var > 3) var = ((VarInsnNode) i).var;
            if (var >= 0 && i.getOpcode() == Opcodes.ASTORE && ((VarInsnNode) i).var == var) return own(b, i.getPrevious());
            if (var < 0 && i instanceof MethodInsnNode && (i.getOpcode() == Opcodes.INVOKEVIRTUAL) && ((MethodInsnNode) i).desc.equals("(Lfd;Ljava/util/Random;III)Z")) return false;
        }
        return false;
    }
    private static boolean own(BetaIn b, AbstractInsnNode i) {
        String o = i instanceof FieldInsnNode ? ((FieldInsnNode) i).owner : i instanceof MethodInsnNode ? ((MethodInsnNode) i).owner : i instanceof TypeInsnNode ? ((TypeInsnNode) i).desc : null;
        if (o == null || o.startsWith("Pop_")) return false;

        if (i instanceof FieldInsnNode && BetaIn.C.containsKey(o)) {
            for (String k = o; k != null; k = BetaIn.P_SUPER.get(k)) if (BetaIn.F_ALL.contains(k + " " + ((FieldInsnNode) i).name)) return false;
            return true;
        }
        return !BetaIn.C.containsKey(o) && !o.startsWith("java/") && !o.startsWith("net/minecraft/");
    }
}
