package openhouse.mod.mixin;

import net.minecraft.client.render.EntityRendererDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = EntityRendererDispatcher.class, remap = false)
public abstract class BetaRenderersMixin implements openhouse.mod.beta.client.BetaRenderers.Table {
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private java.util.Map<?, ?> renderers;
    @Override public java.util.Map<?, ?> openhouse$renderers() { return renderers; }
    @Inject(method = "reload", at = @At("TAIL"), require = 0)
    private void openhouse$beta_renderers(CallbackInfo ci) {
        try { if (openhouse.mod.beta.ml.ModLoader.any()) openhouse.mod.beta.client.BetaRenderers.add((EntityRendererDispatcher) (Object) this); } catch (Throwable t) { System.out.println("[RUBE beta] renderers: " + t); }
    }
}
