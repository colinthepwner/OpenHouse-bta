package openhouse.mod.mixin;

import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import openhouse.mod.cmds.client.Fix;

@Mixin(value = PlayerLocalMultiplayer.class, remap = false)
public abstract class SovChatFixMpMixin {
	@ModifyVariable(method = "sendChatMessage", at = @At("HEAD"), argsOnly = true)
	private String openhouse$sov_fix(String s) { return Fix.outgoing(s); }
}
