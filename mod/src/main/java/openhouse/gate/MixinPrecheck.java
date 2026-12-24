package openhouse.gate;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

final class MixinPrecheck {
    private MixinPrecheck() { }

    static boolean done;
    static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;", PSEUDO = "Lorg/spongepowered/asm/mixin/Pseudo;",
            SHADOW = "Lorg/spongepowered/asm/mixin/Shadow;", ACCESSOR = "Lorg/spongepowered/asm/mixin/gen/Accessor;",
            INVOKER = "Lorg/spongepowered/asm/mixin/gen/Invoker;";

    static final class Mx { String cfg, name; List<String> lst; ClassNode cn; List<String> tgts = new ArrayList<>(); List<String[]> need = new ArrayList<>(); List<String> need_desc = new ArrayList<>(); }

    static void run() {
        if (done) return;
        done = true;
        if ("173".equals(Gate.copy())) return;
        try { go(); } catch (Throwable t) { System.out.println("[openhouse] mixin precheck skipped: " + t); }
    }

    static void go() throws Exception {
        ClassLoader cl = MixinPrecheck.class.getClassLoader();
        List<Mx> all = new ArrayList<>();
        Set<String> added = new HashSet<>();

        List<org.spongepowered.asm.mixin.extensibility.IMixinConfig> cfgs = new ArrayList<>();
        try {
            Object tr = org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            Object proc = tr == null ? null : field(tr, "processor");
            Object pend = proc == null ? null : field(proc, "pendingConfigs");
            if (pend instanceof List) for (Object o : (List<?>) pend) if (o instanceof org.spongepowered.asm.mixin.extensibility.IMixinConfig) cfgs.add((org.spongepowered.asm.mixin.extensibility.IMixinConfig) o);
        } catch (Throwable ignored) { }
        for (org.spongepowered.asm.mixin.transformer.Config conf : org.spongepowered.asm.mixin.Mixins.getConfigs()) if (!cfgs.contains(conf.getConfig())) cfgs.add(conf.getConfig());
        boolean newer = Unfinal.newer();

        String side_off = net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.CLIENT ? "mixinClassesServer" : "mixinClassesClient";
        for (org.spongepowered.asm.mixin.extensibility.IMixinConfig mc : cfgs) {
            String cfg = mc.getName();
            if (cfg == null || cfg.startsWith("openhouse")) continue;
            if (newer) soft_require(mc, cfg);
            String pkg = (String) field(mc, "mixinPackage");
            if (pkg == null || pkg.isEmpty()) continue;
            FarPlugin.look(mc, pkg);
            if (!pkg.endsWith(".")) pkg += ".";
            Object cp = field(mc, "mixinPriority");
            int cfg_prio = cp instanceof Integer && (Integer) cp >= 0 ? (Integer) cp : 1000;
            for (String lf : new String[] { "mixinClasses", "mixinClassesClient", "mixinClassesServer" }) {
                @SuppressWarnings("unchecked") List<String> lst = (List<String>) field(mc, lf);
                if (lst == null) continue;
                for (String n : lst) {
                    byte[] b = bytes(cl, (pkg + n).replace('.', '/'));
                    if (b == null) continue;
                    ClassNode cn = new ClassNode();
                    new ClassReader(b).accept(cn, ClassReader.SKIP_CODE);
                    Mx m = new Mx(); m.cfg = cfg; m.name = n; m.lst = lst; m.cn = cn;
                    if (has(cn.invisibleAnnotations, PSEUDO) || has(cn.visibleAnnotations, PSEUDO)) continue;
                    int prio = cfg_prio;
                    for (AnnotationNode a : anns(cn.invisibleAnnotations, cn.visibleAnnotations)) {
                        if (!MIXIN.equals(a.desc) || a.values == null) continue;
                        if (val(a, "priority") instanceof Integer) prio = (Integer) val(a, "priority");
                        for (int i = 0; i + 1 < a.values.size(); i += 2) {
                            Object v = a.values.get(i + 1);
                            if (v instanceof List) for (Object o : (List<?>) v) {
                                if (o instanceof Type) m.tgts.add(((Type) o).getInternalName());
                                else if (o instanceof String) m.tgts.add(((String) o).replace('.', '/'));
                            }
                        }
                    }
                    for (MethodNode mn : cn.methods) {
                        List<AnnotationNode> as = anns(mn.invisibleAnnotations, mn.visibleAnnotations);
                        if (!lf.equals(side_off)) note_over(cl, m, mn, as, prio);
                        String[] nd = need(mn.name, as, true);
                        if (nd != null) { m.need.add(nd); m.need_desc.add(has(as, SHADOW) ? mn.desc : null); }
                        else if (!mn.name.startsWith("<")) { added.add(mn.name + mn.desc); added.add(mn.name); }
                    }
                    for (FieldNode fn : cn.fields) {
                        List<AnnotationNode> as = anns(fn.invisibleAnnotations, fn.visibleAnnotations);
                        String[] nd = need(fn.name, as, false);
                        if (nd != null) { m.need.add(nd); m.need_desc.add(has(as, SHADOW) ? fn.desc : null); }
                        else { added.add(fn.name + fn.desc); added.add(fn.name); }
                    }
                    if (!m.tgts.isEmpty() && !m.need.isEmpty()) all.add(m);
                }
            }
        }
        int out = 0;
        for (Mx m : all) {
            String miss = null;
            outer:
            for (String t : m.tgts) {
                if (game(cl, t) == null) continue outer;
                for (int k = 0; k < m.need.size(); k++) {
                    String[] nd = m.need.get(k);
                    String desc = m.need_desc.get(k);
                    boolean ok = false;
                    for (String alt : nd) if (added.contains(desc == null ? alt : alt + desc) || member(cl, t, alt, desc, 0)) { ok = true; break; }
                    if (!ok) { miss = nd[0] + " on " + t.substring(t.lastIndexOf('/') + 1); break outer; }
                }
            }
            if (miss == null) continue;
            if (!m.lst.remove(m.name)) continue;
            out++;
            String what = m.cfg + " " + m.cn.name.replace('/', '.');
            if (MixinErrors.SKIPPED.add(what))
                System.out.println("[openhouse] " + m.cn.name.replace('/', '.') + " (" + m.cfg + ") doesn't fit this BTA - left out before it could break the game: no " + miss);
        }
        System.out.println("[openhouse] mixin precheck: " + all.size() + " mixins of " + cfgs.size() + " configs looked at, " + out + " left out");
    }

    static final String OVERWRITE = "Lorg/spongepowered/asm/mixin/Overwrite;";

    static final Map<String, Object[]> OVER = new HashMap<>();

    static void note_over(ClassLoader cl, Mx m, MethodNode mn, List<AnnotationNode> as, int prio) {
        if (mn.name.startsWith("<") || (mn.access & org.objectweb.asm.Opcodes.ACC_ABSTRACT) != 0) return;
        boolean ow = has(as, OVERWRITE);

        if (!ow) for (AnnotationNode a : as) if (a.desc.startsWith("Lorg/spongepowered/") || a.desc.startsWith("Lcom/llamalad7/")) return;
        for (String t : m.tgts) {
            if (!ow) {
                ClassNode g = game(cl, t);
                boolean there = false;
                if (g != null) for (MethodNode gm : g.methods) if (gm.name.equals(mn.name) && gm.desc.equals(mn.desc)) { there = true; break; }
                if (!there) continue;
            }
            String k = t + "." + mn.name + mn.desc;
            Object[] o = OVER.get(k);
            if (o == null || (Integer) o[1] < prio) OVER.put(k, new Object[] { m.cn.name.replace('/', '.') + " (" + m.cfg + ")", prio });
        }
    }

    static String blocked(String target, String mixin) {
        if (OVER.isEmpty()) return null;
        try {
            String pre = target.replace('.', '/') + ".";
            boolean any = false;
            for (String k : OVER.keySet()) if (k.startsWith(pre)) { any = true; break; }
            if (!any) return null;
            byte[] b = bytes(MixinPrecheck.class.getClassLoader(), mixin.replace('.', '/'));
            if (b == null) return null;
            ClassNode cn = new ClassNode();
            new ClassReader(b).accept(cn, ClassReader.SKIP_CODE);
            int prio = 1000;
            for (AnnotationNode a : anns(cn.invisibleAnnotations, cn.visibleAnnotations)) if (MIXIN.equals(a.desc) && val(a, "priority") instanceof Integer) prio = (Integer) val(a, "priority");
            for (MethodNode mn : cn.methods) for (AnnotationNode a : anns(mn.invisibleAnnotations, mn.visibleAnnotations)) {
                if (!(a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/")) || anywhere(a)) continue;
                Object ms = val(a, "method");
                if (!(ms instanceof List)) continue;
                for (Object o : (List<?>) ms) {
                    String who = over(pre, String.valueOf(o), prio);
                    if (who != null) return who;
                }
            }
        } catch (Throwable t) { System.out.println("[openhouse] couldn't check " + mixin + " for replaced methods: " + t); }
        return null;
    }

    static boolean anywhere(AnnotationNode a) {
        if (a.desc.endsWith("/WrapMethod;")) return true;
        Object at = val(a, "at");
        List<?> ats = at instanceof List ? (List<?>) at : at == null ? null : java.util.Collections.singletonList(at);
        if (ats == null || ats.isEmpty()) return false;
        for (Object o : ats) {
            if (!(o instanceof AnnotationNode)) return false;
            String v = String.valueOf(val((AnnotationNode) o, "value")).toUpperCase(java.util.Locale.ROOT);
            if (!v.equals("HEAD") && !v.equals("RETURN") && !v.equals("TAIL")) return false;
        }
        return true;
    }

    static String over(String pre, String ref, int prio) {
        if (ref.startsWith("L") && ref.indexOf(';') > 0 && (ref.indexOf('(') < 0 || ref.indexOf(';') < ref.indexOf('('))) ref = ref.substring(ref.indexOf(';') + 1);
        int p = ref.indexOf('(');
        String name = p < 0 ? ref : ref.substring(0, p), desc = p < 0 ? null : ref.substring(p);
        if (name.endsWith("*") || name.endsWith("+") || name.indexOf('{') >= 0) return null;
        for (Map.Entry<String, Object[]> e : OVER.entrySet()) {
            String k = e.getKey();
            if (!k.startsWith(pre) || (Integer) e.getValue()[1] < prio) continue;
            int q = k.indexOf('(', pre.length());
            String kn = k.substring(pre.length(), q), kd = k.substring(q);
            if (!kn.equals(name) || desc != null && !desc.equals(kd)) continue;
            return e.getValue()[0] + " has its own " + kn;
        }
        return null;
    }
    static Object val(AnnotationNode a, String key) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    static String[] need(String name, List<AnnotationNode> as, boolean method) {
        for (AnnotationNode a : as) {
            if (SHADOW.equals(a.desc)) {
                String prefix = "shadow$";
                List<String> alts = new ArrayList<>();
                if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) {
                    if ("prefix".equals(a.values.get(i))) prefix = String.valueOf(a.values.get(i + 1));
                    if ("aliases".equals(a.values.get(i)) && a.values.get(i + 1) instanceof List) for (Object o : (List<?>) a.values.get(i + 1)) alts.add(String.valueOf(o));
                }
                alts.add(0, name.startsWith(prefix) ? name.substring(prefix.length()) : name);
                return alts.toArray(new String[0]);
            }
            if (ACCESSOR.equals(a.desc) || INVOKER.equals(a.desc)) {
                String v = value(a);
                if (v == null || v.isEmpty()) {

                    String n = name.replaceFirst(ACCESSOR.equals(a.desc) ? "^(get|set|is)" : "^(call|invoke)", "");
                    if (n.equals(name) || n.isEmpty()) return null;
                    v = Character.toLowerCase(n.charAt(0)) + n.substring(1);
                    return new String[] { v, n, n.toUpperCase(java.util.Locale.ROOT) };
                }
                return new String[] { v };
            }
        }
        return null;
    }
    static String value(AnnotationNode a) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if ("value".equals(a.values.get(i))) return String.valueOf(a.values.get(i + 1));
        return null;
    }

    static final Map<String, ClassNode> GAME = new HashMap<>();
    static ClassNode game(ClassLoader cl, String internal) {
        if (GAME.containsKey(internal)) return GAME.get(internal);
        ClassNode cn = null;
        byte[] b = bytes(cl, internal);
        if (b != null) try { cn = new ClassNode(); new ClassReader(b).accept(cn, ClassReader.SKIP_CODE); } catch (Throwable t) { cn = null; }

        if (cn != null && Gate.copy().isEmpty()) try { openhouse.vt.Passes.known(cn); } catch (Throwable ignored) { }
        GAME.put(internal, cn);
        return cn;
    }

    static boolean member(ClassLoader cl, String internal, String name, String desc, int depth) {
        ClassNode cn = depth > 12 ? null : game(cl, internal);
        if (cn == null) return false;

        for (MethodNode m : cn.methods) if (desc == null ? m.name.equalsIgnoreCase(name) : m.name.equals(name) && desc.equals(m.desc)) return true;
        for (FieldNode f : cn.fields) if (desc == null ? f.name.equalsIgnoreCase(name) : f.name.equals(name) && desc.equals(f.desc)) return true;
        if (cn.superName != null && !cn.superName.startsWith("java/") && member(cl, cn.superName, name, desc, depth + 1)) return true;
        if (cn.interfaces != null) for (String i : cn.interfaces) if (!i.startsWith("java/") && member(cl, i, name, desc, depth + 1)) return true;

        return cn.superName != null && cn.superName.startsWith("java/") && !cn.superName.equals("java/lang/Object");
    }

    static byte[] bytes(ClassLoader cl, String internal) {
        try (InputStream in = cl.getResourceAsStream(internal + ".class")) { return in == null ? null : in.readAllBytes(); } catch (Throwable t) { return null; }
    }

    static void soft_require(Object mc, String cfg) {
        try {
            Object io = field(mc, "injectorOptions");
            if (io == null) return;
            Field f = io.getClass().getDeclaredField("defaultRequireValue");
            f.setAccessible(true);
            if (f.getInt(io) <= 0) return;
            f.setInt(io, 0);
            System.out.println("[openhouse] newer BTA: " + cfg + " hooks that miss their spot get skipped instead of stopping the game");
        } catch (Throwable t) { System.out.println("[openhouse] couldn't soften " + cfg + ": " + t); }
    }
    static Object field(Object o, String name) throws Exception {
        for (Class<?> k = o.getClass(); k != null; k = k.getSuperclass()) {
            try { Field f = k.getDeclaredField(name); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException ignored) { }
        }
        return null;
    }
    @SafeVarargs static List<AnnotationNode> anns(List<AnnotationNode>... ls) {
        List<AnnotationNode> out = new ArrayList<>();
        for (List<AnnotationNode> l : ls) if (l != null) out.addAll(l);
        return out;
    }
    static boolean has(List<AnnotationNode> l, String desc) {
        if (l != null) for (AnnotationNode a : l) if (desc.equals(a.desc)) return true;
        return false;
    }
}
