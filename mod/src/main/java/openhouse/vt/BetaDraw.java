package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class BetaDraw {
    private BetaDraw() { }
    static final String VIEW = "Lnet/minecraft/core/world/WorldSource;", TILE = "openhouse/mod/beta/game/TileEntity";

    static void mark(List<ClassNode> l) {
        Map<String, ClassNode> all = new HashMap<>();
        Map<String, List<MethodNode>> by = new HashMap<>();
        Deque<MethodNode> todo = new ArrayDeque<>();
        for (ClassNode c : l) {
            all.put(c.name, c);
            for (MethodNode m : c.methods) {
                by.computeIfAbsent(m.name + m.desc, k -> new ArrayList<>()).add(m);
                if (m.desc.contains(VIEW) || m.name.equals("renderTileEntityAt") || m.name.equals("randomDisplayTick")) todo.add(m);
            }
        }
        Set<MethodNode> seen = new HashSet<>(todo);
        while (!todo.isEmpty()) for (AbstractInsnNode i : todo.poll().instructions) {
            if (i instanceof MethodInsnNode) {
                MethodInsnNode c = (MethodInsnNode) i;
                if (all.containsKey(c.owner) && !c.name.equals("<init>")) for (MethodNode m : by.getOrDefault(c.name + c.desc, List.of())) if (seen.add(m)) todo.add(m);
            } else if (i.getOpcode() == Opcodes.GETFIELD) field(all, (FieldInsnNode) i);
        }
    }

    static void field(Map<String, ClassNode> all, FieldInsnNode i) {
        if (!"ZBSCIJ".contains(i.desc) && !i.desc.equals("Ljava/lang/String;")) return;
        for (ClassNode c = all.get(i.owner); c != null; c = all.get(c.superName)) for (FieldNode f : c.fields) {
            if (!f.name.equals(i.name) || !f.desc.equals(i.desc)) continue;
            if ((f.access & (Opcodes.ACC_STATIC | Opcodes.ACC_FINAL)) != 0 || f.visibleAnnotations != null || !tile(all, c)) return;
            f.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lopenhouse/mod/beta/mp/Drawn;")));
            return;
        }
    }
    static boolean tile(Map<String, ClassNode> all, ClassNode c) {
        String k = c.name;
        for (ClassNode n = c; n != null; n = all.get(k)) k = n.superName;
        return k.startsWith(TILE);
    }
}
