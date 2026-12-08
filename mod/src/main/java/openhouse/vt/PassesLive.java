package openhouse.vt;

import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.MixinEnvironment;
import org.spongepowered.asm.mixin.transformer.IMixinTransformer;
import org.spongepowered.asm.mixin.transformer.ext.Extensions;
import org.spongepowered.asm.mixin.transformer.ext.IExtension;
import org.spongepowered.asm.mixin.transformer.ext.ITargetClassContext;

import java.util.HashMap;
import java.util.Map;

public final class PassesLive {
    private PassesLive() { }

    static void tell(Object info, ClassNode c, java.util.Set<String> had) {
        try {
            java.lang.reflect.Method add = info.getClass().getDeclaredMethod("addMethod", MethodNode.class);
            add.setAccessible(true);
            for (MethodNode m : c.methods) if (!had.contains(m.name + m.desc)) add.invoke(info, m);
            java.lang.reflect.Field fs = info.getClass().getDeclaredField("fields");
            fs.setAccessible(true);
            @SuppressWarnings("unchecked") java.util.Set<Object> set = (java.util.Set<Object>) fs.get(info);
            java.lang.reflect.Constructor<?> mk = Class.forName(info.getClass().getName() + "$Field").getConstructor(info.getClass(), FieldNode.class);
            for (FieldNode f : c.fields) if (!had.contains(f.name)) set.add(mk.newInstance(info, f));
        } catch (Throwable ignored) { }
    }

    static boolean hooked;
    public static synchronized void hook() {
        if (hooked) return;
        hooked = true;
        try {
            Object tr = MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            if (!(tr instanceof IMixinTransformer mt) || !(mt.getExtensions() instanceof Extensions ex)) return;
            Map<String, String> before = new HashMap<>();
            ex.add(new IExtension() {
                @Override public boolean checkActive(MixinEnvironment env) { return true; }
                @Override public void preApply(ITargetClassContext ctx) {
                    ClassNode c = ctx.getClassNode();
                    String[] r = Passes.row(c.name);
                    ClassNode p = r == null ? null : Passes.part(r, true);
                    if (p == null) return;
                    java.util.Set<String> had = new java.util.HashSet<>();
                    for (MethodNode m : c.methods) had.add(m.name + m.desc);
                    for (FieldNode f : c.fields) had.add(f.name);
                    if (!Passes.put(c, p)) return;
                    tell(ctx.getClassInfo(), c, had);
                    for (int i = 2; i < r.length; i++) {
                        String sig = r[i].substring(0, r[i].indexOf('='));
                        MethodNode m = Passes.find(c, sig.substring(0, sig.indexOf('(')), sig.substring(sig.indexOf('(')));
                        if (m != null) before.put(c.name + " " + sig, Passes.print(m));
                    }
                }
                @Override public void postApply(ITargetClassContext ctx) {
                    ClassNode c = ctx.getClassNode();
                    String[] r = Passes.row(c.name);
                    if (r == null) return;
                    for (int i = 2; i < r.length; i++) {
                        String sig = r[i].substring(0, r[i].indexOf('=')), flag = r[i].substring(r[i].indexOf('=') + 1);
                        String was = before.remove(c.name + " " + sig);
                        MethodNode m = Passes.find(c, sig.substring(0, sig.indexOf('(')), sig.substring(sig.indexOf('(')));
                        if (was == null || m == null || was.equals(Passes.print(m))) continue;

                        for (FieldNode f : c.fields) if (f.name.equals(flag)) f.value = 1;
                        System.out.println("[OpenHouse] 7.3 hooks on " + c.name.substring(c.name.lastIndexOf('/') + 1) + "." + sig.substring(0, sig.indexOf('(')) + ": drawn the 7.3 way");
                    }
                }
                @Override public void export(MixinEnvironment env, String name, boolean force, ClassNode c) { }
            });

            ex.select(MixinEnvironment.getCurrentEnvironment());
        } catch (Throwable ignored) { }
    }
}
