package openhouse.mod.mixin;

import net.minecraft.client.world.WorldClientMP;
import net.minecraft.core.entity.Entity;
import openhouse.mod.beta.BetaNet;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Set;

@Mixin(value = WorldClientMP.class, remap = false)
public abstract class BetaLocalMixin {
    @Shadow @Final private Set<Entity> forced;

    @Inject(method = "releaseEntitySkin", at = @At("HEAD"), require = 0)
    private void openhouse$beta_gone(Entity e, CallbackInfo ci) {
        if (e.removed && BetaNet.local(e.getClass())) forced.remove(e);
    }
}
