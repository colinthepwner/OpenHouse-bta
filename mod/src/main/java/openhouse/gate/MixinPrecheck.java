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
        for (org.spongepowered.asm.mixin.extensibility.IMixinConfig mc : cfgs) {
            String cfg = mc.getName();
            if (cfg == null || cfg.startsWith("openhouse")) continue;
            if (newer) soft_require(mc, cfg);
            String pkg = (String) field(mc, "mixinPackage");
            if (pkg == null || pkg.isEmpty()) continue;
            FarPlugin.look(mc, pkg);
            if (!pkg.endsWith(".")) pkg += ".";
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
                    for (AnnotationNode a : anns(cn.invisibleAnnotations, cn.visibleAnnotations)) {
                        if (!MIXIN.equals(a.desc) || a.values == null) continue;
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
