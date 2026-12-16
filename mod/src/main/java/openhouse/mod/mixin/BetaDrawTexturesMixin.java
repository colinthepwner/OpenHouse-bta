package openhouse.mod.mixin;

import net.minecraft.client.render.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = TextureManager.class, remap = false)
public abstract class BetaDrawTexturesMixin {
    @Inject(method = "refreshTextures", at = @At("HEAD"), require = 0)
    private void openhouse$beta_before(java.util.List<Throwable> errs, CallbackInfo ci) {
        try { openhouse.mod.beta.client.Anims.before(); } catch (Throwable t) { System.out.println("[RUBE beta] animations: " + t); }
    }
    @Inject(method = "updateDynamicTextures", at = @At("HEAD"), require = 0)
    private void openhouse$beta_tick(boolean paused, CallbackInfo ci) {
        try { openhouse.mod.beta.client.Anims.tick((TextureManager) (Object) this, paused); } catch (Throwable t) { System.out.println("[RUBE beta] animations: " + t); }
    }
    @Inject(method = "updateDynamicTextures", at = @At("TAIL"), require = 0)
    private void openhouse$beta_sheets(boolean paused, CallbackInfo ci) {
        try { openhouse.mod.beta.client.Pages.tick(); } catch (Throwable t) { System.out.println("[RUBE beta] sheets: " + t); }
    }
}
