package openhouse.mod.mixin;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.util.helper.DyeColor;
import net.minecraft.core.world.Dimension;
import net.minecraft.core.world.PortalHandler;
import net.minecraft.core.world.World;
import openhouse.mod.beta.Dims;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PortalHandler.class, remap = false)
public abstract class BetaPortalMixin {
    @Inject(method = "teleportEntity", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_tele(World w, Entity e, DyeColor c, Dimension from, Dimension to, CallbackInfo ci) {
        if (!Dims.mine(from) && !Dims.mine(to)) return;
        Dims.land(w, e, from, to);
        ci.cancel();
    }
}
