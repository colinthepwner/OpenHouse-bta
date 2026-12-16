package openhouse.mod.mixin.server;

import net.minecraft.server.world.WorldServer;
import openhouse.mod.beta.game.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = WorldServer.class, remap = false)
public abstract class BetaWorldServerMixin {
    @Inject(method = "tick", at = @At("HEAD"), require = 0)
    private void openhouse$beta_world(CallbackInfo ci) {
        if (!openhouse.mod.beta.ml.ModLoader.any()) return;
        Minecraft.theMinecraft.field_2804 = (WorldServer) (Object) this;
        if (((WorldServer) (Object) this).dimension.id == 0) openhouse.mod.beta.server.MpServer.tick();
    }
}
