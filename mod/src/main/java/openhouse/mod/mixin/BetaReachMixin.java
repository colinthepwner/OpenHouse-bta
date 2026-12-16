package openhouse.mod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.WorldRenderer;
import openhouse.mod.beta.ml.SAPI;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = WorldRenderer.class, remap = false)
public abstract class BetaReachMixin {
    @Shadow public Minecraft mc;
    @ModifyExpressionValue(method = "getMouseOver", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/gamemode/Gamemode;getBlockReachDistance()F"), require = 0)
    private float openhouse$reach(float was) { return SAPI.reach(mc.thePlayer, true, was); }
    @ModifyExpressionValue(method = "getMouseOver", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/player/gamemode/Gamemode;getEntityReachDistance()F"), require = 0)
    private float openhouse$reach_mob(float was) { return SAPI.reach(mc.thePlayer, false, was); }
}
