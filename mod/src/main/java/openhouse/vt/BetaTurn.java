package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Pattern;

final class BetaTurn {
    private static final String ML = BetaIn.ML, RT = BetaIn.RT;
    private static final Set<String> HOOKS = Set.of("OnTickInGame", "OnTickInGUI", "KeyboardEvent");
    private static final Set<String> MODS = Set.of(ML + "BaseMod", ML + "BaseModMp"), BASES = Set.of(ML + "PlayerBase", ML + "PlayerBaseSAPI");
    private final Map<String, ClassNode> all = new HashMap<>();
    private final Map<String, Set<String>> kids = new HashMap<>();

    private BetaTurn(List<ClassNode> l) {
        for (ClassNode c : l) all.put(c.name, c);
        for (ClassNode c : l) for (String k = c.superName; k != null; k = all.containsKey(k) ? all.get(k).superName : null) kids.computeIfAbsent(k, x -> new HashSet<>()).add(c.name);
    }
    static void look(String pkg, List<ClassNode> l, Map<String, byte[]> out) {
        BetaTurn t = new BetaTurn(l);
        for (ClassNode c : l) for (MethodNode m : c.methods) t.drawn(m);
        String s = t.fields();
        if (!s.isEmpty()) out.put(pkg + "turns.txt", s.getBytes(StandardCharsets.UTF_8));
    }

    String top(String n) { while (all.containsKey(n) && all.get(n).superName != null) n = all.get(n).superName; return n; }

    static final class At { final String c; final MethodNode m; At(String c, MethodNode m) { this.c = c; this.m = m; } }
    At find(String c, String n, String d) {
        for (; all.containsKey(c); c = all.get(c).superName) for (MethodNode m : all.get(c).methods) if (m.name.equals(n) && m.desc.equals(d)) return new At(c, m);
        return null;
    }

    Map<MethodNode, String> from(List<At> roots) {
        Map<MethodNode, String> seen = new HashMap<>();
        Deque<At> todo = new ArrayDeque<>(roots);
        while (!todo.isEmpty()) {
            At a = todo.poll();
            if (seen.putIfAbsent(a.m, a.c) != null) continue;
            for (AbstractInsnNode i : a.m.instructions) {
                if (!(i instanceof MethodInsnNode)) continue;
                MethodInsnNode k = (MethodInsnNode) i;
                if (!all.containsKey(k.owner)) continue;
                At to = find(k.owner, k.name, k.desc);
                if (to != null) todo.add(to);
                if (k.getOpcode() == Opcodes.INVOKEVIRTUAL) for (String s : kids.getOrDefault(k.owner, Set.of())) for (MethodNode m : all.get(s).methods) if (m.name.equals(k.name) && m.desc.equals(k.desc)) todo.add(new At(s, m));
            }
        }
        return seen;
    }

    String fields() {
        List<At> tick = new java.util.ArrayList<>(), rest = new java.util.ArrayList<>();
        for (ClassNode c : all.values()) {
            boolean mod = MODS.contains(top(c.name)), base = BASES.contains(top(c.name));
            if (mod || base) for (MethodNode m : c.methods) if (base || HOOKS.contains(m.name)) (m.name.equals("OnTickInGame") ? tick : rest).add(new At(c.name, m));
        }
        Set<String> r = new TreeSet<>();
        Map<MethodNode, String> t = from(tick);
        boolean mp = false;
        for (MethodNode m : t.keySet()) for (AbstractInsnNode i : m.instructions) mp |= i instanceof MethodInsnNode && asks((MethodInsnNode) i);
        Map<MethodNode, String> w = new HashMap<>(t);
        w.putAll(from(rest));
        for (Map.Entry<MethodNode, String> e : w.entrySet()) for (AbstractInsnNode i : e.getKey().instructions) {
            if (i.getOpcode() != Opcodes.PUTSTATIC && i.getOpcode() != Opcodes.PUTFIELD) continue;
            FieldInsnNode f = (FieldInsnNode) i;
            String o = f.owner;
            FieldNode d = null;
            for (; all.containsKey(o) && d == null; o = d == null ? all.get(o).superName : o) for (FieldNode x : all.get(o).fields) if (x.name.equals(f.name) && x.desc.equals(f.desc)) d = x;
            if (d == null || (d.access & Opcodes.ACC_FINAL) != 0 || !plain(Type.getType(d.desc))) continue;
            if (i.getOpcode() == Opcodes.PUTFIELD && !MODS.contains(top(o))) continue;

            r.add(o.replace('/', '.') + " " + d.name + (mp && t.containsKey(e.getKey()) && Type.getType(d.desc).getSort() < Type.ARRAY ? " told" : ""));
        }
        for (String s : List.copyOf(r)) if (r.contains(s + " told")) r.remove(s);

        if (mp) for (MethodNode m : t.keySet()) for (AbstractInsnNode i : m.instructions) {
            if (i.getOpcode() != Opcodes.GETSTATIC || !all.containsKey(((FieldInsnNode) i).owner)) continue;
            FieldInsnNode f = (FieldInsnNode) i;
            String s = f.owner.replace('/', '.') + " " + f.name;
            if (mob(Type.getType(f.desc)) && !r.contains(s) && !r.contains(s + " told")) r.add(s + " seen");
        }
        return (mp ? "mp\n" : "") + String.join("\n", r);
    }
    static boolean asks(MethodInsnNode i) { return i.name.equals("get_multiplayerWorld") && i.owner.equals(RT + "SWorld") || i.name.equals("method_2138") && i.owner.equals(RT + "game/Minecraft"); }

    boolean mob(Type t) {
        String n = t.getSort() == Type.OBJECT ? t.getInternalName() : null;
        if (!all.containsKey(n)) return false;
        for (ClassNode c : all.values()) if ((c.name.equals(n) || c.interfaces.contains(n)) && BetaIn.sub(top(c.name), "net/minecraft/core/entity/Entity")) return true;
        return false;
    }

    boolean plain(Type t) {
        if (t.getSort() < Type.ARRAY) return true;
        if (t.getSort() != Type.OBJECT) return false;
        String n = t.getInternalName();
        if (n.equals("java/lang/String") || BetaIn.BOX.containsValue(n)) return true;
        if (all.containsKey(n)) n = top(n);
        for (String k : new String[]{ "net/minecraft/core/world/World", "net/minecraft/core/entity/Entity", "net/minecraft/core/item/ItemStack", RT + "game/GuiScreen" }) if (BetaIn.sub(n, k)) return true;
        return false;
    }

    static final Set<String> PENS = Set.of(RT + "GL", RT + "client/GLU", RT + "game/Tessellator", RT + "game/FontRenderer", RT + "game/Gui", RT + "game/GuiIngame", RT + "game/ScaledResolution", RT + "game/RenderEngine", RT + "game/RenderItem", RT + "game/RenderHelper");
    static final Pattern LOOKS = Pattern.compile("(get|is|has|can|should|func|floor|sin|cos|sqrt|draw|render).*");
    private final Map<MethodNode, Integer> kinds = new HashMap<>();

    int kind(MethodInsnNode i) {
        if (PENS.contains(i.owner)) return 1;
        At a = all.containsKey(i.owner) ? find(i.owner, i.name, i.desc) : null;
        if (a == null) {
            if (all.containsKey(i.owner) && BetaIn.sub(top(i.owner), RT + "game/Gui") && i.name.startsWith("draw")) return 1;
            return i.owner.startsWith("java/") || i.owner.equals(RT + "game/MathHelper") || LOOKS.matcher(i.name).matches() || i.name.equals("<init>") ? 0 : -1;
        }
        Integer k = kinds.get(a.m);
        if (k != null) return k;
        kinds.put(a.m, 0);
        int r = 0;
        for (AbstractInsnNode x : a.m.instructions) if (x instanceof MethodInsnNode) {
            int n = kind((MethodInsnNode) x);
            if (n < 0) { r = -1; break; }
            r = Math.max(r, n);
        }
        kinds.put(a.m, r);
        return r;
    }
    void drawn(MethodNode m) {
        for (AbstractInsnNode i : m.instructions.toArray()) {
            if (!(i instanceof MethodInsnNode) || !asks((MethodInsnNode) i) || i.getNext() == null || i.getNext().getOpcode() != Opcodes.IFNE) continue;
            AbstractInsnNode end = ((JumpInsnNode) i.getNext()).label, k = i.getNext().getNext();
            boolean pen = false;
            for (; k != null && k != end; k = k.getNext()) {
                if (k.getOpcode() == Opcodes.PUTSTATIC || k.getOpcode() == Opcodes.PUTFIELD) break;
                if (!(k instanceof MethodInsnNode)) continue;
                int n = kind((MethodInsnNode) k);
                if (n < 0) break;
                pen |= n > 0;
            }
            if (k != end || !pen) continue;
            m.instructions.insertBefore(i, new InsnNode(Opcodes.POP));
            m.instructions.set(i, new InsnNode(Opcodes.ICONST_0));
        }
    }
}
