package openhouse.gate;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

final class Unfinal {
    private Unfinal() { }

    static final String REGISTRY = "net/minecraft/core/data/registry/Registry";

    static Boolean newer;

    static boolean newer() {
        Boolean b = newer;
        if (b == null) {
            String v = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
            openhouse.Bta.V bv = openhouse.Bta.byName(v);
            newer = b = bv != null && bv.is8() && bv.server_sha == null;
        }
        return b;
    }

    static void apply(ClassNode c) {
        if (!newer()) return;
        if (c.name.equals(REGISTRY)) { dup_ok(c); return; }
        if (c.name.equals(ENTITY)) air_field(c);
        else if (c.name.equals(MOB)) air_getter(c);
        int n = 0;
        for (FieldNode f : c.fields) {
            if ((f.access & Opcodes.ACC_FINAL) == 0 || (f.access & Opcodes.ACC_STATIC) != 0 || (f.access & (Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED)) == 0) continue;
            f.access &= ~Opcodes.ACC_FINAL;
            n++;
        }
        if (n > 0) System.out.println("[openhouse] newer BTA: " + n + " fields of " + c.name + " writable again for 8.0.1 mods");
    }

    static final String ENTITY = "net/minecraft/core/entity/Entity", MOB = "net/minecraft/core/entity/Mob", AIR = "airMaxSupply";

    static void air_field(ClassNode c) {
        for (FieldNode f : c.fields) if (f.name.equals(AIR)) return;

        c.fields.add(new FieldNode(Opcodes.ACC_PROTECTED, AIR, "I", null, null));
        for (MethodNode m : c.methods) {
            if (!m.name.equals("<init>")) continue;

            AbstractInsnNode at = null, sup = null;
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (sup == null && i.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) i).name.equals("<init>") && ((MethodInsnNode) i).owner.equals(c.superName)) sup = i;
                if (i.getOpcode() == Opcodes.PUTFIELD && ((FieldInsnNode) i).name.equals("airSupply") && ((FieldInsnNode) i).owner.equals(ENTITY)) { at = i; break; }
            }
            if (at == null) at = sup;
            if (at == null) continue;
            InsnList set = new InsnList();
            set.add(new VarInsnNode(Opcodes.ALOAD, 0));
            set.add(new IntInsnNode(Opcodes.SIPUSH, 300));
            set.add(new FieldInsnNode(Opcodes.PUTFIELD, ENTITY, AIR, "I"));
            m.instructions.insert(at, set);
            m.maxStack = Math.max(m.maxStack, 2);
        }
        System.out.println("[openhouse] newer BTA: Entity.airMaxSupply is back for 8.0.1 mods");
    }

    static void air_getter(ClassNode c) {
        for (MethodNode m : c.methods) {
            if (!m.name.equals("getMaxAirSupply") || !m.desc.equals("()I") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) continue;

            AbstractInsnNode[] is = java.util.Arrays.stream(m.instructions.toArray()).filter(i -> i.getOpcode() >= 0).toArray(AbstractInsnNode[]::new);
            if (is.length != 2 || is[1].getOpcode() != Opcodes.IRETURN || !(is[0] instanceof IntInsnNode || (is[0].getOpcode() >= Opcodes.ICONST_M1 && is[0].getOpcode() <= Opcodes.ICONST_5))) return;
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            if (m.localVariables != null) m.localVariables.clear();
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new FieldInsnNode(Opcodes.GETFIELD, ENTITY, AIR, "I"));
            m.instructions.add(new InsnNode(Opcodes.IRETURN));
            m.maxStack = Math.max(m.maxStack, 1);
            m.maxLocals = Math.max(m.maxLocals, 1);
            return;
        }
    }

    static void dup_ok(ClassNode c) {
        int n = 0;
        for (MethodNode m : c.methods) {
            if (!m.name.equals("register") || !m.desc.equals("(Ljava/lang/String;Ljava/lang/Object;)V")) continue;
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (!(i instanceof MethodInsnNode)) continue;
                MethodInsnNode mi = (MethodInsnNode) i;
                if (!mi.name.equals("containsKey") || !mi.desc.equals("(Ljava/lang/Object;)Z")) continue;
                InsnList no = new InsnList();
                no.add(new InsnNode(Opcodes.POP2));
                no.add(new InsnNode(Opcodes.ICONST_0));
                m.instructions.insert(mi, no);
                m.instructions.remove(mi);
                n++;
            }
        }
        if (n > 0) System.out.println("[openhouse] newer BTA: a key registered twice replaces the old one again, like 8.0.1");
    }
}
