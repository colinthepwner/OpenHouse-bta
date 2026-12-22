package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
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

import java.util.ArrayList;

final class Hl5 {
    private Hl5() { }
    static final String P = "turniplabs/halplibe/helper/", BB = P + "BlockBuilder", R = P + "recipeBuilders/RecipeBuilder", SH = "openhouse/v7/Hl5", MX = "turniplabs/halplibe/mixin/models/",
            BLK = "Lnet/minecraft/core/block/Block;", CL = "Ljava/lang/Class;", NS = "Lnet/minecraft/core/util/collection/NamespaceID;", STR = "Ljava/lang/String;";

    static byte[] old(byte[] b, Vt v) {
        if (!v.g7.containsKey("net/minecraft/core/block/BlockLogic")) return b;
        ClassReader r = new ClassReader(b);
        ClassNode c = new ClassNode();
        r.accept(c, 0);
        switch (c.name) {
            case BB -> builder(c);
            case P + "EntityHelper" -> {
                give(c, "createEntity", "(" + CL + NS + STR + ")V");
                give(c, "createEntity", "(" + CL + NS + STR + STR + "I)V");
                give(c, "createTileEntity", "(" + CL + NS + ")V");
                give(c, "createTileEntity", "(" + CL + NS + STR + ")V");
            }
            case P + "ModelHelper" -> {
                give(c, "setEntityModel", "(" + CL + "Ljava/util/function/Supplier;)V");
                give(c, "setTileEntityModel", "(" + CL + "Ljava/util/function/Supplier;)V");
            }
            case P + "TextureHelper" -> {
                give(c, "initializeAllFiles", "(" + STR + "Lnet/minecraft/client/render/texture/stitcher/AtlasStitcher;I)V");
                give(c, "initializeAllFiles", "(" + STR + "Lnet/minecraft/client/render/texture/stitcher/AtlasStitcher;)V");
            }
            case R + "BlastFurnace" -> blast(c);
            case MX + "BlockModelDispatcherMixin" -> shared(c, "blockModelDispatcher");
            case MX + "ItemModelDispatcherMixin" -> shared(c, "itemModelDispatcher");
            case MX + "BlockColorDispatcherMixin" -> shared(c, "blockColorDispatcher");
            case MX + "EntityRendererDispatcherMixin" -> shared(c, "entityRendererDispatcher");
            case MX + "TileEntityRendererDispatcherMixin" -> shared(c, "tileEntityRenderDispatcher");
            default -> { return b; }
        }
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        c.accept(w);
        return w.toByteArray();
    }

    static boolean has(ClassNode c, String n, String d) { for (MethodNode m : c.methods) if (m.name.equals(n) && m.desc.equals(d)) return true; return false; }

    static void give(ClassNode c, String n, String d) {
        if (has(c, n, d)) return;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, n, d, null, null);
        int at = 0;
        for (Type t : Type.getArgumentTypes(d)) { m.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += t.getSize(); }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SH, n, d, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
    }

    static void builder(ClassNode c) {
        flag(c, "setImmovable", "oh$immovable");
        flag(c, "setVisualUpdateOnMetadata", "oh$quiet");
        if (!has(c, "setTickOnLoad", "()L" + BB + ";")) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "setTickOnLoad", "()L" + BB + ";", null, null);
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            m.instructions.add(new InsnNode(Opcodes.ICONST_1));
            m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, BB, "setTicking", "(Z)L" + BB + ";", false));
            m.instructions.add(new InsnNode(Opcodes.ARETURN));
            c.methods.add(m);
        }
        for (MethodNode m : c.methods) {
            if (!m.name.equals("build") || !m.desc.endsWith(")" + BLK)) continue;
            boolean real = false;
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode x && x.name.equals("register") && x.owner.endsWith("/Blocks")) real = true;
            if (!real) continue;
            for (AbstractInsnNode i : m.instructions.toArray()) {
                if (i.getOpcode() != Opcodes.ARETURN) continue;
                InsnList l = new InsnList();
                for (String f : new String[] { "oh$immovable", "oh$quiet" }) {
                    l.add(new VarInsnNode(Opcodes.ALOAD, 0));
                    l.add(new FieldInsnNode(Opcodes.GETFIELD, BB, f, "Z"));
                }
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, SH, "built", "(" + BLK + "ZZ)" + BLK, false));
                m.instructions.insertBefore(i, l);
            }
        }
    }
    static void flag(ClassNode c, String n, String f) {
        c.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, f, "Z", null, null));
        String d = "()L" + BB + ";";
        if (has(c, n, d)) return;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, n, d, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, BB, "clone", d, false));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        m.instructions.add(new InsnNode(Opcodes.ICONST_1));
        m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, BB, f, "Z"));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        c.methods.add(m);
    }

    static void shared(ClassNode c, String f) {
        String d = null;
        for (FieldNode x : c.fields) if (x.name.equals("thisAs")) d = x.desc;
        if (d == null) return;
        for (MethodNode m : c.methods) {
            if (!m.name.startsWith("addQueuedModels") || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            InsnList l = new InsnList();
            l.add(new VarInsnNode(Opcodes.ALOAD, 0));
            l.add(new FieldInsnNode(Opcodes.GETFIELD, c.name, "thisAs", d));
            l.add(new FieldInsnNode(Opcodes.PUTSTATIC, P + "ModelHelper", f, d));
            m.instructions.insert(l);
        }
    }

    static void blast(ClassNode c) {
        String base = R + "Base", fur = R + "Furnace";
        if (!base.equals(c.superName)) return;
        c.superName = fur;
        for (MethodNode m : c.methods) if (m.name.equals("<init>"))
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode x && x.owner.equals(base) && x.name.equals("<init>")) x.owner = fur;
        for (MethodNode m : new ArrayList<>(c.methods)) {
            String end = ")L" + c.name + ";";
            if (!m.name.equals("setInput") || !m.desc.endsWith(end)) continue;
            String d = m.desc.replace(end, ")L" + fur + ";");
            if (has(c, "setInput", d)) continue;
            MethodNode o = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNTHETIC, "setInput", d, null, null);
            int at = 1;
            o.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            for (Type t : Type.getArgumentTypes(d)) { o.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), at)); at += t.getSize(); }
            o.instructions.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, c.name, "setInput", m.desc, false));
            o.instructions.add(new InsnNode(Opcodes.ARETURN));
            c.methods.add(o);
        }
    }
}
