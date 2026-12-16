package openhouse.mod.beta.jar;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

public final class JarPlugin implements IMixinConfigPlugin {
    @Override public void onLoad(String pkg) { String[] t = pkg.split("\\."); if (t.length > 2) JarEdits.read(t[t.length - 2]); }
    @Override public String getRefMapperConfig() { return null; }
    @Override public boolean shouldApplyMixin(String target, String mixin) { return true; }
    @Override public void acceptTargets(Set<String> mine, Set<String> others) { }
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) { JarEdits.once(node); }
    @Override public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) { }
}
