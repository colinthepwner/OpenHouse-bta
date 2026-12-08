package openhouse.mod.mixin;

import net.minecraft.client.net.command.ClientCommandSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import openhouse.mod.cmds.client.Fix;

@Mixin(value = ClientCommandSource.class, remap = false)
public abstract class SovSayQuietMixin {
	@Inject(method = "sendMessageToAllPlayers", at = @At("HEAD"))
	private void openhouse$sov_say_in(String m, CallbackInfo ci) { try { Fix.say_in(); } catch (Throwable ignored) { } }

	@Inject(method = "sendMessageToAllPlayers", at = @At("RETURN"))
	private void openhouse$sov_say_out(String m, CallbackInfo ci) { try { Fix.say_out(); } catch (Throwable ignored) { } }
}
