package openhouse.vt;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.Remapper;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.io.InputStream;
import java.util.Map;

public final class Passes {
    private Passes() { }

    static final String[][] INTO = {
        { "net/minecraft/client/render/entity/MobRendererPlayer", "PlayerPasses7", "prepareArmor(Lnet/minecraft/core/entity/player/Player;IF)Z=oh7$armour", "renderSpecials(Lnet/minecraft/core/entity/player/Player;F)V=oh7$extras", "setupRotations(Lnet/minecraft/core/entity/player/Player;FFF)V=oh7$turn", "renderPlayer(Lnet/minecraft/core/entity/player/Player;DDDFF)V=oh7$head",
          "drawFirstPersonHand(Lnet/minecraft/core/entity/player/Player;Z)V=oh7$hand" },
        { "net/minecraft/client/render/entity/MobRendererZombieArmored", "ZombiePasses7", "prepareArmor(Lnet/minecraft/core/entity/monster/MobZombieArmored;IF)Z=oh7$armour" },

        { "net/minecraft/client/render/terrain/ChunkRenderer", "ChunkPasses7", "updateRenderer()V=oh7$mesh" },
    };

    static final String[][] ANCHORS = {
        { "net/minecraft/client/render/terrain/ChunkRenderer", "updateRenderer", "Lnet/minecraft/core/block/Block;getRenderBlockPass()I", "TAIL" },
    };
    static String anchor(String cls, String method, String call) {
        for (String[] r : ANCHORS) if (r[0].equals(cls) && r[1].equals(method) && r[2].equals(call)) return r[3];
        return null;
    }
    static final String V8 = "openhouse/v8/";

    static String[] row(String cls) {
        for (String[] r : INTO) if (r[0].equals(cls)) return r;
        return null;
    }

    static ClassNode part(String[] r, boolean live) {
        try (InputStream in = Passes.class.getResourceAsStream("/" + V8 + r[1] + ".class")) {
            if (in == null) return null;
            String me = V8 + r[1];
            Remapper names = new Remapper() {
                @Override public String map(String n) {
                    if (n.equals(me)) return r[0];
                    if (live) return n;
                    if (n.startsWith(V8 + "bta/")) return "openhouse/bta/" + n.substring(V8.length() + 4);
                    if (n.startsWith(V8 + "shim/")) return n.substring(V8.length() + 5);
                    if (n.startsWith(V8 + "joml/")) return "org/joml/" + n.substring(V8.length() + 5);
                    if (n.startsWith(V8)) return "openhouse/v7/" + n.substring(V8.length());
                    return n;
                }
            };
            ClassNode c = new ClassNode();

            new ClassReader(in.readAllBytes()).accept(new ClassRemapper(c, names), live ? ClassReader.EXPAND_FRAMES : ClassReader.SKIP_FRAMES);
            for (MethodNode m : c.methods) if (m.instructions != null) for (AbstractInsnNode x : m.instructions.toArray()) if (x instanceof org.objectweb.asm.tree.LineNumberNode) m.instructions.remove(x);
            return c;
        } catch (Exception e) {
            return null;
        }
    }

    static void first(ClassNode t, MethodNode m) {
        MethodNode have = find(t, m.name.substring(6), m.desc.substring(0, m.desc.lastIndexOf(')') + 1) + "V");
        if (have == null || have.instructions == null || have.instructions.size() == 0 || (have.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) return;
        if (find(t, m.name, m.desc) != null) return;
        t.methods.add(m);
        InsnList il = new InsnList();
        java.util.List<Object> locals = new java.util.ArrayList<>();
        locals.add(t.name);
        il.add(new VarInsnNode(Opcodes.ALOAD, 0));
        int v = 1;
        for (org.objectweb.asm.Type a : org.objectweb.asm.Type.getArgumentTypes(m.desc)) {
            il.add(new VarInsnNode(a.getOpcode(Opcodes.ILOAD), v));
            v += a.getSize();
            switch (a.getSort()) {
                case org.objectweb.asm.Type.FLOAT: locals.add(Opcodes.FLOAT); break;
                case org.objectweb.asm.Type.DOUBLE: locals.add(Opcodes.DOUBLE); break;
                case org.objectweb.asm.Type.LONG: locals.add(Opcodes.LONG); break;
                case org.objectweb.asm.Type.OBJECT: case org.objectweb.asm.Type.ARRAY: locals.add(a.getInternalName()); break;
                default: locals.add(Opcodes.INTEGER);
            }
        }
        org.objectweb.asm.tree.LabelNode on = new org.objectweb.asm.tree.LabelNode();
        il.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, t.name, m.name, m.desc, false));
        il.add(new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IFEQ, on));
        il.add(new org.objectweb.asm.tree.InsnNode(Opcodes.RETURN));
        il.add(on);
        il.add(new org.objectweb.asm.tree.FrameNode(Opcodes.F_NEW, locals.size(), locals.toArray(), 0, new Object[0]));
        have.instructions.insert(il);
    }

    static MethodNode find(ClassNode c, String name, String desc) {
        for (MethodNode m : c.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    static boolean put(ClassNode t, ClassNode p) {
        if (t.superName == null || !t.superName.equals(p.superName) || t.version < Opcodes.V11) return false;
        for (FieldNode f : p.fields) for (FieldNode h : t.fields) if (h.name.equals(f.name)) return false;
        for (String i : p.interfaces) if (!t.interfaces.contains(i)) t.interfaces.add(i);
        t.fields.addAll(p.fields);
        boolean init = false;
        for (MethodNode m : p.methods) {
            if (m.name.startsWith("<")) continue;
            if (m.name.startsWith("first$")) { first(t, m); continue; }
            if (!m.name.startsWith("bridge$")) {
                if ((m.access & Opcodes.ACC_BRIDGE) == 0 && find(t, m.name, m.desc) == null) { t.methods.add(m); init |= m.name.equals("oh7$init"); }
                continue;
            }
            String name = m.name.substring(7);
            MethodNode have = find(t, name, m.desc);
            if (have != null && (have.access & Opcodes.ACC_BRIDGE) == 0) continue;
            if (have != null) t.methods.remove(have);
            m.name = name;
            m.access |= Opcodes.ACC_BRIDGE | Opcodes.ACC_SYNTHETIC;
            t.methods.add(m);
        }

        if (init) for (MethodNode m : t.methods) {
            if (!m.name.equals("<init>") || m.instructions == null) continue;
            boolean own = false;
            for (AbstractInsnNode x : m.instructions) own |= x instanceof MethodInsnNode y && y.getOpcode() == Opcodes.INVOKESPECIAL && y.name.equals("<init>") && y.owner.equals(t.name);
            if (own) continue;
            for (AbstractInsnNode x : m.instructions.toArray()) if (x.getOpcode() == Opcodes.RETURN) {
                InsnList il = new InsnList();
                il.add(new VarInsnNode(Opcodes.ALOAD, 0));
                il.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, t.name, "oh7$init", "()V", false));
                m.instructions.insertBefore(x, il);
            }
        }
        return true;
    }

    static void see(ClassNode c) {
        if (!Vt.BACK || c == null) return;
        String[] r = row(c.name);
        ClassNode p = r == null ? null : part(r, false);
        if (p != null) put(c, p);
    }

    public static void known(ClassNode c) {
        String[] r = c == null ? null : row(c.name);
        ClassNode p = r == null ? null : part(r, true);
        if (p != null) put(c, p);
    }
    static void see(Map<String, ClassNode> g) { for (String[] r : INTO) see(g.get(r[0])); }

    static String print(MethodNode m) {
        StringBuilder s = new StringBuilder();
        if (m.instructions != null) for (AbstractInsnNode x : m.instructions) {
            if (x.getOpcode() < 0) continue;
            s.append(x.getOpcode());
            if (x instanceof MethodInsnNode y) s.append(y.owner).append(y.name);
            if (x instanceof FieldInsnNode y) s.append(y.name);
            s.append(' ');
        }
        return s.toString();
    }
}
