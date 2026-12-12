package openhouse.mod.mixin;

import net.minecraft.client.render.TextureManager;
import openhouse.mod.PackIndex;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TextureManager.class, remap = false)
public abstract class PackIndexClearMixin {
    @Inject(method = "refreshTextures", at = @At("HEAD"), require = 0)
    private void oh_fresh_listing(java.util.List<Throwable> errs, CallbackInfo ci) {
        try { PackIndex.clear(); } catch (Throwable ignored) { }
    }
}
