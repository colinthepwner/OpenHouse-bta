package openhouse.mod.lod;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

public final class LodPlugin implements IMixinConfigPlugin {
    boolean go;
    @Override public void onLoad(String pkg) {
        boolean eight;
        try { eight = openhouse.gate.Gate.copy().isEmpty(); } catch (Throwable t) { eight = false; }
        go = Lod.on() && eight;
    }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return go && !openhouse.gate.Gate.off() && !openhouse.gate.Mixins.in_way(target, mixin); }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) { }
}
