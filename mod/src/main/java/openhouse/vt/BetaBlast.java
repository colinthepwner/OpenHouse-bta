package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

final class BetaBlast {
    private BetaBlast() { }
    private static final String W = "Lnet/minecraft/core/world/World;", E = "net/minecraft/core/entity/Entity", B = "openhouse/mod/beta/game/Block", X = "net/minecraft/core/world/Explosion", TO = BetaIn.RT + "Blast";

    static void look(List<ClassNode> l) {
        for (ClassNode c : l) for (MethodNode m : c.methods) {
            boolean bang = false;
            for (AbstractInsnNode i : m.instructions) bang |= i instanceof MethodInsnNode && ((MethodInsnNode) i).name.equals("onBlockDestroyedByExplosion") && !m.name.equals("onBlockDestroyedByExplosion");
            if (bang) for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof MethodInsnNode) call(l, c, m, (MethodInsnNode) i);
        }
    }
    private static void call(List<ClassNode> l, ClassNode c, MethodNode m, MethodInsnNode k) {
        boolean set = k.name.equals("setBlockWithNotify") && k.desc.equals("(" + W + "IIII)Z") || k.name.equals("setBlockAndMetadataWithNotify") && k.desc.equals("(" + W + "IIIII)Z");
        boolean gone = k.name.equals("onBlockDestroyedByExplosion") && k.desc.equals("(" + W + "III)V"), drop = k.name.equals("dropBlockAsItemWithChance") && k.desc.equals("(" + W + "IIIIF)V");
        if (!set && !gone && !drop) return;
        m.instructions.insertBefore(k, who(l, c, m));
        String d = k.desc.substring(1, k.desc.indexOf(')')) + "L" + E + ";" + k.desc.substring(k.desc.indexOf(')'));
        m.instructions.set(k, new MethodInsnNode(Opcodes.INVOKESTATIC, TO, k.name, "(" + (set ? "" : "L" + B + ";") + d, false));
    }

    private static InsnList who(List<ClassNode> l, ClassNode c, MethodNode m) {
        InsnList r = new InsnList();
        boolean st = (m.access & Opcodes.ACC_STATIC) != 0;
        int at = st ? 0 : 1;
        for (Type t : Type.getArgumentTypes(m.desc)) {
            if (t.getSort() == Type.OBJECT && is(l, t.getInternalName(), E)) { r.add(new VarInsnNode(Opcodes.ALOAD, at)); return r; }
            at += t.getSize();
        }
        if (!st) {
            r.add(new VarInsnNode(Opcodes.ALOAD, 0));
            if (is(l, c.name, E)) return r;
            if (is(l, c.name, X)) { r.add(new FieldInsnNode(Opcodes.GETFIELD, X, "exploder", "L" + E + ";")); return r; }
            for (FieldNode f : c.fields) if ((f.access & Opcodes.ACC_STATIC) == 0 && f.desc.startsWith("L") && is(l, f.desc.substring(1, f.desc.length() - 1), E)) { r.add(new FieldInsnNode(Opcodes.GETFIELD, c.name, f.name, f.desc)); return r; }
            r.clear();
        }
        r.add(new InsnNode(Opcodes.ACONST_NULL));
        return r;
    }
    private static boolean is(List<ClassNode> l, String n, String of) {
        for (boolean up = true; up; ) { up = false; for (ClassNode c : l) if (c.name.equals(n)) { n = c.superName; up = true; break; } }
        return BetaIn.sub(n, of);
    }
}
