package openhouse.gate;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class PluginGuard implements IMixinConfigPlugin {
    final IMixinConfigPlugin in;
    static final Set<String> said = new HashSet<>();
    PluginGuard(IMixinConfigPlugin in) { this.in = in; }

    public static void wrap_all() {
        try {
            Object tr = org.spongepowered.asm.mixin.MixinEnvironment.getCurrentEnvironment().getActiveTransformer();
            Field prf = tr == null ? null : field(tr.getClass(), "processor");
            Object pr = prf == null ? null : prf.get(tr);
            if (pr == null) return;
            for (String n : new String[] { "configs", "pendingConfigs" }) {
                Field lf = field(pr.getClass(), n);
                Object l = lf == null ? null : lf.get(pr);
                if (l instanceof List) for (Object cfg : ((List<?>) l).toArray()) wrap(cfg);
            }
        } catch (Throwable ignored) { }
    }
    static void wrap(Object cfg) throws IllegalAccessException {
        Field hf = cfg == null ? null : field(cfg.getClass(), "plugin");
        Object h = hf == null ? null : hf.get(cfg);
        if (h == null) return;

        if (h instanceof IMixinConfigPlugin) { if (theirs(h)) hf.set(cfg, new PluginGuard((IMixinConfigPlugin) h)); return; }
        Field pf = field(h.getClass(), "plugin"), mf = field(h.getClass(), "mode");
        if (pf == null) return;
        Object p = pf.get(h);

        if (!theirs(p) || mf != null && !"NORMAL".equals(String.valueOf(mf.get(h)))) return;
        pf.set(h, new PluginGuard((IMixinConfigPlugin) p));
    }
    static boolean theirs(Object p) { return p instanceof IMixinConfigPlugin && !(p instanceof PluginGuard) && !p.getClass().getName().startsWith("openhouse."); }
    static Field field(Class<?> c, String n) {
        try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; }
        catch (Throwable t) { return null; }
    }

    volatile boolean dead;
    void failed(String when, String target, String mixin, Throwable t) {
        dead = true;
        synchronized (said) { if (!said.add(in.getClass().getName())) return; }
        System.out.println("[openhouse] " + in.getClass().getName() + " failed on " + target + " (" + when + ", " + mixin + "): it doesn't fit this BTA, its own class patches are left out from here on and everything else goes on: " + String.valueOf(t).trim());
    }

    @Override public void onLoad(String pkg) { in.onLoad(pkg); }
    @Override public String getRefMapperConfig() { return in.getRefMapperConfig(); }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return in.shouldApplyMixin(target, mixin); }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { in.acceptTargets(mine, others); }
    @Override public List<String> getMixins() { return in.getMixins(); }
    @Override public void preApply(String target, ClassNode c, String mixin, IMixinInfo info) {
        if (dead) return;
        try { in.preApply(target, c, mixin, info); } catch (Throwable t) { failed("before", target, mixin, t); }
    }
    @Override public void postApply(String target, ClassNode c, String mixin, IMixinInfo info) {
        if (dead) return;
        try { in.postApply(target, c, mixin, info); } catch (Throwable t) { failed("after", target, mixin, t); }
    }
}
