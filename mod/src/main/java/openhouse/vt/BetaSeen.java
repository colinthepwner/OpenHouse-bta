package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LookupSwitchInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TableSwitchInsnNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class BetaSeen {
    private static final String E = "net/minecraft/core/entity/Entity", ON = "openhouse/mod/beta/Seen";
    private static final String DOES = "setBlock(AndMetadata)?(WithNotify)?|createExplosion|newExplosion|entityJoinedWorld|attackEntityFrom|setEntityDead|dropItem.*|mountEntity";
    private final Map<String, ClassNode> all = new HashMap<>();
    private final Set<String> bad = new HashSet<>();

    static void look(String pkg, List<ClassNode> l, Map<String, byte[]> out) {
        BetaSeen s = new BetaSeen();
        for (ClassNode c : l) s.all.put(c.name, c);
        if (l.stream().noneMatch(c -> s.draws(c.name))) return;
        s.spread(l);
        StringBuilder t = new StringBuilder();
        for (ClassNode c : l.toArray(new ClassNode[0])) if (s.draws(c.name)) s.one(c, l, t);
        if (t.length() > 0) out.put(pkg + "seen.txt", t.toString().getBytes(StandardCharsets.UTF_8));
    }
    private String top(String n) { while (all.containsKey(n)) n = all.get(n).superName; return n; }
    private boolean draws(String n) { String t = top(n); return t != null && t.matches("openhouse/mod/beta/game/(Render|Model|TileEntitySpecial).*"); }
    private boolean mob(String n) { return all.containsKey(n) && BetaIn.sub(top(n), E); }
    private String find(String o, String nd) {
        for (ClassNode c = all.get(o); c != null; c = all.get(c.superName)) for (MethodNode m : c.methods) if ((m.name + m.desc).equals(nd)) return c.name + "." + nd;
        return null;
    }

    private void spread(List<ClassNode> l) {
        Map<String, Set<String>> up = new HashMap<>();
        for (ClassNode c : l) for (MethodNode m : c.methods) for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode) {
            MethodInsnNode k = (MethodInsnNode) i;
            String me = c.name + "." + m.name + m.desc, to = find(k.owner, k.name + k.desc);
            if (to != null) up.computeIfAbsent(to, x -> new HashSet<>()).add(me);
            else if (k.owner.startsWith("openhouse/mod/beta/S") && k.name.matches(DOES)) bad.add(me);
        }
        Deque<String> q = new ArrayDeque<>(bad);
        while (!q.isEmpty()) for (String k : up.getOrDefault(q.poll(), Set.of())) if (bad.add(k)) q.add(k);
    }

    private void one(ClassNode c, List<ClassNode> l, StringBuilder t) {
        ClassNode k = null;
        for (MethodNode m : c.methods.toArray(new MethodNode[0])) {
            if ((m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0 || m.name.startsWith("<")) continue;
            Set<AbstractInsnNode> on = before(m);
            if (on.stream().noneMatch(this::does)) continue;
            String who = whose(m, on);
            if (who == null) continue;
            if (k == null) {
                k = new ClassNode();
                k.version = Opcodes.V1_5; k.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL | Opcodes.ACC_SUPER; k.name = c.name + "Tick"; k.superName = "java/lang/Object";
            }
            MethodNode n = cut(m, on);
            t.append(k.name.replace('/', '.')).append(' ').append(n.name).append(' ').append(who.replace('/', '.')).append('\n');
            k.methods.add(n);
            for (AbstractInsnNode i : on) off(m, i, k);
        }
        if (k != null) l.add(k);
    }
    private boolean does(AbstractInsnNode i) {
        if (!(i instanceof MethodInsnNode) || i.getOpcode() != Opcodes.INVOKEVIRTUAL) return false;
        MethodInsnNode k = (MethodInsnNode) i;
        String to = find(k.owner, k.name + k.desc);
        return k.desc.equals("()V") && mob(k.owner) && to != null && bad.contains(to);
    }

    private String whose(MethodNode m, Set<AbstractInsnNode> on) {
        for (Type a : Type.getArgumentTypes(m.desc)) if (a.getSort() == Type.OBJECT && mob(a.getInternalName())) return a.getInternalName();
        for (AbstractInsnNode i : m.instructions) if (on.contains(i) && i.getOpcode() == Opcodes.CHECKCAST && mob(((TypeInsnNode) i).desc)) return ((TypeInsnNode) i).desc;
        return null;
    }

    private Set<AbstractInsnNode> before(MethodNode m) {
        Set<AbstractInsnNode> on = new HashSet<>();
        Deque<AbstractInsnNode> todo = new ArrayDeque<>();
        if (m.instructions.getFirst() != null) todo.add(m.instructions.getFirst());
        while (!todo.isEmpty()) for (AbstractInsnNode i = todo.poll(); i != null && !stop(i) && on.add(i); i = i.getNext()) {
            int o = i.getOpcode();
            if (i instanceof JumpInsnNode) { todo.add(((JumpInsnNode) i).label); if (o == Opcodes.GOTO) break; }
            else if (i instanceof LookupSwitchInsnNode) { todo.addAll(((LookupSwitchInsnNode) i).labels); todo.add(((LookupSwitchInsnNode) i).dflt); break; }
            else if (i instanceof TableSwitchInsnNode) { todo.addAll(((TableSwitchInsnNode) i).labels); todo.add(((TableSwitchInsnNode) i).dflt); break; }
            else if (o >= Opcodes.IRETURN && o <= Opcodes.RETURN || o == Opcodes.ATHROW) break;
        }
        return on;
    }
    private boolean stop(AbstractInsnNode i) {
        if (i.getOpcode() == Opcodes.INVOKEDYNAMIC) return true;
        String o = i instanceof MethodInsnNode ? ((MethodInsnNode) i).owner : i instanceof FieldInsnNode ? ((FieldInsnNode) i).owner : null;
        if (o == null) return false;
        if (all.containsKey(o)) return draws(o);
        return !o.startsWith("java/") && !o.startsWith("net/minecraft/core/") && !o.matches("openhouse/mod/beta/(S[A-Z]\\w*|game/(MathHelper|Block|Item))");
    }

    private MethodNode cut(MethodNode m, Set<AbstractInsnNode> on) {
        MethodNode n = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, m.name, "(Ljava/lang/Object;" + m.desc.substring(1, m.desc.indexOf(')')) + ")V", null, null);
        Map<LabelNode, LabelNode> to = new HashMap<>();
        for (AbstractInsnNode i : m.instructions) if (i instanceof LabelNode) to.put((LabelNode) i, new LabelNode());
        for (AbstractInsnNode i : m.instructions) {
            int o = i.getOpcode();
            if (i instanceof LabelNode) { if (on.contains(i)) n.instructions.add(to.get(i)); }
            else if (o < 0) continue;
            else if (!on.contains(i)) { if (stop(i) && n.instructions.getLast().getOpcode() != Opcodes.RETURN) n.instructions.add(new InsnNode(Opcodes.RETURN)); }
            else n.instructions.add(o >= Opcodes.IRETURN && o <= Opcodes.RETURN ? new InsnNode(Opcodes.RETURN) : i.clone(to));
        }
        n.instructions.add(new InsnNode(Opcodes.RETURN));
        return n;
    }

    private void off(MethodNode m, AbstractInsnNode i, ClassNode k) {
        boolean put = i.getOpcode() == Opcodes.PUTFIELD && mob(((FieldInsnNode) i).owner);
        if (!put && !does(i)) return;
        String o = put ? ((FieldInsnNode) i).owner : ((MethodInsnNode) i).owner, v = put ? ((FieldInsnNode) i).desc : "", n = (put ? "put_" + ((FieldInsnNode) i).name : "do_" + ((MethodInsnNode) i).name), d = "(L" + o + ";" + v + ")V";
        if (k.methods.stream().noneMatch(x -> x.name.equals(n) && x.desc.equals(d))) {
            MethodNode h = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, n, d, null, null);
            LabelNode no = new LabelNode();
            h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            h.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, ON, "far", "(L" + E + ";)Z", false));
            h.instructions.add(new JumpInsnNode(Opcodes.IFNE, no));
            h.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
            if (put) h.instructions.add(new VarInsnNode(Type.getType(v).getOpcode(Opcodes.ILOAD), 1));
            h.instructions.add(i.clone(new HashMap<>()));
            h.instructions.add(no);
            h.instructions.add(new InsnNode(Opcodes.RETURN));
            k.methods.add(h);
        }
        m.instructions.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, k.name, n, d, false));
    }
}
