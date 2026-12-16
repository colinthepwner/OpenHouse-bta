package openhouse.mod.mixin.server;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.entity.player.PlayerServer;
import net.minecraft.server.net.handler.PacketHandlerServer;
import openhouse.mod.beta.ml.SAPI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = PacketHandlerServer.class, remap = false)
public abstract class BetaReachServerMixin {
    @Shadow private PlayerServer playerEntity;
    @ModifyExpressionValue(method = {"handlePlayerAction", "handleUseOrPlaceItem"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/gamemode/Gamemode;getBlockReachDistance()F"), require = 0)
    private float openhouse$reach(float was) { return SAPI.reach(playerEntity, true, was); }
    @ModifyExpressionValue(method = "handleEntityInteract", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/gamemode/Gamemode;getEntityReachDistance()F"), require = 0)
    private float openhouse$reach_mob(float was) { return SAPI.reach(playerEntity, false, was); }
}
