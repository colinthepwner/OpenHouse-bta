package openhouse.mod.mixin.server;

import net.minecraft.core.entity.Entity;
import net.minecraft.core.world.World;
import openhouse.mod.beta.server.ServerGuis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = World.class, remap = false)
public abstract class BetaNearMixin {
    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void openhouse$beta_blocks(CallbackInfo ci) { ServerGuis.near((World) (Object) this, null); }
    @Inject(method = "updateTileEntities", at = @At("HEAD"), require = 0)
    private void openhouse$beta_tiles(CallbackInfo ci) { ServerGuis.near((World) (Object) this, null); }

    @Inject(method = "updateEntities", at = @At(value = "FIELD", target = "Lnet/minecraft/core/world/World;updatingBlockEntities:Z", ordinal = 0), require = 0)
    private void openhouse$beta_tiles7(CallbackInfo ci) { ServerGuis.near((World) (Object) this, null); }
    @Inject(method = "updateEntityWithOptionalForce", at = @At("HEAD"), cancellable = true, require = 0)
    private void openhouse$beta_mob(Entity e, boolean force, CallbackInfo ci) {
        World w = (World) (Object) this;

        if (!w.isClientSide && w.players.isEmpty() && e.getClass().getName().startsWith("rubeb.")) ci.cancel();
        else ServerGuis.near(w, e);
    }
}
