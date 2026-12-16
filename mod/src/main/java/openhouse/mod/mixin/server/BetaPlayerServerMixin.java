package openhouse.mod.mixin.server;

import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.net.handler.PacketHandlerServer;
import openhouse.mod.beta.game.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PacketHandlerServer.class, remap = false)
public abstract class BetaPlayerServerMixin {
    @Shadow private PlayerServer playerEntity;

    @Inject(method = "handlePackets", at = @At("HEAD"), require = 0)
    private void openhouse$beta_player(CallbackInfo ci) {
        if (!openhouse.mod.beta.ml.ModLoader.any() || playerEntity == null) return;
        Minecraft.theMinecraft.field_2806 = playerEntity;
        Minecraft.theMinecraft.field_2804 = playerEntity.world;
    }
    @Inject(method = "handlePackets", at = @At("RETURN"), require = 0)

    private void openhouse$beta_nobody(CallbackInfo ci) { if (openhouse.mod.beta.ml.ModLoader.any()) Minecraft.theMinecraft.field_2806 = null; }
}
