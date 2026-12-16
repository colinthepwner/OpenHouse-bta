package openhouse.mod.mixin;

import net.minecraft.client.render.TileEntityRenderDispatcher;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TileEntityRenderDispatcher.class, remap = false)
public abstract class BetaTileRenderersMixin {
    @Inject(method = "reload", at = @At("TAIL"), require = 0)
    private void openhouse$beta_tile_renderers(CallbackInfo ci) {
        try { if (openhouse.mod.beta.ml.ModLoader.any()) openhouse.mod.beta.client.BetaTileRenderer.add((TileEntityRenderDispatcher) (Object) this); } catch (Throwable t) { System.out.println("[RUBE beta] tile renderers: " + t); }
    }
}
