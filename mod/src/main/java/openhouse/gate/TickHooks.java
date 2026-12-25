package openhouse.gate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

final class TickHooks {
    private TickHooks() { }
    static final String CI = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo", MERGED = "Lorg/spongepowered/asm/mixin/transformer/meta/MixinMerged;";
    static final Set<String> RUNS = Set.of("tick()V", "updateEntities()V");
    static int moved;

    static String pkg(String mix) { int d = mix.lastIndexOf('.'); return d < 0 ? mix : mix.substring(0, d); }

    static boolean cancels(MethodInsnNode call) {
        int seen = 0;
        for (AbstractInsnNode in = call.getNext(); in != null && seen < 4; in = in.getNext()) {
            if (in.getOpcode() < 0) continue;
            seen++;
            if (in instanceof MethodInsnNode mi && mi.owner.equals(CI) && mi.name.equals("isCancelled")) return true;
        }
        return false;
    }

    static void apply(ClassNode n) {
        Map<String, String> theirs = new HashMap<>();
        for (MethodNode m : n.methods) {
            if (m.visibleAnnotations == null || !m.desc.equals("(L" + CI + ";)V") || (m.access & Opcodes.ACC_STATIC) != 0) continue;
            for (AnnotationNode a : m.visibleAnnotations) {
                if (!a.desc.equals(MERGED) || a.values == null) continue;
                for (int i = 0; i + 1 < a.values.size(); i += 2)
                    if ("mixin".equals(a.values.get(i)) && !String.valueOf(a.values.get(i + 1)).startsWith("openhouse.")) theirs.put(m.name, String.valueOf(a.values.get(i + 1)));
            }
        }
        if (theirs.isEmpty()) return;
        for (MethodNode m : n.methods) {
            if (!RUNS.contains(m.name + m.desc)) continue;
            Map<String, Integer> per = new HashMap<>();
            List<MethodInsnNode> calls = new ArrayList<>();
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext())
                if (in instanceof MethodInsnNode mi && mi.owner.equals(n.name) && mi.desc.equals("(L" + CI + ";)V") && theirs.containsKey(mi.name)) {
                    per.merge(pkg(theirs.get(mi.name)), 1, Integer::sum);
                    calls.add(mi);
                }
            for (MethodInsnNode mi : calls) {
                if (per.get(pkg(theirs.get(mi.name))) != 1 || cancels(mi)) continue;
                m.instructions.insertBefore(mi, new LdcInsnNode(Type.getObjectType(n.name)));
                m.instructions.insertBefore(mi, new LdcInsnNode(mi.name));
                m.instructions.set(mi, new MethodInsnNode(Opcodes.INVOKESTATIC, "openhouse/mod/WorldThread", "hook", "(Ljava/lang/Object;L" + CI + ";Ljava/lang/Class;Ljava/lang/String;)V", false));
                m.maxStack += 2;
                moved++;
            }
        }
    }
}
