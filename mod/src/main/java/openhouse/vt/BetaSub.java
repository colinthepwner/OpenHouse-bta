package openhouse.vt;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LineNumberNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class BetaSub {
    private BetaSub() { }

    static void go(BetaJar j) {
        BetaIn b = j.b;
        Map<String, ClassNode> subs = new HashMap<>();
        for (ClassNode c : j.cls.values()) if (kind(b, c)) { ClassNode s = of(j, c); if (s != null) subs.put(c.name, s); }
        if (subs.isEmpty()) return;
        Set<ClassNode> all = new HashSet<>(b.mine.values());
        for (ClassNode c : all) {
            ClassNode up = subs.get(c.superName);

            boolean ok = up != null && c.methods.stream().allMatch(m -> !m.name.equals("<init>") || sup(c, m) == null || has(up, sup(c, m).desc));
            if (ok) for (MethodNode m : c.methods) if (m.name.equals("<init>") && sup(c, m) != null) sup(c, m).owner = up.name;
            if (ok) { c.superName = up.name; b.up.put(c.name, up.name); }
            for (MethodNode m : c.methods) make(m, subs);
        }
        for (Map.Entry<String, ClassNode> e : subs.entrySet()) {
            b.mine.put(e.getValue().name, e.getValue());
            b.up.put(e.getValue().name, e.getKey());
        }
    }

    private static boolean kind(BetaIn b, ClassNode c) {
        String k = BetaJar.mcp(c.name);
        if (k.equals("Block") || k.equals("Item") || !b.cls(c.name).startsWith(BetaIn.GAME) || (c.access & Opcodes.ACC_ABSTRACT) != 0) return false;
        ClassNode own = BetaIn.res(b.cls(c.name));
        if (own == null || (own.access & (Opcodes.ACC_FINAL | Opcodes.ACC_ABSTRACT)) != 0) return false;
        for (String u = BetaIn.P_SUPER.get(c.name); u != null; u = BetaIn.P_SUPER.get(u)) if ("Block".equals(BetaIn.C.get(u)) || "Item".equals(BetaIn.C.get(u))) return true;
        return false;
    }
    private static boolean has(ClassNode c, String init) { return c.methods.stream().anyMatch(m -> m.name.equals("<init>") && m.desc.equals(init)); }

    private static ClassNode of(BetaJar j, ClassNode c) {
        BetaIn b = j.b;
        String own = b.cls(c.name);
        ClassNode s = new ClassNode();
        s.version = Opcodes.V1_5; s.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER; s.name = "Jar" + BetaJar.mcp(c.name); s.superName = c.name;
        boolean any = false;
        statics(j, c, s);
        for (MethodNode x : c.methods) {
            if ((x.access & (Opcodes.ACC_STATIC | Opcodes.ACC_PRIVATE | Opcodes.ACC_ABSTRACT)) != 0) continue;
            if (x.name.equals("<init>")) { any |= init(j, c, s, x, own); continue; }
            BetaJar.V v = BetaJar.at(c.name, x.name, x.desc);
            if (v == null ? j.add_m.containsKey(c.name + " " + x.name + " " + x.desc) : same(c, x, v)) continue;
            MethodNode m = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC, x.name, x.desc, null, null);
            x.accept(m);
            bare(m);

            for (AbstractInsnNode i : m.instructions) if (i.getOpcode() == Opcodes.INVOKESPECIAL && !((MethodInsnNode) i).name.equals("<init>") && ((MethodInsnNode) i).owner.equals(c.superName)) ((MethodInsnNode) i).owner = c.name;
            s.methods.add(m);
            any = true;
        }
        for (MethodNode m : s.methods) own_lists(m, c, s);
        return any && s.methods.stream().anyMatch(m -> m.name.equals("<init>")) ? s : null;
    }

    private static void statics(BetaJar j, ClassNode c, ClassNode s) {
        MethodNode x = null;
        for (MethodNode m : c.methods) if (m.name.equals("<clinit>")) x = m;
        if (x == null) return;
        List<BetaShape.Stmt> l = BetaShape.of(c, x);
        if (l == null) return;
        MethodNode m = new MethodNode(Opcodes.ASM9, Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        x.accept(m);
        AbstractInsnNode[] a = m.instructions.toArray();
        for (BetaShape.Stmt t : l) {
            AbstractInsnNode e = a[t.end - 1];
            if (e.getOpcode() == Opcodes.PUTSTATIC && ((FieldInsnNode) e).owner.equals(c.name) && j.add_f.containsKey(c.name + " " + ((FieldInsnNode) e).name)) for (int i = t.at; i < t.end; i++) if (a[i].getOpcode() >= 0) m.instructions.remove(a[i]);
        }
        bare(m);
        for (FieldNode f : c.fields) if ((f.access & Opcodes.ACC_STATIC) != 0 && !j.add_f.containsKey(c.name + " " + f.name)) s.fields.add(new FieldNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, f.name, f.desc, null, f.value));
        if (!s.fields.isEmpty()) s.methods.add(m);
    }
    private static void own_lists(MethodNode m, ClassNode c, ClassNode s) {
        for (AbstractInsnNode i : m.instructions) if (i instanceof FieldInsnNode && ((FieldInsnNode) i).owner.equals(c.name) && s.fields.stream().anyMatch(f -> f.name.equals(((FieldInsnNode) i).name))) ((FieldInsnNode) i).owner = s.name;
    }
    private static void bare(MethodNode m) {
        for (AbstractInsnNode i : m.instructions.toArray()) if (i instanceof FrameNode || i instanceof LineNumberNode) m.instructions.remove(i);
        m.localVariables = null; m.visibleAnnotations = null; m.invisibleAnnotations = null;
    }

    private static boolean init(BetaJar j, ClassNode c, ClassNode s, MethodNode x, String own) {
        BetaIn b = j.b;
        MethodNode m = new MethodNode(Opcodes.ASM9, Opcodes.ACC_PUBLIC, "<init>", x.desc, null, null);
        MethodInsnNode su = sup(c, x);
        boolean whole = su != null && BetaIn.method(own, "<init>", b.map_desc(su.desc)) != null && !(su.desc.equals(x.desc) && BetaJar.at(c.name, "<init>", x.desc) != null && same(c, x, BetaJar.at(c.name, "<init>", x.desc)));
        if (!whole && BetaIn.M_ALL.contains(c.name + " <init> " + x.desc)) {
            if (BetaIn.method(own, "<init>", b.map_desc(x.desc)) == null) return false;
            InsnList l = m.instructions;
            l.add(new VarInsnNode(Opcodes.ALOAD, 0));
            BetaJar.loads(l, 1, Type.getArgumentTypes(x.desc));
            l.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, c.name, "<init>", x.desc, false));
            MethodNode r = j.rest(c, x, "init$", BetaJar.front(c.name, x.desc), Collections.emptySet());
            boolean more = r != null;
            for (AbstractInsnNode i : r == null ? new AbstractInsnNode[0] : r.instructions.toArray())
                if (i == up_call(r) && !again(j, c, r, (MethodInsnNode) i)) { j.fail(BetaJar.mcp(c.name) + ".<init> for its own ones", "it changes what the parent gets made with"); more = false; break; }
            if (more) {
                ClassNode mi = j.mirror.get(c.name);
                own_lists(r, c, s);
                mi.methods.add(r);
                l.add(new VarInsnNode(Opcodes.ALOAD, 0));
                BetaJar.loads(l, 1, Type.getArgumentTypes(x.desc));
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, mi.name, r.name, r.desc, false));
            }
            l.add(new InsnNode(Opcodes.RETURN));
            s.methods.add(m);
            return more;
        }
        x.accept(m);
        bare(m);
        MethodInsnNode up = sup(c, m);
        if (up == null || BetaIn.method(own, "<init>", b.map_desc(up.desc)) == null) return false;
        up.owner = c.name;
        s.methods.add(m);
        return !BetaIn.M_ALL.contains(c.name + " <init> " + x.desc) || !same(c, x, BetaJar.at(c.name, "<init>", x.desc));
    }

    private static boolean again(BetaJar j, ClassNode c, MethodNode r, MethodInsnNode i) {
        ClassNode p = j.cls.get(i.owner);
        if (p == null || BetaJar.mcp(p.name).equals("Block") || BetaJar.mcp(p.name).equals("Item")) return false;
        for (MethodNode x : p.methods) if (x.name.equals("<init>") && x.desc.equals(i.desc)) {
            if (sup(p, x) == null) return false;
            MethodNode u = j.copy(p, x, "up$", BetaJar.front(p.name, x.desc));
            int fresh = 0;
            for (AbstractInsnNode k : u.instructions.toArray()) {
                if (k.getOpcode() == Opcodes.NEW) fresh++;
                if (k.getOpcode() != Opcodes.INVOKESPECIAL || !((MethodInsnNode) k).name.equals("<init>") || --fresh >= 0) continue;
                Type[] t = Type.getArgumentTypes(((MethodInsnNode) k).desc);
                for (int n = t.length - 1; n >= 0; n--) u.instructions.insertBefore(k, new InsnNode(t[n].getSize() == 2 ? Opcodes.POP2 : Opcodes.POP));
                u.instructions.set(k, new InsnNode(Opcodes.POP));
                break;
            }
            ClassNode mi = j.mirror.get(c.name);
            if (mi.methods.stream().noneMatch(q -> q.name.equals(u.name) && q.desc.equals(u.desc))) mi.methods.add(u);
            r.instructions.set(i, new MethodInsnNode(Opcodes.INVOKESTATIC, mi.name, u.name, u.desc, false));
            return true;
        }
        return false;
    }

    static MethodInsnNode sup(ClassNode c, MethodNode m) { MethodInsnNode i = up_call(m); return i == null || i.owner.equals(c.name) ? null : i; }
    private static MethodInsnNode up_call(MethodNode m) {
        int fresh = 0;
        for (AbstractInsnNode i : m.instructions) {
            if (i.getOpcode() == Opcodes.NEW) fresh++;
            if (i.getOpcode() == Opcodes.INVOKESPECIAL && ((MethodInsnNode) i).name.equals("<init>") && --fresh < 0) return (MethodInsnNode) i;
        }
        return null;
    }

    private static void make(MethodNode m, Map<String, ClassNode> subs) {
        List<TypeInsnNode> news = new ArrayList<>();
        for (AbstractInsnNode i : m.instructions) {
            if (i.getOpcode() == Opcodes.NEW) news.add((TypeInsnNode) i);
            if (i.getOpcode() != Opcodes.INVOKESPECIAL || !((MethodInsnNode) i).name.equals("<init>") || news.isEmpty()) continue;
            MethodInsnNode q = (MethodInsnNode) i;
            if (!news.get(news.size() - 1).desc.equals(q.owner)) continue;
            TypeInsnNode n = news.remove(news.size() - 1);
            ClassNode s = subs.get(q.owner);
            if (s != null && has(s, q.desc)) { n.desc = s.name; q.owner = s.name; }
        }
    }

    private static boolean same(ClassNode c, MethodNode x, BetaJar.V v) {
        List<BetaShape.Stmt> l = BetaShape.of(c, x);
        if (l == null) return true;
        Set<Integer> had = new HashSet<>(), now = new HashSet<>();
        for (int k : v.key) had.add(k);
        for (BetaShape.Stmt s : l) if (!BetaJarCode.dull(s)) now.add(BetaShape.key(s));
        Set<Integer> more = new HashSet<>(now), less = new HashSet<>(had);
        more.removeAll(had); less.removeAll(now);
        less.removeAll(BetaJarCode.DULL);
        if (more.isEmpty() && less.isEmpty()) return true;
        for (int i = 0; i < v.more.size(); i++) if (v.more.get(i).containsAll(more) && v.less.get(i).containsAll(less)) return true;
        return false;
    }
}
