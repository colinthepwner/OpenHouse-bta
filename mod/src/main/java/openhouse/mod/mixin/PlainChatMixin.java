package openhouse.mod.mixin;

import net.minecraft.client.entity.player.PlayerLocalMultiplayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PlayerLocalMultiplayer.class, remap = false)
public abstract class PlainChatMixin {
	@Inject(method = "sendChatMessage", at = @At("HEAD"), cancellable = true, require = 0)
	private void openhouse$plain(String s, CallbackInfo ci) { if (openhouse.mod.PlainServer.chat(s)) ci.cancel(); }
}
