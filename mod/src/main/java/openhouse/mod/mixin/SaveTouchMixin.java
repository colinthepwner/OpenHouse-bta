package openhouse.mod.mixin;

import net.minecraft.core.world.save.SaveFormatBase;
import openhouse.mod.WorldGuard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = SaveFormatBase.class, remap = false)
public abstract class SaveTouchMixin {
    @Inject(method = "renameWorld", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$rename(String dir, String name, CallbackInfo ci) { if (!WorldGuard.let_it_save(dir)) ci.cancel(); }

    @Inject(method = "deleteSave", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$delete(String dir, CallbackInfo ci) { if (!WorldGuard.let_it_save(dir)) ci.cancel(); }
}
